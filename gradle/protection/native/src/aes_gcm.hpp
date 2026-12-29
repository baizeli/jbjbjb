#pragma once
#include <array>
#include <cstdint>
#include <span>
#include <vector>
namespace genesis::protection {
bool decrypt_gcm(std::span<const std::uint8_t, 32> key,
                 std::span<const std::uint8_t, 12> nonce,
                 std::span<const std::uint8_t> aad,
                 std::span<const std::uint8_t> ciphertext_and_tag,
                 std::vector<std::uint8_t>& plaintext);
}

