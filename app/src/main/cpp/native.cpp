#include <jni.h>
#include <whisper.h>
#include <string>
#include <vector>
#include <algorithm>
#include <memory>
#include <mutex>
#include <chrono>
struct Callbacks {
    JavaVM* vm; jobject target; jmethodID progress, partial, cancelled;
    std::mutex preview_mutex;
    std::string prefix, last_preview;
    std::chrono::steady_clock::time_point last_emit{};
};
struct Env { JavaVM* vm; JNIEnv* env=nullptr; bool attached=false; explicit Env(JavaVM* v):vm(v){if(vm->GetEnv(reinterpret_cast<void**>(&env),JNI_VERSION_1_6)==JNI_EDETACHED){attached=vm->AttachCurrentThread(&env,nullptr)==JNI_OK;}} ~Env(){if(attached)vm->DetachCurrentThread();} };
static jbyteArray bytes(JNIEnv* env,const std::string& text){auto b=env->NewByteArray((jsize)text.size());if(b&&!text.empty())env->SetByteArrayRegion(b,0,(jsize)text.size(),reinterpret_cast<const jbyte*>(text.data()));return b;}
static void progress_cb(whisper_context*,whisper_state*,int n,void* data){auto* c=static_cast<Callbacks*>(data);Env e(c->vm);if(e.env){e.env->CallVoidMethod(c->target,c->progress,(jint)n);if(e.env->ExceptionCheck())e.env->ExceptionClear();}}
static bool abort_cb(void* data){auto* c=static_cast<Callbacks*>(data);Env e(c->vm);if(!e.env)return false;const bool stop=e.env->CallBooleanMethod(c->target,c->cancelled)==JNI_TRUE;if(e.env->ExceptionCheck()){e.env->ExceptionClear();return true;}return stop;}
static std::string confirmed_text(whisper_state* state){
    std::string text;
    for(int i=0;i<whisper_full_n_segments_from_state(state);++i)text+=whisper_full_get_segment_text_from_state(state,i);
    return text;
}
static void send_preview(Callbacks* c,const std::string& text){
    Env e(c->vm);if(!e.env)return;
    auto b=bytes(e.env,text);if(b){e.env->CallVoidMethod(c->target,c->partial,b);e.env->DeleteLocalRef(b);}
    if(e.env->ExceptionCheck())e.env->ExceptionClear();
}
static bool encoder_cb(whisper_context*,whisper_state* state,void* data){
    auto* c=static_cast<Callbacks*>(data);if(abort_cb(data))return false;std::lock_guard<std::mutex> lock(c->preview_mutex);
    c->prefix=confirmed_text(state);c->last_preview=c->prefix;c->last_emit={};
    return true;
}
// Read hypotheses during decoding, without modifying logits or model decisions.
// A beam candidate is provisional and may be replaced by a better candidate later.
static void preview_cb(whisper_context* ctx,whisper_state*,const whisper_token_data* tokens,int count,float*,void* data){
    if(!tokens||count<=0)return;
    auto* c=static_cast<Callbacks*>(data);std::lock_guard<std::mutex> lock(c->preview_mutex);
    auto now=std::chrono::steady_clock::now();
    if(now-c->last_emit<std::chrono::milliseconds(180))return;
    std::string hypothesis;
    for(int i=0;i<count;++i){auto id=tokens[i].id;if(id>=0&&id<whisper_token_eot(ctx)){const char* t=whisper_token_to_str(ctx,id);if(t)hypothesis+=t;}}
    if(hypothesis.empty())return;
    std::string text=c->prefix+hypothesis;
    if(text==c->last_preview)return;
    c->last_preview=text;c->last_emit=now;send_preview(c,text);
}
static void segment_cb(whisper_context*,whisper_state* state,int,void* data){
    auto* c=static_cast<Callbacks*>(data);std::lock_guard<std::mutex> lock(c->preview_mutex);
    c->last_preview=confirmed_text(state);send_preview(c,c->last_preview);
}
// All calls are serialized in Java; also guard the native cache.
static std::mutex cache_mutex;
static std::unique_ptr<whisper_context,decltype(&whisper_free)> cached_ctx(nullptr,whisper_free);
static std::string cached_path;
static bool cached_gpu=false;
extern "C" JNIEXPORT jboolean JNICALL
Java_it_vocaltext_app_Engine_hasVulkan(JNIEnv*,jclass){
#ifdef VOCALTEXT_VULKAN
    return JNI_TRUE;
#else
    return JNI_FALSE;
#endif
}
extern "C" JNIEXPORT void JNICALL
Java_it_vocaltext_app_Engine_clearNativeCache(JNIEnv*,jclass){
    std::lock_guard<std::mutex> lock(cache_mutex);cached_ctx.reset();cached_path.clear();
}
extern "C" JNIEXPORT jbyteArray JNICALL
Java_it_vocaltext_app_Engine_transcribeNative(JNIEnv* env,jclass,jstring path,jfloatArray samples,jint threads,jint beam,jboolean short_context,jboolean gpu,jbyteArray prompt_bytes,jobject callback){
    std::lock_guard<std::mutex> lock(cache_mutex);
    const char* p=env->GetStringUTFChars(path,nullptr);if(!p)return nullptr;
    std::string model_path(p);env->ReleaseStringUTFChars(path,p);
    if(!cached_ctx||cached_path!=model_path||cached_gpu!=(bool)gpu){
        cached_ctx.reset();cached_path.clear();
        auto cp=whisper_context_default_params();cp.use_gpu=gpu;
        cached_ctx.reset(whisper_init_from_file_with_params(model_path.c_str(),cp));
        if(!cached_ctx)return nullptr;cached_path=model_path;cached_gpu=gpu;
    }
    auto& ctx=cached_ctx;
    jsize n=env->GetArrayLength(samples);std::vector<float> audio(n);env->GetFloatArrayRegion(samples,0,n,audio.data());if(env->ExceptionCheck())return nullptr;
    auto wp=whisper_full_default_params(beam>1?WHISPER_SAMPLING_BEAM_SEARCH:WHISPER_SAMPLING_GREEDY);
    wp.language="it";wp.translate=false;wp.n_threads=std::max(1,(int)threads);wp.print_progress=false;wp.print_realtime=false;wp.print_timestamps=false;wp.print_special=false;wp.no_context=true;wp.suppress_blank=true;wp.suppress_nst=true;
    std::string prompt;
    if(prompt_bytes){jsize len=env->GetArrayLength(prompt_bytes);prompt.resize(len);if(len>0)env->GetByteArrayRegion(prompt_bytes,0,len,reinterpret_cast<jbyte*>(prompt.data()));if(env->ExceptionCheck())return nullptr;}
    if(!prompt.empty())wp.initial_prompt=prompt.c_str();
    if(beam>1)wp.beam_search.beam_size=beam;else wp.greedy.best_of=1;
    // Whisper normally processes a 30-second window. Keep all input plus >=4 seconds of margin.
    // Use this experimental context setting only for short clips and only when requested.
    if(short_context && n>0 && n<=20*WHISPER_SAMPLE_RATE){
        const int frames=(n+319)/320; // 20 ms per encoder frame
        const int target=std::max(800,((frames+200+31)/32)*32);
        const int limit=whisper_n_audio_ctx(ctx.get());
        if(target<limit)wp.audio_ctx=target;
    }
    Callbacks cb{};env->GetJavaVM(&cb.vm);cb.target=env->NewGlobalRef(callback);auto cls=env->GetObjectClass(callback);cb.progress=env->GetMethodID(cls,"onProgress","(I)V");cb.partial=env->GetMethodID(cls,"onPartial","([B)V");cb.cancelled=env->GetMethodID(cls,"isCancelled","()Z");auto ready=env->GetMethodID(cls,"onReady","()V");auto segment=env->GetMethodID(cls,"onSegment","(JJ[B)V");env->DeleteLocalRef(cls);
    if(!cb.target||!cb.progress||!cb.partial||!cb.cancelled||!ready||!segment){if(cb.target)env->DeleteGlobalRef(cb.target);return nullptr;}
    wp.abort_callback=abort_cb;wp.abort_callback_user_data=&cb;
    wp.encoder_begin_callback=encoder_cb;wp.encoder_begin_callback_user_data=&cb;wp.logits_filter_callback=preview_cb;wp.logits_filter_callback_user_data=&cb;
    wp.progress_callback=progress_cb;wp.progress_callback_user_data=&cb;wp.new_segment_callback=segment_cb;wp.new_segment_callback_user_data=&cb;
    env->CallVoidMethod(callback,ready);if(env->ExceptionCheck()){env->DeleteGlobalRef(cb.target);return nullptr;}
    int rc=whisper_full(ctx.get(),wp,audio.data(),n);bool cancelled=abort_cb(&cb);env->DeleteGlobalRef(cb.target);if(rc!=0||cancelled){cached_ctx.reset();cached_path.clear();return nullptr;}
    std::string text;
    for(int i=0;i<whisper_full_n_segments(ctx.get());++i){
        const char* raw=whisper_full_get_segment_text(ctx.get(),i);if(!raw)continue;
        std::string part(raw);text+=part;
        auto b=bytes(env,part);if(!b)return nullptr;
        env->CallVoidMethod(callback,segment,(jlong)whisper_full_get_segment_t0(ctx.get(),i)*10,(jlong)whisper_full_get_segment_t1(ctx.get(),i)*10,b);
        env->DeleteLocalRef(b);if(env->ExceptionCheck())return nullptr;
    }
    return bytes(env,text);
}
