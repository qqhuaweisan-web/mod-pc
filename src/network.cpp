#include "network.hpp"
#include <ws2tcpip.h>
#include <iphlpapi.h>
#include <ipifcons.h>
#include <vector>
#include <chrono>
#include <cmath>
#include <cstring>
namespace {
using Clock = std::chrono::steady_clock;
unsigned long long nowMs() {
    return static_cast<unsigned long long>(std::chrono::duration_cast<std::chrono::milliseconds>(Clock::now().time_since_epoch()).count());
}
constexpr unsigned short kDefaultPort = 27890;
constexpr unsigned long long kHeartbeatMs = 750, kTimeoutMs = 5000, kDiscoveryIntervalMs = 1000, kDiscoveryTimeoutMs = 15000, kHandshakeTimeoutMs = 10000;
constexpr char kDiscover[] = "VICEMP_DISCOVER_V1";
constexpr char kHostResponse[] = "VICEMP_HOST_V1";
constexpr char kHostBusy[] = "VICEMP_BUSY_V1";
#pragma pack(push, 1)
struct PlayerPacket { char magic[4]; std::uint32_t sequence; float x, y, z, heading; std::uint16_t health; std::uint8_t actionFlags; };
#pragma pack(pop)
constexpr char kPlayerPacketMagic[4] = {'V', 'M', 'P', '1'};
}
bool isValidLanPlayerState(const LanPlayerState& state) noexcept {
    return std::isfinite(state.x) && std::isfinite(state.y) &&
        std::isfinite(state.z) && std::isfinite(state.heading) &&
        std::fabs(state.x) < 100000.0f && std::fabs(state.y) < 100000.0f &&
        std::fabs(state.z) < 100000.0f && std::fabs(state.heading) <= 360.0f &&
        state.health <= 1000u &&
        (state.actionFlags & static_cast<std::uint8_t>(~0x07u)) == 0;
}
bool LanNetwork::openSocket() {
    WSADATA data{};
    if (WSAStartup(MAKEWORD(2, 2), &data) != 0) return false;
    winsockStarted_ = true;
    socket_ = ::socket(AF_INET, SOCK_DGRAM, IPPROTO_UDP);
    if (socket_ == INVALID_SOCKET) { stop(); return false; }
    u_long nonBlocking = 1;
    if (ioctlsocket(socket_, FIONBIO, &nonBlocking) != 0) { stop(); return false; }
    BOOL broadcast = TRUE;
    if (setsockopt(socket_, SOL_SOCKET, SO_BROADCAST, reinterpret_cast<const char*>(&broadcast), sizeof(broadcast)) == SOCKET_ERROR) { stop(); return false; }
    return true;
}
bool LanNetwork::startHost() {
    stop();
    if (!openSocket()) { state_ = State::Error; return false; }
    sockaddr_in local{}; local.sin_family = AF_INET; local.sin_addr.s_addr = htonl(INADDR_ANY); local.sin_port = htons(kDefaultPort);
    if (bind(socket_, reinterpret_cast<const sockaddr*>(&local), sizeof(local)) == SOCKET_ERROR) { stop(); state_ = State::Error; return false; }
    isHost_ = true; state_ = State::Hosting; lastPeerMs_ = nowMs(); return true;
}
bool LanNetwork::discoverHost(unsigned short port) {
    stop();
    if (!openSocket()) { state_ = State::Error; return false; }
    sockaddr_in local{}; local.sin_family = AF_INET; local.sin_addr.s_addr = htonl(INADDR_ANY); local.sin_port = htons(0);
    if (bind(socket_, reinterpret_cast<const sockaddr*>(&local), sizeof(local)) == SOCKET_ERROR) { stop(); state_ = State::Error; return false; }
    broadcasts_.clear();
    ULONG bytes = 16 * 1024;
    std::vector<unsigned char> adapterBuffer(bytes);
    ULONG flags = GAA_FLAG_SKIP_ANYCAST | GAA_FLAG_SKIP_MULTICAST | GAA_FLAG_SKIP_DNS_SERVER;
    ULONG result = GetAdaptersAddresses(AF_INET, flags, nullptr,
        reinterpret_cast<IP_ADAPTER_ADDRESSES*>(adapterBuffer.data()), &bytes);
    if (result == ERROR_BUFFER_OVERFLOW) {
        adapterBuffer.resize(bytes);
        result = GetAdaptersAddresses(AF_INET, flags, nullptr,
            reinterpret_cast<IP_ADAPTER_ADDRESSES*>(adapterBuffer.data()), &bytes);
    }
    if (result == NO_ERROR) {
        auto* adapter = reinterpret_cast<IP_ADAPTER_ADDRESSES*>(adapterBuffer.data());
        for (; adapter; adapter = adapter->Next) {
            if (adapter->OperStatus != IfOperStatusUp || adapter->IfType == IF_TYPE_SOFTWARE_LOOPBACK) continue;
            for (auto* unicast = adapter->FirstUnicastAddress; unicast; unicast = unicast->Next) {
                if (!unicast->Address.lpSockaddr || unicast->Address.lpSockaddr->sa_family != AF_INET) continue;
                const auto* localAddress = reinterpret_cast<const sockaddr_in*>(unicast->Address.lpSockaddr);
                const std::uint32_t ip = ntohl(localAddress->sin_addr.s_addr);
                const unsigned prefix = unicast->OnLinkPrefixLength;
                if (ip == 0 || (ip >> 24) == 127 || (ip >> 28) == 0xE || prefix >= 31) continue;
                const std::uint32_t mask = prefix == 0 ? 0u : (0xFFFFFFFFu << (32 - prefix));
                sockaddr_in target{};
                target.sin_family = AF_INET;
                target.sin_port = htons(port);
                target.sin_addr.s_addr = htonl(ip | ~mask);
                bool duplicate = false;
                for (const auto& existing : broadcasts_)
                    if (existing.sin_addr.s_addr == target.sin_addr.s_addr) { duplicate = true; break; }
                if (!duplicate) broadcasts_.push_back(target);
            }
        }
    }
    sockaddr_in limitedBroadcast{};
    limitedBroadcast.sin_family = AF_INET;
    limitedBroadcast.sin_port = htons(port);
    limitedBroadcast.sin_addr.s_addr = htonl(INADDR_BROADCAST);
    broadcasts_.push_back(limitedBroadcast);
    isHost_ = false; hasPeer_ = false; state_ = State::Searching; discoveryStartedMs_ = 0; lastDiscoveryMs_ = 0; return true;
}
bool LanNetwork::joinHost(const std::string& address, unsigned short port) {
    stop();
    if (!openSocket()) { state_ = State::Error; return false; }
    peer_ = {}; peer_.sin_family = AF_INET; peer_.sin_port = htons(port);
    if (inet_pton(AF_INET, address.c_str(), &peer_.sin_addr) != 1) { stop(); state_ = State::Error; return false; }
    hasPeer_ = true; isHost_ = false; state_ = State::Waiting; lastHelloMs_ = 0; handshakeStartedMs_ = nowMs(); return true;
}
void LanNetwork::sendTo(const char* message, const sockaddr_in& destination) {
    if (socket_ != INVALID_SOCKET) (void)sendto(socket_, message, static_cast<int>(std::strlen(message)), 0, reinterpret_cast<const sockaddr*>(&destination), static_cast<int>(sizeof(destination)));
}
void LanNetwork::sendPlayerState(const LanPlayerState& state) {
    if (socket_ == INVALID_SOCKET || state_ != State::Connected || !hasPeer_ || !state.valid || !isValidLanPlayerState(state)) return;
    PlayerPacket packet{}; std::memcpy(packet.magic, kPlayerPacketMagic, sizeof(packet.magic));
    packet.sequence = nextSequence_++; packet.x = state.x; packet.y = state.y; packet.z = state.z; packet.heading = state.heading;
    packet.health = state.health; packet.actionFlags = state.actionFlags;
    (void)sendto(socket_, reinterpret_cast<const char*>(&packet), static_cast<int>(sizeof(packet)), 0, reinterpret_cast<const sockaddr*>(&peer_), static_cast<int>(sizeof(peer_)));
}
bool LanNetwork::getRemotePlayerState(LanPlayerState& state) const noexcept {
    if (!remotePlayer_.valid || nowMs() - lastRemoteStateMs_ > kTimeoutMs) return false;
    state = remotePlayer_; return true;
}
bool LanNetwork::samePeer(const sockaddr_in& a, const sockaddr_in& b) const noexcept {
    return a.sin_family == b.sin_family && a.sin_port == b.sin_port && a.sin_addr.s_addr == b.sin_addr.s_addr;
}
void LanNetwork::poll() {
    if (socket_ == INVALID_SOCKET) return;
    const auto now = nowMs(); char buffer[128]{}; sockaddr_in from{}; int fromLength = static_cast<int>(sizeof(from));
    for (;;) {
        const int received = recvfrom(socket_, buffer, static_cast<int>(sizeof(buffer) - 1), 0, reinterpret_cast<sockaddr*>(&from), &fromLength);
        if (received == SOCKET_ERROR) break;
        if (received <= 0) continue;
        if (received == static_cast<int>(sizeof(PlayerPacket))) {
            PlayerPacket packet{}; std::memcpy(&packet, buffer, sizeof(packet));
            LanPlayerState decoded{};
            decoded.x = packet.x; decoded.y = packet.y; decoded.z = packet.z; decoded.heading = packet.heading;
            decoded.health = packet.health; decoded.actionFlags = packet.actionFlags;
            const bool correctPeer = hasPeer_ && samePeer(peer_, from);
            const bool validPacket = std::memcmp(packet.magic, kPlayerPacketMagic, sizeof(packet.magic)) == 0 &&
                isValidLanPlayerState(decoded);
            if (correctPeer && validPacket && packet.sequence > remotePlayer_.sequence) {
                remotePlayer_.x = decoded.x; remotePlayer_.y = decoded.y; remotePlayer_.z = decoded.z; remotePlayer_.heading = decoded.heading;
                remotePlayer_.health = decoded.health; remotePlayer_.actionFlags = decoded.actionFlags;
                remotePlayer_.sequence = packet.sequence; remotePlayer_.valid = true; lastRemoteStateMs_ = now; lastPeerMs_ = now;
            }
            fromLength = static_cast<int>(sizeof(from)); continue;
        }
        buffer[received] = '\0';
        if (isHost_) {
            if (std::strcmp(buffer, kDiscover) == 0) sendTo(kHostResponse, from);
            else if (std::strcmp(buffer, "HELLO") == 0) {
                if (!hasPeer_ || samePeer(peer_, from)) {
                    peer_ = from; hasPeer_ = true; lastPeerMs_ = now; state_ = State::Connected; sendTo("WELCOME", peer_);
                } else {
                    sendTo(kHostBusy, from);
                }
            } else if (std::strcmp(buffer, "PING") == 0 && hasPeer_ && samePeer(peer_, from)) {
                lastPeerMs_ = now; sendTo("PONG", peer_); state_ = State::Connected;
            } else if (std::strcmp(buffer, "PONG") == 0 && hasPeer_ && samePeer(peer_, from)) {
                lastPeerMs_ = now; if (lastPingMs_ != 0) pingMs_ = static_cast<long>(now - lastPingMs_);
            }
        } else if (state_ == State::Searching && std::strcmp(buffer, kHostResponse) == 0) {
            peer_ = from; hasPeer_ = true; state_ = State::Waiting; lastHelloMs_ = 0; handshakeStartedMs_ = now; sendTo("HELLO", peer_); lastHelloMs_ = now;
        } else if (hasPeer_ && samePeer(peer_, from)) {
            if (std::strcmp(buffer, "WELCOME") == 0) { state_ = State::Connected; lastPeerMs_ = now; handshakeStartedMs_ = 0; }
            else if (std::strcmp(buffer, kHostBusy) == 0) { state_ = State::Error; hostBusy_ = true; hasPeer_ = false; remotePlayer_ = {}; pingMs_ = -1; handshakeStartedMs_ = 0; }
            else if (std::strcmp(buffer, "PING") == 0) {
                lastPeerMs_ = now; sendTo("PONG", peer_);
            } else if (std::strcmp(buffer, "PONG") == 0) {
                lastPeerMs_ = now; if (lastPingMs_ != 0) pingMs_ = static_cast<long>(now - lastPingMs_); state_ = State::Connected;
            }
        }
        fromLength = static_cast<int>(sizeof(from));
    }
    if (!isHost_ && state_ == State::Searching) {
        if (discoveryStartedMs_ == 0) discoveryStartedMs_ = now;
        if (now - lastDiscoveryMs_ >= kDiscoveryIntervalMs) { for (const auto& destination : broadcasts_) sendTo(kDiscover, destination); lastDiscoveryMs_ = now; }
        if (now - discoveryStartedMs_ > kDiscoveryTimeoutMs) state_ = State::Error;
    } else if (!isHost_ && hasPeer_) {
        if (state_ == State::Waiting && now - handshakeStartedMs_ > kHandshakeTimeoutMs) { state_ = State::Error; hasPeer_ = false; remotePlayer_ = {}; pingMs_ = -1; }
        else if (state_ == State::Waiting && now - lastHelloMs_ >= 1000) { sendTo("HELLO", peer_); lastHelloMs_ = now; }
        else if (state_ == State::Connected && now - lastPingMs_ >= kHeartbeatMs) { sendTo("PING", peer_); lastPingMs_ = now; }
    }
    if (isHost_ && hasPeer_ && state_ == State::Connected && now - lastPingMs_ >= kHeartbeatMs) {
        sendTo("PING", peer_);
        lastPingMs_ = now;
    }
    if (isHost_ && hasPeer_ && now - lastPeerMs_ > kTimeoutMs) { hasPeer_ = false; remotePlayer_ = {}; state_ = State::Hosting; pingMs_ = -1; }
    if (!isHost_ && state_ == State::Connected && now - lastPeerMs_ > kTimeoutMs) { state_ = State::Waiting; remotePlayer_ = {}; pingMs_ = -1; lastHelloMs_ = 0; handshakeStartedMs_ = now; }
}
void LanNetwork::stop() noexcept {
    if (socket_ != INVALID_SOCKET) { closesocket(socket_); socket_ = INVALID_SOCKET; }
    if (winsockStarted_) { WSACleanup(); winsockStarted_ = false; }
    isHost_ = false; hasPeer_ = false; hostBusy_ = false; peer_ = {}; broadcasts_.clear(); remotePlayer_ = {}; nextSequence_ = 1; lastRemoteStateMs_ = 0;
    pingMs_ = -1; lastHelloMs_ = lastPingMs_ = lastPeerMs_ = 0; lastDiscoveryMs_ = discoveryStartedMs_ = handshakeStartedMs_ = 0; state_ = State::Offline;
}
const char* LanNetwork::stateText() const noexcept {
    switch (state_) {
        case State::Hosting: return "Hosting - waiting for player";
        case State::Searching: return "Searching local network";
        case State::Waiting: return "Found host - connecting";
        case State::Connected: return "Connected";
        case State::Error: return hostBusy_ ? "Host busy - one player connected" : "Host not found / connection failed";
        default: return "Offline";
    }
}
