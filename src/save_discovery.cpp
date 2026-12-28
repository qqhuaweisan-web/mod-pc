#include "save_discovery.hpp"
#include <Windows.h>
#include <filesystem>
#include <algorithm>
#include <cwctype>
#include <cstdlib>

namespace fs = std::filesystem;
namespace {
std::wstring lower(std::wstring s) {
    std::transform(s.begin(), s.end(), s.begin(),
        [](wchar_t c) { return static_cast<wchar_t>(std::towlower(c)); });
    return s;
}
bool containsToken(const std::wstring& value) {
    const auto s = lower(value);
    return s.find(L"gta") != std::wstring::npos ||
           s.find(L"rockstar") != std::wstring::npos ||
           s.find(L"vodka") != std::wstring::npos ||
           s.find(L"vicehook") != std::wstring::npos ||
           s.find(L"grand theft auto") != std::wstring::npos;
}
bool candidateExtension(const fs::path& p) {
    const auto e = lower(p.extension().wstring());
    const auto n = lower(p.filename().wstring());
    return e == L".sav" || e == L".save" || e == L".dat" ||
           e == L".bin" || e == L".json" || e == L".xml" ||
           n.find(L"save") != std::wstring::npos ||
           n.find(L"profile") != std::wstring::npos;
}
void addRoot(std::vector<fs::path>& roots, const wchar_t* env) {
    wchar_t* value = nullptr;
    size_t length = 0;
    if (_wdupenv_s(&value, &length, env) == 0 && value) {
        if (*value) roots.emplace_back(value);
        free(value);
    }
}
}
SaveScanResult discoverSaveFiles() {
    SaveScanResult result;
    std::vector<fs::path> roots;
    addRoot(roots, L"USERPROFILE");
    addRoot(roots, L"APPDATA");
    addRoot(roots, L"LOCALAPPDATA");
    addRoot(roots, L"PROGRAMDATA");
    for (const auto& root : roots) {
        std::error_code ec;
        if (!fs::exists(root, ec) || !fs::is_directory(root, ec)) continue;
        ++result.rootsScanned;
        fs::recursive_directory_iterator it(root,
            fs::directory_options::skip_permission_denied, ec), end;
        for (; it != end; it.increment(ec)) {
            if (ec) { ec.clear(); continue; }
            const auto depth = it.depth();
            if (depth >= 6 && it->is_directory(ec)) it.disable_recursion_pending();
            if (!it->is_regular_file(ec)) continue;
            const auto path = it->path();
            if (!containsToken(path.parent_path().wstring()) || !candidateExtension(path)) continue;
            const auto size = it->file_size(ec);
            if (ec) { ec.clear(); continue; }
            if (size == 0 || size > 128ull * 1024ull * 1024ull) continue;
            result.candidates.push_back({path.wstring(), size});
            if (result.candidates.size() >= 256) { result.truncated = true; return result; }
        }
    }
    return result;
}
