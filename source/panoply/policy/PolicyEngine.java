/* This file contains the PolicyEngine class that implements functions
 * and mechanisms for the back end, i.e. the actual policy database.
 * The Java to SWI-Prolog API is used to write these functions. The
 * higher layers of the Policy Manager interact with the database and
 * manage system policy through this class.
 * 
 * @author vrama
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */

package panoply.policy;

import java.util.*;
import panoply.utils.StringUtils;
import jpl.*;

class PolicyEngine
{
    // Investigate whether the following need to be static.
	static String knowledgeBase = ""; //Prolog file containing facts and rules
    public static final String DELIM = ";";
	QueryResult tempQueryResult;
    String negThreadName;
    

	public void setKB(String filename)
	{
		knowledgeBase = filename;
	}
	
	public String getKB()
	{
		return knowledgeBase;
	}
	
	// Substitute occurrences of Hashtable keys in predicate arg with Hashtable values
	String subst(String arg, Hashtable map)
	{
	    String pred = arg.substring(0,arg.indexOf('(')+1);
	    String args = arg.substring(arg.indexOf('(')+1,arg.length()-1);
	    StringTokenizer argt = new StringTokenizer(args,",");
	    String next;
	    while(argt.hasMoreTokens())
	    {
	        next = argt.nextToken();
	        if(map.containsKey(next))
	            pred = pred + map.get(next);
	        else
	            pred = pred + next;
	        if(argt.hasMoreTokens())
	            pred = pred + ",";
	    }
	    pred = pred + ")";
	    return pred;
	}

    /* Adds a predicate definition to the database; some predicates might
     * be defined statically, so we first have to delete all those and re-assert them,
     * this time as dynamic predicates. This is the penalty we have to pay for being
     * able to 'consult' policy database files.
     */
	public boolean addStatement(String fact)
	{
        // Test if 'fact' is already present
        QueryResult pres = queryResult("","clause(" + fact + ",P,Ref),clause_property(Ref, fact)");
        if(pres.count >= 0)
            return true;
	    String qfa = "predicate_property((" + fact + "),dynamic)";
	    QueryResult qfar = queryResult("",qfa);
	    if(qfar.count < 0)
	    {
	        qfa = "functor(" + fact + ",F,A)";
	        qfar = queryResult("",qfa);
	        if(qfar.count != 1)
	            return false;
	        String func = ((qfar.result[0]).get("F")).toString();
	        String arity = ((qfar.result[0]).get("A")).toString();
	        String qfa1 = "clause(";
	        int ar = java.lang.Integer.parseInt(arity);
	        qfa = func;
	        if(ar > 0)
	            qfa = qfa + "(";
	        for(int i=0;i<ar;i++)
	        {
	            qfa = qfa + "Arg" + i;
	            if(i < ar-1)
	                qfa = qfa + ",";
	            else
	                qfa = qfa + ")";
	        }
	        qfa1 = qfa1 + qfa + ",B)";
	        qfar = queryResult("",qfa1);
	        if(qfar.count > 0)
	        {
	            QueryResult abol = queryResult("", "abolish((" + func + "),(" + arity + "))");
		        for(int i=0;i<qfar.count;i++)
		        {
		            String body = ((qfar.result[i]).get("B")).toString();
		            String head = subst(qfa,(qfar.result[i]));
		            if(body.equals("true"))
		                abol = queryResult("", "assert((" + head + "))");
		            else
		                abol = queryResult("", "assert((" + head + ") :- (" + body + "))");
		        }
	        }
		    qfa = "assert((" + fact + "))";
		    QueryResult qd = queryResult("",qfa);
            if(qd.count < 0)
		        return false;
		    else
		        return true;
	    }
	    qfa = "assert((" + fact + "))";
	    QueryResult qd = queryResult("",qfa);
	    if(qd.count < 0)
	        return false;
		return true;
	}

    /* To be used only when 'fact' is a single predicate definition, 
     * because we are first going to delete all existing definitions of fact
     * and add this definition. For example, 'localSphereID' or 'negotiator',
     * which can have only one assertion in the database.
     */
    public boolean replaceStatement(String fact)
    {
        String qfa = "functor(" + fact + ",F,A)";
        QueryResult qfar = queryResult("",qfa);
        if(qfar.count != 1)
            return false;
        String func = ((qfar.result[0]).get("F")).toString();
        String arity = ((qfar.result[0]).get("A")).toString();
        queryResult("", "abolish((" + func + "),(" + arity + "))");
        qfa = "assert((" + fact + "))";
        QueryResult qd = queryResult("",qfa);
        if(qd.count < 0)
            return false;
        return true;
    }

