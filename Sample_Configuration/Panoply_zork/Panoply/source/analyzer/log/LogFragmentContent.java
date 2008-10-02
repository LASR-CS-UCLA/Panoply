package analyzer.log;

/**
 * @author Nam Nguyen
 *
 * An exact image of a fragment log file.  Used by LogCollector/LogProvider to transfer
 * log files
 * 
 * Can be used for both relation/event files
 */

public class LogFragmentContent extends LogFragmentDescriptor{

	/**
	 * 
	 */
	private static final long serialVersionUID = 5807159167467720666L;

	public StringBuffer logContent = null;
}
