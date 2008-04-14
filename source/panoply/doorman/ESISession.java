/*
 * Created on Feb 11, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.doorman;


import java.io.*;
import java.net.InetAddress;
import java.net.SocketException;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLSocket;

import panoply.event.*;
import panoply.network.Network;
import panoply.sphere.Sphere;
import panoply.sphere.SphereHandle;
import panoply.utils.debug.Debug;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.ProtocolID;
import analyzer.*;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class ESISession extends EventSender implements Runnable {
    private static String moduleName = "ESISession";
	SSLSocket sock;
    Doorman dm;
    
    ObjectInputStream ois = null;
    ObjectOutputStream oos = null;
    JoinEvent je_query = null;
    JoinEvent je_resp = null;
    
    public ESISession (SSLSocket ss, Doorman doorman) {
        sock = ss;	
		try {
			sock.setSoTimeout(Sphere.SOCKET_TIMEOUT); 
		} catch (SocketException se) {se.printStackTrace(); }
        dm = doorman;
        setOutgoingEventHandler(dm);
        
        // ANALYZER: 
        if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
        
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"Got connection from " + sock.getInetAddress().getHostAddress());
    }
    
    public void run() {
        InetAddress addr;
        
        // ANALYZER
        PanoplyAnalyzerEvent anaevt = null;
        if (PanoplyLogger.on) anaevt = PanoplyLogger.logPanoplyEventSending(
        		ProtocolID.P_ESI_SOCK_HANDSHAKE,
        		PanoplyAnalyzerEventTypes.PANOPLY_ESI_SESSION_SOCK_HANDSHAKE,	// event 
        		this,		// sender/creator
        		sock		// receiver
        		);
        
        try {
            sock.startHandshake();
        } catch (SSLHandshakeException she) {
            she.printStackTrace();
        } catch(IOException ie) {
            ie.printStackTrace();
        }
        //if(Debug.on) Debug.println("ESISession: SSL handshake completed.");
                   
        try {
            oos = new ObjectOutputStream(sock.getOutputStream());
            ois = new ObjectInputStream(sock.getInputStream());

        } catch (IOException ioe) {ioe.printStackTrace();}
        try {
            try {
                je_query = (JoinEvent) ois.readObject(); 
                SphereHandle us = (SphereHandle) je_query.getAttachment();
                if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
                		ProtocolID.P_ESI_DOORMAN_UNDEFINE_RECV,			// protocolID
                		je_query,		// analyzerEventInterface
                		ois, 			// sender
                		this, 			// receiver
                		anaevt			// conditionEvent
                		);
                //TODO: determine if incoming supplicant will be allowed to
                //advance to candidacy in the sphere
                //
                // * check with trust manager/policy manager
                // * enrollment?
                //
                //
                //if not, shutdown socket
                //else, tell the top level doorman that we've got a candidate
                
                
                
                
                addr = sock.getInetAddress();
                //TODO: need to send JoinEvent with other info besides IP
                Event suppevt = new SupplicantEvent(sock.getInetAddress()); 
                sendMyEvent(suppevt, je_query);
                
                //assume yes, create response with embedded ISI info
                
				Network myNet = dm.getISInet();
				Network extNet = us.getExternal();
				Network response;
				//if our externally viewed IP is different, use that one
				//but keep the ISInet's port
				if(!myNet.getGateway().equals(us.getExternal().getGateway())) {
					//System.out.println(myNet.getGateway());
					//System.out.println(us.getExternal().getGateway());
					//System.out.println("my network doesn't match supplicant's target, using supplicants");
					response = us.getExternal();
					response.setPort(dm.getISInet().getPort());
					//System.out.println(response.toString());
					//System.out.println("using net : " + response.gwString());
				} else {
					response = dm.getISInet();
					//System.out.println("using my net : " + response.gwString());
					}
				//System.out.println("net hashcode: " + response.hashCode());
				//System.out.println(response.writeOut());
                je_resp = new JoinEvent();
                je_resp.setNetwork(response);
                
                //tell DM
                dm.acquiredCandidate(addr, je_query);
                
                //push event out to the supplicant
                if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
                		ProtocolID.P_ESI_DOORMAN_UNDEFINE_SEND,
                		je_resp,		// analyzerEventInterface
                		this, 			// sender
                		oos, 			// receiver
                		je_query,		// conditionEvent
                		null			// no param
                		);
                oos.writeObject(je_resp);
				if(Debug.on) Debug.println(moduleName,Debug.INFO,"Transferring to ISI -- " + sock.getInetAddress().getHostAddress());        
            } catch (ClassNotFoundException cnfe) {cnfe.printStackTrace();}
            finally {
                sock.close();
            }
        }       catch (IOException ioe) {ioe.printStackTrace();}
    }
}