    /* Remove an assertion of 'fact'. If there are other assertions of the same predicate,
     * we reassert them if they are static and have to be abolished.
     */
    public boolean removeStatement(String fact)
    {
        // If 'fact' is not present, return without doing anything
        QueryResult pres = queryResult("","clause(" + fact + ",P,Ref),clause_property(Ref, fact)");
        if(pres.count < 0)
            return true;
        String qfa = "predicate_property((" + fact + "),dynamic)";
        QueryResult qfar = queryResult("",qfa);
        if(qfar.count < 0)
        {
            qfa = "functor(" + fact + ",F,A)";
            qfar = queryResult("",qfa);
            if(qfar.count != 1)
                return false;
            String func = ((qfar.result[0]).get("F")).toString();
            String arity = ((qfar.result[0]).get("A")).toString();
            String qfa1 = "clause(";
            int ar = java.lang.Integer.parseInt(arity);
            qfa = func;
            if(ar > 0)
                qfa = qfa + "(";
            for(int i=0;i<ar;i++)
            {
                qfa = qfa + "Arg" + i;
                if(i < ar-1)
                    qfa = qfa + ",";
                else
                    qfa = qfa + ")";
            }
            qfa1 = qfa1 + qfa + ",B)";
            qfar = queryResult("",qfa1);
            if(qfar.count > 0)
            {
                QueryResult abol = queryResult("", "abolish((" + func + "),(" + arity + "))");
                for(int i=0;i<qfar.count;i++)
                {
                    String body = ((qfar.result[i]).get("B")).toString();
                    String head = subst(qfa,(qfar.result[i]));
                    if(body.equals("true"))
                        abol = queryResult("", "assert((" + head + "))");
                    else
                        abol = queryResult("", "assert((" + head + ") :- (" + body + "))");
                }
            }
            qfa = "retract((" + fact + "))";
            QueryResult qd = queryResult("",qfa);
            if(qd.count < 0)
                return false;
            else
                return true;
        }
        qfa = "retract((" + fact + "))";
        QueryResult qd = queryResult("",qfa);
        if(qd.count < 0)
            return false;
        return true;
    }

    private boolean builtInPredicate(String pred)
    {
        if(
           pred.equals("','") ||
           pred.equals("=") ||
           pred.equals(">") ||
           pred.equals("<") ||
           pred.equals("=<") ||
           pred.equals(">=") ||
           pred.equals("=\\=") ||   // Note: Escape character used here. Might not work as desired. Use 'not' instead
           pred.equals("=:=") ||
           pred.equals("is") ||
           pred.equals("not") ||
           pred.equals("clause") ||
           pred.equals("functor") ||
           pred.equals("predicate_property") ||
           pred.equals("term_variables") ||
           pred.equals("abolish") ||
           pred.equals("assert") ||
           pred.equals("retract") ||
           pred.equals("Unipred") ||
           pred.equals("unify_with_occurs_check") ||
           pred.equals("true") ||
           pred.equals("false") ||
           pred.equals("arg") ||
           pred.equals("jpl_new") ||
           pred.equals("jpl_call")
           )
            return true;
        else
            return false;
    }
    
	public QueryResult queryResult(String knBase, String query)
	{
		if(!(knBase.equals("") || knBase.equals(getKB())))
		{
			Query kbq = new Query("consult('" + knBase + "')");
            boolean hasSoln = kbq.hasSolution();
            kbq.close();
			if(!hasSoln)
				return new QueryResult(null,-1);
            /* The first file we set as KB must remain the KB. This is essentially a hack to
             * let 'localPolicy' remain as KB and guard against other consulted files such
             * as 'reqFile' becoming the KB.
             */
            if((getKB()).equals(""))
                setKB(knBase);
		}
		/*if((getKB()).equals(""))
		    return new QueryResult(null,-1);*/
        
        // Query is empty because this funtion was called only for the purpose of 'consult'ing a database.
        // Return true for an empty query.
        if(query.equals(""))
            return new QueryResult(null,0);
        
        // First check if the clause that is being queried for exists (or is defined)
        Query funct = new Query("functor((" + query + "),Functor,Arity)");
        String functor = (funct.oneSolution().get("Functor")).toString();   // There'll always be exactly one solution
        funct.close();
        /*if(!functor.equals("','") && !functor.equals("=") && !functor.equals("clause") && !functor.equals("functor")
                && !functor.equals("predicate_property") && !functor.equals("term_variables")
                && !functor.equals("abolish") && !functor.equals("assert") && !functor.equals("retract")
                && !functor.equals("Unipred") && !functor.equals("unify_with_occurs_check")
                && !functor.equals("true") && !functor.equals("false") && !functor.equals("arg"))*/
        if(!builtInPredicate(functor))
        {
            Query check = new Query("clause((" + query + "),Body)");
            Hashtable[] checkSol = check.allSolutions();
            check.close();
            if(checkSol.length == 0)
                return new QueryResult(checkSol, -1);
        }
        
        // Check if functor is a compound (conjunct) term; If yes, check each conjunct.
        if(functor.equals("','"))
        {
            Compound com = (Compound)(Util.textToTerm(query));
            Vector tok = getTokens(com);
            for(int i=0;i<tok.size();i++)
            {
                String term = (tok.elementAt(i)).toString();
                Query fterm = new Query("functor((" + term + "),Functor,Arity)");
                String fname = (fterm.oneSolution().get("Functor")).toString();   // There'll always be exactly one solution
                fterm.close();
                /*if(!fname.equals("=") && !fname.equals("clause") && !fname.equals("functor")
                        && !fname.equals("predicate_property") && !fname.equals("term_variables")
                        && !fname.equals("abolish") && !fname.equals("assert") && !fname.equals("retract")
                        && !fname.equals("Unipred") && !fname.equals("unify_with_occurs_check")
                        && !functor.equals("true") && !functor.equals("false") && !functor.equals("arg"))*/
                if(!builtInPredicate(fname))
                {
                    Query check = new Query("clause((" + term + "),Body)");
                    Hashtable[] checkSol = check.allSolutions();
                    check.close();
                    if(checkSol.length == 0)
                        return new QueryResult(checkSol, -1);
                }
            }
        }
        
        // Error catching: especially when a conjunct clause is queried, one or more of whose components may
        // be an undefined predicate
        query = "catch((" + query + "),ErrorTrap,fail)";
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
        q.close();
		
		// Failed
		if(qResult.length == 0)
		{
		    tempQueryResult = new QueryResult(qResult, -1);
			return new QueryResult(qResult, -1);
		}
		
		// Succeeded
        for(int i=0;i<qResult.length;i++)       // Remove the error trapping variable
            qResult[i].remove("ErrorTrap");
		
        //if(qResult.length == 1)
		if(qResult[0].size() == 0)
		{
		    tempQueryResult = new QueryResult(qResult, 0);
			return new QueryResult(qResult, 0);
		}
		
		// Result is set of bindings
	    tempQueryResult = new QueryResult(qResult, qResult.length);
		return new QueryResult(qResult, qResult.length);
	}

