package panoply.apps.analyzer;

import java.util.concurrent.LinkedBlockingQueue;
import panoply.apps.analyzer.GUI.LogViewerFrame;
import panoply.event.EventMatcher;
import panoply.event.RegistryEvent;
import panoply.sphere.SphereApp;
import panoply.sphere.SpherePrefs;


public class LogViewer extends SphereApp implements Runnable {
	static String ModuleName = "LogViewer";
	LinkedBlockingQueue eventQueue;
	LogViewerFrame logViewerFrame;

	public LogViewer() {
		super();
		eventQueue = new LinkedBlockingQueue();
		setAppName(ModuleName);
		initialize();
		
		analyzer.protocoldef.XMIImporter importer = new analyzer.protocoldef.XMIImporter();
		importer.read("file:/root/sample1.xmi");
	}

	public void initialize() {
		super.initialize(this);
		EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(),
				getUserInterest());
		sendMyEvent(new RegistryEvent(ed));
		// new Thread(this).start();
		logViewerFrame = new LogViewerFrame();
		String defaultLogDirName = SpherePrefs.getProperty(
				PanoplyPreferenceTag.COLLECTED_LOG_DIR_STRING,
				PanoplyPreferenceTag.DEFAULT_LOG_ANALYZER_DIR);
		logViewerFrame.setLogDirName(defaultLogDirName);
	}

	public void run() {
		while (true) {
			try {
				Thread.sleep(100);
			} catch (Exception e) {
			}
		}
	}

	public static void main(String args[]) {
		LogViewer lv = new LogViewer();
	}
}
