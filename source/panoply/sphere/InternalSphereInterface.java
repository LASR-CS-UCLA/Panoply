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
/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class InternalSphereInterface {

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
    
	public InternalSphereInterface(SphereManager sm) {
		ISISocketListener isl;
        this.sm = sm;
        password = sm.password;
		port = SpherePrefs.getIntProperty("ISIPort",1067);
        if(password == null) System.out.println("ISI: SM password is null!!!");
        try {
        isinet = new Network(sm.spherename, sm.sphereif);
        } catch (NoSuchElementException nsee) {
            //we don't have an address on the specified interface
            
            
            //so bring up the internal sphere interface on loopback
            isinet = new Network(sm.spherename, "lo");
        }
        
 		isinet.setPort(port); // ISI port
		try {
			initializeSSL();
		} catch (IOException ie) {
			ie.printStackTrace();
		}

		isl = new ISISocketListener(ss, sm);
		new Thread(isl).start();
	}


	void initializeSSL() throws IOException {
    	boolean boundport = false; 
    	FileInputStream fis = null;
    	try {
    		sslctx = SSLContext.getInstance("TLS");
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
        if(Debug.on) Debug.println("ISI: Found cert " + aliases[0]);
    
    	ssfactory = sslctx.getServerSocketFactory();
    	ss = bindServerSocket(ssfactory, isinet.getPort(),10,isinet.getGateway());
    	isinet.setPort(ss.getLocalPort());
    
    	ss.setReuseAddress(true);
    	((SSLServerSocket) ss).setNeedClientAuth(true);
	}

	public ServerSocket bindServerSocket(SSLServerSocketFactory ssf, int port, int backlog, InetAddress ip) throws IOException {
	    ServerSocket ssock = null;
	    try {
	    ssock = ssf.createServerSocket(port,backlog,ip);
	    } catch (BindException be) {
	        ssock = bindServerSocket(ssf, port+1, backlog, ip);
	    }
	    return ssock;
	}
	    
	


	
    /**
     * @return Returns the isinet.
     */
    public Network getISInet() {
        return isinet;
    }
    /**
     * @param isinet The isinet to set.
     */
    public void setISInet(Network isinet) {
        this.isinet = isinet;
    }
    
    public void rebind() {
        //TODO: implement
    }
}
