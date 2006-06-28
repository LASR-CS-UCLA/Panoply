package panoply.doorman;

import java.io.IOException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import panoply.event.MemberEvent;
import panoply.sphere.SphereHandle;
import panoply.utils.debug.Debug;

public class JoinThread implements Runnable  {
    JoinManager joinmgr;
    SphereHandle handle;
    public JoinThread(JoinManager jm, SphereHandle sh) {
        this.joinmgr = jm;
        this.handle = sh;
    }
    public void run() {
       try {
       // joinmgr.addOutstandingJoin(handle);
        joinmgr.join(handle);
        } catch (UnknownHostException e) {
            if(Debug.on) Debug.println("JoinThread",Debug.WARNING,"UnknownHostException attempting to join " + handle);
			joinmgr.sm.queueEvent(new MemberEvent(MemberEvent.FAILURE,handle,MemberEvent.PARENT));
			joinmgr.removeOutstandingJoin(handle.getExternal());
			//e.printStackTrace();
        } catch (SocketException e) {
            if(Debug.on) Debug.println("JoinThread",Debug.WARNING, "SocketException attempting to join " + handle.getExternal());
			joinmgr.sm.queueEvent(new MemberEvent(MemberEvent.FAILURE,handle,MemberEvent.PARENT));
			joinmgr.removeOutstandingJoin(handle.getExternal());
			//e.printStackTrace();
        } catch (SocketTimeoutException e) {
            if(Debug.on) Debug.println("JoinThread",Debug.INFO,"SocketTimeoutException");
			joinmgr.sm.queueEvent(new MemberEvent(MemberEvent.FAILURE,handle,MemberEvent.PARENT));
			joinmgr.removeOutstandingJoin(handle.getExternal());
			//e.printStackTrace();
        }  catch (IOException ioe) {
			if(Debug.on) Debug.println("JoinThread",Debug.WARNING, "IOException attempting to join " + handle.getExternal());
			joinmgr.sm.queueEvent(new MemberEvent(MemberEvent.FAILURE,handle,MemberEvent.PARENT));
			joinmgr.removeOutstandingJoin(handle.getExternal());
        }
    }

}
