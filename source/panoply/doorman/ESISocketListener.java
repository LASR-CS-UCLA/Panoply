/*
 * Created on Feb 9, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.doorman;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.SocketException;

import javax.net.ssl.SSLSocket;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.ProtocolID;

import analyzer.*;
import analyzer.log.AnalyzerEventParameter;
import analyzer.object.DefaultStatelessAnalyzerObject;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class ESISocketListener extends DefaultStatelessAnalyzerObject implements Runnable {
	ServerSocket ssock;
	Doorman dm;
    Thread eslthread;
	protected boolean killed = false;
    public ESISocketListener(ServerSocket ss, Doorman doorman) {
		ssock = ss;
		dm = doorman;
        eslthread = new Thread(this,"ESISocketListener");
        eslthread.start();
        if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
    }

	public void run() {
		SSLSocket sock;
		ESISession session;
		Thread t;
		try {
			ssock.setSoTimeout(3500);
		} catch (SocketException e) {			
		}
		while (!killed) {
			//System.out.println("ESI looping");
            try {
				sock = (SSLSocket) ssock.  accept();
				
				session = new ESISession(sock, dm);
				
				if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
						ProtocolID.P_ESI_SESSION_CREATE,
						session,	// created object 
						this,		// creator
						this,		// causer
						AnalyzerEventParameter.create(sock) // extra param
						);
				
				t = new Thread(session,"ESISession to " + sock.getInetAddress().getHostAddress());
				t.start();
			} catch (IOException ie) {
			}
            Thread.yield();
		}

	}

	public void kill() {
		this.killed = true;
	}
}
