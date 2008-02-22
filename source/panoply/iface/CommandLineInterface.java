package panoply.iface;


import java.io.*;
import java.net.InetAddress;
import java.util.Random;
import java.util.StringTokenizer;



import panoply.event.*;
import panoply.location.SemanticLocationMapper;
import panoply.network.*;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereID;
import panoply.sphere.SpherePrefs;
import panoply.spherecrafter.SphereCrafter;
import panoply.location.RawTextDatabase;
import panoply.event.scopes.TtlEventScope;
import panoply.utils.debug.Debug;

import analyzer.event.AnalyzerEvent;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;


public class CommandLineInterface extends Interface {
    protected BufferedReader in;
    protected PrintStream out;
    protected SpherePrefs sp;
    protected EventReceiver er;
	int n = 0;
	
	public static String COMMAND_LOCMODE = "locmode";
	public static String COMMAND_SETLOC = "setloc";
	public static String COMMAND_DROPEVENT = "dropevent";
	
	String cmds[] = new String [] { "shutdown", "threads", "connect", "addrelation", 
			"reloadprefs", 
			"reloaddb", "launch", "listdb", "removedb", "defaultdb", "renamedb", 
			COMMAND_SETLOC,
			"relations", "disconnect", 
			"location", "interests" , "policy", "createsphere", "polqueryperf",
			COMMAND_DROPEVENT
			};
	
    public CommandLineInterface() {
        this(System.in, System.out);
    }
    
    public CommandLineInterface(InputStream in, PrintStream out) {
        this.in = new BufferedReader(new InputStreamReader(in));
		//this.in = new BufferedReader(new ReadlineReader(SpherePrefs.getMainSphere().getSpherename()+"> ",ReadlineLibrary.GnuReadline));
        this.out = out;
		
        sp = SpherePrefs.getInstance();
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
    }
    
    protected void setupThread(Thread myThread) {
        myThread.setPriority(Thread.MIN_PRIORITY);
    }
    
    
    protected Interface runInterface() {
		
        setupThread(Thread.currentThread());
        try {
            while(true) {
				out.print(SpherePrefs.getMainSphere().getSpherename() + "> ");
                String s = in.readLine();
                processCommand(s);
            }
            
        } catch(Exception e){
			e.printStackTrace();
		} 
        return this; 
    }
    
	void processCommand(String s) {
		if(s==null) return;
		EventReceiver sa = SpherePrefs.getEventReceiver();
		
		if (PanoplyLogger.on) 
			PanoplyLogger.logPanoplyEventRecved(
					null,		// protocolID
					PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s),
					null,		// sender
					this,		// receiver
					null		// condition
					);
		
		if (s.equals("shutdown")) { 
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
			System.exit(0);
        }
        
