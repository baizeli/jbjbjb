#include "aes_gcm.hpp"
#include <array>
#include <iostream>
#include <vector>

int main() {
    // NIST AES-256-GCM: all-zero 256-bit key, 96-bit IV, 16-byte zero plaintext, empty AAD.
    std::array<std::uint8_t,32> key{};
    std::array<std::uint8_t,12> nonce{};
    std::vector<std::uint8_t> input = {
        0xce,0xa7,0x40,0x3d,0x4d,0x60,0x6b,0x6e,0x07,0x4e,0xc5,0xd3,0xba,0xf3,0x9d,0x18,
        0xd0,0xd1,0xc8,0xa7,0x99,0x99,0x6b,0xf0,0x26,0x5b,0x98,0xb5,0xd4,0x8a,0xb9,0x19 };
    std::vector<std::uint8_t> output;
    if (!genesis::protection::decrypt_gcm(key, nonce, {}, input, output)
            || output != std::vector<std::uint8_t>(16, 0)) return 1;
    input.back() ^= 1;
    if (genesis::protection::decrypt_gcm(key, nonce, {}, input, output) || !output.empty()) return 2;
    input.back() ^= 1;
    std::array<std::uint8_t,1> aad{1};
    if (genesis::protection::decrypt_gcm(key, nonce, aad, input, output) || !output.empty()) return 3;
    key[0] = 1;
    if (genesis::protection::decrypt_gcm(key, nonce, {}, input, output) || !output.empty()) return 4;
    std::cout << "NIST_VECTOR_OK TAMPER_REJECTED WRONG_AAD_REJECTED WRONG_KEY_REJECTED\n";
    return 0;
}

