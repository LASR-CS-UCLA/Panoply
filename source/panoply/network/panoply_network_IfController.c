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
#include <linux/if.h>
#include <linux/wireless.h>
#include <sys/ioctl.h>
#include "panoply_network_IfController.h"

void configureIfSettings( const char *, const char *);

JNIEXPORT jboolean JNICALL Java_panoply_network_IfController_isIfUp
(JNIEnv *env , jclass obj, jstring device) {
 struct iwreq ireq;
  struct ifreq ifr;
  struct ifreq *ifr2;
  struct ifconf ifc;
  int fd = 0;
  int n = 0;
  int j =0;
  int result = -1;
  jbyte *octets;
  jarray ret_octets;
  int numreqs = 30;
  fd = socket(AF_INET, SOCK_STREAM, 0);
  if (fd == -1) //file descriptor is invalid
    return (jobject) NULL;
  const char *iface;
  iface = (*env)->GetStringUTFChars(env, device, 0);
  
  strcpy(ifr.ifr_name,iface);
  result = ioctl(fd, SIOCGIFFLAGS,&ifr);
  close(fd);
  (*env)->ReleaseStringUTFChars(env,device,iface);
  if(ifr.ifr_flags & IFF_UP) return JNI_TRUE;
  else return JNI_FALSE;
  }

JNIEXPORT jboolean JNICALL Java_panoply_network_IfController_setIfUp
(JNIEnv *env , jclass obj, jstring device) {
 struct iwreq ireq;
  struct ifreq ifr;
  struct ifreq *ifr2;
  struct ifconf ifc;
  int fd = 0;
  int n = 0;
  int j =0;
  int result = -1;
  jbyte *octets;
  jarray ret_octets;
  int numreqs = 30;
  fd = socket(AF_INET, SOCK_STREAM, 0);
  if (fd == -1) //file descriptor is invalid
    return (jobject) NULL;
  const char *iface;
  iface = (*env)->GetStringUTFChars(env, device, 0);
  
  strcpy(ifr.ifr_name,iface);
  result = ioctl(fd, SIOCGIFFLAGS,&ifr);

  strcpy(ifr.ifr_name,iface);
  ifr.ifr_flags |= (IFF_UP | IFF_RUNNING);  
  result = ioctl(fd, SIOCSIFFLAGS,&ifr);

  strcpy(ifr.ifr_name,iface);
  result = ioctl(fd, SIOCGIFFLAGS,&ifr);

  close(fd);
  (*env)->ReleaseStringUTFChars(env,device,iface);
  if(ifr.ifr_flags & IFF_UP) return JNI_TRUE;
  else return JNI_FALSE;
  }

JNIEXPORT jobjectArray JNICALL Java_panoply_network_IfController_getInterfaces
(JNIEnv *env, jclass obj) {
 struct iwreq ireq;
  struct ifreq ifr;
  struct ifreq *ifr2;
  struct ifconf ifc;
  int fd = 0;
  int n = 0;
  int j =0;
  int result = -1;
  jarray retifarr;
  jobject *retifarrelems;
  jstring ifname;
  
  int numreqs = 30;
  fd = socket(AF_INET, SOCK_STREAM, 0);
  if (fd == -1) //file descriptor is invalid
    return (jobject) NULL;
  const char *iface;

  
   ifc.ifc_buf = NULL;

   for(;;) {
    if(ifc.ifc_buf) free(ifc.ifc_buf);
    ifc.ifc_len = sizeof(struct ifreq) * numreqs;
    ifc.ifc_buf = malloc(ifc.ifc_len);
    
    result = ioctl(fd, SIOCGIFCONF,&ifc);
    if(result<0) break;

    if(ifc.ifc_len == sizeof(struct ifreq) * numreqs) {
      numreqs *=2;
      continue;
    }
    break;
   }

   char name[IFNAMSIZ+1];
   ifr2 = ifc.ifc_req;
   n = ifc.ifc_len / sizeof(struct ifreq);
   retifarr = (*env)->NewObjectArray(env, n,(*env)->FindClass(env,"java/lang/String"),(jobject) NULL);
   
   for (j = n = 0; n < ifc.ifc_len; n += sizeof(struct ifreq),j++) {
     
     strncpy(name,ifr2->ifr_name,IFNAMSIZ);
     name[IFNAMSIZ] = '\0';
     ifname = (*env)->NewStringUTF(env, name);
     (*env)->SetObjectArrayElement(env,retifarr,j,ifname);
     ifr2++;
    }
   
   free(ifc.ifc_buf);
   close(fd);
   return retifarr;
  
}



