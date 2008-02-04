package panoply.iface;

import java.util.Vector;
import org.gnu.readline.ReadlineCompleter;
import panoply.sphere.SpherePrefs;
import panoply.utils.SortedVector;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;
import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;

public class ReadlineInterfaceCompleter extends DefaultStatelessAnalyzerObject implements ReadlineCompleter {
	SortedVector<String> commands;
	public ReadlineInterfaceCompleter(SpherePrefs sp, String []cmds) {
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
		
		Vector<String> v = sp.getCmds(); 
		commands = new SortedVector();
		for(int j = 0;j<v.size();j++)
			commands.insert((String) v.elementAt(j));
		for(int i = 0;i<cmds.length;i++) 
			commands.insert(cmds[i]);
	}
	
	public String completer(String arg0, int arg1) {
		
		for(int i = 0; i<commands.size(); i++) {
			String candidate = commands.elementAt(i);
			if(candidate.startsWith(arg0)) {
				if(arg1 == 0) return candidate;
				else arg1--;
			}
		}
		return null;	
	}
}
