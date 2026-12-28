#pragma once
#include <string>
#include <vector>

struct SaveCandidate {
    std::wstring path;
    unsigned long long size = 0;
};

struct SaveScanResult {
    std::vector<SaveCandidate> candidates;
    unsigned int rootsScanned = 0;
    bool truncated = false;
};

// Read-only discovery. It never opens a candidate for writing or changes save data.
SaveScanResult discoverSaveFiles();
