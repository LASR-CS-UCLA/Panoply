package analyzer.object;

import java.io.*;
import java.util.StringTokenizer;
import java.util.Vector;
import javax.swing.JTextField;

import analyzer.LogUIComponent;
import analyzer.UIComponent;
import analyzer.event.*;
import analyzer.utils.ComponentIndices;

/**
 * @author Nam Nguyen
 * 
 * Each object may have a state during its lifetime
 * After doing certain action, its state may change
 *
 */
public class AnalyzerObjectState implements Serializable, Cloneable {
	/**
	 *	Some constants 
	 */
	private static final long serialVersionUID = -46809441311099142L;

	/*
	public final static String SID_COMPONENT_NAME = "SID";	
	public final static String LOG_FILE_LOC_COMPONENT_NAME = "LogFileLocation";	
	public final static String BRANCH_VERSION_COMPONENT_NAME = "BranchVersion";	
	
	public final static int SID_COMPONENT_IDX = 0;	
	public final static int LOG_FILE_LOC_COMPONENT_IDX = 1;
	public final static int BRANCH_VERSION_COMPONENT_IDX = 2;
	*/
	
	public final static LogUIComponent UI_ID_ANA_OBJ_STATE = new LogUIComponent("state", "/state", null);
	public final static LogUIComponent UI_ID_SID = new LogUIComponent("sid", "State ID");
	public final static LogUIComponent UI_ID_LOG_FILE_LOCATION = new LogUIComponent("lfl", "Log File");
	public final static LogUIComponent UI_ID_BRANCH_VERSION = new LogUIComponent("bv", "Branch Version");
	
	public final static String START_BRANCH_STR = "a";	// next branch will be added 1 to the char value
														// assume no more than ('a'-'z') branch
														// length = 1 ONLY


	/**
	 * Important variables
	 */
	String selfGenEventID;				// self-generated-ID of the event that
										// logs the object when the object at this state
	
	String logFileLocation;				// which log file contained the event
										// that logs the object when it is at that state
	
	AnalyzerObjectState subState;		// recursive state (for protocol hierachy)
										// substate is the state of the higher protocol in the hierachy
	
	String branchVersion;				// which branch this wrapper belongs too 
										// aaabca and aaabcb are sub branches of aaabc
										// level = length(branchVersion)
		
	public AnalyzerObjectState(String selfgeneventid, String logfilelocation, 
			String branchversion, AnalyzerObjectState substate){
		selfGenEventID = selfgeneventid;
		logFileLocation = logfilelocation;
		subState = substate;
		branchVersion = branchversion;
	}
	
	public AnalyzerObjectState(String selfgeneventid, String logfilelocation, String branchversion){
		this(selfgeneventid, logfilelocation, branchversion, null);
	}
	
	/**
	 * @return the self generated ID of the event
	 * that logs the object
	 */
	public String getSelfGenEventID(){
		return selfGenEventID;
	}
	
	/**
	 * @param selfgeneventid: the self generated ID of the event that logs the object
	 */
	public void setSelfGenEventID(String selfgeneventid){
		selfGenEventID = selfgeneventid;
	}								// that logs the object when it is at that state
	
	/**
	 * @return the log file contained the event
	 * that logs the object
	 */
	public String getLogFileLocation(){
		return logFileLocation;
	}
	
	/**
	 * @param selfgeneventid: the self generated ID of the event that logs the object
	 */
	public void setLogFileLocation(String logfilelocation){
		logFileLocation = logfilelocation;
	}
	
	public String getBranchVersion(){
		return branchVersion;
	}
	
	/**
	 * Update the new state (self event ID and log file location ONLY)
	 * @param newstate
	 */
	public void updateState(AnalyzerObjectState newstate){
		setSelfGenEventID(newstate.getSelfGenEventID());
		setLogFileLocation(newstate.getLogFileLocation());
	}
	
	public String increaseBranchVersion(){
		char[] chararray = new char[1];
		chararray[0] = branchVersion.charAt(branchVersion.length()-1);	// get the last branch
		chararray[0]++;
		branchVersion = branchVersion.substring(0, branchVersion.length()-1).concat(new String(chararray));
		return branchVersion;
	}
	
