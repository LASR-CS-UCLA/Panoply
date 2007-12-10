package panoply.apps.analyzer;

import java.io.*;
import java.net.Socket;

import analyzer.protocoldef.UICommand;
import panoply.apps.analyzer.GUI.AnalyzerViewer;

/**
 * @author Nam Nguyen
 * 
 * The client: maintain connection with ArgoServer
 *
 */
public class ArgoClient implements Runnable{
	String ModuleName = this.getClass().getName();
	String argoServerIP = "127.0.0.1";		//  local host
	int argoServerPort = 1090;
	
	AnalyzerViewer analyzerViewerInstance = null;
	
	Socket client = null;
	ObjectOutputStream oos = null;
	ObjectInputStream ois = null;
	boolean connected = false;
	
	public ArgoClient(){
		new Thread(this, "ArgoClient").start();
	}
	
	public boolean isConnected(){
		return connected;
	}
	
	public void setAnalyzerViewerInstance(AnalyzerViewer analyzerviewerinst){
		analyzerViewerInstance = analyzerviewerinst;
	}
	
	synchronized private boolean connectToArgo(){
		try{
			client = new Socket(argoServerIP, argoServerPort);
		} catch (IOException e){
			// System.out.println(ModuleName + " - Can't connect to Argo server " + e);
			client = null;
			connected = false;
			return false;
		}
		
		try{
			oos = new ObjectOutputStream(client.getOutputStream());
		} catch (IOException e){
			System.out.println(ModuleName + " - Can't create output stream for Argo server " + e);
			oos = null;
			connected = false;
			return false;
		}
		
		try{
			ois = new ObjectInputStream(client.getInputStream());
		} catch (IOException e){
			System.out.println(ModuleName + " - Can't create input stream for Argo server " + e);
			ois = null;
			connected = false;
			return false;
		}

		connected = true;
		return true;
	}
	
	public ObjectOutputStream getObjectOutputStream(){
		return oos;
	}
	
	public ObjectInputStream getObjectInputStream(){
		return ois;
	}
	
	/* (non-Javadoc)
	 * @see java.lang.Runnable#run()
	 */
	public void run() {
		while(true){
			// keep trying until we can connect to Argo
			while(!connectToArgo()){
				try {
					Thread.sleep(250);
				} catch (InterruptedException ie){				
				}
			}
			System.out.println(ModuleName + " - Connected to Argo");
			readCommands();
			System.out.println(ModuleName + " - Disconnected from Argo");
			try {
				Thread.sleep(1000);
			} catch (InterruptedException ie){				
			}
		}
	}
	
	public void readCommands(){
		while (true){
			UICommand uicmd;
			try{
				uicmd = (UICommand) ois.readObject();
			} catch (ClassNotFoundException e){
				System.out.println(ModuleName + " - " + e);
				continue;	// ignore it				
			} catch (EOFException e){
				System.out.println(ModuleName + " - Argo closed the connection");
				break;								
			} catch (IOException e){
				System.out.println(ModuleName + " - " + e);
				break;								
			}
			
			System.out.println(ModuleName + " - Receiving from Argo " + uicmd);
			if (analyzerViewerInstance==null){
				System.out.println(ModuleName + " - analyzerviewer is NULL");
			} else{
				analyzerViewerInstance.commandByArgo(uicmd);
			}
			
	        
			try {
				Thread.sleep(250);
			} catch (InterruptedException ie){				
			}      
		}	// while
	}	// readCommand
	
	public void sendCommand(Object command){
		if (!isConnected()){
			System.out.println("Not connected to argo yet");
			return;
		}
		
		try{
			oos.writeObject(command);
			System.out.println(ModuleName + " - Sent to Argo: " + command);
		} catch (IOException e){
			System.out.println(ModuleName + " - " + e);
		}	
	}
}
