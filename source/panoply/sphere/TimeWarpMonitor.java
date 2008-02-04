package panoply.sphere;

import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.event.TimeWarpEvent;
import panoply.utils.debug.Debug;

public class TimeWarpMonitor implements Runnable {
	public static long TIMEMULTIPLIER = 5;
	public static long MONITORINTERVAL = 1000;
	SphereManager sm;
	Thread twthread;
	public TimeWarpMonitor(SphereManager sm) {
		this.sm = sm;
		twthread = new Thread(this,"TimeWarpMonitor");
		twthread.start();
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				this,		// createdObject
				sm, 		// creatorObject
				null		// unknown conditionEvent
				);
	}
	
	public void run() {
		long time = System.currentTimeMillis();
		while(true) {
			
			try {
				Thread.sleep(MONITORINTERVAL);
			} catch (InterruptedException ie) {}
			long newtime = System.currentTimeMillis();
			if(newtime>((TIMEMULTIPLIER*MONITORINTERVAL)+time)) {
				if(Debug.on) Debug.println("TimeWarpMonitoring",Debug.INFO,"Doing the TimeWarp");
				sm.queueEvent(new TimeWarpEvent(newtime-time));
			}
			time = newtime;
		}
		
	}
}

