/*
 * Created on Nov 18, 2004
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.doorman;

import java.net.*;
import javax.net.*;
import javax.net.ssl.*;
import java.security.*;
import java.security.cert.*;

import java.io.*;

import panoply.security.*;


/***************************************
 * Doorman
 *********
 *
 * @author kfe
 */
public class Doorman implements Runnable {

	public Doorman() {
	ExternalSphereInterface esi = new ExternalSphereInterface();
	//DiscoveryManager discmgr = new DiscoveryManager();
	//AdvertManager advertmgr = new AdvertManager();
	//JoinManager joinmgr = new JoinManager();
	
	//connect to local sphere manager
	}	

	public static void main(String args[]) {
		Doorman doorman = new Doorman();
		Thread t = new Thread(doorman);
		t.start();
	}
	
	public void run() {
		//Event handler
		
	}
	
}


