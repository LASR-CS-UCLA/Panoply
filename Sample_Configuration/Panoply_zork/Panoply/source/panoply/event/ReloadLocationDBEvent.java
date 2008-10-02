/**
 * This event requests to load/reload a Location DB
 * 
 */

package panoply.event;

import panoply.location.*;

public class ReloadLocationDBEvent extends LocationEvent {
	public ReloadLocationDBEvent (String dbname) {
		super (EventSubType.RELOADDB);
		attachment = dbname; 
	}
	
	public String getDatabaseName () {
		return (String) attachment;
	}
}
