#include "network.hpp"
#include <chrono>
#include <cmath>
#include <iostream>
#include <limits>
#include <thread>

static bool floatClose(float a, float b) { return std::fabs(a-b) < 0.01f; }

int main() {
    LanPlayerState validState{};
    if (!isValidLanPlayerState(validState)) {
        std::cerr << "FAIL: default player state should be valid\n";
        return 20;
    }
    LanPlayerState invalidState = validState;
    invalidState.x = std::numeric_limits<float>::quiet_NaN();
    if (isValidLanPlayerState(invalidState)) {
        std::cerr << "FAIL: non-finite position was accepted\n";
        return 21;
    }
    invalidState = validState; invalidState.heading = 361.0f;
    if (isValidLanPlayerState(invalidState)) {
        std::cerr << "FAIL: out-of-range heading was accepted\n";
        return 22;
    }
    invalidState = validState; invalidState.health = 1001;
    if (isValidLanPlayerState(invalidState)) {
        std::cerr << "FAIL: out-of-range health was accepted\n";
        return 23;
    }
    invalidState = validState; invalidState.actionFlags = 0x80u;
    if (isValidLanPlayerState(invalidState)) {
        std::cerr << "FAIL: unknown action flag was accepted\n";
        return 24;
    }

    LanNetwork host;
    LanNetwork client;
    if (!host.startHost()) {
        std::cerr << "FAIL: host could not bind UDP 27890\n";
        return 1;
    }
    if (!client.discoverHost(27890)) {
        std::cerr << "FAIL: client could not open UDP socket\n";
        host.stop();
        return 2;
    }

    bool connected = false;
    for (int i=0; i<1500; ++i) {
        host.poll();
        client.poll();
        if (host.state()==LanNetwork::State::Connected &&
            client.state()==LanNetwork::State::Connected) {
            connected = true;
            break;
        }
        std::this_thread::sleep_for(std::chrono::milliseconds(10));
    }
    if (!connected) {
        std::cerr << "FAIL: LAN broadcast discovery / UDP HELLO-WELCOME handshake timed out\n";
        client.stop(); host.stop();
        return 3;
    }

    LanPlayerState clientState{};
    clientState.x=12.5f; clientState.y=-7.25f; clientState.z=3.0f;
    clientState.heading=91.0f; clientState.health=137; clientState.actionFlags=0x05u; clientState.valid=true;
    LanPlayerState hostState{};
    hostState.x=-22.0f; hostState.y=18.0f; hostState.z=4.5f;
    hostState.heading=270.0f; hostState.health=84; hostState.actionFlags=0x02u; hostState.valid=true;

    bool clientToHost=false, hostToClient=false;
    for (int i=0; i<100; ++i) {
        client.sendPlayerState(clientState);
        host.sendPlayerState(hostState);
        host.poll();
        client.poll();
        LanPlayerState got{};
        if (host.getRemotePlayerState(got))
            clientToHost=got.valid && got.sequence>0 && floatClose(got.x,clientState.x)&&floatClose(got.y,clientState.y)&&floatClose(got.z,clientState.z)&&floatClose(got.heading,clientState.heading)&&got.health==clientState.health&&got.actionFlags==clientState.actionFlags;
        if (client.getRemotePlayerState(got))
            hostToClient=got.valid && got.sequence>0 && floatClose(got.x,hostState.x)&&floatClose(got.y,hostState.y)&&floatClose(got.z,hostState.z)&&floatClose(got.heading,hostState.heading)&&got.health==hostState.health&&got.actionFlags==hostState.actionFlags;
        if (clientToHost && hostToClient) break;
        std::this_thread::sleep_for(std::chrono::milliseconds(10));
    }

    if (!clientToHost || !hostToClient) {
        client.stop(); host.stop();
        std::cerr << "FAIL: player-state packet exchange did not work in both directions\n";
        return 4;
    }

#pragma pack(push, 1)
    struct SpoofPacket { char magic[4]; std::uint32_t sequence; float x,y,z,heading; std::uint16_t health; std::uint8_t actionFlags; };
#pragma pack(pop)
    SOCKET rogue=::socket(AF_INET,SOCK_DGRAM,IPPROTO_UDP);
    if(rogue==INVALID_SOCKET){
        client.stop(); host.stop();
        std::cerr << "FAIL: could not create spoof-test socket\n";
        return 5;
    }
    sockaddr_in hostAddress{};
    hostAddress.sin_family=AF_INET;
    hostAddress.sin_port=htons(27890);
    hostAddress.sin_addr.s_addr=htonl(INADDR_LOOPBACK);
    SpoofPacket spoof{{'V','M','P','1'},0xFFFFFFFEu,999.0f,999.0f,999.0f,180.0f,200u,0u};
    const int spoofSent=sendto(rogue,reinterpret_cast<const char*>(&spoof),sizeof(spoof),0,
        reinterpret_cast<const sockaddr*>(&hostAddress),sizeof(hostAddress));
    closesocket(rogue);
    if(spoofSent!=static_cast<int>(sizeof(spoof))){
        client.stop(); host.stop();
        std::cerr << "FAIL: could not send spoof-test datagram\n";
        return 6;
    }
    std::this_thread::sleep_for(std::chrono::milliseconds(20));
    host.poll();
    LanPlayerState afterSpoof{};
    if(!host.getRemotePlayerState(afterSpoof) || !floatClose(afterSpoof.x,clientState.x) ||
       !floatClose(afterSpoof.y,clientState.y) || !floatClose(afterSpoof.z,clientState.z)){
        client.stop(); host.stop();
        std::cerr << "FAIL: host accepted a player-state packet from an unpaired endpoint\n";
        return 7;
    }

    bool hostPingMeasured = false, clientPingMeasured = false;
    for (int i=0; i<200; ++i) {
        host.poll();
        client.poll();
        hostPingMeasured = host.pingMs() >= 0;
        clientPingMeasured = client.pingMs() >= 0;
        if (hostPingMeasured && clientPingMeasured) break;
        std::this_thread::sleep_for(std::chrono::milliseconds(10));
    }
    if (!hostPingMeasured || !clientPingMeasured) {
        client.stop(); host.stop();
        std::cerr << "FAIL: round-trip ping was not measured by both peers\n";
        return 8;
    }

    LanNetwork extraClient;
    if (!extraClient.discoverHost(27890)) {
        client.stop(); host.stop();
        std::cerr << "FAIL: second client could not start LAN discovery\n";
        return 9;
    }
    bool busyRejected = false;
    for (int i=0; i<300; ++i) {
        host.poll();
        client.poll();
        extraClient.poll();
        if (extraClient.state()==LanNetwork::State::Error && extraClient.hostBusy()) {
            busyRejected = true;
            break;
        }
        std::this_thread::sleep_for(std::chrono::milliseconds(10));
    }
    extraClient.stop();
    if (!busyRejected) {
        client.stop(); host.stop();
        std::cerr << "FAIL: host did not reject a second LAN client\n";
        return 10;
    }

    if (host.state()!=LanNetwork::State::Connected || client.state()!=LanNetwork::State::Connected) {
        client.stop(); host.stop();
        std::cerr << "FAIL: rejecting the second client disturbed the active LAN session\n";
        return 11;
    }

    client.stop();
    bool disconnectCleanedUp = false;
    for (int i=0; i<650; ++i) {
        host.poll();
        LanPlayerState stale{};
        if (host.state()==LanNetwork::State::Hosting && !host.getRemotePlayerState(stale)) {
            disconnectCleanedUp = true;
            break;
        }
        std::this_thread::sleep_for(std::chrono::milliseconds(10));
    }
    if (!disconnectCleanedUp) {
        host.stop();
        std::cerr << "FAIL: host did not expire disconnected peer and clear remote state\n";
        return 12;
    }

    LanNetwork reconnectClient;
    if (!reconnectClient.discoverHost(27890)) {
        host.stop();
        std::cerr << "FAIL: reconnecting client could not start discovery\n";
        return 15;
    }
    bool reconnected = false;
    for (int i=0; i<300; ++i) {
        host.poll();
        reconnectClient.poll();
        if (host.state()==LanNetwork::State::Connected &&
            reconnectClient.state()==LanNetwork::State::Connected) {
            reconnected = true;
            break;
        }
        std::this_thread::sleep_for(std::chrono::milliseconds(10));
    }
    if (!reconnected) {
        reconnectClient.stop(); host.stop();
        std::cerr << "FAIL: host did not accept a new client after disconnect cleanup\n";
        return 16;
    }
    LanPlayerState reconnectState{};
    reconnectState.x=4.0f; reconnectState.y=5.0f; reconnectState.z=6.0f;
    reconnectState.heading=45.0f; reconnectState.health=111; reconnectState.actionFlags=0x03u; reconnectState.valid=true;
    reconnectClient.sendPlayerState(reconnectState);
    bool reconnectStateReceived=false;
    for(int i=0;i<50;++i){
        host.poll();
        LanPlayerState got{};
        if(host.getRemotePlayerState(got) && floatClose(got.x,reconnectState.x) &&
           floatClose(got.y,reconnectState.y) && floatClose(got.z,reconnectState.z) && got.health==reconnectState.health && got.actionFlags==reconnectState.actionFlags){
            reconnectStateReceived=true;
            break;
        }
        std::this_thread::sleep_for(std::chrono::milliseconds(10));
    }
    reconnectClient.stop();
    host.stop();
    if(!reconnectStateReceived){
        std::cerr << "FAIL: player-state packets did not resume after reconnect\n";
        return 17;
    }
    LanNetwork noHost;
    if (!noHost.joinHost("127.0.0.1", 1)) {
        std::cerr << "FAIL: could not start no-host timeout test\n";
        return 18;
    }
    bool handshakeTimedOut = false;
    for (int i=0; i<1100; ++i) {
        noHost.poll();
        if (noHost.state()==LanNetwork::State::Error) {
            handshakeTimedOut = true;
            break;
        }
        std::this_thread::sleep_for(std::chrono::milliseconds(10));
    }
    noHost.stop();
    if (!handshakeTimedOut) {
        std::cerr << "FAIL: unanswered HELLO handshake did not time out\n";
        return 19;
    }
    std::cout << "PASS: LAN discovery, handshake, validated bidirectional player-state packets, malformed-state rejection, spoof rejection, busy-host rejection, disconnect cleanup, reconnect recovery and handshake timeout\n";
    return 0;
}
