#include <stdio.h>
#include <stdlib.h>
#include <strings.h>
#include <string.h>
#include <unistd.h>

/* network stuff */
#include <sys/types.h>
#include <sys/socket.h>
#include <arpa/inet.h>
#include <netinet/in.h>
#include <pthread.h>


#include <jni.h>
#include <linux/jni_md.h>
#include <linux/wireless.h>
#include <sys/ioctl.h>
#include "panoply_network_WiFiController.h"

void configureWiFiSettings(char *, char *);

JNIEXPORT void JNICALL Java_panoply_network_WiFiController_ConfigureWiFiInterface
(JNIEnv *env, jobject obj, jstring device, jstring command) {
  char *dev = (*env)->GetStringUTFChars(env,device,0);
  char *cmd = (*env)->GetStringUTFChars(env,command,0);
  configureWiFiSettings(dev, cmd);
  (*env)->ReleaseStringUTFChars(env,device,dev);
  (*env)->ReleaseStringUTFChars(env,command,cmd);
   return;
}

void configureWiFiSettings(char *device, char *args) {
  int result = 0;
  static int fd = -1;
  struct iwreq ireq;
  struct ifreq ifr;
  struct sockaddr_in* addr=NULL;
  struct sockaddr* addrp=NULL;

  int *ptr;
  int i,j,k=0;
  char *essid;
  char *wepkey;
  char *hexkeybyte;
  char *cmd;
  int channel = 0;
  int mode = 0;
  int length;
  int setessid = 0;
  int setwepkey = 0;
  int setchannel = 0;
  int setmode = 0;

  if(fd == -1) {  //try to get a handle on a socket
    fd = socket(AF_INET, SOCK_DGRAM, 0);
    if (fd == -1) //file descriptor is invalid
      return;
  }

  //copy the interface name into the proper ireq entry for the ioctl call
  //must identify the structure used by the OS 
  //i.e. eth0, eth1, wlan0, etc.
  //strcpy(ireq.ifr_ifrn.ifrn_name, device);
  strcpy(ireq.ifr_name,device);
  printf("Starting to configure interface with cmd %s.\n",args);  
  
  //Parse each arguments
  for(i=0;i<1024;i++) { //get attribute
    switch (args[i]) {
    
    case '|': //end of the command
      i=1024; 
      break;
      
    case 'e':  //got an ESSID
      i+=2; //jump past the comma
      for(j=i;j<1024;j++) {
	if(args[j]==',') {j--; break;} //find the end of the essid
      }
      length = (j-i)+1; //j points at the last character
      essid = malloc(IW_ESSID_MAX_SIZE +1);
	      /* malloc(sizeof(char)*(length+1)); */
      strncpy(essid,args+i,length);
      essid[length] = '\0';
      setessid = 1; //we set the essid
      
      i = j+1; //move pointer to comma 
      break; 

    case 'w': //WEP key
      i+=2;
      for(j=i;j<1024;j++) {
	if(args[j]==',') {j--; break;}
      }
      
      length = (j-i)+1; //set length of wepkey
      //printf("Found wepkey of length %d (%d bits).\n",length,((length)/2)*8);
      //printf("...assuming hex\n");

      wepkey = malloc(sizeof(char)*(length+2)/2); //allocate memory for key
      hexkeybyte = malloc(sizeof(char)*3); //scratch space for byte calc
      hexkeybyte[2] = 0;

      for(k = 0; k <= length; k+=2) { //convert each pair of hex digits into 
        strncpy(hexkeybyte,args+i+k,2); //a char representation
        wepkey[k/2] = (char)strtol(hexkeybyte, &ptr, 16); //and store in wepkey
      }
      free(hexkeybyte);

      wepkey[(length)/2] = '\0';
      //printf("wepkey: %s\n",wepkey);
      setwepkey = 1;
      
      i = j+1;
      break;
      
    case 'm': //mode
      i++; //skip comma delimiter
      mode = args[++i];
      mode = mode - '0';
      //printf("mode: %d\n",mode);
      i++;
      setmode = 1;
      break;
      
    case 'c': //set channel
      i++;
      channel = args[++i]; 
      channel = channel -'0';
      //printf("channel: %d\n",channel);
      
      i++;
      setchannel = 1;
      break;
      
    default: 
      break;
    }
  }
    
  
  if(setessid) {
   // ioctl (fd,SIOCIWFIRSTPRIV +0x1, &ireq); //reset the card


    ireq.u.essid.pointer = (caddr_t) essid;
    ireq.u.essid.length = strlen(essid)+1;

    if(ireq.u.essid.length>IW_ESSID_MAX_SIZE) {printf("ESSID too long!\n"); return;}
    
    ireq.u.essid.flags = 1;

    result = ioctl(fd, SIOCSIWESSID, &ireq);    
        for(j = 0;j<500;j++) { //don't loop forever
          result = ioctl(fd, SIOCSIWESSID, &ireq);    
          if(result!=-1) break;
          usleep(10000);
    }
	printf("WiFiControllerLib: Result is %d\n",result);
  }




  if(!setwepkey) {

    ireq.u.encoding.pointer = 0;
    ireq.u.encoding.length = 0;
    ireq.u.encoding.flags = IW_ENCODE_DISABLED;
  }
if(setwepkey) {
    ireq.u.encoding.pointer = (caddr_t) wepkey;
    ireq.u.encoding.length = strlen(wepkey);
    
    if(ireq.u.encoding.length>IW_ENCODING_TOKEN_MAX) {printf("Wepkey too long!\n"); return;}
    
    ireq.u.encoding.flags = 1;
  }
    for(j = 0;j<500;j++) { //don't loop forever

      result = ioctl(fd, SIOCSIWENCODE, &ireq);
      if(result!=-1) break;
      usleep(2000);
    }

  
    if(setwepkey)  
      free(wepkey);

    if(setmode) {
      if(!mode)
	ireq.u.mode = IW_MODE_INFRA;
      else
	ireq.u.mode = IW_MODE_ADHOC;
      
      result = ioctl(fd, SIOCSIWMODE, &ireq);
      
    }
    
    if(setessid)
      free(essid);
    close(fd);
    return;
}

int main(int argc, char **argv) {
  configureWiFiSettings(argv[1],argv[2]);

}
