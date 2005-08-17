package panoply.apps;


import java.io.*;
import java.util.StringTokenizer;


import panoply.event.*;
import panoply.network.*;
import panoply.sphere.SphereApp;
import panoply.sphere.SpherePrefs;
import panoply.test.*;

public class ProbeInterface extends Interface {
   protected BufferedReader in;
   protected PrintStream out;

  public ProbeInterface() {
      this(System.in, System.out);
   }

   public ProbeInterface(InputStream in, PrintStream out) {
      this.in = new BufferedReader(new InputStreamReader(in));
      this.out = out;
  }

   private void setupThread(Thread myThread) {
      myThread.setPriority(Thread.MIN_PRIORITY);
      //PanoplyClient.dc.addDiscoveryListener(this);
      //Thread discoveryThread = new Thread(PanoplyClient.dc);
      //discoveryThread.start();
   }

    
    public Interface runInterface() {
      EventReceiver sa = SpherePrefs.getEventReceiver();
        setupThread(Thread.currentThread());
      try {
	  while(true) {
	      out.print("Sphere Client> ");
	      out.flush();
	      String s = in.readLine();
	      if (s.equals("shutdown")) System.exit(0);
	      
	      else if (s.equals("threads")) {
		  
		  Thread[] tarray = new Thread[100];
		  int numThreads = Thread.enumerate(tarray);
		 
		  for (int i=0; i<numThreads; i++) {
		      out.println(">>>>> " + tarray[i].toString());
		  }
	      }
	      
	      else if(s.startsWith("connect")) {
	          String sphereaddr = s.replaceAll("connect","");
              Network spherenet = new Network(sphereaddr);
              JoinEvent je = new JoinEvent(spherenet);
              assert(sa != null);
              assert(je != null);
              sa.queueEvent(je);
	      }
          else if(s.startsWith("probe")) {
              String rest = s.substring(5);
              StringTokenizer st = new StringTokenizer(rest," ");
              Network spherenet = new Network(st.nextToken());
              spherenet.setNetworkdesc(st.nextToken());
              spherenet.setNetworkName(st.nextToken());
              Event e = new Event(new EventType(EventType.APPLICATION), new EventSubType(EventSubType.START));
              e.setSupplemental("CommunityProbeStart");
              e.setAttachment(spherenet);      
              sa.queueEvent(e);
          }  else if(s.startsWith("stopprobe")) {
              Event e = new Event(new EventType(EventType.APPLICATION), new EventSubType(EventSubType.START));
              e.setSupplemental("CommunityProbeStop");
              sa.queueEvent(e);
          }


      

      }
	  
      } catch(Exception e){e.printStackTrace();}		
    return this; 
    }

    
}
