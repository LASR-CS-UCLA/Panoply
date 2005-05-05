/* This file contains the main policy manager class. It implements the
 * front end, interfaces with the Sphere Manager, manages events and runs
 * the basic negotiation protocol state machine. It manages multiple
 * threads, each presumably mapping to a SphereHandle that identifies
 * a unique negotiating partner.
 * 		For now, a dummy SphereManager class is implemented here that
 * contains a 'main' function in order to run and test the code pre-integration.
 * 
 * @author vrama
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */

package panoply.policy;

import java.io.*;
import java.lang.*;
import java.net.*;
import java.util.*;
import jpl.*;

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

	/* This is a placeholder for the local sphere wanting
	 * to query the policy manager about anything related
	 *  to policy. Exact arguments, return type TBD later.
	 */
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
		JPL.setDTMMode(false);
		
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
	    System.out.println("SENDING:"+mesg.getClass()+"\n----------\n" + mesg);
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
