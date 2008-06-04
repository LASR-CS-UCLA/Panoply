/* ExternalSphereInterface.java
 * 
 */
package panoply.doorman;

import java.io.*;
import java.net.BindException;
import java.net.InetAddress;
import java.net.ServerSocket;
import javax.net.ssl.*;

import java.util.NoSuchElementException;
import java.security.*;

import panoply.network.Network;
import panoply.security.*;
import panoply.sphere.Sphere;
import panoply.sphere.SphereID;
import panoply.sphere.SphereManager;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.ProtocolID;

import analyzer.*;
import analyzer.log.AnalyzerEventParameter;
import analyzer.object.DefaultStatelessAnalyzerObject;

/**
 * @author kfe
 *
 */
public class ExternalSphereInterface extends DefaultStatelessAnalyzerObject implements Runnable {
    
    KeyManager keymgrs[] = new KeyManager[1];
    TrustManager trustmgrs[] = new TrustManager[1];
    KeyStore ks;
    char password[] = null;
    PanoplyX509KeyManager pkm = null;
    PanoplyX509TrustManager ptm = null;
    SecureRandom sr = new SecureRandom();
    ServerSocket ss;
    SSLServerSocketFactory ssfactory;
    SSLContext sslctx;
    Network esinet;
    SphereManager sm;
    Doorman dm;
    protected boolean addrbound = false;
    Thread esithread; 
    int port;
	ESISocketListener esl;
	long lastBindTime = 0;
    public ExternalSphereInterface(Doorman dm, SphereManager sm) {
        try {
			port = SpherePrefs.getIntProperty("ESIPort",1066);
			esinet = new Network(dm.spherename, dm.sphereif);
            esinet.setPort(port); // ESI port
			lastBindTime = System.currentTimeMillis();
            addrbound = true;
        } catch (NoSuchElementException nsee) {
			nsee.printStackTrace();
			//Interface is not yet bound to an address
        }
        this.dm = dm;
        this.sm = sm;
        this.password = sm.password;

        if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
        		this,	// created
        		dm,		// creator
        		null	// unknown causer
        		);        
       
        esithread = new Thread(this,"ESI");
        esithread.start();
    }
    public void run() {
		sm.ss.put("RebindTime",Long.toString(lastBindTime));
        if(!addrbound) {
            synchronized(sr) {
                try {
                    sr.wait();
                } catch (InterruptedException ie) {
                    
                }
            }
            try {
                esinet = new Network(dm.spherename, dm.sphereif);
                esinet .setPort(port); // ESI port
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
        esl = new ESISocketListener(ss, dm);

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				ProtocolID.P_ESI_SOCK_LISTENER_CREATE,
				esl,	// created object 
				this,	// creator
				this,	// causer
				AnalyzerEventParameter.create(ss)	// no param
				);
    }
    
    
    void rebind() {
        synchronized(sr) {
            if(!addrbound) {
                sr.notifyAll();
            } else {
				
                esl.kill();
				
				while (esl.eslthread.isAlive()) {
					try {
						Thread.sleep(250);
					} catch (InterruptedException ie) {}
				}
				try {
				ss.close();
				} catch (IOException ie) {
					if(Debug.on) Debug.println("ExternalSphereInterface",Debug.INFO,
							"Error closing server socket in rebind()");
				}
				try {
					sm.netif.updateNif();
					esinet.setGateway(sm.netif.ourip);
					esinet.setPort(SpherePrefs.getIntProperty("ESIPort",1066));
					if(Debug.on) Debug.println("ExternalSphereInterface",Debug.INFO,"Attempting rebind to " + esinet.getGateway()+":"+esinet.getPort());
					
					ss = bindServerSocket(ssfactory, esinet.getPort(),10,esinet.getGateway());
					if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
							DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(ss),			// created 
							this,		// creator
							null		// no causer
							);
					
					esinet.setPort(ss.getLocalPort());
					port = ss.getLocalPort();
					if(Debug.on) Debug.println("ExternalSphereInterface",Debug.INFO,"Rebind to " + esinet.getGateway()+":"+esinet.getPort());
					//sm.setEsi(this);
					sm.esibound = true;
					lastBindTime = System.currentTimeMillis();		
					
					SphereID.getLocalSID().setIp(sm.netif.ourip);
					
					sm.ss.put("RebindTime",Long.toString(lastBindTime));
					ss.setReuseAddress(true);
					((SSLServerSocket) ss).setNeedClientAuth(true);
				} catch (IOException e) {
					e.printStackTrace();
				}
		
				esl = new ESISocketListener(ss, dm);

				if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
						esl,	// created object 
						this,	// creator
						this	// causer
						);
            }
        }
        
    }
    
    void initializeSSL() throws IOException {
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
            trustmgrs[0] = ptm;
            
            pkm = new PanoplyX509KeyManager(ks,password); // create key manager
            keymgrs[0] = pkm;
            
        } catch (NoSuchAlgorithmException NSAE) {
            if(Debug.on) Debug.println("ExternalSphereInterface",Debug.WARNING,"SSLContext cannot find JSSE protocols!");
            NSAE.printStackTrace();
        } catch (KeyStoreException kse) {
            kse.printStackTrace();
        } catch (UnrecoverableKeyException uke) {
            uke.printStackTrace();
        }
        
        try { // initialize SSL with key and trust managers, and secure random int
            sslctx.init(keymgrs, trustmgrs, sr);
        } catch (KeyManagementException kme) {
            kme.printStackTrace();
        }
        
        String aliases[] = pkm.getServerAliases("RSA", null);
        if (aliases == null) {
            //if(Debug.on) Debug.println("ClientAliases are null.");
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
		//        if(Debug.on) Debug.println("ESI: Found cert " + aliases[0]);
        
        ssfactory = sslctx.getServerSocketFactory();    
		
		ss = bindServerSocket(ssfactory, esinet.getPort(),10,esinet.getGateway());
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(ss),			// created 
				this,		// creator
				null		// no causer
				);
		
		esinet.setPort(ss.getLocalPort());
		port = ss.getLocalPort();
		sm.setEsi(this);
		sm.esibound = true;
		
		//SpherePrefs.setProperty("ESIPort",new String(port+""));
        //if(Debug.on) Debug.println("ESI is at  " + esinet.getGateway() +":"+esinet.getPort());
	
		ss.setReuseAddress(true);
		((SSLServerSocket) ss).setNeedClientAuth(true);
        
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessed(
				null,
				PanoplyAnalyzerEventTypes.PANOPLY_ESI_SSL_INITIALIZED,	// analyzerEventInterface
				this,						// sender
				this,						// processor
				null,						// unknown condition
				null						// no param
				);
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
	
	public int getPort() {
		return port;
	}
	public Network getEsinet() {
		return esinet;
	}
    
    
    
}
