package panoply.apps.smartparty;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.rmi.dgc.VMID;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Vector;
import java.util.concurrent.LinkedBlockingQueue;

import analyzer.event.AnalyzerEvent;
import analyzer.log.AnalyzerEventParameter;
import analyzer.object.AnalyzerPreConditionWrapperObject;

import panoply.event.AddLocationDBEvent;
import panoply.event.DirectedEvent;
import panoply.event.DropEvent;
import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventReceiver;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.JoinEvent;
import panoply.event.LocationEvent;
import panoply.event.RegistryEvent;
import panoply.event.scopes.TtlEventScope;
import panoply.location.RawTextDatabase;
import panoply.location.SemanticLocationMapper;
import panoply.network.Network;
import panoply.sphere.SphereHandle;
import panoply.sphere.SphereID;
import panoply.sphere.SpherePrefs;
import panoply.utils.Measurements;
import panoply.utils.debug.*;


import panoply.apps.analyzer.event.ParameterName;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.CodeID;
import panoply.apps.p2pfilesharing.SharedResource;



public class SmartPartyUserDeviceApplication extends panoply.sphere.SphereApp implements Runnable{
    
    /*
     * Observe WiFi Beacons                 (VM?)
     * Coorelate Beacons with Vouchers      (VM?)
     * Use valid voucher to configure network
     * Register new membership from voucher
     *          -Join SM sphere using membership (should be automatic)
     *              -negotiate
     * Get map from SPMA
     * Integrate map with local map
     * 
     * While not in a location:
     *  Localize and connect to appropriate location
     * 
     *  Thread1:    
     *      While in a location:
     *          Wait for SPULA query for song suggestion
     *          Make a suggestion
     *      
     *  Thread2:
     *      Process MediaQuery
     *      If we have media, send MediaResponse
     *      If MediaResponse is acked, send media
     */

    static String ModuleName = "SmartPartyUserDeviceApplication";
    static long REQUEST_MAP_QUERRY_PERIOD = 4000;   // if no map existed, querry the master every 5sec
    long lastMapQuerry = 0;
    protected String databaseDirName;
    protected String databaseName; 
    private static String DefaultDatabaseDirName = "./";
    private static final long MAXMEDIASIZE = 1024*1024;    // Maximum number of bytes of media that can be set as an event attachment
	boolean useOldProtocol;
    
    LinkedBlockingQueue queue = new LinkedBlockingQueue();
    MediaPrefs mprefs;
    Hashtable<String,String> metadataIndex;
    Hashtable<String,String> mediaMap = new Hashtable<String,String>();
    MediaHistory heardMedia = new MediaHistory();
    boolean webTrackPrefsRequested = false;
    boolean waitingForWebTrackPrefs = false;
    boolean webArtistPrefsRequested = false;
    boolean waitingForWebArtistPrefs = false;
    
    //Location change state
    boolean changingLocation = false;
    String currentLocation = null;
    String currentLocationAddr = null;
    String targetLocation = null;
    Vector<String> wrongLocations = new Vector<String>();
    
    //instance control state
    static int MAXINST = 1;
    static int NUMINST = 0;

    public static VMID spudaID = new VMID();        // unique ID of this Logger run
    boolean isAttachedWithMaster = false;
    private SphereID spMasterID = new SphereID("");

	
	//*********************************************************
	//************** ANALYZER logging purpose *****************
	//*********************************************************

	Object thisclassinstance = this;
	
    // PanoplyAnalyzerEvent anaEventAppCreated = null; 
    AnalyzerEvent anaEventConnectedToMaster = null;

	//*********************************************************
	//************** END OF ANALYZER logging purpose **********
	//*********************************************************
    
    /**
     * @param args
     */
    public SmartPartyUserDeviceApplication() {
        super();
        initialize(this);
        setSphereApp(this);
        setAppName(ModuleName);

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(CodeID.SP_USER_DEV_CREATED, 
				this, null, null, null);
        
        databaseDirName = SpherePrefs.getProperty(SemanticLocationMapper.DefaultDBDirStringTag,
                  DefaultDatabaseDirName);
        databaseName = null;
        /* Create our EventMatcher to register for events we're interested in */

        mprefs = new MediaPrefs();
        // check media source
        if(SpherePrefs.getProperty("MediaSource", "MediaDir").equals("ipod")){
        	
        	// get ipod mount point from Panoply.properties
        	String ipodMountPoint = SpherePrefs.getProperty("IpodMountPoint");
        	if (ipodMountPoint == null) {
        		if (Debug.on) Debug.print(ModuleName, Debug.WARNING, "IPOD SPECIFIED AS SOURCE BUT IpodMountPoint NOT DEFINED in Panoply.properties!");
        	} else {
        		// pass ipod mount point to MediaPrefs object to add media from ipod
        		mediaMap = mprefs.addFromIpod(ipodMountPoint);
        	}
        }else{
        	initializeMediaMap(SpherePrefs.getProperty("MediaDir","MediaDir"));
        	mprefs.addMedia(mediaMap);
        }
        useOldProtocol = SpherePrefs.getBooleanProperty("SPUseOldProtocol", true);	// maintain compatibility with nam's analyzer work with the old protocol.
        EventMatcher ed = EventMatcher.createEventMatcher(new int[] {
                EventType.LOCATION,EventType.MEMBERSHIP
        }, new String[] {
        SmartPartyMasterApplication.UPDATEDB_EVENT,
        SmartPartyConstants.mediaDelivery,
        SmartPartyConstants.mediaSearch,
        SmartPartyConstants.mediaSuggestion,
        SmartPartyConstants.mediaVote,
        SmartPartyConstants.mediaNomination,
        SmartPartyConstants.retrieveWebTrackPrefs,
        SmartPartyConstants.retrieveWebArtistPrefs,
        DropEvent.USER_TYPE_DROP_EVENT        
        });            
        sendMyEvent (new RegistryEvent(ed), this); 
        Thread t = new Thread(this,"SmartPartyUserDeviceApplication");
        t.start();
    }
    
