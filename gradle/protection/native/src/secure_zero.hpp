#pragma once
#include <cstddef>

namespace genesis::protection {
inline void secure_zero(void* ptr, std::size_t size) noexcept {
    volatile unsigned char* p = static_cast<volatile unsigned char*>(ptr);
    if (p) while (size--) *p++ = 0;
}
}

