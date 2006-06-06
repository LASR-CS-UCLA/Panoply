package panoply.iface;


import java.io.*;
import java.util.StringTokenizer;
import javax.security.auth.Destroyable;
import org.gnu.readline.Readline;
import org.gnu.readline.ReadlineLibrary;
import org.gnu.readline.ReadlineReader;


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


public class ReadlineInterface extends CommandLineInterface {
    protected BufferedReader in;
    protected PrintStream out;
    protected SpherePrefs sp;
    protected EventReceiver er;
	
	
    public ReadlineInterface() {
        this(System.in, System.out);
    }
    
    public ReadlineInterface(InputStream in, PrintStream out) {
		sp = SpherePrefs.getInstance();
		//this.in = new BufferedReader(nrenew InputStreamReader(in));
		ReadlineInterfaceCompleter ric = new ReadlineInterfaceCompleter(sp,cmds);
		
		this.in = new BufferedReader(new ReadlineReader(SpherePrefs.getMainSphere().getSpherename()+"> ",ReadlineLibrary.GnuReadline));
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
