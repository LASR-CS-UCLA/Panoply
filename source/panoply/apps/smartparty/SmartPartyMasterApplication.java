package panoply.apps.smartparty;

import java.util.Hashtable;
import java.util.Vector;
import java.util.HashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.PriorityBlockingQueue;
import analyzer.log.AnalyzerEventParameter;
import analyzer.object.AnalyzerPreConditionWrapperObject;

import panoply.apps.analyzer.event.ParameterName;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.CodeID;
import panoply.event.*;
import panoply.event.scopes.TtlEventScope;
import panoply.iface.Interface;
import panoply.location.RawTextDatabase;
import panoply.location.SemanticLocationMapper;
import panoply.sphere.*;
import panoply.utils.*;
import panoply.utils.debug.Debug;

public class SmartPartyMasterApplication extends SphereApp implements Runnable {
	static String ModuleName = "SmartPartyMasterApplication";

	// location and map name for the SmartParty
	final static String UPDATEDB_EVENT = "SPUpdateDB";
	static String SmartPartyDBStringTag = "LocationMapperSmartPartyDBName";
	private static String DefaultDatabaseName = "spdb";
	private static String DefaultDatabaseDirName = "./";
	protected String databaseDirName;
	protected String databaseName; 
    protected Hashtable dbMap = new Hashtable();
	protected Hashtable launchedLocations = new Hashtable();
	protected Vector partyLocations;
	
	LinkedBlockingQueue queue = new LinkedBlockingQueue();
	
	HashMap<String, Long> lastMapRequestFromSPUDA = new HashMap<String, Long>();
	public static long TIME_WAIT_BETWEEN_MAP_REQUEST = 3000;
	
	public SmartPartyMasterApplication() {
	    super();
        initialize(this);
        setSphereApp(this);
		setAppName("SmartPartyMasterApplication");
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(CodeID.SP_MASTER_CREATED, 
				this, null, null, null);

		databaseDirName = SpherePrefs.getProperty(SemanticLocationMapper.DefaultDBDirStringTag,
												  DefaultDatabaseDirName);
		databaseName = SpherePrefs.getProperty(SmartPartyDBStringTag, DefaultDatabaseName);
        
        // Read map name corresponding to each device type
        String databases = SpherePrefs.getProperty("LocationMapperDefaultDBName");
        StringTokenizer dbst = new StringTokenizer(databases,",");
        while(dbst.hasMoreTokens())
        {
            String dtype = dbst.nextToken();
            if(!dbst.hasMoreTokens())
                break;
            String mapname = dbst.nextToken();
            dbMap.put(dtype,mapname);
        }
		
		//try { Thread.sleep(2000); } catch (InterruptedException ie) {}
		Thread interfaceThread = new Thread(sphereappname + ": InterfaceThread") {
			public void run() {
				
				//localsphere.flushEvents();
		        Interface.createAndStart();
			}
			
		};
		interfaceThread.start();
		
		new Thread(this,"SmartPartyMasterApplication").start();
	}
	
	
	@Override
	public void queueEvent(Event evt) {
		if (logEventQueued(evt)){
			synchronized(queue) {
				queue.offer(evt);
				queue.notifyAll();
			}
		}		
	}
	
