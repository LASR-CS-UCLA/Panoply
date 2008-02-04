/*
 * Created on Nov 22, 2004
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.security;


import java.security.*;
import java.security.cert.*;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;
import panoply.sphere.Sphere;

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
public class PanoplyX509TrustManager extends DefaultStatelessAnalyzerObject implements X509TrustManager {
	    X509TrustManager sunX509TrustManager;
		KeyStore keystore;
		TrustManagerFactory tmf = null;
		
	    public PanoplyX509TrustManager(KeyStore ks) {
			super();
	    	keystore = ks;	    	
	        
	    	try { 
	    		if(Sphere.getProps().usesJessie) tmf = TrustManagerFactory.getInstance("JessieX509");
	    		else tmf = TrustManagerFactory.getInstance("SunX509");
	    	} catch (NoSuchAlgorithmException nsae) {
	    		nsae.printStackTrace();
	    	}
	    	try {
	    	tmf.init(ks);
	    	} catch (KeyStoreException kse) {kse.printStackTrace();}
	    	
	    	this.sunX509TrustManager = (X509TrustManager) tmf.getTrustManagers()[0];
	    	
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);       
		}

	    
/* checkClientTrusted
 * 
 */	    
public void checkClientTrusted(X509Certificate[] chain, String authType)  throws CertificateException{
//	System.out.println("Checking client X509 cert for authtype " + authType);
		//this.sunX509TrustManager.checkClientTrusted(chain,authType);
		
}

/* checkServerTrusted
 * 
 */
public void 	checkServerTrusted(X509Certificate[] chain, String authType)  throws CertificateException{
//	System.out.println("Checking server X509 cert for authtype " + authType);		
	  if ((chain != null) && (chain.length == 1)) //self-signed
      {
              X509Certificate certificate = chain[0];
              
              try {
              if(Sphere.getProps().usesJessie) certificate.verify(certificate.getPublicKey(),"Jessie");
              else certificate.verify(certificate.getPublicKey(),"SunJSSE");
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
 
              	this.sunX509TrustManager.checkServerTrusted(chain,authType);

          
}
	/* (non-Javadoc)
	 * @see com.sun.net.ssl.X509TrustManager#getAcceptedIssuers()
	 */
	public X509Certificate[] getAcceptedIssuers() {
		// TODO Auto-generated method stub
		//add incoming cert to accepted issuers???
		
		
//		System.out.println("Checking accepted issuers.");
		
		//X509Certificate []certs = this.sunX509TrustManager.getAcceptedIssuers();
		
		//System.out.println("Certs: " + certs.length);
		return new X509Certificate[0];
		//return certs;
	}
	public void reloadKeyStore() {
		try {
	    	tmf.init(keystore);
	    	} catch (KeyStoreException kse) {kse.printStackTrace();}
	    	
	    	sunX509TrustManager = (X509TrustManager) tmf.getTrustManagers()[0];
		
	}
	}

