/* The NegotiationMessage class is defined here. This is the
 * basic negotiation protocol data unit and implements the
 * Serializable class in order to allow remote object transfers.
 * 
 * @author vrama
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */

package panoply.policy;


import java.io.*;
import java.util.*;

import analyzer.*;
import analyzer.event.*;
import analyzer.object.DefaultAnalyzerObject;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;

public class NegotiationMessage extends DefaultAnalyzerObject implements Serializable, AnalyzerEventInterface
{
	public static final long serialVersionUID = 17299271;
	
	// Maximum lengths of certain fields
	public final int MAX_ENTRIES = 50;
	public final int MAX_SUPPORT = 50;
	public final int MAX_OPTIONS = 50;

	// Identity of sender
	private String sourceID;

	// Add something in the future to dictate type of these IDs
	// i.e. sphere ID, IP address, hostname, etc.
	int sidType;
	
	// Identity of recipient
	private String destinationID;

    // Add something in the future to dictate type of these IDs
    // i.e. sphere ID, IP address, hostname, etc.
    int didType;
    
	/* Message type (From NegotiationMessageType class)
     * 1 = REQUEST
     * 2 = OFFER
     * 3 = POLICY/OBLIGATION
     * 4 = TERMINATION 
	 */
	private int messageType;
    
    /* Message subtype (From NegotiationMessageType class)
     * 1 = REPLY
     * 2 = ACCEPT
     * 3 = REJECT
     */
    private int messageSubType;

	// Major field: number of entries
	private int numEntries;

	// Major field: content of entries
	String entry[] = new String[MAX_ENTRIES];
	int entryID[] = new int[MAX_ENTRIES];
    
    // What entries from messages received do my 'entry[]' entries refer to?
    int entryReferral[] = new int[MAX_ENTRIES];

	// Additional supporting policy statements and caveats. Each value is a Vector
	Hashtable extra = new Hashtable(MAX_SUPPORT);

	// Any extra information (to interpret entries above,
	// policy and predicate definitions, descriptors,
	// 3rd party info for certificate chains, etc.)
	Hashtable option = new Hashtable(MAX_OPTIONS);
    
    // Optional field to indicate what time a negotiation started,
    // this message being a part of that negotiation.
    public long timestamp;
	
    // this eventState field helps the analyzer differentiate and establish order on
    // the state, sequence and action happened to the event
    // For example: 
    // A preparing to send event E to B: counter=1
    // B receiving E: counter = 2
    // event E with counter=2 is happended right after and caused by event E with counter=1
    // Watch out for loop
    // AnalyzerObjectState eventState = null; 

	public NegotiationMessage(int type)
	{
		messageType = type;
        messageSubType = NegotiationMessageType.UNDEFINED;
		numEntries = 0;
        timestamp = System.currentTimeMillis();
        setObjectStateAllowed(true);		// record state for Analyzer
	}

    public NegotiationMessage(int type, int subtype)
    {
        messageType = type;
        messageSubType = subtype;
        numEntries = 0;
        timestamp = System.currentTimeMillis();
        setObjectStateAllowed(true);		// record state for Analyzer
    }

	public NegotiationMessage(String sid, String did, int type)
	{
		sourceID = sid;
		destinationID = did;
        sidType = Constants.UNDEFINED;
        didType = Constants.UNDEFINED;
		messageType = type;
        messageSubType = NegotiationMessageType.UNDEFINED;
		numEntries = 0;
        timestamp = System.currentTimeMillis();
        setObjectStateAllowed(true);		// record state for Analyzer
	}

    public NegotiationMessage(String sid, String did, int type, int subtype)
    {
        sourceID = sid;
        destinationID = did;
        sidType = Constants.UNDEFINED;
        didType = Constants.UNDEFINED;
        messageType = type;
        messageSubType = subtype;
        numEntries = 0;
        timestamp = System.currentTimeMillis();
        setObjectStateAllowed(true);		// record state for Analyzer
    }

    public Object clone()
    {
        NegotiationMessage newnm = new NegotiationMessage(sourceID,destinationID,messageType,messageSubType);
        newnm.sidType = sidType;
        newnm.didType = didType;
        newnm.numEntries = numEntries;
        newnm.entry = entry.clone();
        newnm.entryID = entryID.clone();
        newnm.entryReferral = entryReferral.clone();
        newnm.extra = (Hashtable) extra.clone();
        newnm.option = (Hashtable) option.clone();
        return newnm;
    }
    
	public int numberOfEntries()
	{
		return numEntries;
	}
	
