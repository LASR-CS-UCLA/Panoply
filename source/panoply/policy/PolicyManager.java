package panoply.policy;

import java.io.*;
import java.lang.*;
import java.net.*;
import java.util.*;
import jpl.*;

class PolicyEngine
{
	public static String knowledgeBase = "policy.pl"; //Prolog file containing facts and rules

	static String tempQueryResult;

	public boolean addFact(String fact)
	{
		return true;
	}

	public boolean addRule(String rule)
	{
		return true;
	}

	public int queryResult(String knBase, String query)
	{
		Query kbq = new Query("consult('" + knBase + "')");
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
		tempQueryResult = "";
		
		// Failed
		if(qResult.length == 0)
			return(-1);
		
		// Succeeded
		if(qResult.length == 1)
			if(qResult[0].size() == 0)
				return(0);
		
		// Result is set of bindings
		for(int i=0;i<qResult.length;i++)
		{
			Enumeration vars = qresult[i].keys;
			for(int j=0;j<qResult[i].size();j++)
			{
				Object var = vars.nextElement();
				tempQueryResult = tempQueryResult + (String)var + "=" + (String)(qResult[i].get(var));
				if(j < qResult[i].size - 1)
					tempQueryResult = tempQueryResult + ",";
			}
			if(i < qResult.length - 1)
				tempQueryResult = tempQueryResult + ":";
		}
		return qResult.length;
	}

	// Computes all sets of policies that would satisfy the query
	public StringTokenizer computePolicies(String kb, String query)
	{
	}
	
	public StringTokenizer checkConsistency(String kb, String s1, String s2)
	{
		// Check whether or not s1 and s2 are consistent with one another
		// within my local database and policy 'kb'; meant to check whether
		// offers are consistent with requests, if not consistent, return
		// policies that have yet to be satisfied.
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

	/* Simple algorithm:
	   If there is a request, let us just consider the request
	   along with any "permanent" policies and offers displayed
	   by the opposite party and see if they can be satisfied
	   , and if not, find some way to get alternatives, or make
	   requests for something that can satisfy the original
	   request, or just send over the policy that would be
	   violated if the request were granted.
	*/
}

class PolicyManagerState
{
	public static final int START = 0;
	public static final int INITIATE = 1;
	public static final int SERVICE = 2;
	public static final int EXPECT = 3;
	public static final int PROCESS = 4;
	public static final int STOP = 5;
}

class PolicyManager
{
	public static boolean TERMINATE_NEG;
	
	static int state;
	// Placeholder for some kind of event listener channel
	static DatagramSocket intEventIface;
	//static BufferedReader nmesg;
	static Controller controller;

	public subscribeForEvents()
	{
	}

	public listenForEvents()
	{
	}

	public static NegotiationMessage startNegotiation()
	{
		state = INITIATE;
		NegotiationMessage outMesg = controller.initNegMesg();
		return outMesg;
	}

	// This is a placeholder for the local sphere wanting
	// to query the policy manager about anything related
	// to policy. Exact arguments, return type TBD later.
	public poseQuery()
	{
	}
	
	boolean verifyIntegrity(NegotiationMessage mesg)
	{
		return true;
	}
	
