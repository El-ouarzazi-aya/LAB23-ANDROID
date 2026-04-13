#include <jni.h>
#include <string>
#include <algorithm>
#include <climits>
#include <android/log.h>
#include <chrono>
#include <set>

#define LOG_TAG "JNI_DEMO"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO,  LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

static jstring native_hello(JNIEnv* env, jobject) {
    LOGI("native_hello invoked");
    return env->NewStringUTF("Bienvenue dans JNI C++ !");
}

static jint native_factorial(JNIEnv* env, jobject, jint n) {
    if (n < 0) { LOGE("negative input"); return -1; }
    long long acc = 1;
    for (int k = 2; k <= n; ++k) {
        acc *= k;
        if (acc > INT_MAX) { LOGE("overflow at k=%d", k); return -2; }
    }
    LOGI("factorial(%d)=%lld", n, acc);
    return static_cast<jint>(acc);
}

static jstring native_reverse(JNIEnv* env, jobject, jstring input) {
    if (!input) return env->NewStringUTF("[null]");
    const char* raw = env->GetStringUTFChars(input, nullptr);
    if (!raw) return env->NewStringUTF("[error]");
    std::string buf(raw);
    env->ReleaseStringUTFChars(input, raw);
    std::reverse(buf.begin(), buf.end());
    LOGI("reversed => %s", buf.c_str());
    return env->NewStringUTF(buf.c_str());
}

static jint native_sum(JNIEnv* env, jobject, jintArray arr) {
    if (!arr) { LOGE("null array"); return -1; }
    jsize len = env->GetArrayLength(arr);
    jint* elems = env->GetIntArrayElements(arr, nullptr);
    if (!elems) return -2;
    long long total = 0;
    for (jsize i = 0; i < len; ++i) total += elems[i];
    env->ReleaseIntArrayElements(arr, elems, 0);
    if (total > INT_MAX) { LOGE("sum overflow"); return -3; }
    LOGI("sum=%lld", total);
    return static_cast<jint>(total);
}

static jintArray native_matmul(JNIEnv* env, jobject,
                               jintArray A, jintArray B, jint N) {
    jint* a = env->GetIntArrayElements(A, nullptr);
    jint* b = env->GetIntArrayElements(B, nullptr);
    jintArray C = env->NewIntArray(N * N);
    jint* c = env->GetIntArrayElements(C, nullptr);
    for (int i = 0; i < N; ++i)
        for (int j = 0; j < N; ++j) {
            long long s = 0;
            for (int k = 0; k < N; ++k) s += a[i*N+k] * b[k*N+j];
            c[i*N+j] = static_cast<jint>(s);
        }
    env->ReleaseIntArrayElements(A, a, 0);
    env->ReleaseIntArrayElements(B, b, 0);
    env->ReleaseIntArrayElements(C, c, 0);
    return C;
}

static jboolean native_check(JNIEnv* env, jobject, jstring input) {
    if (!input) return JNI_TRUE;
    const char* raw = env->GetStringUTFChars(input, nullptr);
    std::string s(raw);
    env->ReleaseStringUTFChars(input, raw);
    std::set<char> forbidden = {'<', '>', '"', '\'', ';', '&', '|', '`'};
    for (char ch : s)
        if (forbidden.count(ch)) { LOGE("forbidden char: %c", ch); return JNI_TRUE; }
    return JNI_FALSE;
}

static jlong native_benchmark(JNIEnv* env, jobject, jint iterations) {
    auto t1 = std::chrono::high_resolution_clock::now();
    volatile long long x = 0;
    for (int i = 1; i <= iterations; ++i) x += i;
    auto t2 = std::chrono::high_resolution_clock::now();
    jlong ns = std::chrono::duration_cast<std::chrono::nanoseconds>(t2 - t1).count();
    LOGI("native benchmark: %lld ns", (long long)ns);
    return ns;
}

static const JNINativeMethod kMethods[] = {
        {"helloFromJNI",  "()Ljava/lang/String;",  (void*)native_hello},
        {"factorial",     "(I)I",                  (void*)native_factorial},
        {"reverseString", "(Ljava/lang/String;)Ljava/lang/String;", (void*)native_reverse},
        {"sumArray",      "([I)I",                 (void*)native_sum},
        {"matMul",        "([I[II)[I",             (void*)native_matmul},
        {"hasInvalidChars","(Ljava/lang/String;)Z",(void*)native_check},
        {"nativeBenchmark","(I)J",                 (void*)native_benchmark},
};

JNIEXPORT jint JNI_OnLoad(JavaVM* vm, void*) {
    JNIEnv* env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK) return -1;
    jclass clazz = env->FindClass("com/example/jnidemo/MainActivity");
    if (!clazz) return -1;
    env->RegisterNatives(clazz, kMethods, sizeof(kMethods)/sizeof(kMethods[0]));
    return JNI_VERSION_1_6;
}