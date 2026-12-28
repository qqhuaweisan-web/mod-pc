#include "compat.hpp"
#include <iostream>

int main() {
    if (isSupportedViceHookVersionValue(0x001463u)) {
        std::cerr << "FAIL: ViceHook 0.20.99 must be rejected\\n";
        return 1;
    }
    if (!isSupportedViceHookVersionValue(0x001500u)) {
        std::cerr << "FAIL: ViceHook 0.21.0 must be accepted\\n";
        return 2;
    }
    if (!isSupportedViceHookVersionValue(0x002500u) ||
        !isSupportedViceHookVersionValue(0x010000u)) {
        std::cerr << "FAIL: newer ViceHook versions must remain accepted\\n";
        return 3;
    }
    if (isSupportedViceHookVersionValue(0x000A01u)) {
        std::cerr << "FAIL: ViceHook 0.10.1 must be rejected\\n";
        return 4;
    }
    std::cout << "PASS: ViceHook minimum version 0.21.0 and forward compatibility\\n";
    return 0;
}