	/**
	 * 
	 * Create a wrapper ObjectState for this state.  Usually used when
	 * an event is going down the protocol hierachy level, so need a wrapper
	 * for the lower level.  In Panoply, events can travel between different levels 
	 * therefore a wrapper of state is used to recover the hierachy of the causal links. 
	 * 
	 * @return:	the wrapper wrap around the current state with identical ID and log location
	 */
	public AnalyzerObjectState createWrapperObjectState(){
		return new AnalyzerObjectState(selfGenEventID, logFileLocation,
				branchVersion.concat(AnalyzerObjectState.START_BRANCH_STR),
				this);
	}
	
	public AnalyzerObjectState getSubState(){
		return subState;
	}
	
	public void setSubState(AnalyzerObjectState newsubstate){
		subState = newsubstate;
	}
	
	public AnalyzerObjectState cloneObjectState(){
		try{
			AnalyzerObjectState newobjstate = (AnalyzerObjectState) super.clone();
			if (subState!=null)	newobjstate.subState = subState.cloneObjectState();
			return newobjstate;
		} catch (CloneNotSupportedException e){
			System.out.println(e);
			return null;
		}		
	}
	
	/*
	public Vector<ComponentIndices> getComponentIndices(){
		Vector<ComponentIndices> comps = new Vector<ComponentIndices>(2);
		ComponentIndices comp = new ComponentIndices(SID_COMPONENT_IDX);
		comp.setValue(new String[]{SID_COMPONENT_NAME, getSelfGenEventID()});
		comps.add(comp);
		
		comp = new ComponentIndices(LOG_FILE_LOC_COMPONENT_IDX);
		comp.setValue(new String[]{LOG_FILE_LOC_COMPONENT_NAME, getLogFileLocation()});
		comps.add(comp);
		
		comp = new ComponentIndices(BRANCH_VERSION_COMPONENT_IDX);
		comp.setValue(new String[]{BRANCH_VERSION_COMPONENT_NAME, getBranchVersion()});
		comps.add(comp);
		
		return comps;
	}
	*/
	
	/*
	public static Vector<ComponentIndices> getComponentIndices(Class guiclass) 
		throws InstantiationException, IllegalAccessException{
		
		Vector<ComponentIndices> comps = new Vector<ComponentIndices>(2);
		ComponentIndices comp = new ComponentIndices(SID_COMPONENT_IDX);
		comp.setValue(new Object[]{SID_COMPONENT_NAME, guiclass.newInstance()});
		comps.add(comp);
		
		comp = new ComponentIndices(LOG_FILE_LOC_COMPONENT_IDX);
		comp.setValue(new Object[]{LOG_FILE_LOC_COMPONENT_NAME, guiclass.newInstance()});
		comps.add(comp);
		
		comp = new ComponentIndices(BRANCH_VERSION_COMPONENT_IDX);
		comp.setValue(new Object[]{BRANCH_VERSION_COMPONENT_NAME, guiclass.newInstance()});
		comps.add(comp);
		
		return comps;
	}
	*/
	
	/**
	 * Create the object state from the component indices
	 * Usually used to recreate the object state when the user enter the 
	 * values from the GUI
	 * 
	 * @param compindices:	contains the values of the object state (from the GUI)
	 * @return:				the object state represents the values indicated in the component indices
	 */
	/*
	public static AnalyzerObjectState createObjectStateFromComponentIndices(
			Vector<ComponentIndices> compindices){
		String sid = null;
		String logfileloc = null;
		String branchversion = null;
		for (int i=0; i<compindices.size(); i++){
			ComponentIndices comp = compindices.get(i);
			Object[] pairvalues = (Object[]) comp.getValue(); 
			switch (comp.getIndex()){
			case SID_COMPONENT_IDX:
				if (pairvalues[1] instanceof JTextField){
					sid = ((JTextField) pairvalues[1]).getText();
					if ((sid!=null) && (sid.isEmpty())) sid = null;
				}
				break;
			case LOG_FILE_LOC_COMPONENT_IDX:
				if (pairvalues[1] instanceof JTextField){
					logfileloc = ((JTextField) pairvalues[1]).getText();
					if ((logfileloc!=null) && (logfileloc.isEmpty())) logfileloc = null;
				}
				break;
			case BRANCH_VERSION_COMPONENT_IDX:
				if (pairvalues[1] instanceof JTextField){
					branchversion = ((JTextField) pairvalues[1]).getText();
					if ((logfileloc!=null) && (logfileloc.isEmpty())) logfileloc = null;
				}
				break;
			}
		}	// for
		
		if ((sid==null) && (logfileloc==null) && (branchversion==null)) return null;
		return new AnalyzerObjectState(sid, logfileloc, branchversion);		
	}
	*/
	
