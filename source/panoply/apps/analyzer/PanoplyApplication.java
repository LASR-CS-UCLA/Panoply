package panoply.apps.analyzer;

import panoply.event.EventMatcher;
import panoply.event.RegistryEvent;
import panoply.sphere.SphereApp;

/**
 * @author Nam Nguyen
 * 
 * A panoply application.  Used to generate test case (drop/undrop event while
 * a panoply app is running)
 *
 */
public class PanoplyApplication extends SphereApp implements Runnable {
	static String ModuleName = "PanoplyApplication";

	public PanoplyApplication() {
		super();
		setAppName(ModuleName);
		initialize();
	}

	public void initialize() {
		super.initialize(this);
		EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(),
				getUserInterest());
		sendMyEvent(new RegistryEvent(ed));
	}

	public void run() {
		while (true) {
			try {
				Thread.sleep(100);
			} catch (Exception e) {
			}
		}
	}
}