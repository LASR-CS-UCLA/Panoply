package panoply.apps.analyzer.log.io;

import java.util.concurrent.LinkedBlockingQueue;
import panoply.apps.analyzer.PanoplyPreferenceTag;
import panoply.apps.analyzer.log.PanoplyLogFragmentContent;
import panoply.apps.analyzer.log.PanoplyLogFragmentDescriptor;
import panoply.event.Event;
import panoply.event.DirectedEvent;
import panoply.event.EventMatcher;
import panoply.event.EventReceiver;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.JoinEvent;
import panoply.event.MembershipQueryEvent;
import panoply.event.RegistryEvent;
import panoply.iface.Interface;
import panoply.network.Network;
import panoply.sphere.SphereManager;
import panoply.sphere.SpherePrefs;
import panoply.sphere.SphereApp;
import panoply.utils.debug.Debug;

public class LogProvider extends SphereApp implements Runnable {
	public final static String ModuleName = "LogProvider";
	public String logCollectorAddress;
	protected long lastCollectorBeacon;
	LinkedBlockingQueue eventQueue;

	public void init() {
		eventQueue = new LinkedBlockingQueue();
		lastCollectorBeacon = 0;
		logCollectorAddress = SpherePrefs.getProperty(
				PanoplyPreferenceTag.ANALYZER_LOG_COLLECTOR_ADDRESS,
				PanoplyPreferenceTag.DEFAULT_LOG_COLLECTER_ADDRESS);
		if (logCollectorAddress != null) {
			sendMyEvent(new JoinEvent(new Network(logCollectorAddress)));
		} else {
			if (Debug.on)
				Debug.println(ModuleName, Debug.WARNING,
						"Log Collector Address is null");
		}
	}

	public LogProvider() {
		super();
		if (Debug.on)
			Debug.println(ModuleName, Debug.DETAIL, "in Constructor");
		initialize(this);
		setSphereApp(this);
		setAppName(ModuleName);
		init();
		EventMatcher ed = EventMatcher.createEventMatcher(
				new int[] { EventType.MEMBERSHIP },
				new String[] { LogCollector.ANALYZER_LOG_COLLECTOR_EVENT });
		sendMyEvent(new RegistryEvent(ed));
		Thread t = new Thread(this, ModuleName);
		t.start();
	}

	public static void main(String args[]) {
		LogProvider logProvider = new LogProvider();
		// Interface.createAndStart();
	}

	public void queueEvent(Event event) {
		super.queueEvent(event);
		synchronized (eventQueue) {
			eventQueue.offer(event);
			eventQueue.notifyAll();
		} // sync
	}

	public void run() {
		while (true) {
			if (System.currentTimeMillis() - lastCollectorBeacon > LogCollector.COLLECTOR_BEACON_TIMEOUT + 5000)
				probeCollector();
			synchronized (eventQueue) {
				Event evt = (Event) eventQueue.poll();
				if (evt == null) {
					try {
						eventQueue.wait(1000);
					} catch (InterruptedException ie) {
					}
				} else {
					if (evt.getTypeVal() == EventType.APPLICATION)
						handleApplicationEvent(evt);
					else if (evt.getTypeVal() == EventType.MEMBERSHIP)
						handleMembershipEvent(evt);
				} // else
			} // sync
		} // while
	}

	protected void handleApplicationEvent(Event event) {
		// System.out.println(event);
		if (LogCollector.ANALYZER_LOG_COLLECTOR_EVENT.equals(event.getUserType())) {
			if (event.getSubTypeVal() == EventSubType.ADVERTISING) {
				// receiving advertising from collector
				lastCollectorBeacon = System.currentTimeMillis();
				sendRegisterEvent();
			} else if (event.getSubTypeVal() == EventSubType.REMOVE) {
				// receiving remove file request from collector
				// lastCollectorBeacon = System.currentTimeMillis();
				handleRemoveFileEvent(event);
			} else if (event.getSubTypeVal() == EventSubType.REQUEST) {
				// receiving remove file request from collector
				// lastCollectorBeacon = System.currentTimeMillis();
				handleRequestFileEvent(event);
			}
		}
	}

