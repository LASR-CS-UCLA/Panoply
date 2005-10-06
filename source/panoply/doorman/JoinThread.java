package panoply.doorman;

import java.net.SocketException;
import java.net.UnknownHostException;

import panoply.sphere.SphereHandle;
import panoply.utils.debug.Debug;

public class JoinThread extends Thread {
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
            if(Debug.on) Debug.println("JoinThread: UnknownHostException");
            e.printStackTrace();
        } catch (SocketException e) {
            if(Debug.on) Debug.println("JoinThread: SocketException");
            e.printStackTrace();
        } finally {
            //joinmgr.removeOutstandingJoin(handle);
    }
    }

}
