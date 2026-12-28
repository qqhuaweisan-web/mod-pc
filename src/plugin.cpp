#include "natives.h"
#include "network.hpp"
#include "save_discovery.hpp"
#include <Windows.h>
#include <atomic>
#include <chrono>
#include <cmath>
#include <string>

namespace {
HMODULE g_module=nullptr;
LanNetwork g_network;
SaveScanResult g_saveScan;
std::atomic_bool g_open{false};
std::atomic_int g_selected{0}, g_action{-1};
Ped g_remotePed{};
unsigned long long g_lastStateSendMs=0;

unsigned long long nowMs(){
 return static_cast<unsigned long long>(std::chrono::duration_cast<std::chrono::milliseconds>(
  std::chrono::steady_clock::now().time_since_epoch()).count());
}

void onKey(DWORD k,WORD,BYTE,BOOL,BOOL,BOOL wasDown,BOOL up){
 if(wasDown||up)return;
 if(k==VK_F6){g_open.store(!g_open.load());return;}
 if(!g_open.load())return;
 if(k==VK_UP)g_selected.store((g_selected.load()+2)%3);
 else if(k==VK_DOWN)g_selected.store((g_selected.load()+1)%3);
 else if(k==VK_RETURN)g_action.store(g_selected.load());
 else if(k==VK_BACK||k==VK_ESCAPE)g_open.store(false);
}
void drawMenu(){
 const char* labels[]={"Find LAN game automatically","Start LAN host","Disconnect"};
 drawRect(.035f,.25f,.34f,.285f,0x080D16E8);
 drawRect(.035f,.25f,.34f,.045f,0xE91E63F0);
 drawText("ViceMP-LAN",.05f,.258f,.026f,0xFFFFFFFF,0);
 for(int i=0;i<3;++i){float y=.315f+i*.052f;if(i==g_selected.load())drawRect(.045f,y-.004f,.32f,.043f,0xFFFFFF40);drawText(labels[i],.06f,y,.021f,0xFFFFFFFF,0);}
 drawText(g_network.stateText(),.05f,.475f,.017f,0xFFFFFFFF,0);
 drawText(g_remotePed.valid()?"Remote player: visible":"Remote player: waiting for state",.05f,.492f,.014f,0xC8D0DDFF,0);
 drawText("UP/DOWN: select   ENTER: choose   BACKSPACE: close",.045f,.515f,.012f,0xC8D0DDFF,0);
}
void runAction(int a){
 if(a==0){if(g_network.discoverHost())showNotification("ViceMP-LAN: searching local network...");else showNotification("ViceMP-LAN: LAN search could not start");}
 else if(a==1){if(g_network.startHost())showNotification("ViceMP-LAN: host started on UDP 27890");else showNotification("ViceMP-LAN: host start failed");}
 else if(a==2){g_network.stop();showNotification("ViceMP-LAN: disconnected");}
}
void syncPlayers(){
 const auto now=nowMs();
 if(g_network.state()==LanNetwork::State::Connected && now-g_lastStateSendMs>=50){
  const Ped localPed=PLAYER::PLAYER_PED_ID();
  if(localPed.valid()){
   const Vector3 position=ENTITY::GET_ENTITY_COORDS(localPed,TRUE);
   LanPlayerState state{};
   state.x=position.x; state.y=position.y; state.z=position.z;
   state.heading=ENTITY::GET_ENTITY_HEADING(localPed); state.valid=true;
   g_network.sendPlayerState(state);
   g_lastStateSendMs=now;
  }
 }
 LanPlayerState remote{};
 if(g_network.getRemotePlayerState(remote)){
  const Vector3 position{remote.x,remote.y,remote.z,0.0f};
  if(!g_remotePed.valid()){
   constexpr uint64_t kPlayerModel=0x6B13B6B43F959856ull;
   constexpr float kDegreesToRadians=0.017453292519943295f;
   (void)spawnPed(kPlayerModel,position,remote.heading*kDegreesToRadians,&g_remotePed);
   if(g_remotePed.valid()){
    entityOwnerSet(g_remotePed,"ViceMP-LAN-remote");
    showNotification("ViceMP-LAN: remote player spawned");
   }
  }else{
   ENTITY::SET_ENTITY_COORDS_NO_OFFSET(g_remotePed,position,FALSE,FALSE,FALSE,0.0f);
   ENTITY::SET_ENTITY_HEADING(g_remotePed,remote.heading);
  }
 }else if(g_remotePed.valid()){
  ENTITY::SET_PED_AS_NO_LONGER_NEEDED(reinterpret_cast<Any>(&g_remotePed));
  g_remotePed=Ped{};
 }
}
void scriptMain(){
 g_saveScan = discoverSaveFiles();
 showNotification(("ViceMP-LAN: found " + std::to_string(g_saveScan.candidates.size()) + " possible save files (read-only scan).").c_str());
 logLine("ViceMP-LAN: read-only save discovery completed; file formats are not parsed and no save data was changed.");
 logLine("ViceMP-LAN: automatic UDP broadcast discovery enabled on port 27890.");
 logLine("ViceMP-LAN: experimental player position replication enabled; missions, vehicles and save sync are not implemented.");
 for(;;){
  if(g_open.load()){blockGameKey(VK_F6);blockGameKey(VK_UP);blockGameKey(VK_DOWN);blockGameKey(VK_RETURN);blockGameKey(VK_BACK);blockGameKey(VK_ESCAPE);drawMenu();}
  const int a=g_action.exchange(-1);if(a>=0)runAction(a);
  g_network.poll();
  syncPlayers();
  WAIT(0);
 }
}
}
BOOL APIENTRY DllMain(HMODULE m,DWORD r,LPVOID){
 if(r==DLL_PROCESS_ATTACH){g_module=m;DisableThreadLibraryCalls(m);scriptRegister(m,scriptMain);keyboardHandlerRegister(onKey);}
 else if(r==DLL_PROCESS_DETACH){keyboardHandlerUnregister(onKey);g_network.stop();scriptUnregister(m);}
 return TRUE;
}
