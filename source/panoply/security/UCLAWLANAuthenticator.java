package panoply.security;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;

import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;

public class UCLAWLANAuthenticator implements Runnable {
     String username;
	 String password;
	 String command[];
	 Runtime rt;
	 Process p;
	 InputStream is;
	 OutputStream os;
	 BufferedReader br;
	 BufferedWriter bw;
	 String tmp;
	 
	 public UCLAWLANAuthenticator() {
		 username = SpherePrefs.getProperty("UCLAWLAN.username", "username");
		 password = SpherePrefs.getProperty("UCLAWLAN.password", "password");
		 if(username !=null && password !=null)
			 command  = new String[] {"/usr/local/bin/vpnclient", "connect", "UCLAVPN","user",username,"pwd",password};
		 Thread t = new Thread(this);
		 t.start();
	 }
	 
	 public void run() {
		 Debug.println("Running UCLAWLAN authenticator");
		 try {
	 	    rt = Runtime.getRuntime();
			 p = rt.exec(command);
		    is = p.getInputStream();
			os = p.getOutputStream();
		    br = new BufferedReader(new InputStreamReader(is));
			bw = new BufferedWriter(new OutputStreamWriter(os));
			tmp = br.readLine();
			bw.write("y\n");
	        while(true) {
			while(br.ready()){
	                tmp = br.readLine();
	            }
			bw.write("y\n");
			bw.flush();
			Thread.sleep(2000);
	        }
			
        } catch (Exception ioe) {ioe.printStackTrace();}
 }
	 public static void main(String args[]) {
		 UCLAWLANAuthenticator uaw = new UCLAWLANAuthenticator();
	 }
}
