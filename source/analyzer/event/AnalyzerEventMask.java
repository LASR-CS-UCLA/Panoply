package analyzer.event;

/**
 * @author Nam Nguyen
 * 
 * Used for searching
 *
 */
public class AnalyzerEventMask {
	public boolean includePreCond = true;		// accept event with precond
	public boolean includeNoPreCond = true;		// accept event without precond
	
	int[] componentIndices;
	String[] componentValues;
	
	public boolean isMatched(AnalyzerEvent event){
		if ((!includePreCond) && event.isContainedPreCond()) return false;
		if ((!includeNoPreCond) && (!event.isContainedPreCond())) return false;
		
		if ((componentIndices==null) || (componentValues==null)) return true;
		
		String[] values = event.getComponentValues(componentIndices);
		
		for (int i=0; i<componentValues.length; i++){
			if ((componentValues[i]==null) || componentValues[i].isEmpty()) continue;
			if (!componentValues[i].equals(values[i])) return false;
		}
		return true;
	}
	
	public void setMask(int[] compidxs, String[] compvals){
		componentIndices = compidxs;
		componentValues = compvals;
	}
}
