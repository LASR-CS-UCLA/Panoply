package panoply.iface;


import java.io.*;
import org.gnu.readline.Readline;
import org.gnu.readline.ReadlineLibrary;
import org.gnu.readline.ReadlineReader;


import panoply.event.*;
import panoply.sphere.SpherePrefs;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.log.PanoplyLogger;


public class ReadlineInterface extends CommandLineInterface {
    protected BufferedReader in;
    protected PrintStream out;
    protected SpherePrefs sp;
    protected EventReceiver er;
	
	
    public ReadlineInterface() {
        this(System.in, System.out);
    }
    
    public ReadlineInterface(InputStream in, PrintStream out) {
    	PanoplyAnalyzerEvent anaEvent = null;
		if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyObjectCreated(this);
		
		sp = SpherePrefs.getInstance();
		//this.in = new BufferedReader(nrenew InputStreamReader(in));
		ReadlineInterfaceCompleter ric = new ReadlineInterfaceCompleter(sp,cmds);
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(ric, this, anaEvent);
		
		this.in = new BufferedReader(new ReadlineReader(SpherePrefs.getMainSphere().getSpherename()+"> ",ReadlineLibrary.GnuReadline));

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this.in, this, anaEvent);
		Readline.setCompleter(ric);
		
		this.out = out;
		
        
		
    }
    
    
    protected Interface runInterface() {
        setupThread(Thread.currentThread());
        try {
            while(true) {
                String s = in.readLine();
				processCommand(s);
            }
				
        } catch(Exception e){
			e.printStackTrace();
		} 
        return this; 
    }    
}
