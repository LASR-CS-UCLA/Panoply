package panoply.doorman;

import java.io.IOException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import panoply.event.MemberEvent;
import panoply.event.EventSender;
import panoply.sphere.SphereHandle;
import panoply.utils.debug.Debug;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.ProtocolID;

public class JoinThread extends EventSender implements Runnable  {
    JoinManager joinmgr;
    SphereHandle handle;
    public JoinThread(JoinManager jm, SphereHandle sh) {
        this.joinmgr = jm;
        this.handle = sh;
		setOutgoingEventHandler(joinmgr.sm);	// for outgoing event

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
    }
    public void run() {
       PanoplyAnalyzerEvent anaevt = null;    	
       try {
    	   // joinmgr.addOutstandingJoin(handle);

    	   if (PanoplyLogger.on) anaevt = PanoplyLogger.logPanoplyEventProcessing(
    			ProtocolID.P_JOINTHREAD_PROCESS,		// protocolID
   				PanoplyAnalyzerEventTypes.PANOPLY_DOORMAN_JOIN_THREAD, // analyzerEventInterface
   				null, 		// unknown sender
   				this, 		// processor
   				null,		// unknown condition causer
   				null		// no param
   				);
    	   
    	   joinmgr.join(handle, anaevt);
    	   
    	   //joinmgr.removeOutstandingJoin(handle.getExternal());
        } catch (UnknownHostException e) {
            if(Debug.on) Debug.println("JoinThread",Debug.WARNING,"UnknownHostException attempting to join " + handle);
			sendMyEvent(new MemberEvent(MemberEvent.FAILURE,handle,MemberEvent.PARENT), anaevt);
			joinmgr.removeOutstandingJoin(handle.getExternal());
			// e.printStackTrace();
        } catch (SocketException e) {
            if(Debug.on) Debug.println("JoinThread",Debug.WARNING, "SocketException attempting to join " + handle.getExternal()+ " "+ e);
			sendMyEvent(new MemberEvent(MemberEvent.FAILURE,handle,MemberEvent.PARENT), anaevt);
			joinmgr.removeOutstandingJoin(handle.getExternal());
			// e.printStackTrace();
        } catch (SocketTimeoutException e) {
            if(Debug.on) Debug.println("JoinThread",Debug.INFO,"SocketTimeoutException");
			sendMyEvent(new MemberEvent(MemberEvent.FAILURE,handle,MemberEvent.PARENT), anaevt);
			joinmgr.removeOutstandingJoin(handle.getExternal());
			// e.printStackTrace();
        }  catch (IOException ioe) {
			if(Debug.on) Debug.println("JoinThread",Debug.WARNING, "IOException attempting to join " + handle.getExternal());
			sendMyEvent(new MemberEvent(MemberEvent.FAILURE,handle,MemberEvent.PARENT), anaevt);
			joinmgr.removeOutstandingJoin(handle.getExternal());
			// ioe.printStackTrace();
        }
    }

}
