#include "natives.h"
#include "network.hpp"
#include "save_discovery.hpp"
#include <Windows.h>
#include <atomic>
#include <string>

namespace {
HMODULE g_module=nullptr;
LanNetwork g_network;
SaveScanResult g_saveScan;
std::atomic_bool g_open{false};
std::atomic_int g_selected{0}, g_action{-1};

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
 drawText("UP/DOWN: select   ENTER: choose   BACKSPACE: close",.045f,.505f,.012f,0xC8D0DDFF,0);
}
void runAction(int a){
 if(a==0){if(g_network.discoverHost())showNotification("ViceMP-LAN: searching local network...");else showNotification("ViceMP-LAN: LAN search could not start");}
 else if(a==1){if(g_network.startHost())showNotification("ViceMP-LAN: host started on UDP 27890");else showNotification("ViceMP-LAN: host start failed");}
 else if(a==2){g_network.stop();showNotification("ViceMP-LAN: disconnected");}
}
void scriptMain(){
 g_saveScan = discoverSaveFiles();
 showNotification(("ViceMP-LAN: found " + std::to_string(g_saveScan.candidates.size()) + " possible save files (read-only scan).").c_str());
 logLine("ViceMP-LAN: read-only save discovery completed; file formats are not parsed and no save data was changed.");
 logLine("ViceMP-LAN: automatic UDP broadcast discovery enabled on port 27890.");
 for(;;){
  if(g_open.load()){blockGameKey(VK_F6);blockGameKey(VK_UP);blockGameKey(VK_DOWN);blockGameKey(VK_RETURN);blockGameKey(VK_BACK);blockGameKey(VK_ESCAPE);drawMenu();}
  int a=g_action.exchange(-1);if(a>=0)runAction(a);
  g_network.poll();WAIT(0);
 }
}
}
BOOL APIENTRY DllMain(HMODULE m,DWORD r,LPVOID){
 if(r==DLL_PROCESS_ATTACH){g_module=m;DisableThreadLibraryCalls(m);scriptRegister(m,scriptMain);keyboardHandlerRegister(onKey);}
 else if(r==DLL_PROCESS_DETACH){keyboardHandlerUnregister(onKey);g_network.stop();scriptUnregister(m);}
 return TRUE;
}
