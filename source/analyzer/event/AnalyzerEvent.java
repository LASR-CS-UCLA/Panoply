/**
pdate * AnalyzerEvent
 * AnalyzerEvent describe an event for the analyzer
 * This event will be specified by the developer, and it can be anything:
 * 		Message sent/received, object created, etc.
 * 
 * 
 * Note:
 * 		_ Support physical/logical timestamp of when the event created
 * 			Physical timestamp is the time of Java VM clock (Date object)
 * 			Logical timestamp (more like a counter) supports partial order
 * 				Leslie Lamport - "Time, Clocks, and the ordering of Events
 * 						in a Distributed System", Comm. of the ACM, 1978  
 */

package analyzer.event;

import java.io.*;
import java.util.*;
import panoply.utils.debug.Debug;

import analyzer.*;		
import analyzer.log.*;
import analyzer.object.AnalyzerConditionWrapperObject;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerObjectState;
import analyzer.object.AnalyzerObjectType;
import analyzer.object.AnalyzerPostConditionWrapperObject;
import analyzer.object.AnalyzerPreConditionWrapperObject;
import analyzer.object.DefaultStatelessAnalyzerObject;
import analyzer.utils.ComponentIndices;

public class AnalyzerEvent implements Serializable, LogEntryObject, AnalyzerObject {

	// ********************************************************************
	// some constant
	
	private static final long serialVersionUID =  -5656343116826990414L;
	public static String ModuleName = "AnalyzerEvent";
	
	public final static String EVENT_SEPERATOR_TOKEN = "^";
	public final static String EVENT_TIMESTAMP_TAG = "ets";
	public final static String EVENT_PRODUCER_TAG = "ep";
	public final static String EVENT_PRODUCER_TYPE_TAG = "ept";
	public final static String EVENT_PRODUCER_ATTR_TAG = "epa";
	public final static String EVENT_SENDER_TAG = "es";
	public final static String EVENT_SENDER_TYPE_TAG = "est";
	public final static String EVENT_SENDER_ATTR_TAG = "esa";
	public final static String EVENT_RECEIVER_TAG = "er";
	public final static String EVENT_RECEIVER_TYPE_TAG = "ert";
	public final static String EVENT_RECEIVER_ATTR_TAG = "era";
	public final static String EVENT_FINAL_RECEIVER_TAG = "efr";
	public final static String EVENT_FINAL_RECEIVER_TYPE_TAG = "efrt";
	public final static String EVENT_FINAL_RECEIVER_ATTR_TAG = "efra";
	public final static String EVENT_STATUS_TAG = "estat";
	public final static String ANALYZER_EVENT_TYPE_TAG = "aet";
	public final static String USER_DEF_ID_TAG = "udid";
	public final static String EVENT_TYPE_TAG = "et";
	public final static String EVENT_SUB_TYPE_TAG = "esubt";
	public final static String SELF_GEN_EVENT_ID_TAG = "sgeid";
	public final static String PRE_COND_TAG = "pre";
	public final static String HIERACHY_PRE_COND_TAG = "preh";
	public final static String PRE_COND_CLOSE_TAG = "/pre";
	public final static String PRE_COND_TYPE_TAG = "pretype";
	public final static String PRE_COND_UID_TAG = "preuid";
	public final static String EVENT_CONTENT_TAG = "ec";
	public final static String STATE_OPEN_TAG = "state";
	public final static String STATE_CLOSE_TAG = "/state";
	public final static String EVENT_STATE_SELF_ID_TAG = "essid";
	public final static String EVENT_STATE_LOG_FILE_TAG = "eslf";
	public final static String EVENT_STATE_BRANCH_VERSION_TAG = "esbv";
	public final static String EVENT_PRECOND_LEN_TAG = "prelen";
	public final static String EVENT_POSTCOND_LEN_TAG = "postlen";
	
	public final static String TIMESTAMP_COMPONENT_NAME = "Timestamp";	
	public final static String ANA_EVT_TYPE_COMPONENT_NAME = "Analyzer Event Type";	
	public final static String STATUS_COMPONENT_NAME = "Status";	
	public final static String UID_COMPONENT_NAME= "User ID";	
	public final static String SID_COMPONENT_NAME = "Self ID";	
	public final static String PRODUCER_COMPONENT_NAME = "Producer";		
	public final static String PRODUCER_TYPE_COMPONENT_NAME = "Producer Type";
	public final static String SENDER_COMPONENT_NAME = "Sender";		
	public final static String SENDER_TYPE_COMPONENT_NAME = "Sender Type";
	public final static String RECEIVER_COMPONENT_NAME = "Receiver";		
	public final static String RECEIVER_TYPE_COMPONENT_NAME = "Receiver Type";
	public final static String FINAL_RECEIVER_COMPONENT_NAME = "Final Receiver";		
	public final static String FINAL_RECEIVER_TYPE_COMPONENT_NAME = "Final Receiver Type";
	public final static String PRECONDITION_COMPONENT_NAME = "Condition";
	public final static String PRECONDITION_LEN_COMPONENT_NAME = "PreCond Length";
	public final static String POSTCONDITION_LEN_COMPONENT_NAME = "PostCond Length";
	public final static String DIR_NAME_COMPONENT_NAME = "Directory";
	public final static String FILE_NAME_COMPONENT_NAME = "File";
	
	// index for GUI components
	public final static int TIMESTAMP_COMPONENT_IDX = 0;	
	public final static int ANA_EVT_TYPE_COMPONENT_IDX = 1;	
	public final static int STATUS_COMPONENT_IDX = 2;	
	public final static int UID_COMPONENT_IDX = 3;	
	public final static int SID_COMPONENT_IDX = 4;	
	public final static int PRODUCER_COMPONENT_IDX = 5;		
	public final static int PRODUCER_TYPE_COMPONENT_IDX = 6;
	public final static int SENDER_COMPONENT_IDX = 7;		
	public final static int SENDER_TYPE_COMPONENT_IDX = 8;
	public final static int RECEIVER_COMPONENT_IDX = 9;		
	public final static int RECEIVER_TYPE_COMPONENT_IDX = 10;
	public final static int FINAL_RECEIVER_COMPONENT_IDX = 11;		
	public final static int FINAL_RECEIVER_TYPE_COMPONENT_IDX = 12;
	public final static int PRECONDITION_COMPONENT_IDX = 13;
	public final static int PRECONDITION_LEN_COMPONENT_IDX = 14;
	public final static int POSTCONDITION_LEN_COMPONENT_IDX = 15;
	public final static int DIR_NAME_COMPONENT_IDX = 16;
	public final static int FILE_NAME_COMPONENT_IDX = 17;
	
