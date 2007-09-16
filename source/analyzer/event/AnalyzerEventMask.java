package analyzer.event;

import java.util.*;

import analyzer.*;

/**eventMask
 * @author Nam Nguyen
 * 
 * Used for searching
 *
 */
public class AnalyzerEventMask {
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
	
	AnalyzerEvent subMatchEvent;
	
	int[] componentIndices;
	String[] componentValues;
	
	public AnalyzerEventMask(){
		reset();
	}
	
	public void reset(){
		componentIndices = null;
		componentValues = null;
		subMatchEvent = new AnalyzerEvent();
		includePreCond = OPTION_NOT_CARE;	// default		
		includePostCond = OPTION_NOT_CARE;	// default
	}
	
	public void setToMatchAll(){
		includePreCond = OPTION_NOT_CARE;			
		includePostCond = OPTION_NOT_CARE;	
	}
	
	public boolean isMatched(AnalyzerEvent event){
		if ((includePreCond==OPTION_YES)  && !event.isContainedAnyDirectPreCondEvent()) return false;
		if ((includePreCond==OPTION_NO)  && event.isContainedAnyDirectPreCondEvent()) return false;
		
		if ((includePostCond==OPTION_YES)  && !event.isContainedAnyDirectPostCondEvent()) return false;
		if ((includePostCond==OPTION_NO)  && event.isContainedAnyDirectPostCondEvent()) return false;
				
		if ((componentIndices==null) || (componentValues==null)) return true;
		
		String[] values = event.getComponentValues(componentIndices);
		
		for (int i=0; i<componentValues.length; i++){
			if ((componentValues[i]==null) || componentValues[i].isEmpty()) continue;
			if (!componentValues[i].equals(values[i])) return false;
		}
		
		return subMatchEvent.subMatch (event);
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
	
	public void setIncludePreCond(int newstatus){
		includePreCond = newstatus;
	}
	
	public void setIncludePostCond(int newstatus){
		includePostCond = newstatus;
	}
	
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
}
