/*
 * Created on Feb 9, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;

import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLSocket;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class ISISocketListener implements Runnable {
	ServerSocket ssock;
	SphereManager sm;
	public ISISocketListener(ServerSocket ss, SphereManager spheremgr) {
		ssock = ss;
		sm = spheremgr;
	}

	public void run() {
		System.out.println("Running InternalSphereInterface.");
		SSLSocket sock;
		BufferedReader br;
		ISISession session;
		Thread t;
		while (true) {
			try {
				System.out.println("Waiting for new connection.");
				sock = (SSLSocket) ssock.accept();
				session = new ISISession(sock, sm);
				t = new Thread(session);
				t.start();
			} catch (IOException ie) {
				ie.printStackTrace();
			}
		}

	}
}
