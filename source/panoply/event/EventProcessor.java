/**
pdate * EventProcessor
 * The EventProcessor handles event processing and dispatch for the sphere. 
 */
package panoply.event;

import java.util.*;
import java.util.concurrent.*;

import analyzer.*;
import analyzer.log.AnalyzerEventParameter;
import analyzer.object.AnalyzerObject;
import analyzer.object.DefaultStatelessAnalyzerObject;

import panoply.apps.analyzer.event.ParameterName;
import panoply.apps.analyzer.log.CodeID;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.sphere.SphereHandle;
import panoply.sphere.SphereManager;
import panoply.utils.debug.*;
			
public class EventProcessor extends DefaultStatelessAnalyzerObject implements Runnable, AnalyzerObject {
    SphereManager sm; //handle on the sphere manager 
    LinkedBlockingQueue eventQueue; //incoming event queue 
    int[] eventTypes = EventType.values(); //principal event types
    int numOfEventTypes = eventTypes.length; 
    Vector []primitiveEventReceivers = new Vector[numOfEventTypes]; //event receivers for principal types
    Vector<AnalyzerObject> []primitiveEventReceiversCausedEvent = new Vector[numOfEventTypes];	// NAM NGUYEN: logging
    Hashtable supplementalReceivers = new Hashtable(10); //application specific receivers
    Hashtable<Object, Vector<AnalyzerObject>> supplementalReceiversCausedEvent = new Hashtable(10);		// NAM NGUYEN: logging
    public Vector eventReceivers = new Vector(); //all event receivers
    Thread epthread;
    RegistrySweeper regsweeper;
    
