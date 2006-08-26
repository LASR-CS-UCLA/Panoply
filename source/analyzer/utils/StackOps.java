package analyzer.utils;
/**
 * StackOps
 * 
 * Initial implementation of basic stack operations utility.
 * 
 * @author kfe
 *
 */

public class StackOps {
	/**
	 * getCurrentFrame
	 * 
	 * Looks at the current stack trace and determines where the calling 
	 * thread must be located. This cannot be used internal to any
	 * objects in the "analyzer.*" hierarchy.
	 * 
	 * @return the current stack frame of the caller
	 */
	public static StackTraceElement getCurrentFrame() {
		int c = 0;
		//Get the current Thread's stack
		StackTraceElement ste[] = Thread.currentThread().getStackTrace();
		
		//walk through the stack past any parts inside the Analyzer code

		for(int i = 0;i<ste.length;i++) {
			//System.out.println(ste[i]);
			if(ste[i].toString().startsWith("analyzer")) {
				c=i;
				break;
			}
		}

		for(int j = c; j<ste.length;j++) {
			//System.out.println(ste[j]);
			if(!ste[j].toString().startsWith("analyzer"))  {
				c = j;
				break;
			}
		}
		return ste[c];
	}
	
	
	public static int getCallerFrameIndex(StackTraceElement ste[], int startIndex,
			String calleeClassName, String calleeMethodName){
		
		if ((ste==null) || (ste.length<=0) || 
				(startIndex >= ste.length) || (calleeClassName==null)) return -1;
		String patternStr = StackOps.class.getCanonicalName() + ".";
		
		if (calleeMethodName!=null) patternStr = patternStr + calleeMethodName;
		else patternStr = patternStr + "<init>";	// contructor method
		
		for (int i=startIndex;i<ste.length;i++){
			if (ste[i].toString().startsWith(patternStr)) return i;
		}
		return -1;
	}
	
	public static StackTraceElement getCallerFrame(String calleeClassName, String calleeMethodName){
		StackTraceElement ste[] = Thread.currentThread().getStackTrace();
		
		int currentFrameIndex = getCallerFrameIndex(ste, 0, 
				StackOps.class.getCanonicalName(),
				"getCallerFrame"							// this MUST match the method name
				);		 
		if (currentFrameIndex<0) return null;
		
		int calleeFrameIndex = getCallerFrameIndex(ste, currentFrameIndex+1, 
				calleeClassName,
				calleeMethodName);
		if (calleeFrameIndex<0) return null;
		if (calleeFrameIndex+1>=ste.length) return null;
		return ste[calleeFrameIndex+1];
	}
	
}