	public void run() {
		
		/* Create our EventMatcher to register for events we're interested in */
		EventMatcher ed = EventMatcher.createEventMatcher(
				new int[] {EventType.MEMBERSHIP, EventType.LOCATION}, 
				new String[] {
						"MediaControl",
				        UPDATEDB_EVENT,
                        "UserLocation",
                        SmartPartyConstants.retrieveWebTrackPrefs,
                        SmartPartyConstants.retrieveWebArtistPrefs,
                        DropEvent.USER_TYPE_DROP_EVENT
						});            
        sendMyEvent (new RegistryEvent(ed), this); 
		
		/* -Find specified Location spheres
		  * -Verify that they have appropriate media services
		  * -launch new instances of SPULA in each sphere*/
		
		boolean receivedMQR = false;
		String locations[] = StringOps.parseSerialArray(SpherePrefs.getProperty("PartyLocations",""));
		
		partyLocations = new Vector();
		for(int i = 0;i<locations.length;i++) {
			System.out.println("Looking for " + locations[i]);
			partyLocations.add(locations[i]);
		}
		
		MembershipQueryEvent mqe = new MembershipQueryEvent();
        sendMyEvent (mqe, this);
		
		
		while(!receivedMQR) {
				Event evt = (Event) queue.poll();
				if(evt == null) {
					try {
                        synchronized(queue) {
                            if(queue.peek() == null)
                                queue.wait();
                        }
					} catch(InterruptedException ie) {}
				} else {
					if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventPolled(null, evt, this);
					
					if(evt.getTypeVal() == EventType.MEMBERSHIP) {
						if(evt.getSubTypeVal() == EventSubType.RESPONSE) {
								receivedMQR = true;
							
								SphereHandle [][]relations = (SphereHandle[][]) evt.attachment;
								
									for(int j = 0; j<relations[1].length; j++) {
										//System.out.println("Relation ("+i+","+j+"): "+relations[1][j]);
										String locName = relations[1][j].getSphereid().getReadablename();
										if(partyLocations.contains(locName) && !launchedLocations.containsKey(locName)) {
											System.out.println("Found party location " + locName);
											launchedLocations.put(locName,1);
											//launch new SmartPartyLocationApp at each relevant location
											ApplicationLaunchEvent applaunchevent = new ApplicationLaunchEvent("panoply.apps.smartparty.SmartPartyLocationApplication");
											if (PanoplyLogger.on)
												PanoplyLogger.logPanoplyObjectCreated(
														CodeID.P_COMPONENT_START_CREATE_BY_SPMA2, 
														applaunchevent, this, evt, null);
											DirectedEvent de = new DirectedEvent(applaunchevent,new SphereID[] {relations[1][j].getSphereid()});
											sendMyEvent(de);
										}
										else
											System.out.println("Location " + relations[1][j].getSphereid().getReadablename() + " not a party location.");
									}								
						} 
					} 					
				}
			}
		
		
		 /* Wait for incoming users
		 * 		-negotiate
		 * 		-provide map
		 * 		-maintain cxn
		 * 
		 *  -- also wait for new incoming locations that are 
		 *     participating in the party
		 *     
		 * Fair queuing of MediaResponses? How to handle?
		 */ 

		while(true) {
				Event evt = (Event) queue.poll();
				if(evt == null) {
					try {
                        synchronized(queue) {
                            if(queue.peek() == null)
                                queue.wait();
                        }
					} catch(InterruptedException ie) {}
				} else {
					if(evt.getTypeVal() == EventType.MEMBERSHIP) {
						handleClientMembershipEvent (evt);
					} else if(evt.getTypeVal() == EventType.APPLICATION) {
						if(SmartPartyMasterApplication.UPDATEDB_EVENT.equals(evt.getUserType())) {
							handleUpdateMapEvent (evt);
						} else if(evt.getSubTypeVal() == EventSubType.UPDATE &&
                                evt.getUserType().equals("UserLocation")){
                            Object etch = evt.getAttachment();
                            if(etch instanceof LocationEvent)
                                queueEvent((LocationEvent)etch);
                        } else if (evt.getSubTypeVal() == EventSubType.REQUEST &&
                        			evt.getUserType().equals(SmartPartyConstants.retrieveWebTrackPrefs)){
                        	handleWebTrackPrefsEvent(evt);
                        } else if (evt.getSubTypeVal() == EventSubType.REQUEST &&
                        			evt.getUserType().equals(SmartPartyConstants.retrieveWebArtistPrefs)){
                        	handleWebArtistPrefsEvent(evt);
                        }
					}
                    else if(evt.getTypeVal() == EventType.LOCATION) {
                        String sname = evt.sourcesphere.getReadablename();
                        String memtype = "";
                        String locinfo[] = (String []) evt.attachment;
                        memtype = sname + ":" + locinfo[0];
                        long time = System.currentTimeMillis();
                        if(Debug.on)
                            Debug.println(ModuleName,Debug.DETAIL,memtype + ":" + time);
                        /*try{
                            FileWriter fw = new FileWriter("/home/panoply/transitionMeasurements",true);
                            fw.append(memtype + ":" + time + "\n");
                            fw.close();
                        } catch(IOException ioe) {ioe.printStackTrace();}*/
                    } 
				}
		
		}
		//check queue for incoming events
	}
	