	// by the order of how it will be displayed in the GUI 
	public final static int[] DEFAULT_GUI_COMPONENT_IDXS = new int[] {
																	TIMESTAMP_COMPONENT_IDX,
																	ANA_EVT_TYPE_COMPONENT_IDX,
																	STATUS_COMPONENT_IDX,
																	UID_COMPONENT_IDX,
																	SID_COMPONENT_IDX,
																	PRODUCER_COMPONENT_IDX,
																	PRODUCER_TYPE_COMPONENT_IDX,
																	SENDER_COMPONENT_IDX,
																	SENDER_TYPE_COMPONENT_IDX,
																	RECEIVER_COMPONENT_IDX,
																	RECEIVER_TYPE_COMPONENT_IDX,
																	FINAL_RECEIVER_COMPONENT_IDX,
																	FINAL_RECEIVER_TYPE_COMPONENT_IDX,
																	PRECONDITION_LEN_COMPONENT_IDX,
																	POSTCONDITION_LEN_COMPONENT_IDX,
																	DIR_NAME_COMPONENT_IDX,	
																	FILE_NAME_COMPONENT_IDX							
															}; 

	/*
	 * Event Status code
	 * 
	 */
	public final static int EVENTSTATUS_FIRSTENTRY = -1;
	public final static int EVENTSTATUS_UNDEFINED = -1;
	public final static int EVENTSTATUS_SENDING = 0;
	public final static int EVENTSTATUS_SENT = 1;
	public final static int EVENTSTATUS_RECVING = 2;
	public final static int EVENTSTATUS_RECVED = 3;
	public final static int EVENTSTATUS_PROCESSING = 4;
	public final static int EVENTSTATUS_PROCESSED = 5;
	public final static int EVENTSTATUS_QUEUEING = 6;
	public final static int EVENTSTATUS_QUEUED = 7;
	public final static int EVENTSTATUS_POLLED = 8;
	public final static int EVENTSTATUS_CREATING = 9;
	public final static int EVENTSTATUS_CREATED = 10;
	public final static int EVENTSTATUS_IGNORE = 11;
	public final static int EVENTSTATUS_AUTO_DETECT = 12;
	public final static String[] EVENTSTATUS_STR ={
	   										"UNDEFINED",
	   										"SENDING",
	   										"SENT",
	   										"RECEIVING",
	   										"RECEIVED",
	   										"PROCESSING",
	   										"PROCESSED",
	   										"QUEUEING",
	   										"QUEUED",
	   										"POLLED",
	   										"CREATING",
	   										"CREATED",
	   										"IGNORED",
	   										"AUTO-DETECT"
   											};

	// End of constant
	// ********************************************************************
   
	
	/**
	 * @return the index of all components of the events
	 */
	public static int[] getGUIComponentIndices(){
		return DEFAULT_GUI_COMPONENT_IDXS;
	}
	
	public static String[] getComponentNames(int[] componentidxs){
		String[] result = new String[componentidxs.length];
		for (int i=0; i<componentidxs.length; i++){
			result[i] = getComponentName(componentidxs[i]);
		}
		
		return result;
		
	}

	/**
	 * @param componentidx
	 * @return the name of the component corresponding to the index
	 */
	public static String getComponentName(int componentidx){
		switch (componentidx){
		case TIMESTAMP_COMPONENT_IDX:
			return	TIMESTAMP_COMPONENT_NAME;
			
		case ANA_EVT_TYPE_COMPONENT_IDX:
			return ANA_EVT_TYPE_COMPONENT_NAME;
			
		case STATUS_COMPONENT_IDX:
			return STATUS_COMPONENT_NAME;
			
		case UID_COMPONENT_IDX:
			return UID_COMPONENT_NAME;
			
		case SID_COMPONENT_IDX:
			return SID_COMPONENT_NAME;
			
		case PRODUCER_COMPONENT_IDX:
			return PRODUCER_COMPONENT_NAME;
			
		case PRODUCER_TYPE_COMPONENT_IDX:
			return PRODUCER_TYPE_COMPONENT_NAME;
			
		case SENDER_COMPONENT_IDX:
			return SENDER_COMPONENT_NAME;
			
		case SENDER_TYPE_COMPONENT_IDX:
			return SENDER_TYPE_COMPONENT_NAME;
			
		case RECEIVER_COMPONENT_IDX:
			return RECEIVER_COMPONENT_NAME;
			
		case RECEIVER_TYPE_COMPONENT_IDX:
			return RECEIVER_TYPE_COMPONENT_NAME;
			
		case FINAL_RECEIVER_COMPONENT_IDX:
			return FINAL_RECEIVER_COMPONENT_NAME;
			
		case FINAL_RECEIVER_TYPE_COMPONENT_IDX:
			return FINAL_RECEIVER_TYPE_COMPONENT_NAME;
			
		case PRECONDITION_COMPONENT_IDX:
			return PRECONDITION_COMPONENT_NAME;
			
		case PRECONDITION_LEN_COMPONENT_IDX:
			return PRECONDITION_LEN_COMPONENT_NAME;
			
		case POSTCONDITION_LEN_COMPONENT_IDX:
			return POSTCONDITION_LEN_COMPONENT_NAME;
			
		case DIR_NAME_COMPONENT_IDX:
			return DIR_NAME_COMPONENT_NAME;
			
		case FILE_NAME_COMPONENT_IDX:
			return FILE_NAME_COMPONENT_NAME;
		}
		return null;
	}
	
	
	/**
	 * @return the values (as String) of all components of the events 
	 */
	public String[] getComponentValues(int[] componentidxs){	
		String[] result = new String[componentidxs.length];
		for (int i=0; i<componentidxs.length; i++){
			result[i] = getComponentValue(componentidxs[i]);
		}
		
		return result;
	}
	
	/**
	 * @param componentidx
	 * @return the value of the component corresponding to the index
	 */
	public String getComponentValue(int componentidx){
		AnalyzerObjectType objtyp;
		switch (componentidx){
		case TIMESTAMP_COMPONENT_IDX:
			return	getTimestamps()+"";
		case ANA_EVT_TYPE_COMPONENT_IDX:
			AnalyzerEventType eventtype = getEventType();
			if (eventtype==null) return null;
			return eventtype.toString();
		case STATUS_COMPONENT_IDX:
			return getEventStatusString();
		case UID_COMPONENT_IDX:
			return getUserDefinedEventID();
		case SID_COMPONENT_IDX:
			return getSelfGeneratedEventID();
		case PRODUCER_COMPONENT_IDX:
			return getProducerID();
		case PRODUCER_TYPE_COMPONENT_IDX:
			objtyp = getProducerType();
			if (objtyp == null) return null;
			return objtyp.toString();
		case SENDER_COMPONENT_IDX:
			return getSenderID();
		case SENDER_TYPE_COMPONENT_IDX:
			objtyp = getSenderType();
			if (objtyp == null) return null;
			return objtyp.toString();
		case RECEIVER_COMPONENT_IDX:
			return getReceiverID();
		case RECEIVER_TYPE_COMPONENT_IDX:
			objtyp = getReceiverType();
			if (objtyp == null) return null;
			return objtyp.toString();
		case FINAL_RECEIVER_COMPONENT_IDX:
			return getFinalReceiverID();
		case FINAL_RECEIVER_TYPE_COMPONENT_IDX:
			objtyp = getFinalReceiverType();
			if (objtyp == null) return null;
			return objtyp.toString();
		case PRECONDITION_COMPONENT_IDX:
			if (directPreCondEventWrapperList.size()<=0) return null;
			StringBuilder sb = new StringBuilder();
			for (int i=0; i<directPreCondEventWrapperList.size(); i++) {
				sb.append(PRE_COND_TAG);
				sb.append(EVENT_SEPERATOR_TOKEN);
				sb.append(i);
				sb.append(EVENT_SEPERATOR_TOKEN);
				sb.append(directPreCondEventWrapperList.get(i).toLogString());	// this thing must end with EVENT_SEPERATOR_TOKEN
			}
			return sb.toString();
		case PRECONDITION_LEN_COMPONENT_IDX:
			return getPreCondLength()+"";
		case POSTCONDITION_LEN_COMPONENT_IDX:
			return getPostCondLength()+"";
		case DIR_NAME_COMPONENT_IDX:
			return getLogFragmentDescriptor().dirName;
		case FILE_NAME_COMPONENT_IDX:
			return getLogFragmentDescriptor().fileName;
		}
		return null;
	}
	
