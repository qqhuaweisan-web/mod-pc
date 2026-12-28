#pragma once
#include <cstdint>

// ViceHook encodes its version as 0xMMmmpp (major, minor, patch).
constexpr std::uint32_t kMinimumViceHookVersion = 0x001500u; // 0.21.0
constexpr bool isSupportedViceHookVersionValue(std::uint32_t version) noexcept {
    return version >= kMinimumViceHookVersion;
}
