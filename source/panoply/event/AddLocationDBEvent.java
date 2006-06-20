/**
 * This event requests to add in another Location DB
 * 
 */
package panoply.event;

import panoply.location.*;

public class AddLocationDBEvent extends LocationEvent {
	public AddLocationDBEvent (String dbname, Database db) {
		super (EventSubType.ADDLOCDB);
		userType = dbname;
		attachment = db; 
	}
}
