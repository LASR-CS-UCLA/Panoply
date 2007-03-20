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
	public boolean includePreCond = true;		// accept event with precond
	public boolean includeNoPreCond = true;		// accept event without precond
	
	AnalyzerEvent subMatchEvent;
	
	int[] componentIndices = null;
	String[] componentValues = null;
	
	public AnalyzerEventMask(){
		subMatchEvent = new AnalyzerEvent();
	}
	
	public void reset(){
		componentIndices = null;
		componentValues = null;
		subMatchEvent = new AnalyzerEvent();
	}
	
	public boolean isMatched(AnalyzerEvent event){
		if ((!includePreCond) && event.isContainedPreCond()) return false;
		if ((!includeNoPreCond) && (!event.isContainedPreCond())) return false;
		
		if ((componentIndices==null) || (componentValues==null)) return true;
		
		String[] values = event.getComponentValues(componentIndices);
		
		for (int i=0; i<componentValues.length; i++){
			if ((componentValues[i]==null) || componentValues[i].isEmpty()) continue;
			if (!componentValues[i].equals(values[i])) return false;
		}
		
		return subMatchEvent.subMatch (event);
	}
	
	public void setMask(int[] compidxs, String[] compvals){
		componentIndices = compidxs;
		componentValues = compvals;
	}
	
	public void setMask(Vector<ComponentIndices> compindices){
		subMatchEvent.addDynamicComponents(compindices);
		// System.out.println(compindices);
		System.out.println(subMatchEvent.toLogString());
	}
}