	public static NegotiationMessage processMessage(NegotiationMessage mesg)
	throws Exception
	{
		// Check if there's something wrong with the message
		// that makes it's processing impossible or futile
		if(!verifyIntegrity(mesg))
			return NULL;
	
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
				if(mesg.messageType == NegotiationMessageType.REQUEST)
				{
					state = SERVICE;
					reply = serviceRequest(mesg);
					return reply;
				}
				else if(mesg.messageType == NegotiationMessageType.OFFER ||
					mesg.messageType == NegotiationMessageType.POLICY)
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
				if(mesg.messageType == NegotiationMessageType.REQUEST)
				{
					state = SERVICE;
					reply = serviceRequest(mesg);
					return reply;
				}
				else if(mesg.messageType == NegotiationMessageType.OFFER ||
					mesg.messageType == NegotiationMessageType.POLICY)
				{
					state = PROCESS;
					reply = processReply(mesg);
					return reply;
				}
				else if(mesg.messageType == NegotiationMessageType.TERMINATE)
				{
					processFinal(mesg);
					return NULL;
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

	NegotiationMessage serviceRequest(NegotiationMessage mesg)
	{
		// Add something to preprocess message to extract semantic information like requests and source ID.
		NegotiationMessage reply = controller.serviceRequest(mesg);
		state = EXPECT;
		return reply;
	}

	NegotiationMessage processReply(NegotiationMessage mesg)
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

	void processFinal(NegotiationMessage mesg)
	{
	}

	public PolicyManager()
	{
		controller = new Controller();
		state = START;
	}
	
	public start(String arg)
	{
		ServerSocket sphereManager;
		Socket sphereConnection;
		
		if(arg.equals("1"))
		{
			//sphereManager=new DatagramSocket(5555,localAddr);
			sphereManager = new ServerSocket(5555);
			
			while(true)
			{
				/*rpol = negRecv();
				spol = pm.processPolicy(rpol);
				negSend(spol, 5556);
				if(pm.TERMINATE_NEG)
					break;*/
				sphereConnection = sphereManager.accept();
				Connection newChild = new Connection(sphereConnection,pm,false);
			}
		}
		else
		{
			//sphereManager=new DatagramSocket(5556,localAddr);
			sphereManager = new SphereManager(5556);
			sphereConnection = new Socket(InetAddress("131.179.192.156"),5555);

			Negotiation newParent = new Negotiation(sphereConnection,pm,true);
			while(true)
			{
				sphereConnection = sphereManager.accept();
				Negotiation newChild = new Negotiation(sphereConnection,pm,false);
			}
			/*while(true)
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
			}*/
		}
	}
}

class Negotiation extends Thread
{
	Socket conn = null;
	ObjectOutputStream outConn = null;
	ObjectInputStream inConn = null;
	
	public Negotiation(Socket s, boolean initiator)
	{
		conn = s;
		if(initiator)
		{
			outConn = new ObjectOutputStream(conn.getOutputStream());
			inConn = new ObjectInputStream(conn.getInputStream());
		}
		else
		{
			inConn = new ObjectInputStream(conn.getInputStream());
			outConn = new ObjectOutputStream(conn.getOutputStream());
		}
		this.start();
	}
	
	// Temporary placeholder for getting Policy Manager
	// ready for negotiation; only one client at a time.
	public prepareForNegotiation()
	{
		// Start off new thread and make it run the state machine 
		state = START;
	}

	public void negSend(NegotiationMessage mesg)
	throws IOException
	{
		outConn.writeObject(msend);
		outConn.flush();
	}
	
	public NegotiationMessage negRecv()
	throws IOException
	{
		return (NegotiationMessage)inConn.readObject();
	}

	public void run()
	{
		NegotiationMessage msend,mrecv;
		
		prepareForNegotiation();   // P-MAN starts new thread for state machine 
		if(initiator)
		{
			// msend = pm......    (FORM MESSAGE)
			negSend(msend);
		}
		while(true)
		{
			mrecv = negRecv();
			if(mrecv.messageType == NegotiationMessageType.TERMINATE)
				break;
			msend = pMan.processMessage(mrecv);
			negSend(msend);
			if(msend.messageType == NegotiationMessageType.TERMINATE)
				break;
		}
	}
}

class SphereManager
{
	static PolicyManager pm;
	//static DatagramSocket sphereManager;
	//static ServerSocket sphereManager;
	//Socket sphereConnection;
	static InetAddress localAddr;
	
	public static NegotiationMessage negRecv()
	throws IOException
	{
		/*byte buf[]=new byte[100];
		DatagramPacket dp=new DatagramPacket(buf,buf.length);
		sphereManager.receive(dp);
		String mesg = new String(dp.getData());
		return mesg;*/
		return null;
	}

	public static void negSend(String mesg, int port)
	throws IOException
	{
		/*byte buf[]=new byte[100];
		buf = mesg.getBytes();
		sphereManager.send(new DatagramPacket(buf,mesg.length(),localAddr,port));*/
	}

	public static void main(String args[])
	throws Exception
	{
		/*String spol;
		String rpol = "";
		NegotiationMessage rmesg;
		NegotiationMessage smesg;*/
		localAddr = InetAddress.getLocalHost();
	
		pm = new PolicyManager();
		pm.start(args[0]);
		//pm.prepareForNegotiation();
	}
}