	/**
	 * Send register event to the collector
	 */
	protected void sendRegisterEvent() {
		LogFileStatus lfs = PanoplyFileLogger.getAllLogFileStatus(false); // no
																			// need
																			// to
																			// parse
																			// entry
																			// detail
		if (Debug.on)
			Debug.print(ModuleName, Debug.INFO, "Holding "
					+ lfs.logFileDes.size() + " log files");
		lfs.ownerSphereID = getLocalSphereID();
		Event e = new Event();
		e.setType(EventType.APPLICATION);
		e.setUserType(LogCollector.ANALYZER_LOG_COLLECTOR_EVENT);
		e.setSubType(EventSubType.REGISTER);
		e.setAttachment(lfs);
		sendMyEvent(e);
	}

	/**
	 * @param event
	 *            MUST be a remove Log File Event
	 */
	protected void handleRemoveFileEvent(Event event) {
		PanoplyLogFragmentDescriptor lfd = (PanoplyLogFragmentDescriptor) event.getAttachment();
		if (lfd == null) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING,
						"Null pointer in remove log file event");
			return;
		}
		if (getLocalSphereID().equals(lfd.sphereOwner)) {
			if (Debug.on) {
				Debug.print(ModuleName, Debug.INFO, "Removing Log file "
						+ lfd.fileName + " " + lfd.endEntryIndex + " "
						+ lfd.sphereOwner);
			}
			PanoplyFileLogger.removeFile(lfd.dirName, lfd.fileName,
					LogCollector.DEFAULT_COLLECTED_LOG_DIR_FILE_MARKER_NAME);
		} // if
	}

	/**
	 * @param event
	 *            MUST be a request Log File Event
	 */
	protected void handleRequestFileEvent(Event event) {
		PanoplyLogFragmentDescriptor lfd = (PanoplyLogFragmentDescriptor) event.getAttachment();
		if (lfd == null) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING,
						"Null pointer in request log file event");
			return;
		}
		if (getLocalSphereID().equals(lfd.sphereOwner)) {
			if (Debug.on) {
				String t = "";
				panoply.sphere.SphereID[] path = event.getVisitedSpheres();
				for (int i = 0; i < path.length; i++) {
					t = t + path[i].getSphereVMID() + " ";
				}
				Debug.print(ModuleName, Debug.INFO, "Receive request Log file "
						+ lfd.fileName + " " + lfd.endEntryIndex + " "
						+ lfd.sphereOwner + " " + t);
			}
			// read the local log file
			PanoplyLogFragmentContent lfc = PanoplyFileLogger.readFile(
					lfd.dirName, lfd.fileName, lfd.endEntryIndex + 1,
					lfd.maxNumEntryToTransfer);
			if (lfc != null) {
				// deliver it
				lfc.sphereOwner = getLocalSphereID();
				Event e = new Event();
				e.setType(EventType.APPLICATION);
				e.setUserType(LogCollector.ANALYZER_LOG_COLLECTOR_EVENT);
				e.setSubType(EventSubType.RESPONSE);
				e.setAttachment(lfc);
				// sendMyEvent(new DirectedEvent(e, event.getVisitedSpheres()));
				sendMyEvent(new DirectedEvent(e, event.getVisitedSpheres()));
				// sendMyEvent(e);
				if (Debug.on)
					Debug.print(ModuleName, Debug.INFO, "Sending "
							+ (lfc.endEntryIndex - lfc.startEntryIndex + 1)
							+ " entries for Log file " + lfd.fileName);
			}
		} // if
	}

	protected void handleMembershipEvent(Event event) {
		// System.out.println("Receiving "+event);
	}

	protected void requestMembership() {
		MembershipQueryEvent mqe = new MembershipQueryEvent();
		sendMyEventAndFlush(mqe);
	}

	protected void probeCollector() {
		if (logCollectorAddress != null) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.INFO, getLocalSphereID()
						+ ": probe LogCollector ");
			sendMyEvent(new JoinEvent(new Network(logCollectorAddress)));
		}
		lastCollectorBeacon = System.currentTimeMillis();
	}
}
