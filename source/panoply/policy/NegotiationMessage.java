package panoply.policy;

import java.lang.*;
import java.io.*;
import java.util.*;

// Every message must contain a source ID.
// Every message must contain a string buffer which may be used 
//	(optionally) to store policy or other information that
//	cannot be semantically evaluated by the external component
//	of the policy manager.
// A request message must contain the number of requests, and each
//	request specified in semantically understandable way in the
//	string buffer.
// An offer message must contain the number of offers, and the requests
//	that these are in reply to must be mentioned.
// A policy message must contain the number of policies and obligations
//	and the requests that they refer to.
// Every message may contain caveats

// A request need not be just for a resource access, it could be a question
//	or a request for performance of an action, or running of a service.
//	The permitting party could offer specific resources in response to
//	such an action request (how this can be done needs to be thought through).

/* PROSPECTUS: Write something about fundamental operations being requests,
 * policies, obligations, offers. Claim and justify that these are enough
 * for any kind of negotiation.
 * 
 * @author vrama
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */


class NegotiationMessageType
{
	// Message type definitions
	public static final int REQUEST = 1;
	public static final int OFFER = 2;
	public static final int POLICY = 3;
	public static final int TERMINATE = 4;
}

class IDType
{
	public static final int SPHERE = 1;
}

class NegotiationMessage implements Serializable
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

	// Message type
	// 1 = REQUEST
	// 2 = OFFER
	// 3 = POLICY/OBLIGATION
	// 4 = TERMINATION
	private int messageType;

	// Major field: number of entries
	private int numEntries;

	// Major field: content of entries
	String entry[] = new String[MAX_ENTRIES];
	int entryID[] = new int[MAX_ENTRIES];

	// Additional supporting policy statements and caveats
	Vector extra = new Vector(MAX_SUPPORT);

	// Any extra information (to interpret entries above,
	// policy and predicate definitions, descriptors,
	// 3rd party info for certificate chains, etc.)
	Vector option = new Vector(MAX_OPTIONS);

	public NegotiationMessage(int type)
	{
		messageType = type;
		numEntries = 0;
	}

	public NegotiationMessage(String sid, String did, int type)
	{
		sourceID = sid;
		destinationID = did;
		messageType = type;
		numEntries = 0;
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
	
	public String getOption(int reqIndex)  // Change this to insert number between option value; same for below
	{
		if(option.isEmpty() || option.size() <= reqIndex)
			return null;
		return (option.elementAt(reqIndex)).toString();
	}
	
	public boolean setOption(String opt, int reqID)
	{
		if(reqID >= 0 && reqID <= option.size() && option != null)
		{
			option.insertElementAt(opt,reqID);
			return true;
		}
		else
			return false;
	}
	
	public String toString()
	{
		String s = "From " + (sourceID == null ? "(unknown)":sourceID);
		s = s + " to " + (destinationID == null ? "(unknown)":destinationID);
		if(messageType == NegotiationMessageType.REQUEST)
			s = s + " : REQUEST"; 
		if(messageType == NegotiationMessageType.OFFER)
			s = s + " : OFFER";
		if(messageType == NegotiationMessageType.POLICY)
			s = s + " : POLICY";
		if(messageType == NegotiationMessageType.TERMINATE)
			s = s + " : TERMINATE";
		s = s + "\n" + numEntries;
		for(int i=0;i<numEntries;i++)
			s = s + "\n" + entry[i];
		return s;
	}
}