    public static void main(String args[]) {
        SmartPartyUserDeviceApplication spuda = new SmartPartyUserDeviceApplication();        
    }
    
    public void run() {
        while(true) {
            // if ((databaseName==null) && (System.currentTimeMillis() - lastMapQuerry > REQUEST_MAP_QUERRY_PERIOD)) {
        	if ((databaseName==null) && (lastMapQuerry==0)) {
                if (isAttachedWithMaster){
            		// NAM NGUYEN: to create bug, remove the sleep, 
                	// to remove BUG , add a sleep in here
                	try {
						Thread.sleep(2000);
					} catch (InterruptedException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
                	requestMap();
                }
            }
            
            if (isAttachedWithMaster && mprefs.needsPreferenceData()){
            	if (!webTrackPrefsRequested)
            		requestWebTrackPrefs();
            	else if (!webArtistPrefsRequested && !waitingForWebTrackPrefs)
            		requestWebArtistPrefs();            
            }
            
            if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Polling event queue");
            Event evt = (Event) queue.poll();
            if(evt == null) {
                try {
                    synchronized(queue) {
                        if(queue.peek() != null)
                            continue;
                        if (databaseName==null) {
                            if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Waiting for map query period");
                            long waittime = System.currentTimeMillis() - lastMapQuerry; 
                            if (waittime >= REQUEST_MAP_QUERRY_PERIOD) queue.wait(100);
                            else queue.wait (REQUEST_MAP_QUERRY_PERIOD - waittime);
                        }
                        else queue.wait();
                    }
                } catch(InterruptedException ie) {}
            } else {
                if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventPolled(null, evt, this);
                
                if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Got valid event");
                if(evt.getTypeVal() == EventType.MEMBERSHIP && evt.getSubTypeVal() == EventSubType.REGISTER) {
                    if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handling membership event");
                    handleMembershipRegistryEvent(evt);
                    if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handled membership event");
                }
                if (evt.getTypeVal() == EventType.LOCATION) {
                    if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handling location event");
                    handleLocationEvent((LocationEvent) evt);
                    if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handled location event");
                }
                if(evt.getTypeVal() == EventType.APPLICATION) {
                    if(SmartPartyMasterApplication.UPDATEDB_EVENT.equals(evt.getUserType())) {
                        if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handling map event");
                        handleUpdateMapEvent (evt);
                        if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handled map event");
                    } else if(SmartPartyConstants.mediaDelivery.equals(evt.getUserType())) {
                        if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handling media delivery event");
                        handleMediaDeliveryEvent(evt);
                        if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handled media delivery event");
                    } else if(SmartPartyConstants.mediaSearch.equals(evt.getUserType())) {
                        if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handling media search event");
                        handleMediaSearchEvent(evt);
                        if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handled media search event");
                    } else if(SmartPartyConstants.mediaSuggestion.equals(evt.getUserType())) {
                        if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handling media suggestion event");
                        handleMediaSuggestionEvent(evt);
                        if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handled media suggestion event");
                    } else if(SmartPartyConstants.mediaVote.equals(evt.getUserType())) {
                    	if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handling media vote event");
                    	handleMediaVoteEvent(evt);
                    	if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handled media vote event");
                    } else if(SmartPartyConstants.mediaNomination.equals(evt.getUserType())) {
                    	if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handling media nomination event");
                    	handleMediaNominationEvent(evt);
                    	if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handled media nomination event");
                    } else if(SmartPartyConstants.retrieveWebTrackPrefs.equals(evt.getUserType())) {
                    	if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handling last.FM tracks event");
                    	handleWebTrackPrefsEvent(evt);
                    	if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handled last.FM tracks event");
                    } else if(SmartPartyConstants.retrieveWebArtistPrefs.equals(evt.getUserType())) {
                    	if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handling last.FM artists event");
                    	handleWebArtistPrefsEvent(evt);
                    	if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handled last.FM artists event");
                    }else {
                        System.err.println("Got unknown event " + evt);
                    }
                }
            }
        
        }       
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
    
    public void handleMembershipRegistryEvent(Event evt) {
        SphereHandle sh = (SphereHandle) evt.attachment;
        
        //TODO: verify that this is a smart party location
        if(sh.getType()==EventReceiver.LOCATION_SPHERE) {
        	if (PanoplyLogger.on){
        		if (anaEventConnectedToMaster==null){
        			anaEventConnectedToMaster = PanoplyLogger.logPanoplyEventProcessing(
        					CodeID.SP_USER_DEV_MEMBER_REG_PROCESS, 			// protocolID
        					evt,			// analyzerEventInterface
        					null,			// unknown sender
        					this,			// processor
        					this,			// conditionEvent
        					null
        					);
        		}
        	}
        	
            String candidate = (sh.getExternal().getGateway().getHostName()) +":"+ (sh.getExternal().getPort());
        
            System.out.print(getLocalSphereID() + ": Just attached to location " + candidate);
            System.out.println(", currentLocAddr " + currentLocationAddr);
            isAttachedWithMaster = true;
            
            if(candidate.equals(targetLocation) && !candidate.equals(currentLocationAddr)  ) {
                Event disconnect = new Event();
                disconnect.setType(EventType.MEMBERSHIP);
                disconnect.setSubType(EventSubType.STOP);
                disconnect.setAttachment(currentLocation);
                sendMyEvent(disconnect, evt);
                System.out.println(getLocalSphereID() + ": Requesting disconnect from " + currentLocation);
                currentLocation = sh.getSphereid().getReadablename();
                currentLocationAddr = candidate;
            } else if(wrongLocations.contains(candidate)) {
                Event disconnect = new Event();
                disconnect.setType(EventType.MEMBERSHIP);
                disconnect.setSubType(EventSubType.STOP);
                disconnect.setAttachment(sh.getSphereid().getReadablename());
                sendMyEvent(disconnect, evt);
                System.out.println(getLocalSphereID() + ": Requesting disconnect from " + sh.getSphereid().getReadablename());
            }
        }
        
    }
    
    public void requestMap() {
        Event newEvent = new Event ();
        newEvent.setType(EventType.APPLICATION);
        newEvent.setSubType(EventSubType.QUERY);
        newEvent.setUserType(SmartPartyMasterApplication.UPDATEDB_EVENT);
        //newEvent.setAttachment(spudaID.toString());
        String devType = SpherePrefs.getProperty("DeviceType","Unknown");
        newEvent.setAttachment(devType + ":" + spudaID.toString());
    	// ANALYZER
        if (PanoplyLogger.on){        	
        	// PanoplyLogger.logPanoplyObjectCreated(newEvent, this, anaEventConnectedToMaster);
        	PanoplyLogger.logPanoplyObjectCreated(
        			CodeID.SP_MASTER_SPDB_QUERY_CREATE,		// protocolID
        			newEvent, 								// createdObject
        			this, 									// creatorObject
        			anaEventConnectedToMaster, 				// conditionEvent
        			null									// no extraParameter
        			);
        	newEvent.addObjectStateLayer();		// preparing to go down protocol layer
        }
                
        sendMyEvent (newEvent);		// request map cuz user app is launched
        if(Debug.on) {
            Debug.println(ModuleName, Debug.INFO, "Requesting map from master");
            System.out.println("Requesting map from master "+(System.currentTimeMillis()-lastMapQuerry));
        }
        lastMapQuerry = System.currentTimeMillis();
    }
    
    /**
     * if we have no preference data for our media, 
     * request that SPMA look up our SphereName online and retrieve track playcounts
     *
     */
    
    public void requestWebTrackPrefs() {
    	Event newEvent = new Event ();
        newEvent.setType(EventType.APPLICATION);
        newEvent.setSubType(EventSubType.REQUEST);
        newEvent.setUserType(SmartPartyConstants.retrieveWebTrackPrefs);
        
        String webTrackPrefsURL = SpherePrefs.getProperty("WebTrackPrefsURL", "http://ws.audioscrobbler.com/1.0/user/" + SpherePrefs.getProperty("SphereName") + "/toptracks.txt");
        newEvent.setAttachment(webTrackPrefsURL);
        /*
    	// ANALYZER
        if (PanoplyLogger.on){        	
        	// PanoplyLogger.logPanoplyObjectCreated(newEvent, this, anaEventConnectedToMaster);
        	PanoplyLogger.logPanoplyObjectCreated(
        			CodeID.SP_WEBPREFS_TRACKS_REQUEST_CREATE,	// protocolID
        			newEvent, 								// createdObject
        			this, 									// creatorObject
        			anaEventConnectedToMaster, 				// conditionEvent
        			null									// no extraParameter
        			);
        	newEvent.addObjectStateLayer();		// preparing to go down protocol layer
        }
        */

        sendMyEvent (newEvent);		// request map cuz user app is launched
        if(Debug.on) {
        	Debug.println(ModuleName, Debug.INFO, "Requesting last.FM track preferences from master.");
        }
        
        webTrackPrefsRequested = true;
        waitingForWebTrackPrefs = true;
        
    }
    
    protected void handleWebTrackPrefsEvent (Event appEvent) {      
        if (appEvent.getSubTypeVal()==EventSubType.RESPONSE) {
        	/*
    		// ANALYZER
    		if (PanoplyLogger.on){
    			// lower level causal
    			AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(appEvent);				
    			appEvent.removeObjectStateLayer();		// going up one layer
    			PanoplyLogger.logPanoplyEventProcessing(CodeID.SP_WEBPREFS_TRACKS_RESPONSE_PROCESS, 
    					appEvent, null, this, precondwrapper, null);
    		}
    		*/
            
        	waitingForWebTrackPrefs = false;
        	Hashtable<String, Integer> lastFMTracks = (Hashtable<String, Integer>) appEvent.getAttachment();
        	
        	if (lastFMTracks != null)
        		mprefs.useWebTrackPrefs(lastFMTracks);
        }
    }
    
    /**
     * if we have no preference data for our media, 
     * request that SPLA look up our SphereName online and retrieve artist playcounts.
     *
     */
    
    public void requestWebArtistPrefs() {
    	Event newEvent = new Event ();
        newEvent.setType(EventType.APPLICATION);
        newEvent.setSubType(EventSubType.REQUEST);
        newEvent.setUserType(SmartPartyConstants.retrieveWebArtistPrefs);
        
        String webArtistPrefsURL = SpherePrefs.getProperty("WebArtistPrefsURL", "http://ws.audioscrobbler.com/1.0/user/" + SpherePrefs.getProperty("SphereName") + "/topartists.txt");
        newEvent.setAttachment(webArtistPrefsURL);
        
        
        /*
    	// ANALYZER
        if (PanoplyLogger.on){        	
        	// PanoplyLogger.logPanoplyObjectCreated(newEvent, this, anaEventConnectedToMaster);
        	PanoplyLogger.logPanoplyObjectCreated(
        			CodeID.SP_WEBPREFS_ARTISTS_REQUEST_CREATE,	// protocolID
        			newEvent, 								// createdObject
        			this, 									// creatorObject
        			anaEventConnectedToMaster, 				// conditionEvent
        			null									// no extraParameter
        			);
        	newEvent.addObjectStateLayer();		// preparing to go down protocol layer
        }
        */

        sendMyEvent (newEvent);		// request map cuz user app is launched
        if(Debug.on) {
            Debug.println(ModuleName, Debug.INFO, "Requesting last.FM track preferences from master.");
        }
        
        webArtistPrefsRequested = true;
        waitingForWebArtistPrefs = true;
        
    }
    
    protected void handleWebArtistPrefsEvent (Event appEvent) {      
        if (appEvent.getSubTypeVal()==EventSubType.RESPONSE) {
        	/*
    		// ANALYZER
    		if (PanoplyLogger.on){
    			// lower level causal
    			AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(appEvent);				
    			appEvent.removeObjectStateLayer();		// going up one layer
    			PanoplyLogger.logPanoplyEventProcessing(CodeID.SP_WEBPREFS_ARTISTS_RESPONSE_PROCESS, 
    					appEvent, null, this, precondwrapper, null);
    		}
    		*/
            waitingForWebArtistPrefs = false;
            
        	Hashtable<String, Integer> lastFMArtists = (Hashtable<String, Integer>) appEvent.getAttachment();
        	
        	if (lastFMArtists != null)
        		mprefs.useWebArtistPrefs(lastFMArtists);
        }
    }
    
    /*
     * Handle location events sending by the sphere (semantic location mapper)
     * When location changes, register with new SPLA
     * 
     */
    protected void handleLocationEvent(LocationEvent event) {
        if (databaseName==null) return; // i haven't request for any DB
        
        if ((event.getSubTypeVal()==EventSubType.UPDATE) || 
                (event.getSubTypeVal()==EventSubType.REFRESH)) {
    		// ANALYZER
    		if (PanoplyLogger.on){
    			// lower level causal
    			// AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(event);				
    			// event.removeObjectStateLayer();		// going up one layer
    			PanoplyLogger.logPanoplyEventProcessing(
    					CodeID.SP_USER_DEV_LOC_REFRESH_UPDATE_PROCESSING, 
    					event, this);
    		}
            String locinfo[] = (String []) event.attachment;
            if (databaseName.equals(locinfo[2])) {
                // this location event is for my application map
                //if(!currentLocation.equals(locinfo[3])) handleNewLocation (event);
                
                if (event.getSubTypeVal()==EventSubType.UPDATE) {
                    SphereID[] spath = new SphereID[1];
                    spath[0] = spMasterID;
                    Event lupdEvt = new Event(new EventType(EventType.APPLICATION),
                            new EventSubType(EventSubType.UPDATE));
                    lupdEvt.setUserType("UserLocation");
                    lupdEvt.setAttachment(event);
                    DirectedEvent de = new DirectedEvent(lupdEvt,spath);
                    sendMyEvent(de);
                }

                if (event.getSubTypeVal()==EventSubType.UPDATE) handleNewLocation (event);
            }
        }
    }
    
    //TODO: handle two new locations in quick succession
    
    /*
     * Detected a new location, register with SPLA
     * PRE: event is a LOCATION event
     */
    protected void handleNewLocation (LocationEvent event) {
        // register with SPLA???
        //disconnect from last party location 
        //connect to new party location, as specified by map
        String locinfo[] = (String []) event.attachment;
		if(Measurements.measurementMode == Measurements.SMARTPARTYOH)
        	Measurements.localize = System.currentTimeMillis();
        if (Debug.on) Debug.print(ModuleName, Debug.DETAIL, "Receiving new location "+locinfo[0]+" "+locinfo[1]+" " +locinfo[2] + " " +locinfo[3]); 
        if(locinfo[3]==null) return; //NO location
        //TODO: fix this to do something more intelligent
        
        if(!locinfo[3].equals(currentLocationAddr) && !locinfo[3].equals(targetLocation)) {
            
            System.out.println(getLocalSphereID() + ": Submitting Join Event " + locinfo[3] + "," + currentLocationAddr + ","+targetLocation);
            // sendMyEvent(CodeID.SP_USER_DEV_JOIN_LOC_SPHERE, new JoinEvent(new Network(locinfo[3])), event, false);
            sendMyEvent(new JoinEvent(new Network(locinfo[3])), event, false);
            
            if(currentLocationAddr!=targetLocation) wrongLocations.add(targetLocation);
            targetLocation = locinfo[3];
        }
    }
    
    
    /*
     * Handle update DB event from the SPMA, forward it to my own sphere
     * PRE: appEvent is a UpdateDBEvent from SPMA
     */
    protected void handleUpdateMapEvent (Event appEvent) {      
        if (appEvent.getSubTypeVal()==EventSubType.UPDATE) {
    		// ANALYZER
    		if (PanoplyLogger.on){
    			// lower level causal
    			AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(appEvent);				
    			appEvent.removeObjectStateLayer();		// going up one layer
    			PanoplyLogger.logPanoplyEventProcessing(CodeID.SP_USER_DEV_SPDB_UPDATE_PROCESS, 
    					appEvent, null, this, precondwrapper, null);
    		}
            spMasterID = new SphereID(appEvent.sourcesphere.toString(),true);
            Measurements.receiveLocalizationMap = System.currentTimeMillis();
            System.out.println("SPUDA: Got map event");
            // extract the new DB
            RawTextDatabase rawDB = (RawTextDatabase) appEvent.getAttachment();
            if (rawDB==null) {
                // bad request
                if (Debug.on) Debug.print(ModuleName, Debug.WARNING, "Receiving empty map from master, please check SPUMA");
                return;
            }
            databaseName = rawDB.getDatabaseName();
    
            // forward it to the sphere
            rawDB.isDefaultDB = true;   // switch this to the default DB
            rawDB.doReloadDB = true;    // load it to the SemanticLocationMapper as well
            AddLocationDBEvent sphereEvent = new AddLocationDBEvent (rawDB);            
            sphereEvent.setScope(new TtlEventScope (1));
        	// ANALYZER
            if (PanoplyLogger.on){        	
            	PanoplyLogger.logPanoplyObjectCreated(CodeID.SP_USER_DEV_ADD_MAP, 
            			sphereEvent, this, appEvent, null);
            	sphereEvent.addObjectStateLayer();		// preparing to go down protocol layer
            }
            sendMyEvent(sphereEvent);     
    
            if (Debug.on) Debug.print(ModuleName, Debug.INFO, "Receiving map from master SPUMA, forwarded it to sphere");
        }
    }
    
    protected void handleMediaSuggestionEvent(Event evt) {
		MediaHistory history = null;
    	if (useOldProtocol)
    		history = new MediaHistory((Hashtable) evt.getAttachment());
    	else
	        history = (MediaHistory) evt.getAttachment();
        int numSuggestions = 3;
        String propHist = SpherePrefs.getProperty("SmartPartyHistory");
        if(propHist != null && propHist.equals("off"))
            heardMedia.clear();
        MediaSuggestion ms = new MediaSuggestion(mprefs.getSuggestions(history,heardMedia,numSuggestions),getLocalSphereID(),SmartPartyConstants.GENRE);
        Event msresponse = new Event();
        msresponse.setType(EventType.APPLICATION);
        msresponse.setSubType(EventSubType.RESPONSE);
        msresponse.setUserType(SmartPartyConstants.mediaSuggestion);
        msresponse.setScope(new TtlEventScope(1));
        msresponse.setAttachment(ms);
        if (PanoplyLogger.on){
        	PanoplyLogger.logPanoplyObjectCreated(
        			null,				// protocolID
        			msresponse,			// createdObject
        			this, 				// creatorObject
        			evt, 				// conditionEvent
        			ms.getAnalyzerEventParameter()	// extraParameter
        			);
        }
        evt.resetVisit(); //reset the event
        DirectedEvent de =  new DirectedEvent(msresponse,SphereID.extractPath(evt.getPath()));
        sendMyEvent(de, evt);
    }
    
    protected void handleMediaNominationEvent(Event evt) {
    	MediaHistory history = null;
    	if (useOldProtocol)
    		history = new MediaHistory((Hashtable) evt.getAttachment());
    	else
	    	history = (MediaHistory) evt.getAttachment();
    	MediaMetaData nomination = mprefs.getNomination(history, heardMedia);
    			
		// ANALYZER
		if (PanoplyLogger.on){
			// lower level causal
			AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(evt);				
			evt.removeObjectStateLayer();		// going up one layer
			PanoplyLogger.logPanoplyEventProcessing(
					CodeID.SP_MEDIA_NOMINATION_REQ_PROCESS, evt, null, this, precondwrapper,
					null);
		}
    	
    	//if we have no nomination, don't respond.
    	if (nomination == null) return;
    	
    	Event nomResponse = new Event();
    	nomResponse.setType(EventType.APPLICATION);
    	nomResponse.setSubType(EventSubType.RESPONSE);
    	nomResponse.setUserType(SmartPartyConstants.mediaNomination);
    	nomResponse.setScope(new TtlEventScope(1));
    	MediaNomination mn = new MediaNomination(nomination,getLocalSphereID());
    	nomResponse.setAttachment(mn);
    	// ANALYZER
        if (PanoplyLogger.on){        	
        	PanoplyLogger.logPanoplyObjectCreated(
        			CodeID.SP_MEDIA_NOMINATION_RES_CREATE,
        			nomResponse, this, evt, 
        			mn.getAnalyzerEventParameter()		// param
        			);
        	nomResponse.addObjectStateLayer();		// preparing to go down protocol layer
        }
        evt.resetVisit(); //reset the event
        DirectedEvent de =  new DirectedEvent(nomResponse,SphereID.extractPath(evt.getPath()));
        sendMyEvent(de);
    }
    
    protected void handleMediaVoteEvent(Event evt) {
		
		Vector<MediaMetaData> ballot = (Vector<MediaMetaData>) evt.attachment;
		
		Vector<Integer> filledBallot = mprefs.fillOutBallot(ballot, 100);
	
		Event voteResponse = new Event();
		voteResponse.setType(EventType.APPLICATION);
		voteResponse.setSubType(EventSubType.RESPONSE);
		voteResponse.setUserType(SmartPartyConstants.mediaVote);
		voteResponse.setScope(new TtlEventScope(1));
		voteResponse.setAttachment(filledBallot);
		
        if (PanoplyLogger.on){
			// lower level causal
			AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(evt);				
			evt.removeObjectStateLayer();		// going up one layer
        	PanoplyLogger.logPanoplyObjectCreated(voteResponse, this, evt);
        	voteResponse.addObjectStateLayer();	// going down one layer
        }
		
		evt.resetVisit();
		DirectedEvent de = new DirectedEvent(voteResponse, SphereID.extractPath(evt.getPath()));
		sendMyEvent(de);
    }
    
    /* Extract attachment from the event, which is a string containing a description of the requested media,
     * most likely the suggestion response sent by me in the previous state. Map this descriptor to the actual media
     * content, set as attachment to an event, and push it out.
     */
    protected void handleMediaDeliveryEvent(Event evt) {
		if (PanoplyLogger.on){
			// lower level causal
			AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(evt);
			
			evt.removeObjectStateLayer();		// going up one layer
			// precondwrapper = new AnalyzerPreConditionObject(evt, precondwrapper);
            Object atch = evt.getAttachment();
			AnalyzerEventParameter param = null;
			if (atch instanceof String) param = new AnalyzerEventParameter(ParameterName.SongName, atch);
			PanoplyLogger.logPanoplyEventProcessing(
					CodeID.SP_MEDIA_DELIVERY_REQ_PROCESS, evt, null, this, precondwrapper, param);
		}
		
        if(evt.getSubTypeVal() == EventSubType.REQUEST)
        {
            Event outEvt = new Event(new EventType(EventType.APPLICATION),new EventSubType(EventSubType.RESPONSE));
            outEvt.setUserType(SmartPartyConstants.mediaDelivery);
            Object atch = evt.getAttachment();
            String mediaDescriptor = "";
            long offset = 0;
            long length = -1;
            if(atch instanceof String)
                mediaDescriptor = evt.getAttachment().toString();
            else if(atch instanceof SharedResource)
            {
                SharedResource sr = (SharedResource) evt.getAttachment();
                mediaDescriptor = sr.getName();
                offset = sr.getOffset();
                length = sr.getLength();
            }
            String media = mapDescToMedia(mediaDescriptor);
            if(media == null)
            {
                outEvt.setAttachment(null);
                evt.resetVisit(); //reset the event
                if (PanoplyLogger.on){
                	PanoplyLogger.logPanoplyObjectCreated(outEvt, this, evt);
                	outEvt.addObjectStateLayer();		// preparing to go down protocol layer
                }
                DirectedEvent de =  new DirectedEvent(outEvt,SphereID.extractPath(evt.getPath()));
                sendMyEvent(de);
            }
            else
            {
                if(media.startsWith("rtsp"))
                {
                    outEvt.setAttachment(media);
                    if (PanoplyLogger.on){
                    	PanoplyLogger.logPanoplyObjectCreated(outEvt, this, evt);
                    	outEvt.addObjectStateLayer();		// preparing to go down protocol layer
                    }
                    sendMyEvent(outEvt);	// should it be sendMyEvent(outEvt)? since the condition created above?
                }
                else
                {
                    try{
                        FileInputStream fis = new FileInputStream(media);
                        DataInputStream oind = new DataInputStream(fis);
                        //oind.skipBytes(offset);
                        oind.skip(offset);
                        //int mediaLength = (int)((new File(media)).length());
                        long mediaLength = (new File(media)).length();
                        if(length >= 0)
                            mediaLength = length;
                        evt.resetVisit();
                        //evt.dumpPath();
                        
                        SphereID[] returnPath = SphereID.extractPath(evt.getPath());
                        double ratio = ((double)mediaLength)/((double)MAXMEDIASIZE);
                        int numEvents = (int)ratio;
                        int lastRem = (int)(mediaLength % MAXMEDIASIZE);
                        if(lastRem > 0)
                            numEvents++;
                        byte[] mediaBytes;
                        
                        outEvt.setSubType(EventSubType.START);
                        Vector v = new Vector(3,0);
                        v.addElement(mediaDescriptor);
                        v.addElement(numEvents);
                        v.addElement(offset);
                        outEvt.setAttachment(v);
                        outEvt.setScope(new TtlEventScope(1));
                        if (PanoplyLogger.on){
                        	PanoplyLogger.logPanoplyObjectCreated(
                        			CodeID.SP_MEDIA_DELIVERY_START_CREATE,
                        			outEvt, this, evt,
                        			new AnalyzerEventParameter(ParameterName.SongName, media));
                        	outEvt.addObjectStateLayer();		// preparing to go down protocol layer
                        }
                        DirectedEvent de =  new DirectedEvent(outEvt,returnPath);
                        sendMyEvent(de);
                        int pos = 0;
                        for(int i=0;i<numEvents;i++)
                        {
                        
                            if(i == numEvents-1 && lastRem != 0)
                            {
                                mediaBytes = new byte[lastRem];
                                oind.readFully(mediaBytes);
                            }
                            else
                            {
                                mediaBytes = new byte[(int)MAXMEDIASIZE];
                                oind.read(mediaBytes,0,(int)MAXMEDIASIZE);
                            }
                            v = new Vector(3,0);
                            v.addElement(mediaDescriptor);
                            v.addElement(i);    // Sequence number
                            v.addElement(mediaBytes);
                            outEvt = new Event(new EventType(EventType.APPLICATION),new EventSubType(EventSubType.RESPONSE));
                            outEvt.setUserType(SmartPartyConstants.mediaDelivery);
                            outEvt.setAttachment(v);
                            outEvt.setScope(new TtlEventScope(1));
                            if (PanoplyLogger.on){
                            	PanoplyLogger.logPanoplyObjectCreated(
                            			CodeID.SP_MEDIA_DELIVERY_RES_CREATE, 
                            			outEvt,		// createdObject
                            			this, 		// creatorObject
                            			evt,		// conditionEvent
                            			new AnalyzerEventParameter(ParameterName.SongName, media)
                            			);
                            	outEvt.addObjectStateLayer();		// going down the protocol hierachy
                            }
                            de = new DirectedEvent(outEvt,returnPath);
                            sendMyEvent(de);
                            pos = pos + (int)MAXMEDIASIZE;
                        }
                        heardMedia.put(mediaDescriptor);
                        oind.close();
                        fis.close();
                    } catch(FileNotFoundException fnfe) {
                        fnfe.printStackTrace();
                    } catch(IOException ioe) {
                        ioe.printStackTrace();
                    }
                }
            }
        }
    }
    
    private String mapDescToMedia(String desc)
    {
        Object omed = mediaMap.get(desc);
        if(omed == null)
            return null;
        return omed.toString();
    }
    
    protected void handleMediaSearchEvent(Event evt) {        
        // Added later by RAMA
        if(evt.getSubTypeVal() != EventSubType.REQUEST)
            return;

		if (PanoplyLogger.on){
			// lower level causal
			AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(evt);
			
			evt.removeObjectStateLayer();		// received this event from lower level
			// precondwrapper = new AnalyzerPreConditionObject(evt, precondwrapper);
			AnalyzerEventParameter param = null;
			if ((evt.attachment!=null) && (evt.attachment instanceof String)){
				param = new AnalyzerEventParameter(ParameterName.SongName, evt.attachment);
			}
			PanoplyLogger.logPanoplyEventProcessing(CodeID.SP_MEDIA_SEARCH_REQ_PROCESS, 
					evt, null, this, precondwrapper, param);
		}
        
        Event response = processMediaSearch(evt);	// ANALYZER: creation is logged inside the method
       
        //if we have a response, package it up in a directed event
        //and send back to the searcher
        if(response!=null) {
            if (PanoplyLogger.on){
            	// ANALYZER: preparing to go down protocol layer
            	response.addObjectStateLayer();				
            }
            
            evt.resetVisit();
            DirectedEvent de = new DirectedEvent(response,SphereID.extractPath(evt.getPath()));
            
            sendMyEvent(de);
        }
            
    }
    
    Event processMediaSearch(Event evt) {
        Event response;
        Object atch = evt.attachment;
        // Both the peer-to-peer and smartparty application share
        // this process.  Why??????
        if(atch instanceof Vector)
        {   
        	// This is for the peer-to-peer application
        	// Search request for partial (approximate) match
            String mediaTitle = ((Vector)atch).elementAt(0).toString();
            Enumeration e = mediaMap.keys();
            Vector resp = new Vector(0,1);
            while(e.hasMoreElements())
            {
                Object o = e.nextElement();
                String s = o.toString();
                if(s.contains(mediaTitle))
                {
                    Vector v = new Vector(3,0);
                    v.addElement(s);
                    String media = mapDescToMedia(s);
                    v.addElement(media);
                    int len = (int)((new File(media)).length());
                    v.addElement(len);
                    resp.addElement(v);
                }
            }
            if(!resp.isEmpty())
            {
                response = new Event();
                response.setType(EventType.APPLICATION);
                response.setSubType(EventSubType.RESPONSE);
                response.setUserType(SmartPartyConstants.mediaSearch);
                response.setAttachment(resp);
                response.setScope(new TtlEventScope(1));
                if (PanoplyLogger.on) 
                	PanoplyLogger.logPanoplyObjectCreated(response, this, evt);
                return response;
            }
        }
        else
        {
        	// this is for smartparty application
            String mediaTitle = (String) evt.attachment;
            if(mediaMap.get(mediaTitle)!=null) {
                response = new Event();
                response.setType(EventType.APPLICATION);
                response.setSubType(EventSubType.RESPONSE);
                response.setUserType(SmartPartyConstants.mediaSearch);
                Vector v = new Vector(2,0);
                v.addElement(mediaTitle);
                String media = mapDescToMedia(mediaTitle);
                int len = (int)((new File(media)).length());
                v.addElement(len);
                //response.setAttachment(mediaTitle);
                response.setAttachment(v);
                response.setScope(new TtlEventScope(1));
                if (PanoplyLogger.on) 
                	PanoplyLogger.logPanoplyObjectCreated(
                			CodeID.SP_MEDIA_SEARCH_RES_CREATE,
                			response, this, evt,
                			new AnalyzerEventParameter(ParameterName.SongName, mediaTitle)
                			);
                return response;
            }
        }
        
        return null;
    }
    
    void initializeMediaMap(String mediaDir) {
        
        File mediaDirFile = new File(mediaDir);
        if(!mediaDirFile.isDirectory()) {
            System.out.println(mediaDirFile + " is not a directory! Exiting...");
            System.exit(1);
        }
        
        File files[] = mediaDirFile.listFiles();
        
        for(int i = 0;i<files.length;i++) {
            if(files[i].isDirectory()) 
                initializeMediaMap(files[i].getAbsolutePath());
            else
                mediaMap.put(files[i].getName(),mediaDir+File.separatorChar +files[i].getName());
            
        }
        
    }
    
    /****
     * Instance control
     */
    
    @Override
    public int getAppLimit() {
        return MAXINST;
    }
    
    @Override 
    public int getNumAppInstances() {
        return NUMINST;
    }
    
    @Override 
    public void incrementAppInstances() {
        NUMINST++;
    }
    
}
