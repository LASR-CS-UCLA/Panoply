/* This file contains the core components of the Policy Manager */

package panoply.policy;

import java.io.*;
import java.lang.*;
import java.net.*;
import java.util.*;
import jpl.*;

class PolicyEngine
{
	public static String knowledgeBase; //Prolog file containing facts and rules

	static Hashtable[] tempQueryResult;

	public void setKB(String filename)
	{
		knowledgeBase = filename;
	}
	
	public String getKB()
	{
		return knowledgeBase;
	}
	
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
		if(!knBase.equals(""))
		{
			Query kbq = new Query("consult('" + knBase + "')");
			if(!kbq.hasSolution())
				return -1;
		}
		
		Query q = new Query(query);
		
		/** TYPES OF QUERY RESULTS:
		 * no: return table size is 0
		 * yes: return table size is 1, entry is empty
		 * one variable solution: single key, multiple entries
		 * multiple variable solutions: multiple keys, multiple entries for each
		 */

		// For now, use goal processing to test each case; later on, write a function to parse query string to extract variables, if any.
		Hashtable[] qResult = q.allSolutions();
		tempQueryResult = qResult;
		
		// Failed
		if(qResult.length == 0)
			return(-1);
		
		// Succeeded
		if(qResult.length == 1)
			if(qResult[0].size() == 0)
				return(0);
		
		// Result is set of bindings
		return qResult.length;
	}

	// Computes all sets of policies that would satisfy the query
	public StringTokenizer[] computePolicies(String kb, String head)
	{
		if(!knBase.equals(""))
		{
			Query kbq = new Query("consult('" + knBase + "')");
			if(!kbq.hasSolution())
				return null;
		}
		
		StringTokenizer clause[];
		String sq = "clause(" + head + ",B)";
		Query q = new Query(query);
		Hashtable[] ht = q.allSolutions();
		clause = new StringTokenizer[ht.length];
		for(int i=0;i<ht.length;i++)
			clause[i] = new StringTokenizer(ht[i].get("B"),",");
		return clause;
	}
	
	public StringTokenizer checkConsistency(String kb, String s1, String s2)
	{
		// Check whether or not s1 and s2 are consistent with one another
		// within my local database and policy 'kb'; meant to check whether
		// offers are consistent with requests, if not consistent, return
		// policies that have yet to be satisfied.
		return null;
	}

	public PolicyEngine()
	{
	}
	
	public PolicyEngine(String kb)
	{
		knowledgeBase = kb;
	}
}

class Controller
{
	PolicyEngine pEngine;
	String reqFile = "requests.pl";
	String localPolicy;
	Hashtable requestsMade;
	int numReqMade;
	Hashtable requestsRecv;
	int numReqRecv;
	int reqCount;

	public Controller()
	{
		pEngine = new PolicyEngine();
		requestsMade = new Hashtable();
		requestsRecv = new Hashtable();
		numReqMade = 0;
		numReqRecv = 0;
		reqCount = 0;
	}
	
	int uniqueReqID(String req)
	{
		reqCount++;
		return reqCount-1;
	}

	// If initiating negotiation, figure out what to send
	// (i.e. requests, queries, etc.); might require parameters
	// like identity of the opposite party to be passed, which
	// will be decided later.
	public NegotiationMessage initNegMesg()
	{
		String req;
		int id;
		int res = pEngine.queryResult(localPolicy,"localSphereID(S)");
		String src = (pEngine.tempQueryResult[0].get("S")).toString();
		res = pEngine.queryResult("","negotiator(P)");
		String dst = (pEngine.tempQueryResult[0].get("P")).toString();
		NegotiationMessage init = new NegotiationMessage(src, dst, NegotiationMessageType.REQUEST);
		init.sidType = IDType.SPHERE;
		res = pEngine.queryResult(reqFile,"request(R,T)");
		if(res < 1)
			return null;
		init.entry = new String[res];
		for(int i=0;i<res;i++)
		{
			req = (pEngine.tempQueryResult[i].get("R")).toString();
			id = uniqueReqID(req);
			init.addEntry(req, id);
			init.setOption((pEngine.tempQueryResult[i].get("T")).toString(), id);
		}
		return init;
	}

	String format(String pred, String name)
	{
		if(pred.equals(""))
			return "true";
		if(pred.indexOf('(') == -1)
			return pred + "(" + name + ")";
		return pred.substring(0,pred.indexOf('(')+1) + name + pred.substring(pred.indexOf('(')+1);
	}
	
