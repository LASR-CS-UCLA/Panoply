/*
 * Created on Feb 9, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.doorman;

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
public class ESISocketListener implements Runnable {
	ServerSocket ssock;
	Doorman dm;
	public ESISocketListener(ServerSocket ss, Doorman doorman) {
		ssock = ss;
		dm = doorman;
	}

	public void run() {
		System.out.println("Running ExternalSphereInterface.");
		SSLSocket sock;
		BufferedReader br;
		ESISession session;
		Thread t;
		while (true) {
			try {
				System.out.println("Waiting for new connection.");
				sock = (SSLSocket) ssock.accept();
				session = new ESISession(sock, dm);
				t = new Thread(session);
				t.start();
			} catch (IOException ie) {
				ie.printStackTrace();
			}
		}

	}
}
