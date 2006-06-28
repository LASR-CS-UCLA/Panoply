package panoply.apps.smartparty;

import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.AddLocationDBEvent;
import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventReceiver;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.LocationEvent;
import panoply.event.RegistryEvent;
import panoply.event.scopes.TtlEventScope;
import panoply.location.RawTextDatabase;
import panoply.location.SemanticLocationMapper;
import panoply.sphere.SpherePrefs;



public class SmartPartyUserDeviceApplication extends panoply.sphere.SphereApp implements Runnable{
	
	/*
	 * Observe WiFi Beacons 				(VM?)
	 * Coorelate Beacons with Vouchers  	(VM?)
	 * Use valid voucher to configure network
	 * Register new membership from voucher
	 * 			-Join SM sphere using membership (should be automatic)
	 * 				-negotiate
	 * Get map from SPMA
	 * Integrate map with local map
	 * 
	 * While not in a location:
	 * 	Localize and connect to appropriate location
	 * 
	 * 	Thread1:	
	 * 		While in a location:
	 * 			Wait for SPULA query for song suggestion
	 * 			Make a suggestion
	 * 		
	 *  Thread2:
	 *  	Process MediaQuery
	 *  	If we have media, send MediaResponse
	 *  	If MediaResponse is acked, send media
	 */

	protected String databaseDirName;
	protected String databaseName; 
	private static String DefaultDatabaseDirName = "./";
	
	PriorityBlockingQueue queue = new PriorityBlockingQueue();
	MediaPrefs mprefs;
	
	/**
	 * @param args
	 */
	public SmartPartyUserDeviceApplication() {
		super();
        initialize(this);
        setSphereApp(this);
        setAppName("SmartPartyUserDeviceApplication");
        databaseDirName = SpherePrefs.getProperty(SemanticLocationMapper.DefaultDBDirStringTag,
                  DefaultDatabaseDirName);
        /* Create our EventMatcher to register for events we're interested in */

		mprefs = new MediaPrefs();
		
        EventMatcher ed = EventMatcher.createEventMatcher(new int[] {
				EventType.LOCATION
		}, new String[] {
        SmartPartyMasterApplication.UPDATEDB_EVENT,
        SmartPartyLocationApplication.mediaDelivery,
        SmartPartyLocationApplication.mediaSearch,
        SmartPartyLocationApplication.mediaSuggestion
        });            
        localsphere.queueEvent(new RegistryEvent(ed)); 
	}
	
	public static void main(String args[]) {
		SmartPartyUserDeviceApplication spuda = new SmartPartyUserDeviceApplication();
		Thread t = new Thread(spuda);
		t.start();
		
	}
	
    public int [] getEventInterest() { 
        return new int[] {EventType.APPLICATION};
    }
    public String[] getUserInterest() { 
        String interest[] = new String[1];
        interest[0] = new String(SmartPartyMasterApplication.UPDATEDB_EVENT);
        return interest;
        
    }
	
	public void run() {
		while(true) {
			synchronized(queue) {
				Event evt = (Event) queue.poll();
				if(evt == null) {
					try {
						queue.wait();
					} catch(InterruptedException ie) {}
				} else {

					if (evt.getTypeVal() == EventType.LOCATION) handleLocationEvent((LocationEvent) evt);
					if(evt.getTypeVal() == EventType.APPLICATION) {
						if(SmartPartyMasterApplication.UPDATEDB_EVENT.equals(evt.getUserType())) {
							handleUpdateMapEvent (evt);
						} else if(SmartPartyLocationApplication.mediaDelivery.equals(evt.getUserType())) {
							handleMediaDeliveryEvent(evt);
						} else if(SmartPartyLocationApplication.mediaSearch.equals(evt.getUserType())) {
							handleMediaSearchEvent(evt);
						} else if(SmartPartyLocationApplication.mediaSuggestion.equals(evt.getUserType())) {
							handleMediaSuggestionEvent(evt);
						}
					}
				}
			}
		
		}		
	}

	@Override
	public void queueEvent(Event evt) {
		super.queueEvent(evt);	// logging trace
		synchronized(queue) {
			queue.offer(evt);
			queue.notifyAll();
		}
	}
	
	/*
	 * Handle location events sending by the sphere
	 * When location changes, register with new SPLA
	 * 
	 */
	protected void handleLocationEvent(LocationEvent event) {
		if (databaseName==null) return;	// i haven't request for any DB
		
		if ((event.getSubTypeVal()==EventSubType.UPDATE) || 
				(event.getSubTypeVal()==EventSubType.REFRESH)) {
			String locinfo[] = (String []) event.attachment;
			if (databaseName.equals(locinfo[2])) {
				// this location event is for my application map
				if (event.getSubTypeVal()==EventSubType.UPDATE) handleNewLocation (event);
			}
		}
	}
	
	/*
	 * Detected a new location, register with SPLA
	 * PRE: event is a LOCATION.Update
	 */
	protected void handleNewLocation (LocationEvent event) {
		// register with SPLA???
	}
	

	/*
	 * Handles all SmartParty Application events 
	 */
	protected void handleApplicationEvent (Event event) {
		if (SmartPartyMasterApplication.UPDATEDB_EVENT.equals(event.getUserType())) handleUpdateMapEvent (event);
	}
	
	
	/*
	 * Handle update DB event from the SPMA, forward it to my own sphere
	 * PRE: appEvent is a UpdateDBEvent from SPMA
	 */
	protected void handleUpdateMapEvent (Event appEvent) {
		EventReceiver sa = SpherePrefs.getEventReceiver();
		
		// extract the new DB
	    RawTextDatabase rawDB = (RawTextDatabase) appEvent.getAttachment();
	    databaseName = rawDB.getDatabaseName();

	    // forward it to the sphere
	    rawDB.isDefaultDB = true;	// switch this to the default DB
	    rawDB.doReloadDB = true;	// load it to the SemanticLocationMapper as well
		AddLocationDBEvent sphereEvent = new AddLocationDBEvent (rawDB);
		sphereEvent.setScope(new TtlEventScope (1));
		sa.queueEvent(sphereEvent);	    
	}
	
	protected void handleMediaSuggestionEvent(Event evt) {
		System.out.println("Got media suggestion request from " + evt.eventproducer);
		Vector history = new Vector();
		int numSuggestions = 1;
		MediaSuggestion ms = new MediaSuggestion(mprefs.getSuggestions(history,numSuggestions),localsphere.getLocalsphereid());
		Event msresponse = new Event();
		System.out.println("Creating response event");
		msresponse.setType(EventType.APPLICATION);
		msresponse.setSubType(EventSubType.RESPONSE);
		msresponse.setUserType(SmartPartyLocationApplication.mediaSuggestion);
		//msresponse.setScope
		msresponse.setAttachment(ms);
		assert(msresponse.attachment!=null);
		localsphere.queueEvent(msresponse);
		System.out.println("Submitted suggestion response event");
	}
	
	protected void handleMediaDeliveryEvent(Event evt) {
		
	}
	
	protected void handleMediaSearchEvent(Event evt) {
		
	}
	
}
