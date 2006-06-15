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
}