	String generateLocalQuery(NegotiationMessage recv, int id)
	{
		String query = "";
		int num = recv.numberOfEntries();
		String ent[] = recv.entries();
		
		if(recv.getSrc() != null)
			if(recv.sidType == IDType.SPHERE)
				query = format("sphere", recv.getSrc());
		
		if(recv.getType() == NegotiationMessageType.REQUEST)
		{
			if(id >= 0)
			{
				String op = recv.getOption(id);
				if(op == null || op.equals("r"))
					query = query + "," + format(ent[id],recv.getSrc());
				return query;
			}
			// Cycle through all requests
			for(int i=0;i<num;i++)
			{
				String op = recv.getOption(i);	// For now, assume return value is a String
				if(op == null || op.equals("r"))
					query = query + "," + format(ent[i],recv.getSrc());
			}
			return query;
		}

		if(recv.getType() == NegotiationMessageType.POLICY)
		{
			// Cycle through all policies
			for(int i=0;i<num;i++)
				query = query + "," + ent[i];
			return query;
		}

		if(recv.getType() == NegotiationMessageType.OFFER)
		{
			return query;
		}

		if(recv.getType() == NegotiationMessageType.TERMINATE)
		{
			return query;
		}
		
		return null;
	}

	public NegotiationMessage serviceRequest(NegotiationMessage req)
	{
		int res = pEngine.queryResult(localPolicy,"localSphereID(S)");
		String src = (pEngine.tempQueryResult[0].get("S")).toString();
		res = pEngine.queryResult("","negotiator(P)");
		String dst = (pEngine.tempQueryResult[0].get("P")).toString();
		NegotiationMessage offer = new NegotiationMessage(src, dst, NegotiationMessageType.OFFER);
		offer.sidType = IDType.SPHERE;

		String query = generateLocalQuery(req,-1);
		res = pEngine.queryResult("",query);
		if(res == -1)
		{
			int[] ids = req.entryIDs();
			for(int i=0;i<req.numberOfEntries();i++)
			{
				query = generateLocalQuery(req,i);
				res = pEngine.queryResult("",query);
				if(res == -1)
				{
					// Some possibilities; make alternative offer, or 
					// send what policy caused conflict (reason why request wasn't satisfied), or
					// send a request for something that will satisfy the policy, or
					// say cannot satisfy.
					
					/* Offer only when it can completely be satisfied or there is alternative
					 * else propose counter request or inform about policy, depending on privacy requirements
					 */ 
					offer.addEntry("false", ids[i]);
				}
				if(res == 0)
					offer.addEntry("true", ids[i]);
			}
			return offer;
		}
		if(res == 0)
			offer.addEntry("true", -1);
		return offer;
	}
	
	public NegotiationMessage processOffer(NegotiationMessage req)
	{
		return new NegotiationMessage(NegotiationMessageType.TERMINATE);
	}
	