        else if (s.equals("threads")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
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
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
            String sphereaddr = s.replaceFirst("connect","");
            try {
                Network spherenet = new Network(sphereaddr);
                JoinEvent je = new JoinEvent(spherenet);
                je.manuallyGenerated = true;
            
	            //assert(sa != null);
	            //assert(je != null);
                if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(je, this, sa);
                sa.queueEvent(je);
                return;
            } catch (StringIndexOutOfBoundsException sibe) {
                System.err.println("Improperly formatted connect.");
            }
			
        }   else if(s.startsWith("launch")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
            String command = s.replaceFirst("launch","").trim();
                sa.queueEvent(new ApplicationLaunchEvent(command));
				return;
        } else if (s.startsWith("addrelation")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
			String relation = s.replaceAll("addrelation","");
			Event evt = new Event(new EventType(EventType.MEMBERSHIP), 
					  new EventSubType(EventSubType.SET));
			evt.setAttachment(relation.trim());
			
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(evt, this, sa);
			sa.queueEvent(evt);
			return;
        } else if (s.startsWith("reloadprefs")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
			if(Debug.on) Debug.resetLevels();
			SpherePrefs.getInstance().localSetup(new String [0]);
			return;
		} else if(s.startsWith("ip")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
			System.out.println("IP: " + SphereID.getLocalSID().getIP().getHostName() + ":"+ SphereID.getLocalSID().getPort());
			return;
		} else if (s.startsWith("reloaddb")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
			String databaseName = s.replaceFirst("reloaddb","").trim();
			if (databaseName.equals("")) {
				out.println("Reloading default DB map.  To reload/add other DB, type 'reloaddb otherdbname'");
				assert(SpherePrefs.getMainSphere().getSpheremgr().semanticlocationmapper!=null);
				SpherePrefs.getMainSphere().getSpheremgr().semanticlocationmapper.reloadDB();
		    } else {
				ReloadLocationDBEvent event = new ReloadLocationDBEvent (databaseName);
				event.setScope(new TtlEventScope (1));
	            if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(event, this, sa);
				sa.queueEvent(event);
		    }
		    return;
     	} else if (s.startsWith("removedb")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
     		String databaseName = s.replaceFirst("removedb","").trim();
			if (databaseName.equals("")) {
				out.println("Please specify DB name to be removed");
		    } else {
		    	SemanticLocationMapper slm =SpherePrefs.getMainSphere().getSpheremgr().semanticlocationmapper;
		    	assert (slm!=null);
		    	out.println("Removing DB "+databaseName);
				slm.removeDB(slm.getDatabaseDirName(), databaseName);	// use default dirname and new db name
		    }
			return;
     	} else if (s.startsWith("copydb")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
     		StringTokenizer st = new StringTokenizer (s);
     		if (st.hasMoreTokens()) st.nextToken();
     		else return;
     		String databaseName1, databaseName2;
     		if (st.hasMoreTokens()) databaseName1 = st.nextToken();
     		else return;
     		if (st.hasMoreTokens()) databaseName2 = st.nextToken();
     		else return;
		    SemanticLocationMapper slm =SpherePrefs.getMainSphere().getSpheremgr().semanticlocationmapper;
		    assert (slm!=null);
		    out.println("Copying "+databaseName1+" to "+databaseName2);
		    RawTextDatabase rawDB = new RawTextDatabase (slm.getDatabaseDirName(),databaseName1);
			rawDB.importDB();
			rawDB.setDatabaseName(databaseName2);
			AddLocationDBEvent event = new AddLocationDBEvent (rawDB);
			event.setScope(new TtlEventScope (1));
        	// ANALYZER
            if (PanoplyLogger.on){        	
            	PanoplyLogger.logPanoplyObjectCreated(event, this, null);
            	event.addObjectStateLayer();		// preparing to go down protocol layer
            	PanoplyLogger.logPanoplyEventSending(event, this, sa);
            }
			sa.queueEvent(event);
			return;
     	} else if (s.startsWith("defaultdb")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
     		String databaseName = s.replaceFirst("defaultdb","").trim();
			if (databaseName.equals("")) {
				out.println("Please specify DB name");
		    } else {
		    	SemanticLocationMapper slm =SpherePrefs.getMainSphere().getSpheremgr().semanticlocationmapper;
		    	assert (slm!=null);
		    	out.println("Setting default DB "+databaseName);
				slm.setDefaultDB(databaseName);	// set default db name
		    }
			return;
     	} else if (s.startsWith("listdb")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
	    	SemanticLocationMapper slm =SpherePrefs.getMainSphere().getSpheremgr().semanticlocationmapper;
	    	assert (slm!=null);
     		String[] dblist = slm.getLoadedDatabases ();
     		if ((dblist==null) || (dblist.length<=0)) 
     			out.println("** No DB loaded");
     		else {
     			for (int i=0; i<dblist.length; i++) {
     				if (slm.isDefaultDB(dblist[i])) out.println(dblist[i]+ " (default)");
     				else out.println (dblist[i]);
     			}	// for
     		}	// else
			String option = s.replaceFirst("listdb","").trim();
			if (option.startsWith("-a")) {
				dblist = slm.getAllDatabases();
				if ((dblist!=null) && (dblist.length>0)) {
					out.println("** Not loaded DB:");
					for (int i=0; i<dblist.length; i++)
						out.println(dblist[i]);
				}
			} else out.println("To see other DB map in the DB dir, type 'listdb -a'");
			return;
     	}
		
     	else if (s.startsWith(COMMAND_LOCMODE)){
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
     		StringTokenizer st = new StringTokenizer (s);

     		// command
     		if (st.hasMoreTokens()) st.nextToken();
     		else return;
     		
     		// mode
     		String mode;
     		if (st.hasMoreTokens()) mode = st.nextToken();
     		else {
     			out.println("Missing location mode");
     			return;
     		}
     		
			LocationEvent event = new LocationEvent (EventSubType.LOCATIONMODE);
			event.setAttachment(mode);
			event.setScope(new TtlEventScope (1));
            if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(event, this, sa);
			sa.queueEvent(event);
			return;    		
     	}
		
