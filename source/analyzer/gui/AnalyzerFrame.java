package analyzer.gui;

import java.awt.Cursor;
import java.awt.Dimension;
import java.beans.PropertyVetoException;
import java.io.File;
import java.util.Vector;

import javax.swing.JDesktopPane;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JInternalFrame;
import javax.swing.JOptionPane;
import javax.swing.event.InternalFrameEvent;
import javax.swing.event.InternalFrameListener;

import org.omg.uml.behavioralelements.statemachines.Transition;

import analyzer.ArgoClient;
import analyzer.ScanProtocolAndExecution;
import analyzer.event.AnalyzerEvent;
import analyzer.event.AnalyzerEventMask;
import analyzer.event.EnhancedAnalyzerEventList;
import analyzer.gui.internalframe.EventCausalChainInternalFrame;
import analyzer.gui.internalframe.EventCausalHierarchyInternalFrame;
import analyzer.gui.internalframe.EventListInternalFrame;
import analyzer.gui.internalframe.EventInformationDetailInternalFrame;
import analyzer.gui.internalframe.EventTypeInternalFrame;
import analyzer.gui.internalframe.LogFileInfoInternalFrame;
import analyzer.gui.internalframe.MessageInternalFrame;
import analyzer.gui.internalframe.ObjectTypeInternalFrame;
import analyzer.gui.internalframe.ToolInternalFrame;
import analyzer.gui.internalframe.TransitionTreeInternalFrame;
import analyzer.gui.panel.treepanel.TreePanelNodeSelectionListener;
import analyzer.log.LogDescriptor;
import analyzer.log.StackTraceWrapper;
import analyzer.log.io.TraceLogger;
import analyzer.log.processor.LogProcessor;
import analyzer.log.processor.ParseFragmentException;
import analyzer.object.AnalyzerPreConditionWrapperObject;
import analyzer.protocoldef.PlainParameterList;
import analyzer.protocoldef.ProtocolProject;
import analyzer.protocoldef.UICommand;
import analyzer.protocoldef.XMIImporter;
import analyzer.utils.ExampleFileFilter;

public abstract class AnalyzerFrame extends JFrame{
	
	//********************************************
	//********* USER INTERFACE *******************
	//********************************************
	protected static String dialogName = "Analyzer Viewer";
	JDesktopPane analyzerDesktopPane = null;

	AnalyzerFrameMenuBar menuBar = null;
	EventSelectionListener eventSelectionListener;
	AnlyzerInternalFrameListener analyzerInternalFrameListener;

	LogFileInfoInternalFrame logFileInfoInternalFrame; 
	ObjectTypeInternalFrame objectTypeInternalFrame;
	EventTypeInternalFrame eventTypeInternalFrame;
	MessageInternalFrame ifMessage;
	ToolInternalFrame toolInternalFrame;
	EventInformationDetailInternalFrame eventManipulationInternalFrame;
	
	Vector<JInternalFrame> systemInternalFrames = new Vector<JInternalFrame>();
	Vector<JInternalFrame> userInternalFrames = new Vector<JInternalFrame>();

	ExampleFileFilter specFileFilter; 
	JFileChooser specFileDialog;
	
	protected int firstX = 20;
	protected int firstY = 20;
	protected int secondX = 0; 
	protected int secondY = 0;
	
	//********************************************
	//********* END OF USER INTERFACE ************
	//********************************************

	public static String DEFAULT_LOG_DIR = "/home/panoply/party-log/";
	protected String currentLogDir = DEFAULT_LOG_DIR;
	protected ArgoClient argoClient = null;
	protected XMIImporter xmiImporter = new XMIImporter();
	protected LogProcessor logProcessor = null;
	ProtocolProject protocolProject = null;
	
	// PanoplyLogProcessor logProcessor = null;	// main processor, to capture object & event sumary of log files
	// ProtocolProject protocolProject = null;

