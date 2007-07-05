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
#include <errno.h>


#include <jni.h>
#include "linux/jni_md.h"
#include <linux/if.h>
#include <linux/wireless.h>
#include <sys/ioctl.h>
#include "panoply_network_WiFiController.h"

int errno;
static int sockfd = -1;

static inline int iw_set_ext(int, const char *, int, struct iwreq *);


#define ERR_SET_EXT(rname, request) \
        fprintf(stderr, "Error for wireless request \"%s\" (%X) :\n", \
                rname, request)

#define IW_SET_EXT_ERR(skfd, ifname, request, wrq, rname) \
        do { \
        if(iw_set_ext(skfd, ifname, request, wrq) < 0) { \
                ERR_SET_EXT(rname, request); \
                fprintf(stderr, "    SET failed on device %-1.16s ; %s.\n", \
                        ifname, strerror(errno)); \
                return(-5); \
        } } while(0)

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

  if(sockfd == -1) {  //try to get a handle on a socket  
	  sockfd = iw_sockets_open();
    if (sockfd == -1) //file descriptor is invalid
      return;
  }

  //copy the interface name into the proper ireq entry for the ioctl call
  //must identify the structure used by the OS 
  //i.e. eth0, eth1, wlan0, etc.
  //strcpy(ireq.ifr_ifrn.ifrn_name, device);
  strcpy(ireq.ifr_name,device);
  //printf("WiFiControllerNative: Starting to configure interface with cmd %s.\n",args);  
  fflush(stdout);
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
      if(length/2>1) {
	      setwepkey = 1;
      } else {
	      free(wepkey);
      }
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
 //     printf("channel: %d\n",channel);
      
      i++;
      setchannel = 1;
      break;
      
    default: 
      break;
    }
  } 
  
  if(setessid) {
   // ioctl (sockfd,SIOCIWFIRSTPRIV +0x1, &ireq); //reset the card
    
	    
    ireq.u.essid.pointer = (caddr_t) essid;
    ireq.u.essid.length = strlen(essid)+1;

    if(ireq.u.essid.length>IW_ESSID_MAX_SIZE) {printf("ESSID too long!\n"); return;}
    
    ireq.u.essid.flags = 1;

	IW_SET_EXT_ERR(sockfd, device, SIOCSIWESSID, &ireq, "Set ESSID");
        for(j = 0;j<500;j++) { //don't loop forever
		
	   		result = iw_set_ext(sockfd, device, SIOCSIWESSID, &ireq);    
          //result = ioctl(fd, SIOCSIWESSID, &ireq);    
	          if(result!=-1) break;
	          usleep(10000);
    }
	//printf("WiFiControllerNative: Result is %d\n",result);

  }

  if(setwepkey && (!strcasecmp(wepkey, "off"))) {
	setwepkey = 0;
	}

  if(!setwepkey) {
    ireq.u.data.pointer = (caddr_t) NULL;
    ireq.u.data.length = 0;
    ireq.u.data.flags = 0;
  //  ireq.u.encoding.pointer = 0;
  //  ireq.u.encoding.length = 0;
    ireq.u.data.flags |= IW_ENCODE_DISABLED;
    ireq.u.data.flags |= IW_ENCODE_NOKEY;
      result = ioctl(sockfd, SIOCSIWENCODE, &ireq);
  }

if(setwepkey) {
    ireq.u.encoding.pointer = (caddr_t) wepkey;
    ireq.u.encoding.length = strlen(wepkey);
    
    if(ireq.u.encoding.length>IW_ENCODING_TOKEN_MAX) {printf("Wepkey too long!\n"); return;}
    
    ireq.u.encoding.flags = 1;
  }
    for(j = 0;j<500;j++) { //don't loop forever

      result = ioctl(sockfd, SIOCSIWENCODE, &ireq);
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
      
      result = ioctl(sockfd, SIOCSIWMODE, &ireq);
      
    }
   
    if(setchannel) {
	ireq.u.freq.m = channel;
	ireq.u.freq.flags = IW_FREQ_FIXED;	
	result = ioctl(sockfd,SIOCSIWFREQ,&ireq);
	
	}
	 
    if(setessid)
      free(essid);
    //close(sockfd);
    return;
}

int
iw_sockets_open(void)
{
  static const int families[] = {
    AF_INET, AF_IPX, AF_AX25, AF_APPLETALK
  };
  unsigned int  i;
  int           sock;

  /*
   * Now pick any (exisiting) useful socket family for generic queries
   * Note : don't open all the socket, only returns when one matches,
   * all protocols might not be valid.
   * Workaround by Jim Kaba <jkaba@sarnoff.com>
   * Note : in 99% of the case, we will just open the inet_sock.
   * The remaining 1% case are not fully correct...
   */

  /* Try all families we support */
  for(i = 0; i < sizeof(families)/sizeof(int); ++i)
    {
      /* Try to open the socket, if success returns it */
      sock = socket(families[i], SOCK_DGRAM, 0);
      if(sock >= 0)
        return sock;
  }

  return -1;
}

static inline int
iw_set_ext(int                  skfd,           /* Socket to the kernel */
           const char *         ifname,         /* Device name */
           int                  request,        /* WE ID */
           struct iwreq *       pwrq)           /* Fixed part of the request */
{
  /* Set device name */
  strncpy(pwrq->ifr_name, ifname, IFNAMSIZ);
  /* Do the request */
  return(ioctl(skfd, request, pwrq));
}




int main(int argc, char **argv) {
  configureWiFiSettings(argv[1],argv[2]);

}
	
