#include "hkdf_sha256.hpp"
#include "secure_zero.hpp"
#include <array>
#include <vector>
#ifdef _WIN32
#include <windows.h>
#include <bcrypt.h>
#else
#include <openssl/evp.h>
#include <openssl/hmac.h>
#endif

namespace genesis::protection {
namespace {
bool hmac_sha256(std::span<const std::uint8_t> key, std::span<const std::uint8_t> data,
                 std::array<std::uint8_t, 32>& output) {
#ifdef _WIN32
    BCRYPT_ALG_HANDLE algorithm = nullptr;
    BCRYPT_HASH_HANDLE hash = nullptr;
    DWORD object_size = 0, result_size = 0;
    std::vector<std::uint8_t> object;
    bool ok = BCryptOpenAlgorithmProvider(&algorithm, BCRYPT_SHA256_ALGORITHM, nullptr,
                    BCRYPT_ALG_HANDLE_HMAC_FLAG) >= 0
        && BCryptGetProperty(algorithm, BCRYPT_OBJECT_LENGTH,
                    reinterpret_cast<PUCHAR>(&object_size), sizeof(object_size), &result_size, 0) >= 0;
    if (ok) {
        object.resize(object_size);
        ok = BCryptCreateHash(algorithm, &hash, object.data(), object_size,
                    const_cast<PUCHAR>(key.data()), static_cast<ULONG>(key.size()), 0) >= 0
            && BCryptHashData(hash, const_cast<PUCHAR>(data.data()), static_cast<ULONG>(data.size()), 0) >= 0
            && BCryptFinishHash(hash, output.data(), static_cast<ULONG>(output.size()), 0) >= 0;
    }
    if (hash) BCryptDestroyHash(hash);
    if (algorithm) BCryptCloseAlgorithmProvider(algorithm, 0);
    secure_zero(object.data(), object.size());
    return ok;
#else
    unsigned int length = 0;
    return HMAC(EVP_sha256(), key.data(), static_cast<int>(key.size()), data.data(), data.size(),
                output.data(), &length) != nullptr && length == output.size();
#endif
}
}

bool hkdf_sha256(std::span<const std::uint8_t> input_key,
                 std::span<const std::uint8_t> salt,
                 std::span<const std::uint8_t> info,
                 std::array<std::uint8_t, 32>& output) {
    if (input_key.empty() || salt.empty()) return false;
    std::array<std::uint8_t, 32> prk{};
    std::vector<std::uint8_t> expand(info.begin(), info.end());
    expand.push_back(1);
    const bool ok = hmac_sha256(salt, input_key, prk) && hmac_sha256(prk, expand, output);
    secure_zero(prk.data(), prk.size());
    secure_zero(expand.data(), expand.size());
    if (!ok) secure_zero(output.data(), output.size());
    return ok;
}
}