	public String getComponentValueByName(String componentname){
		if (componentname==null) return null;
		if (componentname.equals(TIMESTAMP_COMPONENT_NAME)) return getComponentValue(TIMESTAMP_COMPONENT_IDX);
		if (componentname.equals(ANA_EVT_TYPE_COMPONENT_NAME)) return getComponentValue(ANA_EVT_TYPE_COMPONENT_IDX);
		if (componentname.equals(STATUS_COMPONENT_NAME)) return getComponentValue(STATUS_COMPONENT_IDX);
		if (componentname.equals(UID_COMPONENT_NAME)) return getComponentValue(UID_COMPONENT_IDX);
		if (componentname.equals(SID_COMPONENT_NAME)) return getComponentValue(SID_COMPONENT_IDX);
		if (componentname.equals(PRODUCER_COMPONENT_NAME)) return getComponentValue(PRODUCER_COMPONENT_IDX);
		if (componentname.equals(PRODUCER_TYPE_COMPONENT_NAME)) return getComponentValue(PRODUCER_TYPE_COMPONENT_IDX);
		if (componentname.equals(SENDER_COMPONENT_NAME)) return getComponentValue(SENDER_COMPONENT_IDX);
		if (componentname.equals(SENDER_TYPE_COMPONENT_NAME)) return getComponentValue(SENDER_TYPE_COMPONENT_IDX);
		if (componentname.equals(RECEIVER_COMPONENT_NAME)) return getComponentValue(RECEIVER_COMPONENT_IDX);
		if (componentname.equals(RECEIVER_TYPE_COMPONENT_NAME)) return getComponentValue(RECEIVER_TYPE_COMPONENT_IDX);
		if (componentname.equals(FINAL_RECEIVER_COMPONENT_NAME)) return getComponentValue(FINAL_RECEIVER_COMPONENT_IDX);
		if (componentname.equals(FINAL_RECEIVER_TYPE_COMPONENT_NAME)) return getComponentValue(FINAL_RECEIVER_TYPE_COMPONENT_IDX);
		return null;		
	}
	
	public Vector<ComponentIndices> getDynamicComponents(){
		Vector<ComponentIndices> dyncomps = new Vector<ComponentIndices>();
		for (int i=0; i<directPreCondEventWrapperList.size(); i++){
			ComponentIndices comp = new ComponentIndices(PRECONDITION_COMPONENT_IDX);
			comp.setValue(directPreCondEventWrapperList.get(i).getComponentIndices());
			dyncomps.add(comp);
		}
		return dyncomps; 
	} 
	
	public void addDynamicComponents(Vector<ComponentIndices> compindices){
		if (compindices==null) return;
		for (int i=0; i<compindices.size(); i++){
			ComponentIndices comp = compindices.get(i);
			switch (comp.getIndex()){
			case PRECONDITION_COMPONENT_IDX:
				AnalyzerPreConditionWrapperObject condobj = AnalyzerPreConditionWrapperObject.getPreConditionObjectFromComponentIndices(
						(Vector<ComponentIndices>) comp.getValue());
				if (condobj!=null) directPreCondEventWrapperList.add(condobj);
			}
		}
	}
	
	

	// ********************************************************************
	// Start of event attributes (to be logged)
	
	String selfGenEventID = null;				// uniquely ID of this event in the VM, self generated by the analyzer
	String userDefEventID = null;				// unique ID of the event, defined by caller
	int eventStatus = EVENTSTATUS_UNDEFINED;	// see constant EVENTSTATUS_* defined below
	
	// the following need to be defined by the caller
	AnalyzerObject eventProducer = null;			// who created this event
	AnalyzerObject eventSender = null;			// who sent this event (hop-hop)
	AnalyzerObject eventReceiver = null;			// who receive this event (hop-hop)
	AnalyzerObject eventFinalReceiver = null;	// who is the final receiver
	
	long physicalTimestamp = -1;				// when the event is created using Java VM clock
	long logicalTimestamp = -1;					// when the event is created, refered to Lamport paper
	AnalyzerEventType analyzerEventType = null;	// globally unique eventType 
	
	// this is for extra info
	long eventType = 0;				// type of this event
	long eventSubType = 0;			// subevent
	
	// preCondEventByUserDefID cannot be null
	protected FlatAnalyzerConditionWrapperList directPreCondEventWrapperList = new FlatAnalyzerConditionWrapperList();	
	Object eventContent = null;

	// End of event attributes (to be logged)
	// ********************************************************************
	
	
	
	// ********************************************************************
	// Attributes used during the logging process (NOT logged)
	
    // this eventState field helps the analyzer differentiate and establish order on
    // the state, sequence and action happened to the event
    // For example: 
    // A preparing to send event E to B: counter=1
    // B receiving E: counter = 2
    // event E with counter=2 is happended right after and caused by event E with counter=1
    // Watch out for loop
	// NOTE:  if appObject is not null, this eventState is unused,
	// instead, the state of appObject is used
    AnalyzerObjectState eventState = null; // state of the event
    AnalyzerObject appObject = null;
    boolean removalObjectStateLayerFlag = false;	// whether to remove the next layer of object state when logging

	// End of attributes used during the logging process
    // ********************************************************************
	
    
    
    // ********************************************************************
    // Attributes used during the analyzing process

	// preCondEventByUserDefID cannot be null
	protected HierachyAnalyzerConditionWrapperList hierachyDirectPreCondEventWrapperList = null;	
	protected HierachyAnalyzerConditionWrapperList hierachyDirectPostCondEventWrapperList = null;	
	protected FlatAnalyzerConditionWrapperList directPostCondEventWrapperList = new FlatAnalyzerConditionWrapperList();
	protected FlatAnalyzerConditionWrapperList implicitCreatorPreCondEventWrapperList = null;
	protected FlatAnalyzerConditionWrapperList implicitCreatorPostCondEventWrapperList = null;
	protected int preCondLength = -1;					// length to the furthest precondition
	protected int postCondLength = -1;					// length to the furthest postcondition
    LogFragmentDescriptor logFragmentDescriptor = null;	// which file fragment contains this event?	
    Object matchedDefinitionEvent = null;				// link to the corresponding event in the protocol definition
    int distanceToGoal = UNREACHABLE_DISTANCE;
    
