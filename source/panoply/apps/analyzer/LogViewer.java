package panoply.apps.analyzer;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.concurrent.LinkedBlockingQueue;
import javax.swing.JFrame;
import panoply.apps.smartparty.GuestPreferencesGUI;
import panoply.event.EventMatcher;
import panoply.event.RegistryEvent;
import panoply.sphere.SphereApp;
import panoply.sphere.SpherePrefs;

import analyzer.utils.*;

public class LogViewer extends SphereApp implements Runnable{
	static String ModuleName = "LogViewer";
	LinkedBlockingQueue eventQueue;
	LogViewerFrame logViewerFrame;

	public LogViewer(){
        super();
        eventQueue = new LinkedBlockingQueue();
        setAppName(ModuleName);
        initialize();
	}
	
	public void initialize(){
		super.initialize(this);
        EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(), getUserInterest());        
        sendMyEvent(new RegistryEvent(ed));
		new Thread(this).start();

		logViewerFrame = new LogViewerFrame();
		String defaultLogDirName = SpherePrefs.getProperty(LogCollector.COLLECTED_LOG_DIR_STRING_TAG,
                LogCollector.DEFAULT_COLLECTED_LOG_DIR);
		logViewerFrame.setLogDirName(defaultLogDirName);
	}
	
	public void run(){
		while (true) {
			try {
				Thread.sleep(100);
			} catch (Exception e){}
		}
	}
    
    public static void main(String args[]){
        LogViewer lv = new LogViewer();
    }
}