	public int getType()
	{
		return messageType;
	}
	
	public void setType(int type)
	{
		messageType = type; 
	}
	
    public int getSubType()
    {
        return messageSubType;
    }
    
    public void setSubType(int subtype)
    {
        messageSubType = subtype; 
    }
    
	public String[] entries()
	{
		return entry;
	}
	
	public int[] entryIDs()
	{
		return entryID;
	}
	
	public boolean addEntry(String s, int id)
	{
		if(numEntries >= MAX_ENTRIES)
			return false;
		entry[numEntries] = s;
		entryID[numEntries] = id;
		numEntries++;
		return true;
	}
	
    public void addEntryRef(int ref, int id)
    {
        for(int i=0;i<numEntries;i++)
        {
            if(entryID[i] == id)
            {
                entryReferral[i] = ref;
                return;
            }
        }
    }
    
    public boolean setEntry(String s, int id)
    {
        for(int i=0;i<numEntries;i++)
        {
            if(entryID[i] == id)
            {
                entry[i] = s;
                return true;
            }
        }
        return false;
    }
    
    public String getEntry(int id)
    {
        for(int i=0;i<numEntries;i++)
        {
            if(entryID[i] == id)
                return entry[i];
        }
        return null;
    }
    
    public boolean setEntryRef(int ref, int id)
    {
        for(int i=0;i<numEntries;i++)
        {
            if(entryID[i] == id)
            {
                entryReferral[i] = ref;
                return true;
            }
        }
        return false;
    }
    
    public int getEntryRef(int id)
    {
        for(int i=0;i<numEntries;i++)
        {
            if(entryID[i] == id)
                return entryReferral[i];
        }
        return -1;
    }
    
	// Add parameters later to convert the IDs to proper format
	// (like IP address, etc.) and return appropriate value.
	public String getSrc()
	{
		return sourceID;
	}

	public String getDst()
	{
		return destinationID;
	}
	
	public Object getOption(int ID)
	{
		if(option.isEmpty())
			return null;
		return option.get(java.lang.Integer.toString(ID));
	}
	
	public boolean setOption(Object opt, int ID)
	{
        if(opt == null)
            return false;
	    if(!option.containsKey(java.lang.Integer.toString(ID)) && option.size() == MAX_OPTIONS)
	        return false;
	    option.put(java.lang.Integer.toString(ID),makeSerializable(opt));
	    return true;
	}
	
    public NegotiationMessage append(NegotiationMessage napp)
    {
        if(messageType == napp.getType())
        {
            int nappSize  = napp.numberOfEntries();
            int[] nids = napp.entryIDs();
            for(int i=0;i<nappSize;i++)
            {
                addEntry(napp.getEntry(nids[i]),nids[i]);
                addEntryRef(napp.getEntryRef(nids[i]),nids[i]);
                setOption(napp.getOption(nids[i]),nids[i]);
                Vector next = napp.extras(nids[i]);
                int ns = next.size();
                for(int j=0;j<ns;j++)
                    attachExtra(nids[i],next.elementAt(j));
            }
        }
        return this;
    }
    
	Object makeSerializable(Object o)
	{
	    if(o.getClass() == (new Hashtable()).getClass())
	    {
	        Hashtable h = (Hashtable)o;
	        Enumeration e = h.keys();
			while(e.hasMoreElements())
			{
				String ind = (e.nextElement()).toString();
			    int index = java.lang.Integer.parseInt(ind);
			    String val = (h.get(index)).toString();
				h.put(ind,val);
			}
			return h;
	    }
	    else if(o.getClass() == (new Hashtable[1]).getClass())
	    {
	        Hashtable harr[] = (Hashtable[])o;
	        for(int i=0;i<harr.length;i++)
	        {
		        Enumeration e = (harr[i]).keys();
				while(e.hasMoreElements())
				{
					Object ind = e.nextElement();
				    String val = ((harr[i]).get(ind)).toString();
					(harr[i]).put(ind.toString(),val);
				}
	        }
	        return harr;
	    }
	    else
	        return o;
	}
	
	public void flush()
	{
	    numEntries = 0;
        entry = new String[MAX_ENTRIES];
        entryID = new int[MAX_ENTRIES];
        entryReferral = new int[MAX_ENTRIES];
        extra = new Hashtable(MAX_SUPPORT);
        option = new Hashtable(MAX_OPTIONS);
	}
	
