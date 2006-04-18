/* The Policy Manager, a core component of a Sphere,
 * is instantiated and started up by the Sphere Manager.
 * 
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.policy;

import java.io.*;
import java.lang.reflect.Constructor;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.concurrent.*;

import jpl.Compound;
import jpl.Util;
import jpl.fli.Prolog;
import panoply.security.PanoplyX509KeyManager;
import panoply.sphere.*;
import panoply.event.*;
import panoply.utils.debug.*;

public class PolicyManager extends EventReceiver implements Runnable {
    static final String ModuleName = "PolicyManager";

    SphereManager localSphereManager;
    Thread pmthread;
    PriorityBlockingQueue<Event> eventQueue;
    long currTime;
    String timeLogString  = "";
    long timeLogProcess = 0;
    long timeLogTransit = 0;
    boolean locationKnown = false;
    boolean browserRunning = false;
    
	static final int MAX_QUEUE_LENGTH = 100;	           // Number of entities we can simultaneously negotiate with
	static Hashtable<String, Negotiation> connectionMap;   // <Sphere ID -- Negotiation thread> mapping
    
    public PolicyManager(SphereManager sm)
    {
        this.localSphereManager = sm;
        initialize();
        pmthread = new Thread(this);
        if(Debug.on)
            Debug.println(ModuleName,Debug.INFO, "Initialized");
        pmthread.start();
        String pb = SpherePrefs.getProperty("PolicyBrowser");
        if(!(pb == null) && pb.equals("yes"))
        {
            try{
                Negotiation n = new Negotiation(this);
                Vector plist = n.controller.pEngine.getPolicyList("");
                (new Thread(new PolicyBrowser(plist))).start();
                browserRunning = true;
            } catch(Exception e) {e.printStackTrace();}
        }
    }
  
    void initialize()
    {
        KeyStore ks = null;
        FileInputStream fis = null;
        PanoplyX509KeyManager pkm = null;
        // create event queue
        eventQueue = new PriorityBlockingQueue<Event>(100);
		localSphereManager.queueEvent(new RegistryEvent(this));
		connectionMap = new Hashtable<String, Negotiation>();
        
        
        // Initialize policy engine parameters
        String argv[] = new String[6];
        argv[0] = "pl";
        argv[1] = "-nosignals";
        argv[2] = "-nodebug";
        argv[3] = "-q";
        argv[4] = "-g";
        argv[5] = "true";
        Prolog.set_default_init_args(argv);
        Helper.initProlog();
        Helper.spherePassword = localSphereManager.password;
        Helper.smObject = localSphereManager; 
        
        // Record certificates we have and assert in our database
        try {
			if(Sphere.usesJessie) 
				ks = KeyStore.getInstance("PKCS12");
			else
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
            if(Debug.on)
                Debug.println(ModuleName, Debug.WARNING, "SSLContext cannot find JSSE protocols!");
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
    
    Negotiation oneNegThread() throws Exception
    {
        Negotiation n;
        if(!connectionMap.isEmpty())
            n = (Negotiation) (connectionMap.get(connectionMap.keys().nextElement()));
        else
            n = new Negotiation(this);
        return n;
    }
    
    //Runnable interface
    public void run()
    {
        currTime = System.currentTimeMillis();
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
                    if(evt.getSubTypeVal() == EventSubType.START && evt.eventproducer.equals(localSphereManager.sid))
                    {
                        if(!browserRunning)
                        {
                            try{
                                Negotiation n = oneNegThread();
                                Vector plist = n.controller.pEngine.getPolicyList("");
                                (new Thread(new PolicyBrowser(plist))).start();
                                browserRunning = true;
                            } catch(Exception e) {e.printStackTrace();}
                        }
                    }
                    if(evt.getSubTypeVal() == EventSubType.STOP && evt.eventproducer.equals(localSphereManager.sid))
                    {
                        browserRunning = false;
                    }
                    if(evt.getSubTypeVal() == EventSubType.QUERY && evt.eventproducer.equals(localSphereManager.sid))
                    {
                        Object att = evt.getAttachment();
                        if(att instanceof String)
                        {
                            PolicyEngine peng;
                            if(!connectionMap.isEmpty())
                                peng = ((Negotiation) (connectionMap.get(connectionMap.keys().nextElement()))).controller.pEngine;
                            else
                                peng = new PolicyEngine("");
                            String query = att.toString();
                            QueryResult qr;
                            if(peng.getKB().equals(""))
                                qr = peng.queryResult(SpherePrefs.getProperty("DefaultPolicyDatabase"),query);
                            else
                                qr = peng.queryResult("",query);
                            // Send a PolicyEvent back to the requestor
                        }
                        else if (att instanceof Event)
                        {
                            // A generic question: can this event be sent to the stated recipient?
                            // If not, is there a replacement to be sent?
                            Event evatt = (Event) att;
                            if(evatt.getUserType().equals("DoorControl"))
                                if(evatt.getTypeVal() == EventType.APPLICATION)
                                {
                                    if(evatt.getSubTypeVal() == EventSubType.START)
                                    {
                                        Negotiation n;
                                        if(!connectionMap.isEmpty())
                                            n = (Negotiation) (connectionMap.get(connectionMap.keys().nextElement()));
                                        else
                                            n = new Negotiation(this);
                                        QueryResult qr = n.controller.pEngine.queryResult("","door(D)");
                                        if(qr.count > 0)
                                        {
                                            n.controller.pEngine.addStatement("openD('" + qr.result[0].get("D") + "')");
                                            if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Door '" + qr.result[0].get("D") + "' opened");
                                        }
                                    }
                                    else if(evatt.getSubTypeVal() == EventSubType.STOP)
                                    {
                                        Negotiation n;
                                        if(!connectionMap.isEmpty())
                                            n = (Negotiation) (connectionMap.get(connectionMap.keys().nextElement()));
                                        else
                                            n = new Negotiation(this);
                                        QueryResult qr = n.controller.pEngine.queryResult("","door(D)");
                                        if(qr.count > 0)
                                        {
                                            n.controller.pEngine.removeStatement("openD('" + qr.result[0].get("D") + "')");
                                            if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Door '" + qr.result[0].get("D") + "' closed");
                                        }
                                    }
                                }
                        }
                        continue;
                    }
                    if(evt.getSubTypeVal() == EventSubType.REQUEST && (evt.eventproducer.equals(localSphereManager.sid)))
                    {
                        Negotiation n;
                        if(!connectionMap.isEmpty())
                            n = (Negotiation) (connectionMap.get(connectionMap.keys().nextElement()));
                        else
                            n = new Negotiation(this);
                        Object ratt = evt.getAttachment();
                        Vector plist;
                        if(ratt == null)
                            plist = n.controller.pEngine.getPolicyList("");
                        else
                            plist = n.controller.pEngine.getPolicyList(ratt.toString());
                        PolicyEvent presp = new PolicyEvent(new EventSubType(EventSubType.RESPONSE));
                        presp.setAttachment(plist);
                        localSphereManager.queueEvent(presp);
                        continue;
                    }
                    if(evt.getSubTypeVal() == EventSubType.RESPONSE)
                        continue;
                    if(evt.getSubTypeVal() == EventSubType.UPDATE)
                    {
                        Vector ulist = (Vector)((PolicyEvent)evt).getAttachment();
                        Vector add = (Vector) ulist.elementAt(0);
                        Vector rem = (Vector) ulist.elementAt(1);
                        Negotiation n;
                        if(!connectionMap.isEmpty())
                            n = (Negotiation) (connectionMap.get(connectionMap.keys().nextElement()));
                        else
                            n = new Negotiation(this);
                        for(int i=0;i<rem.size();i++)
                            n.controller.pEngine.removeStatement(rem.elementAt(i).toString());
                        for(int i=0;i<add.size();i++)
                            n.controller.pEngine.addStatement(add.elementAt(i).toString());
                        continue;
                    }
                    long time = System.currentTimeMillis();
                    //if(Debug.on)
                    //    Debug.println("PolicyManager: IDLE (Transit) Time = " + (time-currTime));
                    timeLogString = timeLogString + "T:" + (time-currTime) + "\n";
                    timeLogTransit = timeLogTransit + (time-currTime);
                    currTime = time;
                    PolicyEvent pevt = (PolicyEvent)evt;
                    //DEBUG -- START
                    if(pevt.coreMessage().getType() == NegotiationMessageType.TERMINATE)
                    {
                        String negLog = SpherePrefs.getProperty("NegotiationLogFile");
                        if(negLog != null)
                        {
                            FileWriter fw = new FileWriter(negLog);
                            timeLogString = timeLogString + "TotalT: " + timeLogTransit + "\n";
                            timeLogString = timeLogString + "TotalP: " + timeLogProcess;
                            fw.write(timeLogString);
                            fw.close();
                        }
                    }
                    //DEBUG -- END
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
	                            Debug.println(ModuleName, Debug.MOREINFO, "Source IDs unmatched. Dropping event: " + cesrc + " ; "+nmsrc);
	                        continue;
	                    }
                    }
                    //if(esrc.equals(Sphere.getSpherename()) && nme != null)
                    if(esrc.equals(localSphereManager.sid.toString()) && nme != null)
                    {	// event generated by one of my own threads.
                        if(Debug.on)
                            Debug.println(ModuleName, Debug.MOREINFO, "Event generated by me. Dropping event");
                        continue;
                    }
                    //else if(!esrc.equals(Sphere.getSpherename()) && nme == null)
                    else if(!esrc.equals(localSphereManager.sid.toString()) && nme == null)
                    {	// event doesn't contain a negotiation message.
                        if(Debug.on)
                            Debug.println(ModuleName, Debug.MOREINFO, "Blank message. Dropping event");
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
                        n.start();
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
                            Debug.println(ModuleName, Debug.MOREINFO, "Unknown ContextEvent! Discarding.");
                }
                else if(evt instanceof StateEvent)
                {
                    StateEvent seresp = (StateEvent) evt;
                    if(seresp.getSubTypeVal() == EventSubType.REQUEST)
                    {
                        //Later on, we will see how PolicyManager can mediate state requests too.
                        Negotiation n;
                        if(!connectionMap.isEmpty())
                            n = (Negotiation) (connectionMap.get(connectionMap.keys().nextElement()));
                        else
                            n = new Negotiation(this);
                        // THIS is a HACK. Only for testing purposes.
                        Object opair = seresp.getAttachment();
                        if(opair instanceof String[])
                        {
                            String[] pair = (String[]) opair;
                            if(pair[0].startsWith("loc:"))
                            {
                                StringTokenizer lst = new StringTokenizer(pair[0],"-");
                                lst.nextToken();
                                String newloc = lst.nextToken();
                                Helper.returnEvent = evt;
                                n.controller.pEngine.addStatement("remoteApp('" + seresp.eventproducer + "')");
                                String locst = "location('" + seresp.eventproducer + "',Loc)";
                                QueryResult qr = n.controller.pEngine.queryResult("",locst);
                                if(qr.count > 0)
                                    locst = "location('" + seresp.eventproducer + "',(" + qr.result[0].get("Loc") + "))";
                                n.controller.pEngine.removeStatement(locst);
                                n.controller.pEngine.addStatement("location('" + seresp.eventproducer + "','" + newloc + "')");
                                n.controller.pEngine.addStatement("visited('" + seresp.eventproducer + "','" + newloc + "')");
                                //System.out.println("location('" + seresp.eventproducer + "','" + newloc + "')");
                            }
                        }
                        /*n.controller.pEngine.addStatement("request(location(L),q)");
                        NegotiationMessage nm = n.controller.initNegMesg();
                        PolicyEvent pquery = new PolicyEvent(nm);
                        DirectedEvent de = new DirectedEvent(evt,pquery);
                        localSphereManager.queueEvent(de);*/
                        continue;
                    }
                    String[] map = (String[]) seresp.getAttachment();
                    Helper.stateMap.put(map[0],map[1]);
                    Helper.stateSemaphore = false;
                }
                else if(evt instanceof LocationEvent)
                {
                    LocationEvent le = (LocationEvent) evt;
                    if(le.getSubTypeVal() == EventSubType.UPDATE)
                    {
                        String[] loc = (String[])(le.getAttachment());
                        if(Debug.on)
                            Debug.println(ModuleName, Debug.INFO, "New Location is " + loc[0] + " in the " + loc[1] + " network");
                        Collection<Negotiation> negs = connectionMap.values();
                        if(negs.isEmpty())
                            (new Negotiation(this)).controller.updateLocation(loc);
                        else
                            negs.iterator().next().controller.updateLocation(loc);
                        locationKnown = true;
                    }
                    if(le.getSubTypeVal() == EventSubType.REFRESH)
                    {
                        if(!locationKnown)
                        {
                            String[] loc = (String[])(le.getAttachment());
                            if(Debug.on)
                                Debug.println(ModuleName, Debug.MOREINFO, "New Location is " + loc[0] + " in the " + loc[1] + " network");
                            Collection<Negotiation> negs = connectionMap.values();
                            if(negs.isEmpty())
                                (new Negotiation(this)).controller.updateLocation(loc);
                            else
                                negs.iterator().next().controller.updateLocation(loc);
                            locationKnown = true;
                        }
                    }
                }
                else if(evt instanceof MemberEvent)
                {
                    MemberEvent me = (MemberEvent) evt;
                    if(me.getSubTypeVal() == EventSubType.UNREGISTER)
                    {
                        SphereHandle mesh = (SphereHandle)(me.getAttachment());
                        if(Debug.on)
                            Debug.println(ModuleName, Debug.MOREINFO, "Observed the leaving of sphere " + mesh.getSphereid());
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
                        Debug.println(ModuleName, Debug.EXTRAINFO, "Don't know what to do with a <" + evt + "> event! Discarding.");
                }catch(Exception e){}
            }
        }
    }
    
    /* Append a Policy Event (for initiating negotiation) to the received Join Event
     */
    public JoinEvent prepare(JoinEvent je, SphereID destID)
    throws Exception
    {
        /*StringTokenizer st = new StringTokenizer(destID.toString(),":");
        String dest = st.nextToken();*/
        String dest = destID.toString();
        Negotiation n = new Negotiation(this, dest, false);
        connectionMap.put(dest,n);                          // Add a negotiation thread plus index entry

        n.controller.assertCandidacyIn("'" + dest + "'");   // I am a candidate in sphere 'dest'
        n.controller.addMemberRequestToFile();              // Add a membership request to the database if not already present

        currTime = System.currentTimeMillis();              // Mark processing start time
        NegotiationMessage nm = n.startNegotiation();
        long time = System.currentTimeMillis();             // Mark processing end time
        timeLogString = timeLogString + "P:" + (time-currTime) + "\n";
        timeLogProcess = timeLogProcess + (time-currTime);
        currTime = time;
        
        n.start();
        je.eventproducer = (SphereID)(je.getAttachment());
        je.setAttachment(nm);
        return je;
    }

    /* Add relationship information to the database of facts and policies
     * The same will be reflected in the RelationManager database.
     * 'relationType' refers to fields of class MemberEvent, such as 'CHILD' or 'PARENT'
     * 'status' = 0 if JOIN, and 1 if LEAVE
     */
    public void updateRelation(SphereID destID, int relationType, int status)
    {
        Negotiation n = (Negotiation) connectionMap.get(destID.toString());
        if(status == 0)
            n.controller.updateRelationship("'" + destID.toString() + "'", relationType, 0);
        if(status == 1)
        {
            n.controller.updateRelationship("'" + destID.toString() + "'", relationType, 1);
            connectionMap.remove(destID.toString());
        }

        if(Debug.on)
            Debug.println(ModuleName, Debug.INFO, "Observed Relationship change");
    }
    
    public void sendEvent(Negotiation caller, Event evt)
    throws Exception
    {
        if(evt instanceof PolicyEvent)
        {
            long time = System.currentTimeMillis();
            //if(Debug.on)
            //    Debug.println("PolicyManager: PROCESS Time = " + (time-currTime));
            timeLogString = timeLogString + "P:" + (time-currTime) + "\n";
            timeLogProcess = timeLogProcess + (time-currTime);
            currTime = time;
            PolicyEvent pevt = (PolicyEvent)evt;
            boolean rel = caller.controller.isRelation(pevt.coreMessage().getDst());
            //DEBUG -- START
            if(pevt.coreMessage().getType() == NegotiationMessageType.TERMINATE)
            {
                String negLog = SpherePrefs.getProperty("NegotiationLogFile");
                if(negLog != null)
                {
                    FileWriter fw = new FileWriter(negLog);
                    timeLogString = timeLogString + "TotalT: " + timeLogTransit + "\n";
                    timeLogString = timeLogString + "TotalP: " + timeLogProcess;
                    fw.write(timeLogString);
                    fw.close();
                }
            }
            //DEBUG -- END
            if(rel)
            {
                SphereID[] path = new SphereID[1];
                StringTokenizer pst = new StringTokenizer(pevt.coreMessage().getDst(),":");
                path[0] = new SphereID(pst.nextToken());
                path[0].setSphereVMID(pst.nextToken());
                DirectedEvent devt = new DirectedEvent(evt,path);
                localSphereManager.queueEvent(devt);
            }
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
                        EventType.MEMBERSHIP,
                        EventType.LOCATION};
    }
    
    public String[] getUserInterest()
    {
        return null;
    }

    public void failureMessage(SphereID sphereid)
    {
        Negotiation n = (Negotiation) connectionMap.get(sphereid.toString());
        String fmg = n.controller.failureMessage;
        String message = sphereid.toString() + " says MEMBERSHIP request was rejected ";
        if(fmg.equals(""))
            message = message + "for UNKNOWN reasons";
        else
            message = message + "because -- " + fmg;
        if(Debug.on)
            Debug.println(ModuleName, Debug.INFO, message);
    }
}