JNIEXPORT jbyteArray JNICALL Java_panoply_network_IfController_getIfAddress
(JNIEnv *env, jobject obj, jstring device) {
 struct iwreq ireq;
  struct ifreq ifr;
    struct ifconf ifc;
  int fd = 0;
  int n = 0;
  int j =0;
  int result = -1;
  jbyte *octets;
  jarray ret_octets;
  
  fd = socket(AF_INET, SOCK_STREAM, 0);
  if (fd == -1) //file descriptor is invalid
    return (jobject) NULL;
  const char *iface;
  iface = (*env)->GetStringUTFChars(env, device, 0);
  strcpy(ifr.ifr_name,iface);

  result = ioctl(fd, SIOCGIFADDR, &ifr);
  close(fd);

  struct sockaddr_in *bcsock =  (struct sockaddr_in *)&ifr.ifr_addr;
  struct in_addr bcaddr = bcsock->sin_addr;
  jint sysaddr = bcaddr.s_addr;
  
  ret_octets = (*env)->NewByteArray(env, 4);
  octets = (*env)->GetByteArrayElements(env, ret_octets, 0);
  octets[3] = (sysaddr >> 24) & 0xff;
  octets[2] = (sysaddr >> 16) & 0xff;
  octets[1] = (sysaddr >> 8) & 0xff;
  octets[0] = sysaddr & 0xff;
  (*env)->ReleaseByteArrayElements(env, ret_octets, octets, 0);
  (*env)->ReleaseStringUTFChars(env,device,iface);
  return ret_octets;
}

JNIEXPORT jbyteArray  JNICALL Java_panoply_network_IfController_getBroadcastAddress
(JNIEnv *env, jobject obj, jstring device) {
  struct iwreq ireq;
  struct ifreq ifr;
  int fd = 0;
  int result = -1;
  jbyte *octets;
  jarray ret_octets;
  fd = socket(AF_INET, SOCK_STREAM, 0);
  if (fd == -1) //file descriptor is invalid
    return (jobject) NULL;
  const char *iface;
  iface = (*env)->GetStringUTFChars(env, device, 0);
  
  strcpy(ifr.ifr_name,iface);
  result = ioctl(fd, SIOCGIFBRDADDR, &ifr);
  close(fd);
  struct sockaddr_in *bcsock =  (struct sockaddr_in *)&ifr.ifr_broadaddr;
  struct in_addr bcaddr = bcsock->sin_addr;


  jint sysaddr = bcaddr.s_addr;
  
  ret_octets = (*env)->NewByteArray(env, 4);
  octets = (*env)->GetByteArrayElements(env, ret_octets, 0);
  octets[3] = (sysaddr >> 24) & 0xff;
  octets[2] = (sysaddr >> 16) & 0xff;
  octets[1] = (sysaddr >> 8) & 0xff;
  octets[0] = sysaddr & 0xff;
  (*env)->ReleaseByteArrayElements(env, ret_octets, octets, 0);
  (*env)->ReleaseStringUTFChars(env,device,iface);
  return ret_octets;
}

JNIEXPORT jbyteArray  JNICALL Java_panoply_network_IfController_getNetmask
(JNIEnv *env, jobject obj, jstring device) {
  struct iwreq ireq;
  struct ifreq ifr;
  int fd = 0;
  int result = -1;
  jbyte *octets;
  jarray ret_octets;
  fd = socket(AF_INET, SOCK_STREAM, 0);
  if (fd == -1) //file descriptor is invalid
    return (jobject) NULL;
  const char *iface;
  iface = (*env)->GetStringUTFChars(env, device, 0);
  
  strcpy(ifr.ifr_name,iface);
  result = ioctl(fd, SIOCGIFNETMASK, &ifr);
  close(fd);
  struct sockaddr_in *nmsock =  (struct sockaddr_in *)&ifr.ifr_netmask;
  struct in_addr nmaddr = nmsock->sin_addr;


  jint sysaddr = nmaddr.s_addr;
  
  ret_octets = (*env)->NewByteArray(env, 4);
  octets = (*env)->GetByteArrayElements(env, ret_octets, 0);
  octets[3] = (sysaddr >> 24) & 0xff;
  octets[2] = (sysaddr >> 16) & 0xff;
  octets[1] = (sysaddr >> 8) & 0xff;
  octets[0] = sysaddr & 0xff;
  (*env)->ReleaseByteArrayElements(env, ret_octets, octets, 0);
  (*env)->ReleaseStringUTFChars(env,device,iface);
  return ret_octets;
}

JNIEXPORT void JNICALL Java_panoply_network_IfController_ConfigureInterface
  (JNIEnv *env, jobject obj, jstring device, jstring command) {
  const char *dev = (*env)->GetStringUTFChars(env,device,0);
  const char *cmd = (*env)->GetStringUTFChars(env,command,0);
  configureIfSettings(dev, cmd);
  (*env)->ReleaseStringUTFChars(env,device,dev);
  (*env)->ReleaseStringUTFChars(env,command,cmd);
  return;
}


