package panoply.security;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;

import panoply.sphere.SphereManager;
import panoply.sphere.SpherePrefs;
import panoply.utils.Measurements;
import panoply.utils.debug.Debug;

import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;

public class UCLAWLANAuthenticator extends DefaultStatelessAnalyzerObject implements Runnable {
     String username;
	 String password;
	 String command[];
	 Runtime rt;
	 Process p;
	 InputStream is;
	 InputStream es;
	 OutputStream os;
	 BufferedReader br;
	 BufferedWriter bw;
	 String tmp;
	 SphereManager mySM;
	 static boolean running = false;
	 
	 public UCLAWLANAuthenticator(SphereManager sm) {
		 mySM = sm;
		 username = SpherePrefs.getProperty("UCLAWLAN.username", "username");
		 password = SpherePrefs.getProperty("UCLAWLAN.password", "password");
		 
		 
		 if(username !=null && password !=null)
			 command  = new String[] {"/usr/local/bin/vpnclient", "connect", "UCLAVPN","user",username,"pwd",password};


		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);       
	 }
	 
	 public void run() {
		 synchronized(this.getClass()) {
			 if(running) return;
			 running = true;
		 }
		 
		 Debug.println("UCLAWLANAuthenticator",Debug.INFO,"Running UCLAWLAN authenticator");
		 if(mySM!=null) {
			 while(!mySM.hasConnection())
				 try {
					 Thread.sleep(500);
				 } catch (InterruptedException ie) { };
		 }

		 try {
			 
			 
			 rt = Runtime.getRuntime();
			 if(Debug.on) Debug.print("UCLAWLANAuthenticator",Debug.INFO,"Starting authenticator...");
			 p = rt.exec(command);
			 //if(Debug.on) Debug.print("UCLAWLANAuthenticator",Debug.INFO,"Destroying authenticator...");
			// p.destroy();
			 
			// p = rt.exec(command);
		    is = p.getInputStream();
			os = p.getOutputStream();
			es = p.getErrorStream();
		    br = new BufferedReader(new InputStreamReader(is));
			BufferedReader bre = new BufferedReader(new InputStreamReader(es));
			bw = new BufferedWriter(new OutputStreamWriter(os));
			tmp = br.readLine();
			//System.out.println(tmp);
			bw.write("y\n");
	        while(true) {
			while(br.ready() || bre.ready()){
	                if(br.ready()) tmp = br.readLine();
	                else if(bre.ready()) tmp = bre.readLine();
					if(Debug.on) Debug.print("UCLAWLANAuthenticator",Debug.INFO,tmp);
					if(tmp.contains("is secure")) {
						Measurements.completedAuthentication = System.currentTimeMillis();
						//Measurements.printStats2();
					}
					if(tmp.contains("erminated")) break;
	            }
			
			if(tmp.contains("erminated")) break;
			//Thread.sleep(1000);
			
			bw.flush();
			
			Thread.sleep(2000);
	        }
			
        } catch (Exception ioe) {ioe.printStackTrace();}  
		finally {
			Debug.println("*******************UCLAWLANAuthenticator stopped!***************");
			running = false;
		}
		
	 }
	 public static void main(String args[]) {
		 UCLAWLANAuthenticator uaw = new UCLAWLANAuthenticator(null);
	 }
}
