/*
 * Created on Nov 22, 2004
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.security;

import java.io.FileInputStream;
import java.io.IOException;
import java.security.*;
import java.security.cert.*;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509ExtendedKeyManager;
import javax.net.ssl.X509TrustManager;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class PanoplyX509TrustManager implements X509TrustManager {
	    X509TrustManager sunX509TrustManager;
		KeyStore keystore;
		TrustManagerFactory tmf = null;
		
	    public PanoplyX509TrustManager(KeyStore ks) {
			super();
	    	keystore = ks;
			// create sunX509TrustManager
	        //
	        // for example:
	        //     Create/load a keystore
	        //     Get instance of a "SunX509" TrustManagerFactory "tmf"
	        //     init the TrustManagerFactory with the keystore
	    	
	        
	    	try { 
	    		tmf = TrustManagerFactory.getInstance("SunX509");
	    	} catch (NoSuchAlgorithmException nsae) {
	    		nsae.printStackTrace();
	    	}
	    	try {
	    	tmf.init(ks);
	    	} catch (KeyStoreException kse) {kse.printStackTrace();}
	    	
	    	this.sunX509TrustManager = (X509TrustManager) tmf.getTrustManagers()[0];
		}
	/* (non-Javadoc)
	 * @see com.sun.net.ssl.X509TrustManager#isClientTrusted(java.security.cert.X509Certificate[])
	 */
public void 	checkClientTrusted(X509Certificate[] chain, String authType)  throws CertificateException{
	System.out.println("Checking client X509 cert for authtype " + authType);
		this.sunX509TrustManager.checkClientTrusted(chain,authType);
		return;
}

public void 	checkServerTrusted(X509Certificate[] chain, String authType)  throws CertificateException{
	System.out.println("Checking server X509 cert for authtype " + authType);		
	  if ((chain != null) && (chain.length == 1))
      {
              X509Certificate certificate = chain[0];
              try {
              certificate.verify(certificate.getPublicKey(),"SunJSSE");
              } catch(NoSuchAlgorithmException nsae) {
              	nsae.printStackTrace();
              	throw new CertificateException();
              } catch(NoSuchProviderException nspe) {
              	nspe.printStackTrace();
              	throw new CertificateException();
              } catch(SignatureException se) {
              	se.printStackTrace();
              	throw new CertificateException();
              } catch(InvalidKeyException ike) {
              	ike.printStackTrace();
              	throw new CertificateException();
              }
              return;
      }
              else 
              	try
              {
              	this.sunX509TrustManager.checkServerTrusted(chain,authType);
              }
              catch (CertificateException e)
              {
                      e.printStackTrace();
                      throw e;
              }
              return;
}
	/* (non-Javadoc)
	 * @see com.sun.net.ssl.X509TrustManager#getAcceptedIssuers()
	 */
	public X509Certificate[] getAcceptedIssuers() {
		// TODO Auto-generated method stub
		//add incoming cert to accepted issuers???
		
		
		System.out.println("Checking accepted issuers.");
		
		X509Certificate []certs = this.sunX509TrustManager.getAcceptedIssuers();
		System.out.println("Certs: " + certs[0]);
		return certs;
	}
	public void reloadKeyStore() {
		try {
	    	tmf.init(keystore);
	    	} catch (KeyStoreException kse) {kse.printStackTrace();}
	    	
	    	sunX509TrustManager = (X509TrustManager) tmf.getTrustManagers()[0];
		
	}
	}

