	/*
 * Created on Feb 9, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.doorman;

import java.io.*;
import java.net.*;
import javax.net.ssl.*;
import java.security.*;


import panoply.security.*;
import panoply.sphere.*;
import panoply.network.*;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class JoinManager {
	KeyManager keymgrs[] = new KeyManager[1];
	KeyStore ks;
	char password[] = { 'p', 'a', 'n', 'o', 'p', 'l', 'y' };
	PanoplyX509KeyManager pkm = null;
	PanoplyX509TrustManager ptm = null;
	SecureRandom sr = new SecureRandom();
	SSLSocketFactory sf;
	SSLContext sslctx;
	TrustManager trustmgrs[] = new TrustManager[1];
	
	public JoinManager() {
		try {
			initializeSSLClient();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

		}

	
	//join
	//
	// Connects to specified Sphere and initiated TLS
	// connection.
	public void join(SphereHandle sh) throws UnknownHostException {
		BufferedReader br = null;
		BufferedWriter bw = null;
		char buf[] = new char[1000];
		//connect to external Doorman
		//provide any necessary credentials

		try {
		SSLSocket sock = (SSLSocket) sh.connectExternal(sf);
		
		sock.setUseClientMode(true);
		sock.startHandshake();
		// System.out.println("Started handshake.");
		
		br = new BufferedReader(new InputStreamReader(sock
				.getInputStream()));
		bw = new BufferedWriter(new OutputStreamWriter(sock
				.getOutputStream()));
		//bw.write(' ');
		
		//sock.getOutputStream().flush();
		
		PrintWriter out = new PrintWriter(bw);
		out.flush();			
		System.out.println("JoinManager: completed SSL handshake with ESI.");
		String test = br.readLine();
		System.out.println(test);
		sock.close();
		
		sh.setInternal(new Network(test));
		sock = (SSLSocket) sh.connectInternal(sf);
		sock.setUseClientMode(true);
		sock.startHandshake();
		// System.out.println("Started handshake.");
		
		br = new BufferedReader(new InputStreamReader(sock
				.getInputStream()));
		bw = new BufferedWriter(new OutputStreamWriter(sock
				.getOutputStream()));
		//bw.write(' ');
		
		//sock.getOutputStream().flush();
		
		out = new PrintWriter(bw);
		out.flush();			
		System.out.println("JoinManager: completed SSL handshake with ISI.");
		
		
		} catch (IOException ie) {ie.printStackTrace();}
		
	}
	
		  
		  //once we are approved as a candidate
		  //connect to external SphereManager

	public static void main(String args[]) throws IOException {
		JoinManager jm = new JoinManager();
		
		Network testnet = new Network(Network.Nettype.SPHERE, "testnet");
		testnet.setGateway(InetAddress.getByName("127.0.0.1"));
		testnet.setPort(1066);
		
		jm.join(new SphereHandle(testnet));
		
	}
	
	void initializeSSLClient() throws IOException {
		System.out.println("Initializing crypto primitives for EEI");
		FileInputStream fis = null;
		try {
			sslctx = SSLContext.getInstance("TLS");
			ks = KeyStore.getInstance(KeyStore.getDefaultType());
			try {
				try {
					fis = new FileInputStream("PanoplyKeyStore2");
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
			CertCreator cc = new CertCreator(ks, "clientsphere");
			ptm.reloadKeyStore();
			pkm.reloadKeyStore();
			aliases = pkm.getServerAliases("RSA", null);
			//				FileOutputStream fos = new FileOutputStream("PanoplyKeyStore");
			//				try {
			//					ks.store(fos, password);
			//				} catch (Exception e) {
			//					e.printStackTrace();
			//				}
			//				fos.close();
		}
		System.out.println("Found cert " + aliases[0]);
		
		sf = sslctx.getSocketFactory();
		
	}


	
}
