/*
 * Created on Feb 11, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.doorman;


import java.io.*;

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
    
    ObjectInputStream ois = null;
    ObjectOutputStream oos = null;
    JoinEvent je_query = null;
    JoinEvent je_resp = null;
    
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
        System.out.println("ESISession: SSL handshake completed.");
        //determine if incoming supplicant will be allowed to
        //advance to candidacy in the sphere
        //
        // * check with trust manager/policy manager
        // * enrollment?
        //
        //
        //if not, shutdown socket
        //else, tell the top level doorman that we've got a candidate
        
        
        
        try {
            ois = new ObjectInputStream(sock.getInputStream());
            oos = new ObjectOutputStream(sock.getOutputStream());
        } catch (IOException ioe) {ioe.printStackTrace();}
        try {
            try {
                je_query = (JoinEvent) ois.readObject(); 
                //examine query, tell the Doorman, 
                //determine if we want this member
                dm.deliverEvent(new SupplicantEvent(sock.getInetAddress()));
                
                //assume yes, create response with embedded ISI info
                
                je_resp = new JoinEvent();
                je_resp.setNetwork(dm.isinet);
                
                //push event out to the supplicant
                oos.writeObject(je_resp);
            } catch (ClassNotFoundException cnfe) {cnfe.printStackTrace();}
            finally {
                sock.close();
            }
        }       catch (IOException ioe) {ioe.printStackTrace();}
    }
}

