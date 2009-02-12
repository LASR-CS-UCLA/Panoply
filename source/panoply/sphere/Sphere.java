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
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.util.Enumeration;
import java.util.StringTokenizer;


import panoply.event.*;
import panoply.iface.*;
import panoply.location.Measurement;
import panoply.network.IfController;
import panoply.network.Network;
import panoply.security.CertCreator;
import panoply.security.PanoplyX509KeyManager;
import panoply.security.PanoplyX509TrustManager;
import panoply.security.PasswordField;
import panoply.utils.ApplicationLoader;
import panoply.utils.Measurements;
import panoply.utils.debug.Debug;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.PanoplyPreferenceTag;
import panoply.apps.analyzer.log.CodeID;
import panoply.apps.analyzer.log.io.LogProvider;

/**
 * @author kfe
 * 
 * TODO To change the template for this generated type comment go to Window -
 * Preferences - Java - Code Style - Code Templates
 */

public class Sphere extends EventReceiver {

	static SphereManager spheremgr = null;

	static char password[] = null;

	public static Sphere mainsphere;
	
	static String spherename = null;
	static SpherePrefs sp;

	public static int SOCKET_TIMEOUT = 25000;

	public Sphere(String netif) throws SphereConfigurationException {
		super();
		
		
		spherename = SpherePrefs.getProperty("SphereName");
		if (spherename == null) {
			throw new SphereConfigurationException(
					"No SphereName specified in properties!");
		}


		mainsphere = this;
		SpherePrefs.mainsphere = this;
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				CodeID.P_SPHERE_CREATE,
				this, 
				null, null, null);
		
