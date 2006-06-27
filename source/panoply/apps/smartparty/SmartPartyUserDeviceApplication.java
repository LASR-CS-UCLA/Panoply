package panoply.apps.smartparty;

import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.AddLocationDBEvent;
import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventReceiver;
import panoply.event.EventType;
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
	
	/**
	 * @param args
	 */
	public SmartPartyUserDeviceApplication() {
		super();
        initialize(this);
        setSphereApp(this);
        setAppName("SmartPartyInitApplication");
        databaseDirName = SpherePrefs.getProperty(SemanticLocationMapper.DefaultDBDirStringTag,
                  DefaultDatabaseDirName);
        /* Create our EventMatcher to register for events we're interested in */
        EventMatcher ed = EventMatcher.createEventMatcher(null, new String[] {
        SmartPartyMasterApplication.UPDATEDB_EVENT
        });            
        localsphere.queueEvent(new RegistryEvent(ed)); 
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
					if(SmartPartyMasterApplication.UPDATEDB_EVENT.equals(evt.getUserType())) {
						handleUpdateMapEvent (evt);
					}
				}
			}
		
		}		
	}

	@Override
	public void queueEvent(Event evt) {
		// TODO Auto-generated method stub
		synchronized(queue) {
			queue.offer(evt);
			queue.notifyAll();
		}
	}
	
	/*
	 * Handle update DB event from the master, forward it to my own sphere
	 * PRE: event is a UpdateDBEvent from SPMA
	 */
	protected void handleUpdateMapEvent (Event appEvent) {
		EventReceiver sa = SpherePrefs.getEventReceiver();
		
		// extract the new DB
	    RawTextDatabase rawDB = (RawTextDatabase) appEvent.getAttachment(); 

	    // forward it to the sphere
		AddLocationDBEvent sphereEvent = new AddLocationDBEvent (rawDB);
		sphereEvent.setScope(new TtlEventScope (1));
		sa.queueEvent(sphereEvent);	    
	}
}
