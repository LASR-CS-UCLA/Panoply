/* The Policy Manager, a core component of a Sphere,
 * is instantiated and started up by the Sphere Manager.
 * 
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.policy;

import java.io.*;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.concurrent.*;

import analyzer.log.AnalyzerEventParameter;

import jpl.Compound;
import jpl.fli.Prolog;
import panoply.security.PanoplyX509KeyManager;
import panoply.sphere.*;
import panoply.event.*;
import panoply.utils.debug.*;
import panoply.vouchers.Voucher;
import panoply.vouchers.VoucherManager;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.ParameterName;
import panoply.apps.analyzer.log.PanoplyLogger;

public class PolicyManager extends EventReceiver implements Runnable {
    static final String ModuleName = "PolicyManager";
	static long negotiationCounter = 0;
    SphereManager localSphereManager;
    PolicyEngine backEndPolicyEngine;
    public Thread pmthread;
    PriorityBlockingQueue<Event> eventQueue;
    long currTime;
    String timeLogString  = "";
    long timeLogProcess = 0;    // We implicitly assume that there is only one negotiation going on
    long timeLogTransit = 0;    // We implicitly assume that there is only one negotiation going on
    boolean locationKnown = false;
    boolean browserRunning = false;
    static Negotiation nthread;
    String vmid = SpherePrefs.getProperty("SphereVMID");
    
	static final int MAX_QUEUE_LENGTH = 100;	           // Number of entities we can simultaneously negotiate with
	static Hashtable<String, Negotiation> connectionMap;   // <Sphere ID -- Negotiation thread> mapping
    static Vector<SphereID> currentNegotiations;   // <Sphere ID -- Negotiation thread> mapping
    static Hashtable<String,PolicyEvent> localTriggerEvent;   // <Sphere ID -- Trigger Event> mapping
    static Hashtable<String,PolicyEvent> localTriggerEventResponse;   // <Sphere ID -- Event Response> mapping
    public Hashtable<SphereID, String> evtPermit;          // Indicates decision to allow event to be delivered to app 'SphereID'
    static Hashtable<String,NegotiationMessage> renegStartMsg;  // Start messages for re-negotiations

	public Vector<String> requests = new Vector<String>(0,1);	// Testing purposes
    
    public PolicyManager(SphereManager sm)
    {
        this.localSphereManager = sm;
		setOutgoingEventHandler(sm);				// where all outgoing event will be sent to
		
		// Testing purposes
		String negTest = SpherePrefs.getProperty("NegotiationTesting");
		if(negTest != null && negTest.equals("on"))
		{
			try{
				FileReader fr = new FileReader("full_test_req.pl");
				BufferedReader br = new BufferedReader(fr);
				while(true)
				{
					String req = br.readLine();
					if(req == null)
						break;
					req = req.trim();
					requests.addElement(req);
				}
				if(!requests.isEmpty())
				{
					String req = requests.remove(0);
					FileWriter fw = new FileWriter("test_req.pl",false);
					fw.write(req);
					fw.close();
				}
			} catch(FileNotFoundException fnfe) {System.out.println("ALERT!! NO REQUESTS FILE FOUND!!");}
			 catch(IOException ioe) {ioe.printStackTrace();}
		}

        initialize();
        pmthread = new Thread(this,"PolicyManager");
		//pmthread.setPriority(Thread.MAX_PRIORITY);
        if(Debug.on)
            Debug.println(ModuleName,Debug.INFO, "Initialized");
        pmthread.start();
        String pb = SpherePrefs.getProperty("PolicyBrowser");
        if(!(pb == null) && pb.equals("yes"))
        {
            try{
                Negotiation n = oneNegThread();
                Vector plist = n.controller.pEngine.getPolicyList("");
                new Thread(new PolicyBrowser(plist),"PolicyBrowser").start();
                browserRunning = true;
            } catch(Exception e) {e.printStackTrace();}
        }
        
        if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
        		this,	// createdObject
        		sm, 	// creatorObject
        		sm	// unknown conditionEvent
        		);
    }
  
    void initialize()
    {
        KeyStore ks = null;
        FileInputStream fis = null;
        PanoplyX509KeyManager pkm = null;
        // create event queue
        eventQueue = new PriorityBlockingQueue<Event>(100);
		sendMyEvent(new RegistryEvent(this));
		connectionMap = new Hashtable<String, Negotiation>();
        currentNegotiations = new Vector<SphereID>(0,1);
        localTriggerEvent = new Hashtable<String, PolicyEvent>();
        localTriggerEventResponse = new Hashtable<String, PolicyEvent>();
        evtPermit = new Hashtable<SphereID, String>();
        renegStartMsg = new Hashtable<String, NegotiationMessage>();
        
        backEndPolicyEngine = new PolicyEngine("");
        //Helper.initProlog();
        backEndPolicyEngine.initProlog();
        Helper.spherePassword = localSphereManager.password;
        Helper.smObject = localSphereManager; 
        
        // Record certificates we have and assert in our database
        try {
			if(Sphere.getProps().usesJessie) 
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
                        Negotiation n = oneNegThread();
                        n.controller.recordCredentials(aliases[i], certChain[0]);
                    }
                    if(certChain.length > 1)
                    {
                        Negotiation n = oneNegThread();
                        n.controller.recordCredentials(aliases[i], certChain);
                    }
                } catch(Exception e) {e.printStackTrace();}
            }
        }
    }
    
    public Negotiation oneNegThread() throws Exception
    {
        Negotiation n;
        if(nthread == null)
        {
            if(!connectionMap.isEmpty())
                n = (Negotiation) (connectionMap.get(connectionMap.keys().nextElement()));
            else
                n = new Negotiation(this);
            nthread = n;
        }
        else
            n = nthread;
        return n;
    }
    
    public static boolean currentlyNegotiatingWith(SphereID sid)
    {
        if(currentNegotiations.contains(sid))
            return true;
        else
            return false;
    }
    
    public static void setNegotiationIntent(SphereID sid)
    {
        if(!currentlyNegotiatingWith(sid))
            currentNegotiations.addElement(sid);
    }
    
	public static void unsetNegotiationIntent(SphereID sid) {
		   if(currentlyNegotiatingWith(sid))
           {
	            currentNegotiations.removeElement(sid);
                //connectionMap.remove(sid.toString());
           }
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
                        if(eventQueue.peek() == null)
                            eventQueue.wait();
                    }
                } catch (InterruptedException e) {} 
                continue; 
            } else
            {
            	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(evt, this);
                try{
                if(evt.getType().val == EventType.POLICY)
                {
                    SphereID eprod = evt.eventproducer;
                    String eprodvmid = eprod.getSphereVMID();
                    if(evt.getSubTypeVal() == EventSubType.START && eprod.equals(localSphereManager.sid))
                    {
                        if(!browserRunning)
                        {
                            try{
                                Negotiation n = oneNegThread();
                                Vector plist = n.controller.pEngine.getPolicyList("");
                                (new Thread(new PolicyBrowser(plist),"PolicyBrowser")).start();
                                browserRunning = true;
                            } catch(Exception e) {e.printStackTrace();}
                        }
                        continue;
                    }
                    if(evt.getSubTypeVal() == EventSubType.STOP && eprodvmid.equals(vmid))
                    {
                        browserRunning = false;
                        continue;
                    }
                    if(evt.getSubTypeVal() == EventSubType.QUERY && eprodvmid.equals(vmid))
                    {
                        Object att = evt.getAttachment();
                        if(att instanceof String)
                        {
                            /*PolicyEngine peng;
                            if(!connectionMap.isEmpty())
                                peng = ((Negotiation) (connectionMap.get(connectionMap.keys().nextElement()))).controller.pEngine;
                            else
                                peng = new PolicyEngine("");*/
                            Negotiation n = oneNegThread();
                            String query = att.toString();
                            QueryResult qr;
                            long qtime = System.currentTimeMillis();
                            if(n.controller.pEngine.getKB().equals(""))
                                qr = n.controller.pEngine.queryResult(SpherePrefs.getProperty("DefaultPolicyDatabase"),query);
                            else
                                qr = n.controller.pEngine.queryResult("",query);
                            if(qr.count < 0)
                                System.out.println("FALSE");
                            else if(qr.count == 0)
                                System.out.println("TRUE");
                            else
                                System.out.println("TRUE: " + qr.count + " solutions.\n" + qr);
                            System.out.println("----------------------");
                            System.out.println((System.currentTimeMillis()-qtime) + " milliseconds");
                            System.out.println("----------------------\n");
                            // Send a PolicyEvent back to the requestor
                        }
                        else if(att instanceof Vector)
                        {
                            // A generic question: can this event be sent to the stated recipient?
                            // If not, is there a replacement to be sent?
                            Vector atv = (Vector) att;
                            SphereID id = (SphereID) atv.elementAt(0);
                            Event evatt = (Event) atv.elementAt(1);

                            if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
                            		null,		// protocolID
                            		evatt,		// analyzerEventInterface
                            		null, 		// unknown sender
                            		this, 		// receiver
                            		evt			// conditionEvent
                            		);
                            
                            (new EventPolicyMediator(id,evatt,this)).start();
                        }
                        continue;
                    }
                    if(evt.getSubTypeVal() == EventSubType.REQUEST && eprodvmid.equals(vmid))
                    {
                        Negotiation n = oneNegThread();               
                        
                        /*if(!connectionMap.isEmpty())
                            n = (Negotiation) (connectionMap.get(connectionMap.keys().nextElement()));
                        else
                            n = new Negotiation(this);*/
                        Object ratt = evt.getAttachment();
                        Vector plist;
                        if(ratt == null)
                            plist = n.controller.pEngine.getPolicyList("");
                        else
                            plist = n.controller.pEngine.getPolicyList(ratt.toString());
                        PolicyEvent presp = new PolicyEvent(new EventSubType(EventSubType.RESPONSE));
                        presp.setAttachment(plist);
                        sendMyEvent(presp);
                        continue;
                    }
                    if(evt.getSubTypeVal() == EventSubType.RESPONSE)
                        continue;
                    if(evt.getSubTypeVal() == EventSubType.UPDATE && eprodvmid.equals(vmid))
                    {
                        Vector ulist = (Vector)((PolicyEvent)evt).getAttachment();
                        Vector add = (Vector) ulist.elementAt(0);
                        Vector rem = (Vector) ulist.elementAt(1);
                        Vector tadd = new Vector(0,1);
                        if(ulist.size() > 2)
                            tadd = (Vector) ulist.elementAt(2);
                        Negotiation n = oneNegThread();
                        /*if(!connectionMap.isEmpty())
                            n = (Negotiation) (connectionMap.get(connectionMap.keys().nextElement()));
                        else
                            n = new Negotiation(this);*/
                        for(int i=0;i<rem.size();i++)
                            n.controller.pEngine.removeStatement(rem.elementAt(i).toString());
                        for(int i=0;i<add.size();i++)
                            n.controller.pEngine.addStatement(add.elementAt(i).toString());
                        for(int i=0;i<tadd.size();i++)
                        {
                            Vector tv = (Vector) tadd.elementAt(i);
                            String tsid = tv.elementAt(0).toString();
                            String tant = tv.elementAt(1).toString();
                            String tcon = tv.elementAt(2).toString();
                            n.controller.pEngine.addTemporaryPredicate(tsid,tant,tcon);
                        }
                        continue;
                    }
                    if(evt.getSubTypeVal() == EventSubType.REGISTER)
                    {
                        Object atch = evt.getAttachment();
                        if(atch instanceof Voucher)
                        {
                            Voucher v = (Voucher) atch;
                            String vname = VoucherManager.generateName(v);
                            if(Debug.on)
                                Debug.println(ModuleName,Debug.MOREINFO,"Storing voucher " + vname + " received from sphere " +
                                        evt.eventproducer);
                            oneNegThread().controller.recordCredentials(vname,v);
                            VoucherManager.storeVoucher(vname,v,true);
                            VoucherManager.updateIndex(vname,v);
                        }
                        else if(atch instanceof Vector)
                        {
                            Vector v = (Vector) atch;
                            String vname = v.elementAt(0).toString();
                            Voucher vo = (Voucher) v.elementAt(1);
                            oneNegThread().controller.recordCredentials(vname,vo);
                        }
                        continue;
                    }
                    if(evt.getSubTypeVal() == EventSubType.UNREGISTER)
                    {
                        Object atch = evt.getAttachment();
                        if(atch instanceof Vector)
                        {
                            Vector v = (Vector) atch;
                            String vname = v.elementAt(0).toString();
                            Voucher vo = (Voucher) v.elementAt(1);
                            oneNegThread().controller.expungeCredentials(vname,vo);
                        }
                        continue;
                    }
                    long time = System.currentTimeMillis();
                    
                    if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
                    		null,			// protocolID
                    		evt, 			// analyzerEventInterface 
                    		null,			// sender
                    		this, 			// receiver
                    		null			// conditionEvent
                    		);
                    
                    //if(Debug.on)
                    //    Debug.println("PolicyManager: IDLE (Transit) Time = " + (time-currTime));
                    if(timeLogProcess > 0)
                    {
                        long ttime = time - currTime;
                        timeLogString = timeLogString + "T:" + (time-currTime) + "\n";
                        timeLogTransit = timeLogTransit + (time-currTime);
                        Negotiation neg = null;
                    	synchronized(connectionMap)		// added by NAM NGUYEN to fix bug
                    	{
                    		neg = connectionMap.get(evt.eventproducer.toString());
                    	}
                        PolicyEvent petime = new PolicyEvent();
                        petime.setAttachment("T:" + ttime);
                        if (
                        		// (neg!=null) &&				// added by NAM NGUYEN to fix bug 
                        		(neg.ngui != null)){
                        	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
                        			null,			// protocolID
                        			petime, 		// analyzerEventInterface
                        			this, 			// sender
                        			neg.ngui, 		// receiver
                        			evt, 			// conditionEvent
                        			null			// extraParameter
                        			);
                            neg.ngui.queueEvent(petime);
                        }
                    }
                    

                    if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
                    		null,			// protocolID
                    		evt, 			// analyzerEventInterface 
                    		null,			// sender
                    		this, 			// receiver
                    		null			// conditionEvent
                    		);
                    
                    
                    currTime = time;
                    PolicyEvent pevt = (PolicyEvent)evt;
                    //DEBUG -- START
                    if(pevt.coreMessage().getType() == NegotiationMessageType.TERMINATE
                    		|| pevt.coreMessage().getType() == NegotiationMessageType.TEST_TERMINATE)
                    {
                        String negLog = SpherePrefs.getProperty("NegotiationLogFile");
                        if(negLog != null)
                        {
                            FileWriter fw = new FileWriter(negLog);
                            timeLogString = timeLogString + "TotalT: " + timeLogTransit + "\n";
                            timeLogString = timeLogString + "TotalP: " + timeLogProcess;
                            fw.write(timeLogString);
                            fw.close();
                            
                            // Summary of waiting and processing times appended to a file below
                            FileWriter ftr = new FileWriter("Wait_" + negLog, true);
                            ftr.append(timeLogTransit + "\n");
                            ftr.close();
                            FileWriter fpr = new FileWriter("Proc_" + negLog, true);
                            fpr.append(timeLogProcess + "\n");
                            fpr.close();
                            Negotiation nlog = connectionMap.get(evt.eventproducer.toString());
                            if(nlog != null)
                            {
                                nlog.timeLogProcess = timeLogProcess;
                                nlog.timeLogTransit = timeLogTransit;
                            }
                            timeLogProcess = 0;
                            timeLogTransit = 0;
                        }
                    }
                    //DEBUG -- END
                    

                    if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
                    		null,			// protocolID
                    		evt, 			// analyzerEventInterface 
                    		null,			// sender
                    		this, 			// receiver
                    		null			// conditionEvent
                    		);
                    
                    
                    NegotiationMessage nme = pevt.coreMessage();
                    
                    
                    /*StringTokenizer st = new StringTokenizer(pevt.eventproducer.toString(),":");
                    String esrc = st.nextToken();*/
                    String esrc = pevt.eventproducer.toString();
                    if(nme != null)
                    {	// Drop event if internal and external source names don't match.
                        
                    	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
                        		null,			// protocolID
                        		nme, 			// analyzerEventInterface
                        		null, 			// sender
                        		this, 			// receiver
                        		pevt			// conditionEvent
                        		);
	                    String nmsrc = nme.getSrc();
                        String cesrc = "'" + esrc + "'";
	                    if(!cesrc.equals(nmsrc))
	                    {
	                        if(Debug.on)
	                            Debug.println(ModuleName, Debug.MOREINFO, "Source IDs unmatched. Dropping event: " + cesrc + " ; "+nmsrc);
	                        if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventIgnored(
	                        		null,		// protocolID
	                        		nme, 		// analyzerEventInterface
	                        		this		// receiver
	                        		);
	                        continue;
	                    }
                    }
                    //if(esrc.equals(Sphere.getSpherename()) && nme != null)
                    if(esrc.equals(localSphereManager.sid.toString()) && nme != null)
                    {	// event generated by one of my own threads.
                        if(Debug.on)
                            Debug.println(ModuleName, Debug.MOREINFO, "Event generated by me. Dropping event");
                        if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventIgnored(
                        		null,		// protocolID
                        		nme, 		// analyzerEventInterface
                        		this		// receiver
                        		);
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
                        /* Check timestamp, and make sure that it matches exactly with
                         * the timestamp on the current negotiation thread
                         */
                        if(n != null && n.isAlive())
                        {
                            if(n.startTime() > nme.timestamp){
                                if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventIgnored(
                                		null,		// protocolID
                                		nme, 		// analyzerEventInterface
                                		this		// receiver
                                		);                            	
                                continue;   // Old negotiation message. Drop it!
                            }
                            if(n.startTime() < nme.timestamp)
                            {   // Terminate current negotiation, forcing a new one to start
                                NegotiationMessage tnm = new NegotiationMessage(nme.getSrc(),nme.getDst(),
                                        NegotiationMessageType.TERMINATE);
                                tnm.timestamp = n.startTime();
                                
                                if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
                                		(String) null,		// protocolID
                                		tnm, 				// analyzerEventInterface
                                		this,				// sender
                                		n					// receiver
                                		);
                                
                                n.handleMessage(tnm);
                                while(n.isAlive())
                                {
                                    try{
                                        Thread.sleep(1000);
                                    } catch(InterruptedException ie) {ie.printStackTrace();}
                                }
                            }
                        }
                        if(n != null && !n.isAlive())
                        {
                        	synchronized(connectionMap)		// added by NAM NGUYEN to fix bug
                        	{
                        		connectionMap.remove(esrc);
                        	}
                            /*if(currentlyNegotiatingWith(pevt.eventproducer))
                                currentNegotiations.removeElement(pevt.eventproducer);*/
                            n = null;
                        }
                        Object atch = pevt.getAttachment();
                        if(!(pevt.eventproducer.equals(pevt.sourcesphere))
                                && pevt.sourcesphere.equals(localSphereManager.sid))
                            localTriggerEvent.put(pevt.eventproducer.toString(),pevt);
                        if(n == null)
                        {
                            //if(esrc.equals(Sphere.getSpherename()) && nme == null)
                            if(esrc.equals(localSphereManager.sid.toString()) && nme == null)
                            {	// Trigger event sent by our own Sphere Manager
                                // Assume that the attachment in the event is the ID of the negotiator
                                SphereID neg = (SphereID) atch;
                                n = new Negotiation(this, neg.toString(), true);
                            	synchronized(connectionMap)		// added by NAM NGUYEN to fix bug
                            	{
                            		connectionMap.put(neg.toString(),n);
                            	}
                                /*if(!currentlyNegotiatingWith(pevt.eventproducer))
                                    currentNegotiations.addElement(pevt.eventproducer);*/
                                n.start();
                            }
                            else
                            {   /* The attachment could be a handle to the ISISession, if the negotiation
                                 * is part of a Join. Otherwise, it is likely a re-negotiation scenario,
                                 * and the attachment will be a NegotiationMessage.
                                 */
                                if(atch != null)
                                    n = new Negotiation(this, nme, atch);
                                else
                                    n = new Negotiation(this, nme);
                            	synchronized(connectionMap)		// added by NAM NGUYEN to fix bug
                            	{
                            		connectionMap.put(esrc,n);
                            	}
                                /*if(!currentlyNegotiatingWith(pevt.eventproducer))
                                    currentNegotiations.addElement(pevt.eventproducer);*/
	                            n.start();
                            }
                        }
                        else
                        {
                            /*if(!currentlyNegotiatingWith(pevt.eventproducer))
                                currentNegotiations.addElement(pevt.eventproducer);*/
                            if(n.isi == null)
                                if(atch != null)
                                    n.isi = (ISISession) atch;
                            if(nme != null)
                            {
                            	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
                            			(String) null,				// protocolID
                            			nme, 						// analyzerEventInterface
                            			this, 						// sender
                            			n							// receiver
                            			);
                                n.handleMessage(nme);
                                if(n.ngui != null){
                                	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
                                			(String) null,				// protocolID
                                			pevt, 						// analyzerEventInterface
                                			this, 						// sender
                                			n.ngui						// receiver
                                			);
                                    n.ngui.queueEvent(pevt);
                                }
                            }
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
                        if(connectionMap.get(cje.eventproducer) == null)
                        {
                            //Negotiation n = new Negotiation(this, cje.eventproducer.toString(), false); // Handle the constructor
                            Negotiation n = oneNegThread();
                            /*if(!currentlyNegotiatingWith(cje.eventproducer))
                                currentNegotiations.addElement(cje.eventproducer);*/
                            //connectionMap.put(cje.eventproducer.toString(),n);
                            // Assert candidacy in the database through that thread
                            n.controller.assertCandidacy("'" + cje.eventproducer.toString() + "'");
                            String sid = cje.eventproducer.toString();
                            String netname = cje.eventproducer.getIP().getHostAddress();
                            n.controller.pEngine.addStatement("ipAddress('" + sid + "','" + netname + "')");
                            //n.start();
                        }
                    }
                    else if(att != null && cevt.getSubType().val == EventSubType.OUT)
                    {
                        SphereHandle sh = (SphereHandle) att;
                        String sid = sh.getSphereid().toString();
                        String netname = sh.getSphereid().getIP().getHostAddress();
                        Negotiation n = oneNegThread();
                        n.controller.pEngine.addStatement("ipAddress('" + sid + "','" + netname + "')");
                    }
                }
                else if(evt instanceof StateEvent)
                {
                    StateEvent seresp = (StateEvent) evt;
                    if(seresp.getSubTypeVal() == EventSubType.REQUEST)
                    {
                        //Later on, we will see how PolicyManager can mediate state requests too.
                        Negotiation n = oneNegThread();
                        /*if(!connectionMap.isEmpty())
                            n = (Negotiation) (connectionMap.get(connectionMap.keys().nextElement()));
                        else
                            n = new Negotiation(this);*/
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
                    else if(seresp.getSubTypeVal() == EventSubType.UPDATE)
                    {
                        Negotiation n = oneNegThread();
                        Object opair = seresp.getAttachment();
                        if(opair instanceof String[])
                        {
                            String[] pair = (String[]) opair;
                            if(pair[0].equals("PlayerName"))
                                n.controller.pEngine.addStatement("player('" + seresp.sourcesphere + "','" + pair[1] + "')");
                        }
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
                        Negotiation n = oneNegThread();
                        n.controller.updateLocation(loc);
                        /*Collection<Negotiation> negs = connectionMap.values();
                        if(negs.isEmpty())
                            (new Negotiation(this)).controller.updateLocation(loc);
                        else
                            negs.iterator().next().controller.updateLocation(loc);*/
                        locationKnown = true;
                    }
                    if(le.getSubTypeVal() == EventSubType.REFRESH)
                    {
                        if(!locationKnown)
                        {
                            String[] loc = (String[])(le.getAttachment());
                            if(Debug.on)
                                Debug.println(ModuleName, Debug.MOREINFO, "New Location is " + loc[0] + " in the " + loc[1] + " network");
                            Negotiation n = oneNegThread();
                            n.controller.updateLocation(loc);
                            /*Collection<Negotiation> negs = connectionMap.values();
                            if(negs.isEmpty())
                                (new Negotiation(this)).controller.updateLocation(loc);
                            else
                                negs.iterator().next().controller.updateLocation(loc);*/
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
                    else if(me.getSubTypeVal() == EventSubType.REGISTER)
                    {
                        long renegStartTime = System.currentTimeMillis();
                        String msid = ((SphereHandle) me.getAttachment()).getSphereid().toString();
                        Negotiation n = oneNegThread();
                        Vector renegs = n.controller.needToRenegotiate("'" + msid + "'");
                        long intTime = System.currentTimeMillis();
                        long renegComputeTime = intTime - renegStartTime;
                        int numRenegs = renegs.size();
                        for(int i=0;i<numRenegs;i++)
                        {
                            Vector v = (Vector) renegs.elementAt(i);
                            String sid = (v.remove(0)).toString();
                            String lsid = "'" + localSphereManager.sid.toString() + "'";
                            NegotiationMessage nmesg = new NegotiationMessage(sid, lsid ,NegotiationMessageType.REQUEST);
                            nmesg.sidType = Constants.SPHERE;
                            nmesg.didType = Constants.SPHERE;
                            nmesg = n.controller.fillRenegRequest(nmesg,v);
                            // Create a Negotiation thread and feed the trigger message
                            String ssid = n.controller.removeApostrophes(sid);
                            NegotiationMessage renegMesg = renegStartMsg.get(ssid);
                            synchronized(connectionMap)
                            {
                                if(currentlyNegotiatingWith(new SphereID(ssid,true)))
                                {
                                    while(renegMesg != null)
                                    {
                                        renegMesg = renegStartMsg.get(ssid);
                                        try{
                                            Thread.sleep(1000);
                                        } catch(InterruptedException ie) {ie.printStackTrace();}
                                    }
                                    renegStartMsg.put(ssid,nmesg);
                                }
                                else
                                {
                                    if(renegMesg != null)
                                        nmesg = renegMesg.append(nmesg);
                                    renegStartMsg.put(ssid,nmesg);
                                    n = new Negotiation(this, nmesg);
                                    connectionMap.put(n.controller.removeApostrophes(sid),n);
                                    if(Debug.on)
                                        Debug.println(ModuleName, Debug.INFO, "Starting renegotiation with " + sid);
                                    n.start();
                                }
                            }
                        }
                        /*long renegTime = System.currentTimeMillis() - intTime;
                        FileWriter fw = new FileWriter("RenegOverhead",true);
                        fw.append(numRenegs + " " + renegComputeTime + " " + renegTime + "\n");
                        fw.close();
                        if(numRenegs == 5) (new java.io.File("renegsem")).createNewFile();*/
                    }
                }
                else if(evt instanceof MembershipQueryResponse)
                {
                    MembershipQueryResponse mqresp = (MembershipQueryResponse) evt;
                    Helper.stateMap.put("relations",mqresp);
                    Helper.relSemaphore = false;
                }
                else if(evt instanceof DirectedEvent)
                {
                    DirectedEvent de = (DirectedEvent) evt;
                    if(de.destination().equals(localSphereManager.sid))
                    {
                        Event exevt = (de).extractEvent();
                        queueEvent(exevt);
                        if(exevt.getTypeVal() == EventType.POLICY)
                        {
                            Negotiation n = connectionMap.get(exevt.eventproducer);
                            if(n.ngui != null)
                                n.ngui.queueEvent(evt);
                        }
                    }
                }
                else if(evt instanceof JoinEvent)
                {
                    JoinEvent je = (JoinEvent) evt;
                    if(je.getSubTypeVal() == EventSubType.FAILURE || je.getSubTypeVal() == EventSubType.ERROR)
                    {
                        /*String neg = je.eventproducer.toString();
                        Negotiation n = (Negotiation) connectionMap.remove(neg);
                        n.controller.updateRelationship("'" + neg + "'",-1,1);*/
                        updateRelation(je.eventproducer,-1,1);
                    }
                }
                }catch(Exception e){e.printStackTrace();}
            }
        }
    }
    
    void changeSphereNegotiationProperties(boolean on)
    {
    	if(on)
    	{
	        try{
	            System.setProperty("java.net.preferIPv6Addresses","true");
	            NetworkInterface nif = NetworkInterface.getByName(localSphereManager.sphereif);
	            Enumeration<InetAddress> enif = nif.getInetAddresses();
	            String snif = "";
	            while(enif.hasMoreElements())
	            {
	                InetAddress ia = enif.nextElement();
	                if(ia instanceof java.net.Inet4Address)
	                {
	                    snif = ia.toString();
	                    break;
	                }
	            }
	            if(snif.equals(""))
	                throw new NullPointerException("");
	            StringTokenizer stnif = new StringTokenizer(snif,"/");
	            SpherePrefs.setProperty("ParentSpheres",stnif.nextToken() + ":1066");
	            //SpherePrefs.setProperty("ParentSpheres","131.179.192.182:1066");
	        } catch(SocketException se) {
	            SpherePrefs.setProperty("ParentSpheres","localhost:1066");
	        } catch(NullPointerException npe) {
	            SpherePrefs.setProperty("ParentSpheres","localhost:1066");
	        }
	        SpherePrefs.setProperty("PolicyTestRequests","test_req.pl");
    	}
    	else
    	{
            SpherePrefs.setProperty("ParentSpheres","");
            SpherePrefs.setProperty("PolicyTestRequests","");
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
        Negotiation n = connectionMap.get(dest);
        /* Check timestamp, and make sure that it matches exactly with
         * the timestamp on the current negotiation thread
         */
        if(n != null && n.isAlive())
        {
            // Terminate current negotiation, forcing a new one to start
            NegotiationMessage tnm = new NegotiationMessage("'" + dest + "'",localSphereManager.sid.toString(),
                    NegotiationMessageType.TERMINATE);
            tnm.timestamp = n.startTime();
            if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
            		null,				// protocolID
            		tnm, 				// analyzerEventInterface
            		this, 				// sender
            		n, 					// receiver
            		je, 				// conditionEvent
            		new AnalyzerEventParameter(ParameterName.SphereID, destID)	// extraParameter
            		);
            n.handleMessage(tnm);
            while(n.isAlive())
            {
                try{
                    Thread.sleep(1000);
                } catch(InterruptedException ie) {ie.printStackTrace();}
            }

        	synchronized(connectionMap)		// added by NAM NGUYEN to fix bug
        	{
        		connectionMap.remove(dest);        		
        		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectUnassociated(
        				null,			// protocolID
        				this, 			// sourceObject
        				dest, 			// destObject
        				je, 			// conditionEvent
        				new AnalyzerEventParameter(ParameterName.Negotiation, n)	// extraParameter
        				);
        	}
        }
        n = new Negotiation(this, dest, false);

    	synchronized(connectionMap)		// added by NAM NGUYEN to fix bug
    	{
    		connectionMap.put(dest,n);                          // Add a negotiation thread plus index entry
    		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectAssociated(
    				null,			// protocolID
    				this, 			// sourceObject
    				dest, 			// destObject
    				je, 			// conditionEvent
    				new AnalyzerEventParameter(ParameterName.Negotiation, n)	// extraParameter
    				);
    	}
    	
        n.controller.assertCandidacyIn("'" + dest + "'");   // I am a candidate in sphere 'dest'
        n.controller.addMemberRequestToFile();              // Add a membership request to the database if not already present

        currTime = System.currentTimeMillis();              // Mark processing start time
        NegotiationMessage nm = n.startNegotiation();
        if(Debug.on)
            Debug.println(ModuleName,Debug.MOREINFO,"Sending Negotiation Message to " + dest);
        String negMesgLog = SpherePrefs.getProperty("NegotiationMessagesLogFile");
        if(negMesgLog != null && n.fw == null)
        {
            n.fw = new FileWriter(negMesgLog);
            n.fw.write("Sending Negotiation Message to " + dest + "\n");
        }
        if(n.ngui != null)
            n.ngui.queueEvent(new PolicyEvent(nm));
        long time = System.currentTimeMillis();             // Mark processing end time
        long ptime = time - currTime;
        timeLogString = timeLogString + "P:" + (time-currTime) + "\n";
        timeLogProcess = timeLogProcess + (time-currTime);
        currTime = time;
        
        n.start();
        PolicyEvent petime = new PolicyEvent();
        petime.setAttachment("P:" + ptime);
        if(n.ngui != null)
            n.ngui.queueEvent(petime);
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
        Negotiation n = connectionMap.get(destID.toString());
        if(n == null)
        {
            try{
                n = oneNegThread();
            } catch(Exception e) {e.printStackTrace();}
            if(Debug.on)
                Debug.println(ModuleName, Debug.WARNING, "Updating relationship status for '" + destID +
                        "' that is not a current negotiator");
        }
        if(status == 0)
            n.controller.updateRelationship("'" + destID.toString() + "'", relationType, 0);
        if(status == 1)
        {
            n.controller.updateRelationship("'" + destID.toString() + "'", relationType, 1);
			if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Removing " + destID.toString() + " from connectionMap");

        	synchronized(connectionMap)		// added by NAM NGUYEN to fix bug
        	{
        		connectionMap.remove(destID.toString());
        	}
            /*if(currentlyNegotiatingWith(destID))
                currentNegotiations.removeElement(destID);*/
        }

        if(Debug.on)
            Debug.println(ModuleName, Debug.INFO, "Observed Relationship change");
    }
    
    // Get rid of the relationship with the given sphere
    public static void clearRelation(SphereID destID)
    {
        Negotiation n = connectionMap.get(destID.toString());
        if(n == null)
        {
            try{
                if(nthread == null)
                    return;
                n = nthread;
                n.controller.updateRelationship("'" + destID.toString() + "'", -1, 1);
                if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Removing " + destID.toString() + " from connectionMap");
            } catch(Exception e) {e.printStackTrace();}
            if(Debug.on)
                Debug.println(ModuleName, Debug.WARNING, "Updating relationship status for '" + destID +
                        "' that is not a current negotiator");
        }
    }
    
    public void sendEvent(Negotiation caller, Event evt)
    throws Exception
    {
    	
    	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
    			null,		// protocolID
    			evt,		// panoplyEvent
    			caller, 	// sender
    			this, 		// receiver
    			null		// unknown conditionEvent
    			);
    	
        if(evt instanceof PolicyEvent)
        {
            long time = System.currentTimeMillis();
            //if(Debug.on)
            //    Debug.println("PolicyManager: PROCESS Time = " + (time-currTime));
            long ptime = time - currTime;
            timeLogString = timeLogString + "P:" + (time-currTime) + "\n";
            timeLogProcess = timeLogProcess + (time-currTime);
            currTime = time;
            PolicyEvent pevt = (PolicyEvent)evt;
            String dest = pevt.coreMessage().getDst();
            dest = oneNegThread().controller.removeApostrophes(dest);
            boolean rel = caller.controller.isRelation(pevt.coreMessage().getDst());
            boolean rmrel = localSphereManager.relationmanager.isRelation(new SphereID(dest,true));
			if(rel && !rmrel)
            {
                oneNegThread().controller.updateRelationship(pevt.coreMessage().getDst(),-1,1);
                rel = caller.controller.isRelation(pevt.coreMessage().getDst());
                if(rel)
                    if(Debug.on) Debug.println(ModuleName,Debug.WARNING,
                        "Unable to purge relation " + pevt.coreMessage().getDst() + " from the policy database");
            }
            rel = rmrel;
            // LOG Negotiation transcript -- START
            if(pevt.coreMessage().getType() == NegotiationMessageType.TERMINATE
            		|| pevt.coreMessage().getType() == NegotiationMessageType.TEST_TERMINATE)
            {
                String negLog = SpherePrefs.getProperty("NegotiationLogFile");
                if(negLog != null)
                {
                    FileWriter fw = new FileWriter(negLog);
                    timeLogString = timeLogString + "TotalT: " + timeLogTransit + "\n";
                    timeLogString = timeLogString + "TotalP: " + timeLogProcess;
                    fw.write(timeLogString);
                    fw.close();
                    
                    // Summary of waiting and processing times appended to a file below
                    FileWriter ftr = new FileWriter("Wait_" + negLog, true);
                    ftr.append(timeLogTransit + "\n");
                    ftr.close();
                    FileWriter fpr = new FileWriter("Proc_" + negLog, true);
                    fpr.append(timeLogProcess + "\n");
                    fpr.close();
                    Negotiation nlog = connectionMap.get(dest);
                    if(nlog != null)
                    {
                        nlog.timeLogProcess = timeLogProcess;
                        nlog.timeLogTransit = timeLogTransit;
                    }
                    timeLogProcess = 0;
                    timeLogTransit = 0;
                }
                String negTest = SpherePrefs.getProperty("NegotiationTesting");
                if(negTest != null && negTest.equals("on"))
                {
                    try{Thread.sleep(4);} catch(InterruptedException ie) {ie.printStackTrace();}
                    Negotiation nlog = connectionMap.get(dest);
                    File mark = new File(nlog.controller.localPolicy);
                    String dirname = mark.getParent();
                    String resultFile = dirname + "/dpr_results_";
                    if(nlog.startedNegotiation)
                        resultFile = resultFile + localSphereManager.sid.getReadablename();
                    else
                        resultFile = resultFile + (new SphereID(nlog.negotiator,true)).getReadablename() + "_opp";
                    try{
                        FileWriter fw = new FileWriter(resultFile,true);
                        fw.append(nlog.numSteps + " " + nlog.controller.fullPolTreeDepth + " " + nlog.controller.numPolTreeNodesExamined + " " +
                                nlog.controller.numAlts + " " +  nlog.controller.numAltsExmd + " " + nlog.controller.numAltsExmdValid + " " +
                                nlog.controller.validAltsCounter + " " + nlog.controller.numIntReq + " " + nlog.controller.numIntReqSat + " " +
                                nlog.timeLogProcess + " " + nlog.timeLogTransit + "\n");
                        fw.close();
                    } catch(IOException ioe) {ioe.printStackTrace();}
                    nlog.controller.reset();
                    nlog.negTree = null;
                    nlog.numSteps = 0;
                    nlog.timeLogProcess = 0;
                    nlog.timeLogTransit = 0;
		        	if(!requests.isEmpty())
		        	{
	        			String req = requests.remove(0);
	        			if(req.startsWith("=="))
	        			{
	        				req = requests.remove(0);
	        				if(nlog.startedNegotiation)
	        				{
	        					nlog.startedNegotiation = false;
	        					changeSphereNegotiationProperties(false);
	        				}
	        				else
	        				{
	        					nlog.startedNegotiation = true;
	        					changeSphereNegotiationProperties(true);
	        				}
	        			}
	        			NegotiationMessage msend = pevt.coreMessage();
		        		if(nlog.startedNegotiation)
		        		{
		        			FileWriter fw = new FileWriter("test_req.pl",false);
		        			fw.write(req);
		        			fw.close();
		        			nlog.controller.addMemberRequestToFile();
		        			currTime = System.currentTimeMillis();
		        			nlog.prepareForNegotiation();
		        			msend = nlog.startNegotiation();
		        	        long ntime = System.currentTimeMillis();	// Mark processing end time
		        	        timeLogString = timeLogString + "P:" + (ntime-currTime) + "\n";
		        	        timeLogProcess = timeLogProcess + (ntime-currTime);
		        	        currTime = ntime;
		        			msend.setType(NegotiationMessageType.TEST_TERMINATE);
		        		}
		        		else
		        			msend.setType(NegotiationMessageType.TEST_TERMINATE);
		        		pevt.core = msend;
		        		evt = pevt;
		        	}
                }
            }
            // LOG Negotiation transcript -- END
            PolicyEvent ltevt = localTriggerEvent.get(dest);
            if(ltevt != null)
            {
                NegotiationMessage trignm = ltevt.coreMessage();
                NegotiationMessage outnm = pevt.coreMessage();
                if(trignm.getType() == NegotiationMessageType.REQUEST
                        && (outnm.getType() == NegotiationMessageType.OFFER && outnm.getSubType() != NegotiationMessageType.REJECT))
                {
                    int[] reqs = trignm.entryIDs();
                    NegotiationMessage stored = new NegotiationMessage(outnm.getSrc(),outnm.getDst(),NegotiationMessageType.OFFER);
                    stored.timestamp = outnm.timestamp;
                    if(localTriggerEventResponse.containsKey(dest))
                        stored = localTriggerEventResponse.get(dest).coreMessage();
                    NegotiationMessage send = new NegotiationMessage(outnm.getSrc(),outnm.getDst(),NegotiationMessageType.OFFER);
                    send.timestamp = outnm.timestamp;
                    int[] offs = outnm.entryIDs();
                    for(int i=0;i<outnm.numberOfEntries();i++)
                    {
                        boolean match = false;
                        for(int j=0;j<trignm.numberOfEntries();j++)
                        {
                            if(reqs[j] == offs[i])
                            {
                                match = true;
                                break;
                            }
                        }
                        if(match)
                        {
                            if(stored.getEntry(offs[i]) == null)
                                stored.addEntry(outnm.getEntry(offs[i]),offs[i]);
                            else
                                stored.setEntry(outnm.getEntry(offs[i]),offs[i]);
                        }
                        else
                            send.addEntry(outnm.getEntry(offs[i]),offs[i]);
                    }
                    PolicyEvent newp = new PolicyEvent(stored);
                    localTriggerEventResponse.put(dest,newp);
                    if(stored.numberOfEntries() == trignm.numberOfEntries())
                    {   // We have made sure that entryID sets match; also this signals final offers
                        NegotiationMessage termnm = new NegotiationMessage(
                                outnm.getSrc(),outnm.getDst(),NegotiationMessageType.TERMINATE);
                        termnm.timestamp = outnm.timestamp;
                        evt = new PolicyEvent(termnm);
                        NegotiationMessage termnm1 = new NegotiationMessage(
                                outnm.getDst(),outnm.getSrc(),NegotiationMessageType.TERMINATE);
                        termnm1.timestamp = outnm.timestamp;
                        PolicyEvent lterm = new PolicyEvent(termnm1);
                        lterm.eventproducer = new SphereID(dest,true);
                        lterm.sourcesphere = new SphereID(dest,true);
                        queueEvent(lterm);
                    }
                    else
                        evt = new PolicyEvent(send);
                }
            }
            Negotiation neg = connectionMap.get(dest);
            PolicyEvent petime = new PolicyEvent();
            petime.setAttachment("P:" + ptime);
            if(neg.ngui != null)
                neg.ngui.queueEvent(petime);
            if(rel)
            {
                SphereID[] path = new SphereID[1];
                //StringTokenizer pst = new StringTokenizer(pevt.coreMessage().getDst(),":");
                //path[0] = new SphereID(pst.nextToken(),true);
                path[0] = new SphereID(dest,true);
                if(!(evt.attachment instanceof Serializable))
                    // Make sure that an ISISession object (non-serializable) is not sent
                    evt.attachment = null;
                NegotiationMessage nmesg = renegStartMsg.remove(dest);
                if(nmesg != null)
                    evt.setAttachment(nmesg);
                DirectedEvent devt = new DirectedEvent(evt,path);
                sendMyEvent(devt);
            }
            else {
                if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
                		null,				// protocolID
                		evt,				// analyzerEventInterface
                		this, 				// forwarder
                		localSphereManager,	// receiver
                		null				// unknown conditionEvent
                		);
                localSphereManager.sendNegotiationEvent(evt);
            }
        }
        else
            sendMyEvent(evt);
    }
    
    //EventReceiver interface 
    
    public void queueEvent(Event evt)
    {
		if (logEventQueued(evt)){
	        synchronized(eventQueue) {
	            eventQueue.offer(evt);
	            eventQueue.notifyAll();
	        }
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
        Object o = connectionMap.get(sphereid.toString());
        if(o == null)
        {
            if(Debug.on)
                Debug.println(ModuleName, Debug.INFO, "Possible connection failure");
            return;
        }
        Negotiation n = (Negotiation) o;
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