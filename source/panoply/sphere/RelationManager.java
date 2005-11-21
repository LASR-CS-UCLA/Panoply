/*
 * Created on Feb 9, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import java.io.*;
import java.net.*;

import javax.net.ssl.*;
import java.security.*;
import java.util.Enumeration;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.security.*;
import panoply.utils.debug.Debug;
import panoply.network.*;
import panoply.event.*;
import panoply.policy.*;

/**
 * RelationManager
 * 
 * The RelationManager holds handles to the local sphere's parents and children.
 * 
 * @author kfe
 * 
 * 
 */

public class RelationManager extends EventReceiver implements Runnable {
    SphereManager sm; // my parent doorman

    KeyManager keymgrs[] = new KeyManager[1];

    TrustManager trustmgrs[] = new TrustManager[1];

    char[] password = null;

    KeyStore ks;

    PanoplyX509KeyManager pkm = null;

    PanoplyX509TrustManager ptm = null;

    SecureRandom sr = new SecureRandom();

    SSLSocketFactory sf;

    SSLContext sslctx;

    PriorityBlockingQueue<Event> eventQueue;

    PriorityBlockingQueue<Event> negEventQueue;

    Vector parents;

    Vector children;

    Thread rmthread;

    public RelationManager(SphereManager sm) {
        this.sm = sm;
        this.password = sm.password;
        try {
            initializeSSLClient();
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        // create event queue
        eventQueue = new PriorityBlockingQueue<Event>(100);
        
        // create negotiation event queue
        negEventQueue = new PriorityBlockingQueue<Event>(100);

        sm.queueEvent(new RegistryEvent(this));
        parents = new Vector(10);
        children = new Vector(10);
        rmthread = new Thread(this);
        rmthread.start();
    }

    SphereHandle[][] relations()
    {
        SphereHandle[][] relations = new SphereHandle[2][];
        relations[0] = new SphereHandle[parents.size()];
        relations[1] = new SphereHandle[children.size()];

        // pack up our relations
        for (int c = 0; c < parents.size(); c++) {
            relations[0][c] = (SphereHandle) parents.elementAt(c);
        }

        for (int c = 0; c < children.size(); c++) {
            relations[1][c] = (SphereHandle) children.elementAt(c);
        }
        return relations;
    }
    
    /***************************************************************************
     * connect
     * 
     * This method connects to specified Sphere's internal interface and
     * initiates a TLS connection.
     **************************************************************************/
    
    public void connect(SphereHandle sh) throws UnknownHostException {
        ObjectOutputStream oos = null;
        ObjectInputStream ois = null;
        JoinEvent je_query = null;
        JoinEvent je_resp = null;
        SSLSocket sock = null;
        BufferedInputStream bis = null;
        BufferedOutputStream bos = null;
        System.out.println("RelationManager: connecting");
        try {
            sock = (SSLSocket) sh.connectInternal(sf);
            sock.setUseClientMode(true);
            sock.startHandshake();
			//TODO: these buffered streams need to be more dynamic
			//and watch the proffered event traffic
			//if an event is too large for the buffer, we need to deal with that
			
            bos = new BufferedOutputStream(sock.getOutputStream(),100*1024);
            oos = new ObjectOutputStream(bos);
            oos.flush();
            bis = new BufferedInputStream(sock.getInputStream(),100*1024);
            ois = new ObjectInputStream(bis);
            sh.setEventReceiver(sm);
            System.out.println("RelationManager: connected");
        } catch (IOException ioe) {
            ioe.printStackTrace();
        }
        try {
            try {
                // TODO: put some useful info in the JoinEvent
                je_query = new JoinEvent();
                je_query.setAttachment(sm.sid);     // Will transfer 'sid' to eventproducer later in order to put something
                                                    // else in the attachment field

                // NEGOTIATION start
                // Adding policy (negotiation) info to the Join Event
                SphereID destID = sh.getSphereid();
                try {
                    je_query = sm.policymanager.prepare(je_query,destID);
                } catch(Exception e) {e.printStackTrace();}
                
                // Sending JOIN request
                oos.writeObject(je_query);
                oos.flush();
                if(Debug.on) Debug.println("RelationManager: Written out join object");
                
                Event ob = (Event) ois.readObject();
            
                // Receiving JOIN reply in the form of a working sphere handle
                if(ob instanceof JoinEvent)
                    je_resp = (JoinEvent) ob;
                else
                {
                    try{
                        negotiate(ob, ois, oos);
                    } catch(Exception e) {e.printStackTrace();}
                    oos.flush();
                    je_resp = (JoinEvent) ois.readObject();
                }
                sh.sphereid = (SphereID) je_resp.getAttachment();
                if(je_resp.getSubTypeVal() == EventSubType.FAILURE)
                {
                    if(Debug.on)
                        Debug.println("RelationManager: Join REJECT from sphere " + sh.sphereid);
                    sm.policymanager.failureMessage(sh.sphereid);
                    // Send out an event indicating reason for failure that interested applications
                    // and components can catch
                    return;
                }
                if(Debug.on)
                    Debug.println("RelationManager: Join APPROVAL from sphere " + sh.sphereid);
                // NEGOTIATION end

                if (Debug.on)
                    Debug.println("RelationManager: completed SSL handshake with ISI.");

                // send an event to our sphere manager indicating a successful
                // sphere
                // connection.
                // TODO: replace the sphere handle with a sphere ID
                sh.setObjectStreams(ois, oos);
                sh.setActive(true);
                sh.start();
                if(parents.contains((EventReceiver) sh)) { //we already have an entry for this SH
                    int idx = parents.indexOf(sh);
                    SphereHandle oldparent = (SphereHandle) parents.elementAt(idx);
                    oldparent.disconnect();
                    parents.remove(idx);
                }
                else    // Finalize Policy Manager state after successful join
                    sm.policymanager.updateRelation(destID, MemberEvent.PARENT, 0);
                parents.add((EventReceiver) sh);
                if (Debug.on)
                    Debug.println("RelationManager: added parent "
                            + sh.sphereid);
                
                sm.queueEvent(new MemberEvent(MemberEvent.REGISTER, sh,
                        MemberEvent.PARENT));

            } catch (ClassNotFoundException cnfe) {
                cnfe.printStackTrace();
            }
        } catch (IOException ioe) {
            ioe.printStackTrace();
        }
    }

    private void negotiate(Event ob, ObjectInputStream ois, ObjectOutputStream oos)
    throws Exception
    {
        if(ob.getType().val == EventType.POLICY)
        {
            sm.policymanager.queueEvent(ob);
            if(((PolicyEvent)ob).coreMessage().getType() != NegotiationMessageType.TERMINATE)
            {
                // Negotiation loop
                Event evt;
                while(true)
                {
                    evt = negEventQueue.poll();
                    if(evt == null)
                    { //nothing in the queue
                        try {
                            Thread.sleep(1000); //yield to other threads
                        } catch (InterruptedException e) {} 
                        continue; 
                    } else
                    {
                        if(evt.getType().val == EventType.POLICY)
                        {
                            PolicyEvent pevt = (PolicyEvent) evt;
                            oos.writeObject(pevt);
                            oos.flush();
                            if(pevt.coreMessage().getType() == NegotiationMessageType.TERMINATE)
                                break;
                            Event obj = (Event) ois.readObject();
                            if(obj instanceof PolicyEvent)
                            {
                                sm.policymanager.queueEvent(obj);
                                if(((PolicyEvent)obj).coreMessage().getType() == NegotiationMessageType.TERMINATE)
                                    break;
                            }
                        }
                    }
                }
            }
        }
        return;
    }

    // once we are approved as a candidate
    // connect to external SphereManager

    void initializeSSLClient() throws IOException {
        FileInputStream fis = null;
        try {
            sslctx = SSLContext.getInstance("TLS");
            ks = KeyStore.getInstance(KeyStore.getDefaultType());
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

            sr.nextInt(); // get a SecureRandom int

            ptm = new PanoplyX509TrustManager(ks); // create
            // panoply
            // trust
            // manager
            trustmgrs[0] = (TrustManager) ptm;

            pkm = new PanoplyX509KeyManager(ks, password); // create PKM
            keymgrs[0] = (KeyManager) pkm;

        } catch (NoSuchAlgorithmException NSAE) {
            if (Debug.on)
                Debug.println("SSLContext cannot find JSSE protocols!");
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

        if (Debug.on)
            Debug.println("SSLContext initialized!");

		sm.sslctx = sslctx; //store the SSLContext so other components can access it
		
        String aliases[] = pkm.getServerAliases("RSA", null);
        if (aliases == null) {
            if (Debug.on)
                Debug.println("ClientAliases are null.");
            // CertCreator cc = new CertCreator(ks, "clientsphere", password);
            ptm.reloadKeyStore();
            pkm.reloadKeyStore();
            aliases = pkm.getServerAliases("RSA", null);
            // FileOutputStream fos = new FileOutputStream("PanoplyKeyStore");
            // try {
            // ks.store(fos, password);
            // } catch (Exception e) {
            // e.printStackTrace();
            // }
            // fos.close();
        }
        if (Debug.on)
            Debug.println("Found cert " + aliases[0]);

        sf = sslctx.getSocketFactory();

    }

    public void pingParent() {

    }

    // Runnable interface
    public void run() {
        Event evt;
        while (true) {
          
            evt = eventQueue.poll();
            if (evt == null) { // nothing in the queue
                try {
                    synchronized(eventQueue) {
                    eventQueue.wait(); // yield to other threads
                    }
                } catch (InterruptedException e) {

                }
                continue;
            } else { // begin handing DOORMAN events
                
                if (evt.getTypeVal() == EventType.DOORMAN) {
                    if (evt instanceof CandidateEvent) {
                        if (evt.getSubTypeVal() == EventSubType.OUT) { // outgoing
                                                                        // connection
                                                                        // formed
                            if (Debug.on)
                                Debug.println("RelationManager: Got outgoing candidacy event");
                            try {
                                connect((SphereHandle) evt.attachment);
                            } catch (UnknownHostException uhe) {
                                System.err.println("RelationManager: Cannot connect to "
                                                + ((SphereHandle) evt.attachment));
                            }
                            continue;
                        }
                    }
                    continue;
                } // end of DOORMAN events
                else if (evt.getTypeVal() == EventType.MEMBERSHIP) {
                    if (evt.getSubTypeVal() == EventSubType.REGISTER) {
                        if (evt instanceof MemberEvent) {
                            MemberEvent me = (MemberEvent) evt;
                            if (me.relationship == MemberEvent.PARENT) {

                                if (Debug.on)
                                    Debug.println("RelationManager: Submitting events to parent");
                                SphereHandle newParent = (SphereHandle) me.attachment;

                                String[] keys = sm.extractSphereInterest(newParent);

                            /*    if (Debug.on) {
                                    for (int i = 0; i < keys.length; i++) {
                                        Debug.println("RelationManager: AppInterest in "
                                                        + keys[i]);
                                    }
                                }*/
                                newParent.queueEvent(new EventInterest(keys));
                                continue;
                            }
                            if (me.relationship == MemberEvent.CHILD) {

                                if (Debug.on)
                                    Debug.println("RelationManager: added child "
                                                    + ((SphereHandle) me.attachment).sphereid);
                                SphereHandle childsh = (SphereHandle) me
                                        .getAttachment();
                                childsh.setEventReceiver(sm);
                                childsh.setActive(true);
                                childsh.start();
                                if (children.contains((EventReceiver) childsh))
                                    children.remove((EventReceiver) childsh);
                                children.add((EventReceiver) childsh);
                                String[] keys = sm
                                        .extractSphereInterest(childsh);
                                /*if (Debug.on) {
                                    for (int i = 0; i < keys.length; i++) {
                                        Debug.println("RelationManager: AppInterest in "
                                                        + keys[i]);
                                    }
                                }*/
                                childsh.queueEvent(new EventInterest(keys));
                                // submit event registrations to child
                                continue;
                            } // got a new child
                        } // member event
                    } // register event
                    else if (evt.getSubTypeVal() == EventSubType.UNREGISTER) {
                        SphereHandle sh = (SphereHandle) evt.attachment;
                        //if(Debug.on) Debug.println("RelationManager: unregistering " + sh.sphereid.readablename);
                        //if(Debug.on) Debug.println("RelationManager: checking children");
                        for(int i = children.indexOf(sh,0);i>=0; i = children.indexOf(sh,i)) {
                            if( !((SphereHandle) children.elementAt(i)).isActive())
                                    children.remove((EventReceiver) sh);
                            else i++;
                        }
                        //if(Debug.on) Debug.println("RelationManager: checking parents");
                        for(int i = parents.indexOf(sh,0);i>=0; i = parents.indexOf(sh,i)) {
                            //if(Debug.on) Debug.println("RelationManager: i is " + i + " and SphereHandle is active: " + ((SphereHandle) parents.elementAt(i)).isActive());
                            if( !((SphereHandle) parents.elementAt(i)).isActive())
                                    parents.remove((EventReceiver) sh);
                            else i++;
                           
                        }
                        if(Debug.on) Debug.println("RelationManager: queuing update to wake registry sweeper");
                        
                        sm.queueEvent(new Event(new EventType(EventType.EVENT), new EventSubType(EventSubType.UPDATE)));
                        if(Debug.on) Debug.println("RelationManager: returning to run loop");
                        continue;
                    } else if (evt.getSubTypeVal() == EventSubType.REQUEST) {
                        // we've got a membership request
                        if(Debug.on) Debug.println("RelationManager: got request from " + evt.eventproducer);
                        SphereHandle[][] relations = new SphereHandle[2][];
                        relations[0] = new SphereHandle[parents.size()];
                        relations[1] = new SphereHandle[children.size()];

                        // pack up our relations
                        for (int c = 0; c < parents.size(); c++) {
                            relations[0][c] = (SphereHandle) parents
                                    .elementAt(c);
                        }

                        for (int c = 0; c < children.size(); c++) {
                            relations[1][c] = (SphereHandle) children
                                    .elementAt(c);
                        }
                        if (evt.getPath().size() > 1)
                            evt.resetVisit();   // more than 1 hop, reset the
                                                // last hop so we route properly
                        DirectedEvent de = new DirectedEvent(evt, new MembershipQueryResponse(relations)); 
                        sm.queueEvent(de);
                        
                        continue;
                    } // membership request

                }// membership event

                else if (evt.getTypeVal() == EventType.DIRECTED) {
                    DirectedEvent de = (DirectedEvent) evt;
                    de.dumpAddress();
                    // reverse source routing by explicit path

                    if (Debug.on) {
                        Debug.println("RelationManager: dumping event path");
                        de.dumpPath();
                    }

                    if (Debug.on) {
                        Debug.println("RelationManager: dumping address");
                        de.dumpAddress();
                    }
                    
                    if (de.hasNextSphere()) {
                        SphereID next = de.getNextSphere();
                        if (Debug.on) Debug.println("RelationManager: next hop is " + next);

                        while (de.hasNextSphere() && sm.sid.equals(next)) {
                            next = de.getNextSphere();
                        }
                        if (sm.sid.equals(next)) {
                        if (Debug.on) Debug.println("RelationManager: routing to me1");
                            de.resetVisit();// sm.sid);
                            if (Debug.on) Debug.println("RelationManager: dumping reset event path");
                            // de.dumpPath();

                            if (!de.hasNextSphere()) {
                              if(Debug.on) Debug.println("RelationManager: extracting event from DirEvt");
                                sm.queueEvent(de.extractEvent());
                            } else
                                sm.queueEvent(de);
                            continue;
                        }
                        Enumeration handles = parents.elements();
                        while (handles.hasMoreElements()) {
                            SphereHandle shandle = (SphereHandle) handles
                                    .nextElement();
                            if (shandle.sphereid.equals(next)) {
                                if (Debug.on)
                                    Debug.println("RelationManager: routing to "
                                                    + shandle.sphereid.readablename);
                                shandle.queueEvent(evt);
                                continue;
                            }
                        }

                        handles = children.elements();
                        while (handles.hasMoreElements()) {
                            SphereHandle shandle = (SphereHandle) handles.nextElement();
                            if (shandle.sphereid.equals(next)) {
                                if (Debug.on) Debug.println("RelationManager: routing to " + shandle.sphereid.readablename);
                                shandle.queueEvent(evt);
                                continue;
                            }
                        }

                    } else {
                        if (Debug.on) Debug.println("RelationManager: routing to me2");
                         de.resetVisit();

                        if (Debug.on) Debug.println("RelationManager: dumping reset event path");
                        de.dumpPath();

                        sm.queueEvent(de.extractEvent());
                        continue;
                    }
                    continue;
                } // DIRECTED event
                else
                    sm.queueEvent(evt);
            }

        }
    }

    /**
     * 
     */
    
    public boolean hasActiveHandle(Network net) {
        Enumeration elems = parents.elements();
        while(elems.hasMoreElements()) {
            SphereHandle sh = (SphereHandle) elems.nextElement();
            if(sh.getExternal().equals(net) || sh.getInternal().equals(net))  {
                System.out.println("----");
                System.out.println(net.gwString() + " is matched by one of:");
                System.out.println(sh.getSphereid());
       
                System.out.println(sh.getExternal().gwString());
                System.out.println(sh.getInternal().gwString()+"\n----");
                return true;
            }
        }
        elems = children.elements();
        while(elems.hasMoreElements()) {
            SphereHandle sh = (SphereHandle) elems.nextElement();
            if(sh.getExternal().equals(net) || sh.getInternal().equals(net)) return true;
        }
        return false;
    }
    
    // EventReceiver interface

    public void queueEvent(Event evt) {
        synchronized(eventQueue) {
        eventQueue.offer(evt);
        eventQueue.notifyAll();
        }
    }

    public int[] getEventInterest() {
        return new int[] { EventType.DOORMAN, EventType.MEMBERSHIP, EventType.DIRECTED };
    }

    public String[] getUserInterest() {
        // TODO Auto-generated method stub
        return null;
    }

}