	/**
	 * Check if the values in this object state match the state2
	 * A null value in this object state mean "*": match all values in state2
	 * Usually this object state contains the values to be search for (from GUI)
	 * 
	 * @param state2:		the object to compared with (usually the real state from the Log)
	 * @return
	 */
	public boolean subMatch(AnalyzerObjectState state2){
		if (state2==null) return false;
		if ((selfGenEventID!=null) && (!selfGenEventID.equals(state2.getSelfGenEventID()))) return false;
		if ((logFileLocation!=null) && (!logFileLocation.equals(state2.getLogFileLocation()))) return false;
		if ((branchVersion!=null) && (!branchVersion.equals(state2.getLogFileLocation()))) return false;
		return true;
	}
	
	/**
	 * Check if 2 string is equals (take care of the null case also)
	 * 
	 * @param s1
	 * @param s2
	 * @return
	 */
	public boolean isTwoStringsEqual(String s1, String s2){
		if (s1==null) return (s2==null);
		return s1.equals(s2);
	}
	
	/**
	 * Check if this state match value of state2 (more restricted version of subMatch)
	 * All value must be the same (except the substate)
	 * 
	 * @param state2:	the state to compare with
	 * @return
	 */
	public boolean isMatch(AnalyzerObjectState state2){
		if (state2==null) return false;
		if (!isTwoStringsEqual(selfGenEventID, state2.getSelfGenEventID())) return false;
		// maybe redundant (once the SID is the same, the log file location should be the same
		// since the SID is unique
		// if (!isTwoStringsEqual(logFileLocation, state2.getLogFileLocation())) return false;	
		if (!isTwoStringsEqual(branchVersion, state2.getBranchVersion())) return false;
		return true;	
	}
	
	/**
	 * Check if this state is a substate of state2 by recursively going through
	 * all the substate of state2 and comparing using isMatch (match all value)
	 * A state 1 is a substate of state 2 when state 1 is a higher-level protocol of state 2
	 * (reverse of condition object)
	 * 
	 * @param state2:	the state to compare with
	 * @return
	 */
	/*
	public boolean isSubStateOf(AnalyzerObjectState state2){
		while (state2!=null){
			if (isMatch(state2)) return true;
			state2 = state2.getSubState();
		}
		return false;
	}
	*/

	/**
	 * Check if this state is an immediate children (lower-level protocol) of another state
	 * 
	 * A state is an immediate children if it has 1 extra layer of state compare with the other
	 * 
	 * @param state2:		the state to compare with
	 * @return
	 */
	public boolean isImmediateChildrenOf(AnalyzerObjectState state2){
		if (subState==null) return false;	// too few layer of state to be the children
		if (subState.isMatch(state2)) return true;		// the inner layer is the same --> children
		else return false;
	}
	
	/**
	 * Check if this state is an immediate childrent (lower-level protocol) of any state
	 * A state is an immediate children if the most outer layer has the same selfID (pointing to the same event)
	 * 
	 * @return
	 */
	public boolean isImmediateChildren(){
		if ((subState==null) 		// too few layer of state to be anyone children
				|| (selfGenEventID==null))
			return false;
		
		if (selfGenEventID.equals(subState.selfGenEventID)) return true;
		else return false;
	}

