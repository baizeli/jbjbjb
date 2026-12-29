#include <jni.h>
#include <array>
#include <cstdint>
#include <exception>
#include <vector>
#include "aes_gcm.hpp"
#include "hkdf_sha256.hpp"
#include "secure_zero.hpp"
#include "key.hpp"

using genesis::protection::secure_zero;
namespace {
struct SecretBuffer {
    std::vector<std::uint8_t> bytes;
    ~SecretBuffer() { secure_zero(bytes.data(), bytes.size()); }
};
void fail(JNIEnv* env, const char* message) {
    if (env->ExceptionCheck()) return;
    jclass type = env->FindClass("java/lang/SecurityException");
    if (type) env->ThrowNew(type, message);
}
std::uint32_t read_u32(const std::uint8_t* value) {
    return (std::uint32_t(value[0]) << 24) | (std::uint32_t(value[1]) << 16)
        | (std::uint32_t(value[2]) << 8) | value[3];
}
int hex_digit(char value) {
    if (value >= '0' && value <= '9') return value - '0';
    if (value >= 'a' && value <= 'f') return value - 'a' + 10;
    return -1;
}
bool matches_build_id(std::span<const std::uint8_t, 16> value) {
    for (std::size_t i = 0; i < value.size(); ++i) {
        const int high = hex_digit(GENESIS_BUILD_ID[i * 2]);
        const int low = hex_digit(GENESIS_BUILD_ID[i * 2 + 1]);
        if (high < 0 || low < 0 || value[i] != static_cast<std::uint8_t>((high << 4) | low)) return false;
    }
    return GENESIS_BUILD_ID[32] == '\0';
}
jint protocol_version(JNIEnv*, jclass) { return 2; }
jstring build_id(JNIEnv* env, jclass) { return env->NewStringUTF(GENESIS_BUILD_ID); }
jbyteArray decrypt(JNIEnv* env, jclass, jbyteArray aad, jbyteArray payload) {
    if (!aad || !payload) { fail(env, "missing protected record"); return nullptr; }
    const jsize aad_size = env->GetArrayLength(aad);
    const jsize payload_size = env->GetArrayLength(payload);
    if (aad_size <= 0 || aad_size > 256 * 1024 || payload_size < 32 || payload_size > 64 * 1024 * 1024 + 16) {
        fail(env, "invalid protected record size"); return nullptr;
    }
    try {
        SecretBuffer input, auth, output, key;
        input.bytes.resize(payload_size);
        auth.bytes.resize(aad_size);
        key.bytes.resize(32);
        env->GetByteArrayRegion(payload, 0, payload_size, reinterpret_cast<jbyte*>(input.bytes.data()));
        env->GetByteArrayRegion(aad, 0, aad_size, reinterpret_cast<jbyte*>(auth.bytes.data()));
        if (env->ExceptionCheck()) return nullptr;
        auto& b = input.bytes;
        const std::uint32_t size = read_u32(b.data() + 12);
        if (size != b.size() - 16 || size < 16) { fail(env, "invalid ciphertext length"); return nullptr; }
        // Fragment masking raises extraction cost; it cannot hide a key from a determined operator.
        for (std::size_t word = 0; word < 4; ++word) {
            volatile std::uint64_t fragment = GENESIS_KEY_FRAGMENTS[word];
            volatile std::uint64_t mask = GENESIS_KEY_MASKS[word];
            std::uint64_t value = fragment ^ mask;
            for (std::size_t byte = 0; byte < 8; ++byte) key.bytes[word * 8 + byte] = (value >> (byte * 8)) & 0xff;
            secure_zero(&value, sizeof(value));
        }
        const bool class_aad = auth.bytes.size() >= 4
            && auth.bytes[0] == 0x47 && auth.bytes[1] == 0x47
            && auth.bytes[2] == 0x43 && auth.bytes[3] == 0x50;
        std::uint32_t expected_plain_size = 0;
        if (class_aad) {
            // Fixed GGC v2 AAD: header/build/container/class/salt/index/version/sizes/hash.
            if (auth.bytes.size() != 132 || auth.bytes[4] != 0 || auth.bytes[5] != 2
                    || auth.bytes[90] != 0 || auth.bytes[91] != 61
                    || !matches_build_id(std::span<const std::uint8_t, 16>(auth.bytes.data() + 6, 16))) {
                fail(env, "invalid protected class metadata"); return nullptr;
            }
            expected_plain_size = read_u32(auth.bytes.data() + 92);
            const std::uint32_t expected_cipher_size = read_u32(auth.bytes.data() + 96);
            if (expected_plain_size > 64 * 1024 * 1024 - 16
                    || expected_cipher_size != size || expected_plain_size + 16 != expected_cipher_size) {
                fail(env, "protected class size binding mismatch"); return nullptr;
            }
            std::vector<std::uint8_t> info;
            info.reserve(58);
            info.insert(info.end(), {0x47, 0x47, 0x4b, 0x49, 0x00, 0x02});
            info.insert(info.end(), auth.bytes.begin() + 6, auth.bytes.begin() + 54);
            info.insert(info.end(), auth.bytes.begin() + 86, auth.bytes.begin() + 90);
            std::array<std::uint8_t, 32> derived{};
            const bool derived_ok = genesis::protection::hkdf_sha256(
                    key.bytes, std::span<const std::uint8_t>(auth.bytes.data() + 54, 32), info, derived);
            secure_zero(info.data(), info.size());
            if (!derived_ok) { fail(env, "class key derivation failed"); return nullptr; }
            secure_zero(key.bytes.data(), key.bytes.size());
            key.bytes.assign(derived.begin(), derived.end());
            secure_zero(derived.data(), derived.size());
        }
        if (!genesis::protection::decrypt_gcm(
                std::span<const std::uint8_t, 32>(key.bytes.data(), 32),
                std::span<const std::uint8_t, 12>(b.data(), 12), auth.bytes,
                std::span<const std::uint8_t>(b.data() + 16, size), output.bytes)) {
            fail(env, "protected record authentication failed"); return nullptr;
        }
        if (class_aad && output.bytes.size() != expected_plain_size) {
            fail(env, "protected class plaintext size mismatch"); return nullptr;
        }
        jbyteArray result = env->NewByteArray(static_cast<jsize>(output.bytes.size()));
        if (result) env->SetByteArrayRegion(result, 0, static_cast<jsize>(output.bytes.size()),
            reinterpret_cast<const jbyte*>(output.bytes.data()));
        return result;
    } catch (const std::exception&) {
        fail(env, "Native protection processing failed"); return nullptr;
    } catch (...) {
        fail(env, "unexpected Native protection failure"); return nullptr;
    }
}
}
extern "C" JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void*) {
    JNIEnv* env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_8) != JNI_OK) return JNI_ERR;
    jclass type = env->FindClass("miku/united_as_one/core/protection/NativeClassDecryptor");
    if (!type) return JNI_ERR;
    JNINativeMethod methods[] = {
        {const_cast<char*>("protocolVersion"), const_cast<char*>("()I"), reinterpret_cast<void*>(protocol_version)},
        {const_cast<char*>("buildId"), const_cast<char*>("()Ljava/lang/String;"), reinterpret_cast<void*>(build_id)},
        {const_cast<char*>("decrypt"), const_cast<char*>("([B[B)[B"), reinterpret_cast<void*>(decrypt)}
    };
    const int result = env->RegisterNatives(type, methods, 3);
    env->DeleteLocalRef(type);
    return result == 0 ? JNI_VERSION_1_8 : JNI_ERR;
}