	/**
	 * EventProcessor constructor. This does three things,:
	 * 	-initializes the event queue
	 *  -starts the registry sweeper.
	 *  -registers an event receiver to trigger the sweeper
	 * @param sm The local SphereManager
	 */
	public EventProcessor(SphereManager sm) {
        this.sm = sm; //save a handle to the SphereManager
        eventQueue = new LinkedBlockingQueue(); //thread safe queue
        for(int i = 0;i < numOfEventTypes; i++){
            primitiveEventReceivers[i] = new Vector(10); //initialize the receivers
            primitiveEventReceiversCausedEvent[i] = new Vector(10);
        }

        regsweeper = new RegistrySweeper(this);         //start the sweeper


        this.registerEventRecipient(new EventReceiver() {
            //this basic EventMatcher registers for events of type EVENT
            //and if they are REGISTER subevents, we register the attachment
            //which should be an EventReceiver
            
            int [] interestset = new int[] {EventType.EVENT};
            public void queueEvent(Event evt) {
        		logEventQueued(evt);		// logging trace for analyzer
                if(evt.subType.val == EventSubType.UPDATE) {
                    regsweeper.wake();
                }
            }
            
            public int[] getEventInterest() {
                return interestset;
            }
            
            public String[] getUserInterest() {
                return null;
            }
        }, null
        );         //register for event registrations
        epthread = new Thread(this,"EventProcessor"); //create and start our thread
		epthread.setPriority(Thread.MAX_PRIORITY);
        epthread.start();
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				this,		// createdObject
				sm,			// creatorObject
				sm			// unknown conditionEvent
				);
    }
    
    /**
     * queueEvent
     * 
     * Event are queued to the EventProcessors queue through this method.
     */
    public void queueEvent(Event event) {	
		synchronized(eventQueue) {
			// added by NAM
	    	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved (CodeID.P_EVENT_PROCESSOR_03, event, null, this, null);
            eventQueue.offer(event); //add the incoming event into the queue
            eventQueue.notifyAll(); //notify any waiting threads
        }
    }
    
	/**
	 * removeRecipient 
	 * 
	 * Unregisters a specified EventReceiver. It is removed from both the 
	 * primitive event receivers data structure and the supplemental receivers data structure.
	 * Finally, we remove it from the list of all event receivers.
	 * @param er
	 */
    public void removeRecipient(EventReceiver er) { //pointer based removal (uses exact object)
        if(Debug.on) Debug.print("EventProcessor",Debug.DETAIL, " removing event receiver " + er);
        //search primitive receivers
		synchronized(primitiveEventReceivers) { 
            for(int i = 0; i<numOfEventTypes; i++) {
					if(primitiveEventReceivers[i].contains(er)) {
						int idx = primitiveEventReceivers[i].indexOf(er);
                        primitiveEventReceivers[i].remove(idx);
                        primitiveEventReceiversCausedEvent[i].remove(idx);
                    }
            	}
        	}
		//search supplementalReceivers
        synchronized(supplementalReceivers) {
            // Collection supprecvrs = supplementalReceivers.values();
            // Iterator iter = supprecvrs.iterator();
        	Enumeration enuma = supplementalReceivers.keys();
            // while(iter.hasNext()) {
        	while (enuma.hasMoreElements()){
        		Object akey = enuma.nextElement();
        		Vector foo = (Vector) supplementalReceivers.get(akey);
                // Vector foo = (Vector) iter.next();
                while(foo.contains(er)) { 
                	int idx = foo.indexOf(er);
                    foo.remove(idx);
                    supplementalReceiversCausedEvent.get(akey).remove(idx);
                	if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectUnassociated(
                			CodeID.P_EVENT_PROCESSOR_ER_USER_TYPE_UNREG,	// protocolID 
                			akey,					// sourceObject
                			er, 					// destObject
                			null,					// conditionEvent
                			new AnalyzerEventParameter(ParameterName.EventProcessor, this)	// extra parameter
                			);
                }                
            }
        }
        synchronized(eventReceivers) {
            if(eventReceivers.contains(er)) eventReceivers.remove(er);
        }
    }
       
    
    public void registerEventRecipient(EventReceiver er, Event evt) {
        String[] supplemental = null;
        int [] interesttypes = null;
        Vector ver = null;
        boolean added = false;
		if(Debug.on) Debug.println("EventProcessor",Debug.DETAIL,"in registerEventRecipient");
        synchronized(eventQueue) {
        //if(er instanceof SphereAppChannel) 
			removeRecipient(er); //prevent duplication
            }
        
        // NAM NGUYEN
		if (PanoplyLogger.on){
			if (evt!=null)
				PanoplyLogger.logPanoplyEventProcessing(
						CodeID.P_EVENT_PROCESSOR_ER_REG,		// protocolID
						evt, 									// analyzerEventInterface
						null,									// sender, 
						this,									// processor
						null, 									// conditionEvent
						new AnalyzerEventParameter(ParameterName.EventReceiver, er)			// extraParameter
						);
		}
        
        interesttypes = er.getEventInterest();
        if(interesttypes != null) {
            int eventtype;
            for(int k = 0; k<interesttypes.length;k++) {
                eventtype = interesttypes[k];
				if(Debug.on) Debug.print("EventProcessor", Debug.DETAIL, "Registering for type: " + EventType.getName(eventtype));
                synchronized(primitiveEventReceivers) {
                    primitiveEventReceivers[eventtype].add(er);
                    primitiveEventReceiversCausedEvent[eventtype].add(evt);
                }
                added = true;
            }
        }
	        /*Recipient registered for userType events,
	         * hash userType key into hashtable with recipient data
	         */
        	synchronized(supplementalReceivers) {
        		supplemental = er.getUserInterest();
                //make sure there are valid userType keys
                if(supplemental != null) {
                    for(int i = 0; i<supplemental.length; i++)  { 
                    	if(Debug.on) Debug.print("EventProducer", Debug.DETAIL, "REGISTERING userType key: " + supplemental[i]);
                        //see if we've got an existing interest vector for this key 
                        if(supplementalReceivers.containsKey(supplemental[i])) {
                            //if so, grab it and update it
                            ver = (Vector) supplementalReceivers.get(supplemental[i]);
                            if(!ver.contains(er)) {
                            	if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectAssociated(
                            			CodeID.P_EVENT_PROCESSOR_ER_USER_TYPE_REG,	// protocolID 
                            			supplemental[i],		// sourceObject
                            			er, 					// destObject
                            			evt,					// conditionEvent
                            			new AnalyzerEventParameter(ParameterName.EventProcessor, this)	// extra parameter
                            			);
                                ver.add(er);
                                supplementalReceiversCausedEvent.get(supplemental[i]).add(evt);
                                added = true;
                            }
                        }
                        else { //didn't have one, create a new interest vector
                            ver = new Vector(10);
                            ver.add(er); //add the event recipient
                            Vector ver2 = new Vector(10);
                            ver2.add(evt);
                            added = true;
                            supplementalReceivers.put(supplemental[i],ver);
                            supplementalReceiversCausedEvent.put(supplemental[i], ver2);
                        	if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectAssociated(
                        			CodeID.P_EVENT_PROCESSOR_ER_USER_TYPE_REG,	// protocolID 
                        			supplemental[i],		// sourceObject
                        			er, 					// destObject
                        			evt,					// conditionEvent
                        			new AnalyzerEventParameter(ParameterName.EventProcessor, this)	// extra parameter
                        			);
                        }
                    }
                }
         }
         synchronized(eventReceivers) {
             if(added) eventReceivers.add(er);
         }
    }
    
    
    //return all application interest keys
    public String[] getAppInterest() {
        synchronized(supplementalReceivers) {
            Set keys = supplementalReceivers.keySet();
            String keystring[] = new String[keys.size()];
            int i = 0;
            Iterator keyiterator = keys.iterator();
            while(keyiterator.hasNext())
                keystring[i++] = (String) keyiterator.next();
            return keystring;
        }
    }
    
