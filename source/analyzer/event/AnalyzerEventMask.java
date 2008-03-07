package analyzer.event;

import java.io.*;
import java.util.*;

import analyzer.*;
import analyzer.protocoldef.ProtocolHelper;
import analyzer.protocoldef.XMIImporter;
import analyzer.utils.ComponentIndices;
import org.omg.uml.behavioralelements.statemachines.*;
import org.omg.uml.foundation.core.Parameter;
import org.omg.uml.foundation.datatypes.Expression;

/**eventMask
 * @author Nam Nguyen
 * 
 * Used for searching
 *
 */
public class AnalyzerEventMask implements Serializable{
	/**
	 * 
	 */
	private static final long serialVersionUID = 6361290373304575757L;
	
	// pre-defined contants
	public static final String[] OPTION_STRING = { "Either", "Yes", "No"};
	public static final int OPTION_NOT_CARE = 0;
	public static final int OPTION_YES = 1;
	public static final int OPTION_NO = 2;
	
	public static final String[] SORT_OPTION_STRING = {
			"Descriptor", 
			"Precond Length",
			"Postcond Length"};
	public static final int SORT_OPTION_DES = 0;		// must match SORT_OPTION_STRING
	public static final int SORT_OPTION_PRECOND_LEN = 1;	// must match SORT_OPTION_STRING
	public static final int SORT_OPTION_POSTCOND_LEN = 2;	// must match SORT_OPTION_STRING
	
	// member variables
	int includePreCond;
	int includePostCond;
	
	UIComponent maskDataComponent = null;
	
	// AnalyzerEvent subMatchEvent;
	
	/*
	int[] componentIndices;
	String[] componentValues;
	*/
	
	public AnalyzerEventMask(){
		reset();
	}
	
	public void reset(){
		maskDataComponent = null;
		/*
		componentIndices = null;
		componentValues = null;
		subMatchEvent = new AnalyzerEvent();
		*/
		includePreCond = OPTION_NOT_CARE;	// default		
		includePostCond = OPTION_NOT_CARE;	// default
	}
	
	/*
	public int[] getComponentIndices(){
		return componentIndices;
	}
	
	public String[] getComponentValues(){
		return componentValues;
	}
	*/
	
	public void setToMatchAll(){
		// componentIndices = null;
		// componentValues = null;
		includePreCond = OPTION_NOT_CARE;			
		includePostCond = OPTION_NOT_CARE;	
	} 
	
	public UIComponent getMaskDataComponent(){
		return maskDataComponent;
	}
	
	public void setMaskDataComponent(UIComponent newmask){
		maskDataComponent = newmask;
	}
	
	public static boolean isDuplicateMask(UIComponent mask1, UIComponent mask2){
		if ((mask1==null) && (mask2==null)) return true;
		if ((mask1==null) || (mask2==null)) return false;
		if (mask1.getRawValue()!=null){
			if (!mask1.getRawValue().equals(mask2.getRawValue())) return false;
		} else if (mask2.getRawValue()!=null) return false;
		
		if (mask1.getSubComponentCount()!=mask2.getSubComponentCount()) return false;

		for (int i=0; i<mask1.getSubComponentCount(); i++){
			UIComponent mask1sub = mask1.getSubComponent(i);
			UIComponent mask2sub = mask2.findSubComponent(mask1sub.getComponentID());
			if (mask2sub==null) return false;
			if (!isDuplicateMask(mask1sub, mask2sub)) return false;
		}		
		return true;
	}
	
	public static boolean isDuplicate(AnalyzerEventMask mask1, AnalyzerEventMask mask2){
		if ((mask1==null) && (mask2==null)) return true;
		if ((mask1==null) || (mask2==null)) return false;
		return isDuplicateMask(mask1.maskDataComponent, mask2.maskDataComponent);
	}
	
	public static boolean isMatchedMask(UIComponent datacomp, UIComponent maskcomp){
		if ((maskcomp==null) || (datacomp==null)) return false;
		if (maskcomp.getRawValue()!=null){
			if (!maskcomp.getRawValue().equals(datacomp.getRawValue())) return false;
		}

		for (int i=0; i<maskcomp.getSubComponentCount(); i++){
			UIComponent masksubcomp = maskcomp.getSubComponent(i);
			UIComponent datasubcomp = datacomp.findSubComponent(masksubcomp.getComponentID());
			if (datasubcomp==null) return false;
			if (!isMatchedMask(datasubcomp, masksubcomp)) return false;
		}
		return true;
	}
	
