import java.io.*;
import java.lang.*;
import java.net.*;
import java.util.*;
import jpl.*;

class PolicyEngine
{
	public static String knowledgeBase = "policy.pl"; //Prolog file containing facts and rules

	public boolean addFact(String fact)
	{
		return true;
	}

	public boolean addRule(String rule)
	{
		return true;
	}

	public String queryResult(String knBase, String query)
	{
		String result = "";
		
		Query kbq = new Quer("consult('" + knBase + "')");
		if(!kbq.hasSolution())
			return null;

		Query q = new Query(query);
		// test by case whether query returns:
		// * no: return table size is 0
		// * yes: return table size is 1, entry is empty
		// * one variable solution: single key, multiple entries
		// * multiple variable solutions: multiple keys, multiple entries for each

		// For now, use goal processing to test each case; later on, write a function to parse query string to extract variables, if any.
		Hashtable[] qResult = q.allSolutions();
		if(qResult.length == 0)
			return(NULL);
		if(qResult.length == 1)
			if(qResult[0].size() == 0)
				return("");
		for(int i=0;i<qResult.length;i++)
		// Write sometihng here
		return result;
	}

	// Computes all sets of policies that would satisfy the query
	public StringTokenizer computePolicies(String kb, String query)
	{
	}

	public PolicyEngine()
	{
	}
}

class Controller
{
	static PolicyEngine pEngine;

	public Controller()
	{
		pEngine = new PolicyEngine();
	}

	// If initiating negotiation, figure out what to send
	// (i.e. requests, queries, etc.); might require parameters
	// like identity of the opposite party to be passed, which
	// will be decided later.
	public NegotiationMessage initNegMesg()
	{
	}

	String generateLocalQuery(NegotiationMessage recv)
	{
		String query = "";
		
		if(recv.sidType == NegotiationMessage.SPHERE)
			query = "sphere(" + recv.sourceID+")";
		
		if(recv.messageType == NegotiationMessage.REQUEST)
		{
			// For now, it's all satisfied or none
			// Assume requests came with arguments plugged in,
			// i.e. we don't have to parse and plug in IDs.
			
			// Cycle through all requests
			for(int i=0;i<recv.numEntries;i++)
				query = query + "," + recv.entry[i];
			
			return query;
		}

		if(recv.messageType == NegotiationMessage.POLICY)
		{
			// Cycle through all policies
			for(int i=0;i<recv.numEntries;++)
				query = query + "," + recv.entry[i];
			return query;
		}

		if(recv.messageType == NegotiationMessage.OFFER)
		{
			return query;
		}

		if(recv.messageType == NegotiationMessage.TERMINATE)
		{
			return query;
		}
	}
}

class PolicyManager
{
	public static boolean TERMINATE_NEG;
	public static final int START = 0;
	public static final int INITIATE = 1;
	public static final int SERVICE = 2;
	public static final int EXPECT = 3;
	public static final int PROCESS = 4;
	public static final int STOP = 5;
	
	static int state;
	// Placeholder for some kind of event listener channel
	static DatagramSocket intEventIface;
	static BufferedReader nmesg;
	static Controller controller;

	// Temporary placeholder for getting Policy Manager
	// ready for negotiation; only one client at a time.
	public prepareForNegotiation()
	{
		state = START;
	}

	public subscribeForEvents()
	{
	}

	public listenForEvents()
	{
	}

	public static startNegotiation()
	{
		state = INITIATE;
		NegotiationMessage outMesg = controller.initNegMesg();
	}

	// This is a placeholder for the local sphere wanting
	// to query the policy manager about anything related
	// to policy. Exact arguments, return type TBD later.
	public poseQuery()
	{
	}
	
