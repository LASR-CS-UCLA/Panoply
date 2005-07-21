/*
 * Created on Mar 13, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.event;


import java.io.Serializable;
import java.util.EnumSet;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public abstract class EventDispatcher implements  Serializable {

    /**
     * 
     */
    public EventDispatcher() {
        super();
        // TODO Auto-generated constructor stub
    }

    public abstract int [] getEventInterest() ;
    public abstract String[] getSupplementalEventInterest();

}
