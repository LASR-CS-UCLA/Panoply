package panoply.apps.analyzer;

import java.util.concurrent.LinkedBlockingQueue;
import panoply.apps.analyzer.event.*;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.event.DropEvent;
import panoply.event.EventMatcher;
import panoply.event.EventSubType;
import panoply.event.RegistryEvent;
import panoply.sphere.SphereApp;


public class LogViewer extends SphereApp implements Runnable {
	static String ModuleName = "LogViewer";
	LinkedBlockingQueue eventQueue;
	// LogViewerFrame logViewerFrame;
	AnalyzerViewer analyzerFrame = null;

	public LogViewer() {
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

		ArgoClient argoClient = new ArgoClient();
		
		analyzerFrame = new AnalyzerViewer(this);
		analyzerFrame.setVisible(true);		
		analyzerFrame.setArgoClient(argoClient);
		argoClient.setAnalyzerViewerInstance(analyzerFrame);
		
        // new Thread(argoClient, "ArgoClient").start();
		
		// new Thread(this).start();
		/*
		logViewerFrame = new LogViewerFrame(this);
		String defaultLogDirName = SpherePrefs.getProperty(
				PanoplyPreferenceTag.COLLECTED_LOG_DIR_STRING,
				PanoplyPreferenceTag.DEFAULT_LOG_ANALYZER_DIR);
		logViewerFrame.setLogDirName(defaultLogDirName);
		*/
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
