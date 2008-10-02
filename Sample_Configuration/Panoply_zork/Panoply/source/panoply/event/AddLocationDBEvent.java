/**
 * This event requests to add in another Location DB
 * 
 */
package panoply.event;

import panoply.location.*;

public class AddLocationDBEvent extends LocationEvent {
	public AddLocationDBEvent (RawTextDatabase db) {
		super (EventSubType.ADDLOCDB);
		attachment = db; 
	}
	
	public RawTextDatabase getRawDatabase () {
		return (RawTextDatabase) attachment;
	}
}
