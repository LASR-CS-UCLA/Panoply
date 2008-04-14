/*
 * Created on Feb 9, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.doorman;

import java.io.*;
import java.net.*;
import javax.net.ssl.*;
import java.security.*;
import java.util.Vector;

import panoply.security.*;
import panoply.sphere.*;
import panoply.utils.debug.Debug;
import panoply.network.*;
import panoply.event.*;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.ProtocolID;
import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;

/**
 * @author kfe
 * 
 * TODO To change the template for this generated type comment go to Window -
 * Preferences - Java - Code Style - Code Templates
 */
public class JoinManager extends DefaultStatelessAnalyzerObject{
    Doorman dm; //my parent doorman
    
    KeyManager keymgrs[] = new KeyManager[1];
    TrustManager trustmgrs[] = new TrustManager[1];
    
    KeyStore ks;
    char password[];
    PanoplyX509KeyManager pkm = null;
    PanoplyX509TrustManager ptm = null;
    SecureRandom sr = new SecureRandom();
    SSLSocketFactory sf;
    SSLContext sslctx;
    SphereManager sm;
    Vector<Network> outstandingJoins = new Vector<Network>(10);
	
    public JoinManager(Doorman dm, SphereManager sm) {
        this.dm = dm;
        this.sm = sm;
        password = sm.password;
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				this,	// created
				dm,		// creator
				null	// unknown causer
				);
		
        try {
            initializeSSLClient();
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        
    }

    /**
     * join This method connects to specified Sphere's external interface and
     * initiates a TLS connection. Once TLS and the initial join has been
     * completed, the remote Sphere will pass us the InetAddress of the Sphere's
     * internal manager, and we pass back to our SphereManager.
     * 
     * @param sh
     * @param precondition:			for ANALYZER only (can be NULL)
     * @throws IOException
     * @throws UnknownHostException
     * @throws SocketException
     * @throws SocketTimeoutException
     */
    public void join(SphereHandle sh, PanoplyAnalyzerEvent precondition) throws IOException, UnknownHostException, SocketException, SocketTimeoutException {
        ObjectInputStream ois = null;
        ObjectOutputStream oos = null;
        JoinEvent je_resp = null;
        JoinEvent je_query = null;
        // connect to external Doorman
        // provide any necessary credentials

        je_query = new JoinEvent();
		je_query.setAttachment(sh);
        SSLSocket sock = null;
		if(Debug.on) Debug.println("JoinManager",Debug.DETAIL,"JoinThread - trying to connect");
		PanoplyAnalyzerEvent anaEvent  = null; 
		if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventProcessing(
				ProtocolID.P_JOINMAN_SOCK_CONNECT_PROCESSING,			// protocolID
				PanoplyAnalyzerEventTypes.PANOPLY_DOORMAN_JOIN_MANAGER_SOCKET_CONNECT, // analyzerEventInterface				
				this, 			// sender
				sh, 			// processor
				precondition,	// condition causer
				null			// no param
				);
        try {
            sock = (SSLSocket) sh.connectExternal(sf);
        } catch (SocketException se) {
            throw se;
        } catch (SocketTimeoutException ste) {
			throw ste;
        }
		catch (IOException ie) {
            ie.printStackTrace();
        } 
				
		if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventProcessed(
				ProtocolID.P_JOINMAN_SOCK_CONNECT_PROCESSED,
				PanoplyAnalyzerEventTypes.PANOPLY_DOORMAN_JOIN_MANAGER_SOCKET_CONNECT,	// analyzerEventInterface
				this, 			// sender
				sh, 			// processor
				anaEvent,		// conditionEvent
				null			// no param
				);
		
		if(Debug.on) Debug.println("JoinManager",Debug.DETAIL,"JoinThread: connected to " + sh.getExternal());
        sock.setUseClientMode(true);
		if(Debug.on) Debug.println("JoinManager",Debug.DETAIL,"JoinThread: set use client mode " + sh.getExternal());
		sock.setSoTimeout(Sphere.SOCKET_TIMEOUT);
		sock.startHandshake();
		if(Debug.on) Debug.println("JoinManager",Debug.DETAIL,"JoinThread: handshake with " + sh.getExternal());
        ois = new ObjectInputStream(sock.getInputStream());
        oos = new ObjectOutputStream(sock.getOutputStream());
		if(Debug.on) Debug.println("JoinManager",Debug.DETAIL,"JoinThread: Got streams for " + sh.getExternal());
        try {
        		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
        				ProtocolID.P_JOINMAN_DOORMAN_UNDEFINE_SEND,
        				je_query, this, oos, anaEvent, null);
                oos.writeObject(je_query);
				if(Debug.on) Debug.println("JoinManager",Debug.DETAIL,"JoinThread: Wrote object out, attempting to read from " + sh.getExternal());        
                je_resp = (JoinEvent) ois.readObject();
                if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
                		ProtocolID.P_JOINMAN_DOORMAN_UNDEFINE_RECV,
                		je_resp, ois, this, null);
			
                if(Debug.on) Debug.println("JoinManager",Debug.DETAIL,"completed SSL handshake with ESI @ " + sh.getExternal());

                //send an event to our sphere manager indicating a successful sphere connection
                sh.setInternal(je_resp.getNetwork());
				
