// JNI for Pulse Camera's AI alignment: FlowNet-v2 (Photon camera, eszdman) run with ncnn on the CPU.
// in0 / in1: 512 x 384, planar B, G, R floats in 0..255 (the reference frame and the frame to align); out0: 512 x 384 x 2, the flow in input pixels.
#include <jni.h>
#include <android/log.h>
#include "net.h"
#include "flownetupsample.h"
#include "flownetcorrlookup.h"
#include "flownetcorrfused.h"

namespace {
constexpr int W = 512, H = 384;
template <class T> ncnn::Layer* create(void*) { return new T; }
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_umutk_pulse_extras_camera_FlowNet_nOpen(JNIEnv* env, jclass, jstring param, jstring bin, jint threads) {
    const char* p = env->GetStringUTFChars(param, nullptr);
    const char* b = env->GetStringUTFChars(bin, nullptr);
    auto* net = new ncnn::Net();
    net->opt.num_threads = threads > 0 ? threads : 4;
    net->opt.use_vulkan_compute = false;
    net->opt.use_fp16_storage = false; net->opt.use_bf16_storage = false; net->opt.use_fp16_arithmetic = false;
    net->register_custom_layer("FlownetUpsample", create<ncnn::FlownetUpsample>);
    net->register_custom_layer("FlownetCorrLookup", create<ncnn::FlownetCorrLookup>);
    net->register_custom_layer("FlownetCorrFused", create<ncnn::FlownetCorrFused>);
    int r = net->load_param(p);
    if (r == 0) r = net->load_model(b);
    env->ReleaseStringUTFChars(param, p); env->ReleaseStringUTFChars(bin, b);
    if (r != 0) { __android_log_print(ANDROID_LOG_WARN, "PulseFlow", "model did not load (%d)", r); delete net; return 0; }
    return reinterpret_cast<jlong>(net);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_umutk_pulse_extras_camera_FlowNet_nFlow(JNIEnv* env, jclass, jlong h, jfloatArray a, jfloatArray b, jfloatArray out) {
    auto* net = reinterpret_cast<ncnn::Net*>(h);
    if (!net || env->GetArrayLength(a) < W * H * 3 || env->GetArrayLength(b) < W * H * 3 || env->GetArrayLength(out) < W * H * 2) return JNI_FALSE;
    ncnn::Mat in0(W, H, 3), in1(W, H, 3);
    if (in0.empty() || in1.empty()) return JNI_FALSE;
    jfloat* pa = env->GetFloatArrayElements(a, nullptr);
    jfloat* pb = env->GetFloatArrayElements(b, nullptr);
    for (int c = 0; c < 3; ++c) {
        float* d0 = in0.channel(c); float* d1 = in1.channel(c);
        for (int i = 0; i < W * H; ++i) { d0[i] = pa[c * W * H + i]; d1[i] = pb[c * W * H + i]; }
    }
    env->ReleaseFloatArrayElements(a, pa, JNI_ABORT); env->ReleaseFloatArrayElements(b, pb, JNI_ABORT);
    ncnn::Extractor ex = net->create_extractor();
    ncnn::Mat o;
    if (ex.input("in0", in0) || ex.input("in1", in1) || ex.extract("out0", o) || o.w != W || o.h != H || o.c != 2) return JNI_FALSE;
    for (int c = 0; c < 2; ++c) env->SetFloatArrayRegion(out, c * W * H, W * H, static_cast<const float*>(o.channel(c)));
    return JNI_TRUE;
}

extern "C" JNIEXPORT void JNICALL
Java_com_umutk_pulse_extras_camera_FlowNet_nClose(JNIEnv*, jclass, jlong h) { delete reinterpret_cast<ncnn::Net*>(h); }
