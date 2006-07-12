package panoply.sphere;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.PriorityBlockingQueue;
import panoply.event.ApplicationLaunchEvent;
import panoply.event.Event;
import panoply.event.EventReceiver;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.RegistryEvent;
import panoply.utils.ApplicationLoader;
import panoply.utils.debug.Debug;

public class ComponentLauncher extends EventReceiver implements Runnable {
	
	SphereManager sm;
	PriorityBlockingQueue queue;
	static String moduleName = "ComponentLauncher";
	
	//static int eventinterest[] = 
	
	Thread myThread;
	
	public ComponentLauncher(SphereManager sm) {
		this.sm = sm;
		queue = new PriorityBlockingQueue();
		sm.queueEvent(new RegistryEvent(this));
		myThread = new Thread(this,"ComponentLauncher");
		myThread.start();
	}
	
	@Override
	public void queueEvent(Event evt) {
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
			synchronized(queue) {
				Event evt = (Event) queue.poll();
				if(evt == null) {
					try {
					queue.wait();
					} catch (InterruptedException ie) { }
				} else {
					if(evt.getTypeVal() == EventType.COMPONENT) {
						if(evt.getSubTypeVal() == EventSubType.START) {
							//launch component
							if(evt instanceof ApplicationLaunchEvent) {							
								String appName = (String) evt.attachment;
								System.out.println("launching " + appName);
								ApplicationLoader.launchApplication(appName);
							}
						}
						
					}
					
				}
			}
			
		}
		
	}
}