	/* Computes all sets of policies that would satisfy the query.
	 * Queries the database with 'head' of each clause
	 * and returns Vectors of 'body' of each,
	 * assuming that each 'body' is a pure CNF term.
	 */
	public Vector computePolicies(String kb, String head)
	{
		if(!kb.equals("") && !kb.equals(getKB()))
		{
			Query kbq = new Query("consult('" + kb + "')");
            boolean hasSoln = kbq.hasSolution();
            kbq.close();
			if(!hasSoln)
				return null;
			setKB(kb);
		}
		
		Vector clause;
		String sq = "clause((" + head + "),B)";
		/*Query q = new Query(sq);
		Hashtable[] ht = q.allSolutions();*/
        Hashtable ht[] = (queryResult("",sq)).result;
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
		String sq = "term_variables(("+pred+"),List)";
		QueryResult qr = queryResult("",sq);
		if(qr.count <= 0)
			return false;
		Enumeration e = uni.keys();
		for(int i=0;i<uni.size();i++)
		{
			String skey = (e.nextElement()).toString();
			if(soln == null)
			{
				if(qr.result[0].containsKey(skey))
					return true;
			}
			else
			{
				if(!soln.containsKey(skey))
					continue;
				String sval = (soln.get(skey)).toString();
				if(qr.result[0].containsKey(sval))
					return true;
			}
		}
		return false;
	}
	
