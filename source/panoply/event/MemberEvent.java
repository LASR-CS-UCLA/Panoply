package panoply.event;

import analyzer.event.AnalyzerEvent;
import analyzer.log.AnalyzerEventParameter;
import panoply.apps.analyzer.event.ParameterName;
import panoply.sphere.SphereHandle;
import panoply.sphere.SphereID;

/*
 * Created on Feb 13, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class MemberEvent extends Event {
	public static final int PARENT = 0;
    public static final int CHILD = 1;
    public static final int REGISTER = 0;
    public static final int UNREGISTER = 1;
    public static final int FAILURE = 2;
    public int relationship = 0;
    
    /* 
     * MemberEvent alerts the sphere to a change in membership. 
     * 
     *  The first argument identifies the event as a register/unregister message.
     *  The second argument is the associated sphere handle.
     *  The third argument indicates the relationship of the sphere in question. This is ignored in the event
     *  of unregister events. 
     */
    
    public MemberEvent(int status, EventReceiver sh, int relationship) {
        this.type.val = EventType.MEMBERSHIP; //Doorman event
	    if(status == REGISTER) this.subType.val = EventSubType.REGISTER;  //incoming candidacy
        else if(status == UNREGISTER) this.subType.val = EventSubType.UNREGISTER;
        else if(status == FAILURE) this.subType.val = EventSubType.FAILURE;
        if(status == REGISTER) this.relationship = relationship;
        attachment = sh;
    }
    
    public SphereHandle getSphereHandle () {
    	return (SphereHandle) attachment;
    }
    
	/* (non-Javadoc)
	 * @see panoply.event.Event#addExtraParameters(panoply.apps.analyzer.event.PanoplyAnalyzerEvent)
	 */
	public void addExtraParameters(AnalyzerEvent anaevt){
		super.addExtraParameters(anaevt);
		if (attachment!=null){
			AnalyzerEventParameter param = new AnalyzerEventParameter(ParameterName.AssociateSphereHandle, attachment);
			anaevt.addEventParameter(param);
			SphereID sphereID = ((SphereHandle) attachment).getSphereid();
			if (sphereID!=null){
				anaevt.addEventParameter(sphereID.getAnalyzerEventParameter());				
			}
		}
	}	
}