    public static final int UNREACHABLE_DISTANCE = 99999999;
    	
    // End of attributes used during the analyzing process 
    // ********************************************************************
    
	/*
	 * dummy Constructor
	 */
	public AnalyzerEvent(){
	}
	
	/*
	 * 
	 * Complete Constructor
	 * For params that not defined or not related, it can be either "?" or null string object
	 * 
	 */
	public AnalyzerEvent (
			AnalyzerObject eProducer,
			AnalyzerObject eSender,
			AnalyzerObject eReceiver,
			AnalyzerObject eFinalReceiver, 
			long phyTS, long logTS,
			int eventstatus,
			AnalyzerEventType analyzereventtype, 
			String eID, 
			long eventtype, 
			long subeventtype,
			Object content) {
		init (eProducer, eSender, eReceiver, eFinalReceiver,
				phyTS, logTS, eventstatus, analyzereventtype, eID, eventtype, subeventtype, content						
				);
	}
	
	/* (non-Javadoc)
	 * @see analyzer.log.LogEntryObject#reset()
	 */
	public void reset(){
		selfGenEventID = null;
		userDefEventID = null; 
		eventStatus = EVENTSTATUS_UNDEFINED;
		eventProducer = null;
		eventSender = null;	
		eventReceiver = null;
		eventFinalReceiver = null;
		physicalTimestamp = -1;
		logicalTimestamp = -1;
		analyzerEventType = null;
		eventType = 0;
		eventSubType = 0;
		directPreCondEventWrapperList = new FlatAnalyzerConditionWrapperList();
		directPostCondEventWrapperList = new FlatAnalyzerConditionWrapperList();
		preCondLength = -1;
		postCondLength = -1;
		eventContent = null;

	    eventState = null; 
	    appObject = null;
	    removalObjectStateLayerFlag = false;
	    logFragmentDescriptor = null;	// which file fragment contains this event?
	    matchedDefinitionEvent = null;
	    hierachyDirectPreCondEventWrapperList = null;
	    hierachyDirectPostCondEventWrapperList = null;
	    implicitCreatorPreCondEventWrapperList = null;
	    implicitCreatorPostCondEventWrapperList = null;
	}
	
	/*
	 * 
	 * Equivalent to complete constructor
	 * 
	 */
	public void init (
			AnalyzerObject eProducer,
			AnalyzerObject eSender,
			AnalyzerObject eReceiver,
			AnalyzerObject eFinalReceiver, 
			long phyTS, long logTS,
			int eventstatus,
			AnalyzerEventType analyzereventtype, 
			String eID, 
			long eventtype, 
			long subeventtype,
			Object content) {
		// generated a unique ID for this event, may need to add some random variable?
		selfGenEventID = (new java.rmi.dgc.VMID()).toString();
		
		eventProducer = eProducer;		
		eventSender = eSender;		
		eventReceiver = eReceiver;		
		eventFinalReceiver = eFinalReceiver;
		
		physicalTimestamp = phyTS;
		logicalTimestamp = logTS;
		eventStatus = eventstatus;
		analyzerEventType = analyzereventtype;
		userDefEventID = eID;
		eventType = eventtype;
		eventSubType = subeventtype;
		
		eventContent = content;
	}
	
	/*
	 * (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAnalyzerObjectID()
	 * implement AnalyzerObject
	 * 
	 */
	public String getAnalyzerObjectID(){
		return selfGenEventID;
	}
	
