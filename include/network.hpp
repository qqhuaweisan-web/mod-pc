#pragma once
#include <winsock2.h>
#include <string>

class LanNetwork {
public:
    enum class State : int { Offline = 0, Hosting = 1, Searching = 2, Waiting = 3, Connected = 4, Error = 5 };

    bool startHost();
    bool discoverHost(unsigned short port = 27890);
    bool joinHost(const std::string& address, unsigned short port);
    void poll();
    void stop() noexcept;

    State state() const noexcept { return state_; }
    long pingMs() const noexcept { return pingMs_; }
    const char* stateText() const noexcept;

private:
    bool openSocket();
    void sendTo(const char* message, const sockaddr_in& destination);
    bool samePeer(const sockaddr_in& a, const sockaddr_in& b) const noexcept;

    SOCKET socket_ = INVALID_SOCKET;
    bool winsockStarted_ = false;
    bool isHost_ = false;
    bool hasPeer_ = false;
    sockaddr_in peer_{};
    sockaddr_in broadcast_{};
    State state_ = State::Offline;
    long pingMs_ = -1;
    unsigned long long lastHelloMs_ = 0;
    unsigned long long lastPingMs_ = 0;
    unsigned long long lastPeerMs_ = 0;
    unsigned long long lastDiscoveryMs_ = 0;
    unsigned long long discoveryStartedMs_ = 0;
};
