/* Classe serves purely as a container for different states a PolicyManager can be in.
 *  
 * @author vrama
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */

package panoply.policy;

class PolicyManagerState
{
	public static final int START = 0;
	public static final int INITIATE = 1;
	public static final int SERVICE = 2;
	public static final int EXPECT = 3;
	public static final int PROCESS = 4;
	public static final int STOP = 5;
}