	public AnalyzerFrame() {
		super(dialogName);
		
		setPreferredSize(new Dimension(1300, 1000));
		setLayout(null);
		pack();
		analyzerDesktopPane = new JDesktopPane();
		analyzerDesktopPane.setDragMode(JDesktopPane.OUTLINE_DRAG_MODE);
		setContentPane(analyzerDesktopPane);

		menuBar = new AnalyzerFrameMenuBar(this);
		setJMenuBar(menuBar);
		eventSelectionListener = new EventSelectionListener();
		analyzerInternalFrameListener = new AnlyzerInternalFrameListener();

		logFileInfoInternalFrame = new LogFileInfoInternalFrame();
		logFileInfoInternalFrame.setLocation(firstX, firstY);
		addSystemInternalFrame(logFileInfoInternalFrame);
		
		objectTypeInternalFrame = new ObjectTypeInternalFrame();
		objectTypeInternalFrame.setLocation(firstX + 15,
				firstY + 15);
		addSystemInternalFrame(objectTypeInternalFrame);
		
		eventTypeInternalFrame = new EventTypeInternalFrame();
		eventTypeInternalFrame.setLocation(firstX + 30,
				firstY + 30);
		eventTypeInternalFrame.addNodeSelectionListener(eventSelectionListener);
		addSystemInternalFrame(eventTypeInternalFrame);

		secondX = firstX + eventTypeInternalFrame.getWidth() + 20;
		secondY = firstY + eventTypeInternalFrame.getHeight() + 20;
		
		ifMessage = new MessageInternalFrame();
		ifMessage.setLocation(firstX, firstY + eventTypeInternalFrame.getHeight() + 20);
		addSystemInternalFrame(ifMessage);

		
		toolInternalFrame = createToolInternalFrame();
		toolInternalFrame.setLocation(secondX, firstY);
		addSystemInternalFrame(toolInternalFrame);
		
		eventManipulationInternalFrame = new EventInformationDetailInternalFrame(this);
		eventManipulationInternalFrame.setLocation(secondX, secondY);
		addSystemInternalFrame(eventManipulationInternalFrame);
		
		setExtendedState(MAXIMIZED_BOTH);

		// Dialogbox to for user to choose log directory
		specFileDialog = new JFileChooser();
		specFileDialog.setDialogTitle("Choose XMI specification file");
		specFileDialog.setFileSelectionMode(JFileChooser.FILES_ONLY);
		specFileFilter = new ExampleFileFilter();
		specFileFilter.addExtension("xmi");
		specFileDialog.setFileFilter(specFileFilter);
	}
	
	public EventInformationDetailInternalFrame getEventManipulationInternalFrame(){
		return eventManipulationInternalFrame;
	}
	
	public ToolInternalFrame getToolInternalFrame(){
		return toolInternalFrame;
	}
	
	public void setArgoClient(ArgoClient argoclient){
		argoClient = argoclient;
	}
	
	public ToolInternalFrame createToolInternalFrame(){
		return new ToolInternalFrame(this);
	}
	
	public void clearMessageInternalFrame(){
		ifMessage.getMessageTextArea().setText("");
	}
	
	public void printStatus(String status){
		ifMessage.getMessageTextArea().append(status);
	}
	
	public void printlnStatus(String status){
		ifMessage.getMessageTextArea().append(status);
		ifMessage.getMessageTextArea().append("\n");
	}
	
	public void printlnStatus(){
		ifMessage.getMessageTextArea().append("\n");
	}
	
	public void addSystemInternalFrame(JInternalFrame intframe){
		systemInternalFrames.add(intframe);
		analyzerDesktopPane.add(intframe);
		intframe.setVisible(true);
		intframe.moveToFront();
		menuBar.addInternalFrame(intframe);
	}
	
	public void addUserInternalFrame(JInternalFrame intframe){
		userInternalFrames.add(intframe);
		analyzerDesktopPane.add(intframe);
		intframe.addInternalFrameListener(analyzerInternalFrameListener);
		intframe.setVisible(true);
		intframe.moveToFront();
		menuBar.addInternalFrame(intframe);
	}
	
	/**
	 * Reset the logProcessor
	 * @return
	 */
	public abstract void resetLogProcessor();
	
	// ********************************************************************
	// **************** BEGIN LOG FILE ************************************
	// ********************************************************************

	/**
	 * Open a file dialog box to let user select which log file to import
	 */
	public void openFileDialogBoxToImportLog(){
		LogFileBrowserFrame logViewerFrame = createNewLogFileBrowserFrame();
		File logdirfile = new File(currentLogDir);
		File[] subfiles = logdirfile.listFiles();
		File lastmodifieddir = null;
		if (subfiles!=null){
			for (int i=0; i<subfiles.length;i++){
				if (subfiles[i].isDirectory()){
					if (lastmodifieddir==null) lastmodifieddir = subfiles[i];
					else if (subfiles[i].lastModified()>lastmodifieddir.lastModified()) lastmodifieddir = subfiles[i]; 
				}
			}
		} 
		if (lastmodifieddir!=null) logViewerFrame.setLogDirName(lastmodifieddir);
		else logViewerFrame.setLogDirName(currentLogDir);
	}
	
