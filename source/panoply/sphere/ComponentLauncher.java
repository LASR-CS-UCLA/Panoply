package panoply.sphere;

import java.util.concurrent.PriorityBlockingQueue;
import panoply.event.ApplicationLaunchEvent;
import panoply.event.Event;
import panoply.event.EventReceiver;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.RegistryEvent;
import panoply.utils.ApplicationLoader;
import panoply.utils.debug.Debug;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.CodeID;

public class ComponentLauncher extends EventReceiver implements Runnable {
	
	SphereManager sm;
	PriorityBlockingQueue queue;
	static String moduleName = "ComponentLauncher";
	
	//static int eventinterest[] = 
	
	Thread myThread;
	
	public ComponentLauncher(SphereManager sm) {
		this.sm = sm;
		super.setOutgoingEventHandler(sm);
		queue = new PriorityBlockingQueue();
		sendMyEvent(new RegistryEvent(this));
		myThread = new Thread(this,"ComponentLauncher");
		myThread.start();
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				CodeID.P_COMPONENT_LAUNCHER_CREATE,
				this,		// createdObject
				sm, 		// creatorObject
				sm,			// unknown conditionEvent
				null		// no param
				);
	}
	
	@Override
	public void queueEvent(Event evt) {
		logEventQueued(evt);		// logging trace for analyzer
		synchronized(queue) {
			queue.offer(evt);
			queue.notifyAll();
		}
	}

	@Override
	public int[] getEventInterest() {
		return new int[] {EventType.COMPONENT};
	}

	@Override
	public String[] getUserInterest() {
		return null;
	}

	public void run() {
		if(Debug.on) Debug.println(moduleName,Debug.INFO,moduleName+ " started.");
		while(true) {
				Event evt = (Event) queue.poll();
				if(evt == null) {
					try {
                        synchronized(queue) {
                            if(queue.peek() == null)
                                queue.wait();
                        }
					} catch (InterruptedException ie) { }
				} else {
					if(evt.getTypeVal() == EventType.COMPONENT) {
						if(evt.getSubTypeVal() == EventSubType.START) {
							if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
									CodeID.P_COMPONENT_START_PROCESS,
									evt,		// analyzerEventInterface
									this 		// processor
									);
							//launch component
							if(evt instanceof ApplicationLaunchEvent) {							
								String appName = (String) evt.attachment;
								SphereApp sa = null;
								if (evt.getUserType()==null) sa = ApplicationLoader.launchApplication(appName);
								else sa = ApplicationLoader.launchApplication(appName, new Object[] {evt.getUserType()});
								if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
										CodeID.P_COMPONENT_LAUNCHER_LAUNCH, 	// protocol id
										sa,			// createdObject
										this, 		// creatorObject
										evt,		// conditionEvent
										null		// no param
										);
							}
						}
						
					}
					
				}
			
		}
		
	}
}
