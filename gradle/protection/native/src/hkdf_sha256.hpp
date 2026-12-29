#pragma once
#include <array>
#include <cstdint>
#include <span>

namespace genesis::protection {
bool hkdf_sha256(std::span<const std::uint8_t> input_key,
                 std::span<const std::uint8_t> salt,
                 std::span<const std::uint8_t> info,
                 std::array<std::uint8_t, 32>& output);
}
