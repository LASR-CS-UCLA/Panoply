/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import panoply.network.Network;
import panoply.event.*;

import java.net.Socket;
import java.util.Enumeration;
import java.util.Queue;

import javax.net.SocketFactory;
import java.util.concurrent.*;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class AppSphereHandle extends SphereHandle {

    Socket sock = null;
    ObjectOutputStream oos = null;
    ObjectInputStream ois = null;

    public AppSphereHandle(Network netdesc) {
        super(netdesc);
        internal = netdesc;
        queuedevents = new LinkedBlockingQueue<Event>();
        try {
            System.out.println("Connecting to " + internal.getGateway() + internal.getPort());
            sock = connectInternal(SocketFactory.getDefault());
            oos = new ObjectOutputStream(sock.getOutputStream());
            oos.flush();
            sock.getOutputStream().flush();
            ois = new ObjectInputStream(sock.getInputStream());
            
        } catch (IOException ie) {ie.printStackTrace(); }
    }
    
    public void flushQueue() {
        Event evt = null;
        do {
        	evt = queuedevents.poll();
            if(evt!=null) {
                try {
                    oos.writeObject(evt);
                    oos.flush();
                    sock.getOutputStream().flush();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        } while (evt!=null);
    }
}