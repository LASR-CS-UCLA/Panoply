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

	public ESISocketListener(ServerSocket ss) {
		ssock = ss;
	}

	public void run() {
		System.out.println("Running ExternalSphereInterface.");
		SSLSocket sock;
		BufferedReader br;
		while (true) {
			try {
				sock = (SSLSocket) ssock.accept();

				System.out.println("Got a connection.");
				try {
					sock.startHandshake();
				} catch (SSLHandshakeException she) {
					she.printStackTrace();

				}
				br = new BufferedReader(new InputStreamReader(sock
						.getInputStream()));
				br.read();
				while (true) {
					System.out.println(br.readLine());
				}
			} catch (IOException ie) {
				ie.printStackTrace();
			}
		}

	}
}
