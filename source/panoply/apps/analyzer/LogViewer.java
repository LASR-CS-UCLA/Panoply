package panoply.apps.analyzer;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.concurrent.LinkedBlockingQueue;
import javax.swing.JFrame;
import panoply.apps.smartparty.GuestPreferencesGUI;
import panoply.event.EventMatcher;
import panoply.event.RegistryEvent;
import panoply.sphere.SphereApp;

public class LogViewer extends SphereApp implements Runnable{
	static String ModuleName = "LogViewer";
	LinkedBlockingQueue eventQueue;
	JFrame logViewerFrame;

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

		logViewerFrame = new JFrame("Log Viewer");
		logViewerFrame.setPreferredSize(new Dimension(1250,600));
        //prefIface.setLayout(new GridLayout(2,1));
		logViewerFrame.setLayout(new BorderLayout());
		logViewerFrame.pack();
        logViewerFrame.setVisible(true);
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
