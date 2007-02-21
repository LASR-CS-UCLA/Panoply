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
	
	public boolean isMatched(AnalyzerEvent event){
		if ((!includePreCond) && event.isContainedPreCond()) return false;
		if ((!includeNoPreCond) && (!event.isContainedPreCond())) return false;
		return true;
	}
}
