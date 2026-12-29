#include "natives.h"
#include "network.hpp"
#include "compat.hpp"
#include <Windows.h>
#include <atomic>
#include <chrono>
#include <cmath>
#include <string>
#include <iterator>
#include <cwchar>

namespace {
LanNetwork g_network;
LanNetwork::State g_lastReportedState=LanNetwork::State::Offline;
std::atomic_bool g_open{false};
std::atomic_int g_selected{0}, g_action{-1};
Ped g_remotePed{};
unsigned long long g_lastStateSendMs=0;
unsigned long long g_lastSpawnAttemptMs=0;
Vector3 g_remoteDrawPosition{};
float g_remoteDrawHeading=0.0f;
bool g_remotePositionInitialized=false;
std::uint8_t g_remoteActionFlags=0;
bool g_hookSupported=false;

unsigned long long nowMs(){
 return static_cast<unsigned long long>(std::chrono::duration_cast<std::chrono::milliseconds>(
  std::chrono::steady_clock::now().time_since_epoch()).count());
}
float angleDelta(float from,float to){
 float d=std::fmod(to-from+540.0f,360.0f)-180.0f;
 return d;
}
void onKey(DWORD k,WORD,BYTE,BOOL,BOOL,BOOL wasDown,BOOL up){
 if(wasDown||up)return;
 if(k==VK_F8){
  const bool opening=!g_open.load();
  g_open.store(opening);
  logLine(opening ? "ViceMP-LAN: menu opened by hotkey." : "ViceMP-LAN: menu closed by hotkey.");
  return;
 }
 if(!g_open.load())return;
 if(k==VK_UP)g_selected.store((g_selected.load()+2)%3);
 else if(k==VK_DOWN)g_selected.store((g_selected.load()+1)%3);
 else if(k==VK_RETURN)g_action.store(g_selected.load());
 else if(k==VK_BACK||k==VK_ESCAPE)g_open.store(false);
}
void drawMenu(){
 if(!g_hookSupported){
  drawRect(.035f,.25f,.36f,.20f,0x080D16E8);
  drawRect(.035f,.25f,.36f,.045f,0xE91E63F0);
  drawText("ViceMP-LAN",.05f,.258f,.026f,0xFFFFFFFF,0);
  drawText("Menu is active; networking is disabled.",.05f,.325f,.016f,0xFFFFFFFF,0);
  drawText("Update ViceHook to 0.21.0+ for LAN features.",.05f,.355f,.014f,0xFFD080FF,0);
  drawText("F8: close",.05f,.395f,.014f,0xC8D0DDFF,0);
  return;
 }
 const char* labels[]={"Find LAN game automatically","Start LAN host","Disconnect"};
 drawRect(.035f,.25f,.34f,.315f,0x080D16E8);
 drawRect(.035f,.25f,.34f,.045f,0xE91E63F0);
 drawText("ViceMP-LAN",.05f,.258f,.026f,0xFFFFFFFF,0);
 for(int i=0;i<3;++i){float y=.315f+i*.052f;if(i==g_selected.load())drawRect(.045f,y-.004f,.32f,.043f,0xFFFFFF40);drawText(labels[i],.06f,y,.021f,0xFFFFFFFF,0);}
 drawText(g_network.stateText(),.05f,.475f,.017f,0xFFFFFFFF,0);
 const long ping=g_network.pingMs();
 const std::string pingText=ping>=0?"Ping: "+std::to_string(ping)+" ms":"Ping: --";
 drawText(pingText.c_str(),.05f,.493f,.014f,0xC8D0DDFF,0);
 drawText(g_remotePed.valid()?"Remote player: visible":"Remote player: waiting for state",.05f,.511f,.014f,0xC8D0DDFF,0);
 drawText("F8: menu   UP/DOWN: select   ENTER: choose   BACKSPACE: close",.045f,.531f,.012f,0xC8D0DDFF,0);
}
void releaseRemotePed(){
 if(g_remotePed.valid())ENTITY::SET_ENTITY_AS_NO_LONGER_NEEDED(reinterpret_cast<Any>(&g_remotePed));
 g_remotePed=Ped{};
 g_remotePositionInitialized=false;
 g_remoteActionFlags=0;
}
void runAction(int a){
 if(a==0){if(g_network.discoverHost())showNotification("ViceMP-LAN: searching local network...");else showNotification("ViceMP-LAN: LAN search could not start");}
 else if(a==1){if(g_network.startHost())showNotification("ViceMP-LAN: host started on UDP 27890");else showNotification("ViceMP-LAN: host start failed");}
 else if(a==2){g_network.stop();releaseRemotePed();showNotification("ViceMP-LAN: disconnected");}
}
void syncPlayers(){
 const auto now=nowMs();
 if(g_network.state()==LanNetwork::State::Connected && now-g_lastStateSendMs>=50){
  const Ped localPed=PLAYER::PLAYER_PED_ID();
  if(localPed.valid()){
   const Vector3 position=ENTITY::GET_ENTITY_COORDS(localPed,TRUE);
   LanPlayerState state{};
   state.x=position.x; state.y=position.y; state.z=position.z;
   state.heading=ENTITY::GET_ENTITY_HEADING(localPed);
   const int health=ENTITY::GET_ENTITY_HEALTH(localPed);
   state.health=static_cast<std::uint16_t>(health<0?0:(health>1000?1000:health));
   if(TASK::IS_PED_RUNNING(localPed)) state.actionFlags|=0x01u;
   if(TASK::IS_PED_SPRINTING(localPed)) state.actionFlags|=0x02u;
   if(PED::IS_PED_JUMPING(localPed)) state.actionFlags|=0x04u;
   state.valid=true;
   g_network.sendPlayerState(state);
   g_lastStateSendMs=now;
  }
 }
 LanPlayerState remote{};
 if(!g_network.getRemotePlayerState(remote)){
  if(g_remotePed.valid())releaseRemotePed();
  return;
 }
 const Vector3 target{remote.x,remote.y,remote.z,0.0f};
 if(!g_remotePed.valid()){
  if(now-g_lastSpawnAttemptMs<2000)return;
  g_lastSpawnAttemptMs=now;
  constexpr uint64_t kPlayerModel=0x6B13B6B43F959856ull;
  constexpr float kDegreesToRadians=0.017453292519943295f;
  if(spawnPed(kPlayerModel,target,remote.heading*kDegreesToRadians,&g_remotePed) && g_remotePed.valid()){
   entityOwnerSet(g_remotePed,"ViceMP-LAN-remote");
   TASK::CLEAR_PED_TASKS(g_remotePed,FALSE,FALSE);
   PED::SET_BLOCKING_OF_NON_TEMPORARY_EVENTS(g_remotePed,TRUE);
   g_remoteDrawPosition=target;
   g_remoteDrawHeading=remote.heading;
   g_remotePositionInitialized=true;
   g_remoteActionFlags=remote.actionFlags;
   showNotification("ViceMP-LAN: remote player spawned");
  }else{
   logLine("ViceMP-LAN: remote ped spawn failed; will retry in 2 seconds.");
  }
  return;
 }
 if(!g_remotePositionInitialized){g_remoteDrawPosition=target;g_remoteDrawHeading=remote.heading;g_remotePositionInitialized=true;}
 const float dx=target.x-g_remoteDrawPosition.x,dy=target.y-g_remoteDrawPosition.y,dz=target.z-g_remoteDrawPosition.z;
 const float distanceSq=dx*dx+dy*dy+dz*dz;
 if(distanceSq>400.0f){
  g_remoteDrawPosition=target;
  g_remoteDrawHeading=remote.heading;
 }else{
  constexpr float blend=0.35f;
  g_remoteDrawPosition.x+=dx*blend;
  g_remoteDrawPosition.y+=dy*blend;
  g_remoteDrawPosition.z+=dz*blend;
  g_remoteDrawHeading+=angleDelta(g_remoteDrawHeading,remote.heading)*blend;
 }
 ENTITY::SET_ENTITY_COORDS_NO_OFFSET(g_remotePed,g_remoteDrawPosition,FALSE,FALSE,FALSE,0.0f);
 ENTITY::SET_ENTITY_HEADING(g_remotePed,g_remoteDrawHeading);
 const int currentHealth=ENTITY::GET_ENTITY_HEALTH(g_remotePed);
 if(std::abs(currentHealth-static_cast<int>(remote.health))>2)
  ENTITY::SET_ENTITY_HEALTH(g_remotePed,static_cast<int>(remote.health),Entity{},FALSE,FALSE);
 if((remote.actionFlags&0x04u)!=0 && (g_remoteActionFlags&0x04u)==0)
  TASK::TASK_JUMP(g_remotePed,FALSE);
 g_remoteActionFlags=remote.actionFlags;
}
bool supportedViceHookVersion(){
 HMODULE hookModule=GetModuleHandleW(L"ViceHook.dll");
 using GetHookVersionFn=unsigned int(*)();
 auto getVersion=hookModule?reinterpret_cast<GetHookVersionFn>(GetProcAddress(hookModule,"getHookVersion")):nullptr;
 if(!getVersion){
  logLine("ViceMP-LAN: cannot verify ViceHook version; this build requires ViceHook 0.21.0 or newer.");
  showNotification("ViceMP-LAN: update ViceHook to 0.21.0 or newer");
  return false;
 }
 const unsigned int version=getVersion();
 if(!isSupportedViceHookVersionValue(version)){
  logLine("ViceMP-LAN: unsupported ViceHook version; requires 0.21.0 or newer.");
  showNotification("ViceMP-LAN: update ViceHook to 0.21.0 or newer");
  return false;
 }
 logLine("ViceMP-LAN: ViceHook version check passed (0.21.0+).");
 return true;
}
void reportNetworkState(){
 const auto current=g_network.state();
 if(current==g_lastReportedState)return;
 if(current==LanNetwork::State::Connected)showNotification("ViceMP-LAN: LAN peer connected");
 else if(current==LanNetwork::State::Error)showNotification(g_network.hostBusy()?"ViceMP-LAN: host already has a player":"ViceMP-LAN: no host found or connection failed");
 else if(g_lastReportedState==LanNetwork::State::Connected && current==LanNetwork::State::Hosting)showNotification("ViceMP-LAN: peer disconnected");
 else if(g_lastReportedState==LanNetwork::State::Connected && current==LanNetwork::State::Waiting)showNotification("ViceMP-LAN: connection lost; reconnecting");
 g_lastReportedState=current;
}
void autoConnectFromLauncherConfig(){
 HMODULE pluginModule=GetModuleHandleW(L"ViceMP-LAN.asi");
 if(!pluginModule)return;
 wchar_t modulePath[32768]{};
 const DWORD length=GetModuleFileNameW(pluginModule,modulePath,static_cast<DWORD>(std::size(modulePath)));
 if(length==0||length>=std::size(modulePath))return;
 std::wstring iniPath(modulePath,length);
 const auto separator=iniPath.find_last_of(L"\\/");
 if(separator==std::wstring::npos)return;
 iniPath.resize(separator+1);
 iniPath+=L"ViceMP-LAN.ini";
 if(GetPrivateProfileIntW(L"Connection",L"AutoConnect",0,iniPath.c_str())!=1)return;
 wchar_t mode[32]{};
 GetPrivateProfileStringW(L"Connection",L"Mode",L"discover",mode,static_cast<DWORD>(std::size(mode)),iniPath.c_str());
 if(_wcsicmp(mode,L"discover")==0){
  if(g_network.discoverHost())showNotification("ViceMP-LAN: launcher started automatic LAN discovery");
  else showNotification("ViceMP-LAN: launcher LAN discovery could not start");
  logLine("ViceMP-LAN: launcher config requested automatic LAN discovery.");
 }else if(_wcsicmp(mode,L"join")==0){
  wchar_t address[64]{};
  GetPrivateProfileStringW(L"Connection",L"Address",L"",address,static_cast<DWORD>(std::size(address)),iniPath.c_str());
  const unsigned portValue=GetPrivateProfileIntW(L"Connection",L"Port",27890,iniPath.c_str());
  if(address[0]==L'\0'||portValue==0||portValue>65535){
   logLine("ViceMP-LAN: launcher config has an invalid server address or port.");
   showNotification("ViceMP-LAN: invalid server address in launcher config");
   return;
  }
  std::string ipv4;
  for(const wchar_t* character=address;*character;++character){
   if(*character>0x7F){
    logLine("ViceMP-LAN: launcher config address contains non-ASCII characters.");
    return;
   }
   ipv4.push_back(static_cast<char>(*character));
  }
  if(g_network.joinHost(ipv4,static_cast<unsigned short>(portValue))){
   const std::string connectionLog="ViceMP-LAN: launcher config requested connection to "+ipv4+".";
   logLine(connectionLog.c_str());
   showNotification("ViceMP-LAN: connecting to launcher-selected host");
  }else{
   logLine("ViceMP-LAN: could not start connection from launcher config.");
   showNotification("ViceMP-LAN: could not start server connection");
  }
 }
}
void scriptMain(){
 g_hookSupported=supportedViceHookVersion();
 logLine("ViceMP-LAN: menu hotkey registered: F8.");
 showNotification("ViceMP-LAN loaded: press F8");
 if(g_hookSupported){
  logLine("ViceMP-LAN: native save integration is not implemented; no save files were scanned or modified.");
  logLine("ViceMP-LAN: automatic UDP broadcast discovery enabled on port 27890.");
  logLine("ViceMP-LAN: experimental remote ped position replication enabled; missions, vehicles and save sync are not implemented.");
  autoConnectFromLauncherConfig();
 }else{
  logLine("ViceMP-LAN: F8 diagnostics menu remains available; LAN actions are disabled until ViceHook 0.21.0+ is installed.");
 }
 for(;;){
  if(g_open.load()){blockGameKey(VK_F8);blockGameKey(VK_UP);blockGameKey(VK_DOWN);blockGameKey(VK_RETURN);blockGameKey(VK_BACK);blockGameKey(VK_ESCAPE);drawMenu();}
  const int a=g_action.exchange(-1);
  if(a>=0){
   if(g_hookSupported)runAction(a);
   else showNotification("ViceMP-LAN: update ViceHook to 0.21.0+ to use LAN");
  }
  if(g_hookSupported){
   g_network.poll();
   reportNetworkState();
   syncPlayers();
  }
  WAIT(0);
 }
}
}
BOOL APIENTRY DllMain(HMODULE m,DWORD r,LPVOID){
 if(r==DLL_PROCESS_ATTACH){DisableThreadLibraryCalls(m);scriptRegister(m,scriptMain);keyboardHandlerRegister(onKey);}
 else if(r==DLL_PROCESS_DETACH){keyboardHandlerUnregister(onKey);g_network.stop();scriptUnregister(m);}
 return TRUE;
}