    public void clearEntry(int id)
    {
        extra.remove(Integer.toString(id));
        option.remove(Integer.toString(id));
        int count = 0;
        while(entryID[count] != id)
            count++;
        for(int i=count;i<numEntries-1;i++)
        {
            entryID[i] = entryID[i+1];
            entry[i] = entry[i+1];
            entryReferral[i] = entryReferral[i+1];
        }
        numEntries--;
    }
    
	public String toString()
	{
        String s = "\n--------------------------\n";
        String sidname = Constants.getIDType(sidType);
        s = s + "From" + (sidname.equals("UNDEFINED") ? ": ":" (" + sidname + "): ");
		s = s + (sourceID == null ? "(unknown)":sourceID);
        String didname = Constants.getIDType(didType);
        s = s + "\nTo" + (didname.equals("UNDEFINED") ? ": ":" (" + didname + "): ");
		s = s + (destinationID == null ? "(unknown)":destinationID);
        String typename = NegotiationMessageType.toString(messageType);
        String subtypename = NegotiationMessageType.subTypeString(messageSubType);
        s = s + "\nType: " + typename + "\nSubtype: " + subtypename;
		s = s + "\nNumber of Entries: " + numEntries;
		for(int i=0;i<numEntries;i++)
        {
			s = s + "\n" + entryID[i] + ": "+ entry[i];
            if(messageType == NegotiationMessageType.REQUEST)
                if(entryReferral[i] >= 0)
                    s = s + " (Refers to earlier request #" + entryReferral[i] + ") ";
            Object op = getOption(entryID[i]);
            if(op instanceof String)
                s = s + ":Option=" + op.toString();
            if(op instanceof Hashtable[])
            {
                Hashtable hta[] = (Hashtable[])op;
                for(int j=0;j<hta.length;j++)
                    s = s + ":Option=" + hta[j];
            }
            Vector vp = extras(entryID[i]);
            String ext = "";
            for(int j=0;j<vp.size();j++)
            {
                Object ob = vp.elementAt(j);
                if(ob instanceof String)
                {
                    if(ext.equals(""))
                        ext = ob.toString();
                    else
                        ext = ext + "," + ob.toString();
                }
                else
                {
                    if(ext.equals(""))
                        ext = ob.getClass().toString();
                    else
                        ext = ext + "," + ob.getClass().toString();
                }
            }
            s = s + ":Extras=" + ext;
        }
        s = s + "\n--------------------------\n";
		return s;
	}

    public boolean setExtra(int ID, Object o)
    {
        if(extra == null)
            extra = new Hashtable();
        if(!extra.containsKey(java.lang.Integer.toString(ID)) && extra.size() == MAX_SUPPORT)
            return false;
        extra.put(java.lang.Integer.toString(ID),o);
        return true;
    }
    
    public boolean attachExtra(int ID, Object o)
    {
        if(!extra.containsKey(java.lang.Integer.toString(ID)) && extra.size() == MAX_SUPPORT)
            return false;
        Vector v;
        if(!(extra.containsKey(java.lang.Integer.toString(ID))))
        {
            v = new Vector(0,1);
            v.addElement(o);
            extra.put(java.lang.Integer.toString(ID),v);
        }
        else
        {
            v = (Vector) (extra.get(java.lang.Integer.toString(ID)));
            v.addElement(o);
        }
        return true;
    }
    
    public Vector extras(int ID)
    {
        if(extra.isEmpty())
            return new Vector(0,1);
        Object o = extra.get(java.lang.Integer.toString(ID));
        if(o == null)
            return new Vector(0,1);
        if(o instanceof Vector)
            return (Vector) o;
        else
            return new Vector(0,1);
    }

    // for AnalyzerEventInterface
	public AnalyzerEvent createAnalyzerEvent(
				Object creator, 
				Object sender, 
				Object receiver,
				Object finalReceiver,
				int eventstatus				// status defined in AnalyzerEvent.EVENTSTATUS_????
				){
    	// if (!PanoplyLogger.isPanoplyEventLogAble(this)) return null;
    	
		PanoplyAnalyzerEvent anaEvent = PanoplyAnalyzerEvent.generateEvent(
				this,		// negotiationMsg
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(creator), 
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(sender), 
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(receiver), 
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(finalReceiver), 
				eventstatus);
		
		if (anaEvent!=null) anaEvent.setApplicationObject(this);
		
		return anaEvent;
	}
	
	/*
	// for AnalyzerEventInterface
	public AnalyzerObjectState getEventState(){
		return getAnalyzerObjectState();
	}

    // for AnalyzerEventInterface
	public void setEventState(AnalyzerObjectState newEventState){
		setAnalyzerObjectState(newEventState);
	}
	*/
}
