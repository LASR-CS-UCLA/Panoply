package panoply.spherecrafter;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Serializable;
import java.io.StringWriter;
import java.io.Writer;
import java.net.InetAddress;
import panoply.event.Event;
import panoply.event.EventReceiver;
import panoply.sphere.SpherePrefs;

public class SphereCrafter {
	static SpherePrefs prefs = SpherePrefs.getInstance();
	
	
	/**
	 * Create new properties file for the sphere-to-be.
	 * Create new directory for the new sphere.
	 * Store properties, vouchers in newly created directory.
	 * Move directory to monitored directory for SphereHarness to instantiate.
	 * 
	 */
	public static void createNewSphere(String sphereName, 
									   String sphereClass, 
									   String policyFile, 
									   String []discoverIfs,
									   String []advertisingIfs,
									   String []defaultApps,
									   String[] defaultParents,
									   Serializable[]vouchers
	) {
		
		String monitorDir = prefs.getProperty("MonitorDirectory","SphereMonitor");
		String templateDir = prefs.getProperty("TemplateDirectory","SphereMonitor");
		
		File newSphereDir = new File(sphereName);
		if(!newSphereDir.mkdir())
			return; //can't create directory
		
		//create new properties file
		File propsFile = new File(newSphereDir,"Panoply.properties");
		FileOutputStream fos = null;
		try {
			fos = new FileOutputStream(propsFile);
		} catch (FileNotFoundException fnfe) { fnfe.printStackTrace(); return; }
		try {
			BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(fos));
			bw.write("NetworkInterface=" + prefs.getProperty("NetworkInterface"));
			bw.write("\nNoPassword=true");
			bw.write("\nPolicyBrowser=no");
			bw.write("\nConfigureNetwork=false");
			bw.write("\nPolicyInitDatabase="+prefs.getProperty("PolicyInitDatabase"));
			bw.write("\nNetworkHardwareAddress="+prefs.getProperty("NetworkHardwareAddress"));
			bw.write("\nPolicyConsole="+prefs.getProperty("PolicyConsole"));
			if(policyFile == null)
				bw.write("\nDefaultPolicyDatabase="+prefs.getProperty("DefaultPolicyDatabase"));
			else
				bw.write("\nDefaultPolicyDatabase="+policyFile);
			bw.write("\nDebugLevel="+5); //for now, debug +5 
			bw.write("\nSphereName="+sphereName);
			bw.write("\nSphereClass="+sphereClass);
			if(defaultParents.length>0)bw.write("\nParentSpheres=");
			for(int i  = 0;i<defaultParents.length;i++) {
				if(i>0) bw.write(",");
				bw.write(defaultParents[i]);
			}
				
			bw.flush();
			fos.close();
		} catch (IOException ie) {ie.printStackTrace();}
		
		//create vouchers
		
		//create start script
		File startScript = new File(templateDir,"startPanoply");
		File newStartScript = new File(newSphereDir,"startPanoply");
		try {
			copy(startScript,newStartScript);
			System.out.println(newStartScript.getAbsolutePath());
			Process p = Runtime.getRuntime().exec("chmod u+x " + newStartScript.getAbsolutePath());
			p.waitFor();
		} catch (IOException ie) { 
			ie.printStackTrace();
		} catch (InterruptedException ie) {
			ie.printStackTrace();
		}
		
		
		
		
		//move the newly created directory
		newSphereDir.renameTo(new File(monitorDir,sphereName));
		
	}
	
    // Copies src file to dst file.
    // If the dst file does not exist, it is created
    static void copy(File src, File dst) throws IOException {
        InputStream in = new FileInputStream(src);
        OutputStream out = new FileOutputStream(dst);
    
        // Transfer bytes from in to out
        byte[] buf = new byte[1024];
        int len;
        while ((len = in.read(buf)) > 0) {
            out.write(buf, 0, len);
        }
        in.close();
        out.close();
    }


	
	public static void main(String args[]) {
		createNewSphere("loc1","location",null,null,null,null,null,null);
	}
	
}
