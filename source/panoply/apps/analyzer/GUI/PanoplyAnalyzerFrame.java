package panoply.apps.analyzer.GUI;

import analyzer.gui.AnalyzerFrame;
import analyzer.gui.LogFileBrowserFrame;
import analyzer.gui.internalframe.ToolInternalFrame;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.*;
import panoply.apps.analyzer.GUI.internalframe.PanoplyToolInternalFrame;
import panoply.apps.analyzer.log.processor.PanoplyLogProcessor;

import panoply.event.*;
import panoply.network.*;
import panoply.sphere.SpherePrefs;

/**
 * @author Nam Nguyen
 * 
 * AnalyzerViewer:
 * 		launched by LogViewerFrame 
 * 		view and display statistic numbers of selected log files/fragments
 * 					_ Object types
 * 					_ Event types
 * 
 */
public class PanoplyAnalyzerFrame extends AnalyzerFrame {
	PanoplyApplication panoplyApplication = null;
	
	//********************************************
	//********* USER INTERFACE *******************
	//********************************************

		
	//********************************************
	//********* END OF USER INTERFACE ************
	//********************************************

	public PanoplyAnalyzerFrame(AnalyzerApp parent) {
		super();
		
		currentLogDir = "/root/party-log/";
				
		resetLogProcessor();	
		
		/*
		searchPanel = new SearchPanel(this);		
		searchPanel.setBounds(infoTabbedPane.getX()+infoTabbedPane.getWidth() + 20,
				infoTabbedPane.getY(), 720, 410);
		searchPanel.setBorder(
	            BorderFactory.createCompoundBorder(
	                    BorderFactory.createCompoundBorder(
	                                    BorderFactory.createTitledBorder("Search"),
	                                    BorderFactory.createEmptyBorder(5,5,5,5)),
	                                    searchPanel.getBorder()));
	    add(searchPanel);
	    */
	    
	    // Output text		
		// ifMessage = new MessageInternalFrame();
		// addSystemInternalFrame(ifMessage);
		/*
		statusTextArea = new JTextArea();
		statusTextArea.setEditable(false);
		statusTextArea.setName("Description");
		statusTextArea.setText("");
		statusTextArea.setLineWrap(true);
        statusTextArea.setWrapStyleWord(true);
        JScrollPane areaScrollPane = new JScrollPane(statusTextArea);
        areaScrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        areaScrollPane.setBounds(infoTabbedPane.getX(),
        		infoTabbedPane.getY() + infoTabbedPane.getHeight()+30, 500, 400);
        areaScrollPane.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                                BorderFactory.createTitledBorder("Status"),
                                BorderFactory.createEmptyBorder(5,5,5,5)),
                areaScrollPane.getBorder()));
                
		add(areaScrollPane);
		*/
		
		
		/*
		selectedEventPanel = new SelectedEventPanel(this);
		selectedEventPanel.setBounds(searchPanel.getX(), 
				searchPanel.getY() + searchPanel.getHeight() + 30, 720, 420);
		selectedEventPanel.setBorder(
	            BorderFactory.createCompoundBorder(
	                    BorderFactory.createCompoundBorder(
	                                    BorderFactory.createTitledBorder("Selected Event"),
	                                    BorderFactory.createEmptyBorder(5,5,5,5)),
	                                    selectedEventPanel.getBorder()));
		add(selectedEventPanel);
		*/
				
	}
	
	/* (non-Javadoc)
	 * @see analyzer.gui.AnalyzerViewer#resetLogProcessor()
	 */
	public void resetLogProcessor(){
		logProcessor = new PanoplyLogProcessor();
	}
	
	/* (non-Javadoc)
	 * @see analyzer.gui.AnalyzerViewer#createToolInternalFrame()
	 */
	public ToolInternalFrame createToolInternalFrame(){
		return new PanoplyToolInternalFrame(this);
	}
	
	/* (non-Javadoc)
	 * @see analyzer.gui.AnalyzerViewer#createNewLogFileBrowserFrame()
	 */
	public LogFileBrowserFrame createNewLogFileBrowserFrame(){
		return new PanoplyLogFileBrowserFrame(this);
	}

	/**
	 * Called when a new object is selected
	 * If object is AnalyzerEvent or Transition, SelectedEvent panel
	 * will display the detail infos of the object
	 * 
	 * @param object: the newly selected object
	 */
	/*
	public void objectSelected(Object object){
		if (object instanceof AnalyzerEvent){
			AnalyzerEvent anaevent = (AnalyzerEvent) object;
			printStatus("["+anaevent.getEventLongTitle()+"] ");
			printlnStatus(anaevent.toDetailString());
			printlnStatus();
			eventManipulationInternalFrame.newEventSelected(anaevent);
		} else if (object instanceof Transition){
			Transition transition = (Transition) object;
			eventManipulationInternalFrame.newTransitionSelected(transition);
		}
	}
	*/
	
	public void dropEvent(EventToDrop evttodrop){
		if (panoplyApplication==null) panoplyApplication = new PanoplyApplication();
        Network spherenet = new Network("131.179.192.170:1066");
        JoinEvent je = new JoinEvent(spherenet);
        je.manuallyGenerated = true;
		panoplyApplication.sendMyEvent(new DropEvent(EventSubType.REGISTER,evttodrop));
	}
	
	public void undropEvent(EventToDrop evttodrop){
		if (panoplyApplication==null) panoplyApplication = new PanoplyApplication();
        Network spherenet = new Network("131.179.192.170:1066");
        JoinEvent je = new JoinEvent(spherenet);
        je.manuallyGenerated = true;
		panoplyApplication.sendMyEvent(new DropEvent(EventSubType.UNREGISTER,evttodrop));
	}
}