	/**
	 * Create a Frame to allow user to let user select which log file to import
	 * Should be overriden by subclass for specific type of log file (PanoplyLogFileBrowserFrame)
	 * 
	 * @return
	 */
	public LogFileBrowserFrame createNewLogFileBrowserFrame(){
		return new LogFileBrowserFrame(this);
	}
	
	/**
	 * Load (parse) the log files into logProcessor
	 * @param ldv
	 */
	public void setLogDescriptorList(Vector<LogDescriptor> ldv) {
		// clean up the interface
		clearMessageInternalFrame();	
		for (int i=0; i<userInternalFrames.size(); i++){
			try {
				userInternalFrames.get(i).setClosed(true);
			} catch (PropertyVetoException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		System.gc();
		
		try{			
			resetLogProcessor();
			logProcessor.importLog(ldv);
		} catch (ParseFragmentException e){
			JOptionPane.showMessageDialog(this, e.getMessage());
		}
		
		// update the tree listing the log files to be analyzed	
		// infoTabbedPane.update(logProcessor);
		logFileInfoInternalFrame.setLogFileInfoTree(ldv);			
		objectTypeInternalFrame.setObjectTypeTree(logProcessor.getObjectTypeMap());
		eventTypeInternalFrame.setEventTypeTree(logProcessor.getEventTypeMap());
		eventManipulationInternalFrame.reset();
		menuBar.enableTraceAllMenuItem(true);
	}
	
	// ********************************************************************
	// ****************** END LOG FILE ************************************
	// ********************************************************************


	// ********************************************************************
	// **************** BEGIN TRACE COMMAND *******************************
	// ********************************************************************

	/**
	 * Trace and establish all link for pre/post conditions for all events
	 * 
	 */
	public void traceAllEvent(){
		Vector<AnalyzerPreConditionWrapperObject> missingconditionobject = 
			logProcessor.traceAllEvent();
		
		if (missingconditionobject.size()>0){
			printlnStatus("** Missing these condition object:");
			for (int i=0; i<missingconditionobject.size(); i++){
				printlnStatus(missingconditionobject.get(i).toLogString());
				printlnStatus();
			}
			printlnStatus("** End of Missing condition object:");
		}	
		printlnStatus("Trace All DONE...");
	}
	
	public void traceEventBackward(AnalyzerEvent anaevent, int traceLevelOption){
		if (anaevent==null){
			printlnStatus("Please select an event first");
			return;
		}
		
		if (!logProcessor.isTraceAllDone()){ 
			Vector<AnalyzerPreConditionWrapperObject> missingconditionobject = new Vector<AnalyzerPreConditionWrapperObject>();
			Vector<AnalyzerEvent> conditioneventlst = logProcessor.tracePreCondEvent(
					anaevent, 
					LogProcessor.UNBOUND_DEPTH_LEVEL_SEARCH, 
					missingconditionobject);
			printlnStatus("Precondition list ** START **");
			if ((conditioneventlst==null) || (conditioneventlst.size()==0)) {
				printlnStatus("None found");
			} else {
				for (int i=0; i<conditioneventlst.size(); i++){
					printStatus("["+conditioneventlst.get(i).getEventLongTitle()+"] ");
					printlnStatus(conditioneventlst.get(i).toLogString());
					printlnStatus();
				}
			}
	
			if (missingconditionobject.size()>0){
				printlnStatus("Missing these condition object:");
				for (int i=0; i<missingconditionobject.size(); i++){
					printlnStatus(missingconditionobject.get(i).toLogString());
					printlnStatus();
				}
			}
			printlnStatus("Precondition list ** END **");
		}
		
		// infoTabbedPane.traceEvent(anaevent, true, traceLevelOption);

		EventCausalChainInternalFrame eventCausalChainInternalFrame = 
			new EventCausalChainInternalFrame(anaevent, true, traceLevelOption, eventSelectionListener);
		eventCausalChainInternalFrame.setLocation(firstX, firstY);
		addUserInternalFrame(eventCausalChainInternalFrame);
	}

	
	public void traceEventForward(AnalyzerEvent anaevent, int traceLevelOption){
		if (anaevent==null){
			printlnStatus("Please select an event first");
			return;
		}
		// infoTabbedPane.traceEvent(anaevent, false, traceLevelOption);

		EventCausalChainInternalFrame eventCausalChainInternalFrame = 
			new EventCausalChainInternalFrame(anaevent, false, traceLevelOption, eventSelectionListener);
		eventCausalChainInternalFrame.setLocation(firstX, firstY);
		addUserInternalFrame(eventCausalChainInternalFrame);
	}
	
	// ********************************************************************
	// **************** END TRACE COMMAND *********************************
	// ********************************************************************


	
	// ********************************************************************
	// ******************** BEGIN SEARCH LOG ******************************
	// ********************************************************************

	/**
	 * Find all events matchs the transition ID, called from the SearchPanel (when user
	 * click on the search button)
	 * 
	 * @param eventmask:	the mask to find the event
	 * @param sortOption:	option to sort (see EventInstancePanel)
	 */
	/**
	 * Find all events matchs the transition ID, called from the EventInformationDetail 
	 * 
	 * @param transitionid
	 */
	public void searchEventMatchTransition(Transition transition, int matchMode){
		Vector<AnalyzerEvent> allevt = logProcessor.getAnalyzerEventList().getEventVector();
		Vector<AnalyzerEvent> result = ScanProtocolAndExecution.findEventMatchTransition(
				allevt, transition, matchMode);
		EventListInternalFrame eventListInternalFrame = 
			new EventListInternalFrame("Events matched with protocol", 
					result,
					eventSelectionListener);
		eventListInternalFrame.setLocation(firstX, firstY);
		addUserInternalFrame(eventListInternalFrame);
	}

	/**
	 * Find all events satisfied the mask and create a new tab
	 * to show the results, called from the SearchPanel (when user
	 * click on the search button)
	 * 
	 * @param eventmask:	the mask to find the event
	 * @param sortOption:	option to sort (see EventInstancePanel)
	 */
	public void searchEvent(AnalyzerEventMask eventmask, int sortOption){
		// infoTabbedPane.searchEvents(
		// 		logProcessor.getLogDescriptorList(),
		//		eventmask, 
		//		sortOption);
		EventListInternalFrame eventListInternalFrame = 
			new EventListInternalFrame(
					"Events found",
					logProcessor.getLogDescriptorList(),
					eventmask, 
					sortOption,
					eventSelectionListener);
		
		// eventmask.getMaskDataComponent().print();
		
		eventListInternalFrame.setLocation(firstX, firstY);
		addUserInternalFrame(eventListInternalFrame);
	}
	
	public void findStackTraceForSelectedEvent(AnalyzerEvent selectedAnalyzerEvent){
		if (selectedAnalyzerEvent==null){
			printlnStatus("Please select an event first");
			return;
		}
		StackTraceWrapper stackwrapper = TraceLogger.findStackTraceForEvent(selectedAnalyzerEvent);
		if (stackwrapper==null){
			printlnStatus("Can't find stack trace");
			return;			
		}
		printlnStatus("** Stack trace start *** ");
		Vector<String> stacktracestring = stackwrapper.getStackTraceString();
		for (int i=0; i<stacktracestring.size(); i++){
			printlnStatus(stacktracestring.get(i));
		}
		printlnStatus("** Stack trace end *** \n");
	}

	
	/**
	 * Create a new EventManipulationInternalFrame and Show the event detail
	 * @param anaevent
	 */
	public void showAnalyzerEventDetailInNewFrame(AnalyzerEvent anaevent){		
		EventInformationDetailInternalFrame newFrame = new EventInformationDetailInternalFrame(this);
		newFrame.setLocation(secondX, secondY);
		showAnalyzerEventDetail(newFrame, anaevent);
		newFrame.setClosable(true);
		addUserInternalFrame(newFrame);
	}
	
	/**
	 * Show the event detail in an EventManipulationInternalFrame
	 * @param frame
	 * @param anaevent
	 */
	public void showAnalyzerEventDetail(EventInformationDetailInternalFrame frame,
			AnalyzerEvent anaevent){
		printStatus("["+anaevent.getEventLongTitle()+"] ");
		printlnStatus(anaevent.toDetailString());
		printlnStatus();
		frame.newEventSelected(anaevent);		
	}
	
	// ********************************************************************
	// ******************* END SEARCH LOG *********************************
	// ********************************************************************

	

	// ********************************************************************
	// ****************** BEGIN PROTOCCOL FILE ****************************
	// ********************************************************************
	
	public void loadSpecFile(){
		// specFileDialog.setCurrentDirectory(logDirFile);
		int returnVal = specFileDialog.showOpenDialog(this);
		if (returnVal == specFileDialog.APPROVE_OPTION) {
			// set busy cursor
			Cursor oldCursor = this.getCursor();		
			this.setCursor(new Cursor(Cursor.WAIT_CURSOR));	// somehow the fist setcursor never work, so need second one
			
			// load the protocol
			protocolProject = xmiImporter.read(specFileDialog.getSelectedFile().toURI().toString());
			// scan (match) the execution and the protocol
			EnhancedAnalyzerEventList enhancedevtlst = logProcessor.getAnalyzerEventList();
			Vector<AnalyzerEvent> evtlst = enhancedevtlst.getEventVector();
			Vector<AnalyzerEvent> matchedEventList = 
				ScanProtocolAndExecution.scanProtocol(evtlst, protocolProject);
			
			EventListInternalFrame eventListInternalFrame = 
				new EventListInternalFrame("Events matched with protocol", 
						matchedEventList,
						eventSelectionListener);
			eventListInternalFrame.setLocation(firstX, firstY);
			addUserInternalFrame(eventListInternalFrame);
			
			// normal cursor
			this.setCursor(oldCursor);					
		}
	}

	// ********************************************************************
	// ******************** END PROTOCCOL FILE ****************************
	// ********************************************************************


	// ********************************************************************
	// ****************** BEGIN SEARCH PROTOCCOL **************************
	// ********************************************************************

	
	public void displayAllTransitions(){
		Vector<Transition> alltransitionlist = protocolProject.getTransitionList();
		// infoTabbedPane.displayAllTransitions(alltransitionlist);
		TransitionTreeInternalFrame transitionTreeInternalFrame = 
			new TransitionTreeInternalFrame(alltransitionlist,
					eventSelectionListener);
		transitionTreeInternalFrame.setLocation(firstX, firstY);
		addUserInternalFrame(transitionTreeInternalFrame);
	}
	
	public void searchTransition(PlainParameterList paramlst){		
		Vector<Transition> transitionlist = protocolProject.findTransition(paramlst);
		// infoTabbedPane.displayAllTransitions(alltransitionlist);
		TransitionTreeInternalFrame transitionTreeInternalFrame = 
			new TransitionTreeInternalFrame(transitionlist,
					eventSelectionListener);
		transitionTreeInternalFrame.setLocation(firstX, firstY);
		addUserInternalFrame(transitionTreeInternalFrame);		
	}

	
	/**
	 * Create a new EventManipulationInternalFrame and show the transition
	 * @param transition
	 */
	public void showTransitionDetailInNewFrame(Transition transition){		
		EventInformationDetailInternalFrame newFrame = new EventInformationDetailInternalFrame(this);
		newFrame.setLocation(secondX, secondY);
		newFrame.newTransitionSelected(transition);
		newFrame.setClosable(true);
		addUserInternalFrame(newFrame);
	}

	// ********************************************************************
	// ******************** END SEARCH PROTOCCOL **************************
	// ********************************************************************

	
	// ********************************************************************
	// ******************** BEGIN VIEW CONDITION **************************
	// ********************************************************************
	
	public void viewConditionHierachyForSelectedEvent(AnalyzerEvent selectedAnalyzerEvent,
			int direction){
		if (selectedAnalyzerEvent==null){
			printlnStatus("Please select an event first");
			return;
		}
		// infoTabbedPane.viewConditionHierachyForSelectedEvent(selectedAnalyzerEvent, direction);
		EventCausalHierarchyInternalFrame eventCausalHierarchyInternalFrame = 
			new EventCausalHierarchyInternalFrame(selectedAnalyzerEvent, direction, eventSelectionListener);
		eventCausalHierarchyInternalFrame.setLocation(firstX, firstY);
		addUserInternalFrame(eventCausalHierarchyInternalFrame);
	}

	// ********************************************************************
	// ******************** END VIEW CONDITION ****************************
	// ********************************************************************



	// ********************************************************************
	// **************** BEGIN ANALYZER COMMAND ****************************
	// ********************************************************************
	public void whyNotEvent(AnalyzerEventMask eventmask){
		/*
		Vector<AnalyzerEvent> matchedEventList = panoplyLogAnalyzer.whyNotEvent(eventmask);
		
		// infoTabbedPane.displayEvents(matchedEventList, "Suspects");
		EventListInternalFrame eventListInternalFrame = 
			new EventListInternalFrame("Suspcious events", 
					matchedEventList,
					eventSelectionListener);
		eventListInternalFrame.setLocation(firstX, firstY);
		addUserInternalFrame(eventListInternalFrame);
		*/
	}
	// ********************************************************************
	// ****************** END ANALYZER COMMAND ****************************
	// ********************************************************************
	
	// ********************************************************************
	// **************** ARGO COMMAND **************************************
	// ********************************************************************
	
	public void sendCommandToArgo(UICommand uicmd){		
		if ((argoClient==null) || (!argoClient.isConnected())){
			JOptionPane.showMessageDialog(this, "ArgoClient is not setup yet");
			return;			
		}
		argoClient.sendCommand(uicmd);		
	}
	
	
	public void commandByArgo(UICommand uicmd){
    	if (uicmd==null) return;
    	
    	if (uicmd.checkCommand(UICommand.SHOW_TRANSITION_EVENT)){
    		commandByArgoShowTransition(uicmd);
    		commandByArgoAppToFront(uicmd);
    	} else if (uicmd.checkCommand(UICommand.APP_TO_FRONT)){
    		commandByArgoAppToFront(uicmd);
    	}
	}
	
	public void commandByArgoShowTransition(UICommand uicmd){
		Object attch = uicmd.getAttachment();
		if (attch == null){
			JOptionPane.showMessageDialog(this, "Received NULL attachment from Argo");
			return;
		}
		
		Transition trans = protocolProject.findTransitionByTransitionID(attch.toString());
		
		if (trans==null){
			JOptionPane.showMessageDialog(this, "Can not find a transition that matches the request id " + attch.toString());
			return;
		} else{
			printlnStatus("Received transition from Argo " + trans.getName());
			eventManipulationInternalFrame.newTransitionSelected(trans);
		}		
	}
	
	public void commandByArgoAppToFront(UICommand uicmd){
		setVisible(false);
		setVisible(true);
		toFront();
	}
	
	// ********************************************************************
	// **************** END ARGO COMMAND **********************************
	// ********************************************************************

	
	class EventSelectionListener implements TreePanelNodeSelectionListener{
		/* (non-Javadoc)
		 * @see panoply.apps.analyzer.GUI.panel.treepanel.TreePanelNodeSelectionListener#nodeSelected(java.lang.Object)
		 */
		public void nodeSelected(Object selectObject) {
			if (selectObject instanceof AnalyzerEvent){
				showAnalyzerEventDetail(eventManipulationInternalFrame,
						(AnalyzerEvent) selectObject);
			} else if (selectObject instanceof Transition){
				eventManipulationInternalFrame.newTransitionSelected((Transition) selectObject);
			}
		}
	}
	
	class AnlyzerInternalFrameListener implements InternalFrameListener{

		
		public void internalFrameActivated(InternalFrameEvent e) {
			// TODO Auto-generated method stub
			
		}

		
		public void internalFrameClosed(InternalFrameEvent e) {
			// TODO Auto-generated method stub
			
		}

		
		/* (non-Javadoc)
		 * @see javax.swing.event.InternalFrameListener#internalFrameClosing(javax.swing.event.InternalFrameEvent)
		 */
		public void internalFrameClosing(InternalFrameEvent e) {
			// TODO Auto-generated method stub
			menuBar.removeInternalFrame(e.getInternalFrame());
		}

		
		public void internalFrameDeactivated(InternalFrameEvent e) {
			// TODO Auto-generated method stub
			
		}

		
		public void internalFrameDeiconified(InternalFrameEvent e) {
			// TODO Auto-generated method stub
			
		}

		
		public void internalFrameIconified(InternalFrameEvent e) {
			// TODO Auto-generated method stub
			
		}

		
		public void internalFrameOpened(InternalFrameEvent e) {
			// TODO Auto-generated method stub
			
		}
		
	}
}
