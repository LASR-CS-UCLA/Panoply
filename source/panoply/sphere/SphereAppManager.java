package panoply.sphere;

import java.io.IOException;
import java.net.BindException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Hashtable;
import analyzer.object.ThreadAnalyzerObject;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.utils.debug.Debug;

public class SphereAppManager extends ThreadAnalyzerObject{
	    
	    private ServerSocket extSrvSock = null;
	    private SphereAppInterface localSphere = null;
	    private Hashtable<Thread,SphereAppChannel> apps = new Hashtable<Thread,SphereAppChannel>(); 
	    
	    public SphereAppManager(SphereAppInterface local) { 
			super("SphereAppManager");
			localSphere = local; //get a handle back to the local sphere
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
					this,		// createdObject
					local,		// creatorObject
					local		// conditionEvent
					);
	    }
	    
	    public void run() {
			Thread t;
		//Open a server socket and wait for incoming connections
			int appincomingport = SphereAppInterface.APP_INCOMING_PORT;
			String appincomingportstr = SpherePrefs.getProperty("AppIncomingPort", SphereAppInterface.APP_INCOMING_PORT+"");
			appincomingport = Integer.parseInt(appincomingportstr);

			boolean notbound = true;
			while(notbound) {
			    try {
					extSrvSock = new ServerSocket(appincomingport, 10, InetAddress.getByName("127.0.0.1"));		
					System.out.println("AppIncomingPort = " + appincomingport);
					notbound = false;
					try {
					    while(true) {
							Socket connection = extSrvSock.accept();
							SphereAppChannel sac = new SphereAppChannel(connection,localSphere); 
							t = new Thread(sac,"SphereAppChannel");
							t.start();
							apps.put(t,sac);
					    }
					} catch(Exception e) {
						e.printStackTrace();
					}
				} catch (BindException be) {
					appincomingport+=1;
			    } 
				catch (IOException ie) {
					if(Debug.on) Debug.println("SphereAppInterface",Debug.WARNING,"IOException binding to application port");
			    }
			}
			
		System.out.println("SphereAppMgr exiting");
	    }

		
		public boolean mayEnterRescueMode() {
			boolean result = true;
			for(Thread t : apps.keySet()) {
				if(!t.isAlive()) continue;
				result = result && apps.get(t).mayEnterRescueMode();
				if(!result) return result;
			}
			return result;
		}
		
	    protected void finalize() {
		if (extSrvSock != null) {
		    try {
		
			extSrvSock.close();
		    } catch (Exception e) {
			e.printStackTrace();
		    }
	            extSrvSock = null;
		}
		
	    }
	    
	    
	}



