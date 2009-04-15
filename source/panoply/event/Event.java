/**
 * Event.java
 * Created on Feb 11, 2005
 *
 * Superclass of all events.
 *
 */
package panoply.event;

import java.io.Serializable;
import java.util.Vector;
import jpl.fli.module_t;

import panoply.event.scopes.EventScope;
import panoply.sphere.SphereID;
import panoply.security.UniqueID;
import panoply.utils.debug.Debug;

import analyzer.event.*;
import analyzer.log.AnalyzerEventParameter;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerObjectState;
import analyzer.object.AnalyzerObjectType;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.event.PanoplyHelper;
import panoply.apps.analyzer.event.ParameterName;
import panoply.apps.analyzer.log.PanoplyLogger;

public class Event implements Comparable, Serializable, Cloneable, AnalyzerObject, AnalyzerEventInterface {
    
    private static final long serialVersionUID = 3835159454009405750L;
	private static String moduleName = "Event";
    EventType type;
    EventSubType subType;
    String userType;
    public SphereID eventproducer; //what sphere or application created this event?
    public SphereID sourcesphere; //what sphere did this event originate from?
    public transient Object producingobject = null;
    String appName = null; 
    //EventSignature signature; //signature over the serialized event
   
    public Object attachment;
    
    protected Vector visitedSpheres = new Vector(5);
    protected UniqueID uid;
    public boolean paired = false;
    public boolean directed = false;
    EventScope scope;
    public boolean manuallyGenerated = false;  // Flags whether or not the event was generated through
                                               // manual triggers, such as the CommandLineInterface
    
    // this eventState field helps the analyzer differentiate and establish order on
    // the state, sequence and action happened to the event
    // For example: 
    // A preparing to send event E to B: counter=1
    // B receiving E: counter = 2
    // event E with counter=2 is happended right after and caused by event E with counter=1
    // Watch out for loop
    AnalyzerObjectState eventState = null; 
	
    public Event() {
        super();
        eventproducer = SphereID.getLocalSID();
        sourcesphere = SphereID.getLocalSID();
        uid = new UniqueID();
        type = new EventType(EventType.UNDEFINED);
        subType = new EventSubType(EventSubType.UNDEFINED);
		scope = new EventScope();
    }
    
    public Event(EventType et, EventSubType est) {
        super();
		uid = new UniqueID();
        type = new EventType(EventType.UNDEFINED);
        subType = new EventSubType(EventSubType.UNDEFINED);
		eventproducer = SphereID.getLocalSID();
        sourcesphere = SphereID.getLocalSID();
        if(et!=null)
			type = et;
        if(est!=null)
			subType = est;        
		userType = null;
		scope = new EventScope();	
    };

