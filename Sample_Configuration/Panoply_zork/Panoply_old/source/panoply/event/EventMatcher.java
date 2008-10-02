/*
 * Created on Mar 13, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.event;


import java.io.Serializable;


/**
 * EventMatcher is an abstract class that encodes an event pattern.
 * 
 */
public abstract class EventMatcher implements  Serializable {

    /**
     * 
     */
    public EventMatcher() {
        super();
        // TODO Auto-generated constructor stub
    }

    public abstract int [] getEventInterest() ;
    public abstract String[] getSupplementalEventInterest();
    public static EventMatcher createEventMatcher(final int []types, final String[] suppl) {
        return new EventMatcher() {
            public int [] getEventInterest() {
                return types;
            }

            public String[] getSupplementalEventInterest() {
                return suppl;
            }
    };
    }
}
