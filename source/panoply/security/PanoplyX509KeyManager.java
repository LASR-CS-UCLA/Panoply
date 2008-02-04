/*
 * Created on Nov 23, 2004
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.security;

import java.io.FileInputStream;
import java.net.Socket;
import java.security.*;
import java.security.cert.X509Certificate;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.X509KeyManager;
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
public class PanoplyX509KeyManager extends DefaultStatelessAnalyzerObject implements X509KeyManager {
	KeyManagerFactory kmf;
	KeyStore keystore;
	X509KeyManager xkm;
	char []password;
	public PanoplyX509KeyManager(KeyStore ks, char[] pass) throws NoSuchAlgorithmException, KeyStoreException, UnrecoverableKeyException{
		keystore = ks;
		if(Sphere.getProps().usesJessie) kmf = KeyManagerFactory.getInstance("JessieX509");
		else kmf = KeyManagerFactory.getInstance("SunX509");
        password = pass;
		if(password !=null) {
            kmf.init(ks,password);
		}  
		
			/*PrivateCredentials cred = new PrivateCredentials();
			try {
				cred.add(new FileInputStream("ca.der"),new FileInputStream("ca.key"));
			
			kmf.init(cred);
			} catch(Exception e) {e.printStackTrace();}*/
			xkm = (X509KeyManager) kmf.getKeyManagers()[0];
        //}
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this); 
	}
    
    /* 
     * set the PKM password.
     */
      public void setPassword(char []pass) {
        this.password = pass;
        reloadKeyStore();
        }
    
	/* (non-Javadoc)
	 * @see javax.net.ssl.X509KeyManager#getClientAliases(java.lang.String, java.security.Principal[])
	 */
	public String[] getClientAliases(String arg0, Principal[] arg1) {
		//System.out.println("KeyMgr: Getting client aliases "+arg0);
		String aliases[] =xkm.getClientAliases(arg0, arg1);
//		System.out.println("Aliases:");
//		for(int i = 0;i<aliases.length;i++)
//			System.out.println("alias: "+aliases[i]);
		return aliases;
	}
	

	/* (non-Javadoc)
	 * @see javax.net.ssl.X509KeyManager#chooseClientAlias(java.lang.String[], java.security.Principal[], java.net.Socket)
	 */
	public String chooseClientAlias(String[] arg0, Principal[] arg1, Socket arg2) {
		// TODO Auto-generated method stub
//		System.out.println("KeyMgr: Choosing client alias "+ arg0[0]);
		String alias = xkm.chooseClientAlias(arg0, arg1, arg2);
//		System.out.println("Alias: " + alias);
		return alias;
	}

	/* (non-Javadoc)
	 * @see javax.net.ssl.X509KeyManager#getServerAliases(java.lang.String, java.security.Principal[])
	 */
	public String[] getServerAliases(String arg0, Principal[] arg1) {
		// TODO Auto-generated method stub
//		System.out.println("KeyMgr: Getting server aliases " + arg0);
		return xkm.getServerAliases(arg0, arg1);
	}

	/* (non-Javadoc)
	 * @see javax.net.ssl.X509KeyManager#chooseServerAlias(java.lang.String, java.security.Principal[], java.net.Socket)
	 */
	public String chooseServerAlias(String arg0, Principal[] arg1, Socket arg2) {
		// TODO Auto-generated method stub
//		System.out.println("KeyMgr: Choosing server aliases" + arg0);
		return xkm.chooseServerAlias(arg0, arg1, arg2);
	}

	/* (non-Javadoc)
	 * @see javax.net.ssl.X509KeyManager#getCertificateChain(java.lang.String)
	 */
	public X509Certificate[] getCertificateChain(String arg0) {
		// TODO Auto-generated method stub
//		System.out.println("KeyMgr: Getting cert chain "+ arg0);
		return xkm.getCertificateChain(arg0);
	}

	/* (non-Javadoc)
	 * @see javax.net.ssl.X509KeyManager#getPrivateKey(java.lang.String)
	 */
	public PrivateKey getPrivateKey(String arg0) {
//		System.out.println("KeyMgr: Getting private key" + arg0);
		// TODO Auto-generated method stub
		return xkm.getPrivateKey(arg0);
	}
	public void reloadKeyStore() {

	/*	try {
			cred.add(new FileInputStream("ca.der"),new FileInputStream("ca.key"));
		
		kmf.init(cred);
		} catch(Exception e) {e.printStackTrace();} */
		try {
	    	kmf.init(keystore, password);
	    	} catch (KeyStoreException kse) {kse.printStackTrace();}
	    	 catch (NoSuchAlgorithmException nsae) {nsae.printStackTrace();}
	    	 catch(UnrecoverableKeyException uke) {uke.printStackTrace();}
	    	 
			xkm =(X509KeyManager) kmf.getKeyManagers()[0];
	}
}
