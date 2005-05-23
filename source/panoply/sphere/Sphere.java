/*
 * Created on Nov 16, 2004
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PushbackInputStream;
import java.io.Reader;
import java.security.KeyManagementException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.util.StringTokenizer;

import javax.net.ssl.KeyManager;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;

import panoply.doorman.*;
import panoply.event.*;
import panoply.network.Network;
import panoply.security.CertCreator;
import panoply.security.PanoplyX509KeyManager;
import panoply.security.PanoplyX509TrustManager;
import panoply.security.PasswordField;
import panoply.utils.debug.Debug;
import panoply.apps.*;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */


public class Sphere {

    Thread smThread;
	Thread dmThread;
	static SphereManager mySM = null;
    Doorman myDM = null;
	String args[] = null;
    static char password[] = null;
    
	public Sphere(String[] args) {
		this.args = args;
        SphereApp sa = new SphereApp();
        sa.localSetup(args);
        
        mySM = new SphereManager(args[0], args[1], password);
        Thread smThread = new Thread(mySM);
		smThread.start();
		
        myDM = new Doorman(mySM);
        dmThread = new Thread(myDM);
		dmThread.start();
		
	}
	
    public void queueEvent(Event event) {
        mySM.queueEvent(event);
    }
    
	public static void main(String args[]) {
            FileInputStream fis = null;
            KeyStore ks = null;
            BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
            File settings = new File("Panoply.settings");
            File keystore = new File("PanoplyKeyStore");
            
            PanoplyX509TrustManager ptm = null;
            PanoplyX509KeyManager pkm = null; 
            try {
            //if(settings.exists() && keystore.exists())
                password = PasswordField.getPassword(new BufferedInputStream(System.in),"Enter sphere password: ");
                if(password == null) System.out.println("No password entered.");
                else System.out.println("Password is: " + password);
            //}
            try {            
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
                    
                
                ptm = new PanoplyX509TrustManager(ks); //create PTM
                pkm = new PanoplyX509KeyManager(ks, password); // create PKM
                
                
            } catch (NoSuchAlgorithmException NSAE) {
                if(Debug.on) Debug.println("SSLContext cannot find JSSE protocols!");
                NSAE.printStackTrace();
            } catch (KeyStoreException kse) {
                kse.printStackTrace();
            } catch (UnrecoverableKeyException uke) {
                uke.printStackTrace();
            }
            
            String aliases[] = pkm.getServerAliases("RSA", null);
            if (aliases == null) {
                if(Debug.on) Debug.println("ClientAliases are null, creating Cert");
                CertCreator cc = new CertCreator(ks, "clientsphere", password);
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
            } catch (IOException ie) { ie.printStackTrace(); } 
            
            
      
        
        //determine if we're an existing sphere?
		//do we have a properties file?
		//if not, get some information
		//name
		//basic capabilities
		//password
        Sphere sphere = new Sphere(args);
        //PreferredJoinPolicy pjp = new PreferredJoinPolicy();
        CommunityProbe cb = new CommunityProbe(mySM);
        mySM.queueEvent(new RegistryEvent(cb));
        
        String defaultapps = SphereApp.getProperty("DefaultApps");
        if(defaultapps!=null) {
            StringTokenizer st = new StringTokenizer(defaultapps,",");
            while(st.hasMoreTokens()) {
                     try {
                        Class appclass = Class.forName(st.nextToken());
                        SphereApp sa = (SphereApp) appclass.newInstance();
                        new Thread(sa).start();
                    } catch (ClassNotFoundException e) {
                        // TODO Auto-generated catch block
                        e.printStackTrace();
                    } catch (InstantiationException e) {
                        // TODO Auto-generated catch block
                        e.printStackTrace();
                    } catch (IllegalAccessException e) {
                        // TODO Auto-generated catch block
                        e.printStackTrace();
                    }
                 
            }
        }

        
        String parents = SphereApp.getProperty("ParentSpheres");
        if(parents!=null) {
            StringTokenizer st = new StringTokenizer(parents,",");
            while(st.hasMoreTokens()) {
                JoinEvent je = new JoinEvent(new Network(st.nextToken()));
                sphere.queueEvent(je);
            }
        }
   
	
    }
}