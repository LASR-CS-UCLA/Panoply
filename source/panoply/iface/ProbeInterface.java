package panoply.iface;


import java.io.*;
import java.util.StringTokenizer;


import panoply.event.*;
import panoply.network.*;
import panoply.sphere.SpherePrefs;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;

public class ProbeInterface extends Interface {
   protected BufferedReader in;
   protected PrintStream out;

  public ProbeInterface() {
      this(System.in, System.out);
   }

	public ProbeInterface(InputStream in, PrintStream out) {
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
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
		      
				if (PanoplyLogger.on) 
					PanoplyLogger.logPanoplyEventRecved(
							null,	// protocolID
							PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 	// event
							null,	// sender
							this,	// receiver
							null	// condition
							);
				
		      if (s.equals("shutdown")) System.exit(0);
		      
		      else if (s.equals("threads")) {
					if (PanoplyLogger.on) 
						PanoplyLogger.logPanoplyEventProcessing(
								PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s),	// event
								this	// processor
								);
			  
				  Thread[] tarray = new Thread[100];
				  int numThreads = Thread.enumerate(tarray);
				 
				  for (int i=0; i<numThreads; i++) {
				      out.println(">>>>> " + tarray[i].toString());
				  }
		      }
		      
		      else if(s.startsWith("connect")) {
					if (PanoplyLogger.on) 
						PanoplyLogger.logPanoplyEventProcessing(
								PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s),	// event
								this	// processor
								);
		          String sphereaddr = s.replaceAll("connect","");
	              Network spherenet = new Network(sphereaddr);
	              JoinEvent je = new JoinEvent(spherenet);
	              assert(sa != null);
	              assert(je != null);
	              if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(je, this, sa);
	              sa.queueEvent(je);
		      }
	          else if(s.startsWith("probe")) {
				if (PanoplyLogger.on) 
					PanoplyLogger.logPanoplyEventProcessing(
							PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s),	// event
							this	// processor
							);
	              String rest = s.substring(5);
	              StringTokenizer st = new StringTokenizer(rest," ");
	              Network spherenet = new Network(st.nextToken());
	              spherenet.setNetworkDesc(st.nextToken());
	              spherenet.setNetworkName(st.nextToken());
	              Event e = new Event(new EventType(EventType.APPLICATION), new EventSubType(EventSubType.START));
	              e.setUserType("CommunityProbeStart");
	              e.setAttachment(spherenet);      
	              if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(e, this, sa);
	              sa.queueEvent(e);
	          }  else if(s.startsWith("stopprobe")) {
				if (PanoplyLogger.on) 
					PanoplyLogger.logPanoplyEventProcessing(
							PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s),	// event
							this	// processor
							);
	              Event e = new Event(new EventType(EventType.APPLICATION), new EventSubType(EventSubType.START));
	              e.setUserType("CommunityProbeStop");
	              if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(e, this, sa);
	              sa.queueEvent(e);
	          }	
	      }	  
      } catch(Exception e){e.printStackTrace();}		
      return this; 
    }    
}
