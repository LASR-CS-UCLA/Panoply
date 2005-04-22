/* This file contains the core components of the Policy Manager */

package panoply.policy;

import java.io.*;
import java.lang.*;
import java.net.*;
import java.util.*;
import jpl.*;

class QueryResult
{
	static Hashtable[] result;
	int count;
	
	public QueryResult()
	{
	}
	
	public QueryResult(Hashtable[] r, int c)
	{
		result = new Hashtable[r.length];
		for(int i=0;i<result.length;i++)
			result[i] = r[i];
		count = c;
	}
	
	public String toString()
	{
		String s = "";
		for(int i=0;i<count;i++)
		{
			if(s.equals(""))
				s = result[i].toString(); 
			else
				s = s + "\n" + result[i].toString();
		}
		return s;
	}
}

class PolicyEngine
{
	public static String knowledgeBase; //Prolog file containing facts and rules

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

	public QueryResult queryResult(String knBase, String query)
	{
		if(!knBase.equals(""))
		{
			Query kbq = new Query("consult('" + knBase + "')");
			if(!kbq.hasSolution())
				return new QueryResult(null,-1);
		}
		
		Query q = new Query(query);
		
		/** TYPES OF QUERY RESULTS:
		 * no: return table size is 0
		 * yes: return table size is 1, entry is empty
		 * one variable solution: single key, multiple entries
		 * multiple variable solutions: multiple keys, multiple entries for each
		 */

		// For now, use goal processing to test each case;
		// later on, write a function to parse query string to extract variables, if any.
		Hashtable[] qResult = q.allSolutions();
		
		// Failed
		if(qResult.length == 0)
			return new QueryResult(qResult, -1);
		
		// Succeeded
		if(qResult.length == 1)
			if(qResult[0].size() == 0)
				return new QueryResult(qResult, 0);
		
		// Result is set of bindings
		return new QueryResult(qResult, qResult.length);
	}

	/* Computes all sets of policies that would satisfy the query.
	 * Queries the database with 'head' of each clause
	 * and returns Vectors of 'body' of each,
	 * assuming that each 'body' is a pure CNF term.
	 */
	public Vector computePolicies(String kb, String head)
	{
		if(!kb.equals(""))
		{
			Query kbq = new Query("consult('" + kb + "')");
			if(!kbq.hasSolution())
				return null;
		}
		
		Vector clause;
		String sq = "clause(" + head + ",B)";
		Query q = new Query(head);
		Hashtable[] ht = q.allSolutions();
		clause = new Vector(0,1);
		Vector temp;
		// Implicit assumption that tail is CNF of ground terms; modify this later
		for(int i=0;i<ht.length;i++)
		{
			Object o = ht[i].get("B");
			if(o.getClass() != (new Compound("",new Term[1])).getClass())
				continue;
			temp = getTokens((Compound)o);
			clause.addElement(temp.clone());
		}
		return clause;
	}
	
	/* Checks to see if certain variables are present in a String
	 * Check for only those variables (keys) of 'uni' that appear in 'soln' too.
	 */
	public boolean containsVars(String pred, Hashtable uni, Hashtable soln)
	{
		String sq = "term_variables("+pred+",L)";
		QueryResult qr = queryResult("",sq);
		if(qr.count <= 0)
			return false;
		Enumeration e = uni.keys();
		for(int i=0;i<uni.size();i++)
		{
			String skey = (e.nextElement()).toString();
			if(!soln.containsKey(skey))
				continue;
			String sval = (soln.get(skey)).toString();
			if(qr.result[0].containsKey(sval))
				return true;
		}
		return false;
	}
	