	public NegotiationMessage processPolicy(NegotiationMessage req)
	{
		return null;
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
	static final int MAX_QUEUE_LENGTH = 100;	// Number of entities we can simultaneously negotiate with
	static DatagramSocket intEventIface;		// Placeholder for some kind of event listener channel
	//static BufferedReader nmesg;
	static Negotiation connections[];			// Threads handling negotiation with each entity
	static int qlen = 0;
	

	public void subscribeForEvents()
	{
	}

	public void listenForEvents()
	{
	}

	// This is a placeholder for the local sphere wanting
	// to query the policy manager about anything related
	// to policy. Exact arguments, return type TBD later.
	public void poseQuery()
	{
	}
	
	public void reset(Negotiation n)
	{
		n.interrupt();
		n.destroy();
	}
	
	public void resetAll()
	{
		for(int i=0;i<qlen;i++)
		{
			connections[i].interrupt();
			connections[i].destroy();
		}
	}
	
	public PolicyManager()
	{
		qlen = 0;
		connections = new Negotiation[MAX_QUEUE_LENGTH];
	}
	
	public void start(String arg)
	throws Exception
	{
		ServerSocket sphereManager;
		Socket sphereConnection;
		
		if(arg.equals("1"))
		{
			//sphereManager=new DatagramSocket(5555,localAddr);
			System.out.println("Starting POLICY Manager: Listening for events on port 5555");
			sphereManager = new ServerSocket(5555, MAX_QUEUE_LENGTH);
			
			while(true)
			{
				/*rpol = negRecv();
				spol = pm.processPolicy(rpol);
				negSend(spol, 5556);
				if(pm.TERMINATE_NEG)
					break;*/
				sphereConnection = sphereManager.accept();
				connections[qlen++] = new Negotiation(sphereConnection,false);
			}
		}
		else
		{
			//sphereManager=new DatagramSocket(5556,localAddr);
			System.out.println("Starting POLICY Manager: Listening for events on port 5556");
			sphereManager = new ServerSocket(5556, MAX_QUEUE_LENGTH);
			sphereConnection = new Socket(InetAddress.getByName("131.179.192.156"),5555);

			System.out.println("Initiating POLICY Negotiation");
			connections[qlen++] = new Negotiation(sphereConnection,true);
			while(true)
			{
				sphereConnection = sphereManager.accept();
				connections[qlen++] = new Negotiation(sphereConnection,false);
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
	
	public boolean TERMINATE_NEG;
	boolean initiatorFlag;
	
	int state;
	Controller controller;
	
	public Negotiation(Socket s, boolean initiator)
	throws Exception
	{
		controller = new Controller();
		state = PolicyManagerState.START;
		conn = s;
		initiatorFlag = initiator;
		
		if(initiator)
		{
			outConn = new ObjectOutputStream(conn.getOutputStream());
			inConn = new ObjectInputStream(conn.getInputStream());
			controller.localPolicy = "client_policy.pl";
		}
		else
		{
			inConn = new ObjectInputStream(conn.getInputStream());
			outConn = new ObjectOutputStream(conn.getOutputStream());
			controller.localPolicy = "server_policy.pl";
		}
		this.start();
	}
	
	// Temporary placeholder for getting Policy Manager
	// ready for negotiation; only one client at a time.
	public void prepareForNegotiation()
	{
		state = PolicyManagerState.START;
	}

	public NegotiationMessage startNegotiation()
	{
		state = PolicyManagerState.INITIATE;
		NegotiationMessage outMesg = controller.initNegMesg();
		state = PolicyManagerState.EXPECT;
		return outMesg;
	}

	public void negSend(NegotiationMessage mesg)
	throws IOException
	{
		outConn.writeObject(mesg);
		outConn.flush();
	}
	
	public NegotiationMessage negRecv()
	throws IOException, ClassNotFoundException
	{
		return (NegotiationMessage)inConn.readObject();
	}

	public void run()
	{
		NegotiationMessage msend = null;
		NegotiationMessage mrecv = null;
		
		try{
		prepareForNegotiation();
		if(initiatorFlag)
		{
			msend = startNegotiation();
			negSend(msend);
		}
		while(true)
		{
			mrecv = negRecv();
			System.out.println("RECEIVED:\n---------\n" + mrecv);
			msend = processMessage(mrecv);
			if(mrecv.getType() == NegotiationMessageType.TERMINATE)
				break;
			negSend(msend);
			if(msend.getType() == NegotiationMessageType.TERMINATE)
				break;
		}
		System.out.println("Protocol terminated");
		}catch(Exception e) {System.out.println(e.getMessage());}
	}
	
	public NegotiationMessage processMessage(NegotiationMessage mesg)
	throws Exception
	{
		NegotiationMessage reply = null;
		
		// Check if there's something wrong with the message
		// that makes it's processing impossible or futile
		if(!verifyIntegrity(mesg))
			return null;
	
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
			case PolicyManagerState.START:
				if(mesg.getType() == NegotiationMessageType.REQUEST)
				{
					state = PolicyManagerState.SERVICE;
					reply = serviceRequest(mesg);
					return reply;
				}
				else if(mesg.getType() == NegotiationMessageType.OFFER ||
					mesg.getType() == NegotiationMessageType.POLICY)
				{
					state = PolicyManagerState.PROCESS;
					reply = processReply(mesg);
					return reply;
				}
				break;

			case PolicyManagerState.SERVICE:
				// Do this later; if we actually
				// receive a message asynchronously
				// while servicing a request, then
				// queue up the message.
				break;

			case PolicyManagerState.EXPECT:
				if(mesg.getType() == NegotiationMessageType.REQUEST)
				{
					state = PolicyManagerState.SERVICE;
					reply = serviceRequest(mesg);
					return reply;
				}
				else if(mesg.getType() == NegotiationMessageType.OFFER ||
					mesg.getType() == NegotiationMessageType.POLICY)
				{
					state = PolicyManagerState.PROCESS;
					reply = processReply(mesg);
					return reply;
				}
				else if(mesg.getType() == NegotiationMessageType.TERMINATE)
				{
					processFinal(mesg);
					return null;
				}
				break;

			case PolicyManagerState.PROCESS:
				// Do this later; if we actually
				// receive a message asynchronously
				// while servicing a request, then
				// queue up the message.
				break;
			
			case PolicyManagerState.STOP:
				break;

			default:
				break;
		}
		
		return null;
	}

	boolean verifyIntegrity(NegotiationMessage mesg)
	{
		return true;
	}
	
	NegotiationMessage serviceRequest(NegotiationMessage mesg)
	{
		// Add something to preprocess message to extract semantic information like requests and source ID.
		NegotiationMessage reply = controller.serviceRequest(mesg);
		state = PolicyManagerState.EXPECT;
		return reply;
	}

	NegotiationMessage processReply(NegotiationMessage mesg)
	{
		// Add something to preprocess message to extract semantic information like requests and source ID.
		NegotiationMessage reply = null;
		
		if(mesg.getType() == NegotiationMessageType.OFFER)
		{
			// Extract info from message
			// Process offer wrt relevant requests
			// and context
			
			reply = controller.processOffer(mesg);
			System.out.println(reply.getType());
		}
		else if (mesg.getType() == NegotiationMessageType.POLICY)
		{
			// Extract info from message
			// Process policy in proper
			// context of the negotiation
			
			reply = controller.processPolicy(mesg);
		}
		else if (mesg.getType() == NegotiationMessageType.TERMINATE)
		{
			// Extract info from message
			// Process termination
			
			processFinal(mesg);
			reply = null;
		}
		state = PolicyManagerState.EXPECT;
		return reply;
	}

	void processFinal(NegotiationMessage mesg)
	{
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