	/*
	 * (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAnalyzerObjectType()
	 * implement AnalyzerObject
	 * 
	 */
	public AnalyzerObjectType getAnalyzerObjectType(){
		return analyzerEventType;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAttribute()
	 */
	public String getAnalyzerObjectAttribute(){
		return null;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#setAttribute(java.lang.String)
	 */
	public void setAnalyzerObjectAttribute(String newattr){
	}

	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#isObjectStateAllowed()
	 */
	public boolean isObjectStateAllowed() {
		// TODO Auto-generated method stub
		return true;
	}
	
	/*
	 * (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAnalyzerObjectState()
	 * implement AnalyzerObject
	 * (AnalyzerEvent allows object state)
	 *  
	 */
	public AnalyzerObjectState getAnalyzerObjectState(){
		if (appObject!=null) {
			if (appObject.isObjectStateAllowed()) return appObject.getAnalyzerObjectState();
			else return eventState;
		}
		else return eventState;
	}

	/**
	 * set the state of the analyzer event
	 * (AnalyzerEvent allows object state)
	 * 
	 * @param newEventState
	 */
	public void setAnalyzerObjectState(AnalyzerObjectState newEventState){
		if ((appObject!=null) && appObject.isObjectStateAllowed()){
			appObject.setAnalyzerObjectState(newEventState);
		} else{
			if (eventState!=null) eventState.updateState(newEventState);
			else eventState = newEventState;
		}
	}
	
	public void setApplicationObject (AnalyzerObject appobject){
		appObject = appobject; 
	}
	
	/*
	 * 
	 * Specified the ID of an event that trigger this event
	 * 
	 */
	/*
	public void addPreCondEventByUserDefIDStr (String id) {
		preCondEventByUserDefID.add(id);
	}
	*/	

	public long getTimestamps(){
		return physicalTimestamp;
	}
	
	public AnalyzerObject getProducer(){
		return eventProducer;
	}
	
	public String getProducerID(){
		if (eventProducer==null) return null;
		else return eventProducer.getAnalyzerObjectID();
	}
	
	public AnalyzerObjectType getProducerType(){
		if (eventProducer==null) return null;
		else return eventProducer.getAnalyzerObjectType();
	}
	
	public AnalyzerObject getSender(){
		return eventSender;
	}
	
	public String getSenderID(){
		if (eventSender==null) return null;
		else return eventSender.getAnalyzerObjectID();
	}
	
	public AnalyzerObjectType getSenderType(){
		if (eventSender==null) return null;
		else return eventSender.getAnalyzerObjectType();
	}
	
	public AnalyzerObject getReceiver(){
		return eventReceiver;
	}
	
	public String getReceiverID(){
		if (eventReceiver==null) return null;
		else return eventReceiver.getAnalyzerObjectID();
	}
	
	public AnalyzerObjectType getReceiverType(){
		if (eventReceiver==null) return null;
		else return eventReceiver.getAnalyzerObjectType();
	}
	
	public AnalyzerObject getFinalReceiver(){
		return eventFinalReceiver;
	}
	
	public String getFinalReceiverID(){
		if (eventFinalReceiver==null) return null;
		else return eventFinalReceiver.getAnalyzerObjectID();
	}
	
	public AnalyzerObjectType getFinalReceiverType(){
		if (eventFinalReceiver==null) return null;
		else return eventFinalReceiver.getAnalyzerObjectType();
	}
	
	public AnalyzerEventType getEventType(){
		return analyzerEventType;
	}
	
	public String getUserDefinedEventID(){
		return userDefEventID;
	}
	
	public String getSelfGeneratedEventID(){
		return this.selfGenEventID;
	}
	
	public int getEventStatus(){
		return eventStatus;
	}
	
	public String getEventStatusString(){
		return EVENTSTATUS_STR[eventStatus-EVENTSTATUS_FIRSTENTRY];
	}
	
	public LogFragmentDescriptor getLogFragmentDescriptor(){
		return logFragmentDescriptor;
	}
	
	public String getFileTag(){
		if (logFragmentDescriptor!=null) return logFragmentDescriptor.getFileTag();
		else return null;
	}
	
	public void setLogFragmentDescriptor(LogFragmentDescriptor lfd){
		logFragmentDescriptor = lfd;
	}
	
	public FlatAnalyzerConditionWrapperList getDirectPreCondEventWrapperList(){
		return directPreCondEventWrapperList;
	}
	
	public FlatAnalyzerConditionWrapperList getDirectPostCondEventWrapperList(){
		return directPostCondEventWrapperList;
	}
	
	public void setHierachyDirectPreCondEventWrapperList(
			HierachyAnalyzerConditionWrapperList hierachyLst){
		hierachyDirectPreCondEventWrapperList = hierachyLst;
	}
	
	public HierachyAnalyzerConditionWrapperList getHierachyDirectPreCondEventWrapperList(){
		return hierachyDirectPreCondEventWrapperList;		
	}
	
	public void setHierachyDirectPostCondEventWrapperList(
			HierachyAnalyzerConditionWrapperList hierachyLst){
		hierachyDirectPostCondEventWrapperList = hierachyLst;
	}
	
	public HierachyAnalyzerConditionWrapperList getHierachyDirectPostCondEventWrapperList(){
		return hierachyDirectPostCondEventWrapperList;		
	}
	
	public void setImplicitCreatorPreCondEventWrapperLis(
			FlatAnalyzerConditionWrapperList implicitLst){
		implicitCreatorPreCondEventWrapperList = implicitLst;
	}
	
	public FlatAnalyzerConditionWrapperList getImplicitCreatorPreCondEventWrapperList(){
		return implicitCreatorPreCondEventWrapperList;		
	}
	
	public void setImplicitCreatorPostCondEventWrapperLis(
			FlatAnalyzerConditionWrapperList implicitLst){
		implicitCreatorPostCondEventWrapperList = implicitLst;
	}
	
	public FlatAnalyzerConditionWrapperList getImplicitCreatorPostCondEventWrapperList(){
		return implicitCreatorPostCondEventWrapperList;		
	}
	
	
	
	/**
	 * Adding a precondobj that triggered this event to the directPreCondEventWrapperList (flat, no hierarchy)
	 * 
	 * This method will create a flat structure (no hierachy), usually in the logging mode
	 * This method checks for duplicate adding
	 * Usually is called during the logging phase (execution), or in post-processing for automated-creation of
	 * layers
	 * For ex: A negotiation event triggered a prolog query event
	 * 		prologevent.addPreCondPanolyEvent (negotiationevent)
	 * 
	 * @param precondobj:	the precond event that triggers this event, 
	 * 						if it is the real object (not the wrapper),
	 * 						a wrapper will be created to wrap around it
	 */
	public void addDirectPreCondEvent (AnalyzerObject precondobj) {
		if (precondobj==null){
			if (Debug.on) Debug.print(ModuleName, Debug.WARNING, "Can NOT accept NULL panoply event as param for addPreCondPanoplyEvent");
			return;
		}

		AnalyzerPreConditionWrapperObject precondwrapper;
		if (precondobj instanceof AnalyzerPreConditionWrapperObject){			
			precondwrapper = (AnalyzerPreConditionWrapperObject) precondobj;
		} else precondwrapper = new AnalyzerPreConditionWrapperObject(precondobj);
		
		for (int i=0; i<directPreCondEventWrapperList.size(); i++){
			// already added?
			if (directPreCondEventWrapperList.get(i).isDuplicate(precondwrapper)) return;
		}
		directPreCondEventWrapperList.add(precondwrapper);
	}
	
	/**
	 * Adding a postcondobj that is triggered by this event to directPostCondEventWrapperList (flat, no hierarchy)
	 * 
	 * This method will create a flat structure (no hierachy), usually in the logging mode
	 * This method checks for duplicate adding
	 * Usually is called during the post-processing when recreating the backward link from the pre-condition
	 * For ex: A negotiation event triggered a prolog query event
	 * 		negotiationevent.addDirectPostCondEvent (prologevent)
	 * 
	 * @param postcondobj:	the postcond event that triggers this event, 
	 * 						if it is the real object (not the wrapper),
	 * 						a wrapper will be created to wrap around it
	 */
	public void addDirectPostCondEvent (AnalyzerObject postcondobj) {
		if (postcondobj==null){
			if (Debug.on) Debug.print(ModuleName, Debug.WARNING, "Can NOT accept NULL panoply event as param for addPreCondPanoplyEvent");
			return;
		}

		AnalyzerPostConditionWrapperObject postcondwrapper;
		if (postcondobj instanceof AnalyzerPostConditionWrapperObject){			
			postcondwrapper = (AnalyzerPostConditionWrapperObject) postcondobj;
		} else postcondwrapper = new AnalyzerPostConditionWrapperObject(postcondobj);
		
		for (int i=0; i<directPostCondEventWrapperList.size(); i++){
			// already added?
			if (directPostCondEventWrapperList.get(i).isDuplicate(postcondwrapper)) return;
		}
		directPostCondEventWrapperList.add(postcondwrapper);
	}

	/**
	 * TO BE REMOVED
	 * Adding a postcondobj that triggered this event
	 * A wrapper AnalyzerPreConditionObject will be created to wrap the postcondobj
	 * This method does check for duplicate adding
	 * For ex: A negotiation event triggered a prolog query event
	 * 		prologevent.addPreCondPanolyEvent (negotiationevent)
	 * 
	 * @param postcondobj:	the post event that triggered this event
	 */
	/*
	public void checkAndAddDirectPostCondEvent (AnalyzerObject postcondobj) {
		if (getDirectPostCondEventWrapperFor(postcondobj)==null){
			addDirectPostCondEvent(postcondobj);
		}
	}
	*/
	
	public boolean isContainedAnyDirectPreCondEvent(){
		return (directPreCondEventWrapperList!=null) && (directPreCondEventWrapperList.size()>0);
	}
	
	public boolean isContainedAnyDirectPostCondEvent(){
		return (directPostCondEventWrapperList!=null) && (directPostCondEventWrapperList.size()>0);
	}
	
	public boolean isContainedAnyImplicitCreatorPostCondEvent(){
		return ((implicitCreatorPostCondEventWrapperList!=null) && 
				(implicitCreatorPostCondEventWrapperList.size()>0));
	}
	
	public boolean isContainedAnyImplicitCreatorPreCondEvent(){
		return ((implicitCreatorPreCondEventWrapperList!=null) && 
				(implicitCreatorPreCondEventWrapperList.size()>0));
	}
	
	public void setPreCondLength(int newLength){
		preCondLength = newLength;
	}
	
	public int getPreCondLength(){
		return preCondLength;
	}
	
	public void setPostCondLength(int newLength){
		postCondLength = newLength;
	}
	
	public int getPostCondLength(){
		return postCondLength;
	}
	
	/**
	 * Get the postCondEventWrapper object that contains the real postcondobj
	 * 
	 * @param postcondobj	: the real postcondobj
	 * @return				: the wrapper or null if not found
	 */
	public AnalyzerPostConditionWrapperObject getDirectPostCondEventWrapperFor(AnalyzerObject postcondobj){
		if ((postcondobj==null) || (directPostCondEventWrapperList!=null)
				|| (directPostCondEventWrapperList.size()>0)) return null;
		
		for (int i=0; i<directPostCondEventWrapperList.size(); i++){
			AnalyzerPostConditionWrapperObject postcondwrapper = 
				(AnalyzerPostConditionWrapperObject) directPostCondEventWrapperList.get(i);
			if (postcondwrapper.getConditionObject()==postcondobj) return postcondwrapper;
		}
		return null;
	}
	
	public boolean subMatch(AnalyzerEvent e){
		if (e==null) return false;
		if (!isContainedAnyDirectPreCondEvent()) return true;

		if (!e.isContainedAnyDirectPreCondEvent()) return false;
		FlatAnalyzerConditionWrapperList otherprecondlst = e.getDirectPreCondEventWrapperList();
		for (int i=0; i<directPreCondEventWrapperList.size(); i++){
			AnalyzerConditionWrapperObject condobj = directPreCondEventWrapperList.get(i);
			boolean match = false;
			for (int j=0; j<otherprecondlst.size(); j++){
				if (condobj.subMatch(otherprecondlst.get(j))) {
					match = true;
					// System.out.println("Found match");
					break;
				}
			}
			if (!match) return false;
		}
		return true;
	}
	
	public void setMatchedDefinitionEvent(Object defEvent){
		matchedDefinitionEvent = defEvent;
	}
	
	public Object getMatchedDefinitionEvent(){
		return matchedDefinitionEvent;
	}
	
	public int getDistanceToGoal(){
		return distanceToGoal;
	}
	
	public void setDistanceToGoal(int newdistance){
		distanceToGoal = newdistance;
	}
	
	/*
	 * 
	 * Output the description of this event to file
	 * Should be called from TraceLogger
	 * 
	 */
	public void print (PrintWriter writer) {
		writer.print(toLogString());
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getDisplayTitle()
	 */
	public String getDisplayTitle(){
		return getEventLongTitle();
	}
	
	public String getEventTitle(){
		StringBuilder sb = new StringBuilder();

		if (analyzerEventType!=null) {
			sb.append(analyzerEventType);
			sb.append("-");
			sb.append(getEventStatusString());
			sb.append("@");
			sb.append(physicalTimestamp);
		}
		
		return sb.toString();
	}
	
	public String getEventLongTitle(){
		StringBuilder sb = new StringBuilder();
		String filetag = getFileTag();
		if (filetag!=null) {
			sb.append(filetag);
			sb.append("-");
		}
		sb.append(getEventTitle());
		return sb.toString();
	}
	
	/*
	 * 
	 * Output the description of this event to file
	 * Should be called from TraceLogger
	 * 
	 */
	public String toLogString (){
		StringBuilder sb = new StringBuilder();
		sb.append(EVENT_TIMESTAMP_TAG);
		sb.append(EVENT_SEPERATOR_TOKEN);
		sb.append(physicalTimestamp);
		sb.append(EVENT_SEPERATOR_TOKEN);
		
		// print the producer, sender, receiver, and final receiver and their type
		String tmpstr = null;
		tmpstr = toLogString(eventProducer, EVENT_PRODUCER_TAG, EVENT_PRODUCER_TYPE_TAG, EVENT_PRODUCER_ATTR_TAG, EVENT_SEPERATOR_TOKEN);
		if (tmpstr!=null) sb.append(tmpstr);
		tmpstr = toLogString(eventSender, EVENT_SENDER_TAG, EVENT_SENDER_TYPE_TAG, EVENT_SENDER_ATTR_TAG, EVENT_SEPERATOR_TOKEN);
		if (tmpstr!=null) sb.append(tmpstr);		
		tmpstr = toLogString(eventReceiver, EVENT_RECEIVER_TAG, EVENT_RECEIVER_TYPE_TAG, EVENT_RECEIVER_ATTR_TAG, EVENT_SEPERATOR_TOKEN);
		if (tmpstr!=null) sb.append(tmpstr);
		tmpstr = toLogString(eventFinalReceiver, EVENT_FINAL_RECEIVER_TAG, EVENT_FINAL_RECEIVER_TYPE_TAG, EVENT_FINAL_RECEIVER_ATTR_TAG, EVENT_SEPERATOR_TOKEN);
		if (tmpstr!=null) sb.append(tmpstr);
				
		sb.append(EVENT_STATUS_TAG);
		sb.append(EVENT_SEPERATOR_TOKEN);
		sb.append(eventStatus);
		sb.append(EVENT_SEPERATOR_TOKEN);

		if (analyzerEventType!=null) {
			sb.append(ANALYZER_EVENT_TYPE_TAG);
			sb.append(EVENT_SEPERATOR_TOKEN);
			sb.append(analyzerEventType);
			sb.append(EVENT_SEPERATOR_TOKEN);
		}
		
		if (userDefEventID!=null) { 
			sb.append(USER_DEF_ID_TAG);
			sb.append(EVENT_SEPERATOR_TOKEN);
			sb.append(userDefEventID);
			sb.append(EVENT_SEPERATOR_TOKEN);
		}
		
		sb.append(EVENT_TYPE_TAG);
		sb.append(EVENT_SEPERATOR_TOKEN);
		sb.append(eventType);
		sb.append(EVENT_SEPERATOR_TOKEN);
		
		sb.append(EVENT_SUB_TYPE_TAG);
		sb.append(EVENT_SEPERATOR_TOKEN);
		sb.append(eventSubType);
		sb.append(EVENT_SEPERATOR_TOKEN);
		
		sb.append(SELF_GEN_EVENT_ID_TAG);
		sb.append(EVENT_SEPERATOR_TOKEN);
		sb.append(selfGenEventID);
		sb.append(EVENT_SEPERATOR_TOKEN);
		
		/*
		sb.append(EVENT_PRECOND_LEN_TAG);
		sb.append(EVENT_SEPERATOR_TOKEN);
		sb.append(preCondLength);
		sb.append(EVENT_SEPERATOR_TOKEN);
		*/
		
		for (int i=0; i<directPreCondEventWrapperList.size(); i++) {
			sb.append(PRE_COND_TAG);
			sb.append(EVENT_SEPERATOR_TOKEN);
			sb.append(i);
			sb.append(EVENT_SEPERATOR_TOKEN);
			sb.append(directPreCondEventWrapperList.get(i).toLogString());	// this thing must end with EVENT_SEPERATOR_TOKEN
		}
		
		/*
		if ((hierachyDirectPreCondEventWrapperList!=null) && 
				(hierachyDirectPreCondEventWrapperList.size()>0)){
			for (int i=0; i<hierachyDirectPreCondEventWrapperList.size(); i++) {
				sb.append(HIERACHY_PRE_COND_TAG);
				sb.append(EVENT_SEPERATOR_TOKEN);
				sb.append(i);
				sb.append(EVENT_SEPERATOR_TOKEN);
				sb.append(hierachyDirectPreCondEventWrapperList.get(i).toLogString());	// this thing must end with EVENT_SEPERATOR_TOKEN
			}
		}
		*/
		
		if (eventContent!=null){
			sb.append(EVENT_CONTENT_TAG);
			sb.append(EVENT_SEPERATOR_TOKEN);
			sb.append(eventContent.toString().replace('\n', ' '));
			sb.append(EVENT_SEPERATOR_TOKEN);
		}
		return sb.toString();
	}
	
	public String toDetailString(){
		StringBuilder sb = new StringBuilder();
		sb.append(toLogString());
		
		sb.append(EVENT_PRECOND_LEN_TAG);
		sb.append(EVENT_SEPERATOR_TOKEN);
		sb.append(preCondLength);
		sb.append(EVENT_SEPERATOR_TOKEN);
		
		return sb.toString();
	}
	
	// print an AnalyzerObject to writer with its ID and its type
	protected String toLogString (AnalyzerObject obj, 
			String idTag, String typeTag, String attrTag, String seperatorToken){
		if (obj==null) return null;
		StringBuilder sb = new StringBuilder();
		
		if (obj.getAnalyzerObjectID()!=null) {
			sb.append(idTag);
			sb.append(seperatorToken);
			sb.append(obj.getAnalyzerObjectID());
			sb.append(seperatorToken);
		}
		if (obj.getAnalyzerObjectType()!=null) {
			sb.append(typeTag);
			sb.append(seperatorToken);
			sb.append(obj.getAnalyzerObjectType());
			sb.append(seperatorToken);
		}
		if (obj.getAnalyzerObjectAttribute()!=null) {
			sb.append(attrTag);
			sb.append(seperatorToken);
			sb.append(obj.getAnalyzerObjectAttribute());
			sb.append(seperatorToken);
		}		
		return sb.toString();
	}
	
	/*  
	 * Parse an event from a line and store the info to this class, 
	 * also add new analyzer object to analyzerobjmap if detected
	 * (the content of the event is NOT automatically reset in the methods)
	 * 
	 * (non-Javadoc)
	 * @see analyzer.log.LogEntryObject#parse(java.lang.String, java.util.HashMap)
	 */
	public boolean parse(String line, HashMap<String,AnalyzerObject> analyzerobjmap){
		try {
			parseEvent(line, this, analyzerobjmap);
			return true;
		} catch (Exception e){
			if (Debug.on) 
				Debug.print(ModuleName, Debug.WARNING, "Parse event error "+e+" for "+line);
			return false;			
		}
	}

	/**
	 * Parse an event from a line and return the event, also add new analyzer object
	 * to analyzerobjmap if detected
	 * 
	 * @param line:						String contain the event
	 * @param event:					returned event (will not be reset so make sure reset it before calling this method)
	 * @param analyzerobjmap:			Map of all analyzer object, new object will be added to this map (can be null)
	 * @throws EventParsingException
	 */
	public static void parseEvent(String line, AnalyzerEvent event,
			HashMap<String,AnalyzerObject> analyzerobjmap)
				throws EventParsingException{
		if (line==null){ 
			throw new EventParsingException(EventParsingException.NULL_EVENT);
		}
		
		StringTokenizer st = new StringTokenizer(line, EVENT_SEPERATOR_TOKEN);
		while (st.hasMoreTokens()){
			String tagName = st.nextToken();
			if (!event.parseTag(tagName, st, analyzerobjmap)){
				System.out.println("WARNING: unrecognized tag "+tagName);
			}
		}
		
		if (analyzerobjmap!=null){
			if (event.eventProducer!=null){
				AnalyzerObject anaobj = analyzerobjmap.get(event.eventProducer.getAnalyzerObjectID());
				if (anaobj!=null) event.eventProducer = anaobj;
				else analyzerobjmap.put(event.eventProducer.getAnalyzerObjectID(), event.eventProducer);
			}
			if (event.eventSender!=null){
				AnalyzerObject anaobj = analyzerobjmap.get(event.eventSender.getAnalyzerObjectID());
				if (anaobj!=null) event.eventSender = anaobj;
				else analyzerobjmap.put(event.eventSender.getAnalyzerObjectID(), event.eventSender);
			}
			if (event.eventReceiver!=null){
				AnalyzerObject anaobj = analyzerobjmap.get(event.eventReceiver.getAnalyzerObjectID());
				if (anaobj!=null) event.eventReceiver = anaobj;
				else analyzerobjmap.put(event.eventReceiver.getAnalyzerObjectID(), event.eventReceiver);
			}
			if (event.eventFinalReceiver!=null){
				AnalyzerObject anaobj = analyzerobjmap.get(event.eventFinalReceiver.getAnalyzerObjectID());
				if (anaobj!=null) event.eventFinalReceiver = anaobj;
				else analyzerobjmap.put(event.eventFinalReceiver.getAnalyzerObjectID(), event.eventFinalReceiver);
			}
		}
	}
	
	/**
	 * Parse a tag name, can be overwritten by child class
	 * @param tagName
	 * @param st
	 * @throws EventParsingException
	 * Return true: if this tag element is valid and parsed correctly
	 */
	public boolean parseTag(String tagName, StringTokenizer st,
			HashMap<String,AnalyzerObject> analyzerobjmap)
				throws EventParsingException{
		if (tagName==null) return false;
		if (EVENT_TIMESTAMP_TAG.equals(tagName)) {
			physicalTimestamp = parseLong(st);
			return true;
		} else if (EVENT_PRODUCER_TAG.equals(tagName)){
			if (eventProducer==null) eventProducer = new DefaultStatelessAnalyzerObject();
			((DefaultStatelessAnalyzerObject) eventProducer).setAnalyzerObjectID(parseString(st));
			return true;
		} else if (EVENT_PRODUCER_TYPE_TAG.equals(tagName)){
			if (eventProducer==null) eventProducer = new DefaultStatelessAnalyzerObject();
			((DefaultStatelessAnalyzerObject) eventProducer).setAnalyzerObjectType(AnalyzerObjectType.parseObjectType(st));
			return true;
		} else if (EVENT_PRODUCER_ATTR_TAG.equals(tagName)){
			if (eventProducer==null) eventProducer = new DefaultStatelessAnalyzerObject();
			((DefaultStatelessAnalyzerObject) eventProducer).setAnalyzerObjectAttribute(parseString(st));
			return true;
		} else if (EVENT_SENDER_TAG.equals(tagName)){
			if (eventSender==null) eventSender = new DefaultStatelessAnalyzerObject();
			((DefaultStatelessAnalyzerObject) eventSender).setAnalyzerObjectID(parseString(st));
			return true;
		} else if (EVENT_SENDER_TYPE_TAG.equals(tagName)){
			if (eventSender==null) eventSender = new DefaultStatelessAnalyzerObject();
			((DefaultStatelessAnalyzerObject) eventSender).setAnalyzerObjectType(AnalyzerObjectType.parseObjectType(st));
			return true;
		} else if (EVENT_SENDER_ATTR_TAG.equals(tagName)){
			if (eventSender==null) eventSender = new DefaultStatelessAnalyzerObject();
			((DefaultStatelessAnalyzerObject) eventSender).setAnalyzerObjectAttribute(parseString(st));
			return true;
		} else if (EVENT_RECEIVER_TAG.equals(tagName)){
			if (eventReceiver==null) eventReceiver = new DefaultStatelessAnalyzerObject();
			((DefaultStatelessAnalyzerObject) eventReceiver).setAnalyzerObjectID(parseString(st));
			return true;
		} else if (EVENT_RECEIVER_TYPE_TAG.equals(tagName)){
			if (eventReceiver==null) eventReceiver = new DefaultStatelessAnalyzerObject();
			((DefaultStatelessAnalyzerObject) eventReceiver).setAnalyzerObjectType(AnalyzerObjectType.parseObjectType(st));
			return true;
		} else if (EVENT_RECEIVER_ATTR_TAG.equals(tagName)){
			if (eventReceiver==null) eventReceiver = new DefaultStatelessAnalyzerObject();
			((DefaultStatelessAnalyzerObject) eventReceiver).setAnalyzerObjectAttribute(parseString(st));
			return true;
		} else if (EVENT_FINAL_RECEIVER_TAG.equals(tagName)){
			if (eventFinalReceiver==null) eventFinalReceiver = new DefaultStatelessAnalyzerObject();
			((DefaultStatelessAnalyzerObject) eventFinalReceiver).setAnalyzerObjectID(parseString(st));
			return true;
		} else if (EVENT_FINAL_RECEIVER_TYPE_TAG.equals(tagName)){
			if (eventFinalReceiver==null) eventFinalReceiver = new DefaultStatelessAnalyzerObject();
			((DefaultStatelessAnalyzerObject) eventFinalReceiver).setAnalyzerObjectType(AnalyzerObjectType.parseObjectType(st));
			return true;
		} else if (EVENT_FINAL_RECEIVER_ATTR_TAG.equals(tagName)){
			if (eventFinalReceiver==null) eventFinalReceiver = new DefaultStatelessAnalyzerObject();
			((DefaultStatelessAnalyzerObject) eventFinalReceiver).setAnalyzerObjectAttribute(parseString(st));
			return true;
		} else if (EVENT_STATUS_TAG.equals(tagName)){
			eventStatus = parseInt (st);
			return true;
		} else if (ANALYZER_EVENT_TYPE_TAG.equals(tagName)){
			analyzerEventType = parseEventType(st);
			return true;
		} else if (USER_DEF_ID_TAG.equals(tagName)){
			userDefEventID = parseString(st);
			return true;
		} else if (EVENT_TYPE_TAG.equals(tagName)){
			eventType = parseLong(st);
			return true;
		} else if (EVENT_SUB_TYPE_TAG.equals(tagName)){
			eventSubType = parseLong(st);
			return true;
		} else if (SELF_GEN_EVENT_ID_TAG.equals(tagName)){
			selfGenEventID = parseString(st);
			return true;
		} else if (PRE_COND_TAG.equals(tagName)){
			return parseDirectPreCondEvent(st, analyzerobjmap);
		} else if (EVENT_CONTENT_TAG.equals(tagName)){
			eventContent = parseString(st);
			return true;
		}
		return false;
	}
	
	public boolean parseDirectPreCondEvent(StringTokenizer st,
			HashMap<String,AnalyzerObject> analyzerobjmap) throws EventParsingException{
		long condidx = parseLong(st);		// this field never used, to be removed from the Log in the future
		AnalyzerPreConditionWrapperObject condobj = AnalyzerPreConditionWrapperObject.parse(st, analyzerobjmap);
		if (condobj==null) return false;
		
		directPreCondEventWrapperList.add(condobj);
		return true;
	}
	
	public static long parseLong(StringTokenizer st) throws EventParsingException{
		if (!st.hasMoreTokens()) {
			throw new EventParsingException(EventParsingException.LONG_EXPECT);
		}
		String longstr = st.nextToken();
		try {
			return Long.parseLong(longstr);
		} catch (Exception e){
			throw new EventParsingException(EventParsingException.LONG_EXPECT);
		}
	}
	
	public static int parseInt(StringTokenizer st) throws EventParsingException{
		if (!st.hasMoreTokens()) {
			throw new EventParsingException(EventParsingException.LONG_EXPECT);
		}
		String intstr = st.nextToken();
		try {
			return Integer.parseInt(intstr);
		} catch (Exception e){
			throw new EventParsingException(EventParsingException.LONG_EXPECT);
		}
	}
	
	public static String parseString(StringTokenizer st) throws EventParsingException{
		if (!st.hasMoreTokens()) {
			throw new EventParsingException(EventParsingException.STRING_EXPECT);
		}
		return st.nextToken();
	}
	
	public static AnalyzerEventType parseEventType(StringTokenizer st) throws EventParsingException{
		if (!st.hasMoreTokens()) {
			throw new EventParsingException(EventParsingException.EVENT_TYPE_EXPECT);
		}
		return AnalyzerEventType.parseEventType(st.nextToken());
	}
	
	/**
	 * Generate an AnalyzerEvent from event type, creator, sender,
	 * receiver, status
	 * 
	 * @param eventtype:
	 *            Type of the event
	 * @param uDefEventID:
	 *            User defined event ID
	 * @param creator:
	 *            Who create this event
	 * @param sender:
	 *            the current sender of this event
	 * @param receiver:
	 *            the next hop receiver of this event
	 * @param eventstatus:
	 *            status
	 * @return: The PanoplyAnalyzerEvent
	 */
	public static AnalyzerEvent generateEvent(
			AnalyzerEventType eventtype, String uDefEventID,
			AnalyzerObject creator, AnalyzerObject sender,
			AnalyzerObject receiver, int eventstatus) {
		if (eventtype == null) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING,
						"Can NOT accept NULL object as event type");
			return null;
		}
		AnalyzerEvent event = new AnalyzerEvent();
		
		/*
		if (uDefEventID == null)
			uDefEventID = (new UniqueID()).toString();
			
		*/
		
		event.init(creator, // producer
				sender, // current hop
				receiver, // next hop
				null, // no final receiver
				System.currentTimeMillis(), // current physical timestamp (ms)
				0, // logTS, not used now
				eventstatus, // status
				eventtype, // globally unique analyzer-event-type for Panoply
				uDefEventID, // unique in the context of panoply event
				0, // N/A type of event (in context of panoply event)
				0, // N/A type of sub event (in context of panoply event)
				null // no event content
		);
		return event;
	}
	
	
}
