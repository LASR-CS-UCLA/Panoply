/*
 * Created on Nov 18, 2004
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import java.net.*;
import javax.net.*;
import javax.net.ssl.*;
import java.security.*;
import java.security.cert.*;

import java.io.*;

import panoply.security.*;

/**
 * @author kfe
 * 
 * TODO To change the template for this generated type comment go to Window -
 * Preferences - Java - Code Style - Code Templates
 */
public class Doorman {
	SSLServerSocketFactory ssfactory;

	ServerSocket ss;

	char password[] = {'p','a','n','o','p','l','y'};

	SSLContext sslctx;

	KeyManager keymgrs[] = new KeyManager[1];

	TrustManager trustmgrs[] = new TrustManager[1];

	PanoplyX509KeyManager pkm = null;

	PanoplyX509TrustManager ptm = null;

	KeyStore ks;

	SecureRandom sr = new SecureRandom();

	public Doorman() {
		DoormanSocketListener dsl; 
		try {
			initializeSSL(); //initialize SSL layer, setup trust/key managers
		} catch (IOException ie) {
			ie.printStackTrace();
		}
		//Firewall.lockdown(); //Batten down hatches--setup local firewall
		dsl = new DoormanSocketListener(ss); //create socket listener to listen for outside connections
		Thread t = new Thread(dsl);
		t.start();
	}

	public Doorman(int port) throws IOException {
		initializeSSLClient();

	}

	void initializeSSL() throws IOException {
		System.out.println("Initializing crypto primitives for EEI");
		FileInputStream fis = null;
		try {
			sslctx = SSLContext.getInstance("TLS");
			ks = KeyStore.getInstance(KeyStore.getDefaultType());
			try {
				try {
					fis = new FileInputStream("panoply.s.keystore");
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

			ptm = new PanoplyX509TrustManager(ks); // create
																			// panoply
																			// trust
																			// manager
			trustmgrs[0] = (TrustManager) ptm;

			pkm = new PanoplyX509KeyManager(ks); // create
																			// panoply
																			// key
																			// manager
			keymgrs[0] = (KeyManager) pkm;

		} catch (NoSuchAlgorithmException NSAE) {
			System.err.println("SSLContext cannot find JSSE protocols!");
			NSAE.printStackTrace();
		} catch (KeyStoreException kse) {
			kse.printStackTrace();
		} catch (UnrecoverableKeyException uke) {
			uke.printStackTrace();
		}

		try { // initialize SSL with key and trust managers, and secure random
			// int
			sslctx.init(keymgrs, trustmgrs, sr);
		} catch (KeyManagementException kme) {
			kme.printStackTrace();
		}

		System.out.println("SSLContext initialized!");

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
		System.out.print("Found certs: ");
		for(int i = 0;i<aliases.length;i++) {
		 System.out.print(aliases[i] +",");
		}
		System.out.println("");
		ssfactory = sslctx.getServerSocketFactory();
		ss = ssfactory.createServerSocket(1066);
		ss.setReuseAddress(true);
		((SSLServerSocket) ss).setNeedClientAuth(true);

	}

	void initializeSSLClient() throws IOException {
		System.out.println("Initializing crypto primitives for EEI");
		FileInputStream fis = null;
		try {
			sslctx = SSLContext.getInstance("TLS");
			ks = KeyStore.getInstance(KeyStore.getDefaultType());
			try {
				try {
					fis = new FileInputStream("panoply.c.keystore");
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

			ptm = new PanoplyX509TrustManager(ks); // create
																			// panoply
																			// trust
																			// manager
			trustmgrs[0] = (TrustManager) ptm;

			pkm = new PanoplyX509KeyManager(ks); // create
																			// panoply
																			// key
																			// manager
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

		System.out.println("SSLContext initialized!");

		String aliases[] = pkm.getServerAliases("RSA", null);
		if (aliases == null) {
			System.out.println("ClientAliases are null.");
			CertCreator cc = new CertCreator(ks,"clientsphere");
			ptm.reloadKeyStore();
			pkm.reloadKeyStore();
			aliases = pkm.getServerAliases("RSA", null);
//			FileOutputStream fos = new FileOutputStream("PanoplyKeyStore");
//			try {
//				ks.store(fos, password);
//			} catch (Exception e) {
//				e.printStackTrace();
//			}
//			fos.close();
		}
		System.out.println("Found cert " + aliases[0]);

		SSLSocketFactory sf = sslctx.getSocketFactory();
		SSLSocket sock = (SSLSocket) sf.createSocket(InetAddress.getByName("127.0.0.1"), 1066);
		sock.setUseClientMode(true);
		//		sock.startHandshake();
		// System.out.println("Started handshake.");
		
		BufferedReader br = new BufferedReader(new InputStreamReader(sock.getInputStream()));
		BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(sock.getOutputStream()));
		bw.write(' ');
		
		sock.getOutputStream().flush();
		PrintWriter out = new PrintWriter(bw);
		while(true) {
			out.println("test");
			//out.flush();
			if(out.checkError()) {
				out.flush();
			}

		}
		
	
	}

	public static void main(String args[]) {
		Doorman dm;
		try {
			dm = new Doorman(1066);
		} catch (IOException ie) {
			ie.printStackTrace();
		}
	}
}