	/**
	 * Get data component in a brief form (don't expand the children)
	 * @return
	 */
	public UIComponent getBriefDynamicDataComponent(){
		UIComponent comp = new UIComponent(UI_ID_ANA_OBJ_STATE);
		
		comp.addSubComponent(new UIComponent(UI_ID_SID, getSelfGenEventID()));
		comp.addSubComponent(new UIComponent(UI_ID_LOG_FILE_LOCATION, getLogFileLocation()));
		comp.addSubComponent(new UIComponent(UI_ID_BRANCH_VERSION, getBranchVersion()));
		if (subState!=null){
			comp.addSubComponent(new UIComponent(UI_ID_ANA_OBJ_STATE, subState.toLogString()));
		}
		
		return comp;
	}

	/**
	 * Get Data component in a long form (extend recursively all the children) 
	 * @return
	 */
	public UIComponent getLongDynamicDataComponent(){
		UIComponent comp = new UIComponent(UI_ID_ANA_OBJ_STATE);
		
		comp.addSubComponent(new UIComponent(UI_ID_SID, getSelfGenEventID()));
		comp.addSubComponent(new UIComponent(UI_ID_LOG_FILE_LOCATION, getLogFileLocation()));
		comp.addSubComponent(new UIComponent(UI_ID_BRANCH_VERSION, getBranchVersion()));
		if (subState!=null){
			comp.addSubComponent(subState.getLongDynamicDataComponent());
		}
		
		return comp;
	}	
	
	/**
	 * A Long form doesn't make sense since it will run recursively forever
	 * 
	 * @param guiclass
	 * @return
	 * @throws InstantiationException
	 * @throws IllegalAccessException
	 */
	public static UIComponent getBriefStaticUIComponent(Class labelclass, Class valueclass) 
		throws InstantiationException, IllegalAccessException{
		UIComponent comp = new UIComponent(UI_ID_ANA_OBJ_STATE);
		
		comp.addSubComponent(new UIComponent(UI_ID_SID, labelclass, valueclass));
		comp.addSubComponent(new UIComponent(UI_ID_LOG_FILE_LOCATION, labelclass, valueclass));
		comp.addSubComponent(new UIComponent(UI_ID_BRANCH_VERSION, labelclass, valueclass));
		comp.addSubComponent(new UIComponent(UI_ID_ANA_OBJ_STATE, labelclass, valueclass));
		
		return comp;
	}
	
	/**
	 * Auto detect for brief/long form
	 * @param component
	 * @return
	 */
	public static AnalyzerObjectState createObjectStateFromUIComponent(
			UIComponent component){
		String sid = UIComponent.getTextFromValueUIObject(component.findSubComponent(UI_ID_SID));
		String logfileloc = UIComponent.getTextFromValueUIObject(component.findSubComponent(UI_ID_LOG_FILE_LOCATION));
		String branchversion = UIComponent.getTextFromValueUIObject(component.findSubComponent(UI_ID_BRANCH_VERSION));;
		AnalyzerObjectState substate = null;
		UIComponent substateuicomp = component.findSubComponent(UI_ID_ANA_OBJ_STATE);
		if (substateuicomp.getValueUIObject()==null){
			// long form (recursively)
			substate = AnalyzerObjectState.createObjectStateFromUIComponent(substateuicomp);
		} else {
			// brief form
			try {
				String substatestr = substateuicomp.getTextFromValueUIObject();
				substate = AnalyzerObjectState.parse(new StringTokenizer(substatestr, AnalyzerEvent.EVENT_SEPERATOR_TOKEN));
			} catch (EventParsingException e){
				System.out.println("ERROR: invalid substate string" + e);
			}
		}		
				
		if ((sid==null) && (logfileloc==null) && (branchversion==null)) return null;
		return new AnalyzerObjectState(sid, logfileloc, branchversion, substate);
	}
	

