package panoply.apps;


import java.io.*;
import java.util.StringTokenizer;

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
    protected SpherePrefs sp;
    
    public CommandLineInterface() {
        this(System.in, System.out);
    }
    
    public CommandLineInterface(InputStream in, PrintStream out) {
        this.in = new BufferedReader(new InputStreamReader(in));
        this.out = out;
        sp = (SpherePrefs) SpherePrefs.getEventReceiver();
    }
    
    private void setupThread(Thread myThread) {
        myThread.setPriority(Thread.MIN_PRIORITY);
    }
    
    
    protected Interface runInterface() {
        EventReceiver sa = SpherePrefs.getEventReceiver();
        sp = (SpherePrefs) sa; //cast to SpherePrefs so we can access the interfaces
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
