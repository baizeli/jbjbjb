#include "aes_gcm.hpp"
#include "secure_zero.hpp"
#include <limits>
#ifdef _WIN32
#include <windows.h>
#include <bcrypt.h>
#else
#include <openssl/evp.h>
#endif

namespace genesis::protection {
bool decrypt_gcm(std::span<const std::uint8_t, 32> key,
                 std::span<const std::uint8_t, 12> nonce,
                 std::span<const std::uint8_t> aad,
                 std::span<const std::uint8_t> input,
                 std::vector<std::uint8_t>& plaintext) {
    if (!plaintext.empty()) secure_zero(plaintext.data(), plaintext.size());
    plaintext.clear();
    if (input.size() < 16 || input.size() > 64 * 1024 * 1024 || aad.size() > 256 * 1024) return false;
    const auto size = input.size() - 16;
    // EVP may write to the output even for an empty plaintext.
    plaintext.resize(size + 16);
    bool ok = false;
#ifdef _WIN32
    BCRYPT_ALG_HANDLE algorithm = nullptr;
    BCRYPT_KEY_HANDLE handle = nullptr;
    if (BCryptOpenAlgorithmProvider(&algorithm, BCRYPT_AES_ALGORITHM, nullptr, 0) >= 0) {
        if (BCryptSetProperty(algorithm, BCRYPT_CHAINING_MODE,
                reinterpret_cast<PUCHAR>(const_cast<wchar_t*>(BCRYPT_CHAIN_MODE_GCM)),
                sizeof(BCRYPT_CHAIN_MODE_GCM), 0) >= 0
            && BCryptGenerateSymmetricKey(algorithm, &handle, nullptr, 0,
                const_cast<PUCHAR>(key.data()), 32, 0) >= 0) {
            BCRYPT_AUTHENTICATED_CIPHER_MODE_INFO info;
            BCRYPT_INIT_AUTH_MODE_INFO(info);
            info.pbNonce = const_cast<PUCHAR>(nonce.data());
            info.cbNonce = 12;
            info.pbAuthData = const_cast<PUCHAR>(aad.data());
            info.cbAuthData = static_cast<ULONG>(aad.size());
            info.pbTag = const_cast<PUCHAR>(input.data() + size);
            info.cbTag = 16;
            ULONG written = 0;
            ok = BCryptDecrypt(handle, const_cast<PUCHAR>(input.data()), static_cast<ULONG>(size),
                &info, nullptr, 0, plaintext.data(), static_cast<ULONG>(plaintext.size()), &written, 0) >= 0
                && written == size;
        }
    }
    if (handle) BCryptDestroyKey(handle);
    if (algorithm) BCryptCloseAlgorithmProvider(algorithm, 0);
#else
    EVP_CIPHER_CTX* context = EVP_CIPHER_CTX_new();
    if (context) {
        int length = 0, written = 0, tail = 0;
        ok = EVP_DecryptInit_ex(context, EVP_aes_256_gcm(), nullptr, nullptr, nullptr) == 1
            && EVP_CIPHER_CTX_ctrl(context, EVP_CTRL_GCM_SET_IVLEN, 12, nullptr) == 1
            && EVP_DecryptInit_ex(context, nullptr, nullptr, key.data(), nonce.data()) == 1
            && EVP_DecryptUpdate(context, nullptr, &length, aad.data(), static_cast<int>(aad.size())) == 1
            && EVP_DecryptUpdate(context, plaintext.data(), &written, input.data(), static_cast<int>(size)) == 1
            && EVP_CIPHER_CTX_ctrl(context, EVP_CTRL_GCM_SET_TAG, 16, const_cast<std::uint8_t*>(input.data() + size)) == 1
            && EVP_DecryptFinal_ex(context, plaintext.data() + written, &tail) == 1
            && static_cast<std::size_t>(written + tail) == size;
        EVP_CIPHER_CTX_free(context);
    }
#endif
    if (!ok) { secure_zero(plaintext.data(), plaintext.size()); plaintext.clear(); }
    else plaintext.resize(size);
    return ok;
}
}

