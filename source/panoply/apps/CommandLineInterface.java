package panoply.apps;


import java.io.*;
import panoply.event.*;
import panoply.network.*;
import panoply.sphere.Sphere;
import panoply.sphere.SphereApp;
import panoply.sphere.SpherePrefs;
import panoply.test.*;
import panoply.utils.debug.*;

public class CommandLineInterface extends Interface {
   protected BufferedReader in;
   protected PrintStream out;

  public CommandLineInterface() {
      this(System.in, System.out);
   }

   public CommandLineInterface(InputStream in, PrintStream out) {
      this.in = new BufferedReader(new InputStreamReader(in));
      this.out = out;
  }

   private void setupThread(Thread myThread) {
      myThread.setPriority(Thread.MIN_PRIORITY);
      //PanoplyClient.dc.addDiscoveryListener(this);
      //Thread discoveryThread = new Thread(PanoplyClient.dc);
      //discoveryThread.start();
   }

    
    protected Interface runInterface() {
      EventReceiver sa = SpherePrefs.getEventReceiver();
        setupThread(Thread.currentThread());
      try {
	  while(true) {
	      out.print("Sphere Client> ");
	      out.flush();
	      String s = in.readLine();
//          if(s.equals("debug off")) Debug.on = false;
//          if(s.equals("debug on")) Debug.on = true;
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
	  else if(s.equals("open")) {
		if(sa instanceof DoorRemote) {
			((DoorRemote) sa).start();
		}
	  }

	  else if(s.equals("close")) {
		if(sa instanceof DoorRemote) {
			((DoorRemote) sa).stop();
		}
	  }

	  
	
          else if(s.equals("play")) {
              if(sa instanceof MediaRemote) {
                  ((MediaRemote) sa).start();
              }
          }
          else if(s.equals("pause")) {
              if(sa instanceof MediaRemote) {
                  ((MediaRemote) sa).stop();
              }
          }
          else if(s.equals("back")) {
              if(sa instanceof MediaRemote) {
                  ((MediaRemote) sa).back();
              }
          }
          else if(s.equals("forward")) {
              if(sa instanceof MediaRemote) {
                  ((MediaRemote) sa).forward();
              }
          }

          
      }
	  
      } catch(Exception e){e.printStackTrace();}		
    return this; 
    }

    
}
