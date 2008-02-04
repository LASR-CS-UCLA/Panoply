/*
 * Created on Feb 9, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import java.io.*;
import java.net.*;
import javax.net.ssl.*;
import java.security.*;
import java.util.NoSuchElementException;

import panoply.security.*;
import panoply.utils.debug.Debug;
import panoply.network.*;

import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;
/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class InternalSphereInterface extends DefaultStatelessAnalyzerObject implements Runnable {

	KeyManager keymgrs[] = new KeyManager[1];
	KeyStore ks;
	char password[];
	PanoplyX509KeyManager pkm = null;
	PanoplyX509TrustManager ptm = null;
	SecureRandom sr = new SecureRandom();
	ServerSocket ss;
	SSLServerSocketFactory ssfactory;
	SSLContext sslctx;
	TrustManager trustmgrs[] = new TrustManager[1];
	Network isinet;
	SphereManager sm;
	int port;
	ISISocketListener isl;
	Thread isithread;
    protected boolean addrbound = false;
	
	public InternalSphereInterface(SphereManager sm) {
        this.sm = sm;
        password = sm.password;
		port = SpherePrefs.getIntProperty("ISIPort",1067);
        if(password == null) System.out.println("ISI: SM password is null!!!");
        try {
	        isinet = new Network(sm.spherename, sm.sphereif);
			isinet.setPort(port);
			addrbound = true;
        } catch (NoSuchElementException nsee) {
            //we don't have an address on the specified interface
            //so bring up the internal sphere interface on loopback
            isinet = new Network(sm.spherename, "lo");
        }
        
		isithread = new Thread(this, "ISI");
		isithread.start();
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				this,		// createdObject
				sm, 		// creatorObject
				sm		// unknown conditionEvent
				);
	}

	 public void run() {
	        if(!addrbound) {
	            synchronized(sr) {
	                try {
	                    sr.wait();
	                } catch (InterruptedException ie) {
	                    
	                }
	            }
	            try {
	                isinet = new Network(sm.spherename, sm.sphereif);
	                isinet .setPort(port); // ESI port
	                addrbound = true;
	            } catch (NoSuchElementException nsee) {
	                //Interface is not yet bound to an address
	            }
	        }
	        try {
	            initializeSSL();
	        } catch (IOException ie) {
	            ie.printStackTrace();
	        }
	        isl = new ISISocketListener(ss, sm);
			
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
					isl,		// createdObject
					this, 		// creatorObject
					null		// unknown conditionEvent
					);
	    }
	
	void initializeSSL() throws IOException {
    	boolean boundport = false; 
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
    		ptm = new PanoplyX509TrustManager(ks); // create panoply trust manager
    		trustmgrs[0] = (TrustManager) ptm;
    		pkm = new PanoplyX509KeyManager(ks, password); // create panoply key manager
    		keymgrs[0] = (KeyManager) pkm;
    		
    		if (PanoplyLogger.on) {
    			PanoplyLogger.logPanoplyObjectCreated(
    					ptm,	// createdObject
    					this, 	// creatorObject
    					null	// unknown conditionEvent
    					);
    			PanoplyLogger.logPanoplyObjectCreated(
    					pkm,	// createdObject
    					this, 	// creatorObject
    					null	// unknown conditionEvent
    					);
    		}
    	} catch (NoSuchAlgorithmException NSAE) {
            if(Debug.on) Debug.println("InternalSphereInterface",Debug.WARNING,"SSLContext cannot find JSSE protocols!");
    		NSAE.printStackTrace();
    	} catch (KeyStoreException kse) {
    		kse.printStackTrace();
    	} catch (UnrecoverableKeyException uke) {
    		uke.printStackTrace();
    	}
    
    	try { // initialize SSL with key and trust managers, and secure random
    		sslctx.init(keymgrs, trustmgrs, sr);
    	} catch (KeyManagementException kme) {
    		kme.printStackTrace();
    	}
        
        //lookup our RSA key
    	String aliases[] = pkm.getServerAliases("RSA", null);
    	if (aliases == null) {
            if(Debug.on) Debug.println("ClientAliases are null.");
    		//CertCreator cc = new CertCreator(ks, "localsphere");
    		ptm.reloadKeyStore();
    		pkm.reloadKeyStore();
    		aliases = pkm.getServerAliases("RSA", null);
    		FileOutputStream fos = new FileOutputStream("PanoplyKeyStore");
    		try {
    			ks.store(fos, password);
    		} catch (Exception e) {
    			e.printStackTrace();
    		}
    		fos.close();
    	}
        if(Debug.on) Debug.println("InternalSphereInterface",Debug.INFO,"Found cert " + aliases[0]);
    
    	ssfactory = sslctx.getServerSocketFactory();
		System.out.println("ISIport: " + isinet.getPort());
    	ss = bindServerSocket(ssfactory, isinet.getPort(),10,isinet.getGateway());
    	isinet.setPort(ss.getLocalPort());
    
    	ss.setReuseAddress(true);
    	((SSLServerSocket) ss).setNeedClientAuth(true);
	}

	public ServerSocket bindServerSocket(SSLServerSocketFactory ssf, int myport, int backlog, InetAddress ip) throws IOException {
	    ServerSocket ssock = null;
		boolean notbound = true;
		while(notbound) {
		    try {
				ssock = ssf.createServerSocket(myport,backlog,ip);
				notbound = false;
			} catch (BindException be) {
		        myport+=1;
		    }
		}
	    return ssock;
	}
		


	
    /**
     * @return Returns the isinet.
     */
    public Network getISInet() {
		//TODO: verify that this is correct, check our local IP and port bindings
		return isinet;
    }
    /**
     * @param isinet The isinet to set.
     */
    public void setISInet(Network isinet) {
        this.isinet = isinet;
    }
    
    
    void rebind() {
        synchronized(sr) {
            if(!addrbound) {
                sr.notifyAll();
            } else {
				
                isl.kill();
				
				while (isl.islthread.isAlive()) {
					try {
						Thread.sleep(250);
					} catch (InterruptedException ie) {}
				}
				try {
				ss.close();
				} catch (IOException ie) {
					if(Debug.on) Debug.println("InternalSphereInterface",Debug.INFO,
							"Error closing server socket in rebind()");
				}
				try {
					sm.netif.updateNif();
					isinet.setGateway(sm.netif.ourip);
					isinet.setPort(SpherePrefs.getIntProperty("ISIPort",1067));
					if(Debug.on) Debug.println("InternalSphereInterface",Debug.INFO,"Attempting rebinding to " + isinet.getGateway()+":"+isinet.getPort());
					ss = bindServerSocket(ssfactory, isinet.getPort(),10,isinet.getGateway());
						isinet.setPort(ss.getLocalPort());
						port = ss.getLocalPort();
						
						if(Debug.on) Debug.println("InternalSphereInterface",Debug.INFO,"Rebind to " + isinet.getGateway()+":"+isinet.getPort());
						//sm.setEsi(this);
						//sm.esibound = true;
						
						//SpherePrefs.setProperty("ESIPort",new String(port+""));
				        //if(Debug.on) Debug.println("ESI is at  " + esinet.getGateway() +":"+esinet.getPort());
					
						ss.setReuseAddress(true);
						((SSLServerSocket) ss).setNeedClientAuth(true);
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
		
				isl = new ISISocketListener(ss, sm);
				
				if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
						isl,		// createdObject
						this, 		// creatorObject
						null		// unknown conditionEvent
						);
		        //new Thread(isl).start();
            }
        }
        
    }

}
