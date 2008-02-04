package panoply.security;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;

import javax.net.SocketFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;

import panoply.sphere.SphereManager;
import panoply.utils.debug.Debug;

import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;

public class CSDAuthenticator extends DefaultStatelessAnalyzerObject implements Runnable {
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

	 SSLContext sslctx;
	 SocketFactory sf;
	 
	 public CSDAuthenticator() {
		 initializeSSL();
		 if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this); 
		 Thread t = new Thread(this,"CSDAuthenticator");
		 t.start();
	 }
	 
	 public void run() {
		 Debug.println("Running CSD authenticator");
		 do {
		 try {
			 Thread.sleep(1000);
	 		SSLSocket sock = (SSLSocket) sf.createSocket(InetAddress.getByName("131.179.32.10"),443);
			sock.setUseClientMode(true);
			sock.startHandshake();
        } catch (Exception ioe) {ioe.printStackTrace(); continue;}
		 } while (true);
 }
	 
	void initializeSSL() {
		SphereManager sm = SphereManager.getSphereManager();
		sslctx = sm.sslctx;
		sf = sslctx.getSocketFactory();

	    }

	 public static void main(String args[]) {
		 CSDAuthenticator uaw = new CSDAuthenticator();
	 }
}
