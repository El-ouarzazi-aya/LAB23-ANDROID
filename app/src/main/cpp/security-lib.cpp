#include <jni.h>
#include <cstdio>
#include <cstring>
#include <android/log.h>
#include <sys/ptrace.h>
#include <unistd.h>

#define SEC_TAG "SEC_MONITOR"
#define SEC_I(...) __android_log_print(ANDROID_LOG_INFO,  SEC_TAG, __VA_ARGS__)
#define SEC_W(...) __android_log_print(ANDROID_LOG_WARN,  SEC_TAG, __VA_ARGS__)
#define SEC_E(...) __android_log_print(ANDROID_LOG_ERROR, SEC_TAG, __VA_ARGS__)

// Codes de retour
// 0 = OK
// 1 = trace détectée
// 2 = bibliothèques suspectes
// 3 = plusieurs signaux

// --------------------------------------------------
// Contrôle 1 : détection de traçage via ptrace
// --------------------------------------------------
static bool checkTracing() {
    long res = ptrace(PTRACE_TRACEME, 0, nullptr, nullptr);
    if (res == -1) {
        SEC_E("[TRACE] ptrace a echoue — processus probablement supervise");
        return true;
    }
    // Détache proprement après le test
    ptrace(PTRACE_DETACH, 0, nullptr, nullptr);
    SEC_I("[TRACE] aucun superviseur detecte via ptrace");
    return false;
}

// --------------------------------------------------
// Contrôle 2 : scan de /proc/self/maps
// --------------------------------------------------
static bool checkMapsContamination() {
    FILE* f = fopen("/proc/self/maps", "r");
    if (!f) {
        SEC_W("[MAPS] ouverture de /proc/self/maps impossible");
        return false;
    }

    // Signatures étendues par rapport à la version basique
    const char* signatures[] = {
            "frida", "libfrida", "frida-agent",
            "xposed", "substrate",
            "gdbserver", "libgdb",
            "magisk",
            "lldb-server",
            nullptr
    };

    char line[512];
    while (fgets(line, sizeof(line), f)) {
        for (int i = 0; signatures[i] != nullptr; ++i) {
            if (strstr(line, signatures[i])) {
                SEC_E("[MAPS] signature suspecte '%s' trouvee : %s",
                      signatures[i], line);
                fclose(f);
                return true;
            }
        }
    }
    fclose(f);
    SEC_I("[MAPS] aucune signature suspecte dans /proc/self/maps");
    return false;
}

// --------------------------------------------------
// Méthode native 1 : isTracedNative() → boolean
// --------------------------------------------------
extern "C"
JNIEXPORT jboolean JNICALL
Java_com_example_jnidemo_NativeSecurityManager_isTracedNative(
        JNIEnv*, jobject) {
    return checkTracing() ? JNI_TRUE : JNI_FALSE;
}

// --------------------------------------------------
// Méthode native 2 : isMapsContaminated() → boolean
// --------------------------------------------------
extern "C"
JNIEXPORT jboolean JNICALL
Java_com_example_jnidemo_NativeSecurityManager_isMapsContaminated(
        JNIEnv*, jobject) {
    return checkMapsContamination() ? JNI_TRUE : JNI_FALSE;
}

// --------------------------------------------------
// Méthode native 3 : getSecurityStatus() → int
// 0 = OK
// 1 = trace seule
// 2 = maps seules
// 3 = les deux signaux
// --------------------------------------------------
extern "C"
JNIEXPORT jint JNICALL
Java_com_example_jnidemo_NativeSecurityManager_getSecurityStatus(
        JNIEnv*, jobject) {

    bool traced = checkTracing();
    bool maps   = checkMapsContamination();

    if (traced && maps) {
        SEC_E("[STATUS] code 3 — double signal detecte");
        return 3;
    }
    if (traced) {
        SEC_E("[STATUS] code 1 — trace seule");
        return 1;
    }
    if (maps) {
        SEC_E("[STATUS] code 2 — maps contaminées");
        return 2;
    }
    SEC_I("[STATUS] code 0 — environnement sain");
    return 0;
}