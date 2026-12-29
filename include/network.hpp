#pragma once
#include <winsock2.h>
#include <cstdint>
#include <string>
#include <vector>
struct LanPlayerState {
    float x = 0.0f, y = 0.0f, z = 0.0f, heading = 0.0f;
    std::uint16_t health = 200;
    std::uint8_t actionFlags = 0; // bit 0 running, bit 1 sprinting, bit 2 jumping
    std::uint32_t sequence = 0;
    bool valid = false;
};
bool isValidLanPlayerState(const LanPlayerState& state) noexcept;
class LanNetwork {
public:
    enum class State : int { Offline = 0, Hosting = 1, Searching = 2, Waiting = 3, Connected = 4, Error = 5 };
    bool startHost();
    bool discoverHost(unsigned short port = 27890);
    bool joinHost(const std::string& address, unsigned short port);
    void poll();
    void stop() noexcept;
    void sendPlayerState(const LanPlayerState& state);
    bool getRemotePlayerState(LanPlayerState& state) const noexcept;
    State state() const noexcept { return state_; }
    long pingMs() const noexcept { return pingMs_; }
    bool hostBusy() const noexcept { return hostBusy_; }
    const char* stateText() const noexcept;
private:
    bool openSocket();
    void sendTo(const char* message, const sockaddr_in& destination);
    bool samePeer(const sockaddr_in& a, const sockaddr_in& b) const noexcept;
    SOCKET socket_ = INVALID_SOCKET;
    bool winsockStarted_ = false, isHost_ = false, hasPeer_ = false, hostBusy_ = false;
    sockaddr_in peer_{};
    std::vector<sockaddr_in> broadcasts_;
    State state_ = State::Offline;
    long pingMs_ = -1;
    unsigned long long lastHelloMs_ = 0, lastPingMs_ = 0, lastPeerMs_ = 0;
    unsigned long long lastDiscoveryMs_ = 0, discoveryStartedMs_ = 0, handshakeStartedMs_ = 0;
    LanPlayerState remotePlayer_{};
    std::uint32_t nextSequence_ = 1;
    unsigned long long lastRemoteStateMs_ = 0;
};
