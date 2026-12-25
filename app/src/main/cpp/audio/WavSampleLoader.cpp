#include "WavSampleLoader.h"
#include <algorithm>
#include <cmath>
#include <cstring>
#include <fstream>
#include <iterator>
#include <limits>

namespace tmt::audio {
namespace {
uint16_t u16(const unsigned char*p){return static_cast<uint16_t>(p[0]|(p[1]<<8));}
uint32_t u32(const unsigned char*p){return static_cast<uint32_t>(p[0])|(static_cast<uint32_t>(p[1])<<8)|(static_cast<uint32_t>(p[2])<<16)|(static_cast<uint32_t>(p[3])<<24);}
float decodeSample(const unsigned char*p,int format,int bits){
    if(format==3&&bits==32){float v;std::memcpy(&v,p,4);return std::isfinite(v)?std::clamp(v,-1.0f,1.0f):0.0f;}
    if(format!=1)return 0.0f;
    if(bits==8)return (static_cast<int>(p[0])-128)/128.0f;
    if(bits==16){int16_t v=static_cast<int16_t>(u16(p));return static_cast<float>(v)/32768.0f;}
    if(bits==24){int32_t v=static_cast<int32_t>(p[0])|(static_cast<int32_t>(p[1])<<8)|(static_cast<int32_t>(p[2])<<16);if(v&0x800000)v|=~0xffffff;return static_cast<float>(v)/8388608.0f;}
    if(bits==32){int32_t v=static_cast<int32_t>(u32(p));return static_cast<float>(static_cast<double>(v)/2147483648.0);}
    return 0.0f;
}
}
bool WavSampleLoader::load(const std::string& path){
    std::ifstream in(path,std::ios::binary);
    if(!in)return false;
    in.seekg(0,std::ios::end);const auto length=in.tellg();
    if(length<44||length>static_cast<std::streamoff>(256LL*1024LL*1024LL))return false;
    in.seekg(0,std::ios::beg);
    std::vector<unsigned char> bytes(static_cast<size_t>(length));
    in.read(reinterpret_cast<char*>(bytes.data()),length);
    if(!in||std::memcmp(bytes.data(),"RIFF",4)!=0||std::memcmp(bytes.data()+8,"WAVE",4)!=0)return false;
    int format=0,channels=0,bits=0,sampleRate=0,blockAlign=0;
    const unsigned char* data=nullptr;size_t dataSize=0;
    size_t offset=12;
    while(offset+8<=bytes.size()){
        const uint32_t chunkSize=u32(bytes.data()+offset+4);
        const size_t chunkStart=offset+8;
        if(chunkSize>bytes.size()-chunkStart)break;
        if(std::memcmp(bytes.data()+offset,"fmt ",4)==0&&chunkSize>=16){
            format=u16(bytes.data()+chunkStart);channels=u16(bytes.data()+chunkStart+2);
            sampleRate=static_cast<int>(u32(bytes.data()+chunkStart+4));
            blockAlign=u16(bytes.data()+chunkStart+12);bits=u16(bytes.data()+chunkStart+14);
            if(format==0xFFFE&&chunkSize>=40)format=u16(bytes.data()+chunkStart+24);
        }else if(std::memcmp(bytes.data()+offset,"data",4)==0){data=bytes.data()+chunkStart;dataSize=chunkSize;}
        offset=chunkStart+chunkSize+(chunkSize&1U);
    }
    if(!data||sampleRate<8000||sampleRate>384000||(channels!=1&&channels!=2)||
       (format!=1&&format!=3)||(bits!=8&&bits!=16&&bits!=24&&bits!=32)||
       (format==3&&bits!=32)||blockAlign<=0)return false;
    const int bytesPerSample=bits/8;
    if(blockAlign<channels*bytesPerSample)return false;
    const size_t frameCount=dataSize/static_cast<size_t>(blockAlign);
    if(frameCount<2||frameCount>static_cast<size_t>(sampleRate)*600U)return false;
    std::vector<float> decoded(frameCount*2U,0.0f);
    for(size_t i=0;i<frameCount;++i){
        const auto* frame=data+i*static_cast<size_t>(blockAlign);
        const float left=decodeSample(frame,format,bits);
        const float right=channels==2?decodeSample(frame+bytesPerSample,format,bits):left;
        decoded[i*2]=left;decoded[i*2+1]=right;
    }
    std::lock_guard<std::mutex> lock(mutex_);
    stereoSamples_.swap(decoded);sourceSampleRate_=sampleRate;
    for(auto&v:voices_)v=Voice{};
    loaded_.store(true);
    return true;
}
void WavSampleLoader::unload(){
    std::lock_guard<std::mutex> lock(mutex_);
    loaded_.store(false);stereoSamples_.clear();for(auto&v:voices_)v=Voice{};
}
bool WavSampleLoader::isLoaded()const{return loaded_.load();}
void WavSampleLoader::noteOn(int note,float velocity,float outputRate){
    if(note<0||note>127||velocity<=0.0f||outputRate<1000.0f)return;
    std::lock_guard<std::mutex> lock(mutex_);if(!loaded_.load()||stereoSamples_.empty())return;
    if(monophonicGlide_.load()) {
        int active=-1;
        for(int i=0;i<kVoiceCount;++i)
            if(voices_[i].active&&!voices_[i].releasing&&
               (active<0||voices_[i].age>voices_[active].age)) active=i;
        if(active>=0) {
            auto& v=voices_[active];
            const double target=(static_cast<double>(sourceSampleRate_)/outputRate)*
                std::pow(2.0,(note-60)/12.0);
            v.note=note;
            v.gain=std::clamp(velocity,0.0f,1.0f);
            v.targetIncrement=target;
            const int glideFrames=static_cast<int>(std::max(0.0f,glideTimeMs_.load())*0.001f*outputRate);
            v.glideRemainingFrames=glideFrames;
            if(glideFrames<=0) v.baseIncrement=target;
            v.sustained=false;
            v.releasing=false;
            v.age=++ageCounter_;
            return;
        }
    }
    int index=-1;for(int i=0;i<kVoiceCount;++i)if(!voices_[i].active){index=i;break;}
    if(index<0){index=0;for(int i=1;i<kVoiceCount;++i)if(voices_[i].age<voices_[index].age)index=i;}
    auto&v=voices_[index];v=Voice{};v.active=true;v.attacking=true;v.note=note;v.gain=std::clamp(velocity,0.0f,1.0f);
    v.baseIncrement=(static_cast<double>(sourceSampleRate_)/outputRate)*std::pow(2.0,(note-60)/12.0);
    v.targetIncrement=v.baseIncrement;
    v.age=++ageCounter_;
}
void WavSampleLoader::noteOff(int note){
    std::lock_guard<std::mutex> lock(mutex_);
    // Uma soltura libera apenas uma ocorrência da mesma nota, preservando
    // outras teclas/voices que ainda estejam pressionadas.
    Voice* oldest=nullptr;
    for(auto&v:voices_) {
        if(v.active&&v.note==note&&!v.releasing&&
           (!oldest||v.age<oldest->age)) oldest=&v;
    }
    if(oldest) {
        oldest->attacking=false;
        if(sustainDown_) oldest->sustained=true;
        else oldest->releasing=true;
    }
}
void WavSampleLoader::setSustain(bool down){
    std::lock_guard<std::mutex> lock(mutex_);sustainDown_=down;
    if(!down)for(auto&v:voices_)if(v.active&&v.sustained){v.sustained=false;v.releasing=true;}
}
void WavSampleLoader::allNotesOff(){
    std::lock_guard<std::mutex> lock(mutex_);for(auto&v:voices_)v=Voice{};sustainDown_=false;
}
void WavSampleLoader::setTranspose(float semitones){transpose_.store(std::clamp(semitones,-48.0f,48.0f));}
void WavSampleLoader::setModulationWheel(int value){
    modulationDepth_.store(std::clamp(value,0,127)/127.0f*0.5f);
}
void WavSampleLoader::setMonophonicGlide(bool enabled,float glideTimeMs){
    monophonicGlide_.store(enabled);
    glideTimeMs_.store(std::clamp(glideTimeMs,0.0f,2000.0f));
}
void WavSampleLoader::renderSamples(float*out,int frames,float outputRate){
    if(!out||frames<=0)return;
    std::unique_lock<std::mutex> lock(mutex_,std::try_to_lock);
    if(!lock.owns_lock()){std::fill(out,out+frames*2,0.0f);return;}
    if(!loaded_.load()||stereoSamples_.empty()){std::fill(out,out+frames*2,0.0f);return;}
    const double transpose=std::pow(2.0,transpose_.load()/12.0);
    const double vibratoDepth=modulationDepth_.load();
    const double end=static_cast<double>(stereoSamples_.size()/2U);
    const float releaseStep=1.0f/std::max(1.0f,0.12f*outputRate);
    const float modulationSmoothing=1.0f/std::max(1.0f,0.02f*outputRate);
    for(auto&v:voices_){
        if(!v.active)continue;
        for(int i=0;i<frames;++i){
            if(v.position>=end){v.active=false;break;}
            // Interpolate the playback increment sample-by-sample so WAV glide
            // is continuous and can be retargeted while a note is already moving.
            if(v.glideRemainingFrames>0){
                const double remaining=static_cast<double>(v.glideRemainingFrames);
                v.baseIncrement+=(v.targetIncrement-v.baseIncrement)/remaining;
                --v.glideRemainingFrames;
                if(v.glideRemainingFrames==0) v.baseIncrement=v.targetIncrement;
            }
            // CC1 aplica vibrato gradual, com profundidade de até meio semitom.
            v.currentModulationDepth+=(static_cast<float>(vibratoDepth)-v.currentModulationDepth)*modulationSmoothing;
            const double vibrato=std::sin(v.vibratoPhase)*v.currentModulationDepth;
            const double step=v.baseIncrement*transpose*std::pow(2.0,vibrato/12.0);
            constexpr double twoPi=6.28318530717958647692;
            v.vibratoPhase+=twoPi*5.2/static_cast<double>(std::max(1000.0f,outputRate));
            if(v.vibratoPhase>=twoPi)v.vibratoPhase-=twoPi;
            if(v.releasing){v.envelope-=releaseStep;if(v.envelope<=0.0f){v.active=false;break;}}
            const size_t idx=static_cast<size_t>(v.position);
            const size_t last=static_cast<size_t>(end)-1;
            const size_t i0=idx>0?idx-1:0;
            const size_t i1=idx;
            const size_t i2=std::min(idx+1,last);
            const size_t i3=std::min(idx+2,last);
            const float frac=static_cast<float>(v.position-static_cast<double>(idx));
            const auto cubic=[&](float p0,float p1,float p2,float p3) {
                const float a=2.0f*p1;
                const float b=-p0+p2;
                const float c=2.0f*p0-5.0f*p1+4.0f*p2-p3;
                const float d=-p0+3.0f*p1-3.0f*p2+p3;
                return 0.5f*(a+b*frac+c*frac*frac+d*frac*frac*frac);
            };
            const float l=cubic(stereoSamples_[i0*2],stereoSamples_[i1*2],stereoSamples_[i2*2],stereoSamples_[i3*2]);
            const float r=cubic(stereoSamples_[i0*2+1],stereoSamples_[i1*2+1],stereoSamples_[i2*2+1],stereoSamples_[i3*2+1]);
            if(v.attacking) {
                v.envelope=std::min(1.0f,v.envelope+1.0f/std::max(1.0f,0.005f*outputRate));
                if(v.envelope>=1.0f) v.attacking=false;
            }
            const float amp=v.gain*v.envelope*0.7f;
            out[i*2]+=l*amp;out[i*2+1]+=r*amp;
            v.position+=step;
        }
    }
}
} // namespace tmt::audio
