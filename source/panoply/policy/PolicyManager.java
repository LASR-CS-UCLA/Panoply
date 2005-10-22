/* The Policy Manager, a core component of a Sphere,
 * is instantiated and started up by the Sphere Manager.
 * 
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.policy;

import java.io.*;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.security.cert.X509Certificate;
import java.util.*;
import java.lang.Runtime;
import java.lang.reflect.Array;
import java.util.concurrent.*;

import jpl.JPL;
import jpl.fli.Prolog;

import panoply.security.PanoplyX509KeyManager;
import panoply.security.PanoplyX509TrustManager;
import panoply.sphere.*;
import panoply.event.*;
import panoply.utils.debug.*;

public class PolicyManager extends EventReceiver implements Runnable {
    SphereManager localSphereManager;
    Thread pmthread;
    PriorityBlockingQueue<Event> eventQueue;
    
	static final int MAX_QUEUE_LENGTH = 100;	           // Number of entities we can simultaneously negotiate with
	static Hashtable<String, Negotiation> connectionMap;   // <Sphere ID -- Negotiation thread> mapping
    
    public PolicyManager(SphereManager sm)
    {
        this.localSphereManager = sm;
        initialize();
        pmthread = new Thread(this);
        if(Debug.on)
            Debug.println("Policy Manager Initialized");
        pmthread.start();
    }
  
    void initialize()
    {
        KeyStore ks = null;
        FileInputStream fis = null;
        PanoplyX509KeyManager pkm = null;
        localSphereManager.queueEvent(new RegistryEvent(this));
		connectionMap = new Hashtable<String, Negotiation>();
        //create event queue
        eventQueue = new PriorityBlockingQueue<Event>(100);
        
        // Initialize policy engine parameters
        String argv[] = new String[6];
        argv[0] = "pl";
        argv[1] = "-nosignals";
        argv[2] = "-nodebug";
        argv[3] = "-q";
        argv[4] = "-g";
        argv[5] = "true";
        Prolog.set_default_init_args(argv);
        Helper.spherePassword = localSphereManager.password;
        Helper.smObject = localSphereManager; 
        
        // Record certificates we have and assert in our database
        try {
            ks = KeyStore.getInstance(KeyStore.getDefaultType());
            try {
                try {
                    fis = new FileInputStream("PanoplyKeyStore");
                    ks.load(fis, localSphereManager.password);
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
                
            pkm = new PanoplyX509KeyManager(ks, localSphereManager.password); // create PKM
        } catch (NoSuchAlgorithmException NSAE) {
            if(Debug.on) Debug.println("SSLContext cannot find JSSE protocols!");
            NSAE.printStackTrace();
        } catch (KeyStoreException kse) {
            kse.printStackTrace();
        } catch (UnrecoverableKeyException uke) {
            uke.printStackTrace();
        } catch (IOException ioe) {
            ioe.printStackTrace();
        }
        
        String aliases[] = pkm.getServerAliases("RSA", null);
        if (aliases != null)
        {
            for(int i=0;i<aliases.length;i++)
            {
                X509Certificate[] certChain = pkm.getCertificateChain(aliases[i]);
                // Assume for now that the chain has length 1, and assert the first certificate with the alias
                try{
                    if(certChain.length == 1)
                    {
                        Negotiation n = new Negotiation(this);
                        n.controller.recordCredentials(aliases[i], certChain[0]);
                    }
                    if(certChain.length > 1)
                    {
                        Negotiation n = new Negotiation(this);
                        n.controller.recordCredentials(aliases[i], certChain);
                    }
                } catch(Exception e) {e.printStackTrace();}
            }
        }
    }
    
    //Runnable interface
    public void run()
    {
        Event evt;
        while(true)
        {
            evt = eventQueue.poll();
            if(evt == null)
            { //nothing in the queue
                try {
                    synchronized(eventQueue) {
                        eventQueue.wait();
                    }
                } catch (InterruptedException e) {} 
                continue; 
            } else
            {
                try{
                if(evt.getType().val == EventType.POLICY)
                {
                    PolicyEvent pevt = (PolicyEvent)evt;
                    NegotiationMessage nme = pevt.coreMessage();
                    /*StringTokenizer st = new StringTokenizer(pevt.eventproducer.toString(),":");
                    String esrc = st.nextToken();*/
                    String esrc = pevt.eventproducer.toString();
                    if(nme != null)
                    {	// Drop event if internal and external source names don't match.
	                    String nmsrc = nme.getSrc();
                        String cesrc = "'" + esrc + "'";
	                    if(!cesrc.equals(nmsrc))
	                    {
	                        if(Debug.on)
	                            Debug.println("Policy Manager: Source IDs unmatched. Dropping event: " + cesrc + " ; "+nmsrc);
	                        continue;
	                    }
                    }
                    //if(esrc.equals(Sphere.getSpherename()) && nme != null)
                    if(esrc.equals(localSphereManager.sid.toString()) && nme != null)
                    {	// event generated by one of my own threads.
                        if(Debug.on)
                            Debug.println("Policy Manager: Event generated by me. Dropping event");
                        continue;
                    }
                    //else if(!esrc.equals(Sphere.getSpherename()) && nme == null)
                    else if(!esrc.equals(localSphereManager.sid.toString()) && nme == null)
                    {	// event doesn't contain a negotiation message.
                        if(Debug.on)
                            Debug.println("Policy Manager: Blank message. Dropping event");
                        continue;
                    }
                    else
                    {
                        Negotiation n = connectionMap.get(esrc);
                        if(n != null && !n.isAlive())
                        {
                            connectionMap.remove(esrc);
                            n = null;
                        }
                        Object atch = pevt.getAttachment();
                        if(n == null)
                        {
                            //if(esrc.equals(Sphere.getSpherename()) && nme == null)
                            if(esrc.equals(localSphereManager.sid.toString()) && nme == null)
                            {	// Trigger event sent by our own Sphere Manager
                                // Assume that the attachment in the event is the ID of the negotiator
                                SphereID neg = (SphereID) atch;
                                n = new Negotiation(this, neg.toString(), true);
                                connectionMap.put(neg.toString(),n);
                                n.start();
                            }
                            else
                            {   // The only reason we have the attachment right now is for a handle to the ISISession
                                if(atch != null)
                                    n = new Negotiation(this, nme, atch);
                                else
                                    n = new Negotiation(this, nme);
	                            connectionMap.put(esrc,n);
	                            n.start();
                            }
                        }
                        else
                        {
                            n = connectionMap.get(esrc);
                            if(n.isi == null)
                                if(atch != null)
                                    n.isi = (ISISession) atch;
                            if(nme != null)
                                n.handleMessage(nme);
                        }
                    }
                }
                else if(evt instanceof CandidateEvent)
                {
                    CandidateEvent cevt = (CandidateEvent) evt;
                    Object att = cevt.getAttachment();
                    if(att != null && cevt.getSubType().val == EventSubType.IN)
                    {
                        JoinEvent cje = (JoinEvent)att;
                        // Create negotiation thread here
                        Negotiation n = new Negotiation(this, cje.eventproducer.toString(), false); // Handle the constructor
                        connectionMap.put(cje.eventproducer.toString(),n);
                        // Assert candidacy in the database through that thread
                        n.controller.assertCandidacy("'" + cje.eventproducer.toString() + "'");
                    }
                }
                else if(evt instanceof ContextEvent)
                {
                    if(evt instanceof LocationContextEvent)
                    {
                        LocationContextEvent lce = (LocationContextEvent) evt;
                        // Do something with this event
                    }
                    else
                        if(Debug.on)
                            Debug.println("Policy Manager: Unknown ContextEvent! Discarding.");
                }
                else if(evt instanceof StateEvent)
                {
                    StateEvent seresp = (StateEvent) evt;
                    String[] map = (String[]) seresp.getAttachment();
                    Helper.stateMap.put(map[0],map[1]);
                    Helper.stateSemaphore = false;
                }
                else if(evt instanceof MemberEvent)
                {
                    MemberEvent me = (MemberEvent) evt;
                    if(me.getSubTypeVal() == EventSubType.UNREGISTER)
                    {
                        SphereHandle mesh = (SphereHandle)(me.getAttachment());
                        if(Debug.on)
                            Debug.println("Policy Manager: Observed the leaving of sphere " + mesh.getSphereid());
                        updateRelation(mesh.getSphereid(),-1,1);
                    }
                }
                else if(evt instanceof MembershipQueryResponse)
                {
                    MembershipQueryResponse mqresp = (MembershipQueryResponse) evt;
                    Helper.stateMap.put("relations",mqresp);
                    Helper.relSemaphore = false;
                }
                else if(evt instanceof DirectedEvent)
                    queueEvent(((DirectedEvent) evt).extractEvent());
                else
                    if(Debug.on)
                        Debug.println("Policy Manager: Don't know what to do with this event! Discarding. ");
                }catch(Exception e){}
            }
        }
    }
    
    public JoinEvent prepare(JoinEvent je, SphereID destID)
    throws Exception
    {
        /*StringTokenizer st = new StringTokenizer(destID.toString(),":");
        String dest = st.nextToken();*/
        String dest = destID.toString();
        Negotiation n = new Negotiation(this, dest, false);
        connectionMap.put(dest,n);
        //Add correct source, destination and request fields in the local policy database.
        //Vector preds = n.controller.getPredicatesFromFile(n.controller.localPolicy);
        n.controller.addMemberRequestToFile();
        NegotiationMessage nm = n.startNegotiation();
        n.start();
        je.eventproducer = (SphereID)(je.getAttachment());
        je.setAttachment(nm);
        return je;
    }

    public void updateRelation(SphereID destID, int relationType, int status)
    {
        /* Add relationship information to the database of facts and policies
         * The same will be reflected in the RelationManager database.
         * 'relationType' refers to fields of class MemberEvent, such as 'CHILD' or 'PARENT'
         * 'status' = 0 if JOIN, and 1 if LEAVE
         */
        
        Negotiation n = (Negotiation) connectionMap.get(destID.toString());
        if(status == 0)
            n.controller.updateRelationship(relationType, 0);
        if(status == 1)
        {
            n.controller.updateRelationship(relationType, 1);
            connectionMap.remove(destID.toString());
        }

        if(Debug.on)
            Debug.println("Policy Manager: Observed Relationship change");
    }
    
    public void sendEvent(Negotiation caller, Event evt)
    throws Exception
    {
        if(evt instanceof PolicyEvent)
        {
            PolicyEvent pevt = (PolicyEvent)evt;
            boolean rel = caller.controller.isRelation(pevt.coreMessage().getDst());
            if(rel)
                localSphereManager.queueEvent(evt);
            else
                localSphereManager.sendNegotiationEvent(evt);
        }
        else
            localSphereManager.queueEvent(evt);
    }
    
    //EventReceiver interface 
    
    public void queueEvent(Event evt)
    {
        synchronized(eventQueue) {
        eventQueue.offer(evt);
        eventQueue.notifyAll();
        }
    }
    
    public int [] getEventInterest()
    {
        return new int[]
                       {EventType.POLICY,
                        EventType.DOORMAN,
                        EventType.CONTEXT,
                        EventType.STATE,
                        EventType.DIRECTED,
                        EventType.MEMBERSHIP};
    }
    
    public String[] getSupplementalEventInterest()
    {
        return null;
    }

    public void failureMessage(SphereID sphereid)
    {
        Negotiation n = (Negotiation) connectionMap.get(sphereid.toString());
        String message = "Policy Manager: Membership request was rejected because ....";
        //localSphereManager.queueEvent(_create_suitable_event_)
    }
}