	public static NegotiationMessage processMessage(NegotiationMessage mesg)
	throws Exception
	{
		/*if(state == START_STATE || nmesg == null)
		{
			TERMINATE_NEG = false;
			nmesg = new BufferedReader(new FileReader("neg_mesg.pl"));
			String kb = "consult('" + knowledgeBase + "')";
			Query q = new Query(kb);
			if(!q.hasSolution())
				return "";
			state++;
		}
		
		String next = nmesg.readLine();
		if(next == null)
		{
			TERMINATE_NEG = true;
			return "";
		}
		next = next.trim();
		if(pol.equals(""))
			return next;
		System.out.println("QUESTION: "+pol);
		Query negq = new Query(pol.trim());
		System.out.println("ANSWER: " + negq.oneSolution().toString());
		return next;*/

		switch(state)
		{
			case START:
				if(mesg instanceof RequestMessage)
				{
					state = SERVICE;
					reply = serviceRequest(mesg);
					return reply;
				}
				else if(mesg instanceof OfferMessage ||
					mesg instanceof PolicyMessage ||
					mesg instanceof ObligationMessage)
				{
					state = PROCESS;
					reply = processReply(mesg);
					return reply;
				}
				break;

			case SERVICE:
				// Do this later; if we actually
				// receive a message asynchronously
				// while servicing a request, then
				// queue up the message.
				break;

			case EXPECT:
				if(mesg instanceof RequestMessage)
				{
					state = SERVICE;
					reply = serviceRequest(mesg);
					return reply;
				}
				else if(mesg instanceof OfferMessage ||
					mesg instanceof PolicyMessage ||
					mesg instanceof ObligationMessage)
				{
					state = PROCESS;
					reply = processReply(mesg);
					return reply;
				}
				break;

			case PROCESS:
				// Do this later; if we actually
				// receive a message asynchronously
				// while servicing a request, then
				// queue up the message.
				break;
			
			case STOP:
				state = START;
				break;

			default:
				break;
		}
	}

	public NegotiationMessage serviceRequest(NegotiationMessage mesg)
	{
		// Add something to preprocess message to extract semantic information like requests and source ID.
		NegotiationMessage reply = controller.serviceRequest(mesg);
		state = EXPECT;
		return reply;
	}

	public NegotiationMessage processReply(NegotiationMessage mesg)
	{
		// Add something to preprocess message to extract semantic information like requests and source ID.
		NegotiationMessage reply;
		
		if(mesg instanceof OfferMessage)
		{
			// Extract info from message
			// Process offer wrt relevant requests
			// and context
			
			reply = controller.processOffer(mesg);
		}
		else if (mesg instanceof PolicyMessage)
		{
			// Extract info from message
			// Process policy in proper
			// context of the negotiation
			
			reply = controller.processPolicy(mesg);
		}
		else if (mesg instanceof ObligationMessage)
		{
			// Extract info from message
			// Process obligation in proper
			// context of the negotiation
			
			reply = controller.processObligation(mesg);
		}
		state = EXPECT;
		return reply;
	}

	public PolicyManager()
	{
		controller = new Controller();
		state = START;
	}
}

class SphereManager
{
	static PolicyManager pm;
	static DatagramSocket sphereManager;
	static InetAddress localAddr;
	
	public static String negRecv()
	throws IOException
	{
		byte buf[]=new byte[100];
		DatagramPacket dp=new DatagramPacket(buf,buf.length);
		sphereManager.receive(dp);
		String mesg = new String(dp.getData());
		return mesg;
	}

	public static void negSend(String mesg, int port)
	throws IOException
	{
		byte buf[]=new byte[100];
		buf = mesg.getBytes();
		sphereManager.send(new DatagramPacket(buf,mesg.length(),localAddr,port));
	}
	
	public static void main(String args[])
	throws Exception
	{
		String spol;
		String rpol = "";
		localAddr = InetAddress.getLocalHost();
		
		pm.prepareForNegotiation();
		
		if((args[0]).equals("1"))
		{
			sphereManager=new DatagramSocket(5555,localAddr);
			while(true)
			{
				rpol = negRecv();
				spol = pm.processPolicy(rpol);
				negSend(spol, 5556);
				if(pm.TERMINATE_NEG)
					break;
			}
		}
		else
		{
			sphereManager=new DatagramSocket(5556,localAddr);
			while(true)
			{
				//startNegotiation();
				//poseQuery();
				if(pm.state == pm.START_STATE)
					rpol = "";
				spol = pm.processPolicy(rpol);
				if(pm.TERMINATE_NEG)
				{
					negSend("", 5555);
					break;
				}
				negSend(spol, 5555);
				rpol = negRecv();
			}
		}
	}
}