	public String unify(String pred, Hashtable uni, Hashtable soln)
	{
		if(soln == null)	// No need to unify 'uni' and 'soln'
		{
			Enumeration e = uni.keys();
			String uniquer = "Unipred=" + pred; 
			for(int i=0;i<uni.size();i++)
			{
				String skey = (e.nextElement()).toString();
				String sval = (uni.get(skey)).toString();
				uniquer = uniquer + "," + skey + "=" + sval;
			}
			QueryResult qr = queryResult("",uniquer);
			if(qr.count <= 0)
				return null;
			return (qr.result[0].get("Unipred")).toString();
		}
		else
		{
			Enumeration e = uni.keys();
			String uniquer = "Unipred=" + pred; 
			for(int i=0;i<uni.size();i++)
			{
				String skey = (e.nextElement()).toString();
				String sval = "";
				if(soln.containsKey(skey))
				{
					sval = (soln.get(skey)).toString();
					uniquer = uniquer + "," + sval + "=" + (uni.get(skey)).toString();
				}
				else
				{
					sval = (uni.get(skey)).toString();
					uniquer = uniquer + "," + skey + "=" + sval;
				}
			}
			QueryResult qr = queryResult("",uniquer);
			if(qr.count <= 0)
				return null;
			return (qr.result[0].get("Unipred")).toString();
		}
	}
	
	public String unifyReverse(String pred, Hashtable uni, Hashtable soln)
	{
		return null;
	}
	
	/* Separate components of a Compound Term.
	 * Assume for now that all operators are AND (or ,).
	 * Later on I will add support for mized AND-OR (both , and ;).
	 * 
	 * Here every compound must be of the form AND(X,Y), so get individual tokens recursively.
	 */
	private Vector getTokens(Compound c)
	{
		Vector v = new Vector(0,1);
		Term t[] = new Term[1];
		int ar = c.arity();
		String q = "functor(" + c.toString() + ",Functor,Arity)"; 
		QueryResult qr = queryResult("",q);
		String functor = (qr.result[0].get("Functor")).toString();
		if(functor.equals("','"))
		{
			Vector v1;
			for(int i=0;i<c.arity();i++)
			{
				v1 = (Vector)((getTokens((Compound)(c.arg(i+1)))).clone());
				v.addAll(v1);
			}
		}
		else
			v.addElement(c);
		return v;
	}
	
	public Vector getValidOptions(String kb, String head, Hashtable unifier)
	{
		// unifier key is always a variable, and data is always a logical constant
		if(!kb.equals(""))
		{
			Query kbq = new Query("consult('" + kb + "')");
			if(!kbq.hasSolution())
				return null;
		}
		
		Vector clause;
		Vector temp;
		String sq = "clause(" + head + ",B)";
		Query q = new Query(sq);
		Hashtable[] ht = q.allSolutions();
		clause = new Vector(0,1);
		// Implicit assumption that tail is CNF of ground terms; modify this later
		for(int i=0;i<ht.length;i++)
		{
			Vector v = null;
			Object o = ht[i].get("B");
			if(o.getClass() != (new Compound("",new Term[1])).getClass())
				continue;
			temp = getTokens((Compound)o);
			String altPred = "";
			for(int j=0;j<temp.size();j++)
			{
				String pred = (temp.elementAt(j)).toString();
				boolean vars = containsVars(pred,unifier,ht[i]);
				if(!vars)
				{
					if(altPred.equals(""))
						altPred = pred;
					else
						altPred = altPred + "," + pred;
				}
			}
			QueryResult qr = queryResult("",altPred);
			if(qr.count >= 0)
				continue;
			for(int j=0;j<qr.count;j++)
			{
				String pred = (temp.elementAt(j)).toString();
				boolean vars = containsVars(pred,unifier,ht[i]);
				if(vars)
				{
					String uPred = unify(pred,qr.result[j],null);
					if(v != null)
					{
						v = new Vector(0,1);
						v.addElement(uPred);
					}
					else
						v.addElement(uPred);
				}
			}
			if(v != null)
			{
				for(int j=0;j<v.size();j++)
					System.out.println("Element " + j + ": " + (v.elementAt(j)).toString());
				clause.addElement(v);
			}
		}
		return clause;
	}
	