void configureIfSettings(const char *device, const char *args) {
  int result = 0;
  int fd = -1;
  struct iwreq ireq;
  struct ifreq ifr;
  struct sockaddr_in* addr=NULL;
  struct sockaddr* addrp=NULL;

  int *ptr;
  int i,j,k=0;
  char *ip;
  char *gw;
  char *bc;
  char *nm;
  char *cmd;
  int length;

  int setip = 0;
  int setbc = 0;
  int setnm = 0;
  int setgw = 0;
  
  if(fd == -1) {  //try to get a handle on a socket
    fd = socket(AF_INET, SOCK_STREAM, 0);
    if (fd == -1) //file descriptor is invalid
      return;
  }

  //copy the interface name into the proper ireq entry for the ioctl call
  //must identify the structure used by the OS 
  //i.e. eth0, eth1, wlan0, etc.
  strcpy(ireq.ifr_ifrn.ifrn_name, device);
  

  //Parse each arguments
  for(i=0;i<1024;i++) { //get attribute
    switch (args[i]) {
      
    case '|': //end of the command
      i=1024; 
      break;
      
    case 'i': //static IP
      i+=2;
      for(j=i;j<1024;j++) {
	if(args[j]==',') {j--; break;}
      }
      
      ip = malloc(sizeof(char)*(j-i)+2);
      strncpy(ip,args+i,j-i+1);
      ip[j-i+1] = '\0';
      //printf("IP address: %s\n",ip);
      setip = 1;
      
      i = j+1;     

      break;
      
    case 'n': //netmask 
      i+=2;
      for(j=i;j<1024;j++) {
	if(args[j]==',') {j--; break;}
      }
      
      nm = malloc(sizeof(char)*(j-i)+2);
      strncpy(nm,args+i,j-i+1);
      nm[j-i+1] = '\0';
      //printf("Netmask: %s\n",nm);
      setnm = 1;
      
      i = j+1;     

      break;
      

    case 'b': //Broadcast
      i+=2;
      for(j=i;j<1024;j++) {
	if(args[j]==',') {j--; break;}
      }
      
      bc = malloc(sizeof(char)*(j-i)+2);
      strncpy(bc,args+i,j-i+1);
      bc[j-i+1] = '\0';
      //printf("Broadcast address: %s\n",bc);
      setbc = 1;
      
      i = j+1;     

      break;
      


    case 'g': //Gateway
      i+=2;
      for(j=i;j<1024;j++) {
	if(args[j]==',') {j--; break;}
      }
      
      gw = malloc(sizeof(char)*(j-i)+2);
      strncpy(gw,args+i,j-i+1);
      gw[j-i+1] = '\0';
      //printf("Gateway: %s\n",gw);
      setgw = 1;
      
      i = j+1;     

      break;
      



    default: 
      break;
    }
  }
    
  
  if(setip) {
    memset( &ifr, 0, sizeof( struct ifreq ) );
    addrp = (struct sockaddr *)&(ifr.ifr_addr);
    addr= (struct sockaddr_in *)addrp;
    memset(addr, 0, sizeof( struct sockaddr) );
    //    addr->sin_len=sizeof(struct sockaddr_in);
    addr->sin_family=AF_INET;
    addr->sin_addr.s_addr=inet_addr(ip);
    strcpy(ifr.ifr_ifrn.ifrn_name, device);

      for(j = 0;j<500;j++) { //don't loop forever
	result = ioctl(fd, SIOCSIFADDR, &ifr);
	if(result!=-1) break;
	usleep(2000);
      }
      //printf("set IP addr: %d %d\n",result,j);
    free(ip);
  }

  if(setbc) {
    memset( &ifr, 0, sizeof( struct ifreq ) );
    addrp = (struct sockaddr *)&(ifr.ifr_addr);
    addr= (struct sockaddr_in *)addrp;
    memset(addr, 0, sizeof( struct sockaddr) );
    //    addr->sin_len=sizeof(struct sockaddr_in);
    addr->sin_family=AF_INET;
    addr->sin_addr.s_addr=inet_addr(bc);
    strcpy(ifr.ifr_ifrn.ifrn_name, device);

      for(j = 0;j<500;j++) { //don't loop forever
	result = ioctl(fd, SIOCSIFBRDADDR, &ifr);
	if(result!=-1) break;
	usleep(2000);
      }
      //printf("set Broadcast addr: %d %d\n",result,j);
    free(bc);
  }

  if(setnm) {
    memset( &ifr, 0, sizeof( struct ifreq ) );
    addrp = (struct sockaddr *)&(ifr.ifr_addr);
    addr= (struct sockaddr_in *)addrp;
    memset(addr, 0, sizeof( struct sockaddr) );
    //    addr->sin_len=sizeof(struct sockaddr_in);
    addr->sin_family=AF_INET;
    addr->sin_addr.s_addr=inet_addr(nm);
    strcpy(ifr.ifr_ifrn.ifrn_name, device);

      for(j = 0;j<500;j++) { //don't loop forever
	result = ioctl(fd, SIOCSIFNETMASK, &ifr);
	if(result!=-1) break;
	usleep(2000);
      }
      //printf("set Netmask: %d %d\n",result,j);
    free(nm);
  }

  if(setgw) {
    cmd = malloc(1024);
    memset(cmd,0,1024);
    sprintf(cmd,"/sbin/route add default gw %s",gw);
    system(cmd);
    free(cmd);
    free(gw);
 }
    
  close(fd);
  return;
  
}