	public String unify(String pred, Hashtable uni, Hashtable soln)
	{
		if(soln == null)	// No need to unify 'uni' and 'soln'
		{
			Enumeration e = uni.keys();
			String uniquer = "Unipred=(" + pred + ")";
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
            String uniquer = "Unipred=(" + pred + ")";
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
	protected Vector getTokens(Compound c)
	{
		Vector v = new Vector(0,1);
		Term t[] = new Term[1];
		int ar = c.arity();
		String q = "functor((" + c.toString() + "),Functor,Arity)"; 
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

	String removeWhiteSpaces(String s)
	{
	    // Check only for spaces and tabs.
	    String ret = "";
	    char c[] = new char[1];
	    for(int i=0;i<s.length();i++)
	    {
	        c[0] = s.charAt(i);
	        if(c[0] != ' ' && c[0] != '\t')
	            ret = ret + new String(c);
	    }
	    return ret;
	}
	
	// Replace variable 'ns' with variable 'os'. Assume no white spaces.
	synchronized String replaceVar(String pred, String os, String ns)
	{
	    String ret = new String(pred);
	    if(ret.equals(ns))
	        return os;
        // Consider all cases where variables might appear based on string structure
        ret = StringUtils.replace(ret, "("+ns+")","("+os+")");
        ret = StringUtils.replace(ret, "("+ns+",","("+os+",");
        ret = StringUtils.replace(ret, ","+ns+")",","+os+")");
        ret = StringUtils.replace(ret, ","+ns+",",","+os+",");
        if(ret.startsWith(ns+","))
            ret = os + "," + ret.substring(ns.length()+1,ret.length());
        if(ret.endsWith(","+ns))
            ret = ret.substring(0,ret.length()-ns.length()-1) + "," + os;
        return ret;
	}
	
	String replaceVars(String pred, Hashtable map, Vector ve)
	{
	    String npred = removeWhiteSpaces(pred);
	    Enumeration e = map.keys();
	    while(e.hasMoreElements())
	    {
	        String k = (e.nextElement()).toString();
	        String v = (map.get(k)).toString();
	        if(ve.contains(k))
	            npred = replaceVar(npred,k,v);
	    }
	    return npred;
	}
	
	/* Examines the policy for satisfaction of a request (specified as a predicate
	 * with request as the clause head), figures out which clauses in the body are
	 * yet to be satisfied, and if appropriate, adds them to a list that can be sent
	 * as a response to the request. This function stops at one level of examination.
	 */
	public Vector getValidOptions(String kb, String head, Hashtable unifier)
	{
		// unifier key is always a variable, and data is always a logical constant
		if(!kb.equals("") && !kb.equals(getKB()))
		{
			Query kbq = new Query("consult('" + kb + "')");
            boolean hasSoln = kbq.hasSolution();
            kbq.close();
			if(!hasSoln)
				return null;
			setKB(kb);
		}
		
		Vector clause;
		Vector temp;
		String sq = "clause((" + head + "),B)";
		/*Query q = new Query(sq);
		Hashtable[] ht = q.allSolutions();*/
        Hashtable ht[] = (queryResult("",sq)).result;
		clause = new Vector(0,1);
		// Implicit assumption that tail is CNF of ground terms; modify this later
		for(int i=0;i<ht.length;i++)
		{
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
			if(qr.count < 0)
				continue;
			for(int qrcount=0;qrcount < qr.count || ((qr.count == 0) && (qrcount == 0));qrcount++)
			{
				Vector v = null;
				Hashtable qres = (Hashtable)((qr.result[qrcount]).clone());
				for(int j=0;j<temp.size();j++)
				{
					String pred = (temp.elementAt(j)).toString();
					/* We probably shouldn't ignore the terms that contain only the sphere ID as the variables,
					 * because they could be things that could be requested of the opposite sphere. If they can't
					 * be requested or can be satisfied locally based on other evidence, we will find out using
					 * the 'requestable' function.
					 * 
					 * if(!containsVars(pred,qres,null))
					 *  continue;
					*/
					boolean vars = containsVars(pred,unifier,ht[i]);
					if(vars)
					{	// Fix this so that we only add options that can't currently be satisfied (using queries)
						String uPred = unify(pred,qres,null);
						String testQuery = substID(uPred);
						Vector child = null;
						if(testQuery != null)
						{
							QueryResult test = queryResult("",testQuery);
							if(test.count >= 0)
							    continue;
							if(v == null)
							{
								v = new Vector(0,1);
								v.addElement(uPred);
							}
							else
								v.addElement(uPred);
						}
					}
				}
				if(v != null)
				{
                    boolean rflag = true;
					for(int j=0;j<v.size();j++)
                    {
						//System.out.println("Element " + j + ": " + (v.elementAt(j)).toString());
                        if(!requestable((v.elementAt(j)).toString(),""))
                            rflag = false;
                    }
                    if(rflag)
                        clause.addElement(v);
				}
			}
		}
        clause = minimize(clause);
		return clause;
	}
	
	String substID(String pred)
	{
	    // For now, assume that the first argument of the predicate is the ID.
	    String pre = pred.substring(0,pred.indexOf('(')+1);
		QueryResult res = queryResult("","negotiator('" + negThreadName + "',P)");
		String dst = "";
		if(res.count == 1)
			dst = (res.result[0].get("P")).toString();
	    else
	        return null;
		int pos = pred.indexOf(',',pred.indexOf('('));
		String post = "";
		if(pos < 0)
		    post = pred.substring(pred.indexOf(')',pred.indexOf('(')));
		else
		    post = pred.substring(pos);
		pre = pre + dst + post;
		return pre;
	}
	
	Hashtable compose(Hashtable h1, Hashtable h2)
	{
	    Hashtable ret = new Hashtable();
	    Enumeration e1;
	    Enumeration e2 = h2.keys();
	    while(e2.hasMoreElements())
	    {
	        String s = (e2.nextElement()).toString();
	        if(h1.containsKey(s))
	            ret.put((h1.get(s)).toString(),(h2.get(s)).toString());
	        else
	            ret.put(s,(h2.get(s)).toString());
	    }
	    return ret;
	}
	
    String getGlobals(String pred, Hashtable unifier)
    {   // If all of the variables in 'pred' are 'unifier' keys, and 'pred' is global,
        // return unified 'pred', else recurse on 'pred' till leaf clauses.
        //System.out.println("PolicyEngine: getGlobals: " + pred + " ;; " + unifier);
        String sq = "term_variables(("+pred+"),List)";
        QueryResult qr = queryResult("",sq);
        if(qr.count <= 0)
            return null;
        if(qr.result[0].size() == 1)    // 'pred' doesn't contain any variables
            return null;
        Enumeration e = (qr.result[0]).keys();
        while(e.hasMoreElements())
        {
            String key = (e.nextElement()).toString();
            if(key.equals("List"))
                continue;
            if(!(unifier.containsKey(key)))
                return null;
        }
        if(global(pred,""))
            return unify(pred,unifier,null);
        // Get clauses for pred, replace variables and recurse.
        sq = "clause((" + pred + "),B)";
        qr = queryResult("",sq);
        String ret = "";
        for(int i=0;i<qr.count;i++)
        {
            Object body = qr.result[i].get("B");
            
            // Replacing changed variable names with old ones
            Vector vs = new Vector(0,1);
            Enumeration hk = qr.result[i].keys();
            while(hk.hasMoreElements())
            {
                String s = (hk.nextElement()).toString();
                if(!s.equals("B"))
                    vs.add(s);
            }
            
            if(body.getClass() != (new Compound("",new Term[1])).getClass())
                continue;
            String ostring = replaceVars(body.toString(),qr.result[i],vs);
            body = Util.textToTerm(ostring);
            Vector tok = getTokens((Compound)body);
            for(int j=0;j<tok.size();j++)
            {
                String rv = getGlobals((tok.elementAt(j)).toString(),unifier);
                if(rv != null)
                    if(ret.equals(""))
                        ret = rv;
                    else
                        ret = ret + DELIM + rv;
            }
        }
        if(ret.equals(""))
            return null;
        else
            return ret;
    }
    
	/* Examines the policy for satisfaction of a request (specified as a predicate
	 * with request as the clause head), figures out which clauses in the body are
	 * yet to be satisfied, and if appropriate, adds them to a list that can be sent
	 * as a response to the request. This function chains recursively and does not stop
	 * at one level, in order to figure out the correct (or leaf) requests).
	 */
	public Vector getValidOptionsRecursively(String kb, String head, Hashtable unifier, String parent,
            Vector pSupport, Hashtable pVars)
	{
		// unifier key is always a variable, and data is always a logical constant
		if(!kb.equals("") && !kb.equals(getKB()))
		{
			Query kbq = new Query("consult('" + kb + "')");
            boolean hasSoln = kbq.hasSolution();
            kbq.close();
			if(!hasSoln)
				return null;
			setKB(kb);
		}
		
		Vector clause;
		Vector temp;
		//Hashtable comp = new Hashtable();
		String sq = "clause((" + head + "),B)";
		/*Query q = new Query(sq);
		Hashtable[] ht = q.allSolutions();*/
        Hashtable ht[] = (queryResult("",sq)).result;
		clause = new Vector(0,1);
		// Implicit assumption that tail is CNF of ground terms; modify this later
		for(int i=0;i<ht.length;i++)
		{
			//comp = compose(ht[i],unifier);
			Object o = ht[i].get("B");
			
            // Replacing changed variable names with old ones
			Vector vs = new Vector(0,1);
			Enumeration hk = ht[i].keys();
			while(hk.hasMoreElements())
			{
			    String s = (hk.nextElement()).toString();
			    if(!s.equals("B"))
			        vs.add(s);
			}
			
			if(o.getClass() != (new Compound("",new Term[1])).getClass())
				continue;
            String ostring = replaceVars(o.toString(),ht[i],vs);
			o = Util.textToTerm(ostring);
            temp = getTokens((Compound)o);
			String altPred = "";
            Vector altTokens = new Vector(0,1);
			for(int j=0;j<temp.size();j++)
			{
				String pred = (temp.elementAt(j)).toString();
				//boolean vars = containsVars(pred,unifier,ht[i]);
                boolean vars = containsVars(pred,unifier,null);
				if(!vars)
				{
					if(altPred.equals(""))
						altPred = pred;
					else
						altPred = altPred + "," + pred;
                    altTokens.addElement(pred);
				}
			}
            //System.out.println(altPred);
            if(altPred.equals(""))
                altPred = "true";
			QueryResult qr = queryResult("",altPred);
			if(qr.count < 0)
				continue;
			for(int qrcount=0;qrcount < qr.count || ((qr.count == 0) && (qrcount == 0));qrcount++)
			{
				Vector v = null;
				//int qrcount = 0;
				Hashtable qres = (Hashtable)((qr.result[qrcount]).clone());
				//Hashtable tcomp = new Hashtable();
				for(int j=0;j<temp.size();j++)
				{
					String pred = (temp.elementAt(j)).toString();
					/* We comment the following out for the same reason as in the other (basic) function
					 * 
					 * if(!containsVars(pred,qres,null))
					 *    continue;
					 */
					//boolean vars = containsVars(pred,unifier,ht[i]);
                    boolean vars = containsVars(pred,unifier,null);
					if(vars)
					{
						String uPred = unify(pred,qres,null);
                        //System.out.println("P:U: " + pred + " ; " + uPred + " ; "
                        //        + qres + " ; " + tempQueryResult.result[0]);
                        
                        // Replacing changed variable names with old ones
                        Vector vvar = new Vector(0,1);
                        Enumeration hkvar = (tempQueryResult.result[0]).keys();
                        while(hkvar.hasMoreElements())
                        {
                            String s = (hkvar.nextElement()).toString();
                            String sv = ((tempQueryResult.result[0]).get(s)).toString();
                            if(!s.equals("Unipred") && (Util.textToTerm(sv)).isVariable())
                                vvar.add(s);
                        }
                        uPred = replaceVars(uPred,tempQueryResult.result[0],vvar);
                        
						//tcomp = compose(tempQueryResult.result[0],comp);
						String testQuery = substID(uPred);
						//System.out.println(uPred+" : "+testQuery);
						Vector child = null;
                        
                        // Get list of variables in 'pred' AND in 'altPred'
                        Hashtable rem = new Hashtable();
                        Enumeration hq = qres.keys();
                        while(hq.hasMoreElements())
                        {
                            String k = (hq.nextElement()).toString();
                            // Retain only those variables from qres that appear in pred
                            // 'k' can't be in 'unifier' since altPred already excluded those.
                            Hashtable h = new Hashtable();
                            h.put(k,"");
                            if(containsVars(pred,h,null))
                                rem.put(k,qres.get(k));
                        }
                        Vector pass = new Vector(0,1);
                        if(pSupport != null)
                            pass.addAll(pSupport);
                        pass.addAll(altTokens);
                        // Add vars to 'rem' as necessary, based on relevent variables from 'parent'
                        if(parent != null)
                        {
                            QueryResult pqr = queryResult("","clause((" + parent + "),Body)");
                            for(int pqri=0;pqri<pqr.count;pqri++)
                            {
                                Object po = (pqr.result[pqri]).get("Body");
                                if(po.getClass() != (new Compound("",new Term[1])).getClass())
                                    continue;
                                QueryResult peq = queryResult("","(" + o.toString() + ")=(" + po.toString() + ")");
                                if(peq.count >= 0)
                                {
                                    // Replacing changed variable names with old ones
                                    Vector pvs = new Vector(0,1);
                                    Enumeration phk = (pqr.result[pqri]).keys();
                                    while(phk.hasMoreElements())
                                    {
                                        String s = (phk.nextElement()).toString();
                                        if(!s.equals("Body"))
                                            pvs.add(s);
                                    }
                                    String postring = replaceVars(po.toString(),pqr.result[pqri],pvs);
                                    Vector pch = getTokens((Compound)(Util.textToTerm(postring)));
                                    String newPred = (pch.elementAt(j)).toString();
                                    // Find vars in pVars that occur in newPred, add them to rem.
                                    Enumeration pve = pVars.keys();
                                    while(pve.hasMoreElements())
                                    {
                                        String var = (pve.nextElement()).toString();
                                        Hashtable pvh = new Hashtable();
                                        pvh.put(var,"");
                                        if(containsVars(newPred,pvh,null))
                                            rem.put(var,pVars.get(var));
                                    }
                                }
                            }
                        }
                        
						if(testQuery != null)
						{
							QueryResult test = queryResult("",testQuery);
							if(test.count >= 0)
							    continue;
                            //System.out.println(uPred + " ;; " + tcomp);
							if(!requestable(uPred,"") && !builtInPredicate(getPredName(uPred)))
							    //child = getValidOptionsRecursively(kb,uPred,tcomp);
                                child = getValidOptionsRecursively(kb,uPred,unifier,pred,pass,rem);
						}

                        if(v == null)
							v = new Vector(0,1);
						if(child == null || child.size() == 0)
						{
                            if(child == null)
                                child = new Vector(0,1);
                            if(requestable(uPred,""))
                            {
                                //System.out.println("Supporting: " + parent + " ; " + pVars + " ; " + rem + " ; " + uPred);
                                // Get the remaining part of the body of the clause and extract the description predicates
                                /*String rest = unify(altPred,qres,null);
                                System.out.println("Inferred preds: " + pred + " ;; " + uPred + " ;; " + altPred + " ;; " + rest);*/
                                String support = "";
                                for(int tok=0;tok<pass.size();tok++)
                                {
                                    String token = (pass.elementAt(tok)).toString();
                                    //System.out.println("Token "+tok+": "+token);
                                    // Accumulate support strings for each token, and recurse till leaves if it is not global.
                                    // **** Add bindings to 'rem' for all variables in 'token' that can be bound. ***
                                    Enumeration reme = qres.keys();
                                    Hashtable hrem = new Hashtable();
                                    while(reme.hasMoreElements())
                                    {
                                        String rk = (reme.nextElement()).toString();
                                        Hashtable rkh = new Hashtable();
                                        rkh.put(rk,"");
                                        if(containsVars(token,rkh,null) && !rem.containsKey(rk))
                                            hrem.put(rk,qres.get(rk));
                                    }
                                    token = unify(token,hrem,null);
                                    Vector vqres = new Vector(0,1);
                                    Enumeration eqres = (tempQueryResult.result[0]).keys();
                                    while(eqres.hasMoreElements())
                                    {
                                        String s = (eqres.nextElement()).toString();
                                        String sv = ((tempQueryResult.result[0]).get(s)).toString();
                                        if(!s.equals("Unipred") && (Util.textToTerm(sv)).isVariable())
                                            vqres.add(s);
                                    }
                                    token = replaceVars(token,tempQueryResult.result[0],vqres);
                                    String rv = getGlobals(token, rem);
                                    if(rv != null)
                                    {
                                        if(support.equals(""))
                                            support = rv;
                                        else
                                            support = support + DELIM + rv;
                                    }
                                }
                                //System.out.println("SUPPORT: " + support);
                                
                                Vector ch = new Vector(0,1);
    						    ch.addElement(uPred + DELIM + support);
    							child.addElement(ch);
                            }
						}
                        if(child == null || child.size() == 0)
                        {
                            v = null;
                            break;
                        }
						if(v.size() == 0)
						{
					        for(int k=0;k<child.size();k++)
				            {
					            Vector build = new Vector((Vector)(child.elementAt(k)));
					            v.addElement(build);
				            }
						}
						else
						{
						    for(int k=0;k<v.size();k++)
						        for(int l=0;l<child.size();l++)
						        {
						            if(l == 0)
						                ((Vector)(v.elementAt(k))).addAll((Vector)(child.elementAt(l)));
						            else
						            {
							            Vector build = new Vector((Vector)(v.elementAt(k)));
							            build.addAll((Vector)(child.elementAt(l)));
							            v.addElement(build);
						            }
						        }
						}
					}
				}
				if(v != null)
				{
					for(int j=0;j<v.size();j++)
					{
						//System.out.println("Element " + j + ": " + (v.elementAt(j)).toString());
						clause.addElement((Vector)(v.elementAt(j)));
					}
				}
			}
		}
        clause = minimize(clause);
		return clause;
	}
	
	Vector minimize(Vector set)
    {
        // 1. Eliminate duplicates within each element of the Vector (i.e. each set of requests)
        for(int i=0;i<set.size();i++)
        {
            Vector elm = (Vector)set.elementAt(i);
            elm = removeDuplicates(elm);
            elm = sort(elm);
            set.set(i,elm);
        }
        
        // 2. Eliminate redundant (duplicate) request sets
        boolean marked[] = new boolean[set.size()];
        for(int i=0;i<set.size();i++)
            marked[i] = false;
        for(int i=0;i<set.size();i++)
        {
            if(marked[i])
                continue;
            for(int j=i+1;j<set.size();j++)
            {
                if(marked[j])
                    continue;
                if(identicalRequestSets((Vector)(set.elementAt(i)),(Vector)(set.elementAt(j))))
                    marked[j] = true;
            }
        }
        Vector nset = new Vector(0,1);
        for(int i=0;i<set.size();i++)
            if(!marked[i])
                nset.addElement(set.elementAt(i));
        
        // 3. Eliminate more specific request sets if general (cover) sets are present; i.e.
        // request sets that are covered by other sets. Example: (A,B) is covered by (A)
        set = (Vector)(nset.clone());
        for(int i=0;i<set.size();i++)
            marked[i] = false;
        for(int i=0;i<set.size();i++)
        {
            if(marked[i])
                continue;
            for(int j=0;j<set.size();j++)
            {
                if(marked[j] || i==j)
                    continue;
                if(dominates((Vector)(set.elementAt(i)),(Vector)(set.elementAt(j))))
                    marked[j] = true;
            }
        }
        nset = new Vector(0,1);
        for(int i=0;i<set.size();i++)
            if(!marked[i])
                nset.addElement(set.elementAt(i));
        
        return nset;
    }

    // Check whether request set v1 dominates v2 modulo variable names
    boolean dominates(Vector v1, Vector v2)
    {
        if(v1.size() > v2.size())
            return false;
        for(int i=0;i<v1.size();i++)
        {
            String s1 = (v1.elementAt(i)).toString();
            boolean flag = false;
            for(int j=0;j<v2.size();j++)
            {
                String s2 = (v2.elementAt(i)).toString();
                String st1 = (new StringTokenizer(s1,DELIM)).nextToken();
                String st2 = (new StringTokenizer(s2,DELIM)).nextToken();
                //if(dominatesTerm(s1,s2))
                if(dominatesTerm(st1,st2))
                {
                    flag = true;
                    break;
                }
            }
            if(!flag)
                return false;
        }
        return true;
    }

    /* Simple Bubble sort (ascending lexicographical order of Strings) routine for a Vector
     * 
     */
    Vector sort(Vector v)
    {
        for(int i=0;i<v.size()-1;i++)
        {
            for(int j=0;j<v.size()-i-1;j++)
            {
                String s1 = (v.elementAt(j)).toString();
                String s2 = (v.elementAt(j+1)).toString();
                String temp;
                String st1 = (new StringTokenizer(s1,DELIM)).nextToken();
                String st2 = (new StringTokenizer(s2,DELIM)).nextToken();
                //if(s1.compareTo(s2) > 0)
                if(st1.compareTo(st2) > 0)
                {
                    temp = s1;
                    v.set(j,s2);
                    v.set(j+1,temp);
                }
            }
        }
        return v;
    }

    Vector removeDuplicates(Vector set)
    {
        // Use naive algorithm by comparing every pair of elements
        boolean marked[] = new boolean[set.size()];
        for(int i=0;i<set.size();i++)
            marked[i] = false;
        for(int i=0;i<set.size();i++)
        {
            if(marked[i])
                continue;
            for(int j=i+1;j<set.size();j++)
            {
                if(marked[j])
                    continue;
                if(identicalTerms((set.elementAt(i)).toString(),(set.elementAt(j)).toString()))
                    marked[j] = true;
                if(dominatesTerm((set.elementAt(i)).toString(),(set.elementAt(j)).toString()))
                    marked[j] = true;
                if(dominatesTerm((set.elementAt(j)).toString(),(set.elementAt(i)).toString()))
                {
                    marked[i] = true;
                    break;
                }
            }
        }
        Vector nset = new Vector(0,1);
        for(int i=0;i<set.size();i++)
            if(!marked[i])
                nset.addElement(set.elementAt(i));
        return nset;
    }

    // Return true is s1 dominates s2 (i.e. s1 is more general than s2)
    boolean dominatesTerm(String st1, String st2)
    {
        String s1 = (new StringTokenizer(st1,DELIM)).nextToken();
        String s2 = (new StringTokenizer(st2,DELIM)).nextToken();
        if(s1.equals(s2))
            return true;
        String sq = "unify_with_occurs_check((" + s1 + "),(" + s2 + "))";
        QueryResult uniq = queryResult("",sq);
        if(uniq.count < 0)
            return false;
        if(uniq.count == 0)
            return true;
        Vector vlist = new Vector(0,1);
        Enumeration e = (uniq.result[0]).keys();
        while(e.hasMoreElements())
        {
            String key = (e.nextElement()).toString();
            String val = (uniq.result[0].get(key)).toString();
            Term t = Util.textToTerm(val);
            if(!t.isVariable())
                vlist.addElement(key);
        }
        if(vlist.isEmpty())
            return true;        // Only variables and no constants, so terms are identical
        
        // Return identical only if all variables are on one side and all constants (or functors) on the other
        boolean flag1 = true;
        boolean flag2 = true;
        for(int i=0;i<vlist.size();i++)
        {
            if(!containsVars(s1,uniq.result[0],null))
                flag1 = false;
            if(!containsVars(s2,uniq.result[0],null))
                flag2 = false;
        }
        if(flag1)
            return true;
        else
            return false;
    }

    // Check whether two request sets are identical modulo variable names
    boolean identicalRequestSets(Vector v1, Vector v2)
    {
        if(v1.size() != v2.size())
            return false;
        for(int i=0;i<v1.size();i++)
        {
            if(!identicalTerms((v1.elementAt(i)).toString(),(v2.elementAt(i)).toString()))
                return false;
        }
        return true;
    }

    // Check whether two requests are identical modulo variable names
    boolean identicalTerms(String st1, String st2)
    {
        String s1 = (new StringTokenizer(st1,DELIM)).nextToken();
        String s2 = (new StringTokenizer(st2,DELIM)).nextToken();
        if(s1.equals(s2))
            return true;
        String sq = "unify_with_occurs_check((" + s1 + "),(" + s2 + "))";
        QueryResult uniq = queryResult("",sq);
        if(uniq.count < 0)
            return false;
        if(uniq.count == 0)
            return true;
        Vector vlist = new Vector(0,1);
        Enumeration e = (uniq.result[0]).keys();
        while(e.hasMoreElements())
        {
            String key = (e.nextElement()).toString();
            String val = (uniq.result[0].get(key)).toString();
            Term t = Util.textToTerm(val);
            if(!t.isVariable())
                vlist.addElement(key);
        }
        if(vlist.isEmpty())
            return true;        // Only variables and no constants, so terms are identical
        return false;
    }

    /* Returns the set of unprovable predicates that prevent the request (argument)
	 * from being satisfied. Each such predicate has the opposite sphere ID as an argument.
	 */
	public Vector unsatisfiedPolicies(String kb, String head, Hashtable unifier)
	{
		// unifier key is always a variable, and data is always a logical constant
		if(!kb.equals("") && !kb.equals(getKB()))
		{
			Query kbq = new Query("consult('" + kb + "')");
            boolean hasSoln = kbq.hasSolution();
            kbq.close();
			if(!hasSoln)
				return null;
			setKB(kb);
		}
		
		Vector clause;
		Vector temp;
		String sq = "clause((" + head + "),B)";
		/*Query q = new Query(sq);
		Hashtable[] ht = q.allSolutions();*/
        Hashtable ht[] = (queryResult("",sq)).result;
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
				//for(int j=0;j<v.size();j++)
					//System.out.println("Element " + j + ": " + (v.elementAt(j)).toString());
				clause.addElement(v);
			}
		}
        clause = minimize(clause);
		return clause;
	}
	
	public boolean requestable(String s, String id)
	{
	    // Get predicate string (functor)
	    String qfunc = "functor((" + s + "),F,A)";
	    QueryResult qr = queryResult("",qfunc);
	    if(qr.count <= 0)
	        return false;
	    // Check whether id is an empty string whenever we handle requestable/2
		String query = "requestable(" + ((qr.result[0]).get("F")).toString() + ")";
		qr = queryResult("",query);
		if(qr.count >= 0)
			// Check if query can be sent to sphere 'id'
			return true;
		else
			return false;
	}
	    
    public boolean global(String s, String id)
    {
        // Get predicate string (functor)
        String qfunc = "functor((" + s + "),F,A)";
        QueryResult qr = queryResult("",qfunc);
        if(qr.count <= 0)
            return false;
        // Check whether id is an empty string whenever we handle global/2
        String query = "global(" + ((qr.result[0]).get("F")).toString() + ")";
        qr = queryResult("",query);
        if(qr.count >= 0)
            // Check if query can be sent to sphere 'id'
            return true;
        else
            return false;
    }

    public String getPredName(String clause)
    {
        String qfunc = "functor((" + clause + "),F,A)";
        QueryResult qr = queryResult("",qfunc);
        if(qr.count <= 0)
            return null;
        return ((qr.result[0]).get("F")).toString();
    }
    
    public String getArgument(String clause, int ind)
    {   // 'ind' starts from 1: argument number in the predicate
        QueryResult qr = queryResult("","arg(" + ind + "," + clause + ",Arg)");
        if(qr.count <= 0)
            return "";
        return (qr.result[0].get("Arg")).toString();
    }
    
	public boolean checkConsistency(String kb, String s1, String s2)
	{
		// Check whether or not s1 and s2 are consistent with one another
		// within my local database and policy 'kb'; meant to check whether
		// offers are consistent with requests, if not consistent, return
		// policies that have yet to be satisfied.
		return true;
	}

	public PolicyEngine(String parentName)
	{
        negThreadName = parentName;
	}
	
	public PolicyEngine(String kb, String parentName)
	{
		knowledgeBase = kb;
        negThreadName = parentName;
	}

    /* If the argument Term contains one or more variables,
     * return 'true',
     * otherwise return 'false.
     */
    public boolean containsVariables(String term)
    {
        String q = "term_variables((" + term + "),List)";
        QueryResult qr = queryResult("",q);
        if(qr.count <= 0)
            return false;
        Hashtable h = qr.result[0];
        if(h.size() == 1)
            return false;
        else
            return true;
    }
}