	public Vector unsatisfiedPolicies(String kb, String head, Hashtable unifier)
	{
		// unifier key is always a variable, and data is always a logical constant
		if(!kb.equals(""))
		{
			Query kbq = new Query("consult('" + kb + "')");
			if(!kbq.hasSolution())
				return null;
		}
		
		Vector clause;
		Vector temp;
		String sq = "clause(" + head + ",B)";
		Query q = new Query(sq);
		Hashtable[] ht = q.allSolutions();
		clause = new Vector(0,1);
		// Implicit assumption that tail is CNF of ground terms; modify this later
		for(int i=0;i<ht.length;i++)
		{
			Vector v = null;
			Object o = ht[i].get("B");
			if(o.getClass() != (new Compound("",new Term[1])).getClass())
				continue;
			temp = getTokens((Compound)o);
			for(int j=0;j<temp.size();j++)
			{
				String pred = (temp.elementAt(j)).toString();
				String upred = pred;
				boolean vars = containsVars(pred,unifier,ht[i]);
				if(vars)
					upred = unify(pred,unifier,ht[i]);
				else
					continue;
				// Need to unify all the remaining variables in pred with valid constants
				// so that we can send back some proper request.
				QueryResult qr = queryResult("",upred);
				if(qr.count >= 0)
					continue;
				//String predUr = unifyReverse(pred,unifier);	// Figure out if we want to do this
				if(v == null)
				{
					v = new Vector(0,1);
					v.addElement(upred);
				}
				else
					v.addElement(upred);			
			}
			if(v != null)
			{
				for(int j=0;j<v.size();j++)
					System.out.println("Element " + j + ": " + (v.elementAt(j)).toString());
				clause.addElement(v);
			}
		}
		return clause;
	}
	
	public boolean requestable(String s, String id)
	{
		String query = "requestable(" + s + ")";
		QueryResult qr = queryResult("",query);
		if(qr.count >= 0)
			// Check if query can be sent to sphere 'id'
			return true;
		else
			return false;
	}
	
