/*
 * Created on Nov 23, 2004
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.doorman;

import java.net.*;
import java.io.*;
import javax.net.ssl.*;

/**
 * @author kfe
 * 
 * TODO To change the template for this generated type comment go to Window -
 * Preferences - Java - Code Style - Code Templates
 */

public class DoormanSocketListener implements Runnable {
	ServerSocket ssock;

	public DoormanSocketListener(ServerSocket ss) {
		ssock = ss;
	}

	/*
	 * (non-Javadoc)
	 * 
	 * @see java.lang.Runnable#run()
	 */

	public void run() {
		System.out.println("Running DoormanSocketListener.");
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