	/*
	 * 
	 * Handle all Membership event from client (SPUDA)
	 * 
	 */
	protected void handleClientMembershipEvent (Event evt) {
		System.out.println("Received a MEMBERSHIP event");
		if (evt.getSubTypeVal() == EventSubType.REGISTER) {
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
					CodeID.SP_MEMBER_REG_PROCESS_MS,
					evt, this);
			SphereHandle sh = (SphereHandle) evt.getAttachment();
			if(sh.getType() == DEVICE_SPHERE){
				// provideMapToClient (((MemberEvent) evt).getSphereHandle().getSphereid());	// push the map to the new member
			}
			
			else if(sh.getType() == LOCATION_SPHERE) {
					SphereHandle relation = (SphereHandle) evt.attachment;
					
					//System.out.println("Relation ("+i+","+j+"): "+relations[1][j]);
					String locName = relation.getSphereid().getReadablename();
					if(partyLocations.contains(locName) && !launchedLocations.containsKey(locName)) {
						System.out.println("Found party location " + locName);
						launchedLocations.put(locName,1);
						//launch new SmartPartyLocationApp at each relevant location
						ApplicationLaunchEvent applaunchevent = new ApplicationLaunchEvent("panoply.apps.smartparty.SmartPartyLocationApplication", relation.getSphereid().getPort()+100+"");
						System.out.println("Launching app for sphere with port " + (relation.getSphereid().getPort()+100));
						if (PanoplyLogger.on)
							PanoplyLogger.logPanoplyObjectCreated(
									CodeID.P_COMPONENT_START_CREATE_BY_SPMA1,
									applaunchevent, this, evt, null);
						DirectedEvent de = new DirectedEvent(applaunchevent,new SphereID[] {relation.getSphereid()});
						sendMyEvent(de);
					}
					else
						System.out.println(relation.getSphereid().getReadablename() + " not a party location.");						
			}
		}
		
	}
	
	/*
	 * Provide map to all client SPUDA by sending map as an UPDATEDB_EVENT
	 * UNUSED now
	 */
	/*
	protected void provideMapToClients () {
		// load the SP DB
	    RawTextDatabase rawDB = new RawTextDatabase (databaseDirName,databaseName);
		rawDB.importDB();
		Event newEvent = new Event ();
		newEvent.setType(EventType.APPLICATION);
        newEvent.setSubType(EventSubType.UPDATE);
        newEvent.setUserType(UPDATEDB_EVENT);
        newEvent.setAttachment(rawDB);
		        
        sendMyEvent (newEvent);
		if(Debug.on)
			Debug.println(ModuleName, Debug.DETAIL, "Provided map to client");
	}
	*/
	
	/*
	 * Provide map to a client SPUDA by sending map as an UPDATEDB_EVENT
	 * wraped inside a directed event to that client
	 * UNUSED now
	 */
	/*
	protected void provideMapToClient (SphereID clientSphereID) {
		// load the SP DB
	    RawTextDatabase rawDB = new RawTextDatabase (databaseDirName,databaseName);
		rawDB.importDB();
		Event newEvent = new Event ();
		newEvent.setType(EventType.APPLICATION);
        newEvent.setSubType(EventSubType.UPDATE);
        newEvent.setUserType(UPDATEDB_EVENT);
        newEvent.setAttachment(rawDB);
		
		// set up the path 
        SphereID[] path = new SphereID[1];
        path[0] = clientSphereID;	// the source of the membership
        DirectedEvent newDirectedEvent = new DirectedEvent(newEvent,path);        
        sendMyEvent (newDirectedEvent);
		if(Debug.on)
			Debug.println(ModuleName, Debug.DETAIL, "Provided map to client "+clientSphereID);
	}
	*/
	
	/**
	 * @param event MUST be APPLICATION, UPDATEDB_EVENT
	 * panoplyevent~~AppNativeEvent~~APPLICATION~~UPDATE~~SPUpdateDB
	 */
	protected void handleUpdateMapEvent(Event event){
		if (event.getSubTypeVal()==EventSubType.QUERY) {
    		// ANALYZER
    		if (PanoplyLogger.on){
    			// lower level causal
    			AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(event);				
    			event.removeObjectStateLayer();		// going up one layer
    			PanoplyLogger.logPanoplyEventProcessing(
    					CodeID.SP_MASTER_SPDB_QUERY_PROCESS, 
    					event, 
    					null, 
    					this, 
    					precondwrapper,
    					new AnalyzerEventParameter(ParameterName.SPUDAID, event.getAttachment())
    					);
    		}
			String spudaID = (String) event.getAttachment();
            String devType = (new StringTokenizer(spudaID,":")).nextToken();
			Long lastrequest = lastMapRequestFromSPUDA.get(spudaID);
			if ((lastrequest!=null) && 
					(System.currentTimeMillis()-lastrequest.longValue() < TIME_WAIT_BETWEEN_MAP_REQUEST)) {
				String s = "";
				for (int i=0; i<event.getVisitedSpheres().length; i++){
					s = s + " " + event.getVisitedSpheres()[i];
				}
				if (Debug.on)
					Debug.print(ModuleName, Debug.DETAIL, "Dropping flooded/duplicated map request " + (System.currentTimeMillis()-lastrequest.longValue()) + " from "+s);
				return;
			}
			lastMapRequestFromSPUDA.put(spudaID, new Long(System.currentTimeMillis()));
			
			// load the SP DB
		    //RawTextDatabase rawDB = new RawTextDatabase (databaseDirName,databaseName);
            String dbName = databaseName;
            if(dbMap.containsKey(devType))
                dbName = dbMap.get(devType).toString();
            RawTextDatabase rawDB = new RawTextDatabase (databaseDirName,dbName);
			rawDB.importDB();
			Event newEvent = new Event();
			newEvent.setType(EventType.APPLICATION);
	        newEvent.setSubType(EventSubType.UPDATE);
	        newEvent.setUserType(UPDATEDB_EVENT);
	        newEvent.setAttachment(rawDB);
	        newEvent.setScope(new TtlEventScope(0));
        	// ANALYZER
            if (PanoplyLogger.on){        	
            	PanoplyLogger.logPanoplyObjectCreated(CodeID.SP_MASTER_SPDB_UPDATE_CREATE, 
            			newEvent, this, event, null);
            	newEvent.addObjectStateLayer();		// preparing to go down protocol layer
            }
			sendMyEvent(new DirectedEvent(newEvent, event.getVisitedSpheres()), event);
			if(Debug.on){
				String s = "";
				for (int i=0; i<event.getVisitedSpheres().length; i++){
					s = s + " " + event.getVisitedSpheres()[i];
				}
				Debug.println(ModuleName, Debug.DETAIL, "Provided map to client per request "+s);
			}
		}
	}
	
	protected void handleWebTrackPrefsEvent(Event event){
		if (event.getSubTypeVal()==EventSubType.REQUEST) {
			/*
    		// ANALYZER
    		if (PanoplyLogger.on){
    			// lower level causal
    			AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(event);				
    			event.removeObjectStateLayer();		// going up one layer
    			PanoplyLogger.logPanoplyEventProcessing(
    					CodeID.SP_WEBPREFS_TRACKS_REQUEST_PROCESS, 
    					event, 
    					null, 
    					this, 
    					precondwrapper,
    					new AnalyzerEventParameter(ParameterName.SPUDAID, event.getAttachment())
    					);
    		}
    		*/
			
			String sphereName = event.sourcesphere.getReadablename();
			String webTrackPrefsURL = (String) event.getAttachment();
			
			Hashtable<String, Integer> lastFMTrackPrefs = new WebPrefsFeed(sphereName, webTrackPrefsURL, WebPrefsFeed.TOP50TRACKS).lookupFeed();
			
			if (lastFMTrackPrefs == null) return;
			
			Event newEvent = new Event();
			newEvent.setType(EventType.APPLICATION);
	        newEvent.setSubType(EventSubType.RESPONSE);
	        newEvent.setUserType(SmartPartyConstants.retrieveWebTrackPrefs);
	        newEvent.setAttachment(lastFMTrackPrefs);
	        newEvent.setScope(new TtlEventScope(0));
	        /*
        	// ANALYZER
            if (PanoplyLogger.on){        	
            	PanoplyLogger.logPanoplyObjectCreated(CodeID.SP_WEBPREFS_TRACKS_RESPONSE_CREATE, 
            			newEvent, this, event, null);
            	newEvent.addObjectStateLayer();		// preparing to go down protocol layer
            }
            */
	        
			sendMyEvent(new DirectedEvent(newEvent, event.getVisitedSpheres()), event);
			if(Debug.on){
				String s = "";
				for (int i=0; i<event.getVisitedSpheres().length; i++){
					s = s + " " + event.getVisitedSpheres()[i];
				}
				Debug.println(ModuleName, Debug.DETAIL, "Provided last.FM track preferences to client per request "+s);
			}
		}
	}
	
	protected void handleWebArtistPrefsEvent(Event event){
		if (event.getSubTypeVal()==EventSubType.REQUEST) {
			/*
    		// ANALYZER
    		if (PanoplyLogger.on){
    			// lower level causal
    			AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(event);				
    			event.removeObjectStateLayer();		// going up one layer
    			PanoplyLogger.logPanoplyEventProcessing(
    					CodeID.SP_LASTFM_ARTISTS_REQUEST_PROCESS, 
    					event, 
    					null, 
    					this, 
    					precondwrapper,
    					new AnalyzerEventParameter(ParameterName.SPUDAID, event.getAttachment())
    					);
    		}
    		*/
			
			String sphereName = event.sourcesphere.getReadablename();
			String url = (String) event.getAttachment();
			
			Hashtable<String, Integer> lastFMArtistPrefs = new WebPrefsFeed(sphereName, url, WebPrefsFeed.TOP50ARTISTS).lookupFeed();
			
			if (lastFMArtistPrefs == null) return;
			
			Event newEvent = new Event();
			newEvent.setType(EventType.APPLICATION);
	        newEvent.setSubType(EventSubType.RESPONSE);
	        newEvent.setUserType(SmartPartyConstants.retrieveWebArtistPrefs);
	        newEvent.setAttachment(lastFMArtistPrefs);
	        newEvent.setScope(new TtlEventScope(0));
	        /*
        	// ANALYZER
            if (PanoplyLogger.on){        	
            	PanoplyLogger.logPanoplyObjectCreated(CodeID.SP_LASTFM_ARTISTS_RESPONSE_CREATE, 
            			newEvent, this, event, null);
            	newEvent.addObjectStateLayer();		// preparing to go down protocol layer
            }
            */
	        
			sendMyEvent(new DirectedEvent(newEvent, event.getVisitedSpheres()), event);
			if(Debug.on){
				String s = "";
				for (int i=0; i<event.getVisitedSpheres().length; i++){
					s = s + " " + event.getVisitedSpheres()[i];
				}
				Debug.println(ModuleName, Debug.DETAIL, "Provided last.FM artist preferences to client per request "+s);
			}
		}
	}
	
	public static void main(String args[]) {
		SmartPartyMasterApplication spma = new SmartPartyMasterApplication();
	}
}