		spheremgr = new SphereManager(spherename, netif, password);
		if (PanoplyLogger.on){
			spheremgr.sid.getAnalyzerEventParameter();
			PanoplyLogger.logPanoplyObjectCreated(
				CodeID.P_SPHERE_MANAGER_CREATE,
				spheremgr,		// createdObject
				this, 			// creatorObject
				this,			// conditionEvent
				spheremgr.sid.getAnalyzerEventParameter()	// param
				);
		}
		Thread smThread = new Thread(spheremgr,"SphereManager");
		smThread.start();
		 
	}

	public void queueEvent(Event event) {
		logEventQueued(event);		// logging trace for analyzer
		spheremgr.queueEvent(event);
	}

	public static void main(String args[]) {
		Sphere.sp = new SpherePrefs(args);
		SOCKET_TIMEOUT = (SpherePrefs.getProperty("NegotiationTesting") != null
		        && SpherePrefs.getProperty("NegotiationTesting").equals("on")) ? 0:25000;
		String netif = sp.getProperty("NetworkInterface");
		if(netif == null)
			if (args.length < 1) {
				System.err.println("Usage: java panoply.sphere.Sphere <networkif>");
				System.exit(1);
			} else
				netif = args[0];
		
		SpherePrefs props = Sphere.sp;
		
		System.out.println("Uses Jessie is " + props.usesJessie);
		FileInputStream fis = null;
		KeyStore ks = null;
		BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
		File settings = new File("Panoply.settings");
		File keystore = new File("PanoplyKeyStore");
		
		PanoplyX509TrustManager ptm = null;
		PanoplyX509KeyManager pkm = null;
		Sphere sphere = null;
		try {
			// if(settings.exists() && keystore.exists())
			// password = "kevinid".toCharArray();
			if(!props.noPassword) {
				if(props.hasStoredPassword)
					password  = props.storedPassword.toCharArray();
				else
					password = PasswordField.getPassword(new BufferedInputStream(
							System.in), "Enter sphere password: ");
			}
			if (password == null) {
				password = new char [] {'d','e','f','a','u','l','t'};
				}
			
			
			
			try {
				if(Sphere.getProps().usesJessie) ks = KeyStore.getInstance("PKCS12");
				else ks = KeyStore.getInstance(KeyStore.getDefaultType());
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

				ptm = new PanoplyX509TrustManager(ks); // create PTM
				pkm = new PanoplyX509KeyManager(ks, password); // create PKM

			} catch (NoSuchAlgorithmException NSAE) {
				if (Debug.on)
					Debug.println("Sphere",Debug.WARNING,"SSLContext cannot find JSSE protocols!");
				NSAE.printStackTrace();
			} catch (KeyStoreException kse) {
				kse.printStackTrace();
			} catch (UnrecoverableKeyException uke) {
				uke.printStackTrace();
			}

			String aliases[] = pkm.getServerAliases("RSA", null);
			if (aliases == null) {
				if (Debug.on)
					Debug.println("Sphere",Debug.INFO,"Creating new certificate");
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
		} catch (IOException ie) {
			ie.printStackTrace();
		}

		//Testing Policy Negotiation
		if(args.length >= 2)
		{
		    for(int i=0;i<args.length;i++)
		    {
		        if(args[i].startsWith("-TestPolicyDir"))
		        {
		            panoply.utils.StringTokenizer stpol = new panoply.utils.StringTokenizer(args[i],"=");
		            stpol.nextToken();
		            String polDir = stpol.nextToken();
		            String side = stpol.nextToken();
                    SpherePrefs.setProperty("DefaultPolicyDatabase",polDir+"/negotiator" + side + "_testCase.pl");
                    if(stpol.hasMoreTokens())
                    {
                        SpherePrefs.setProperty("ParentSpheres","");
                        SpherePrefs.setProperty("PolicyTestRequests","");
                    }
                    else
                    {
                        try{
                            System.setProperty("java.net.preferIPv6Addresses","true");
                            NetworkInterface nif = NetworkInterface.getByName(args[0]);
                            Enumeration<InetAddress> enif = nif.getInetAddresses();
                            String snif = "";
                            while(enif.hasMoreElements())
                            {
                                InetAddress ia = enif.nextElement();
                                if(ia instanceof java.net.Inet4Address)
                                {
                                    snif = ia.toString();
                                    break;
                                }
                            }
                            if(snif.equals(""))
                                throw new NullPointerException("");
                            StringTokenizer stnif = new StringTokenizer(snif,"/");
                            SpherePrefs.setProperty("ParentSpheres",stnif.nextToken() + ":1066");
                        } catch(SocketException se) {
                            SpherePrefs.setProperty("ParentSpheres","localhost:1066");
                        } catch(NullPointerException npe) {
                            SpherePrefs.setProperty("ParentSpheres","localhost:1066");
                        }
                        SpherePrefs.setProperty("PolicyTestRequests","test_req.pl");
                    }
                    break;
		        }
		    }
		}
        //End Testing Policy Negotiation
		
		// determine if we're an existing sphere?
		// do we have a properties file?
		// if not, get some information
		// name
		// basic capabilities
		// password
		try {
			sphere = new Sphere(netif);
		} catch (SphereConfigurationException sce) {
			System.out
					.println("Panoply.properties is not properly configured: "
							+ sce.getMessage());
			System.out.println("Fix this and restart.");
			System.exit(0);
		}
		// PreferredJoinPolicy pjp = new PreferredJoinPolicy();
		// CommunityProbe cb = new CommunityProbe(spheremgr);

		String strarr[] = new String[1];
		System.out.println("Launching default apps");

		String defaultapps = SpherePrefs.getProperty("DefaultApps");
		if (defaultapps != null) {
			
			
			StringTokenizer st = new StringTokenizer(defaultapps, ",");
			while (st.hasMoreTokens()) {
				String app = st.nextToken();
				System.out.println("Launching " + app);
				// NAM NGUYEN
				int appincomingport = SphereAppInterface.APP_INCOMING_PORT;
				String appincomingportstr = SpherePrefs.getProperty("AppIncomingPort", SphereAppInterface.APP_INCOMING_PORT+"");
				appincomingport = Integer.parseInt(appincomingportstr);
				SphereApp sa = null;
				if (appincomingport==SphereAppInterface.APP_INCOMING_PORT){
					sa = ApplicationLoader.launchApplication(app);
				} else {
					sa = ApplicationLoader.launchApplication(app, new Object[] {appincomingportstr});
				}
				if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
						CodeID.P_SPHERE_LAUNCH_COMPONENT, 	// protocol id
						sa,			// createdObject
						sphere, 	// creatorObject
						null,		// conditionEvent
						null		// no param
						);				
			}
		}
		
		if(SpherePrefs.getProperty(PanoplyPreferenceTag.ANALYZER_ALLOW_LOG_PROVIDER, "OFF").equals("ON")) {
			System.out.println("Launching " + LogProvider.class.getCanonicalName()+" app");
			ApplicationLoader.launchApplication(LogProvider.class.getCanonicalName());
		} else {
			if (Debug.on) Debug.print("Sphere", Debug.INFO, "LogProvider is turned OFF, check property file to turn it on");
		}
		
		System.out.println("Waiting for Doorman to launch...");
		while (sphere.spheremgr.dmlaunched != true) {

			try {
				Thread.sleep(500); // wait for DM to come up
			} catch (InterruptedException e) {

			}
		}
		System.out.println("Doorman launched.");
		System.out.println("Autojoining parents");
		String parents = SpherePrefs.getProperty("ParentSpheres");

		if (parents != null) {
			StringTokenizer st = new StringTokenizer(parents, ",");
			while (st.hasMoreTokens()) {
				Network newnet = new Network(st.nextToken());
				spheremgr.addMaintainedConnection(newnet);
				if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
						null, newnet, sphere, null, null);
				JoinEvent je = new JoinEvent(newnet);
				if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
						CodeID.P_SPHERE_AUTO_JOIN_PARENT,	// protocolID
						je,										// createdObject
						sphere, 								// creatorObject
						null, 									// conditionEvent
						null									// no extraParameter
						);
				sphere.queueEvent(je);
				if (Debug.on)
					Debug.println("Sphere",Debug.INFO,"Queued auto-join event for parent");
			}
		}
		
		Interface.createAndStart();
		
	}

	public static String getSpherename() {
		if (spherename == null) {
			if (SpherePrefs.getSphereApp().getAppName() != null)
				return SpherePrefs.getSphereApp().getAppName();
			else
				return "SphereApp";
		} else
			return spherename;
	}

	public int[] getEventInterest() {
		return null;
	}

	public String[] getUserInterest() {
		return null;
	}

	public static SphereManager getSpheremgr() {
		return spheremgr;
	}

	public static SpherePrefs getProps() {
		return sp;
	}

}