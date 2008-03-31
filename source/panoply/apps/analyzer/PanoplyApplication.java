package panoply.apps.analyzer;

import java.util.concurrent.LinkedBlockingQueue;

import panoply.event.EventMatcher;
import panoply.event.RegistryEvent;
import panoply.sphere.SphereApp;

public class PanoplyApplication extends SphereApp implements Runnable {
	static String ModuleName = "PanoplyApplication";
	LinkedBlockingQueue eventQueue;

	public PanoplyApplication() {
		super();
		eventQueue = new LinkedBlockingQueue();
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