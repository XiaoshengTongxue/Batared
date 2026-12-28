#include <jni.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>

/*
 * Runtime vault: second decryption stage for sealed assets/strings plus a
 * small instrumentation guard. Kept dependency-free so it builds for every
 * ABI with the NDK clang driver alone.
 */

static uint32_t step(uint32_t s) {
    s ^= s << 13;
    s ^= s >> 17;
    s ^= s << 5;
    return s;
}

__attribute__((visibility("default")))
JNIEXPORT void JNICALL Java_com_codex_xhsweb_Vault_mix(JNIEnv *env, jclass cls, jbyteArray data, jint salt) {
    (void) cls;
    if (data == NULL) return;
    jsize n = (*env)->GetArrayLength(env, data);
    if (n <= 0) return;
    jbyte *bytes = (*env)->GetByteArrayElements(env, data, NULL);
    if (bytes == NULL) return;
    uint32_t s = 0x9E3779B9u ^ ((uint32_t) salt * 0x85EBCA6Bu) ^ 0xA3C59AC3u;
    for (jsize i = 0; i < n; i++) {
        s = step(s);
        uint32_t k = s ^ (s >> 8) ^ (s >> 16) ^ (s >> 24);
        bytes[i] = (jbyte) ((uint8_t) bytes[i] ^ (uint8_t) (k + (uint32_t) i * 0x3Du));
    }
    (*env)->ReleaseByteArrayElements(env, data, bytes, 0);
}

static int maps_contains(const unsigned char *masked, size_t n) {
    char pat[32];
    if (n > sizeof(pat) - 1) n = sizeof(pat) - 1;
    for (size_t i = 0; i < n; i++) pat[i] = (char) (masked[i] ^ 0x5A);
    pat[n] = '\0';
    FILE *f = fopen("/proc/self/maps", "r");
    if (f == NULL) return 0;
    char line[512];
    int hit = 0;
    while (fgets(line, sizeof(line), f) != NULL) {
        if (strstr(line, pat) != NULL) {
            hit = 1;
            break;
        }
    }
    fclose(f);
    return hit;
}

static int traced(void) {
    FILE *f = fopen("/proc/self/status", "r");
    if (f == NULL) return 0;
    char line[256];
    int hit = 0;
    while (fgets(line, sizeof(line), f) != NULL) {
        if (strncmp(line, "TracerPid:", 10) == 0) {
            const char *p = line + 10;
            while (*p == ' ' || *p == '\t') p++;
            if (*p >= '1' && *p <= '9') hit = 1;
            break;
        }
    }
    fclose(f);
    return hit;
}

static const unsigned char P_FRIDA[] = {0x3C, 0x28, 0x33, 0x3E, 0x3B};
static const unsigned char P_GADGET[] = {0x3D, 0x3B, 0x3E, 0x3D, 0x3F, 0x2E};
static const unsigned char P_GUM[] = {0x3D, 0x2F, 0x37, 0x77, 0x30, 0x29, 0x77, 0x36, 0x35, 0x35, 0x2A};
static const unsigned char P_LINJ[] = {0x36, 0x33, 0x34, 0x30, 0x3F, 0x39, 0x2E, 0x35, 0x28};
static const unsigned char P_REF[] = {0x28, 0x3F, 0x74, 0x3C, 0x28, 0x33, 0x3E, 0x3B};
static const unsigned char P_XPOSED[] = {0x22, 0x2A, 0x35, 0x29, 0x3F, 0x3E};
static const unsigned char P_LSPD[] = {0x36, 0x33, 0x38, 0x36, 0x29, 0x2A, 0x3E};

__attribute__((visibility("default")))
JNIEXPORT jint JNICALL Java_com_codex_xhsweb_Vault_guard(JNIEnv *env, jclass cls) {
    (void) env;
    (void) cls;
    if (traced()) return 1;
    if (maps_contains(P_FRIDA, sizeof(P_FRIDA)) ||
        maps_contains(P_GADGET, sizeof(P_GADGET)) ||
        maps_contains(P_GUM, sizeof(P_GUM)) ||
        maps_contains(P_LINJ, sizeof(P_LINJ)) ||
        maps_contains(P_REF, sizeof(P_REF))) {
        return 2;
    }
    if (maps_contains(P_XPOSED, sizeof(P_XPOSED)) ||
        maps_contains(P_LSPD, sizeof(P_LSPD))) {
        return 3;
    }
    return 0;
}
