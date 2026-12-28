#include "network.hpp"
#include <chrono>
#include <cmath>
#include <iostream>
#include <thread>

static bool floatClose(float a, float b) { return std::fabs(a-b) < 0.01f; }

int main() {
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
    clientState.heading=91.0f; clientState.valid=true;
    LanPlayerState hostState{};
    hostState.x=-22.0f; hostState.y=18.0f; hostState.z=4.5f;
    hostState.heading=270.0f; hostState.valid=true;

    bool clientToHost=false, hostToClient=false;
    for (int i=0; i<100; ++i) {
        client.sendPlayerState(clientState);
        host.sendPlayerState(hostState);
        host.poll();
        client.poll();
        LanPlayerState got{};
        if (host.getRemotePlayerState(got))
            clientToHost=got.valid && got.sequence>0 && floatClose(got.x,clientState.x)&&floatClose(got.y,clientState.y)&&floatClose(got.z,clientState.z)&&floatClose(got.heading,clientState.heading);
        if (client.getRemotePlayerState(got))
            hostToClient=got.valid && got.sequence>0 && floatClose(got.x,hostState.x)&&floatClose(got.y,hostState.y)&&floatClose(got.z,hostState.z)&&floatClose(got.heading,hostState.heading);
        if (clientToHost && hostToClient) break;
        std::this_thread::sleep_for(std::chrono::milliseconds(10));
    }

    if (!clientToHost || !hostToClient) {
        client.stop(); host.stop();
        std::cerr << "FAIL: player-state packet exchange did not work in both directions\n";
        return 4;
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
        return 5;
    }

    LanNetwork extraClient;
    if (!extraClient.discoverHost(27890)) {
        client.stop(); host.stop();
        std::cerr << "FAIL: second client could not start LAN discovery\n";
        return 6;
    }
    bool busyRejected = false;
    for (int i=0; i<300; ++i) {
        host.poll();
        client.poll();
        extraClient.poll();
        if (extraClient.state()==LanNetwork::State::Error) {
            busyRejected = true;
            break;
        }
        std::this_thread::sleep_for(std::chrono::milliseconds(10));
    }
    extraClient.stop();
    if (!busyRejected) {
        client.stop(); host.stop();
        std::cerr << "FAIL: host did not reject a second LAN client\n";
        return 7;
    }

    if (host.state()!=LanNetwork::State::Connected || client.state()!=LanNetwork::State::Connected) {
        client.stop(); host.stop();
        std::cerr << "FAIL: rejecting the second client disturbed the active LAN session\n";
        return 8;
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
    host.stop();
    if (!disconnectCleanedUp) {
        std::cerr << "FAIL: host did not expire disconnected peer and clear remote state\n";
        return 9;
    }
    LanNetwork noHost;
    if (!noHost.joinHost("127.0.0.1", 1)) {
        std::cerr << "FAIL: could not start no-host timeout test\n";
        return 10;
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
        return 11;
    }
    std::cout << "PASS: LAN discovery, handshake, bidirectional state, busy-host rejection, disconnect cleanup and handshake timeout\n";
    return 0;
}
