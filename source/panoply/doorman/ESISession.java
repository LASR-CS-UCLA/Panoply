/*
 * Created on Feb 11, 2005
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

import panoply.event.*;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class ESISession implements Runnable {
	SSLSocket sock;
	Doorman dm;
	BufferedReader br;
	
	public ESISession (SSLSocket ss, Doorman doorman) {
	sock = ss;	
	dm = doorman;
	}
	
	public void run() {
		
		System.out.println("Got a connection.");
		try {
			sock.startHandshake();
		} catch (SSLHandshakeException she) {
			she.printStackTrace();
		} catch(IOException ie) {
			ie.printStackTrace();
		}
		System.out.println("ESISocketListener: SSL handshake completed.");
		//determine if incoming supplicant will be allowed to
		//advance to candidacy in the sphere
		//
		// * check with trust manager/policy manager
		// * enrollment?
		//
		//
		//if not, shutdown socket
		//else, tell the top level doorman that we've got a candidate
		
		dm.deliverEvent(new CandidateEvent(sock.getInetAddress()));
		
		try {
		br = new BufferedReader(new InputStreamReader(sock
				.getInputStream()));
		br.read();
		} catch(IOException ie) {
			ie.printStackTrace();
		}
	
	}
	
}