				//make sure these are consistent
				//TODO: clean this up - kfe
				System.out.println(sh.getExternal());
				System.out.println(je_resp);
				System.out.println(je_resp.getNetwork());
				System.out.println(je_resp.getNetwork().networkName());
				//sh.getExternal().setNetworkName(je_resp.getNetwork().networkName());
				
				if(Debug.on) Debug.println("JoinManager",Debug.INFO,"	 info " + je_resp.getNetwork());
                sh.setSphereid(je_resp.eventproducer);
				if(Debug.on) Debug.println("JoinManager",Debug.INFO,"Got sphere ID " + je_resp.eventproducer);
	            dm.achievedCandidateStatus(sh,je_resp);
            
            } catch (ClassNotFoundException cnfe) {cnfe.printStackTrace();} 
 
            finally {
                sock.close();
         }	        
    }
        

    // once we are approved as a candidate
    // connect to external SphereManager

    public static void main(String args[]) throws IOException {
        JoinManager jm = new JoinManager(null, null);
        Network testnet = new Network(Network.SPHERE, "testnet");
        testnet.setGateway(InetAddress.getByName("dover.cs.ucla.edu"));
        testnet.setPort(1066);

        jm.join(new SphereHandle(testnet), null);

    }

    void initializeSSLClient() throws IOException {
        FileInputStream fis = null;
        try {
            sslctx = SSLContext.getInstance("TLS");
            if(Sphere.getProps().usesJessie)
				ks = KeyStore.getInstance("PKCS12");	
            else
				ks = KeyStore.getInstance(KeyStore.getDefaultType());
            try {
                try {
                    fis = new FileInputStream("PanoplyKeyStore");
                    ks.load(fis, password);
                } catch (FileNotFoundException fnfe) {
                    try {
                        ks.load(null, null);
                    } catch (IOException ie) {
                        ie.printStackTrace();
                    }
                }
            } catch (java.security.cert.CertificateException ce) {
                ce.printStackTrace();
            } finally {
                if (fis != null)
                    fis.close();
            }

            sr.nextInt(); // get a SecureRandom int

            ptm = new PanoplyX509TrustManager(ks); // create
            // panoply
            // trust
            // manager
            trustmgrs[0] = ptm;

            pkm = new PanoplyX509KeyManager(ks, password); // create
            // panoply
            // key
            // manager
            keymgrs[0] =  pkm;

        } catch (NoSuchAlgorithmException NSAE) {
            if(Debug.on) Debug.println("JoinManager",Debug.WARNING,"SSLContext cannot find JSSE protocols!");
            NSAE.printStackTrace();
        } catch (KeyStoreException kse) {
            kse.printStackTrace();
        } catch (UnrecoverableKeyException uke) {
            uke.printStackTrace();
        }

        try { // initialize SSL with key and trust managers, and secure random
            // int
            sslctx.init(keymgrs, trustmgrs, sr);
        } catch (KeyManagementException kme) {
            kme.printStackTrace();
        }

        String aliases[] = pkm.getServerAliases("RSA", null);
        if (aliases == null) {
            if(Debug.on) Debug.println ("JoinManager",Debug.DETAIL,"ClientAliases are null.");
//            CertCreator cc = new CertCreator(ks, "clientsphere");
            ptm.reloadKeyStore();
            pkm.reloadKeyStore();
            aliases = pkm.getServerAliases("RSA", null);
            //				FileOutputStream fos = new FileOutputStream("PanoplyKeyStore");
            //				try {
            //					ks.store(fos, password);
            //				} catch (Exception e) {
            //					e.printStackTrace();
            //				}
            //				fos.close();
        }
        if(Debug.on) Debug.println("JoinManager",Debug.DETAIL,"Found cert " + aliases[0]);

        sf = sslctx.getSocketFactory();

    }
	
	public void addOutstandingJoin(Network net) {
		synchronized(outstandingJoins) {
			if(Debug.on) Debug.println("JoinManager",Debug.DETAIL,"Adding outstanding join for " + net);
			outstandingJoins.add(net); //register the network as an outstanding join
		}
		for(Network network : outstandingJoins)
			if(Debug.on) Debug.println("JoinManager",Debug.DETAIL,"Outstanding joins contains " + network);
	}
	
	public void removeOutstandingJoin(Network net) {
		synchronized(outstandingJoins) {
			if(Debug.on) Debug.println("JoinManager",Debug.DETAIL,"removing outstanding join for " + net);
			if(outstandingJoins.remove(net))
				if(Debug.on) Debug.println("JoinManager",Debug.DETAIL,"remove succeeded");
				else if(Debug.on) Debug.println("JoinManager",Debug.INFO,"remove failed");
		}
		for(Network network : outstandingJoins)
			if(Debug.on) Debug.println("JoinManager",Debug.DETAIL,"Outstanding joins contains " + network);
		
	}
	
	public boolean isOutstanding(Network net) {
		synchronized(outstandingJoins) {
			
			if(outstandingJoins.contains(net)) {
				if(Debug.on) {
					int idx = outstandingJoins.indexOf(net);
					Network joinnet = (Network) outstandingJoins.elementAt(idx);
					Debug.print("JoinManager",Debug.DETAIL, net.gwString() + " is equal to outstanding join request for " + joinnet.gwString()); 
				}
				return true;
			}
			else return false;
		}
	}
}
