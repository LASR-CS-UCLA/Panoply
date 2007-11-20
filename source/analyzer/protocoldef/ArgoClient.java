package analyzer.protocoldef;

import java.io.*;
import java.net.Socket;

/**
 * @author Nam Nguyen
 * 
 * The client: maintain connection with ArgoServer
 *
 */
public class ArgoClient {
	String argoServerIP = "127.0.0.1";
	int argoServerPort = 1090;
	
	Socket client = null;
	ObjectOutputStream oos = null;
	boolean connected = false;
	
	public ArgoClient(){
	}
	
	public boolean isConnected(){
		return connected;
	}
	
	public boolean connectToArgo(){
		try{
			client = new Socket(argoServerIP, argoServerPort);
		} catch (IOException e){
			System.out.println("Can't connect to Argo server " + e);
			client = null;
			connected = false;
			return false;
		}
		
		try{
			oos = new ObjectOutputStream(client.getOutputStream());
		} catch (IOException e){
			System.out.println("Can't create output stream for Argo server " + e);
			oos = null;
			connected = false;
			return false;
		}

		connected = true;
		return true;
	}
	
	public ObjectOutputStream getObjectOutputStream(){
		return oos;
	}
}
