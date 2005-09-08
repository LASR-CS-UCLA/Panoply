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
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.security.KeyManagementException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.util.EnumSet;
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


public class Sphere extends SpherePrefs {

    Thread smThread;
	Thread dmThread;
	static SphereManager mySM = null;
    
	String args[] = null;
    static char password[] = new char[0];
    public static Sphere mainsphere;
    
    static String spherename = null;

	public Sphere(String[] args) throws SphereConfigurationException {
        super(args);
        this.args = args;
        //sa = new SphereApp();
        //this.localSetup(args);
        spherename = getProperty("SphereName");
        if(spherename == null) {
            throw new SphereConfigurationException("No SphereName specified in properties!");
        }
        System.out.println("Starting Sphere " + spherename);
            
        mainsphere = this;
        SpherePrefs.mainsphere = this;
        
        mySM = new SphereManager(spherename, args[0], password);
        Thread smThread = new Thread(mySM);
		smThread.start();
        
       
        SphereState ss = new SphereState(mySM, this);
	}
	
    public void queueEvent(Event event) {
        mySM.queueEvent(event);
    }
    
	public static void main(String args[])  {
        if(args.length < 1) {System.err.println("Usage: java panoply.sphere.Sphere <networkif>"); System.exit(1); }
            FileInputStream fis = null;
            KeyStore ks = null;
            BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
            File settings = new File("Panoply.settings");
            File keystore = new File("PanoplyKeyStore");
                 
            PanoplyX509TrustManager ptm = null;
            PanoplyX509KeyManager pkm = null;
            Sphere sphere = null;
            try {

            //if(settings.exists() && keystore.exists())
           //     password  = "kevinid".toCharArray();

                
                password = PasswordField.getPassword(new BufferedInputStream(System.in),"Enter sphere password: ");
                if(password == null) { 
                    System.out.println("No password entered."); 
                    password = new char[0]; 
                    }
                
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
            try {
                sphere = new Sphere(args);
            } catch (SphereConfigurationException sce) {
                System.out.println("Panoply.properties is not properly configured: " + sce.getMessage());
                System.out.println("Fix this and restart.");
                System.exit(0);
            }
        //PreferredJoinPolicy pjp = new PreferredJoinPolicy();
        CommunityProbe cb = new CommunityProbe(mySM);
        mySM.queueEvent(new RegistryEvent(cb));
        Thread cbThread = new Thread(cb);
        cbThread.start();
        
        String strarr[] = new String[1];
        
        String defaultapps = SpherePrefs.getProperty("DefaultApps");
        if(defaultapps!=null) {
            StringTokenizer st = new StringTokenizer(defaultapps,",");
            while(st.hasMoreTokens()) {
            	try {
            		Class[] params = new Class[1];
            		params[0] = strarr.getClass();
            		Object fargs[] = new Object[1];
            		String foo[] = new String[1];
            		foo[0] = ""; //create empty args
            		fargs[0] = foo; //empty string array
                    Class appclass = Class.forName(st.nextToken());
                    Constructor appconstructor = appclass.getConstructor(params);
                    SphereApp sa = (SphereApp) appconstructor.newInstance(fargs);
                    
            	} catch(NoSuchMethodException nsme) {
            		nsme.printStackTrace(); 
            	} catch (InvocationTargetException ite) {
            		ite.printStackTrace();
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

        while(sphere.mySM.dmlaunched != true) { 
            
            try {
                Thread.sleep(500); //wait for DM to come up
            } catch (InterruptedException e) {
             
            } 
        }
        System.out.println("Autojoining parents");
        String parents = SpherePrefs.getProperty("ParentSpheres");
        
        if(parents!=null) {
            StringTokenizer st = new StringTokenizer(parents,",");
            while(st.hasMoreTokens()) {
                JoinEvent je = new JoinEvent(new Network(st.nextToken()));
                sphere.queueEvent(je);
                if(Debug.on) Debug.println("Queued auto-join event for parent");
            }
        }
   
        Interface.createAndStart();
    }

    public static String getSpherename() {
        if(spherename==null)  { 
            if(SphereApp.getSphereApp() == null) 
                    return "empty";
            else return "SphereApp";
        }
        else return spherename;
    }
    public int[] getEventInterest() { return null; }
    public String[] getSupplementalEventInterest() { return null; }
    
}