	/**
	 * @param st: String Tokenizer with preset seperator
	 * @return AnalyzerPreConditionObject
	 * @throws EventParsingException
	 */
	public static AnalyzerObjectState parse(StringTokenizer st)
				throws EventParsingException{
		String selfid = null;
		String logfileloc = null;
		String branchversion = null;
		AnalyzerObjectState substate = null;
		while (st.hasMoreTokens()){
			String tagName = st.nextToken();
			if (UI_ID_SID.getLogOpenTag().equals(tagName)){
				selfid = AnalyzerEvent.parseString(st);				
			} else if (UI_ID_LOG_FILE_LOCATION.getLogOpenTag().equals(tagName)){
				logfileloc = AnalyzerEvent.parseString(st);				
			} else if (UI_ID_BRANCH_VERSION.getLogOpenTag().equals(tagName)){
				branchversion = AnalyzerEvent.parseString(st);			
			} else if (UI_ID_ANA_OBJ_STATE.getLogOpenTag().equals(tagName)){
				substate = AnalyzerObjectState.parse(st);	
			} else if (UI_ID_ANA_OBJ_STATE.getLogCloseTag().equals(tagName)){
				return new AnalyzerObjectState (selfid, logfileloc, branchversion, substate);
			} else throw new EventParsingException(EventParsingException.INVALID_TAG);
		}
		throw new EventParsingException(EventParsingException.CLOSE_TAG_EXPECT); 
	}

	/**
	 * the string representation of this state with tags name
	 * normally used to output to logfile
	 * 
	 * @return
	 */
	public String toLogString() {
		StringBuilder sb = new StringBuilder(UI_ID_SID.getLogOpenTag());
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(selfGenEventID);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(UI_ID_LOG_FILE_LOCATION.getLogOpenTag());
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(logFileLocation);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(UI_ID_BRANCH_VERSION.getLogOpenTag());
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(branchVersion);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);		
		if (subState!=null){
			sb.append(UI_ID_ANA_OBJ_STATE.getLogOpenTag());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			sb.append(subState.toLogString());			
		}
		sb.append(UI_ID_ANA_OBJ_STATE.getLogCloseTag());
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		return sb.toString();
	}
	
	/**
	 * @param st: String Tokenizer with preset seperator
	 * @return AnalyzerPreConditionObject
	 * @throws EventParsingException
	 */
	/*
	public static AnalyzerObjectState parse(StringTokenizer st)
				throws EventParsingException{
		String selfid = null;
		String logfileloc = null;
		String branchversion = null;
		AnalyzerObjectState substate = null;
		while (st.hasMoreTokens()){
			String tagName = st.nextToken();
			if (AnalyzerEvent.EVENT_STATE_SELF_ID_TAG.equals(tagName)){
				selfid = AnalyzerEvent.parseString(st);				
			} else if (AnalyzerEvent.EVENT_STATE_LOG_FILE_TAG.equals(tagName)){
				logfileloc = AnalyzerEvent.parseString(st);				
			} else if (AnalyzerEvent.EVENT_STATE_BRANCH_VERSION_TAG.equals(tagName)){
				branchversion = AnalyzerEvent.parseString(st);			
			} else if (AnalyzerEvent.STATE_OPEN_TAG.equals(tagName)){
				substate = AnalyzerObjectState.parse(st);	
			} else if (AnalyzerEvent.STATE_CLOSE_TAG.equals(tagName)){
				return new AnalyzerObjectState (selfid, logfileloc, branchversion, substate);
			} else throw new EventParsingException(EventParsingException.INVALID_TAG);
		}
		throw new EventParsingException(EventParsingException.CLOSE_TAG_EXPECT); 
	}
	*/
	/*
	public String toLogString() {
		StringBuilder sb = new StringBuilder(AnalyzerEvent.EVENT_STATE_SELF_ID_TAG);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(selfGenEventID);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(AnalyzerEvent.EVENT_STATE_LOG_FILE_TAG);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(logFileLocation);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(AnalyzerEvent.EVENT_STATE_BRANCH_VERSION_TAG);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(branchVersion);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);		
		if (subState!=null){
			sb.append(AnalyzerEvent.STATE_OPEN_TAG);
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			sb.append(subState.toLogString());			
		}
		sb.append(AnalyzerEvent.STATE_CLOSE_TAG);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		return sb.toString();
	}
	*/
}
