/*
 * Created on Feb 11, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.event;

import java.io.Serializable;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class Event implements Serializable {
	Serializable attachment;
	
	public Event() {
		attachment = null;
	}
	
	public Event(Serializable attached) {
	attachment = attached;
	};
	
}
