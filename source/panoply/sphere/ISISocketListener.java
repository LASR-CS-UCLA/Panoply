/*
 * Created on Feb 9, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import java.io.BufferedReader;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import javax.net.ssl.SSLSocket;

import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.ProtocolID;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class ISISocketListener extends DefaultStatelessAnalyzerObject implements Runnable {
	ServerSocket ssock;
	SphereManager sm;
	protected boolean killed = false;
	Thread islthread;
	static int counter = 0 ;
	
	public ISISocketListener(ServerSocket ss, SphereManager spheremgr) {
		ssock = ss;
		sm = spheremgr;
		islthread = new Thread(this,"ISISocketListener");
		islthread.start();
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
	}

	public void run() {
		SSLSocket sock;
		BufferedReader br;
		ISISession session;
		Thread t;
		try {
			ssock.setSoTimeout(3500);
		} catch (SocketException e) {			
		}
		while (!killed) {
			try {
				sock = (SSLSocket) ssock.accept();
				session = new ISISession(sock, sm);
				
				if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
						ProtocolID.P_ISI_SOCK_LISTENER_CREATE,
						session,		// createdObject
						this, 			// creatorObject
						null,			// unknown conditionEvent
						null			// no param
						);
				
				t = new Thread(session,"ISISession " + sock.getInetAddress().getHostAddress() + " - " + (counter++));
				t.start();
			} catch (SocketTimeoutException ste) {
					
			} catch (IOException ie) {
				ie.printStackTrace();
			} 
		}

	}
	public void kill() {
		this.killed = true;
	}
}
