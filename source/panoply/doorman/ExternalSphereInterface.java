/* ExternalSphereInterface.java
 * 
 */
package panoply.doorman;

import java.io.*;
import java.net.BindException;
import java.net.InetAddress;
import java.net.ServerSocket;
import javax.net.ssl.*;

import java.security.*;
import java.security.cert.*;

import panoply.network.Network;
import panoply.security.*;

/**
 * @author kfe
 *
 */
public class ExternalSphereInterface {
    
    KeyManager keymgrs[] = new KeyManager[1];
    TrustManager trustmgrs[] = new TrustManager[1];
    KeyStore ks;
    char password[] = { 'p', 'a', 'n', 'o', 'p', 'l', 'y' };
    PanoplyX509KeyManager pkm = null;
    PanoplyX509TrustManager ptm = null;
    SecureRandom sr = new SecureRandom();
    ServerSocket ss;
    SSLServerSocketFactory ssfactory;
    SSLContext sslctx;
    ServerSocket ssock;
    Network esinet;
    
    public ExternalSphereInterface(Doorman dm) {
        esinet = new Network(dm.spherename, dm.sphereif);
		esinet.setPort(1066); // ESI port
        ESISocketListener esl;
        try {
            initializeSSL();
        } catch (IOException ie) {
            ie.printStackTrace();
        }
        esl = new ESISocketListener(ss, dm);
        new Thread(esl).start();
    }
    
    
    void initializeSSL() throws IOException {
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
            
            pkm = new PanoplyX509KeyManager(ks); // create key manager
            keymgrs[0] = (KeyManager) pkm;
            
        } catch (NoSuchAlgorithmException NSAE) {
            System.err.println("SSLContext cannot find JSSE protocols!");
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
            System.out.println("ClientAliases are null.");
            CertCreator cc = new CertCreator(ks, "localsphere");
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
        System.out.println("Found cert " + aliases[0]);
        
        ssfactory = sslctx.getServerSocketFactory();    
		ss = bindServerSocket(ssfactory, esinet.getPort(),10,esinet.getGateway());
		esinet.setPort(ss.getLocalPort());
	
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
    
    
    
}