     	else if (s.startsWith(COMMAND_SETLOC)){
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
     		StringTokenizer st = new StringTokenizer (s);
     		
     		// command
     		if (st.hasMoreTokens()) st.nextToken();
     		else return;
     		
     		String[] dbnameandlocation = new String[2];
     		
     		// database name
     		if (st.hasMoreTokens()) dbnameandlocation[0] = st.nextToken();
     		else {
     			out.println("Missing database name");
     			return;
     		}
     		
     		// location 
     		if (st.hasMoreTokens()) dbnameandlocation[1] = st.nextToken();
     		else {
     			out.println("Missing semantic location name");
     			return;
     		}  
     		
			LocationEvent event = new LocationEvent (EventSubType.MANUALLOC, dbnameandlocation);
			event.setScope(new TtlEventScope (1));
            if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(event, this, sa);
			sa.queueEvent(event);
			return;     		
     	}
     	
     	else if (s.startsWith("relations")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
			String relative = s.replaceFirst("relations","").trim();
			if(relative.length()==0) {
				SpherePrefs.getMainSphere().getSpheremgr().membershipmanager.printMemberships();
				return;
			} else  {
				SpherePrefs.getMainSphere().getSpheremgr().membershipmanager.printMembership(relative);
				return;
			}
     	} else if (s.startsWith("disconnect")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
				String target = s.replaceFirst("disconnect","").trim();
				if(target.length()==0) {
					return;
				} else {
					SpherePrefs.getMainSphere().getSpheremgr().relationmanager.disconnectHandle(target);
					return;
				}
     	} else if(s.startsWith("location")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
			String loc = (String) SpherePrefs.getMainSphere().getSpheremgr().ss.get("Location");
			if(loc!=null) System.out.println(loc);
			return;
     	} else if(s.startsWith("interests")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
			String target = s.replaceFirst("interests","").trim();
			if(target.length()==0) {
				return;
			} else {
				SpherePrefs.getMainSphere().getSpheremgr().relationmanager.printInterests(target);
				return;
			}
     	} else if (s.startsWith("policy")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
            PolicyEvent pe = new PolicyEvent(new EventSubType(EventSubType.START));
            SpherePrefs.getMainSphere().getSpheremgr().queueEvent(pe);
			return;
        } else if (s.startsWith("createsphere")) {
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), // analyzerEventInterface
						this	// processor
						);
			Network esi = SpherePrefs.getMainSphere().getSpheremgr().getESInet();
			SphereCrafter.createNewSphere("testSphere"+(n++),"location",null,null,null,null,new String[] {esi.getGateway().getHostAddress()+":"+esi.getPort()},null);
        } else if (s.startsWith("polqueryperf")) {
            if (PanoplyLogger.on) 
                PanoplyLogger.logPanoplyEventProcessing(
                        PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
                        this    // processor
                        );
            String query = s.substring(13);
            PolicyEvent pe = new PolicyEvent(new EventSubType(EventSubType.QUERY));
            pe.setAttachment(query);
            SpherePrefs.getMainSphere().getSpheremgr().queueEvent(pe);
            return;
        }
		
     	else if (s.startsWith(COMMAND_DROPEVENT)){

			// not implemented now, don't use it
     		
			if (PanoplyLogger.on) 
				PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s), 
						this	// processor
						);
     		StringTokenizer st = new StringTokenizer (s);
     		
     		// command
     		if (st.hasMoreTokens()) st.nextToken();
     		else return;
     		
     		DropEvent dropevent = new DropEvent();
			sa.queueEvent(dropevent);
     		
     		
     		/*
     		String[] dbnameandlocation = new String[2];
     		
     		// database name
     		if (st.hasMoreTokens()) dbnameandlocation[0] = st.nextToken();
     		else {
     			out.println("Missing database name");
     			return;
     		}
     		
     		// location 
     		if (st.hasMoreTokens()) dbnameandlocation[1] = st.nextToken();
     		else {
     			out.println("Missing semantic location name");
     			return;
     		}  
     		
			LocationEvent event = new LocationEvent (EventSubType.MANUALLOC, dbnameandlocation);
			event.setScope(new TtlEventScope (1));
            if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(event, this, sa);
			sa.queueEvent(event);
			return;
			*/     		
     	}
		
        StringTokenizer tokenizer = new StringTokenizer(s);
        if(tokenizer.hasMoreTokens()) {
            SphereApp app = sp.findApp(tokenizer.nextToken());
            if(app!=null) {
                System.out.println("Found app.");
                if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
                		null, 		// protocolID
                		PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s),	// analyzerEventInterface
                		this, 		// forwarder
                		app, 		// receiver
                		null		// unknown conditionEvent
                		);
                app.executeCommand(s.trim());
            } else{
            	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventIgnored(
            			null,
            			PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF(s),	// analyzerEventInterface 
            			this	// receiver
            			);
            }
        }
	}
	
    
}