	public boolean checkConsistency(String kb, String s1, String s2)
	{
		// Check whether or not s1 and s2 are consistent with one another
		// within my local database and policy 'kb'; meant to check whether
		// offers are consistent with requests, if not consistent, return
		// policies that have yet to be satisfied.
		return true;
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
	Hashtable reqMadeStatus;
	Hashtable requestsRecv;
	Hashtable reqRecvStatus;
	static int reqCount;
	static final int MADE = 0;
	static final int RECV = 1;

	public Controller()
	{
		pEngine = new PolicyEngine();
		requestsMade = new Hashtable();
		requestsRecv = new Hashtable();
		reqMadeStatus = new Hashtable();
		reqRecvStatus = new Hashtable();
		reqCount = 0;
	}
	
	void queueRequest(String val, int key, int flag)
	{
		if(flag == MADE)
		{
			if(requestsMade == null)
				requestsMade = new Hashtable();
			requestsMade.put(java.lang.Integer.toString(key),val);
		}
		else
		{
			if(requestsRecv == null)
				requestsRecv = new Hashtable();
			requestsRecv.put(java.lang.Integer.toString(key),val);
		}
	}
	
	String getStoredRequest(int key, int flag)
	{
		if(flag == MADE)
		{
			if(requestsMade == null)
				return "";
			return (requestsMade.get(java.lang.Integer.toString(key))).toString();
		}
		else
		{
			if(requestsRecv == null)
				return "";
			return (requestsRecv.get(java.lang.Integer.toString(key))).toString();
		}
	}
	
	Object getReqStatus(int key, int flag)
	{
		if(flag == MADE)
		{
			if(reqMadeStatus == null)
				return "";
			return reqMadeStatus.get(java.lang.Integer.toString(key));
		}
		else
		{
			if(reqRecvStatus == null)
				return "";
			return reqRecvStatus.get(java.lang.Integer.toString(key));
		}
	}
	
	boolean setReqStatus(int key, Object val, int flag)
	{
		if(flag == MADE)
		{
			if(reqMadeStatus == null)
				return false;
			if(reqMadeStatus.get(key) != null)
				reqMadeStatus.remove(key);
			reqMadeStatus.put(key,val);
			return true;
		}
		else
		{
			if(reqRecvStatus == null)
				return false;
			if(reqRecvStatus.get(key) != null)
				reqRecvStatus.remove(key);
			reqRecvStatus.put(key,val);
			return true;
		}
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
		QueryResult res = pEngine.queryResult(localPolicy,"localSphereID(S)");
		String src = "";
		String dst = "";
		if(res.count == 1)
			src = (res.result[0].get("S")).toString();
		res = pEngine.queryResult("","negotiator(P)");
		if(res.count == 1)
			dst = (res.result[0].get("P")).toString();
		NegotiationMessage init = new NegotiationMessage(src, dst, NegotiationMessageType.REQUEST);
		init.sidType = IDType.SPHERE;
		res = pEngine.queryResult(reqFile,"request(R,T)");
		if(res.count < 1)
			return null;
		init.entry = new String[res.count];
		for(int i=0;i<res.count;i++)
		{
			req = (res.result[i].get("R")).toString();
			id = uniqueReqID(req);
			init.addEntry(req, id);
			init.setOption((res.result[i].get("T")).toString(), id);
			queueRequest(req,id,MADE);
			setReqStatus(id,"",MADE);
		}
		return init;
	}

	public String action(String s)
	{
		if(s.startsWith("action"))
			return s.substring(7,s.length()-2);
		return null;
	}
	
	public String possession(String s)
	{
		if(s.startsWith("possess"))
			return s.substring(8,s.length()-2);
		return null;
	}
	
	String format(String pred, String name)
	{
		if(pred.equals(""))
			return "true";
		// Convention is that 'sphere ID' will always be the first argument in a predicate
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
				{
					//query = query + "," + format(ent[id],recv.getSrc());
					String s = "";
					if((s = action(ent[id])) != null)
						query = query + "," + format("action(" + s + ")",recv.getSrc());
					else if((s = possession(ent[id])) != null)
						query = query + ",possess(" + s + "), " + format("access(" + s + ")",recv.getSrc());
					else
						query = query + "," + format(ent[id],recv.getSrc());
				}
				else if(op.equals("q"))
					query = query + ent[id];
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

	private boolean privacyReq()	// For now, just a hack and a placeholder for real logic
	{
		return true;
	}
	
	private boolean preferable(Vector v1, Vector v2)
	{
		if(v1.size() == 0)
			return false;
		if(v2.size() == 0)
			return true;
		return false;
	}
	
	/* This function takes a policy that must be satisfied,
	 * and generates a set of requests that can be communicated to
	 * the negotiating entity in a NegotiationMessage.
	 */
	public Vector generateRequests(String pol, Hashtable unif, String destID)
	{
		Vector v,res=null,newres;
		newres = new Vector(0,1);
		/* Get the valid options. Then check which of them are public items
		 * that can be globally understood; select a set of items that are 
		 * functionally complete in terms of satisfying the request. 
		 */
		v = pEngine.getValidOptions(localPolicy,pol,unif);
		for(int j=0;j<v.size();j++)
		{
			Vector arg = (Vector)(v.elementAt(j));
			for(int k=0;k<arg.size();k++)
			{
				String s = (arg.elementAt(k)).toString();
				if(pEngine.requestable(s,destID))
					newres.addElement(s);
			}
			if(preferable(newres,res))
				res = (Vector)(newres.clone());
		}
		return res;
	}
	
	/* This function takes a set of policies that are unsatisfied,
	 * and generates policy rules that could be communicated to the
	 * negotiating entity.
	 */
	public Vector generatePolicies()
	{
		return null;
	}
	
	/* This function takes a set of alternative offers if requests
	 * cannot be completely satisfied; input to the function is a
	 * set of requests unsatisfied and the policies that prevent them
	 * from being satisfied.
	 */
	public Vector generateOffers()
	{
		return null;
	}
	
	public String makeQuery(String sr)
	{
		String s = "";
		if((s = action(sr)) != null)
			return format("action(" + s + ")","S");
		else if((s = possession(sr)) != null)
			return format("access(" + s + ")","S");
		else
			return format(sr,"S");
	}
	
	public NegotiationMessage serviceRequest(NegotiationMessage req)
	{
		QueryResult res = pEngine.queryResult(localPolicy,"localSphereID(S)");
		String src = "";
		String dst = "";
		if(res.count == 1)
			src = (res.result[0].get("S")).toString();
		res = pEngine.queryResult("","negotiator(P)");
		if(res.count == 1)
			dst = (res.result[0].get("P")).toString();
		NegotiationMessage reply = new NegotiationMessage(src, dst, NegotiationMessageType.OFFER);
		reply.sidType = IDType.SPHERE;

		String query = generateLocalQuery(req,-1);
		res = pEngine.queryResult("",query);
		if(res.count == -1)
		{
			int[] ids = req.entryIDs();
			String rqent[] = req.entries();
			for(int i=0;i<req.numberOfEntries();i++)
			{
				queueRequest((req.entries())[i],ids[i],RECV);
				setReqStatus(ids[i],"",RECV);
			}
			Hashtable ht = new Hashtable();
			ht.put("S", req.getSrc());
			for(int i=0;i<req.numberOfEntries();i++)
			{
				query = generateLocalQuery(req,i);
				res = pEngine.queryResult("",query);
				if(res.count == -1)
				{
					/* Some possibilities; make alternative offer, or
					 * send what policy caused conflict (reason why request wasn't satisfied), or
					 * send a request for something that will satisfy the policy, or
					 * say cannot satisfy.
					 *   OR
					 * Offer only when it can completely be satisfied or there is alternative
					 * else propose counter request or inform about policy, depending on privacy requirements
					 */
					String reqStr = makeQuery(rqent[i]);
					Vector st = new Vector(0,1);
					if(!privacyReq())
					{	// Send policy
						reply.setType(NegotiationMessageType.POLICY);
						st = pEngine.computePolicies(localPolicy, reqStr);
						// Convert 'st' to somethign ready to put in message and send
					}
					else
					{	// Send counter request
						reply.setType(NegotiationMessageType.REQUEST);
						String pre = "";
						if((pre = possession(rqent[i])) != null)
						{
							String poss = "possess("+pre+")";
							QueryResult preq = pEngine.queryResult("",poss);
							if(preq.count < 0)
								setReqStatus(ids[i],"false",RECV);
							else if(preq.count == 0)
								st = generateRequests(reqStr, ht, dst);
								//st = pEngine.unsatisfiedPolicies(localPolicy, reqStr, ht);
						}
					}
					if(st.size() == 0)
					{
						setReqStatus(ids[i],"false",RECV);
						continue;
					}
					for(int j=0;j<st.size();j++)
					{
						String rmade = (st.elementAt(j)).toString();
						reply.addEntry(rmade, ids[i]);
						int rnum = uniqueReqID(rmade);
						queueRequest(rmade,rnum,MADE);
						setReqStatus(rnum,"",MADE);
					}
				}
				if(res.count >= 0)
				{	// Can always queue these up since there is going to be at least one unsatisfiable request
					if(res.count == 0)
						setReqStatus(ids[i],"true",RECV);
					else
						setReqStatus(ids[i],res.result,RECV);
				}
			}
			System.out.println("Going to send: " + reply);
			if(reply.numberOfEntries() == 0)
			{
				reply.setType(NegotiationMessageType.OFFER);
				Enumeration keys = requestsRecv.keys();
				Vector markedForRemoval = new Vector(0,1);
				for(int i=0;i<requestsRecv.size();i++)
				{
					String ind = (keys.nextElement()).toString();
					if(!((getReqStatus(java.lang.Integer.parseInt(ind),RECV)).equals("")))
					{
						reply.addEntry(getStoredRequest(java.lang.Integer.parseInt(ind),RECV),java.lang.Integer.parseInt(ind));
						markedForRemoval.add(ind);
					}
				}
				for(int i=0;i<markedForRemoval.size();i++)
				{
					requestsRecv.remove(markedForRemoval.elementAt(i));
					reqRecvStatus.remove(markedForRemoval.elementAt(i));
				}
			}
			return reply;
		}
		if(res.count >= 0)
		{
			for(int i=0;i<req.numberOfEntries();i++)
				if(req.getOption(i) == null || (req.getOption(i)).equals("r"))
					reply.addEntry("true", (req.entryIDs())[i]);
				else if((req.getOption(i)).equals("q"))
				{
					QueryResult qr = pEngine.queryResult("",(req.entries())[i]);
					// Instead of the following line, unify the result with the query and add as offer
					reply.addEntry(qr.result,(req.entryIDs())[i]);
				}
				else
					reply.addEntry("",(req.entryIDs())[i]);
		}
		return reply;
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