    public Event(EventType et, String supp) {
        super();
		uid = new UniqueID();
        type = new EventType(EventType.UNDEFINED);
        subType = new EventSubType(EventSubType.UNDEFINED);
        eventproducer = SphereID.getLocalSID();;
        sourcesphere = SphereID.getLocalSID();
        if(et!=null)
			type = et;
        userType = supp;
		scope = new EventScope();
    }
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAnalyzerObjectID()
	 */
	public String getAnalyzerObjectID(){
		if (uid==null) return null;
		return uid.toString();
	}

	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAnalyzerObjectType()
	 */
	public AnalyzerObjectType getAnalyzerObjectType(){
		return PanoplyAnalyzerEventTypes.getPanoplyAnalyzerEventType(this);
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getDisplayTitle()
	 */
	public String getDisplayTitle(){
		return toString();
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAttribute()
	 */
	public String getAnalyzerObjectAttribute(){
		return null;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#setAttribute(java.lang.String)
	 */
	public void setAnalyzerObjectAttribute(String newattr){
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#isObjectStateAllowed()
	 */
	public boolean isObjectStateAllowed() {
		// TODO Auto-generated method stub
		return true;
	}
	
	/*
	 * (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAnalyzerObjectState()
	 *  
	 */
	public AnalyzerObjectState getAnalyzerObjectState(){
		return eventState;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#setAnalyzerObjectState(analyzer.AnalyzerObjectState)
	 * 
	 */
	public void setAnalyzerObjectState(AnalyzerObjectState newEventState){
		if (eventState==null) eventState = newEventState;
		else eventState.updateState(newEventState);
	}
	
	/**
	 * Add additional parameters
	 * To be overide by subclass
	 */
	public void addExtraParameters(AnalyzerEvent anaevt){
		AnalyzerEventParameter param;
		if (userType!=null) {
			param = new AnalyzerEventParameter("EvtUType", userType);
			anaevt.addEventParameter(param);
		}
		if (producingobject!=null){
			param = new AnalyzerEventParameter("Producingobj", producingobject);
			anaevt.addEventParameter(param);
		}
		if (attachment!=null){
			if (attachment instanceof AnalyzerObject){
				param = new AnalyzerEventParameter(ParameterName.EventAttachment, attachment);
				anaevt.addEventParameter(param);
			} else if (attachment instanceof String){
				param = new AnalyzerEventParameter(ParameterName.EventAttachment, attachment);
				anaevt.addEventParameter(param);				
			}
		}
	}

    // for AnalyzerEventInterface
	public AnalyzerEvent createAnalyzerEvent(
				Object creator, 
				Object sender, 
				Object receiver,
				Object finalReceiver,
				int eventstatus				// status defined in AnalyzerEvent.EVENTSTATUS_????
				){
    	if (!PanoplyLogger.isPanoplyEventLogAble(this)) return null;
    	
		AnalyzerEvent anaEvent = PanoplyHelper.generateEvent(
				this,		// panoplyEvent
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(creator), 
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(sender), 
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(receiver), 
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(finalReceiver), 
				eventstatus);

		if (anaEvent!=null) anaEvent.setApplicationObject(this);
		addExtraParameters(anaEvent);
		
		return anaEvent;
	}
	
	// NAM NGUYEN
	/**
	 * 
	 * Add another state layer into the current one
	 * Usually used for multiple protocol layer
	 * 
	 */
	public void addObjectStateLayer(){
		if (eventState==null){
			Thread.dumpStack();
			System.out.println("ABORT! attempting to add layer to a null object state of an event");
			System.exit(1);
		}
		eventState = eventState.createWrapperObjectState();
	}
	
	/*
	 * 
	 * Remove the outside state layer from the current one
	 * Usually used for multiple protocol layer
	 * 
	 */
	public void removeObjectStateLayer(){
		if (eventState==null){
			Thread.dumpStack();
			System.out.println("ABORT! attempting to remove layer from a null object state of an event");
			System.exit(1);
		}
		eventState = eventState.getSubState();
	}
	
	public Event cloneEvent(){
		try{
			Event newevt = (Event)super.clone();
			if (eventState==null) newevt.eventState=null;
			else newevt.eventState = eventState.cloneObjectState();
			return newevt;
		} catch (CloneNotSupportedException e){
			System.out.println(e);
			return null;
		}
	}
    
    public SphereID getSourceSphere()
    {
        return sourcesphere;
    }
    
    public UniqueID getUniqueID() {
        return uid;   
    }

	/** genNewUID() 
	 * 
	 * Reset the unique ID for the event.
	 * 
	 */
	public void genNewUID() {
		uid = new UniqueID();
	}
    
    public int compareTo(Object evt) {
        try {
        Event event = (Event) evt;
        if(type.val < event.type.val) return -1;
        if(type.val == event.type.val) return 0;
        else return 1; 
        } catch (ClassCastException ce) {
			Debug.print(moduleName, Debug.WARNING, "Can't compare " + evt + " to " + this);
			return -1; //objects are incomparable, so this isn't really valid
        }
    }

    public Object getAttachment() {
        return attachment;
    }

    public void setAttachment(Object attachment) {
        this.attachment = attachment;
    }

    public int getTypeVal() {
        return type.val;
    }
    
    public int getSubTypeVal() {
        return subType.val;
    }
    public EventSubType getSubType() {
        return subType;
    }

    public void setSubType(int value) {
        this.subType.val = value;
    }

    public String getUserType() {
        if(userType !=null)
			return userType;
        else return "";
    }

    public void setUserType(String usertype) {
        this.userType = usertype;
    }

    public EventType getType() {
        return type;
    }

    public void setType(int value) {
        this.type.val = value;
    }
    
    public String getAppName() {
    	return appName;
    }
    
    public void setAppName(String appname) {
    	appName = appname;
    }

    public void visitedSphere(SphereID sid) {
        visitedSpheres.add(0,sid);
    }
    
    public boolean checkVisit(SphereID sid) {
        if(visitedSpheres.contains(sid))
            return true;
        else return false;
        
    }
    
    public Vector getPath() {
        return visitedSpheres;
    }
    public void resetVisit() {
        if(visitedSpheres.size()>0)
			visitedSpheres.remove(0);
    }
    
	public void reset() {
		resetVisit();
		genNewUID();
		if(Debug.on) Debug.println(moduleName, Debug.DETAIL,"Event is reset.");
		//if(Debug.on) dumpPath();
	}
	
    public void dumpPath() {
        //System.out.println(moduleName + " Path is length: " + visitedSpheres.size());
        //for(int i = 0;i < visitedSpheres.size();i++)
         //   System.out.println(moduleName+ " Sphere: " + visitedSpheres.elementAt(i));
    }
    
    public SphereID[] getVisitedSpheres() {
        int vsnum = visitedSpheres.size();
        SphereID [] path = new SphereID[vsnum];
        for(int i = 0; i<vsnum; i++) {
            path[i] = (SphereID) visitedSpheres.elementAt(i);
        }
        return path;
    }
    public String toString() {

		return type.toString() + "," 
		+ subType.toString() + "," + userType;
    }
    
	public void process() {
		if(scope == null) {
			if(Debug.on) Debug.println(moduleName,Debug.WARNING,"Scope is null in event " + toString());
			return;
		}
		scope.checkForProcessing();
	}
    
	public void setScope(EventScope s) {
		scope = s;
	}
}
