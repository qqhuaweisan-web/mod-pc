#include "network.hpp"
#include <ws2tcpip.h>
#include <chrono>
#include <cstring>

namespace {
using Clock = std::chrono::steady_clock;
unsigned long long nowMs() {
    return static_cast<unsigned long long>(
        std::chrono::duration_cast<std::chrono::milliseconds>(Clock::now().time_since_epoch()).count());
}
constexpr unsigned short kDefaultPort = 27890;
constexpr unsigned long long kHeartbeatMs = 750;
constexpr unsigned long long kTimeoutMs = 5000;
}

bool LanNetwork::openSocket() {
    WSADATA data{};
    if (WSAStartup(MAKEWORD(2, 2), &data) != 0) return false;
    winsockStarted_ = true;
    socket_ = ::socket(AF_INET, SOCK_DGRAM, IPPROTO_UDP);
    if (socket_ == INVALID_SOCKET) { stop(); return false; }
    u_long nonBlocking = 1;
    if (ioctlsocket(socket_, FIONBIO, &nonBlocking) != 0) { stop(); return false; }
    return true;
}

bool LanNetwork::startHost() {
    stop();
    if (!openSocket()) { state_ = State::Error; return false; }
    sockaddr_in local{};
    local.sin_family = AF_INET;
    local.sin_addr.s_addr = htonl(INADDR_ANY);
    local.sin_port = htons(kDefaultPort);
    if (bind(socket_, reinterpret_cast<const sockaddr*>(&local), sizeof(local)) == SOCKET_ERROR) {
        stop(); state_ = State::Error; return false;
    }
    isHost_ = true;
    state_ = State::Hosting;
    lastPeerMs_ = nowMs();
    return true;
}

bool LanNetwork::joinHost(const std::string& address, unsigned short port) {
    stop();
    if (!openSocket()) { state_ = State::Error; return false; }
    peer_ = {};
    peer_.sin_family = AF_INET;
    peer_.sin_port = htons(port);
    if (inet_pton(AF_INET, address.c_str(), &peer_.sin_addr) != 1) {
        stop(); state_ = State::Error; return false;
    }
    hasPeer_ = true;
    isHost_ = false;
    state_ = State::Waiting;
    lastHelloMs_ = 0;
    return true;
}

void LanNetwork::sendTo(const char* message, const sockaddr_in& destination) {
    if (socket_ == INVALID_SOCKET) return;
    (void)sendto(socket_, message, static_cast<int>(std::strlen(message)), 0,
        reinterpret_cast<const sockaddr*>(&destination), static_cast<int>(sizeof(destination)));
}

bool LanNetwork::samePeer(const sockaddr_in& a, const sockaddr_in& b) const noexcept {
    return a.sin_family == b.sin_family && a.sin_port == b.sin_port && a.sin_addr.s_addr == b.sin_addr.s_addr;
}

void LanNetwork::poll() {
    if (socket_ == INVALID_SOCKET) return;
    const auto now = nowMs();
    char buffer[128]{};
    sockaddr_in from{};
    int fromLength = static_cast<int>(sizeof(from));

    for (;;) {
        const int received = recvfrom(socket_, buffer, static_cast<int>(sizeof(buffer) - 1), 0,
            reinterpret_cast<sockaddr*>(&from), &fromLength);
        if (received == SOCKET_ERROR) break;
        if (received <= 0) continue;
        buffer[received] = '\0';

        if (isHost_) {
            if (std::strcmp(buffer, "HELLO") == 0) {
                if (!hasPeer_ || samePeer(peer_, from)) {
                    peer_ = from;
                    hasPeer_ = true;
                    lastPeerMs_ = now;
                    state_ = State::Connected;
                    sendTo("WELCOME", peer_);
                }
            } else if (std::strcmp(buffer, "PING") == 0 && hasPeer_ && samePeer(peer_, from)) {
                lastPeerMs_ = now;
                sendTo("PONG", peer_);
                state_ = State::Connected;
            }
        } else if (hasPeer_ && samePeer(peer_, from)) {
            if (std::strcmp(buffer, "WELCOME") == 0) {
                state_ = State::Connected;
                lastPeerMs_ = now;
            } else if (std::strcmp(buffer, "PONG") == 0) {
                lastPeerMs_ = now;
                if (lastPingMs_ != 0) pingMs_ = static_cast<long>(now - lastPingMs_);
                state_ = State::Connected;
            }
        }
        fromLength = static_cast<int>(sizeof(from));
    }

    if (!isHost_ && hasPeer_) {
        if (state_ == State::Waiting && now - lastHelloMs_ >= 1000) {
            sendTo("HELLO", peer_);
            lastHelloMs_ = now;
        } else if (state_ == State::Connected && now - lastPingMs_ >= kHeartbeatMs) {
            sendTo("PING", peer_);
            lastPingMs_ = now;
        }
    }

    if (isHost_ && hasPeer_ && now - lastPeerMs_ > kTimeoutMs) {
        hasPeer_ = false;
        state_ = State::Hosting;
        pingMs_ = -1;
    }
    if (!isHost_ && state_ == State::Connected && now - lastPeerMs_ > kTimeoutMs) {
        state_ = State::Waiting;
        pingMs_ = -1;
        lastHelloMs_ = 0;
    }
}

void LanNetwork::stop() noexcept {
    if (socket_ != INVALID_SOCKET) { closesocket(socket_); socket_ = INVALID_SOCKET; }
    if (winsockStarted_) { WSACleanup(); winsockStarted_ = false; }
    isHost_ = false;
    hasPeer_ = false;
    peer_ = {};
    pingMs_ = -1;
    lastHelloMs_ = lastPingMs_ = lastPeerMs_ = 0;
    state_ = State::Offline;
}

const char* LanNetwork::stateText() const noexcept {
    switch (state_) {
        case State::Hosting: return "Hosting - waiting for player";
        case State::Waiting: return "Connecting to host";
        case State::Connected: return "Connected";
        case State::Error: return "Network error";
        default: return "Offline";
    }
}
