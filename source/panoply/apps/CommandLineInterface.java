package panoply.apps;


import java.io.*;
import java.util.StringTokenizer;


import panoply.event.*;
import panoply.location.SemanticLocationMapper;
import panoply.network.*;
import panoply.sphere.RelationManager;
import panoply.sphere.Sphere;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereID;
import panoply.sphere.SphereManager;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;


public class CommandLineInterface extends Interface {
    protected BufferedReader in;
    protected PrintStream out;
    protected SpherePrefs sp;
    protected EventReceiver er;
	
    public CommandLineInterface() {
        this(System.in, System.out);
    }
    
    public CommandLineInterface(InputStream in, PrintStream out) {
        this.in = new BufferedReader(new InputStreamReader(in));
        this.out = out;
		
        sp = SpherePrefs.getInstance();
    }
    
    private void setupThread(Thread myThread) {
        myThread.setPriority(Thread.MIN_PRIORITY);
    }
    
    
    protected Interface runInterface() {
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
                    String sphereaddr = s.replaceFirst("connect","");
                    try {
                        Network spherenet = new Network(sphereaddr);
                        JoinEvent je = new JoinEvent(spherenet);
                    
                    //assert(sa != null);
                    //assert(je != null);
                    sa.queueEvent(je);
                    continue;
                    } catch (StringIndexOutOfBoundsException sibe) {
                        System.err.println("Improperly formatted connect.");
                    }
                } else if (s.startsWith("addrelation")) {
					String relation = s.replaceAll("addrelation","");
					 Event evt = new Event(new EventType(EventType.MEMBERSHIP), 
							  new EventSubType(EventSubType.SET));
					 evt.setAttachment(relation.trim());
		
					 sa.queueEvent(evt);
					continue;
                } else if (s.startsWith("reloadprefs")) {
					if(Debug.on) Debug.resetLevels();
					SpherePrefs.getInstance().localSetup(new String [0]);
					continue;
				} else if(s.startsWith("ip")) {
					System.out.println("IP: " + SphereID.getLocalSID().getIP().getHostName() + ":"+ SphereID.getLocalSID().getPort());
				} else if (s.startsWith("reloaddb")) {
				    String databaseDirName = s.replaceFirst("reloaddb","").trim();
				    if(databaseDirName.equals("")) {
						assert(SpherePrefs.getMainSphere().getSpheremgr().semanticlocationmapper!=null);
						SpherePrefs.getMainSphere().getSpheremgr().semanticlocationmapper.reloadDB();
				    }
				    else
					SpherePrefs.getMainSphere().getSpheremgr().semanticlocationmapper.reloadDB(databaseDirName);
				    continue;
             	} else if (s.startsWith("relations")) {
					String relative = s.replaceFirst("relations","").trim();
					if(relative.length()==0) {
						SpherePrefs.getMainSphere().getSpheremgr().membershipmanager.printMemberships();
					} else 
						SpherePrefs.getMainSphere().getSpheremgr().membershipmanager.printMembership(relative);
             	} else if (s.startsWith("disconnect")) {
						String target = s.replaceFirst("disconnect","").trim();
						if(target.length()==0) {
							
						} else 
							SpherePrefs.getMainSphere().getSpheremgr().relationmanager.disconnectHandle(target);
	             	}  
                StringTokenizer tokenizer = new StringTokenizer(s);
                if(tokenizer.hasMoreTokens()) {
                    SphereApp app = sp.findApp(tokenizer.nextToken());
                    if(app!=null) {
                        System.out.println("Found app.");
                        app.executeCommand(s.trim());
                    }
                }
            }
            
        } catch(Exception e){e.printStackTrace();}		
        return this; 
    }
    
    
}
