/* Class serves purely as a store for different types of NegotiationMessage(s).
 * Eventually this will be incorportated into Event subtypes.
 * 
 * @author vrama
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */

package panoply.policy;

public class NegotiationMessageType
{
	// Message type definitions
	public static final int REQUEST = 1;
	public static final int OFFER = 2;
	public static final int POLICY = 3;
	public static final int TERMINATE = 4;
	
	public static final String[] MessageTypeString = {
		"UNKNOWN",
		"REQUEST",
		"OFFER",
		"POLICY",
		"TERMINATE"		
	};
	
	public static String toString(int msgType){
		if ((msgType<=0) || (msgType>=MessageTypeString.length)) return MessageTypeString[0];
		else return MessageTypeString[msgType];
	}
}