	public boolean isMatched(AnalyzerEvent event){
		if (event==null) return false;		
		
		if ((includePreCond==OPTION_YES)  && !event.isContainedAnyDirectPreCondEvent()) return false;
		if ((includePreCond==OPTION_NO)  && event.isContainedAnyDirectPreCondEvent()) return false;
		
		if ((includePostCond==OPTION_YES)  && !event.isContainedAnyDirectPostCondEvent()) return false;
		if ((includePostCond==OPTION_NO)  && event.isContainedAnyDirectPostCondEvent()) return false;
				
		UIComponent othereventcomponent = event.getBriefDynamicDataComponent();
		return (isMatchedMask(othereventcomponent, maskDataComponent));
	}
	
	public static boolean isMatchedMask(DefAnalyzerEvent defanaevent, UIComponent maskcomp){
		if ((maskcomp==null) && (defanaevent==null)) return true;
		if ((maskcomp==null) || (defanaevent==null)) return false;
		if (maskcomp.getRawValue()!=null){
			String paramname = maskcomp.getDefaultLongUIDisplayName();
			if (paramname==null) paramname = maskcomp.getComponentID().getUIDisplayName();
			if (paramname==null){
				Thread.dumpStack();
				System.out.println("ERROR: invalid param name (null)");
				System.exit(0);
			}
			
	    	Parameter param = ProtocolHelper.getParameter(defanaevent, paramname);
	    	if (param==null){
				System.out.println("ERROR: can't find a match paramname in the DefAnalyzerEvent " + paramname);
	    		return false;	    	
	    	}
    		Expression paramvalueexp = param.getDefaultValue(); 
    		if (paramvalueexp==null) return false;
    		String paramvaluestr = paramvalueexp.getBody();
    		if (paramvaluestr==null) return false;    		
    		paramvaluestr = paramvaluestr.trim();
    		if (!maskcomp.getRawValue().equals(paramvaluestr)) return false;
		}

		for (int i=0; i<maskcomp.getSubComponentCount(); i++){
			UIComponent masksubcomp = maskcomp.getSubComponent(i);
			if (!isMatchedMask(defanaevent, masksubcomp)) return false;
		}
		return true;
	}
	
	/**
	 * Check if the maskes matches the protocol definition
	 * (by comparing the values of the attributes)
	 * 
	 * @param defanaevent:		event from protocol
	 * @return			: 		true if match
	 * 
	 */
	public boolean isMatched(DefAnalyzerEvent defanaevent){
		return isMatchedMask(defanaevent, maskDataComponent);
	}
	
	/**
	 * Compare 2 events using the SORT_OPTION
	 * 
	 * @param e1
	 * @param e2
	 * @param sortOption
	 * @return:	-1 if e1 < e2
	 * 			0 if e1 == e2
	 * 			1 if e1 > e2
	 */
	public static int compare(AnalyzerEvent e1, AnalyzerEvent e2, int sortOption){
		switch (sortOption){  
		case SORT_OPTION_PRECOND_LEN:
			if (e1.getPreCondLength()<e2.getPreCondLength()) return -1;
			if (e1.getPreCondLength()==e2.getPreCondLength()) return 0;
			return 1;
		case SORT_OPTION_POSTCOND_LEN:
			if (e1.getPostCondLength()<e2.getPostCondLength()) return -1;
			if (e1.getPostCondLength()==e2.getPostCondLength()) return 0;
			return 1;
		}
		return 0;
	}
	
	/**
	 * Add an event into a sorted list of event
	 * 
	 * @param sortedEventList:	vector of sorted analyzer events
	 * @param event			:	new event to be added
	 * @param sortOption	:	SORT_OPTION_????
	 */
	public static void addEventToASortedList(
			Vector<AnalyzerEvent> sortedEventList,
			AnalyzerEvent event,
			int sortOption){
		switch (sortOption){
		case SORT_OPTION_PRECOND_LEN:
		case SORT_OPTION_POSTCOND_LEN:
			for (int i=0; i<sortedEventList.size(); i++){
				if (compare(event, sortedEventList.get(i), sortOption)<0){
					sortedEventList.add(i, event);
					return;
				}
			}
			sortedEventList.add(event);
			break;
		default:
			sortedEventList.add(event);
			break;			
		}
	}
	
	public int getIncludePreCond(){
		return includePreCond;
	}
	public void setIncludePreCond(int newstatus){
		includePreCond = newstatus;
	}
	
	public int getIncludePostCond(){
		return includePostCond;
	}
	
	public void setIncludePostCond(int newstatus){
		includePostCond = newstatus;
	}
	
	/*
	public void setMask(int[] compidxs, String[] compvals){
		componentIndices = compidxs;
		componentValues = compvals;
	}
	
	public void setMask(Vector<ComponentIndices> compindices){
		subMatchEvent = new AnalyzerEvent();
		subMatchEvent.addDynamicComponents(compindices);
		// System.out.println(compindices);
		System.out.println(subMatchEvent.toLogString());
	}
	*/
}