/** Generates the set of local event interest keys, not including those that are uniquely desired
 * by the specified SphereHandle.
 * @param sh
 * @return
 */
    public String[] extractSphereInterest(SphereHandle sh) {
        String keystring[];
        int i = 0;
        
        //pull out all the application keys
        synchronized (supplementalReceivers) {
            Set keys = supplementalReceivers.keySet();
            keystring = new String[keys.size()+EventType.VALUES]; //max size to hold all app 
                                                                  //keys and all primitive event types
            
            Iterator keyiterator = keys.iterator();
            while(keyiterator.hasNext()) {
                String k = (String) keyiterator.next();
                boolean hasdifferentkey = false;
                Vector receivers = (Vector) supplementalReceivers.get(k);
                Enumeration elements = receivers.elements();
                
                while(elements.hasMoreElements()) {
                    EventReceiver er = (EventReceiver) elements.nextElement();
                    if(!sh.equals(er)) hasdifferentkey = true;
                   // else {
                        //if(Debug.on) Debug.print(Debug.DETAIL,"EventProcessor: selectInverseSphereInterest found entry for selected SphereHandle, ignoring");
                    //}
                        }
                    if(hasdifferentkey) keystring[i++] = k;
            }
        }
        //pull out main interest keys that we propagate
        synchronized(primitiveEventReceivers) {
            int selectedPERs[] = new int[EventType.VALUES];
            for(int k = 0;k<EventType.VALUES;k++) {
                selectedPERs[k] = 0; //zero out array just to be safe
            }
            int perlen = primitiveEventReceivers.length;
            for(int j = 0; j<perlen; j++) {
                Vector per = primitiveEventReceivers[j];
                Enumeration perelems = per.elements();
                while(perelems.hasMoreElements()) {
                    if(selectedPERs[j]!=0) break;
                    EventReceiver er = (EventReceiver) perelems.nextElement();
                    if(!sh.equals(er)) {
                        //if(Debug.on) Debug.println("EventProcessor: selecting " + EventType.getName(j));
                        selectedPERs[j]=1;
                        break;
                    }
                }
            }
        for(int l = 0;l<selectedPERs.length;l++)
            if(selectedPERs[l]!=0) keystring[i++] = "event:" + EventType.getName(l);
        }
        String retarray[] = new String[i];
        System.arraycopy(keystring,0, retarray, 0, i);
        return retarray;
    }
    
    //main event handling loop
    //watches event queue, and when we have a waiting event, pulls it out of the queue
    //and dispatches it to the appropriate component or relation
    public void run() {
        Event event;
        Vector receivers;
        while(true) {
			//if(Debug.on) Debug.print("EventProcessor",Debug.INFO, "Polling queue.");
            synchronized(eventQueue) {
                event = (Event) eventQueue.poll();
            }
                if(event == null) {
                    synchronized(eventQueue) {
						try {
                            if(eventQueue.peek() == null)
                                eventQueue.wait();
	                    } catch (InterruptedException e) {
	                     continue;
	                    } 
                    }
                    continue; 
                }
                else { 
					if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventPolled(
								CodeID.P_EVENT_PROCESSOR_02, event, this);
					
                    //break loops by setting a sphereID history for the event
					if(event.getTypeVal()<0)  {
						if(Debug.on) Debug.println("EventProcessor",Debug.WARNING,"Recvd. UNDEFINED event!!! Tossing.");
						continue;
					}
					
					if(event.checkVisit(sm.sid)) {
						event.dumpPath();    
                        if(Debug.on) Debug.println("EventProcessor",Debug.INFO,"Tossing looping event.");
    					if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventIgnored(
    							null, event, this);
                        
                    	continue;
                    }
                    else //haven't seen this event, mark it visited
                        event.visitedSphere(sm.sid);
						event.process();
						if(Debug.on) Debug.print("EventProcessor",Debug.DETAIL, "Processing queued event " + event.getType() +"," +event.getSubType() + ","+event.hashCode());
                        if(event.userType != null) {
						    synchronized(supplementalReceivers) {
						        receivers = (Vector) supplementalReceivers.get(event.userType);
                                if(receivers !=null) {
                                    if(Debug.on) Debug.print("EventProcessor", Debug.DETAIL," looking for supp event consumer for type " + event.getUserType()); 
                                    Iterator rcvriterator = receivers.iterator();
                                    // while(rcvriterator.hasNext()) {
                                    //    EventReceiver er = (EventReceiver) rcvriterator.next();
                                    for (int i=0; i<receivers.size(); i++){
                                    	EventReceiver er = (EventReceiver) receivers.get(i);
                                        if (er == event.producingobject ){
                                            if(Debug.on) Debug.print("EventProcessor", Debug.DETAIL, "Producer is consumer, skipping. " + er);
                        					// if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventIgnored(
                        					// 		null, event, this);    
                                            continue;
                                        }
                                        
										if(event.scope.checkForDelivery(er)) {											
											if(Debug.on) Debug.print("EventProcessor", Debug.DETAIL,"Dispatching event " + event.hashCode() + " of type " + event.getType() +"," +event.getSubType() + (event.getTypeVal() == EventType.APPLICATION ? event.getUserType() : "") + " to " + er + ", active: " + er.isActive());
											Event cloneevt = event.cloneEvent();
											if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
													CodeID.P_EVENT_PROCESSOR_SEND_02,
													cloneevt, this, er, supplementalReceiversCausedEvent.get(event.userType).get(i));
											er.queueEvent(cloneevt);
										}
                                        continue;
                                    }  
                                } else {
                                    if(Debug.on) Debug.print("EventProcessor", Debug.INFO, "EventProcessor: no receivers for supp event");
                                }
                            }
                        } else {
							if(Debug.on) Debug.print("EventProcessor", Debug.DETAIL,"User type was null");
                        }
                        //if(Debug.on) Debug.println("EventProcessor: checking for receivers");
                        if(event.type.val == EventType.EVENT && event.subType.val == EventSubType.REGISTER) {
                            try {
                                registerEventRecipient((EventReceiver) event.attachment, event); 
								if(sm.relationmanager!=null) sm.relationmanager.updateInterestRegistration((EventReceiver) event.attachment,event);
                            } catch(ClassCastException cce) {
                                if(Debug.on) Debug.println("EventProcessor",Debug.WARNING,"Got an invalid event registration w/attach " + event.attachment);
                                cce.printStackTrace();
                                
                            }
                            continue;
                        }
                        if(event.type.val !=EventType.APPLICATION ) {
							
							synchronized(primitiveEventReceivers) {
							
                                receivers = primitiveEventReceivers[event.type.val];
                                
                                if(receivers != null) {
                                    // Iterator rcvriterator = receivers.iterator();
                                    // while(rcvriterator.hasNext()) {
                                	for (int i=0; i<receivers.size(); i++){
                                        //if(Debug.on) Debug.println("EventProcessor: touching iterator for " + event.getType() +","+event.getSubType() + " with event " + event.getUniqueID());

                                        // EventReceiver er = (EventReceiver) rcvriterator.next();
                                		EventReceiver er = (EventReceiver) receivers.get(i);
                                        if(Debug.on) Debug.print("EventProcessor",Debug.DETAIL, "Dispatching event of type " + EventType.getName(event.type.val)+","+event.getSubType()  + " to " + er);
                                       //if(event.producingobject != null) {
                                         //   if(Debug.on) Debug.println("EventProcessor: Producer is " + event.producingobject.hashCode());
                                        //}
                                        if(er == event.producingobject) {
                                            // if(Debug.on) Debug.println("EventProcessor: Producer is consumer, skipping.");    
                                            continue;
                                        }
										
										if(event.scope.checkForDelivery(er)) {
											Event cloneevt = event.cloneEvent();
											if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
													CodeID.P_EVENT_PROCESSOR_SEND_01,		// protocolID
													cloneevt, 
													this, 
													er,
													primitiveEventReceiversCausedEvent[event.type.val].get(i) // condition
													);
											er.queueEvent(cloneevt);
										}
                                        continue;
                                    }
                                } else{
                                    if(Debug.on) Debug.print("EventProcessor",Debug.DETAIL, "Droppinging event of type " + EventType.getName(event.type.val)+","+event.getSubType()  + " due to no receiver founf");                                	
                                }
                            }
                        }
                
            }
        }
    }
}
