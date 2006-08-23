package panoply.iface;


import java.io.*;
import java.util.StringTokenizer;


import panoply.event.*;
import panoply.network.*;
import panoply.sphere.SpherePrefs;

import panoply.apps.analyzer.*;

public class ProbeInterface extends Interface {
   protected BufferedReader in;
   protected PrintStream out;

  public ProbeInterface() {
      this(System.in, System.out);
   }

	public ProbeInterface(InputStream in, PrintStream out) {
		if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyObjectCreated(this);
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
		      
				if (PanoplyTraceLogger.on) 
					PanoplyTraceLogger.logPanoplyEventRecved(
							DefaultPanoplyExtraEventTypes.PANOPLY_COMMAND_LINE_IF(s), this, null);
				
		      if (s.equals("shutdown")) System.exit(0);
		      
		      else if (s.equals("threads")) {
					if (PanoplyTraceLogger.on) 
						PanoplyTraceLogger.logPanoplyEventProcessing(
								DefaultPanoplyExtraEventTypes.PANOPLY_COMMAND_LINE_IF(s), this, null);
			  
				  Thread[] tarray = new Thread[100];
				  int numThreads = Thread.enumerate(tarray);
				 
				  for (int i=0; i<numThreads; i++) {
				      out.println(">>>>> " + tarray[i].toString());
				  }
		      }
		      
		      else if(s.startsWith("connect")) {
					if (PanoplyTraceLogger.on) 
						PanoplyTraceLogger.logPanoplyEventProcessing(
								DefaultPanoplyExtraEventTypes.PANOPLY_COMMAND_LINE_IF(s), this, null);
		          String sphereaddr = s.replaceAll("connect","");
	              Network spherenet = new Network(sphereaddr);
	              JoinEvent je = new JoinEvent(spherenet);
	              assert(sa != null);
	              assert(je != null);
	              if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyEventSending(je, this, sa);
	              sa.queueEvent(je);
		      }
	          else if(s.startsWith("probe")) {
				if (PanoplyTraceLogger.on) 
					PanoplyTraceLogger.logPanoplyEventProcessing(
							DefaultPanoplyExtraEventTypes.PANOPLY_COMMAND_LINE_IF(s), this, null);
	              String rest = s.substring(5);
	              StringTokenizer st = new StringTokenizer(rest," ");
	              Network spherenet = new Network(st.nextToken());
	              spherenet.setNetworkDesc(st.nextToken());
	              spherenet.setNetworkName(st.nextToken());
	              Event e = new Event(new EventType(EventType.APPLICATION), new EventSubType(EventSubType.START));
	              e.setUserType("CommunityProbeStart");
	              e.setAttachment(spherenet);      
	              if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyEventSending(e, this, sa);
	              sa.queueEvent(e);
	          }  else if(s.startsWith("stopprobe")) {
				if (PanoplyTraceLogger.on) 
					PanoplyTraceLogger.logPanoplyEventProcessing(
							DefaultPanoplyExtraEventTypes.PANOPLY_COMMAND_LINE_IF(s), this, null);
	              Event e = new Event(new EventType(EventType.APPLICATION), new EventSubType(EventSubType.START));
	              e.setUserType("CommunityProbeStop");
	              if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyEventSending(e, this, sa);
	              sa.queueEvent(e);
	          }	
	      }	  
      } catch(Exception e){e.printStackTrace();}		
      return this; 
    }    
}
