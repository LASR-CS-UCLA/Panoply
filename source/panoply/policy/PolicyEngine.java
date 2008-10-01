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

import java.lang.System;
import java.lang.reflect.Method;
import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Collection;
import java.util.Hashtable;
import java.util.Map;
import java.util.Vector;
import java.util.Enumeration;

import panoply.policy.experiments.DatabaseGenerator;
import panoply.policy.oracle.CentralizedPolicyResolver;
import panoply.sphere.SpherePrefs;
import panoply.utils.StringOps;
import panoply.utils.StringTokenizer;
import panoply.utils.debug.Debug;
import jpl.*;
import jpl.fli.Prolog;

public class PolicyEngine
{
    static final String ModuleName = "PolicyManagerEngine";
    // Investigate whether the following need to be static.
	static String knowledgeBase = ""; //Prolog file containing facts and rules
    static boolean initialized = false;
	QueryResult tempQueryResult;
    //String negThreadName;
    static Hashtable temporaryPredicates = new Hashtable();
    static Hashtable temporaryNegAssertions = new Hashtable();
    public boolean negotiating = true;
    Vector<Long> addedClauseReferences = new Vector<Long>(0,1);
    
    //Testing
    int fullDepth = 1;
    int depthPath = 0;
    int numNodesExamined = 0;
    
    public synchronized static void initProlog()
    {
        // Initialize policy engine parameters
        String argv[] = new String[6];
        argv[0] = "pl";
        argv[1] = "-nosignals";
        argv[2] = "-nodebug";
        argv[3] = "-q";
        argv[4] = "-g";
        argv[5] = "true";
        Prolog.set_default_init_args(argv);
        (new Query("set_prolog_flag(unknown,warning)")).oneSolution();
        (new Query("assert((user:message_hook(_,warning,_) :- !))")).oneSolution();
    }
    
    public synchronized void setJPLModeToFalse()
    {
        JPL.setDTMMode(false);
    }
    
    public synchronized void initialize()
    {
        if(!initialized)
        {
            String initFile = SpherePrefs.getProperty("PolicyInitDatabase");
            if(initFile == null || initFile.equals(""))
            {
                if(Debug.on)
                    Debug.println(ModuleName,Debug.WARNING,"No initialization files found for policy");
                return;
            }
            Query q = new Query("consult('" + initFile + "')");
            q.oneSolution();
            q = new Query("clause(initialize,Body)");
            while(q.hasMoreSolutions())
            {
                Hashtable h = q.nextSolution();
                String s = h.get("Body").toString();
                queryResult("",s);
            }
            initialized = true;
            String testing = SpherePrefs.getProperty("RunPolicyTests");
            if(testing != null && testing.equals("yes"))
            {
                try{
                    DatabaseGenerator dg = new DatabaseGenerator();
                    dg.runTests();
                } catch(Exception e) {e.printStackTrace();}
            }
        }
    }

    public synchronized void initialize(String initFile)
    {
        if(!initialized)
        {
            if(initFile == null || initFile.equals(""))
            {
                if(Debug.on)
                    Debug.println(ModuleName,Debug.WARNING,"No initialization files found for policy");
                //return;
            }
            else
            {
                Query q = new Query("consult('" + initFile + "')");
                q.oneSolution();
            }
            Query q = new Query("clause(initialize,Body)");
            while(q.hasMoreSolutions())
            {
                Hashtable h = q.nextSolution();
                String s = h.get("Body").toString();
                queryResult("",s);
            }
            initialized = true;
        }
    }
    
    public synchronized void resetDatabase()
    {
    	while(!addedClauseReferences.isEmpty())
    	{
    		long ref = addedClauseReferences.remove(0);
    		String check = "clause(HeadResetDB,BodyResetDB," + ref + ")";
    		Query qcheck = new Query(check);
    		if(qcheck.hasSolution())
    		{
    			Hashtable hhead = qcheck.oneSolution();
    			String qhead = hhead.get("HeadResetDB").toString();
    			Compound chead = (Compound) Util.textToTerm(qhead);
    			qhead = chead.name();
    			qcheck.close();
    			if(qhead.equals("localSphereID") || qhead.equals("negotiator") || qhead.equals("sphere"))
    				continue;
    			Query erq = new Query("erase(" + ref + ")");
    			//System.out.println("ERASE: " + ref + ": " + chead + ":-" + hhead.get("BodyResetDB"));
    			erq.oneSolution();
    			erq.close();
    		}
    		else
    			qcheck.close();
    	}
    	//knowledgeBase = "";
        temporaryPredicates = new Hashtable();
        temporaryNegAssertions = new Hashtable();
        
        // Reset statistics
        fullDepth = 1;
        depthPath = 0;
        numNodesExamined = 0;
    }

	public void setKB(String filename)
	{
		knowledgeBase = filename;
        /*Query q = new Query("clause(init,Body)");
        if(q.hasSolution())
        {
            q = new Query("init");
            q.oneSolution();
            q = new Query("clause(initialize,Body)");
            while(q.hasMoreSolutions())
            {
                Hashtable h = q.nextSolution();
                String s = h.get("Body").toString();
                queryResult("",s);
            }
        }*/
	}
	
	public String getKB()
	{
		return knowledgeBase;
	}
	
    public synchronized Term convertStringToTerm(String str)
    {
        Term t = Util.textToTerm(str);
        return t;
    }
    
    public synchronized static int countFacts(String term)
    {
        String b = "BODYcountFacts";
        String r = "REFERENCEcountFacts";
        Query pres = new Query("clause(" + term + "," + b + "," + r + "),clause_property(" + r + ", fact)");
        Hashtable[] h  = pres.allSolutions();
        if(h.length == 0)
            return 0;
        if(h[0].size() == 0)
            return 0;
        return h.length;
    }
    
	// Substitute occurrences of Hashtable keys in predicate arg with Hashtable values
	synchronized String subst(String arg, Hashtable map)
	{
        String f = "FUNCTORsubst";
        String a = "ARITYsubst";
        QueryResult qr = queryResult("","functor((" + arg + ")," + f + "," + a + ")");
        if(qr.count > 0)
        {
            if((qr.result[0].get(a).toString()).equals("0"))
                return arg;
        }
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

    /* Check whether or not 'stmt', which may be a fact (clause without body) or a rule (clause with body)
     * is defined in our database
     */
    public synchronized boolean present(String stmt)
    {
        String pred = getTokens(Util.textToTerm("(" + stmt + ")")).elementAt(0).toString();
        Compound c = (Compound) Util.textToTerm(pred);
        if(c.name().equals(":-"))
        {
            String head = c.arg(1).toString();
            String body = c.arg(2).toString();
            Compound sbody = (Compound) Util.textToTerm(body);
            Vector vbody = new Vector(0,1);
            if(sbody.name().equals(","))
            {
                for(int i=1;i<=sbody.arity();i++)
                    vbody.addElement(sbody.arg(i).toString());
            }
            else
                vbody.addElement(body);
            String b = "BODYpresent";
            String r = "REFERENCEpresent";
            QueryResult pres = queryResult("","clause((" + head + ")," + b + "," + r + ")");
            Hashtable clauses[] = pres.result;
            for(int i=0;i<pres.count;i++)
            {
                String ref = clauses[i].get(r).toString();
                String hp = "HEADpresent";
                String bp = "BODYpresent";
                QueryResult cref = queryResult("","clause(" + hp + "," + bp + "," + ref + ")");
                if(cref.count <= 0)
                    continue;
                if(cref.result[0].get(bp).toString().equals("true"))
                    continue;
                String hed = cref.result[0].get(hp).toString();
                String bod = cref.result[0].get(bp).toString();
                Hashtable hdom = null;
                if((hdom = dominatesTerm(hed,head,null)) != null)
                {
                    if(dominatesTerm(bod,body,hdom) != null)
                        return true;
                }
            }
        }
        else
        {
            String b = "BODYpresent";
            String r = "REFERENCEpresent";
            QueryResult pres = queryResult("","clause((" + stmt + ")," + b + "," + r + "),clause_property(" + r + ",fact)");
            //QueryResult pres = queryResult("","clause((" + stmt + "),P,Ref),clause_property(Ref, fact)");
            if(pres.count >= 0)
            {
                Hashtable clauses[] = pres.result;
                for(int i=0;i<pres.count;i++)
                {
                    String ref = clauses[i].get(r).toString();
                    if(ref.equals("0"))
                        continue;
                    // The 'if' above is needed to prevent a possible segfault in the query below
                    String hp = "HEADpresent";
                    String bp = "BODYpresent";
                    QueryResult cref = queryResult("","clause(" + hp + "," + bp + "," + ref + ")");
                    if(cref.count <= 0)
                        continue;
                    if(!(cref.result[0].get(bp).toString().equals("true")))
                        continue;
                    String fact = cref.result[0].get(hp).toString();
                    if(dominatesTerm(fact,stmt))
                        return true;
                }
            }
        }
        return false;
    }
    
    /* Return the head of a clause
     */
    synchronized String headOfClause(String stmt)
    {
        String pred = getTokens(Util.textToTerm("(" + stmt + ")")).elementAt(0).toString();
        Compound c = (Compound) Util.textToTerm(pred);
        if(c.name().equals(":-"))
            return c.arg(1).toString();
        else
            return stmt;
    }
    
    /* Return the head of a clause
     */
    synchronized Vector bodyOfClause(String stmt)
    {
        String pred = getTokens(Util.textToTerm("(" + stmt + ")")).elementAt(0).toString();
        Compound c = (Compound) Util.textToTerm(pred);
        if(c.name().equals(":-"))
        {
            Vector v = new Vector(0,1);
            for(int i=2;i<=c.arity();i++)
                v.addElement(c.arg(i).toString());
            return v;
        }
        else
        {
            Vector v = new Vector(0,1);
            v.addElement("true");
            return v;
        }
    }
    
    /* Adds a predicate definition to the database; some predicates might
     * be defined statically, so we first have to delete all those and re-assert them,
     * this time as dynamic predicates. This is the penalty we have to pay for being
     * able to 'consult' policy database files.
     */
	public synchronized boolean addStatement(String fact)
	{
        if(fact.startsWith("child") || fact.startsWith("parent") || fact.startsWith("negotiator"))
            if(Debug.on) Debug.println(ModuleName, Debug.MOREINFO, "IN addStatement(): Testing presence of statement: " + fact);
        // Test if 'fact' is already present; clause_property(..., fact) checks whether 'fact' is a clause with no body
        if(present(fact))
            return true;
        if(fact.startsWith("child") || fact.startsWith("parent") || fact.startsWith("negotiator"))
            if(Debug.on) Debug.println(ModuleName, Debug.MOREINFO, "Going to add statement: " + fact);
        /*QueryResult pres = queryResult("","clause((" + fact + "),P,Ref),clause_property(Ref, fact)");
        if(pres.count >= 0)
            return true;*/
        String headf = headOfClause(fact);
        String qfa = "";
        if(headf.equals(fact))
            qfa = "predicate_property((" + fact + "),dynamic)";
        else
            qfa = "predicate_property((" + headf + "),dynamic)";
	    QueryResult qfar = queryResult("",qfa);
	    if(qfar.count < 0)
	    {
            String f = "FUNCTORaddStatement";
            String a = "ARITYaddStatement";
            if(headf.equals(fact))
                qfa = "functor((" + fact + ")," + f + "," + a + ")";
            else
                qfa = "functor((" + headf + ")," + f + "," + a + ")";
	        qfar = queryResult("",qfa);
	        if(qfar.count != 1)
	            return false;
	        String func = ((qfar.result[0]).get(f)).toString();
	        String arity = ((qfar.result[0]).get(a)).toString();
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
	        qfa1 = qfa1 + qfa + ",BaddStatement)";
	        qfar = queryResult("",qfa1);
	        if(qfar.count > 0)
	        {
	            QueryResult abol = queryResult("", "abolish((" + func + "),(" + arity + "))");
		        for(int i=0;i<qfar.count;i++)
		        {
		            String body = ((qfar.result[i]).get("BaddStatement")).toString();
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
            {
                chainEventAction(fact);
		        return true;
            }
	    }
	    qfa = "assert((" + fact + "))";
	    QueryResult qd = queryResult("",qfa);
        if(qd.count < 0)
            return false;
        chainEventAction(fact);
		return true;
	}

    public synchronized boolean addStatementWithoutChaining(String fact)
    {
        if(fact.startsWith("child") || fact.startsWith("parent") || fact.startsWith("negotiator"))
            if(Debug.on) Debug.println(ModuleName, Debug.MOREINFO, "IN addStatement(): Testing presence of statement: " + fact);
        // Test if 'fact' is already present; clause_property(..., fact) checks whether 'fact' is a clause with no body
        if(present(fact))
            return true;
        if(fact.startsWith("child") || fact.startsWith("parent") || fact.startsWith("negotiator"))
            if(Debug.on) Debug.println(ModuleName, Debug.MOREINFO, "Going to add statement: " + fact);
        /*QueryResult pres = queryResult("","clause((" + fact + "),P,Ref),clause_property(Ref, fact)");
        if(pres.count >= 0)
            return true;*/
        String headf = headOfClause(fact);
        String qfa = "";
        if(headf.equals(fact))
            qfa = "predicate_property((" + fact + "),dynamic)";
        else
            qfa = "predicate_property((" + headf + "),dynamic)";
        QueryResult qfar = queryResult("",qfa);
        if(qfar.count < 0)
        {
            String f = "FUNCTORaddStatementWC";
            String a = "ARITYaddStatementWC";
            if(headf.equals(fact))
                qfa = "functor((" + fact + ")," + f + "," + a + ")";
            else
                qfa = "functor((" + headf + ")," + f + "," + a + ")";
            qfar = queryResult("",qfa);
            if(qfar.count != 1)
                return false;
            String func = ((qfar.result[0]).get(f)).toString();
            String arity = ((qfar.result[0]).get(a)).toString();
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
            qfa1 = qfa1 + qfa + ",BaddStatementWC)";
            qfar = queryResult("",qfa1);
            if(qfar.count > 0)
            {
                QueryResult abol = queryResult("", "abolish((" + func + "),(" + arity + "))");
                for(int i=0;i<qfar.count;i++)
                {
                    String body = ((qfar.result[i]).get("BaddStatementWC")).toString();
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
    public synchronized boolean replaceStatement(String fact)
    {
        // Test if 'fact' is already present; clause_property(..., fact) checks whether 'fact' is a clause with no body
        if(present(fact))
            return true;
        String f = "FUNCTORreplaceStatement";
        String a = "ARITYreplaceStatement";
        String qfa = "functor((" + fact + ")," + f + "," + a + ")";
        QueryResult qfar = queryResult("",qfa);
        if(qfar.count != 1)
            return false;
        String func = ((qfar.result[0]).get(f)).toString();
        String arity = ((qfar.result[0]).get(a)).toString();
        queryResult("", "abolish((" + func + "),(" + arity + "))");
        qfa = "assert((" + fact + "))";
        QueryResult qd = queryResult("",qfa);
        if(qd.count < 0)
            return false;
        chainEventAction(fact);
        return true;
    }

    /* Remove an assertion of 'fact'. If there are other assertions of the same predicate,
     * we reassert them if they are static and have to be abolished.
     */
    public synchronized boolean removeStatement(String fact)
    {
        if(fact.startsWith("child") || fact.startsWith("parent") || fact.startsWith("negotiator"))
            if(Debug.on) Debug.println(ModuleName, Debug.MOREINFO, "IN removeStatement(): Testing presence of statement: " + fact);
        // If 'fact' is not present, return without doing anything
        if(!present(fact))
            return true;
        if(fact.startsWith("child") || fact.startsWith("parent") || fact.startsWith("negotiator"))
            if(Debug.on) Debug.println(ModuleName, Debug.MOREINFO, "Going to remove statement: " + fact);
        /*QueryResult pres = queryResult("","clause((" + fact + "),P,Ref),clause_property(Ref, fact)");
        if(pres.count < 0)
            return true;*/
        String headf = headOfClause(fact);
        Vector bodyf = bodyOfClause(fact);
        String qfa = "";
        if(headf.equals(fact))
            qfa = "predicate_property((" + fact + "),dynamic)";
        else
            qfa = "predicate_property((" + headf + "),dynamic)";
        QueryResult qfar = queryResult("",qfa);
        if(qfar.count < 0)
        {
            String f = "FUNCTORremoveStatement";
            String a = "ARITYremoveStatement";
            if(headf.equals(fact))
                qfa = "functor((" + fact + ")," + f + "," + a + ")";
            else
                qfa = "functor((" + headf + ")," + f + "," + a + ")";
            qfar = queryResult("",qfa);
            if(qfar.count != 1)
                return false;
            String func = ((qfar.result[0]).get(f)).toString();
            String arity = ((qfar.result[0]).get(a)).toString();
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
            qfa1 = qfa1 + qfa + ",BremoveStatement)";
            qfar = queryResult("",qfa1);
            if(qfar.count > 0)
            {
                QueryResult abol = queryResult("", "abolish((" + func + "),(" + arity + "))");
                for(int i=0;i<qfar.count;i++)
                {
                    String body = ((qfar.result[i]).get("BremoveStatement")).toString();
                    String head = subst(qfa,(qfar.result[i]));
                    Vector bod = bodyOfClause(body);
                    boolean dontassert = false;
                    if(headf.equals(fact))
                    {
                        if(identicalTerms(head,headf))
                            dontassert = true;
                    }
                    else
                    {
                        if(identicalTerms(head,headf) && identicalRequestSets(bod,bodyf))
                            dontassert = true;
                    }
                    if(!dontassert)
                    {
                        if(body.equals("true"))
                            abol = queryResult("", "assert((" + head + "))");
                        else
                            abol = queryResult("", "assert((" + head + ") :- (" + body + "))");
                    }
                }
            }
            /*qfa = "retract((" + fact + "))";
            QueryResult qd = queryResult("",qfa);
            if(qd.count < 0)
                return false;
            else
            {*/
                chainEventAction(fact);
                return true;
            //}
        }
        QueryResult pres;
        String b = "BODYremoveStatement";
        String r = "REFERENCEremoveStatement";
        if(headf.equals(fact))
            pres = queryResult("","clause((" + fact + ")," + b + "," + r + ")");
        else
            pres = queryResult("","clause((" + headf + ")," + b + "," + r + ")");
        Hashtable clauses[] = pres.result;
        for(int i=0;i<pres.count;i++)
        {
            String ref = clauses[i].get(r).toString();
            String hp = "HEADremoveStatement";
            String bp = "BODYremoveStatement";
            QueryResult cref = queryResult("","clause(" + hp + "," + bp + "," + ref + ")");
            if(cref.count <= 0)
                continue;
            if(cref.result[0].get(bp).toString().equals("true"))
            {
                if(headf.equals(fact))
                {
                    if(identicalTerms(fact,cref.result[0].get(hp).toString()))
                    {
                    	QueryResult qd = queryResult("","erase(" + ref + ")");
                        // Testing purposes
                        String negTest = SpherePrefs.getProperty("NegotiationTesting");
                        if(negTest != null && negTest.equals("on"))
                        {
	                        Long lref = Long.parseLong(ref);
	                        if(addedClauseReferences.contains(lref))
	                        	addedClauseReferences.remove(lref);
                        }
                        if(qd.count < 0)
                            return false;
                        else
                            break;
                    }
                }
            }
            else
            {
                if(!(headf.equals(fact)))
                {
                    Vector bod = bodyOfClause(cref.result[0].get(bp).toString());
                    if(identicalTerms(headf,cref.result[0].get(hp).toString()) &&
                            identicalRequestSets(bodyf,bod))
                    {
                        QueryResult qd = queryResult("","erase(" + ref + ")");
                        // Testing purposes
                        String negTest = SpherePrefs.getProperty("NegotiationTesting");
                        if(negTest != null && negTest.equals("on"))
                        {
	                        Long lref = Long.parseLong(ref);
	                        if(addedClauseReferences.contains(lref))
	                        	addedClauseReferences.remove(lref);
                        }
                        if(qd.count < 0)
                            return false;
                        else
                            break;
                    }
                }
            }
        }
        /*qfa = "retract((" + fact + "))";
        QueryResult qd = queryResult("",qfa);
        if(qd.count < 0)
            return false;*/
        chainEventAction(fact);
        return true;
    }

    public synchronized boolean removeStatementWithoutChaining(String fact)
    {
        if(fact.startsWith("child") || fact.startsWith("parent") || fact.startsWith("negotiator"))
            if(Debug.on) Debug.println(ModuleName, Debug.MOREINFO, "IN removeStatement(): Testing presence of statement: " + fact);
        // If 'fact' is not present, return without doing anything
        if(!present(fact))
            return true;
        if(fact.startsWith("child") || fact.startsWith("parent") || fact.startsWith("negotiator"))
            if(Debug.on) Debug.println(ModuleName, Debug.MOREINFO, "Going to remove statement: " + fact);
        /*QueryResult pres = queryResult("","clause((" + fact + "),P,Ref),clause_property(Ref, fact)");
        if(pres.count < 0)
            return true;*/
        String headf = headOfClause(fact);
        Vector bodyf = bodyOfClause(fact);
        String qfa = "";
        if(headf.equals(fact))
            qfa = "predicate_property((" + fact + "),dynamic)";
        else
            qfa = "predicate_property((" + headf + "),dynamic)";
        QueryResult qfar = queryResult("",qfa);
        if(qfar.count < 0)
        {
            String f = "FUNCTORremoveStatementWC";
            String a = "ARITYremoveStatementWC";
            if(headf.equals(fact))
                qfa = "functor((" + fact + ")," + f + "," + a + ")";
            else
                qfa = "functor((" + headf + ")," + f + "," + a + ")";
            qfar = queryResult("",qfa);
            if(qfar.count != 1)
                return false;
            String func = ((qfar.result[0]).get(f)).toString();
            String arity = ((qfar.result[0]).get(a)).toString();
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
            qfa1 = qfa1 + qfa + ",BremoveStatementWC)";
            qfar = queryResult("",qfa1);
            if(qfar.count > 0)
            {
                QueryResult abol = queryResult("", "abolish((" + func + "),(" + arity + "))");
                for(int i=0;i<qfar.count;i++)
                {
                    String body = ((qfar.result[i]).get("BremoveStatementWC")).toString();
                    String head = subst(qfa,(qfar.result[i]));
                    Vector bod = bodyOfClause(body);
                    boolean dontassert = false;
                    if(headf.equals(fact))
                    {
                        if(identicalTerms(head,headf))
                            dontassert = true;
                    }
                    else
                    {
                        if(identicalTerms(head,headf) && identicalRequestSets(bod,bodyf))
                            dontassert = true;
                    }
                    if(!dontassert)
                    {
                        if(body.equals("true"))
                            abol = queryResult("", "assert((" + head + "))");
                        else
                            abol = queryResult("", "assert((" + head + ") :- (" + body + "))");
                    }
                }
            }
            return true;
        }
        QueryResult pres;
        String b = "BODYremoveStatementWC";
        String r = "REFERENCEremoveStatementWC";
        if(headf.equals(fact))
            pres = queryResult("","clause((" + fact + ")," + b + "," + r + ")");
        else
            pres = queryResult("","clause((" + headf + ")," + b + "," + r + ")");
        Hashtable clauses[] = pres.result;
        for(int i=0;i<pres.count;i++)
        {
            String ref = clauses[i].get(r).toString();
            String hp = "HEADremoveStatementWC";
            String bp = "BODYremoveStatementWC";
            QueryResult cref = queryResult("","clause(" + hp + "," + bp + "," + ref + ")");
            if(cref.count <= 0)
                continue;
            if(cref.result[0].get(bp).toString().equals("true"))
            {
                if(headf.equals(fact))
                {
                    if(identicalTerms(fact,cref.result[0].get(hp).toString()))
                    {
                        QueryResult qd = queryResult("","erase(" + ref + ")");
                        // Testing purposes
                        String negTest = SpherePrefs.getProperty("NegotiationTesting");
                        if(negTest != null && negTest.equals("on"))
                        {
	                        Long lref = Long.parseLong(ref);
	                        if(addedClauseReferences.contains(lref))
	                        	addedClauseReferences.remove(lref);
                        }
                        if(qd.count < 0)
                            return false;
                        else
                            break;
                    }
                }
            }
            else
            {
                if(!(headf.equals(fact)))
                {
                    Vector bod = bodyOfClause(cref.result[0].get(bp).toString());
                    if(identicalTerms(headf,cref.result[0].get(hp).toString()) &&
                            identicalRequestSets(bodyf,bod))
                    {
                        QueryResult qd = queryResult("","erase(" + ref + ")");
                        // Testing purposes
                        String negTest = SpherePrefs.getProperty("NegotiationTesting");
                        if(negTest != null && negTest.equals("on"))
                        {
	                        Long lref = Long.parseLong(ref);
	                        if(addedClauseReferences.contains(lref))
	                        	addedClauseReferences.remove(lref);
                        }
                        if(qd.count < 0)
                            return false;
                        else
                            break;
                    }
                }
            }
        }
        return true;
    }

    /* This method is a hack for customized 'consult'ing of extra Prolog files.
     * Parsing is rudimentary; every clause definition is supposed to end with a period followd by a newline.
     * Every such clause is selected one by one and asserted as dynamic predicates using 'addStatement'.
     * Need to FIX: parsing; possibly doing more efficient compilation and indexing of predicates.
     */
    public synchronized boolean consultAndExpand(String filename)
    {
        try{
            FileReader fr = new FileReader(filename);
            BufferedReader br = new BufferedReader(fr);
            String stmt = "";
            while(true)
            {
                String line = br.readLine();
                if(line == null)
                    break;
                if(line.startsWith("%"))
                    continue;
                line = line.trim();
                stmt = stmt + line;
                if(line.endsWith("."))
                {
                    String astmt = stmt.substring(0,stmt.length()-1);
                    Vector toks = getTokens(Util.textToTerm("(" + astmt + ")"));
                    String pred = toks.elementAt(0).toString();
                    Compound c = (Compound) Util.textToTerm(pred);
                    if(c.name().equals(":-") && c.arity() == 1)
                    {
                        Compound c1 = (Compound) c.arg(1);
                        if(c1.name().equals("dynamic"))
                            (new Query(c1.toString())).oneSolution();
                    }
                    else
                        addStatement(astmt);
                    stmt = "";
                }
            }
            br.close();
            fr.close();
        } catch(FileNotFoundException fnfe) {
            return false;
        } catch(IOException ioe) {
            ioe.printStackTrace();
            return false;
        }
        return true;
    }
    
    private boolean specialVariableName(String var)
    {
        if(var.startsWith("BODY") ||
           var.startsWith("FUNCTOR") ||
           var.startsWith("ARITY") ||
           var.startsWith("LIST") ||
           var.startsWith("REFERENCE") ||
           var.startsWith("HEAD") ||
           var.startsWith("Unipred")
           )
            return true;
        return false;
    }
    
    private boolean comparisonPredicate(String pred)
    {
        if(
            pred.equals("'='") ||
            pred.equals("'>'") ||
            pred.equals("'<'") ||
            pred.equals("'=<'") ||
            pred.equals("'>='") ||
            pred.equals("'=\\='")   // Note: Escape character used here. Might not work as desired. Use 'not' instead
            )
             return true;
         else
             return false;
     }
    
    private boolean builtInPredicate(String pred)
    {
        if(
           pred.equals("','") ||
           pred.equals(",") ||
           pred.equals("';'") ||
           pred.equals(";") ||
           pred.equals("'!'") ||
           pred.equals("!") ||
           pred.equals("=") ||
           pred.equals("->") ||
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
           pred.equals("findall") ||
           pred.equals("bagof") ||
           pred.equals("abolish") ||
           pred.equals("assert") ||
           pred.equals("retract") ||
           pred.equals("erase") ||
           pred.equals("Unipred") ||
           pred.equals("unify_with_occurs_check") ||
           pred.equals("true") ||
           pred.equals("false") ||
           pred.equals("arg") ||
           pred.equals("atom_concat") ||
           pred.equals("get_char") ||
           pred.equals("jpl_new") ||
           pred.equals("jpl_call") ||
           pred.equals("jpl_get") ||
           pred.equals("string_length") ||
           pred.equals("string_concat") ||
           pred.equals("string_to_atom") ||
           pred.equals("atom_concat") ||
           pred.equals("term_to_atom") ||
           pred.equals("shell") ||
           pred.equals("open") ||
           pred.equals("close") ||
           pred.equals("delete_file")
           )
            return true;
        else
            return false;
    }
    
    private boolean lowLevelPredicate(String pred)
    {
        if(
           pred.equals("negative") ||
           pred.equals("numChildren") ||
           pred.equals("numParents") ||
           pred.equals("numRelatives") ||
           pred.equals("sphereName") ||
           pred.equals("relation") ||
           pred.equals("requestable") ||
           pred.equals("global") ||
           pred.equals("stateToRequest") ||
           pred.equals("statePred") ||
           pred.equals("eventType") ||
           pred.equals("eventSubType") ||
           pred.equals("eventUserType") ||
           pred.equals("eventSource") ||
           pred.equals("readFile") ||
           pred.equals("kthToken") ||
           pred.equals("kthTokenStrTok") ||
           pred.equals("atom_to_num") ||
           pred.equals("send_event") ||
           pred.equals("initialize")
           )
            return true;
        else
            return false;
    }
    
    //private boolean modifierPredicate(String pred)
    public boolean modifierPredicate(String pred)
    {
        if(
           pred.equals("abolish") ||
           pred.equals("assert") ||
           pred.equals("retract") ||
           pred.equals("erase") ||
           pred.equals("jpl_call") ||
           pred.equals("shell") ||
           pred.equals("open") ||
           pred.equals("close") ||
           pred.equals("delete_file")
           )
            return true;
        else
            return false;
    }
    
    private boolean identicalMappings(Hashtable h1, Hashtable h2)
    {
        if(h1.equals(h2))
            return true;
        
        // Assume sequence of keys in h1 and h2 are identical
        Enumeration e1 = h1.keys();
        Enumeration e2 = h2.keys();
        String k1,k2,v1,v2;
        while(e1.hasMoreElements())
        {
            k1 = (e1.nextElement()).toString();
            if(!e2.hasMoreElements())
                return false;
            k2 = (e2.nextElement()).toString();
            v1 = (h1.get(k1)).toString();
            v2 = (h2.get(k2)).toString();
            if(identicalTerms(v1,v2,null) == null)
            //if(!identicalTerms(v1,v2))
                return false;
        }
        
        return true;
    }
    
    private boolean occursHashtable(Hashtable h, Hashtable[] set)
    {
        for(int i=0;i<set.length;i++)
        {
            //if(compareHT(h,set[i]) == 0)
            if(h.equals(set[i]))
                return true;
        }
        return false;
    }
    
    private Hashtable[] addHashtable(Hashtable[] set, Hashtable h)
    {
        Hashtable[] newset = new Hashtable[set.length + 1];
        for(int i=0;i<set.length;i++)
            newset[i] = set[i];
        newset[set.length] = h;
        return newset;
    }
    
    private int compareHT(Hashtable h1, Hashtable h2)
    {
        if(h1.equals(h2))
            return 0;
        
        // Assume sequence of keys in h1 and h2 are identical
        Enumeration e1 = h1.keys();
        String vals1 = "";
        String vals2 = "";
        while(e1.hasMoreElements())
        {
            Object key = e1.nextElement();
            String val1 = h1.get(key).toString();
            String val2 = h2.get(key).toString();
            if(vals1.equals(""))
                vals1 = val1;
            else
                vals1 = vals1 + "," + val1;
            if(vals2.equals(""))
                vals2 = val2;
            else
                vals2 = vals2 + "," + val2;
        }
        int comp = vals1.compareTo(vals2);
        if(comp == 0)
            return 0;
        if(identicalTerms(vals1,vals2,null) != null)
            return 0;
        if(comp < 0)
            return 2;
        else
            return 1;
    }
    
    private Hashtable[] mergeAndPrune_old(Hashtable[] h1, Hashtable[] h2)
    {
        Hashtable[] h = new Hashtable[h1.length + h2.length];
        int count = 0;
        int count2 = 0;
        for(int i=0;i<h1.length;i++)
        {
            if(i < h1.length-1 && compareHT(h1[i],h1[i+1]) == 0)
            //if(i < h1.length-1 && identicalMappings(h1[i],h1[i+1]))
                continue;
            int j = count2;
            for(;j<h2.length;j++)
            {
                if(j < h2.length-1 && compareHT(h2[j],h2[j+1]) == 0)
                //if(j < h2.length-1 && identicalMappings(h2[j],h2[j+1]))
                    continue;
                int comp = compareHT(h2[j],h1[i]);
                /*int comp = h2[j].hashCode() - h1[i].hashCode();
                if(comp < 0)
                    comp = 2;
                if(comp > 0)
                    comp = 1;*/
                if(comp == 2)
                {
                    h[count++] = (Hashtable) h2[j].clone();
                    continue;
                }
                if(comp == 0)
                    continue;
                if(comp == 1)
                {
                    h[count++] = (Hashtable) h1[i].clone();
                    break;
                }
            }
            count2 = j;
            if(count2 >= h2.length)
                h[count++] = (Hashtable) h1[i].clone();
        }
        for(int j=count2;j<h2.length;j++)
            h[count++] = (Hashtable) h2[j].clone();
        Hashtable[] hh = new Hashtable[count];
        for(int i=0;i<count;i++)
            hh[i] = h[i];
        return hh;
    }
    
    private Hashtable[] mergeAndPrune(Hashtable[] h1, Hashtable[] h2)
    {
        Hashtable[] h = new Hashtable[h1.length + h2.length];
        int count = 0;
        int count2 = 0;
        for(int i=0;i<h1.length;i++)
        {
            int j = count2;
            for(;j<h2.length;j++)
            {
                int comp = compareHT(h2[j],h1[i]);
                if(comp == 2)
                {
                    h[count++] = (Hashtable) h2[j].clone();
                    continue;
                }
                if(comp == 0)
                    continue;
                if(comp == 1)
                {
                    h[count++] = (Hashtable) h1[i].clone();
                    break;
                }
            }
            count2 = j;
            if(count2 >= h2.length)
                h[count++] = (Hashtable) h1[i].clone();
        }
        for(int j=count2;j<h2.length;j++)
            h[count++] = (Hashtable) h2[j].clone();
        Hashtable[] hh = new Hashtable[count];
        for(int i=0;i<count;i++)
            hh[i] = h[i];
        return hh;
    }
    
    public Hashtable[] sortAndPrune(Hashtable h[])
    {
        if(h.length <= 1)
            return h;
        int len1 = h.length/2;
        Hashtable h1[] = new Hashtable[len1];
        Hashtable h2[] = new Hashtable[h.length - len1];
        for(int i=0;i<len1;i++)
            h1[i] = (Hashtable) h[i].clone();
        for(int i=len1;i<h.length;i++)
            h2[i-len1] = (Hashtable) h[i].clone();
        h1 = sortAndPrune(h1);
        h2 = sortAndPrune(h2);
        h = mergeAndPrune(h1,h2);
        return h;
    }
    
	public synchronized QueryResult queryResult(String knBase, String query)
	{
        /* Even if no database or repository has been set, facts and rules may have been instantiated dynamically.
         * Only if a database source has been explicitly passed do we set the KB value. Since all queries are run
         * on compiled or dynamic predicates, the presence of a KB value or the lack of it doesn't really matter.
         */
        tempQueryResult = new QueryResult(null, -1);
		if(!(knBase.equals("") || knBase.equals(getKB())))
		{
			/*Query kbq = new Query("consult('" + knBase + "')");
            boolean hasSoln = kbq.hasSolution();
            kbq.close();
			if(!hasSoln)
				return new QueryResult(null,-1);*/
            try{
                if(!(consultAndExpand(knBase)))
                    return new QueryResult(null,-1);
            } catch(Exception e) {e.printStackTrace();}
            /* The first file we set as KB must remain the KB. This is essentially a hack to
             * let 'localPolicy' remain as KB and guard against other consulted files such
             * as 'reqFile' becoming the KB.
             */
            if((getKB()).equals(""))
                setKB(knBase);
		}
		/*if((getKB()).equals(""))
		    return new QueryResult(null,-1);*/
        
        // Query is empty because this function was called only for the purpose of 'consult'ing a database.
        // Return true for an empty query.
        if(query.equals(""))
        {
            tempQueryResult = new QueryResult(null, 0);
            return new QueryResult(null,0);
        }
        
        // First check if the clause that is being queried for exists (or is defined)
        String f = "FUNCTORqueryResult";
        String a = "ARITYqueryResult";
        Query funct = new Query("functor((" + query + ")," + f + "," + a + ")");
        String functor = (funct.oneSolution().get(f)).toString();   // There'll always be exactly one solution
        funct.close();
        /*if(!functor.equals("','") && !functor.equals("=") && !functor.equals("clause") && !functor.equals("functor")
                && !functor.equals("predicate_property") && !functor.equals("term_variables")
                && !functor.equals("abolish") && !functor.equals("assert") && !functor.equals("retract")
                && !functor.equals("Unipred") && !functor.equals("unify_with_occurs_check")
                && !functor.equals("true") && !functor.equals("false") && !functor.equals("arg"))*/
        if(!builtInPredicate(functor))
        {
            if(Util.textToTerm(query) instanceof Variable)
                return new QueryResult(null, -1);
            String b = "BODYqueryResult";
            Query check = new Query("clause((" + query + ")," + b + ")");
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
                if(!(Util.textToTerm(term) instanceof Variable))
                {
                    Query fterm = new Query("functor((" + term + ")," + f + "," + a + ")");
                    Hashtable hfterm = fterm.oneSolution();
                    if(hfterm == null)
                        continue;
                    String fname = (hfterm.get(f)).toString();   // There'll always be exactly one solution
                    fterm.close();
                    /*if(!fname.equals("=") && !fname.equals("clause") && !fname.equals("functor")
                            && !fname.equals("predicate_property") && !fname.equals("term_variables")
                            && !fname.equals("abolish") && !fname.equals("assert") && !fname.equals("retract")
                            && !fname.equals("Unipred") && !fname.equals("unify_with_occurs_check")
                            && !functor.equals("true") && !functor.equals("false") && !functor.equals("arg"))*/
                    if(!builtInPredicate(fname))
                    {
                        String b = "BODYqueryResult";
                        Query check = new Query("clause((" + term + ")," + b + ")");
                        Hashtable[] checkSol = check.allSolutions();
                        check.close();
                        if(checkSol.length == 0)
                            return new QueryResult(checkSol, -1);
                    }
                }
            }
        }
        
        // Error catching: especially when a conjunct clause is queried, one or more of whose components may
        // be an undefined predicate
        if(negotiating) loadTemporaryPredicates(query);
        
        /*//Testing efficiency by breaking up the conjunct
        if(functor.equals("','"))
        {
            QueryResult bctest = new QueryResult();
            Vector vob = getTokens((Compound) Util.textToTerm(query));
            int obsize = vob.size();
            boolean qseparate = true;
            for(int obi=0;obi<obsize;obi++)
            {
                String obis = vob.elementAt(obi).toString();
                String obisp = ((Compound) Util.textToTerm(obis)).name();
                if(builtInPredicate(obisp) || modifierPredicate(obisp) || lowLevelPredicate(obisp))
                {
                    qseparate = false;
                    break;
                }
            }
            if(qseparate)
            {
                String e = "ERRORTRAPqueryResult";
                for(int obi=0;obi<obsize;obi++)
                {
                    Query vq = new Query("catch((" + vob.elementAt(obi) + ")," + e + ",fail)");
                    Hashtable results[] = vq.allSolutions();
                    QueryResult vqr = new QueryResult();
                    if(results.length == 0)
                        vqr = new QueryResult(null,-1);
                    else
                    {
                        for(int i=0;i<results.length;i++)   // Remove the error trapping variable
                            results[i].remove(e);
                        results = sortAndPrune(results);
                        if(results[0].size() == 0)
                            vqr = new QueryResult(results,0);
                        else
                            vqr = new QueryResult(results,results.length);
                    }
                    bctest = bctest.union(vqr);
                }
                if(negotiating) unloadTemporaryPredicates(query);
                tempQueryResult = new QueryResult(bctest.result, bctest.count);
                return bctest;
            }
        }
        //End Testing efficiency by breaking up the conjunct*/
        
        String origQuery = new String(query);
        
        // Testing purposes
        String negTest = SpherePrefs.getProperty("NegotiationTesting");
        if(negTest != null && negTest.equals("on"))
        {
			if(!getKB().equals(""))
			{
	        	Compound coq = (Compound) Util.textToTerm(origQuery);
	        	if(coq.name().equals("assert"))
	        	{
	        		String cass = coq.arg(1).toString();
	        		origQuery = "assert((" + cass + "),RefQR)";
	        		query = origQuery;
	        	}
			}
        }
        
        String e = "ERRORTRAPqueryResult";
        query = "catch((" + query + ")," + e + ",fail)";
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
        if(negotiating) unloadTemporaryPredicates(origQuery);
		
		// Failed
		if(qResult.length == 0)
		{
		    tempQueryResult = new QueryResult(qResult, -1);
			return new QueryResult(qResult, -1);
		}
        
        // Testing purposes
        if(negTest != null && negTest.equals("on"))
        {
			if(!getKB().equals(""))
			{
	        	Compound coq = (Compound) Util.textToTerm(origQuery);
	        	if(coq.name().equals("assert"))
	        	{
	        		if(qResult[0].containsKey("RefQR"))
	        		{
	        			long ref = Long.parseLong(qResult[0].get("RefQR").toString());
	        			if(!addedClauseReferences.contains(ref))
	        				addedClauseReferences.addElement(ref);
	        		}
	        	}
			}
        }
        		
		// Succeeded
        for(int i=0;i<qResult.length;i++)       // Remove the error trapping variable
            qResult[i].remove(e);
		
        //Check for duplicate entries. Suppress duplicates if found.
        Vector newQ = new Vector(0,1);
        //newQ.addElement(qResult[0].clone());
        Vector<Hashtable> qresults = new Vector<Hashtable>(0,1);
        qResult = sortAndPrune(qResult);
        for(int i=0;i<qResult.length;i++)
            qresults.addElement(qResult[i]);
        newQ = qresults;
        /*for(int i=0;i<qResult.length;i++)
            qresults.addElement(qResult[i]);
        for(int i=0;i<qresults.size();i++)
        {
            Hashtable nextI = qresults.elementAt(i);
            for(int j=i+1;j<qresults.size();j++)
            {
                Hashtable nextJ = qresults.elementAt(j);
                if(identicalMappings(nextI,nextJ))
                {
                    qresults.remove(j);
                    j--;
                }
            }
        }*/
        /*for(int i=1;i<qResult.length;i++)
        {
            Hashtable nextI = qResult[i];
            boolean flag = true;
            for(int j=0;j<i;j++)
            {
                if(identicalMappings(nextI,qResult[j]))
                {
                    flag = false;
                    break;
                }
            }
            if(flag)
                newQ.addElement(nextI.clone());
        }*/
        
        qResult = new Hashtable[newQ.size()];
        for(int i=0;i<newQ.size();i++)
            qResult[i] = (Hashtable) newQ.elementAt(i);
        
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
	public synchronized Vector computePolicies(String kb, String head)
	{
		if(!kb.equals("") && !kb.equals(getKB()))
		{
			/*Query kbq = new Query("consult('" + kb + "')");
            boolean hasSoln = kbq.hasSolution();
            kbq.close();
			if(!hasSoln)
				return null;*/
            try{
                if(!(consultAndExpand(kb)))
                        return null;
            } catch(Exception e) {e.printStackTrace();}
            if((getKB()).equals(""))
                setKB(kb);
		}
		
		Vector clause;
        String b = "BcomputePolicies";
		String sq = "clause((" + head + ")," + b + ")";
        Hashtable ht[] = (queryResult("",sq)).result;
		clause = new Vector(0,1);
		Vector temp;
		// Implicit assumption that tail is CNF of ground terms; modify this later
		for(int i=0;i<ht.length;i++)
		{
            Object o = ht[i].get(b);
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
        /* Earlier thought: If there are no variables in 'uni', the result is vacuously true
         * But this will not return the correct value in all cases.
         * If the purpose is to make sure that 'pred' contains some relevant variables we are
         *    interested in, then the vacuously true result does not hold. This occurs in the
         *    counter-requests generation method where we are trying to find support predicates.
         *    No relevant variables should imply that 'pred' is not a support predicate.
         * If we are interested in ensuring that pred does NOT contain any of these variables,
         *    the vacuously true result holds. This occurs in the 'dominatesTerm(String,String)
         *    method, but the method call there ensures that 'uni' is never empty.
        if(uni.size() == 0)
            return true;*/
		String sq = "term_variables(("+pred+"),LISTcontainsVars)";
        Query q = new Query(sq);
        Hashtable h = q.oneSolution();
		/*QueryResult qr = queryResult("",sq);
		if(qr.count <= 0)
			return false;*/
		Enumeration e = uni.keys();
		for(int i=0;i<uni.size();i++)
		{
			String skey = (e.nextElement()).toString();
			if(soln == null)
			{
                //if(qr.result[0].containsKey(skey))
				if(h.containsKey(skey))
					return true;
			}
			else
			{
				if(!soln.containsKey(skey))
					continue;
				String sval = (soln.get(skey)).toString();
                //if(qr.result[0].containsKey(sval))
				if(h.containsKey(sval))
					return true;
			}
		}
		return false;
	}
	
    /* Return the list of variables present in a String
     */
    public Vector variables(String pred)
    {
        String sq = "term_variables(("+pred+"),LISTvariables)";
        Query q = new Query(sq);
        Hashtable h = q.oneSolution();
        /*QueryResult qr = queryResult("",sq);
        if(qr.count <= 0)
            return new Vector(0,1);
        Enumeration e = qr.result[0].keys();*/
        Enumeration e = h.keys();
        Vector v = new Vector(0,1);
        while(e.hasMoreElements())
        {
            Object o = e.nextElement();
            if(!o.equals("LISTvariables"))
                v.addElement(o);
        }
        return v;
    }
    
	public synchronized String unify(String pred, Hashtable uni, Hashtable soln)
	{
        if(uni == null)
            return pred;
		if(soln == null)	// No need to unify 'uni' and 'soln'
		{
			Enumeration e = uni.keys();
			String uniquer = "Unipred=(" + pred + ")";
			for(int i=0;i<uni.size();i++)
			{
				String skey = (e.nextElement()).toString();
				String sval = (uni.get(skey)).toString();
				uniquer = uniquer + "," + skey + "= " + sval;
			}
			QueryResult qr = queryResult("",uniquer);
			if(qr.count <= 0)
				return null;
            Vector vars = new Vector(0,1);
            Enumeration eqres = (tempQueryResult.result[0]).keys();
            while(eqres.hasMoreElements())
            {
                String s = (eqres.nextElement()).toString();
                String sv = ((tempQueryResult.result[0]).get(s)).toString();
                if(!s.equals("Unipred") && (Util.textToTerm(sv)).isVariable())
                {
                    if(uni.containsKey(s))
                        if(!s.equals(uni.get(s).toString()) && Util.textToTerm(uni.get(s).toString()).isVariable())
                            continue;
                    vars.add(s);
                }
            }
            String ret = replaceVars((qr.result[0].get("Unipred")).toString(),tempQueryResult.result[0],vars);
			//return (qr.result[0].get("Unipred")).toString();
            return ret;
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
					uniquer = uniquer + "," + sval + "= " + (uni.get(skey)).toString();
				}
				else
				{
					sval = (uni.get(skey)).toString();
					uniquer = uniquer + "," + skey + "= " + sval;
				}
			}
			QueryResult qr = queryResult("",uniquer);
			if(qr.count <= 0)
				return null;
            Vector vars = new Vector(0,1);
            Enumeration eqres = (tempQueryResult.result[0]).keys();
            while(eqres.hasMoreElements())
            {
                String s = (eqres.nextElement()).toString();
                String sv = ((tempQueryResult.result[0]).get(s)).toString();
                if(!s.equals("Unipred") && (Util.textToTerm(sv)).isVariable())
                {
                    if(uni.containsKey(s))
                        if(!s.equals(uni.get(s).toString()) && Util.textToTerm(uni.get(s).toString()).isVariable())
                            continue;
                    vars.add(s);
                }
            }
            String ret = replaceVars((qr.result[0].get("Unipred")).toString(),tempQueryResult.result[0],vars);
            //return (qr.result[0].get("Unipred")).toString();
            return ret;
		}
	}
	
	public synchronized String unifyReverse(String pred, Hashtable uni, Hashtable soln)
	{
		return null;
	}
	
	/* Separate components of a Compound Term.
	 * Assume for now that all operators are AND (or ,).
	 * Later on I will add support for mized AND-OR (both , and ;).
	 * 
	 * Here every compound must be of the form AND(X,Y), so get individual tokens recursively.
	 */
    //protected synchronized Vector getTokens(Term c)
	public synchronized Vector getTokens(Term c)
	{
		Vector v = new Vector(0,1);
        if(!(c instanceof Compound))
        {
            v.addElement(c);
            return v;
        }
        String f = "FUNCTORgetTokens";
        String a = "AritygetTokens";
		String q = "functor((" + c.toString() + ")," + f + "," + a + ")";
        Query qq = new Query(q);
        Hashtable qr[] = qq.allSolutions();
        if(qr == null || qr.length == 0)
        {
            v.addElement(c);
            return v;
        }
        String functor = qr[0].get(f).toString();
		if(functor.equals("','"))
		{
			Vector v1;
			for(int i=0;i<c.arity();i++)
			{
                Object o = c.arg(i+1);
                if(o instanceof Compound)
                {
    				v1 = (Vector)((getTokens((Compound)(c.arg(i+1)))).clone());
    				v.addAll(v1);
                }
                else
                {
                    Vector v2 = new Vector(0,1);
                    v2.addElement(o);
                    v.addAll(v2);
                }
			}
		}
		else
			v.addElement(c);
		return v;
	}

	String removeWhiteSpaces(String s)
	{
	    // Check only for spaces, tabs, and newlines.
	    String ret = "";
	    char c[] = new char[1];
        char prev = ' ';
        boolean withinConstant = false;
	    for(int i=0;i<s.length();i++)
	    {
	        c[0] = s.charAt(i);
	        if((c[0] != ' ' && c[0] != '\t' && c[0] != '\n') || withinConstant)
	            ret = ret + new String(c);
            if(c[0] == '\'' && prev != '\\')
            {
                if(withinConstant)
                    withinConstant = false;
                else
                    withinConstant = true;
            }
            prev = c[0];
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
        ret = StringOps.replace(ret, "("+ns+")","("+os+")");
        ret = StringOps.replace(ret, "("+ns+",","("+os+",");
        ret = StringOps.replace(ret, ","+ns+")",","+os+")");
        ret = StringOps.replace(ret, ","+ns+",",","+os+",");
        if(ret.startsWith(ns+","))
            ret = os + "," + ret.substring(ns.length()+1,ret.length());
        if(ret.endsWith(","+ns))
            ret = ret.substring(0,ret.length()-ns.length()-1) + "," + os;
        return ret;
	}
	
    /* Replace all VARIABLES occurring in pred that occur in 'pred' that are also keys in 'map',
     * and are also present in 've'.
     * If the mapped value in the Hashtable 'map' is not a VARIABLE, don't replace it, because that
     * would result in the change of the term itself.
     */
	String replaceVars(String pred, Hashtable map, Vector ve)
	{
	    String npred = removeWhiteSpaces(pred);
	    Enumeration e = map.keys();
	    while(e.hasMoreElements())
	    {
	        String k = (e.nextElement()).toString();
            String v = (map.get(k)).toString();
            Term vterm = Util.textToTerm(v);
            if(!vterm.isVariable())
                continue;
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
	public synchronized Vector getValidOptions(String kb, String head, Hashtable unifier)
	{
		// unifier key is always a variable, and data is always a logical constant
		if(!kb.equals("") && !kb.equals(getKB()))
		{
			/*Query kbq = new Query("consult('" + kb + "')");
            boolean hasSoln = kbq.hasSolution();
            kbq.close();
			if(!hasSoln)
				return null;*/
            try{
                if(!(consultAndExpand(kb)))
                    return null;
            } catch(Exception e) {e.printStackTrace();}
            if((getKB()).equals(""))
                setKB(kb);
		}
		
		Vector clause;
		Vector temp;
        String b = "BgetValidOptions";
		String sq = "clause((" + head + ")," + b + ")";
        Hashtable ht[] = (queryResult("",sq)).result;
		clause = new Vector(0,1);
		// Implicit assumption that tail is CNF of ground terms; modify this later
		for(int i=0;i<ht.length;i++)
		{
			Object o = ht[i].get(b);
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
						//String testQuery = substID(uPred);
                        String testQuery = unify(uPred,unifier,null);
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
	
    synchronized String getGlobals(String pred, Hashtable unifier, Hashtable real, boolean dummyBinding)
    {   // If all of the variables in 'pred' are 'unifier' keys, and 'pred' is global,
        // return unified 'pred', else recurse on 'pred' till leaf clauses.
        //System.out.println("PolicyEngine: getGlobals: " + pred + " ;; " + unifier + " ;; " + real + " ;; " + dummyBinding);
        if(builtInPredicate(getPredName(pred)))
            return null;
        String sq = "term_variables(("+pred+"),LISTgetGlobals)";
        Query q = new Query(sq);
        if(!q.hasSolution())
            return null;
        Hashtable h = q.oneSolution();
        if(h.size() <= 1)   // 'pred' doesn't contain any variables
            return null;
        Enumeration e = h.keys();
        /*QueryResult qr = queryResult("",sq);
        if(qr.count <= 0)
            return null;
        if(qr.result[0].size() == 1)    // 'pred' doesn't contain any variables
            return null;
        Enumeration e = (qr.result[0]).keys();*/
        while(e.hasMoreElements())
        {
            String key = (e.nextElement()).toString();
            if(key.equals("LISTgetGlobals"))
                continue;
            if(!(unifier.containsKey(key)))
                return null;    // Do we want to test for the negative or the positive?????
        }
        if(global(pred,""))
        {   // 'unifier' contains all relevant inherited bindings, obfuscating local constants
            String glob = unify(pred,unifier,null);
            return glob;
        }
        // Get clauses for pred, replace variables and recurse.
        sq = "clause((" + pred + "),BgetGlobals)";
        //qr = queryResult("",sq);
        QueryResult qr = queryResult("",sq);
        String ret = "";
        for(int i=0;i<qr.count;i++)
        {
            Object body = qr.result[i].get("BgetGlobals");
            if(body.getClass() != (new Compound("",new Term[1])).getClass())
                continue;
            
            // Replacing changed variable names with old ones
            /*Vector vs = new Vector(0,1);
            Enumeration hk = qr.result[i].keys();
            while(hk.hasMoreElements())
            {
                String s = (hk.nextElement()).toString();
                if(!s.equals("B"))
                    vs.add(s);
            }
            
            String ostring = replaceVars(body.toString(),qr.result[i],vs);*/
            String ostring = replaceOldVarsAfterSubst(body.toString(),qr.result[i],"BgetGlobals");
            if(!dummyBinding)
            {
                QueryResult testbody = queryResult("",unify(ostring,real,null));
                if(testbody.count < 0)
                    continue;
            }
            body = Util.textToTerm(ostring);
            Vector tok = getTokens((Compound)body);
            for(int j=0;j<tok.size();j++)
            {
                String rv = getGlobals((tok.elementAt(j)).toString(),unifier,real,dummyBinding);
                if(rv != null)
                    if(ret.equals(""))
                        ret = rv;
                    else
                        ret = ret + Constants.DELIM + rv;
            }
        }
        if(ret.equals(""))
            return null;
        else
            return ret;
    }
    
    synchronized Vector getGlobalSupportVector(String pred, Hashtable unifier, Hashtable real, boolean provable)
    {
        /* If any variable in 'pred' is a 'unifier' key, and 'pred' is global,
         * return unified 'pred', else recurse on 'pred' till leaf clauses.
         */
        if(builtInPredicate(getPredName(pred)))
            return new Vector(0,1);
            //return null;
        String sq = "term_variables(("+pred+"),LISTgetGlobalSupports)";
        Query q = new Query(sq);
        if(!q.hasSolution())
            return new Vector(0,1);
            //return null;
        Hashtable h = q.oneSolution();
        if(h.size() <= 1)   // 'pred' doesn't contain any variables
            return new Vector(0,1);
            //return null;
        Enumeration e = h.keys();
        /*QueryResult qr = queryResult("",sq);
        if(qr.count <= 0)
            return null;
        if(qr.result[0].size() == 1)    // 'pred' doesn't contain any variables
            return null;
        Enumeration e = (qr.result[0]).keys();*/
        boolean found = false;
        while(e.hasMoreElements())
        {
            String key = (e.nextElement()).toString();
            if(key.equals("LISTgetGlobalSupports"))
                continue;
            if(unifier.containsKey(key))
            {
                found = true;
                break;
            }
        }
        /* If 'pred' doesn't contain any variable of interest, so there's no point attaching it
         * to a request predicate
         */
        if(!found)
            return new Vector(0,1);
            //return null;
        if(global(pred,""))
        {   // 'unifier' contains all relevant inherited bindings, obfuscating local constants
            String glob = unify(pred,unifier,null);
            
            // Testing purposes
            String negTest = SpherePrefs.getProperty("NegotiationTesting");
            if(negTest != null && negTest.equals("on"))
                numNodesExamined++;
            
            Vector vret = new Vector(0,1);
            vret.addElement(glob);
            return vret;
            //return glob;
        }
        // Get clauses for pred, replace variables and recurse.
        sq = "clause((" + pred + "),BgetGlobalSupports)";
        //qr = queryResult("",sq);
        QueryResult qr = queryResult("",sq);
        String ret = "";
        Vector vret = new Vector(0,1);
        for(int i=0;i<qr.count;i++)
        {
            Object body = qr.result[i].get("BgetGlobalSupports");
            if(body.getClass() != (new Compound("",new Term[1])).getClass())
                continue;
            
            // Replacing changed variable names with old ones
            String ostring = replaceOldVarsAfterSubst(body.toString(),qr.result[i],"BgetGlobalSupports");
            body = Util.textToTerm(ostring);
            Vector tok = getTokens((Compound)body);
            
            // Testing purposes
            String negTest = SpherePrefs.getProperty("NegotiationTesting");
            if(negTest != null && negTest.equals("on"))
                numNodesExamined++;
            
            if(provable)
            {
                /* If this root of this subtree was provable when it was added to the
                 * support predicate list (in the calling method), then we need to
                 * test for the provability of the bodies of all clauses that can be generated
                 * from this predicate.
                 * Otherwise we just collect all the global predicates we can irrespective of provability.
                 */ 
                QueryResult testbody = queryResult("",unify(ostring,real,null));
                if(testbody.count < 0)
                    continue;
            }
            
            Vector cret = new Vector(0,1);
            for(int j=0;j<tok.size();j++)
            {
                //String rv = getGlobalSupports((tok.elementAt(j)).toString(),unifier,real,provable);
                Vector vrv = getGlobalSupportVector((tok.elementAt(j)).toString(),unifier,real,provable);
                /*if(rv != null)
                    if(ret.equals(""))
                        ret = rv;
                    else
                        ret = ret + Constants.DELIM + rv;*/
                if(cret.isEmpty())
                    cret = (Vector) vrv.clone();
                else
                {
                    Vector cretn = new Vector(0,1);
                    for(int vi=0;vi<cret.size();vi++)
                    {
                        String cvi = cret.elementAt(vi).toString();
                        for(int vj=0;vj<vrv.size();vj++)
                        {
                            String cvj = vrv.elementAt(vj).toString();
                            cretn.addElement(cvi + Constants.DELIM + cvj);
                        }
                    }
                    cret = cretn;
                }
            }
            if(!cret.isEmpty())
                vret.addAll(cret);
        }
        /*if(ret.equals(""))
            return null;
        else
            return ret;*/
        return vret;
    }
    
    synchronized String getGlobalSupports(String pred, Hashtable unifier, Hashtable real, boolean provable)
    {
        /* If any variable in 'pred' is a 'unifier' key, and 'pred' is global,
         * return unified 'pred', else recurse on 'pred' till leaf clauses.
         */
        if(builtInPredicate(getPredName(pred)))
            return null;
        String sq = "term_variables(("+pred+"),LISTgetGlobalSupports)";
        Query q = new Query(sq);
        if(!q.hasSolution())
            return null;
        Hashtable h = q.oneSolution();
        if(h.size() <= 1)   // 'pred' doesn't contain any variables
            return null;
        Enumeration e = h.keys();
        /*QueryResult qr = queryResult("",sq);
        if(qr.count <= 0)
            return null;
        if(qr.result[0].size() == 1)    // 'pred' doesn't contain any variables
            return null;
        Enumeration e = (qr.result[0]).keys();*/
        boolean found = false;
        while(e.hasMoreElements())
        {
            String key = (e.nextElement()).toString();
            if(key.equals("LISTgetGlobalSupports"))
                continue;
            if(unifier.containsKey(key))
            {
                found = true;
                break;
            }
        }
        /* If 'pred' doesn't contain any variable of interest, so there's no point attaching it
         * to a request predicate
         */
        if(!found)
            return null;
        if(global(pred,""))
        {   // 'unifier' contains all relevant inherited bindings, obfuscating local constants
            String glob = unify(pred,unifier,null);
            
            // Testing purposes
            String negTest = SpherePrefs.getProperty("NegotiationTesting");
            if(negTest != null && negTest.equals("on"))
                numNodesExamined++;
            
            return glob;
        }
        // Get clauses for pred, replace variables and recurse.
        sq = "clause((" + pred + "),BgetGlobalSupports)";
        //qr = queryResult("",sq);
        QueryResult qr = queryResult("",sq);
        String ret = "";
        for(int i=0;i<qr.count;i++)
        {
            Object body = qr.result[i].get("BgetGlobalSupports");
            if(body.getClass() != (new Compound("",new Term[1])).getClass())
                continue;
            
            // Replacing changed variable names with old ones
            String ostring = replaceOldVarsAfterSubst(body.toString(),qr.result[i],"BgetGlobalSupports");
            body = Util.textToTerm(ostring);
            Vector tok = getTokens((Compound)body);
            
            // Testing purposes
            String negTest = SpherePrefs.getProperty("NegotiationTesting");
            if(negTest != null && negTest.equals("on"))
                numNodesExamined++;
            
            if(provable)
            {
                /* If this root of this subtree was provable when it was added to the
                 * support predicate list (in the calling method), then we need to
                 * test for the provability of the bodies of all clauses that can be generated
                 * from this predicate.
                 * Otherwise we just collect all the global predicates we can irrespective of provability.
                 */ 
                QueryResult testbody = queryResult("",unify(ostring,real,null));
                if(testbody.count < 0)
                    continue;
            }
            
            for(int j=0;j<tok.size();j++)
            {
                String rv = getGlobalSupports((tok.elementAt(j)).toString(),unifier,real,provable);
                if(rv != null)
                    if(ret.equals(""))
                        ret = rv;
                    else
                        ret = ret + Constants.DELIM + rv;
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
	 * at one level, in order to figure out the correct (or leaf) requests.
	 */
	public synchronized Vector getValidOptionsRecursively_old(String kb, String head, Hashtable unifier, String parent,
            Vector pSupport, Hashtable pVars)
	{
		// unifier key is always a variable, and data is always a logical constant
		if(!kb.equals("") && !kb.equals(getKB()))
		{
			/*Query kbq = new Query("consult('" + kb + "')");
            boolean hasSoln = kbq.hasSolution();
            kbq.close();
			if(!hasSoln)
				return null;*/
            try{
                if(!(consultAndExpand(kb)))
                    return null;
            } catch(Exception e) {e.printStackTrace();}
            if((getKB()).equals(""))
                setKB(kb);
		}
		
		Vector clause;
		Vector temp;
		//Hashtable comp = new Hashtable();
        String b = "BgetValidOptionsRecursively_old";
		String sq = "clause((" + head + ")," + b + ")";
        Hashtable ht[] = (queryResult("",sq)).result;
		clause = new Vector(0,1);
		// Implicit assumption that tail is CNF of ground terms; modify this later
		for(int i=0;i<ht.length;i++)
		{
			//comp = compose(ht[i],unifier);
			Object o = ht[i].get(b);
			
            // Replacing changed variable names with old ones
			Vector vs = new Vector(0,1);
			Enumeration hk = ht[i].keys();
			while(hk.hasMoreElements())
			{
			    String s = (hk.nextElement()).toString();
			    if(!s.equals(b))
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
						//String testQuery = substID(uPred);
                        String testQuery = unify(uPred,unifier,null);
						//System.out.println(uPred+" : "+testQuery);
						Vector child = null;
                        
                        // Get list of variables in 'pred' AND in 'altPred'
                        Hashtable rem = new Hashtable();
                        Hashtable complement_rem = new Hashtable();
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
                            else
                                complement_rem.put(k,qres.get(k));
                        }
                        Vector pass = new Vector(0,1);
                        if(pSupport != null)
                            pass.addAll(pSupport);
                        for(int ai=0;ai<altTokens.size();ai++)
                        {
                            String salt = altTokens.elementAt(ai).toString();
                            salt = unify(salt,complement_rem,null);
                            vvar = new Vector(0,1);
                            hkvar = (tempQueryResult.result[0]).keys();
                            while(hkvar.hasMoreElements())
                            {
                                String s = (hkvar.nextElement()).toString();
                                String sv = ((tempQueryResult.result[0]).get(s)).toString();
                                if(!s.equals("Unipred") && (Util.textToTerm(sv)).isVariable())
                                    vvar.add(s);
                            }
                            salt = replaceVars(salt,tempQueryResult.result[0],vvar);
                            pass.addElement(salt);
                            //pass.addAll(altTokens);
                        }
                        // Add vars to 'rem' as necessary, based on relevent variables from 'parent'
                        if(parent != null)
                        {
                            String bod = "BODYgetValidOptionsRecursively_old2";
                            QueryResult pqr = queryResult("","clause((" + parent + ")," + bod + ")");
                            for(int pqri=0;pqri<pqr.count;pqri++)
                            {
                                Object po = (pqr.result[pqri]).get(bod);
                                if(po.getClass() != (new Compound("",new Term[1])).getClass())
                                    continue;
                                // Just testing to see if the clause bodies unify, which SHOULD be the case.
                                QueryResult peq = queryResult("","(" + o.toString() + ")=(" + po.toString() + ")");
                                if(peq.count >= 0)
                                {
                                    // Replacing changed variable names with old ones
                                    Vector pvs = new Vector(0,1);
                                    Enumeration phk = (pqr.result[pqri]).keys();
                                    while(phk.hasMoreElements())
                                    {
                                        String s = (phk.nextElement()).toString();
                                        if(!s.equals(bod))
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
							    //child = getValidOptionsRecursively_old(kb,uPred,tcomp);
                                child = getValidOptionsRecursively_old(kb,uPred,unifier,pred,pass,rem);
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
                                    String rv = getGlobals(token, rem, null, false);
                                    if(rv != null)
                                    {
                                        if(support.equals(""))
                                            support = rv;
                                        else
                                            support = support + Constants.DELIM + rv;
                                    }
                                }
                                //System.out.println("SUPPORT: " + support);
                                
                                Vector ch = new Vector(0,1);
    						    ch.addElement(uPred + Constants.DELIM + support);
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

    private String replaceOldVarsAfterSubst(String str, Hashtable subst, String exclusion)
    {
        // Replacing changed variable names with old ones
        Vector vs = new Vector(0,1);
        Enumeration hk = subst.keys();
        while(hk.hasMoreElements())
        {
            String s = (hk.nextElement()).toString();
            if(!s.equals(exclusion))
                vs.add(s);
        }
        
        return replaceVars(str,subst,vs);
    }
    
    public synchronized Vector getValidOptionsRecursively_old2(String kb, String head, Hashtable unifier, Hashtable realBind, String parent,
            Vector pSupport, Hashtable pVars, boolean inheritedDummy)
    {
        // unifier key is always a variable, and data is always a logical constant
        if(!kb.equals("") && !kb.equals(getKB()))
        {
            try{
                if(!(consultAndExpand(kb)))
                    return null;
            } catch(Exception e) {e.printStackTrace();}
            if((getKB()).equals(""))
                setKB(kb);
        }
        
        Vector clause;
        Vector temp;
        String b = "BgetValidOptionsRecursively_old2";
        String sq = "clause((" + head + ")," + b + ")";
        Hashtable ht[] = (queryResult("",sq)).result;
        clause = new Vector(0,1);
        // Implicit assumption that tail is CNF of ground terms; modify this later
        for(int i=0;i<ht.length;i++)
        {
            Object o = ht[i].get("b");
            if(o.getClass() != (new Compound("",new Term[1])).getClass())
                continue;

            String ostring = replaceOldVarsAfterSubst(o.toString(),ht[i],b);
            //String ostring = replaceVars(o.toString(),ht[i],vs);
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
            
            // Compute bindings from only those predicates in the body of the policy that are satisfiable
            String altTokensSatisfiable = "";
            for(int j=0;j<altTokens.size();j++)
            {
                String nextAlt = altTokens.elementAt(j).toString();
                QueryResult nqr = queryResult("",nextAlt);
                if(nqr.count >= 0)
                {
                    if(!(altTokensSatisfiable.equals("")))
                        altTokensSatisfiable = altTokensSatisfiable + ",";
                    altTokensSatisfiable = altTokensSatisfiable + nextAlt;
                }
            }
            Hashtable[] altSatBinding = new Hashtable[0];
            if(!(altTokensSatisfiable.equals("")))
                altSatBinding = (queryResult("","(" + altTokensSatisfiable + ")")).result;
            Hashtable altSatVars = new Hashtable();
            if(altSatBinding.length > 0)
                altSatVars = (Hashtable) altSatBinding[0].clone();
            Hashtable dummyVars = new Hashtable();
            
            // Compute dummy bindings, a hashtable where every value is equal to the key
            Query qatv = new Query("term_variables(("+altPred+"),LISTgetValidOptionsRecursively_old2)");
            Hashtable hatv = qatv.oneSolution();
            Enumeration eAltVars = hatv.keys();
            /*QueryResult altTermVars = queryResult("","term_variables(("+altPred+"),List)");
            Enumeration eAltVars = (altTermVars.result[0]).keys();*/
            Hashtable defaultVars = new Hashtable();
            while(eAltVars.hasMoreElements())
            {
                String key = (eAltVars.nextElement()).toString();
                if(key.equals("getValidOptionsRecursively_old2"))
                    continue;
                defaultVars.put(key,key);
                if(!altSatVars.containsKey(key))
                    dummyVars.put(key,key);
            }
            Hashtable[] defaultVarBindings = new Hashtable[altSatBinding.length];
            for(int j=0;j<altSatBinding.length;j++)
            {
                defaultVarBindings[j] = (Hashtable) (defaultVars.clone());
                defaultVarBindings[j].putAll(altSatBinding[j]);
            }
            if(altSatBinding.length == 0)
            {
                defaultVarBindings = new Hashtable[1];
                defaultVarBindings[0] = (Hashtable) (defaultVars.clone());
            }
            boolean dummyBindingAdded = false;
            int dummyBindingStart = qr.count;
            if(dummyBindingStart < 0)
                dummyBindingStart = 0;
            if(qr.count < 0)
            {
                //qr.add(defaultVars);
                for(int j=0;j<defaultVarBindings.length;j++)
                    qr.add(defaultVarBindings[j]);
                dummyBindingAdded = true;
            }
            
            if(qr.count < 0)
                continue;
            for(int qrcount=0;qrcount < qr.count || ((qr.count == 0) && (qrcount == 0));qrcount++)
            {
                Vector v = null;
                //int qrcount = 0;
                Hashtable qres = (Hashtable)((qr.result[qrcount]).clone());
                //System.out.println("HERE 1: " + head + " ; " + o + " ; " + qres + " ; " + realBind);
                if(realBind!=null)
                {
                    Enumeration rbkeys = realBind.keys();
                    boolean rbflag = true;
                    while(rbkeys.hasMoreElements())
                    {
                        String rbkey = (rbkeys.nextElement()).toString();
                        //System.out.println("KEY = " + rbkey);
                        if(!(qres.containsKey(rbkey)))
                            continue;
                        String v1 = (qres.get(rbkey)).toString();
                        //System.out.println("V1 = " + v1);
                        String v2 = (realBind.get(rbkey)).toString();
                        if(!(v1.equals(v2)))
                        {
                            rbflag = false;
                            break;
                        }
                    }
                    if(!rbflag)
                        continue;
                }
                //System.out.println("HERE 2: " + head + " ; " + o + " ; " + qres + " ; " + realBind);
                //Hashtable tcomp = new Hashtable();
                
                // A more general unifier of 'qres' that does not contain local names for values
                Hashtable mgqres = new Hashtable();
                Enumeration mge = qres.keys();
                Hashtable realBinding = new Hashtable();
                while(mge.hasMoreElements())
                {
                    String mkey = mge.nextElement().toString();
                    String mval = qres.get(mkey).toString();
                    if(global(mval,""))
                        mgqres.put(mkey,mval);
                    else
                        mgqres.put(mkey,mkey);
                }
                realBinding = (Hashtable) qres.clone();
                qres = (Hashtable) mgqres.clone();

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

                        //tcomp = compose(tempQueryResult.result[0],comp);
                        //String testQuery = substID(uPred);
                        String testQuery = unify(uPred,unifier,null);
                        //System.out.println(uPred+" : "+testQuery);
                        Vector child = null;
                        
                        // Get list of variables in 'pred' AND in 'altPred'
                        Hashtable rem = new Hashtable();
                        Hashtable complement_rem = new Hashtable();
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
                            else
                                complement_rem.put(k,qres.get(k));
                        }
                        Vector pass = new Vector(0,1);
                        if(pSupport != null)
                            pass.addAll(pSupport);
                        for(int ai=0;ai<altTokens.size();ai++)
                        {
                            String salt = altTokens.elementAt(ai).toString();
                            salt = unify(salt,complement_rem,null);
                            pass.addElement(salt);
                            //pass.addAll(altTokens);
                        }
                        // Add vars to 'rem' as necessary, based on relevent variables from 'parent'
                        if(parent != null)
                        {
                            String bod = "BODYgetValidOptionsRecursively_old2";
                            QueryResult pqr = queryResult("","clause((" + parent + ")," + bod + ")");
                            for(int pqri=0;pqri<pqr.count;pqri++)
                            {
                                Object po = (pqr.result[pqri]).get(bod);
                                if(po.getClass() != (new Compound("",new Term[1])).getClass())
                                    continue;
                                // Just testing to see if the clause bodies unify, which SHOULD be the case.
                                QueryResult peq = queryResult("","(" + o.toString() + ")=(" + po.toString() + ")");
                                if(peq.count >= 0)
                                {
                                    String postring = replaceOldVarsAfterSubst(po.toString(),pqr.result[pqri],bod);
                                    Vector pch = getTokens((Compound)(Util.textToTerm(postring)));
                                    String newPred = (pch.elementAt(j)).toString();
                                    // Find vars in pVars that occur in newPred, add them to rem.
                                    Enumeration pve = pVars.keys();
                                    while(pve.hasMoreElements())
                                    {
                                        String var = (pve.nextElement()).toString();
                                        Hashtable pvh = new Hashtable();
                                        pvh.put(var,"");
                                        if(containsVars(newPred,pvh,null) && !rem.containsKey(var))
                                            rem.put(var,pVars.get(var));
                                    }
                                }
                            }
                            for(int passc=0;passc<pSupport.size();passc++)
                                testQuery = testQuery + "," + pSupport.elementAt(passc).toString();
                            testQuery = "(" + testQuery + ")";
                        }
                        
                        if(testQuery != null)
                        {
                            testQuery = unify(testQuery,realBind,null);
                            testQuery = unify(testQuery,realBinding,null);
                            QueryResult test = queryResult("",testQuery);
                            if(!(dummyBindingAdded && (qrcount >= dummyBindingStart)) || !containsVars(testQuery,dummyVars,null))
                            //if(!(dummyBindingAdded && (qrcount == (qr.count - 1))))
                            {
                                //System.out.println("TESTING: " + head + " ; " + testQuery + " ; " + dummyVars + " ; " + realBind);
                                if(test.count >= 0)
                                    continue;
                            }
                            //System.out.println(uPred + " ;; " + tcomp);
                            if(!requestable(uPred,"") && !builtInPredicate(getPredName(uPred)))
                                //child = getValidOptionsRecursively(kb,uPred,tcomp);
                                child = getValidOptionsRecursively_old2(kb,pred,unifier,realBinding,pred,pass,rem,(dummyBindingAdded && (qrcount >= dummyBindingStart)));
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
                                String globStr = "";
                                Vector globVec = new Vector(0,1);
                                for(int tok=0;tok<pass.size();tok++)
                                {
                                    String token = (pass.elementAt(tok)).toString();
                                    // Accumulate support strings for each token, and recurse till leaves if it is not global.
                                    token = unify(token,complement_rem,null);
                                    boolean passFlag;
                                    if(dummyBindingAdded && qrcount >= dummyBindingStart)
                                    //if(dummyBindingAdded && qrcount == (qr.count -1))
                                        passFlag = true;
                                    else
                                        passFlag = false;
                                    String rv = getGlobals(token, rem, realBinding, passFlag);
                                    if(rv != null)
                                    {
                                        if(support.equals(""))
                                        {
                                            support = rv;
                                            globStr = rv;
                                            globVec.addElement(rv);
                                        }
                                        else
                                        {
                                            support = support + Constants.DELIM + rv;
                                            globStr = globStr + "," + rv;
                                            globVec.addElement(rv);
                                        }
                                    }
                                }
                                //System.out.println("SUPPORT: " + support);
                                if(globStr.equals(""))
                                    globStr = "true";
                                globVec = removeDuplicates(globVec);
                                for(int tok=0;tok<globVec.size();tok++)
                                {
                                    if(tok == 0)
                                        support = globVec.elementAt(tok).toString();
                                    else
                                        support = support + Constants.DELIM + globVec.elementAt(tok);
                                }
                                
                                // TEMP: Check for correctness
                                uPred = unify(uPred,rem,null);
                                
                                if(!(dummyBindingAdded && qrcount >= dummyBindingStart))
                                //if(!(dummyBindingAdded && qrcount >= dummyBindingStart) && !inheritedDummy)
                                //if(!(dummyBindingAdded && qrcount == (qr.count -1)))
                                {
                                    QueryResult testGl = queryResult("",globStr);
                                    //System.out.println("Glob STR: " + globStr);
                                    if(testGl.count >= 0)
                                    {
                                        Vector ch = new Vector(0,1);
                                        ch.addElement(uPred + Constants.DELIM + support);
                                        child.addElement(ch);
                                    }
                                }
                                else
                                {
                                    Vector ch = new Vector(0,1);
                                    ch.addElement(uPred + Constants.DELIM + support);
                                    child.addElement(ch);
                                }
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
                        Hashtable sim = (Hashtable) unifier.clone();
                        sim.putAll(qres);
                        sim.putAll(realBinding);
                        if(simulateQuery(head,sim,(Vector)v.elementAt(j)))
                            clause.addElement((Vector)(v.elementAt(j)));
                    }
                }
            }
        }
        clause = minimize(clause);
        return clause;
    }
    
    public Hashtable[] matchingVarBindings(Vector bindings)
    {
        int numArrays = bindings.size();
        if(numArrays < 1)
            return new Hashtable[0];
        if(numArrays == 1)
            return (Hashtable[]) bindings.elementAt(0);
        Hashtable[] first = (Hashtable[]) bindings.elementAt(0);
        Hashtable[] second = null;
        if(numArrays == 2)
            second = (Hashtable[]) bindings.elementAt(1);
        else
        {
            Vector h = new Vector(0,1);
            for(int i=1;i<numArrays;i++)
                h.addElement(((Hashtable[]) bindings.elementAt(i)).clone());
            second = matchingVarBindings(h);
        }
        
        // LEAF condition: Now match two arrays of Hashtables
        Vector match = new Vector(0,1);
        int l1 = first.length;
        int l2 = second.length;
        int count = 0;
        for(int i=0;i<l1;i++)
        {
            Hashtable h1 = first[i];
            for(int j=0;j<l2;j++)
            {
                Hashtable h2 = second[j];
                Enumeration e1 = h1.keys();
                boolean flag = true;
                while(e1.hasMoreElements())
                {
                    Object key1 = e1.nextElement();
                    if(h2.containsKey(key1))
                    {
                        Object val1 = h1.get(key1);
                        Object val2 = h2.get(key1);
                        if(!(val1.equals(val2)))
                        {
                            flag = false;
                            break;
                        }
                    }
                }
                if(flag)
                {
                    Hashtable found = (Hashtable) h1.clone();
                    found.putAll(h2);
                    match.addElement(found);
                    count++;
                }
            }
        }
        Hashtable[] matched = new Hashtable[match.size()];
        for(int i=0;i<match.size();i++)
            matched[i] = (Hashtable) match.elementAt(i);
        return matched;
    }
    
    /* Examines the policy for satisfaction of a request (specified as a predicate
     * with request as the clause head), figures out which clauses in the body are
     * yet to be satisfied, and if appropriate, adds them to a list that can be sent
     * as a response to the request. This function chains recursively and does not stop
     * at one level, in order to figure out the correct (or leaf) requests.
     */
    public synchronized Vector getValidOptionsRecursively(String kb, String head, Hashtable unifier, Hashtable realBind,
            Vector pSupport, Hashtable pVars)
    {
        // 'unifier' key is always a variable, and the value (date) is always a logical constant
        if(!kb.equals("") && !kb.equals(getKB()))
        {
            try{
                if(!(consultAndExpand(kb)))
                    return null;
            } catch(Exception e) {e.printStackTrace();}
            if((getKB()).equals(""))
                setKB(kb);
        }
        
        Vector clause;          // List of candidate predicates that will be returned by this method
        String b = "BgetValidOptionsRecursively";
        String sq = "clause((" + head + ")," + b + ")";
        Hashtable ht[] = (queryResult("",sq)).result;       // List of clauses with 'head' as head
        clause = new Vector(0,1);
        // Implicit assumption that tail is CNF of ground terms; modify this later
        for(int i=0;i<ht.length;i++)
        {
            Object o = ht[i].get(b);
            if(o.getClass() != (new Compound("",new Term[1])).getClass())
                continue;       // If the body of the clause is not a compound term, don't consider it
                                // any further

            String ostring = replaceOldVarsAfterSubst(o.toString(),ht[i],b);
            o = Util.textToTerm(ostring);
            Vector body = getTokens((Compound)o);   // Body of the current clause under consideration
            String altPred = "";                    // Conjunction of predicates selected from the body
                                                    // of the clause that are don't contain 'unifier' keys
            Vector altTokens = new Vector(0,1);     // Contains 'altPred' conjuncts as elements
            for(int j=0;j<body.size();j++)
            {
                String pred = (body.elementAt(j)).toString();
                boolean vars = containsVars(pred,unifier,null);
                if(!vars)
                {   // Only select those predicates that don't contain variables from 'unifier'
                    if(altPred.equals(""))
                        altPred = pred;
                    else
                        altPred = altPred + "," + pred;
                    altTokens.addElement(pred);
                }
            }
            if(altPred.equals(""))
                altPred = "true";
            
            // Determine the variable bindings that would otherwise satisfy the current clause,
            // if the predicates that contain variables in 'unifier' were to to be true
            QueryResult qr = queryResult("",altPred);
            
            // Compute bindings from only those predicates in the body of the policy that are provable
            Vector solutions = new Vector(0,1);
            for(int j=0;j<altTokens.size();j++)
            {
                String nextAlt = altTokens.elementAt(j).toString();
                QueryResult nqr = queryResult("",nextAlt);
                if(nqr.count >= 0)
                    solutions.addElement(nqr.result);
            }
            Hashtable[] altSatBinding = matchingVarBindings(solutions);
             
            // Compute dummy bindings, a hashtable where every value is equal to the key
            Query qatv = new Query("term_variables(("+altPred+"),LISTgetValidOptionsRecursively)");
            Hashtable hatv = qatv.oneSolution();
            Enumeration eAltVars = hatv.keys();
            /*QueryResult altTermVars = queryResult("","term_variables(("+altPred+"),List)");
            Enumeration eAltVars = (altTermVars.result[0]).keys();*/
            Hashtable defaultVars = new Hashtable();
            while(eAltVars.hasMoreElements())
            {
                String key = (eAltVars.nextElement()).toString();
                if(key.equals("LISTgetValidOptionsRecursively"))
                    continue;
                defaultVars.put(key,key);
            }
            Hashtable[] defaultVarBindings = new Hashtable[altSatBinding.length];
            for(int j=0;j<altSatBinding.length;j++)
            {
                defaultVarBindings[j] = (Hashtable) (defaultVars.clone());
                defaultVarBindings[j].putAll(altSatBinding[j]);
            }
            if(altSatBinding.length == 0)
            {
                defaultVarBindings = new Hashtable[1];
                defaultVarBindings[0] = (Hashtable) (defaultVars.clone());
            }
            if(qr.count < 0)
            {   // ONLY ADD dummy bindings if valid bindings cannot be found that would prove the
                // conjunction of alternate predicates
                for(int j=0;j<defaultVarBindings.length;j++)
                    qr.add(defaultVarBindings[j]);
            }
            
            /* We now have a set of bindings (collection of real and dummy ones) that can be used to
             * extract suitable request predicates from the body of the clause under current consideration.
             */
            
            if(qr.count < 0)
                continue;       // If there are still no bindings, don't move to the next loop iteration

            // LOOP over every possible set of bindings that could be applied to the request predicates
            // generated from the body of the current clause
            for(int qrcount=0;qrcount < qr.count || ((qr.count == 0) && (qrcount == 0));qrcount++)
            {
                Vector v = null;
                Hashtable qres = (Hashtable)((qr.result[qrcount]).clone());
                
                Hashtable accumulatedRealBindings = new Hashtable();
                if(realBind!=null)
                {   // CHECK to see if the bindings we have currently match the inherited ones;
                    // i.e., we are following a correct recursion path.
                    Enumeration rbkeys = realBind.keys();
                    boolean rbflag = true;
                    while(rbkeys.hasMoreElements())
                    {
                        String rbkey = (rbkeys.nextElement()).toString();
                        if(!(qres.containsKey(rbkey)))
                            continue;
                        String v1 = (qres.get(rbkey)).toString();
                        String v2 = (realBind.get(rbkey)).toString();
                        if(!(v1.equals(v2)))
                        {
                            rbflag = false;
                            break;
                        }
                    }
                    if(!rbflag)
                        continue;
                    accumulatedRealBindings = (Hashtable) (realBind.clone());
                }
                
                // A more general unifier of 'qres' that does not contain local names for values
                Hashtable mgqres = new Hashtable();
                Enumeration mge = qres.keys();
                Hashtable realBinding = new Hashtable();
                while(mge.hasMoreElements())
                {
                    String mkey = mge.nextElement().toString();
                    String mval = qres.get(mkey).toString();
                    if(global(mval,""))
                        mgqres.put(mkey,mval);
                    else
                        mgqres.put(mkey,mkey);
                }
                realBinding = (Hashtable) qres.clone(); // Retain complete bindings for recursive passing
                qres = (Hashtable) mgqres.clone();
                
                accumulatedRealBindings.putAll(realBinding);

                for(int j=0;j<body.size();j++)
                {
                    String pred = (body.elementAt(j)).toString();
                    boolean vars = containsVars(pred,unifier,null);
                    if(vars)
                    {   // Consider predicate that contains one or more variables from our current binding
                        
                        Vector child = null;
                        
                        Vector pass = new Vector(0,1);
                        if(pSupport != null)
                            pass.addAll(pSupport);
                        
                        // Get list of variables in 'pred' AND in 'altPred'
                        Hashtable rem = new Hashtable();
                        if(pVars != null)
                        {
                            Enumeration pvkeys = pVars.keys();
                            while(pvkeys.hasMoreElements())
                            {
                                String k = (pvkeys.nextElement()).toString();
                                Hashtable h = new Hashtable();
                                h.put(k,"");
                                if(containsVars(pred,h,null))
                                    rem.put(k,pVars.get(k));
                            }
                        }
                        Hashtable complement_rem = new Hashtable();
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
                            else
                                complement_rem.put(k,qres.get(k));
                        }
                        
                        // Accumulate further support predicates to pass down the recursion tree
                        for(int ai=0;ai<altTokens.size();ai++)
                        {
                            String salt = altTokens.elementAt(ai).toString();
                            salt = unify(salt,complement_rem,null);
                            pass.addElement(salt);
                        }
                        
                        /* By matching inherited real bindings with currently generated bindings,
                         * at the beginning of the 'qrcount' loop, we have already matched inherited
                         * support predicates with the current clause body. If both of them match
                         * vacuously, for example, printer(V) and voucher(V), neither of which has
                         * a solution by itself, we just assume that there is a possibility for both
                         * to match, so there is no reason to quit. Even if printer(V) and voucher(V)
                         * share a solution, there is conceptually no reason to quit.
                         */
                        
                        // Generate predicate that we can test whether or not can be proved as a request
                        String testQuery = unify(pred,unifier,null);
                        if(testQuery != null)
                        {
                            /* We can check for satisfaction of 'testQuery' in all four cases:
                             * Combinations of: Parent binding was real/dummy; Current binding
                             * is real/dummy.
                             * The only consideration is: upon query success, we make sure that
                             * at least one successful binding does not conflict with the inherited
                             * and current clause body bindings. If we do find one such binding,
                             * we ignore the predicate and continue the loop.
                             */
                            testQuery = unify(testQuery,accumulatedRealBindings,null);
                            QueryResult test = queryResult("",testQuery);
                            if(test.count >= 0)
                            {
                                if(test.count == 0)
                                    continue;
                                boolean solmatch = false;
                                for(int testsol=0;testsol<test.count;testsol++)
                                {
                                    Hashtable sol = test.result[testsol];
                                    // Match sol with 'accumulatedRealBindings'
                                    Enumeration keys = sol.keys();
                                    boolean flag = true;
                                    while(keys.hasMoreElements())
                                    {
                                        String key = (keys.nextElement()).toString();
                                        if(accumulatedRealBindings.containsKey(key))
                                        {
                                            String v1 = (sol.get(key)).toString();
                                            String v2 = (accumulatedRealBindings.get(key)).toString();
                                            if(!(v1.equals(v2)))
                                            {
                                                flag = false;
                                                break;
                                            }
                                        }
                                    }
                                    if(flag)
                                    {
                                        solmatch = true;
                                        break;
                                    }
                                }
                                if(solmatch)
                                    continue;
                            }
                            if(!requestable(pred,"") && !builtInPredicate(getPredName(pred)))
                                child = getValidOptionsRecursively(kb,pred,unifier,accumulatedRealBindings,pass,rem);
                        }
                        
                        if(child == null || child.size() == 0)
                        {
                            if(child == null)
                                child = new Vector(0,1);
                            if(requestable(pred,""))
                            {
                                /* Get the remaining part of the body of the clause and extract
                                 * the description predicates
                                 */
                                String support = "";
                                Vector globVec = new Vector(0,1);
                                for(int tok=0;tok<pass.size();tok++)
                                {
                                    String token = (pass.elementAt(tok)).toString();
                                    // Unification needed below for those predicates that were inherited
                                    token = unify(token,complement_rem,null);
                                    boolean passFlag;
                                    // Test whether or not the current token is provable with real bindings
                                    QueryResult tokq = queryResult("",unify(token,accumulatedRealBindings,null));
                                    if(tokq.count < 0)
                                        passFlag = false;
                                    else
                                        passFlag = true;
                                    
                                    /* Accumulate support strings for each token,
                                     * and recurse till leaves if it is not global.
                                     */
                                    String rv = getGlobalSupports(token, rem, accumulatedRealBindings, passFlag);
                                    if(rv != null)
                                    {
                                        if(support.equals(""))
                                        {
                                            support = rv;
                                            globVec.addElement(rv);
                                        }
                                        else
                                        {
                                            support = support + Constants.DELIM + rv;
                                            globVec.addElement(rv);
                                        }
                                    }
                                }
                                globVec = removeDuplicates(globVec);
                                for(int tok=0;tok<globVec.size();tok++)
                                {
                                    if(tok == 0)
                                        support = globVec.elementAt(tok).toString();
                                    else
                                        support = support + Constants.DELIM + globVec.elementAt(tok);
                                }
                                
                                String uPred = unify(pred,rem,null);   // Apply as many bindings as we can
                                Vector ch = new Vector(0,1);
                                ch.addElement(uPred + Constants.DELIM + support);
                                child.addElement(ch);
                            }
                        }
                        
                        // Now create or add to a set of candidate counter-requests as a Vector
                        if(v == null)
                            v = new Vector(0,1);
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
                        Hashtable sim = (Hashtable) unifier.clone();
                        sim.putAll(qres);
                        sim.putAll(realBinding);
                        if(simulateQuery(head,sim,(Vector)v.elementAt(j)))
                            clause.addElement((Vector)(v.elementAt(j)));
                    }
                }
            }
        }
        clause = minimize(clause);
        return clause;
    }
    
    public synchronized Vector getRelevantPoliciesRecursively_old(String kb, String head, Hashtable unifier, Hashtable realBind, String parent,
            Vector pSupport, Hashtable pVars)
    {
        // unifier key is always a variable, and data is always a logical constant
        if(!kb.equals("") && !kb.equals(getKB()))
        {
            try{
                if(!(consultAndExpand(kb)))
                    return null;
            } catch(Exception e) {e.printStackTrace();}
            if((getKB()).equals(""))
                setKB(kb);
        }
        
        Vector clause;
        Vector temp;
        String b = "BgetRelevantPoliciesRecursively_old";
        String sq = "clause((" + head + ")," + b + ")";
        Hashtable ht[] = (queryResult("",sq)).result;
        clause = new Vector(0,1);
        // Implicit assumption that tail is CNF of ground terms; modify this later
        for(int i=0;i<ht.length;i++)
        {
            Object o = ht[i].get(b);
            if(o.getClass() != (new Compound("",new Term[1])).getClass())
                continue;

            String ostring = replaceOldVarsAfterSubst(o.toString(),ht[i],b);
            //String ostring = replaceVars(o.toString(),ht[i],vs);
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
            
            Query qatv = new Query("term_variables(("+altPred+"),LISTgetRelevantPoliciesRecursively_old)");
            Hashtable hatv = qatv.oneSolution();
            Enumeration eAltVars = hatv.keys();
            /*QueryResult altTermVars = queryResult("","term_variables(("+altPred+"),List)");
            Enumeration eAltVars = (altTermVars.result[0]).keys();*/
            Hashtable defaultVars = new Hashtable();
            while(eAltVars.hasMoreElements())
            {
                String key = (eAltVars.nextElement()).toString();
                if(key.equals("LISTgetRelevantPoliciesRecursively_old"))
                    continue;
                defaultVars.put(key,key);
            }
            boolean dummyBindingAdded = false;
            if(qr.count < 0)
            {
                qr.add(defaultVars);
                dummyBindingAdded = true;
            }
            
            if(qr.count < 0)
                continue;
            for(int qrcount=0;qrcount < qr.count || ((qr.count == 0) && (qrcount == 0));qrcount++)
            {
                Vector v = null;
                //int qrcount = 0;
                Hashtable qres = (Hashtable)((qr.result[qrcount]).clone());
                //System.out.println("HERE 1: " + head + " ; " + o + " ; " + qres + " ; " + realBind);
                if(realBind!=null)
                {
                    Enumeration rbkeys = realBind.keys();
                    boolean rbflag = true;
                    while(rbkeys.hasMoreElements())
                    {
                        String rbkey = (rbkeys.nextElement()).toString();
                        //System.out.println("KEY = " + rbkey);
                        if(!(qres.containsKey(rbkey)))
                            continue;
                        String v1 = (qres.get(rbkey)).toString();
                        //System.out.println("V1 = " + v1);
                        String v2 = (realBind.get(rbkey)).toString();
                        if(!(v1.equals(v2)))
                        {
                            rbflag = false;
                            break;
                        }
                    }
                    if(!rbflag)
                        continue;
                }
                //Hashtable tcomp = new Hashtable();
                
                // A more general unifier of 'qres' that does not contain local names for values
                Hashtable mgqres = new Hashtable();
                Enumeration mge = qres.keys();
                Hashtable realBinding = new Hashtable();
                while(mge.hasMoreElements())
                {
                    String mkey = mge.nextElement().toString();
                    String mval = qres.get(mkey).toString();
                    if(global(mval,""))
                        mgqres.put(mkey,mval);
                    else
                        mgqres.put(mkey,mkey);
                }
                realBinding = (Hashtable) qres.clone();
                qres = (Hashtable) mgqres.clone();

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

                        //tcomp = compose(tempQueryResult.result[0],comp);
                        //String testQuery = substID(uPred);
                        String testQuery = unify(uPred,unifier,null);
                        //System.out.println(uPred+" : "+testQuery);
                        Vector child = null;
                        
                        // Get list of variables in 'pred' AND in 'altPred'
                        Hashtable rem = new Hashtable();
                        Hashtable complement_rem = new Hashtable();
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
                            else
                                complement_rem.put(k,qres.get(k));
                        }
                        Vector pass = new Vector(0,1);
                        if(pSupport != null)
                            pass.addAll(pSupport);
                        for(int ai=0;ai<altTokens.size();ai++)
                        {
                            String salt = altTokens.elementAt(ai).toString();
                            salt = unify(salt,complement_rem,null);
                            pass.addElement(salt);
                            //pass.addAll(altTokens);
                        }
                        // Add vars to 'rem' as necessary, based on relevent variables from 'parent'
                        if(parent != null)
                        {
                            String bod = "BODYgetRelevantPoliciesRecursively_old";
                            QueryResult pqr = queryResult("","clause((" + parent + ")," + bod + ")");
                            for(int pqri=0;pqri<pqr.count;pqri++)
                            {
                                Object po = (pqr.result[pqri]).get(bod);
                                if(po.getClass() != (new Compound("",new Term[1])).getClass())
                                    continue;
                                // Just testing to see if the clause bodies unify, which SHOULD be the case.
                                QueryResult peq = queryResult("","(" + o.toString() + ")=(" + po.toString() + ")");
                                if(peq.count >= 0)
                                {
                                    String postring = replaceOldVarsAfterSubst(po.toString(),pqr.result[pqri],bod);
                                    Vector pch = getTokens((Compound)(Util.textToTerm(postring)));
                                    String newPred = (pch.elementAt(j)).toString();
                                    // Find vars in pVars that occur in newPred, add them to rem.
                                    Enumeration pve = pVars.keys();
                                    while(pve.hasMoreElements())
                                    {
                                        String var = (pve.nextElement()).toString();
                                        Hashtable pvh = new Hashtable();
                                        pvh.put(var,"");
                                        if(containsVars(newPred,pvh,null) && !rem.containsKey(var))
                                            rem.put(var,pVars.get(var));
                                    }
                                }
                            }
                        }
                        
                        if(testQuery != null)
                        {
                            QueryResult test = queryResult("",testQuery);
                            if(!(dummyBindingAdded && (qrcount == (qr.count - 1))))
                            {
                                if(test.count >= 0)
                                    continue;
                            }
                            //System.out.println(uPred + " ;; " + tcomp);
                            String pname = getPredName(uPred);
                            if(pname.equals("not"))
                            {
                                if(!global(getPredName(getArgument(uPred,1)),""))
                                    child = getRelevantPoliciesRecursively_old(kb,pred,unifier,realBinding,pred,pass,rem);
                            }
                            else if(!global(uPred,""))
                                child = getRelevantPoliciesRecursively_old(kb,pred,unifier,realBinding,pred,pass,rem);
                        }

                        if(v == null)
                            v = new Vector(0,1);
                        if(child == null || child.size() == 0)
                        {
                            if(child == null)
                                child = new Vector(0,1);
                            if(global(uPred,""))
                            {
                                //System.out.println("Supporting: " + parent + " ; " + pVars + " ; " + rem + " ; " + uPred);
                                // Get the remaining part of the body of the clause and extract the description predicates
                                /*String rest = unify(altPred,qres,null);
                                System.out.println("Inferred preds: " + pred + " ;; " + uPred + " ;; " + altPred + " ;; " + rest);*/
                                String support = "";
                                String globStr = "";
                                Vector globVec = new Vector(0,1);
                                for(int tok=0;tok<pass.size();tok++)
                                {
                                    String token = (pass.elementAt(tok)).toString();
                                    // Accumulate support strings for each token, and recurse till leaves if it is not global.
                                    token = unify(token,complement_rem,null);
                                    boolean passFlag;
                                    if(dummyBindingAdded && qrcount == (qr.count -1))
                                        passFlag = true;
                                    else
                                        passFlag = false;
                                    String rv = getGlobals(token, rem, realBinding, passFlag);
                                    if(rv != null)
                                    {
                                        if(support.equals(""))
                                        {
                                            support = rv;
                                            globStr = rv;
                                            globVec.addElement(rv);
                                        }
                                        else
                                        {
                                            support = support + Constants.DELIM + rv;
                                            globStr = globStr + "," + rv;
                                            globVec.addElement(rv);
                                        }
                                    }
                                }
                                //System.out.println("SUPPORT: " + support);
                                if(globStr.equals(""))
                                    globStr = "true";
                                globVec = removeDuplicates(globVec);
                                for(int tok=0;tok<globVec.size();tok++)
                                {
                                    if(tok == 0)
                                        support = globVec.elementAt(tok).toString();
                                    else
                                        support = support + Constants.DELIM + globVec.elementAt(tok);
                                }
                                if(!(dummyBindingAdded && qrcount == (qr.count -1)))
                                {
                                    QueryResult testGl = queryResult("",globStr);
                                    if(testGl.count >= 0)
                                    {
                                        Vector ch = new Vector(0,1);
                                        ch.addElement(uPred + Constants.DELIM + support);
                                        child.addElement(ch);
                                    }
                                }
                                else
                                {
                                    Vector ch = new Vector(0,1);
                                    ch.addElement(uPred + Constants.DELIM + support);
                                    child.addElement(ch);
                                }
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
                        Hashtable sim = (Hashtable) unifier.clone();
                        sim.putAll(qres);
                        sim.putAll(realBinding);
                        if(simulateQuery(head,sim,(Vector)v.elementAt(j)))
                            clause.addElement((Vector)(v.elementAt(j)));
                    }
                }
            }
        }
        clause = minimize(clause);
        return clause;
    }
    
    /* Examines the policy for satisfaction of a request (specified as a predicate
     * with request as the clause head), figures out which clauses in the body are
     * yet to be satisfied, and if these clauses correspond to policies, or directives,
     * that the negotiator should satisfy, adds them to a list that can be sent
     * as a response to the request. This function chains recursively and does not stop
     * at one level, in order to figure out the correct (or leaf) requests.
     */
    public synchronized Vector getRelevantPoliciesRecursively(String kb, String head, Hashtable unifier, Hashtable realBind,
            Vector pSupport, Hashtable pVars)
    {
        // 'unifier' key is always a variable, and the value (date) is always a logical constant
        if(!kb.equals("") && !kb.equals(getKB()))
        {
            try{
                if(!(consultAndExpand(kb)))
                    return null;
            } catch(Exception e) {e.printStackTrace();}
            if((getKB()).equals(""))
                setKB(kb);
        }
        
        Vector clause;          // List of candidate predicates that will be returned by this method
        String b = "BgetRelevantPoliciesRecursively";
        String sq = "clause((" + head + ")," + b + ")";
        Hashtable ht[] = (queryResult("",sq)).result;       // List of clauses with 'head' as head
        clause = new Vector(0,1);
        // Implicit assumption that tail is CNF of ground terms; modify this later
        for(int i=0;i<ht.length;i++)
        {
            Object o = ht[i].get(b);
            if(o.getClass() != (new Compound("",new Term[1])).getClass())
                continue;       // If the body of the clause is not a compound term, don't consider it
                                // any further

            String ostring = replaceOldVarsAfterSubst(o.toString(),ht[i],b);
            o = Util.textToTerm(ostring);
            Vector body = getTokens((Compound)o);   // Body of the current clause under consideration
            String altPred = "";                    // Conjunction of predicates selected from the body
                                                    // of the clause that are don't contain 'unifier' keys
            Vector altTokens = new Vector(0,1);     // Contains 'altPred' conjuncts as elements
            for(int j=0;j<body.size();j++)
            {
                String pred = (body.elementAt(j)).toString();
                boolean vars = containsVars(pred,unifier,null);
                if(!vars)
                {   // Only select those predicates that don't contain variables from 'unifier'
                    if(altPred.equals(""))
                        altPred = pred;
                    else
                        altPred = altPred + "," + pred;
                    altTokens.addElement(pred);
                }
            }
            if(altPred.equals(""))
                altPred = "true";
            
            // Determine the variable bindings that would otherwise satisfy the current clause,
            // if the predicates that contain variables in 'unifier' were to to be true
            QueryResult qr = queryResult("",altPred);
            
            // Compute bindings from only those predicates in the body of the policy that are provable
            Vector solutions = new Vector(0,1);
            for(int j=0;j<altTokens.size();j++)
            {
                String nextAlt = altTokens.elementAt(j).toString();
                QueryResult nqr = queryResult("",nextAlt);
                if(nqr.count >= 0)
                    solutions.addElement(nqr.result);
            }
            Hashtable[] altSatBinding = matchingVarBindings(solutions);
             
            // Compute dummy bindings, a hashtable where every value is equal to the key
            Query qatv = new Query("term_variables(("+altPred+"),LISTgetRelevantPoliciesRecursively)");
            Hashtable hatv = qatv.oneSolution();
            Enumeration eAltVars = hatv.keys();
            /*QueryResult altTermVars = queryResult("","term_variables(("+altPred+"),List)");
            Enumeration eAltVars = (altTermVars.result[0]).keys();*/
            Hashtable defaultVars = new Hashtable();
            while(eAltVars.hasMoreElements())
            {
                String key = (eAltVars.nextElement()).toString();
                if(key.equals("LISTgetRelevantPoliciesRecursively"))
                    continue;
                defaultVars.put(key,key);
            }
            Hashtable[] defaultVarBindings = new Hashtable[altSatBinding.length];
            for(int j=0;j<altSatBinding.length;j++)
            {
                defaultVarBindings[j] = (Hashtable) (defaultVars.clone());
                defaultVarBindings[j].putAll(altSatBinding[j]);
            }
            if(altSatBinding.length == 0)
            {
                defaultVarBindings = new Hashtable[1];
                defaultVarBindings[0] = (Hashtable) (defaultVars.clone());
            }
            if(qr.count < 0)
            {   // ONLY ADD dummy bindings if valid bindings cannot be found that would prove the
                // conjunction of alternate predicates
                for(int j=0;j<defaultVarBindings.length;j++)
                    qr.add(defaultVarBindings[j]);
            }
            
            /* We now have a set of bindings (collection of real and dummy ones) that can be used to
             * extract suitable request predicates from the body of the clause under current consideration.
             */
            
            if(qr.count < 0)
                continue;       // If there are still no bindings, don't move to the next loop iteration

            // LOOP over every possible set of bindings that could be applied to the request predicates
            // generated from the body of the current clause
            for(int qrcount=0;qrcount < qr.count || ((qr.count == 0) && (qrcount == 0));qrcount++)
            {
                Vector v = null;
                Hashtable qres = (Hashtable)((qr.result[qrcount]).clone());
                
                Hashtable accumulatedRealBindings = new Hashtable();
                if(realBind!=null)
                {   // CHECK to see if the bindings we have currently match the inherited ones;
                    // i.e., we are following a correct recursion path.
                    Enumeration rbkeys = realBind.keys();
                    boolean rbflag = true;
                    while(rbkeys.hasMoreElements())
                    {
                        String rbkey = (rbkeys.nextElement()).toString();
                        if(!(qres.containsKey(rbkey)))
                            continue;
                        String v1 = (qres.get(rbkey)).toString();
                        String v2 = (realBind.get(rbkey)).toString();
                        if(!(v1.equals(v2)))
                        {
                            rbflag = false;
                            break;
                        }
                    }
                    if(!rbflag)
                        continue;
                    accumulatedRealBindings = (Hashtable) (realBind.clone());
                }
                
                // A more general unifier of 'qres' that does not contain local names for values
                Hashtable mgqres = new Hashtable();
                Enumeration mge = qres.keys();
                Hashtable realBinding = new Hashtable();
                while(mge.hasMoreElements())
                {
                    String mkey = mge.nextElement().toString();
                    String mval = qres.get(mkey).toString();
                    if(global(mval,""))
                        mgqres.put(mkey,mval);
                    else
                        mgqres.put(mkey,mkey);
                }
                realBinding = (Hashtable) qres.clone(); // Retain complete bindings for recursive passing
                qres = (Hashtable) mgqres.clone();
                
                accumulatedRealBindings.putAll(realBinding);

                for(int j=0;j<body.size();j++)
                {
                    String pred = (body.elementAt(j)).toString();
                    boolean vars = containsVars(pred,unifier,null);
                    if(vars)
                    {   // Consider predicate that contains one or more variables from our current binding
                        
                        Vector child = null;
                        
                        Vector pass = new Vector(0,1);
                        if(pSupport != null)
                            pass.addAll(pSupport);
                        
                        // Get list of variables in 'pred' AND in 'altPred'
                        Hashtable rem = new Hashtable();
                        if(pVars != null)
                        {
                            Enumeration pvkeys = pVars.keys();
                            while(pvkeys.hasMoreElements())
                            {
                                String k = (pvkeys.nextElement()).toString();
                                Hashtable h = new Hashtable();
                                h.put(k,"");
                                if(containsVars(pred,h,null))
                                    rem.put(k,pVars.get(k));
                            }
                        }
                        Hashtable complement_rem = new Hashtable();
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
                            else
                                complement_rem.put(k,qres.get(k));
                        }
                        
                        // Accumulate further support predicates to pass down the recursion tree
                        for(int ai=0;ai<altTokens.size();ai++)
                        {
                            String salt = altTokens.elementAt(ai).toString();
                            salt = unify(salt,complement_rem,null);
                            pass.addElement(salt);
                        }
                        
                        /* By matching inherited real bindings with currently generated bindings,
                         * at the beginning of the 'qrcount' loop, we have already matched inherited
                         * support predicates with the current clause body. If both of them match
                         * vacuously, for example, printer(V) and voucher(V), neither of which has
                         * a solution by itself, we just assume that there is a possibility for both
                         * to match, so there is no reason to quit. Even if printer(V) and voucher(V)
                         * share a solution, there is conceptually no reason to quit.
                         */
                        
                        // Generate predicate that we can test whether or not can be proved as a request
                        String testQuery = unify(pred,unifier,null);
                        if(testQuery != null)
                        {
                            /* We can check for satisfaction of 'testQuery' in all four cases:
                             * Combinations of: Parent binding was real/dummy; Current binding
                             * is real/dummy.
                             * The only consideration is: upon query success, we make sure that
                             * at least one successful binding does not conflict with the inherited
                             * and current clause body bindings. If we do find one such binding,
                             * we ignore the predicate and continue the loop.
                             */
                            testQuery = unify(testQuery,accumulatedRealBindings,null);
                            QueryResult test = queryResult("",testQuery);
                            if(test.count >= 0)
                            {
                                if(test.count == 0)
                                    continue;
                                boolean solmatch = false;
                                for(int testsol=0;testsol<test.count;testsol++)
                                {
                                    Hashtable sol = test.result[testsol];
                                    // Match sol with 'accumulatedRealBindings'
                                    Enumeration keys = sol.keys();
                                    boolean flag = true;
                                    while(keys.hasMoreElements())
                                    {
                                        String key = (keys.nextElement()).toString();
                                        if(accumulatedRealBindings.containsKey(key))
                                        {
                                            String v1 = (sol.get(key)).toString();
                                            String v2 = (accumulatedRealBindings.get(key)).toString();
                                            if(!(v1.equals(v2)))
                                            {
                                                flag = false;
                                                break;
                                            }
                                        }
                                    }
                                    if(flag)
                                    {
                                        solmatch = true;
                                        break;
                                    }
                                }
                                if(solmatch)
                                    continue;
                            }
                            String pname = getPredName(pred);
                            if(pname.equals("not"))
                            {
                                String npred = getArgument(pred,1);
                                if(!global(npred,""))
                                    child = getRelevantPoliciesRecursively(kb,npred,unifier,accumulatedRealBindings,pass,rem);
                            }
                            else if(!global(pred,""))
                                child = getRelevantPoliciesRecursively(kb,pred,unifier,accumulatedRealBindings,pass,rem);
                        }

                        if(child == null || child.size() == 0)
                        {
                            if(child == null)
                                child = new Vector(0,1);
                            String pname = getPredName(pred);
                            String npred = "";
                            if(pname.equals("not"))
                                npred = getPredName(getArgument(pred,1));
                            if(global(pred,"") || (!npred.equals("") && global(npred,"")))
                            {
                                /* Get the remaining part of the body of the clause and extract
                                 * the description predicates
                                 */
                                String support = "";
                                Vector globVec = new Vector(0,1);
                                for(int tok=0;tok<pass.size();tok++)
                                {
                                    String token = (pass.elementAt(tok)).toString();
                                    // Unification needed below for those predicates that were inherited
                                    token = unify(token,complement_rem,null);
                                    boolean passFlag;
                                    // Test whether or not the current token is provable with real bindings
                                    QueryResult tokq = queryResult("",unify(token,accumulatedRealBindings,null));
                                    if(tokq.count < 0)
                                        passFlag = false;
                                    else
                                        passFlag = true;
                                    
                                    /* Accumulate support strings for each token,
                                     * and recurse till leaves if it is not global.
                                     */
                                    String rv = getGlobalSupports(token, rem, accumulatedRealBindings, passFlag);
                                    if(rv != null)
                                    {
                                        if(support.equals(""))
                                        {
                                            support = rv;
                                            globVec.addElement(rv);
                                        }
                                        else
                                        {
                                            support = support + Constants.DELIM + rv;
                                            globVec.addElement(rv);
                                        }
                                    }
                                }
                                globVec = removeDuplicates(globVec);
                                for(int tok=0;tok<globVec.size();tok++)
                                {
                                    if(tok == 0)
                                        support = globVec.elementAt(tok).toString();
                                    else
                                        support = support + Constants.DELIM + globVec.elementAt(tok);
                                }
                                
                                String uPred = unify(pred,rem,null);   // Apply as many bindings as we can
                                Vector ch = new Vector(0,1);
                                ch.addElement(uPred + Constants.DELIM + support);
                                child.addElement(ch);
                            }
                        }
                        
                        // Now create or add to a set of candidate counter-requests as a Vector
                        if(v == null)
                            v = new Vector(0,1);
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
                        Hashtable sim = (Hashtable) unifier.clone();
                        sim.putAll(qres);
                        sim.putAll(realBinding);
                        if(simulateQuery(head,sim,(Vector)v.elementAt(j)))
                            clause.addElement((Vector)(v.elementAt(j)));
                    }
                }
            }
        }
        clause = minimize(clause);
        return clause;
    }
    
    /* Combines the funtionality of getValidOptionsRecursively(....) and
     * getRelevantPoliciesrecursively(....) to generate the set of policies plus
     * requests that could be sent as response. If there is no such set, a null
     * will be returned. This function chains recursively and does not stop
     * at one level, in order to figure out the correct (or leaf) requests.
     */
    public synchronized Vector getRequestsAndPoliciesRecursively(String kb, String head, Hashtable unifier, Hashtable realBind,
            Vector pSupport, Hashtable pVars)
    {
        //Testing
        String negTest = SpherePrefs.getProperty("NegotiationTesting");
        if(negTest != null && negTest.equals("on"))
            depthPath++;
        
        // 'unifier' key is always a variable, and the value (date) is always a logical constant
        if(!kb.equals("") && !kb.equals(getKB()))
        {
            try{
                if(!(consultAndExpand(kb)))
                    return null;
            } catch(Exception e) {e.printStackTrace();}
            if((getKB()).equals(""))
                setKB(kb);
        }
        
        int reqSetCount = 0;
        Vector clause;          // List of candidate predicates that will be returned by this method
        String b = "BgetRequestsAndPoliciesRecursively";
        String sq = "clause((" + head + ")," + b + ")";
        //Hashtable ht[] = (queryResult("",sq)).result;       // List of clauses with 'head' as head
        Hashtable ht[] = (new Query(sq)).allSolutions();      // List of clauses with 'head' as head
        clause = new Vector(0,1);
        // Implicit assumption that tail is CNF of ground terms; modify this later
        long last = System.currentTimeMillis();
        long current = last;
        for(int i=0;i<ht.length;i++)
        {
            Object o = ht[i].get(b);
            if(o.getClass() != (new Compound("",new Term[1])).getClass())
                continue;       // If the body of the clause is not a compound term, don't consider it
                                // any further

            String ostring = replaceOldVarsAfterSubst(o.toString(),ht[i],b);
            o = Util.textToTerm(ostring);
            Vector body = getTokens((Compound)o);   // Body of the current clause under consideration
            String altPred = "";                    // Conjunction of predicates selected from the body
                                                    // of the clause that are don't contain 'unifier' keys
            Vector altTokens = new Vector(0,1);     // Contains 'altPred' conjuncts as elements
            for(int j=0;j<body.size();j++)
            {
                String pred = (body.elementAt(j)).toString();
                boolean vars = containsVars(pred,unifier,null);
                if(!vars && !modifierPredicate(getPredName(pred)))
                //if(!vars)
                {   // Only select those predicates that don't contain variables from 'unifier'
                    if(altPred.equals(""))
                        altPred = pred;
                    else
                        altPred = altPred + "," + pred;
                    altTokens.addElement(pred);
                }
            }
            if(altPred.equals(""))
                altPred = "true";
            
            // Determine the variable bindings that would otherwise satisfy the current clause,
            // if the predicates that contain variables in 'unifier' were to to be true
            QueryResult qr = queryResult("",altPred);
            
            // Compute bindings from only those predicates in the body of the policy that are provable
            Vector solutions = new Vector(0,1);
            for(int j=0;j<altTokens.size();j++)
            {
                String nextAlt = altTokens.elementAt(j).toString();
                QueryResult nqr = queryResult("",nextAlt);
                if(nqr.count >= 0)
                    solutions.addElement(nqr.result);
            }
            Hashtable[] altSatBinding = matchingVarBindings(solutions);
             
            // Compute dummy bindings, a hashtable where every value is equal to the key
            Query qatv = new Query("term_variables(("+altPred+"),LISTgetRequestsAndPoliciesRecursively)");
            Hashtable hatv = qatv.oneSolution();
            Enumeration eAltVars = hatv.keys();
            /*QueryResult altTermVars = queryResult("","term_variables(("+altPred+"),List)");
            Enumeration eAltVars = (altTermVars.result[0]).keys();*/
            Hashtable defaultVars = new Hashtable();
            while(eAltVars.hasMoreElements())
            {
                String key = (eAltVars.nextElement()).toString();
                if(key.equals("LISTgetRequestsAndPoliciesRecursively"))
                    continue;
                defaultVars.put(key,key);
            }
            Hashtable[] defaultVarBindings = new Hashtable[altSatBinding.length];
            for(int j=0;j<altSatBinding.length;j++)
            {
                defaultVarBindings[j] = (Hashtable) (defaultVars.clone());
                defaultVarBindings[j].putAll(altSatBinding[j]);
            }
            if(altSatBinding.length == 0)
            {
                defaultVarBindings = new Hashtable[1];
                defaultVarBindings[0] = (Hashtable) (defaultVars.clone());
            }
            if(qr.count < 0)
            {   // ONLY ADD dummy bindings if valid bindings cannot be found that would prove the
                // conjunction of alternate predicates
                for(int j=0;j<defaultVarBindings.length;j++)
                    qr.add(defaultVarBindings[j]);
            }
            
            /* We now have a set of bindings (collection of real and dummy ones) that can be used to
             * extract suitable request predicates from the body of the clause under current consideration.
             */
            
            if(qr.count < 0)
                continue;       // If there are still no bindings, don't move to the next loop iteration

            // Rename variable values with the names of the corresponding keys
            // We effectively prohibit terms (compounds) occurring as 'values', so this transformation
            // is guaranteed to be correct.
            for(int kc=0;kc<qr.count;kc++)
            {
                Enumeration kce = qr.result[kc].keys();
                Hashtable kh = new Hashtable();
                while(kce.hasMoreElements())
                {
                    Object kckey = kce.nextElement();
                    Object kcvalue = qr.result[kc].get(kckey);
                    Term tval = Util.textToTerm(kcvalue.toString());
                    if(tval.isVariable())
                        kh.put(kckey,kckey);
                    else
                        kh.put(kckey,kcvalue);
                }
                qr.result[kc] = (Hashtable) kh.clone();
            }

            // LOOP over every possible set of bindings that could be applied to the request predicates
            // generated from the body of the current clause
            Hashtable qresSet[] = new Hashtable[0];
            for(int qrcount=0;qrcount < qr.count || ((qr.count == 0) && (qrcount == 0));qrcount++)
            {
                // Testing purposes
                negTest = SpherePrefs.getProperty("NegotiationTesting");
                if(negTest != null && negTest.equals("on"))
                    numNodesExamined++;
                
                Vector v = null;
                Hashtable qres = (Hashtable)((qr.result[qrcount]).clone());
                
                Hashtable accumulatedRealBindings = new Hashtable();
                if(realBind!=null)
                {   // CHECK to see if the bindings we have currently match the inherited ones;
                    // i.e., we are following a correct recursion path.
                    Enumeration rbkeys = realBind.keys();
                    boolean rbflag = true;
                    while(rbkeys.hasMoreElements())
                    {
                        String rbkey = (rbkeys.nextElement()).toString();
                        if(!(qres.containsKey(rbkey)))
                            continue;
                        String v1 = (qres.get(rbkey)).toString();
                        String v2 = (realBind.get(rbkey)).toString();
                        if(Util.textToTerm(v2).isVariable())
                        {   /* Current path being followed is less general. This could be because
                             * the binding is a free variable, or the parent binding was a dummy
                             * binding. Either way, generalizing the current binding will maintain
                             * correctness. (Can't be an obfuscated binding, by design)
                             */
                            qres.put(rbkey,v2);
                            continue;
                        }
                        if(!(v1.equals(v2)))
                        {
                            rbflag = false;
                            break;
                        }
                    }
                    if(!rbflag)
                        continue;
                    accumulatedRealBindings = (Hashtable) (realBind.clone());
                }
                
                // A more general unifier of 'qres' that does not contain local names for values
                Hashtable mgqres = new Hashtable();
                Enumeration mge = qres.keys();
                Hashtable realBinding = new Hashtable();
                while(mge.hasMoreElements())
                {
                    String mkey = mge.nextElement().toString();
                    String mval = qres.get(mkey).toString();
                    if(global(mval,""))
                        mgqres.put(mkey,mval);
                    else
                        mgqres.put(mkey,mkey);
                }
                realBinding = (Hashtable) qres.clone(); // Retain complete bindings for recursive passing
                qres = (Hashtable) mgqres.clone();
                
                accumulatedRealBindings.putAll(realBinding);
                
                if(occursHashtable(qres,qresSet))
                    continue;
                else
                    qresSet = addHashtable(qresSet,qres);

                for(int j=0;j<body.size();j++)
                {
                    String pred = (body.elementAt(j)).toString();
                    boolean vars = containsVars(pred,unifier,null);
                    // ONLY examine predicate if its first argument is a variable from 'unifier'.
                    // Otherwise, we end up sending all kinds of gibberish to the negotiator.
                    String firstvar = getArgument(pred,1);
                    if(vars && unifier.containsKey(firstvar) && !modifierPredicate(getPredName(pred)))
                    //if(vars && unifier.containsKey(firstvar))
                    //if(vars)
                    {   // Consider predicate that contains one or more variables from our current binding
                        
                        // Testing purposes
                        negTest = SpherePrefs.getProperty("NegotiationTesting");
                        if(negTest != null && negTest.equals("on"))
                            numNodesExamined++;
                        
                        Vector child = null;
                        
                        Vector pass = new Vector(0,1);
                        if(pSupport != null)
                            pass.addAll(pSupport);
                        
                        // Get list of variables in 'pred' AND in 'altPred'
                        Hashtable rem = new Hashtable();
                        if(pVars != null)
                        {
                            Enumeration pvkeys = pVars.keys();
                            while(pvkeys.hasMoreElements())
                            {
                                String k = (pvkeys.nextElement()).toString();
                                Hashtable h = new Hashtable();
                                h.put(k,"");
                                if(containsVars(pred,h,null))
                                    rem.put(k,pVars.get(k));
                            }
                        }
                        Hashtable complement_rem = new Hashtable();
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
                            else
                                complement_rem.put(k,qres.get(k));
                        }
                        // 10/17/07: Also check potential support predicates for relevant variables
                        for(int alts=0;alts<altTokens.size();alts++)
                        {
                            String altok = altTokens.elementAt(alts).toString();
                            if(containsVars(altok,rem,null))
                            {
                                Vector relvars = variables(altok);
                                int relsize = relvars.size();
                                for(int rels=0;rels<relsize;rels++)
                                {
                                    Object relo = relvars.elementAt(rels);
                                    if(!rem.containsKey(relo))
                                        rem.put(relo,qres.get(relo));
                                }
                            }
                        }
                        
                        // Accumulate further support predicates to pass down the recursion tree
                        for(int ai=0;ai<altTokens.size();ai++)
                        {
                            String salt = altTokens.elementAt(ai).toString();
                            salt = unify(salt,complement_rem,null);
                            pass.addElement(salt);
                        }
                        
                        /* By matching inherited real bindings with currently generated bindings,
                         * at the beginning of the 'qrcount' loop, we have already matched inherited
                         * support predicates with the current clause body. If both of them match
                         * vacuously, for example, printer(V) and voucher(V), neither of which has
                         * a solution by itself, we just assume that there is a possibility for both
                         * to match, so there is no reason to quit. Even if printer(V) and voucher(V)
                         * share a solution, there is conceptually no reason to quit.
                         */
                        
                        // Generate predicate that we can test whether or not can be proved as a request
                        String testQuery = unify(pred,unifier,null);
                        if(testQuery != null)
                        {
                            /* We can check for satisfaction of 'testQuery' in all four cases:
                             * Combinations of: Parent binding was real/dummy; Current binding
                             * is real/dummy.
                             * The only consideration is: upon query success, we make sure that
                             * at least one successful binding does not conflict with the inherited
                             * and current clause body bindings. If we do find one such binding,
                             * we ignore the predicate and continue the loop.
                             */
                            testQuery = unify(testQuery,accumulatedRealBindings,null);
                            QueryResult test = queryResult("",testQuery);
                            if(test.count >= 0)
                            {
                                if(test.count == 0)
                                    continue;
                                boolean solmatch = false;
                                for(int testsol=0;testsol<test.count;testsol++)
                                {
                                    Hashtable sol = test.result[testsol];
                                    // Match sol with 'accumulatedRealBindings'
                                    Enumeration keys = sol.keys();
                                    boolean flag = true;
                                    while(keys.hasMoreElements())
                                    {
                                        String key = (keys.nextElement()).toString();
                                        if(accumulatedRealBindings.containsKey(key))
                                        {
                                            String v1 = (sol.get(key)).toString();
                                            if(Util.textToTerm(v1).isVariable())
                                                v1 = key;   // Replacing new var-name with the old one
                                            String v2 = (accumulatedRealBindings.get(key)).toString();
                                            if(!(v1.equals(v2)))
                                            {
                                                flag = false;
                                                break;
                                            }
                                        }
                                    }
                                    if(flag)
                                    {
                                        solmatch = true;
                                        break;
                                    }
                                }
                                if(solmatch)
                                    continue;
                            }
                            if(!requestable(pred,"") && !builtInPredicate(getPredName(pred)))
                            {
                                String pname = getPredName(pred);
                                if(pname.equals("not"))
                                {
                                    String npred = getPredName(getArgument(pred,1));
                                    if(!global(npred,""))
                                        child = getRequestsAndPoliciesRecursively(kb,npred,unifier,accumulatedRealBindings,pass,rem);
                                }
                                else if(!global(pred,""))
                                    child = getRequestsAndPoliciesRecursively(kb,pred,unifier,accumulatedRealBindings,pass,rem);
                            }
                        }
                        
                        if(child == null || child.size() == 0)
                        {
                            if(child == null)
                                child = new Vector(0,1);
                            String pname = getPredName(pred);
                            String npred = "";
                            if(pname.equals("not"))
                                npred = getPredName(getArgument(pred,1));
                            if(requestable(pred,"") || global(pred,"") || (!npred.equals("") && global(npred,"")))
                            {
                                /* Get the remaining part of the body of the clause and extract
                                 * the description predicates
                                 */
                                Vector supportVec = new Vector(0,1);
                                String support = "";
                                Vector globVec = new Vector(0,1);
                                for(int tok=0;tok<pass.size();tok++)
                                {
                                    String token = (pass.elementAt(tok)).toString();
                                    // Unification needed below for those predicates that were inherited
                                    token = unify(token,complement_rem,null);
                                    boolean passFlag;
                                    // Test whether or not the current token is provable with real bindings
                                    QueryResult tokq = queryResult("",unify(token,accumulatedRealBindings,null));
                                    if(tokq.count < 0)
                                        passFlag = false;
                                    else
                                        passFlag = true;
                                    
                                    /* Accumulate support strings for each token,
                                     * and recurse till leaves if it is not global.
                                     */
                                    String rv = getGlobalSupports(token, rem, accumulatedRealBindings, passFlag);
                                    Vector vrv = getGlobalSupportVector(token, rem, accumulatedRealBindings, passFlag);
                                    if(rv != null)
                                    {
                                        if(support.equals(""))
                                        {
                                            support = rv;
                                            globVec.addElement(rv);
                                        }
                                        else
                                        {
                                            support = support + Constants.DELIM + rv;
                                            globVec.addElement(rv);
                                        }
                                    }
                                    if(supportVec.isEmpty())
                                        supportVec = (Vector) vrv.clone();
                                    else
                                    {
                                        Vector supportVecn = new Vector(0,1);
                                        int svs = supportVec.size();
                                        for(int svi=0;svi<svs;svi++)
                                        {
                                            String ssi = supportVec.elementAt(svi).toString();
                                            for(int svj=0;svj<vrv.size();svj++)
                                            {
                                                String ssj = vrv.elementAt(svj).toString();
                                                supportVecn.addElement(ssi + Constants.DELIM + ssj);
                                            }
                                            if(vrv.size() == 0)
                                                supportVecn.addElement(ssi);
                                        }
                                        supportVec = supportVecn;
                                    }
                                }
                                /*globVec = removeDuplicates(globVec);
                                for(int tok=0;tok<globVec.size();tok++)
                                {
                                    if(tok == 0)
                                        support = globVec.elementAt(tok).toString();
                                    else
                                        support = support + Constants.DELIM + globVec.elementAt(tok);
                                }*/
                                
                                String uPred = unify(pred,rem,null);   // Apply as many bindings as we can
                                for(int suppi=0;suppi<supportVec.size();suppi++)
                                {
                                    Vector ch = new Vector(0,1);
                                    //ch.addElement(uPred + Constants.DELIM + support);
                                    ch.addElement(uPred + Constants.DELIM + supportVec.elementAt(suppi));
                                    child.addElement(ch);
                                }
                                if(supportVec.size() == 0)
                                {
                                    Vector ch = new Vector(0,1);
                                    ch.addElement(uPred);
                                    child.addElement(ch);
                                }
                            }
                        }
                        
                        // Now create or add to a set of candidate counter-requests as a Vector
                        if(v == null)
                            v = new Vector(0,1);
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
                            Vector nv = new Vector(0,1);
                            for(int k=0;k<v.size();k++)
                                for(int l=0;l<child.size();l++)
                                {
                                    /*if(l == 0)
                                        ((Vector)(v.elementAt(k))).addAll((Vector)(child.elementAt(l)));
                                    else
                                    {
                                        Vector build = new Vector((Vector)(v.elementAt(k)));
                                        build.addAll((Vector)(child.elementAt(l)));
                                        v.addElement(build);
                                    }*/
                                    Vector build = new Vector((Vector)(v.elementAt(k)));
                                    build.addAll((Vector)(child.elementAt(l)));
                                    nv.addElement(build);
                                }
                            v = nv;
                        }
                    }
                }
                if(v != null)
                {
                    for(int j=0;j<v.size();j++)
                    {
                        /*if(realBind == null)
                            System.out.println("Element " + j + ": " + (v.elementAt(j)).toString());*/
                        Hashtable sim = (Hashtable) unifier.clone();
                        sim.putAll(qres);
                        sim.putAll(realBinding);
                        if(simulateQuery(head,sim,(Vector)v.elementAt(j)))
                            clause.addElement((Vector)(v.elementAt(j)));
                    }
                }
            }
            if(realBind == null)
            {
                current = System.currentTimeMillis();
                if(Debug.on)
                    Debug.println(ModuleName, Debug.DETAIL,
                            "Request set " + reqSetCount + ": " + (current-last) + " milliseconds");
                last = current;
                reqSetCount++;
            }
        }
        if(realBind == null)
            if(Debug.on)
                Debug.println(ModuleName, Debug.DETAIL,
                        "#Counter-Request sets generated before minimization: " + clause.size());
        clause = minimize(clause);
        if(realBind == null)
            if(Debug.on)
            {
                Debug.println(ModuleName, Debug.DETAIL,
                        "#Counter-Request sets generated after minimization: " + clause.size());
                for(int i=0;i<clause.size();i++)
                	Debug.println(ModuleName, Debug.DETAIL,"Alternative " + i + ": " + clause.elementAt(i));
            }
        
        //Testing
        negTest = SpherePrefs.getProperty("NegotiationTesting");
        if(negTest != null && negTest.equals("on"))
        {
            if(clause != null && clause.size() > 0 && depthPath >= fullDepth)
                fullDepth = depthPath;
            depthPath--;
        }
        return clause;
    }
    
    public Vector getValidAlternativeOffers(String kb, String head, Hashtable unifier, Hashtable realBind,
            Vector pSupport, Hashtable pVars)
    {
        // 'unifier' key is always a variable, and the value (date) is always a logical constant
        if(!kb.equals("") && !kb.equals(getKB()))
        {
            try{
                if(!(consultAndExpand(kb)))
                    return null;
            } catch(Exception e) {e.printStackTrace();}
            if((getKB()).equals(""))
                setKB(kb);
        }
        
        Vector clause = new Vector(0,1);   // List of candidate predicates that will be returned by this method
        Enumeration e = unifier.keys();
        Vector<Variable> vars = new Vector<Variable>(0,1);
        while(e.hasMoreElements())
        {
            Variable var = (Variable) Util.textToTerm(e.nextElement().toString());
            vars.addElement(var);
        }
        Compound chead = (Compound) Util.textToTerm(head);
        int arity = chead.arity();
        Term tarr[] = new Term[arity];
        Vector varSubsts = new Vector(0,1);
        for(int i=0;i<arity;i++)
        {
            boolean change = true;
            Term narg = chead.arg(i+1);
            tarr[i] = narg;
            if(narg instanceof Variable)
            {
                Variable varg = (Variable) narg;
                if(vars.contains(varg))
                    change = false;
            }
            if(narg instanceof Compound)    // If head is a conjunction, each argument will be a Compound
                change = false;
            if(change)
                varSubsts.addElement(i);
        }
        String hname = chead.name();
        Compound qhead = new Compound(hname,tarr);
        int vsub = varSubsts.size();
        for(int i=0;i<vsub;i++)
        {
            int pos = java.lang.Integer.parseInt(varSubsts.elementAt(i).toString());
            Variable dvar = uniqVar(qhead,"");
            tarr[pos] = dvar;
            qhead = new Compound(hname,tarr);
        }
        
        // Now run the query string to obtain the valid bindings to unify with
        String uhead = unify(qhead.toString(),unifier,null);
        Query qv = new Query("term_variables((" + uhead + "),LISTgetValidAlternativeOffers)");
        Hashtable hv = qv.oneSolution();
        //QueryResult qvars = queryResult("","term_variables((" + uhead + "),List)");
        QueryResult voff = queryResult("",uhead);
        
        /* Use 'clause' predicate to get predicate bodies. Query each body to figure out
         * which ones evaluate to true. Get support predicates the same way as we do with
         * counter-requests and counter-policies
         */
        String unoff = qhead.toString();
        String bod = "BODYgetValidAlternativeOffers";
        String cls = "clause((" + unoff + ")," + bod + ")";
        Hashtable bodies[] = (queryResult("",cls)).result;
        for(int i=0;i<voff.count;i++)
        {
            Hashtable res = voff.result[i];
            //Hashtable supportVars = qvars.result[0];
            Hashtable supportVars = hv;
            supportVars.remove("LISTgetValidAlternativeOffers");
            Enumeration se = supportVars.keys();
            while(se.hasMoreElements())
            {
                Object sekey = se.nextElement();
                Object seval = res.get(sekey);
                if(seval == null)
                    supportVars.put(sekey,sekey);
                else
                    supportVars.put(sekey,seval);
            }
            Vector supports = new Vector(0,1);
            for(int j=0;j<bodies.length;j++)
            {
                String body = bodies[j].get(bod).toString();
                body = replaceOldVarsAfterSubst(body,bodies[j],bod);
                if(!body.equals("true"))
                {
                    String ubody = unify(body,res,null);
                    QueryResult qbody = queryResult("",ubody);
                    if(qbody.count >= 0)
                    {
                        Compound cbody = (Compound) Util.textToTerm(body);
                        Vector bterms = getTokens(cbody);
                        int bsize = bterms.size();
                        String supportStr = "";
                        for(int k=0;k<bsize;k++)
                        {
                            String nextBPred = bterms.elementAt(k).toString();
                            boolean excl = containsVars(nextBPred,unifier,null);
                            boolean incl = containsVars(nextBPred,supportVars,null);
                            if(incl && !excl)
                            {
                                /* Accumulate support strings for each token,
                                 * and recurse till leaves if it is not global.
                                 */
                                String rv = getGlobalSupports(nextBPred, supportVars, supportVars, true);
                                if(!(rv == null || rv.equals("")))
                                {
                                    if(supportStr.equals(""))
                                        supportStr = rv;
                                    else
                                        supportStr = supportStr + Constants.DELIM + rv;
                                }
                            }
                        }
                        if(!supportStr.equals(""))
                            supports.addElement(supportStr);
                    }
                }
            }
            String off = unify(unoff,res,null);
            int nsupp = supports.size();
            Vector vof = new Vector(1,0);
            for(int j=0;j<nsupp;j++)
                vof.addElement(off + Constants.DELIM + supports.elementAt(j));
            if(vof.size() == 0)
                vof.addElement(off);
            clause.addElement(vof);
        }
        clause = rankOffers(unify(head,unifier,null),clause);
        return clause;
    }
    
    /* Generate a unique Variable that is not present in the argument Term
     */
    private static Variable uniqVar(Term t, String defaultStr)
    {
        if(defaultStr == null || defaultStr.equals(""))
            defaultStr = "Dummy";
        Variable v = new Variable(defaultStr);
        if(t != null)
        {
            String term = t.toString();
            String qterm = "term_variables(("+term+"),LISTuniqVar)";
            //QueryResult qr = queryResult("",qterm);
            //Hashtable vars = (Hashtable) qr.result[0].clone();
            Query q = new Query(qterm);
            Hashtable vars = q.oneSolution();
            vars.remove("LISTuniqVar");
            String subStr = new String(defaultStr);
            boolean first = true;
            int count = 0;
            while(vars.containsKey(subStr))
            {
                if(first)
                {
                    subStr = subStr + "_" + count;
                    first = false;
                    count++;
                }
                else
                {
                    int occ = subStr.lastIndexOf('_');
                    subStr = subStr.substring(0,occ) + "_" + count;
                    count++;
                }
            }
            v = new Variable(subStr);
        }
        return v;
    }
    
    /* Rank predicates based on how closely the sets of parameters match the given predicate
     */
    private Vector rankOffers(String fullpred, Vector v)
    {
        String pred = (new StringTokenizer(fullpred,Constants.DELIM)).nextToken();
        Vector ranked = (Vector) v.clone();
        int size = v.size();
        if(size == 0)
            return v;
        Compound predc = (Compound) Util.textToTerm(pred);
        int arity = predc.arity();
        Term predt[] = new Term[arity];
        for(int i=0;i<arity;i++)
        {
            Term narg = predc.arg(i+1);
            predt[i] = narg;
        }
        
        /* Get the matching indices that indicate how 'close' each alternative
         * is to the original offer.
         */
        int match[] = new int[size];
        Vector matchedParameters[] = new Vector[size];
        if(v.elementAt(0) instanceof Vector)
        {
            for(int i=0;i<size;i++)
            {
                String s = ((Vector) v.elementAt(i)).elementAt(0).toString();
                s = (new StringTokenizer(s,Constants.DELIM)).nextToken();
                Compound c = (Compound) Util.textToTerm(s);
                int car = c.arity();
                Vector parList = new Vector(0,1);
                for(int j=0;j<car;j++)
                {
                    Term narg = c.arg(j+1);
                    if(narg.equals(predt[j]))
                    {
                        match[i] ++;
                        parList.addElement(i);
                    }
                }
                matchedParameters[i] = parList;
            }
        }
        else if(v.elementAt(0) instanceof String)
        {
            for(int i=0;i<size;i++)
            {
                String s = v.elementAt(i).toString();
                s = (new StringTokenizer(s,Constants.DELIM)).nextToken();
                Compound c = (Compound) Util.textToTerm(s);
                int car = c.arity();
                Vector parList = new Vector(0,1);
                for(int j=0;j<car;j++)
                {
                    Term narg = c.arg(j+1);
                    if(narg.equals(predt[j]))
                    {
                        match[i] ++;
                        parList.addElement(i);
                    }
                }
                matchedParameters[i] = parList;
            }
        }
        
        /* Now sort the argument Vector based on the obtained indices.
         */
        for(int i=0;i<size-1;i++)
        {
            for(int j=0;j<size-i-1;j++)
            {
                int m1 = match[j];
                int m2 = match[j+1];
                if(m2 > m1)
                {
                    String temp = ranked.elementAt(j).toString();
                    ranked.set(j,ranked.elementAt(j+1));
                    ranked.set(j+1,temp);
                    match[j] = m2;
                    match[j+1] = m1;
                    Vector tempv = matchedParameters[j];
                    matchedParameters[j] = matchedParameters[j+1];
                    matchedParameters[j+1] = tempv;
                }
            }
        }
        
        return ranked;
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
        //Vector exclude = new Vector(0,1);   // Mark a dominated element so it won't be examined again
        for(int i=0;i<v1.size();i++)
        {
            String s1 = (v1.elementAt(i)).toString();
            String st1 = (new StringTokenizer(s1,Constants.DELIM)).nextToken();
            String termi = convertToCNF(v1.elementAt(i).toString());
            boolean flag = false;
            for(int j=0;j<v2.size();j++)
            {
                /*if(exclude.contains(j))
                    continue;*/
                String s2 = (v2.elementAt(j)).toString();
                String st2 = (new StringTokenizer(s2,Constants.DELIM)).nextToken();
                String termj = convertToCNF(v2.elementAt(j).toString());
                //if(dominatesTerm(s1,s2))
                //if(dominatesTerm(st1,st2))
                if(!(dominatesTerm(termi,termj,null) == null))
                {
                    flag = true;
                    //exclude.addElement(j);
                    break;
                }
            }
            if(!flag)
                return false;
        }
        return true;
    }

    /* Simple Bubble sort (ascending lexicographical order of Strings) routine for a Vector
     * Maybe convert this later to use the 'compare' predicate instead of the Java string comparator.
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
                //String st1 = (new StringTokenizer(s1,Constants.DELIM)).nextToken();
                //String st2 = (new StringTokenizer(s2,Constants.DELIM)).nextToken();
                if(s1.compareTo(s2) > 0)
                //if(st1.compareTo(st2) > 0)
                {
                    temp = s1;
                    v.set(j,s2);
                    v.set(j+1,temp);
                }
            }
        }
        return v;
    }

    String convertToCNF(String tokens)
    {
        StringTokenizer st = (new StringTokenizer(tokens,Constants.DELIM));
        String term = "";
        while(st.hasMoreTokens())
        {
            if(term.equals(""))
                term = "(" + st.nextToken() + ")";
            else
                term = term + ",(" + st.nextToken() + ")";
        }
        return term;
    }
    
    public Vector removeDuplicates(Vector set)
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
                String termi = convertToCNF(set.elementAt(i).toString());
                String termj = convertToCNF(set.elementAt(j).toString());
                if(identicalTerms(termi,termj,null) != null)
                //if(identicalTerms((set.elementAt(i)).toString(),(set.elementAt(j)).toString()))
                {
                    marked[j] = true;
                    continue;
                }
                if(dominatesTerm(termi,termj,null) != null)
                //if(dominatesTerm((set.elementAt(i)).toString(),(set.elementAt(j)).toString()))
                {
                    marked[j] = true;
                    continue;
                }
                if(dominatesTerm(termj,termi,null) != null)
                //if(dominatesTerm((set.elementAt(j)).toString(),(set.elementAt(i)).toString()))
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

    // Return true is s1 dominates s2 (i.e. s1 is more general than s2) modulo variable names
    boolean dominatesTerm(String st1, String st2)
    {
        String s1 = (new StringTokenizer(st1,Constants.DELIM)).nextToken();
        String s2 = (new StringTokenizer(st2,Constants.DELIM)).nextToken();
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
        //boolean flag1 = true;
        //boolean flag2 = true;
        Hashtable check = new Hashtable();
        for(int i=0;i<vlist.size();i++)
            check.put(vlist.elementAt(i),vlist.elementAt(i));
        if(containsVars(s2,check,null))
            return false;
        else
            return true;
        /*for(int i=0;i<vlist.size();i++)
        {
            if(!containsVars(s1,uniq.result[0],null))
                flag1 = false;
            if(!containsVars(s2,uniq.result[0],null))
                flag2 = false;
        }
        if(flag1)
            return true;
        else
            return false;*/
    }

    // Return true is s1 dominates s2 (i.e. s1 is more general than s2) with identical variable names
    public synchronized Hashtable dominatesTerm(String s1, String s2, Hashtable substitutions)
    {
        if(substitutions == null)
            substitutions = new Hashtable();
        Term t1 = Util.textToTerm(s1);
        Term t2 = Util.textToTerm(s2);
        if(t1.isAtom() || t1.isFloat() || t1.isInteger() || t1.isJBoolean() || t1.isJRef() || t1.isJVoid())
        //if(t1.isAtom() || t1.isFloat() || t1.isInteger() || t1.isJTrue() || t1.isJFalse() || t1.isJNull()
        //        || t1.isJObject() || t1.isJRef() || t1.isJVoid())
        {
            if(!((t1.toString()).equals(t2.toString())))
                return null;
            else
            {
                substitutions.put(t1.toString(),t2.toString());
                return substitutions;
            }
        }
        if(t1.isVariable() && t2.isVariable())
        {
            substitutions.put(t1.toString(),t2.toString());
            return substitutions;
        }
        if(!(t1.isCompound() && t2.isCompound()))
            return null;
        Compound c1 = (Compound) t1;
        Compound c2 = (Compound) t2;
        String name1 = c1.name();
        String name2 = c2.name();
        Vector v1 = new Vector(0,1);
        Vector v2 = new Vector(0,1);
        v1 = getTokens(c1);
        if(v1.size() == 0)
            return new Hashtable();
        v2 = getTokens(c2);
        if(v1.size() <= v2.size())
        {
            boolean cnf;
            if(v1.size() < v2.size())
                cnf = true;
            else
            {
                if(v1.size() == 1)
                {
                    cnf = false;
                    Compound cv1 = (Compound) v1.remove(0);
                    Compound cv2 = (Compound) v2.remove(0);
                    if(!(cv1.name().equals(cv2.name())))
                        return null;
                    if(cv1.arity() != cv2.arity())
                        return null;
                    for(int i=0;i<cv1.arity();i++)
                    {
                        v1.addElement(cv1.arg(i+1));
                        v2.addElement(cv2.arg(i+1));
                    }
                }
                else
                    cnf = true;
            }
            int mark = 0;
            for(int i=0;i<v1.size();i++)
            {
                String ns1 = v1.elementAt(i).toString();
                Term next1 = Util.textToTerm(ns1);
                boolean dom = false;
                int j;
                int max = v2.size();
                if(!cnf)
                {
                    mark = i;
                    max = i+1;
                }
                for(j=mark;j<max;j++)
                {
                    String ns2 = v2.elementAt(j).toString();
                    Term next2 = Util.textToTerm(ns2);
                    if(next1.type() != next2.type())
                    {
                        if(next1.type() == jpl.fli.Prolog.VARIABLE)
                        {
                            if(next2.type() == jpl.fli.Prolog.COMPOUND)
                            {
                                Hashtable temph = new Hashtable();
                                temph.put(ns1,ns1);
                                if(containsVars(ns2,temph,null))
                                {
                                    if(cnf)
                                        continue;
                                    else
                                        return null;
                                }
                                else
                                {
                                    if(!substitutions.containsKey(ns1))
                                    {
                                        substitutions.put(ns1,next2);
                                        dom = true;
                                        break;
                                    }
                                    else
                                    {
                                        Compound com2 = (Compound) next2;
                                        String mval = substitutions.get(ns1).toString();
                                        if(!(com2.toString().equals(mval)))
                                        {
                                            if(cnf)
                                                continue;
                                            else
                                                return null;
                                        }
                                    }
                                }
                            }
                            else
                            {
                                if(!substitutions.containsKey(ns1))
                                {
                                    substitutions.put(ns1,next2);
                                    dom = true;
                                    break;
                                }
                                else
                                {
                                    Term ter2 = (Term) next2;
                                    String mval = substitutions.get(ns1).toString();
                                    if(!(ter2.toString().equals(mval)))
                                    {
                                        if(cnf)
                                            continue;
                                        else
                                            return null;
                                    }
                                }
                            }
                        }
                        else
                        {
                            if(cnf)
                                continue;
                            else
                                return null;
                        }
                    }
                    else
                    {
                        if(next1.isVariable())
                        {
                            if(substitutions.containsKey(ns1))
                            {
                                Variable var2 = (Variable) next2;
                                String mval = substitutions.get(ns1).toString();
                                if(!(var2.toString().equals(mval)))
                                {
                                    if(cnf)
                                        continue;
                                    else
                                        return null;
                                }
                            }
                            else
                            {
                                substitutions.put(ns1,next2);
                                dom = true;
                                break;
                            }
                        }
                        else if(next1.isCompound())
                        {
                            Hashtable retsub = dominatesTerm(ns1,ns2,substitutions);
                            if(retsub != null)
                            {
                                substitutions.putAll(retsub);
                                dom = true;
                                break;
                            }
                            if(cnf)
                                continue;
                            else
                                return null;
                        }
                        else if(!((next1.toString()).equals(next2.toString())))
                        {
                            if(cnf)
                                continue;
                            else
                                return null;
                        }
                    }
                    dom = true;
                    break;
                }
                if(!dom)
                    return null;
                else
                    mark = j+1;
                if(v1.size()-i-1 > v2.size()-mark)
                    return null;
            }
            return substitutions;
        }
        return null;
    }

    // Check whether two request sets are identical modulo variable names
    boolean identicalRequestSets(Vector v1, Vector v2)
    {
        if(v1.size() != v2.size())
            return false;
        for(int i=0;i<v1.size();i++)
        {
            String term1 = convertToCNF(v1.elementAt(i).toString());
            String term2 = convertToCNF(v2.elementAt(i).toString());
            if(identicalTerms(term1,term2,null) == null)
            //if(!identicalTerms((v1.elementAt(i)).toString(),(v2.elementAt(i)).toString()))
                return false;
        }
        return true;
    }

    // Check whether two requests are identical modulo variable names
    synchronized boolean identicalTerms(String st1, String st2)
    {
        String s1 = (new StringTokenizer(st1,Constants.DELIM)).nextToken();
        String s2 = (new StringTokenizer(st2,Constants.DELIM)).nextToken();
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
    
    // Check whether two Prolog terms are identical modulo variable names
    public synchronized Hashtable identicalTerms(String s1, String s2, Hashtable substitutions)
    {
        if(substitutions == null)
            substitutions = new Hashtable();
        Term t1 = Util.textToTerm(s1);
        Term t2 = Util.textToTerm(s2);
        if(t1.isAtom() || t1.isFloat() || t1.isInteger() || t1.isJBoolean() || t1.isJRef() || t1.isJVoid())
        //if(t1.isAtom() || t1.isFloat() || t1.isInteger() || t1.isJTrue() || t1.isJFalse() || t1.isJNull()
        //        || t1.isJObject() || t1.isJRef() || t1.isJVoid())
        {
            if(!((t1.toString()).equals(t2.toString())))
                return null;
            else
            {
                substitutions.put(t1.toString(),t2.toString());
                return substitutions;
            }
        }
        if(t1.isVariable() && t2.isVariable())
        {
            substitutions.put(t1.toString(),t2.toString());
            return substitutions;
        }
        if(!(t1.isCompound() && t2.isCompound()))
            return null;
        Compound c1 = (Compound) t1;
        Compound c2 = (Compound) t2;
        if(c1.name().equals(c2.name()) && c1.arity() == c2.arity())
        {
            for(int i=0;i<c1.arity();i++)
            {
                String ns1 = c1.arg(i+1).toString();
                String ns2 = c2.arg(i+1).toString();
                Term next1 = Util.textToTerm(ns1);
                Term next2 = Util.textToTerm(ns2);
                if(next1.isAtom() || next1.isFloat() || next1.isInteger() || next1.isJBoolean() || next1.isJRef() || next1.isJVoid())
                //if(next1.isAtom() || next1.isFloat() || next1.isJNull() || next1.isJTrue() || next1.isJFalse()
                //        || next1.isInteger() || next1.isJObject() || next1.isJRef() || next1.isJVoid())
                {
                    if(!((next1.toString()).equals(next2.toString())))
                        return null;
                }
                else if(next1.isCompound() && next2.isCompound())
                {
                    substitutions = identicalTerms(ns1,ns2,substitutions);
                    if(substitutions == null)
                        return null;
                }
                else if(next1.isVariable() && next2.isVariable())
                {
                    if(substitutions.containsKey(ns1))
                    {
                        Variable v2 = (Variable) next2;
                        String mval = substitutions.get(ns1).toString();
                        if(!(v2.equals((Variable)Util.textToTerm(mval))))
                            return null;
                    }
                    else if(substitutions.containsValue(ns2))
                    {
                        String key = "";
                        Enumeration e = substitutions.keys();
                        while(e.hasMoreElements())
                        {
                            String ne = e.nextElement().toString();
                            String mval = substitutions.get(ne).toString();
                            if(mval.equals(ns2))
                            {
                                key = ne;
                                break;
                            }
                        }
                        if(key.equals(""))
                            return null;
                        Variable v1 = (Variable) next1;
                        if(!(v1.equals((Variable)Util.textToTerm(key))))
                            return null;
                    }
                    else
                        substitutions.put(ns1,ns2);
                }
                else if(!((next1.toString()).equals(next2.toString())))
                    return null;
            }
            return substitutions;
        }
        return null;
    }

    /* Returns the set of unprovable predicates that prevent the request (argument)
	 * from being satisfied. Each such predicate has the opposite sphere ID as an argument.
	 */
	public synchronized Vector unsatisfiedPolicies(String kb, String head, Hashtable unifier)
	{
		// unifier key is always a variable, and data is always a logical constant
		if(!kb.equals("") && !kb.equals(getKB()))
		{
			/*Query kbq = new Query("consult('" + kb + "')");
            boolean hasSoln = kbq.hasSolution();
            kbq.close();
			if(!hasSoln)
				return null;*/
            try{
                if(!(consultAndExpand(kb)))
                    return null;
            } catch(Exception e) {e.printStackTrace();}
            if((getKB()).equals(""))
                setKB(kb);
		}
		
		Vector clause;
		Vector temp;
        String b = "BunsatisfiedPolicies";
		String sq = "clause((" + head + ")," + b + ")";
        Hashtable ht[] = (queryResult("",sq)).result;
		clause = new Vector(0,1);
		// Implicit assumption that tail is CNF of ground terms; modify this later
		for(int i=0;i<ht.length;i++)
		{
			Vector v = null;
			Object o = ht[i].get(b);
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
        String f = "FUNCTORrequestable";
        String a = "ARITYrequestable";
        String qfunc = "functor((" + s + ")," + f + "," + a + ")";
        QueryResult qr = queryResult("",qfunc);
	    if(qr.count <= 0)
	        return false;
        String func = ((qr.result[0]).get(f)).toString();
		String query = "requestable((" + func + "))";
		qr = queryResult("",query);
		if(qr.count >= 0)
			// predicate 's' is globally requestable
			return true;
		else
        {
            // Check whether id is an empty string
            if(id == null || id.equals(""))
                return false;
            query = "requestable((" + func + ")," + id + ")";
            qr = queryResult("",query);
            if(qr.count >= 0)
                // entity 'id' is aware of predicate 's'
                return true;
            else
                return false;
        }
	}
    
    public boolean statePredicate(String s)
    {
        QueryResult qr = queryResult("","statePred((" + s + "))");
        if(qr.count < 0)
            return false;
        else
            return true;
    }
	    
    /* 'sid' represents a SphereID.
     * This method tries to find out if 's' is global in general (if 'sid' is blank),
     * or if 's' is recognizable to 'sid' (shared namespace).
     */ 
    public synchronized boolean global(String s, String sid)
    {
        Term ts = Util.textToTerm(s);
        if(ts.isAtom())
        {
            String query = "global(" + s + ")";
            QueryResult qr = queryResult("",query);
            if(qr.count >= 0)
                // Check if query can be sent to sphere 'sid'
                return true;
            else
                return false;
        }
        else if(ts.isCompound())
        {
            // Get predicate string (functor)
            String qfunc = "functor((" + s + "),FUNCTORglobal,ARITYglobal)";
            QueryResult qr = queryResult("",qfunc);
            if(qr.count <= 0)
                return false;
            // Check whether id is an empty string whenever we handle global/2
            String predname = ((qr.result[0]).get("FUNCTORglobal")).toString();
            String query = "global(" + predname + ")";
            qr = queryResult("",query);
            if(qr.count >= 0)
                // Check if query can be sent to sphere 'sid'
                return true;
            else
                return false;
        }
        else
            return true;
    }

    public String getPredName(String clause)
    {
        String qfunc = "functor((" + clause + "),FUNCTORgetPredName,ARITYgetPredName)";
        QueryResult qr = queryResult("",qfunc);
        if(qr.count <= 0)
            return null;
        return ((qr.result[0]).get("FUNCTORgetPredName")).toString();
    }
    
    /* Given a clause, return the negative predicate name.
     * NOTE: 'clause' can be either positive or negative,
     * the reverse modality clause name will be returned.
     */
    public String getNegativePredName(String clause)
    {
        String qfunc = "functor((" + clause + "),FUNCTORgnpn,ARITYgnpn)";
        QueryResult qr = queryResult("",qfunc);
        if(qr.count <= 0)
            return null;
        String cname = ((qr.result[0]).get("FUNCTORgnpn")).toString();
        qr = queryResult("","negative((" + cname + "),NEGATIVEgnpn)");
        if(qr.count <= 0)
        {
            QueryResult qr1 = queryResult("","negative(NEGATIVEgnpn,(" + cname + "))");
            if(qr1.count <= 0)
                return null;
            return ((qr1.result[0]).get("NEGATIVEgnpn")).toString();
        }
        return ((qr.result[0]).get("NEGATIVEgnpn")).toString();
    }
    
    public synchronized String getNegativePred(String clause)
    {
        Term t = Util.textToTerm(clause);
        if(t.isCompound())
        {
            Compound c = (Compound) t;
            Term tarr[] = new Term[c.arity()];
            for(int i=0;i<c.arity();i++)
                tarr[i] = c.arg(i+1);
            Compound rc = new Compound(getNegativePredName(clause),tarr);
            return rc.toString();
        }
        else
            return null;
    }
    
    public synchronized boolean assertNegative(String stmt)
    {
        String nstmt = getNegativePred(stmt);
        if(present(nstmt))
            return true;
        QueryResult nprov = queryResult("",nstmt);
        if(nprov.count == 0)
            return true;
        if(nprov.count > 0)
        {
            Hashtable h = nprov.result[0];
            Vector v = (Vector) h.values();
            boolean allvars = true;
            for(int i=0;i<v.size();i++)
            {
                Term t = Util.textToTerm(v.elementAt(i).toString());
                if(!(t.isVariable()))
                {
                    allvars = false;
                    break;
                }
            }
            if(allvars)
                return true;
        }
        if(present(stmt))
        {
            // Un-assert 'stmt' so that introduction of negative does not leave database in inconsistent state
            if(!removeStatement(stmt))
                return false;
        }
        else
        {
            QueryResult provable = queryResult("",stmt);
            if(provable.count == 0)
            {
                String b = "BODYassertNegative";
                QueryResult cls = queryResult("","clause((" + stmt + ")," + b + ")");
                for(int i=0;i<cls.count;i++)
                {
                    String bodi = cls.result[i].get(b).toString();
                    if(queryResult("",bodi).count >= 0)
                    {
                        Vector toks = getTokens(Util.textToTerm(bodi));
                        // Conflict found
                        // Rectify conflict by invalidating one or more of the clauses within 'Body'
                    }
                }
            }
            else if(provable.count > 0)
            {
                Hashtable h = provable.result[0];
                Vector v = (Vector) h.values();
                boolean allvars = true;
                for(int i=0;i<v.size();i++)
                {
                    Term t = Util.textToTerm(v.elementAt(i).toString());
                    if(!(t.isVariable()))
                    {
                        allvars = false;
                        break;
                    }
                }
                if(allvars)
                {
                    // Statement is provable universally
                }
            }
        }
        return addStatement(nstmt);
    }
    
    public String getArgument(String clause, int ind)
    {   // 'ind' starts from 1: argument number in the predicate
        Compound c = (Compound) Util.textToTerm(clause);
        if(ind < 1 || ind > c.arity())
            return "";
        return c.arg(ind).toString();
        /*QueryResult qr = queryResult("","arg(" + ind + "," + clause + ",Arg)");
        if(qr.count <= 0)
            return "";
        return (qr.result[0].get("Arg")).toString();*/
    }
    
    /* If the argument Term contains one or more variables, return 'true',
     * otherwise return 'false'.
     */
    public boolean containsVariables(String term)
    {
        if(term == null || term.equals(""))
            return false;
        String q = "term_variables((" + term + "),LISTcontainsVariables)";
        Query qq = new Query(q);
        Hashtable h = qq.oneSolution();
        /*QueryResult qr = queryResult("",q);
        if(qr.count <= 0)
            return false;
        Hashtable h = qr.result[0];*/
        if(h.size() == 1)
            return false;
        else
            return true;
    }

    /* Return true if the two strings share one or more variables.
     */
    public boolean shareVars(String s1, String s2)
    {
        if(s1 == null || s1.equals("") || s2 == null || s2.equals(""))
            return false;
        String q = "term_variables((" + s1 + "),LISTshareVars)";
        Query qq = new Query(q);
        Hashtable h = qq.oneSolution();
        h.remove("LISTshareVars");
        if(containsVars(s2,h,null))
            return true;
        else
            return false;
    }
    
    /* Return the clause reference number
     */
    public long getClauseRef(String clause)
    {
        Compound cclause = (Compound) Util.textToTerm(clause);
        String cname = cclause.name();
        String cbody = "Body";
        String chead = new String(clause);
        if(cname.equals(":-"))
        {
            chead = cclause.arg(1).toString();
            cbody = "(" + cclause.arg(2).toString() + ")";
        }
        String qclause = "clause((" + chead + ")," + cbody + ",REFERENCEgetClauseRef)";
        QueryResult qrclause = queryResult("",qclause);
        if(qrclause.count <= 0)
            return -1;
        if(qrclause.count > 1)
        {   // We are assuming that the latest clause to be added has the highest reference number
            // This may not always be true (but works 99% of the time), but is a short cut for now.
            long maxRef = 0;
            for(int i=0;i<qrclause.count;i++)
            {
                long qref = Long.parseLong(qrclause.result[i].get("REFERENCEgetClauseRef").toString());
                if(qref > maxRef)
                    maxRef = qref;
            }
            return maxRef;
        }
        return Long.parseLong(qrclause.result[0].get("REFERENCEgetClauseRef").toString());
    }
    
    /* This method will be used to perform functions similar to forward chaining,
     * though the result may not (and need not) be complete. It will make use of ECA
     * (Event-Condition-Action) policies to add or remove statement(s) from the database.
     */
    public synchronized void chainEventAction(String stmt)
    {
        QueryResult body = queryResult("","clause(update,BODYchainEventAction)");
        for(int i=0;i<body.count;i++)
        {
            String s = body.result[i].get("BODYchainEventAction").toString();
            queryResult("",s);
        }
        return;
    }
    
    public boolean checkConsistency(String kb, String s1, String s2)
    {
        /* Check whether or not s1 and s2 are consistent with one another
         * within my local database and policy 'kb'; meant to check whether
         * offers are consistent with requests, if not consistent, return
         * policies that have yet to be satisfied.
         */
        if(!kb.equals(""))
        {
            String currkb = getKB();
            if(!currkb.equals(kb))
                queryResult(kb,"");
        }
        // Check if s1 and s2 together return one or more solutions.
        // If s2 is empty or null, check if s1 is consistent with the database so far.
        if(s1 == null || s1.equals(""))
        {
            if(s2 == null || s2.equals(""))
            {
                // Check if the database is self-consistent
            }
            else
            {
                String ns2 = getNegativePred(s2);
                if(queryResult("","(not(" + s2 + "));(" + ns2 + ")").count >= 0)
                    return false;
            }
        }
        else if(s2 == null || s2.equals(""))
        {
            String ns1 = getNegativePred(s1);
            if(queryResult("","(not(" + s1 + "));(" + ns1 + ")").count >= 0)
                return false;
        }
        else
        {
            String query = "(" + s1 + "),(" + s2 + ")";
            QueryResult qr = queryResult("",query);
            if(qr.count < 0)
                return false;
        }
        
        // How can two statements be inconsistent?
        // One must prove the negative of the other. Therefore, we need a way to assert or derive negatives
        // rather than just use negation by failure.
        
        return true;
    }

	public PolicyEngine()
	{
        //negThreadName = parentName;
	}
	
	public PolicyEngine(String kb)
	{
		knowledgeBase = kb;
        //negThreadName = parentName;
	}

    /* Returns true if the argument indicates the head of a user-understandable predicate, else false.
     */
    private boolean userPred(String head)
    {
        if(head.equals(""))
            return true;
        String fct = getPredName(head);
        if(fct.equals("initialize"))
            return false;
        return true;
    }
    
    /*
     * Return a Vector of policy statements.
     * Each element in the Vector is either a String (fact) or a Vector (head, clause).
     * Assume filename contains the absolute path.
     */
    public synchronized Vector getPolicyList(String filename) throws FileNotFoundException,IOException
    {
        String cfile = SpherePrefs.getProperty("PolicyConsole");
        if(cfile == null || cfile.equals(""))
        {
            if(Debug.on)
                Debug.println(ModuleName,Debug.WARNING,"No Console specified. Trying to create one in CWD: 'console.pl'");
            cfile = "console.pl";
        }
        Query ql = new Query("tell('" + cfile + "'),listing,told");
        if(!(ql.hasSolution()))
            return null;
        if(!filename.equals(""))
        {
            queryResult(filename,"");
            ql = new Query("tell('" + cfile + ".1'),listing,told");
            if(!(ql.hasSolution()))
                return null;
        }
        FileReader fr = new FileReader(cfile);
        BufferedReader br = new BufferedReader(fr);
        Vector preds = new Vector(0,1);
        String pred = "";
        String s;
        String head = "";
        
        /* Assume that every new clause begins on a new line, which is how 'listing' prints it currently.
         * Assume head of a clause is printed on a separate line, ending with a ":-".
         */
        if(filename.equals(""))
        {
            while(true)
            {
                s = br.readLine();
                if(s == null)
                    break;
                s = s.trim();
                if(!s.startsWith("%"))
                    pred = pred + s;
                if(pred.endsWith(":-"))
                {
                    head = pred.substring(0,pred.length()-2);
                    pred = "";
                    continue;
                }
                if(pred.endsWith("."))
                {
                    if(!userPred(head.trim()))
                    {
                        pred = "";
                        continue;
                    }
                    if(!pred.startsWith(":-"))
                    {
                        if(!head.equals(""))
                        {
                            Vector v = new Vector(2,0);
                            v.addElement(head);
                            v.addElement(pred.substring(0,pred.length()-1));
                            preds.addElement(v);
                            head = "";
                        }
                        else
                            preds.addElement(pred.substring(0,pred.length()-1));
                    }
                    pred = "";
                }
            }
            br.close();
            fr.close();
        }
        else
        {
            fr = new FileReader(cfile + ".1");
            br = new BufferedReader(fr);
            String list = "";
            while(true)
            {
                s = br.readLine();
                if(s == null)
                    break;
                s = s.trim();
                if(!s.startsWith("%"))
                    pred = pred + s;
                if(pred.endsWith(":-"))
                {
                    head = pred.substring(0,pred.length()-2);
                    pred = "";
                    continue;
                }
                if(pred.endsWith("."))
                {
                    if(!userPred(head.trim()))
                    {
                        pred = "";
                        continue;
                    }
                    if(!pred.startsWith(":-"))
                    {
                        if(!head.equals(""))
                        {
                            Vector v = new Vector(2,0);
                            v.addElement(head);
                            v.addElement(pred.substring(0,pred.length()-1));
                            pred = head + " :- " + pred.substring(0,pred.length()-1);
                            QueryResult qr = queryResult("","predicate_property((" + pred + "),file(FILEgpl))");
                            if(qr.count > 0)
                            {
                                String fname = qr.result[0].get("FILEgpl").toString();
                                if(fname.equals("'" + filename + "'"))
                                    preds.addElement(v);
                            }
                            head = "";
                        }
                        else
                        {
                            pred = pred.substring(0,pred.length()-1);
                            QueryResult qr = queryResult("","predicate_property((" + pred + "),file(FILEgpl))");
                            if(qr.count > 0)
                            {
                                String fname = qr.result[0].get("FILEgpl").toString();
                                if(fname.equals("'" + filename + "'"))
                                    preds.addElement(pred);
                            }
                        }
                        list = list + pred + ".\n";
                        removeStatement(pred);
                    }
                    pred = "";
                }
            }
            br.close();
            fr.close();
            FileWriter fw = new FileWriter(cfile);
            fw.write(list);
            fw.close();
            queryResult(cfile,"");
        }
        //System.out.println("POLICY list size: " + preds.size());
        int psize = preds.size();
        Vector<Boolean> modifiable = new Vector<Boolean>(psize,0);
        for(int i=0;i<psize;i++)
        {
            Object op = preds.elementAt(i);
            String pname = "";
            if(op instanceof Vector)
                pname = ((Vector) op).elementAt(0).toString();
            else if(op instanceof String)
                pname = op.toString();
            String pnamePred = getPredName(pname);
            if(pnamePred.equals("requestable") || pnamePred.equals("global"))
                modifiable.addElement(true);
            else
                modifiable.addElement(false);
        }
        Vector full = new Vector(2,0);
        full.addElement(preds);
        full.addElement(modifiable);
        return full;
    }
    
    String generateConstant(int counter)
    {
        return "const" + counter;
    }
    
    synchronized boolean simulateQuery(String qhead, Hashtable unifier, Vector clauses)
    {
        int count = 0;
        // ADD elements of 'clauses' to the database
        Vector uclauses = new Vector(0,1);
        Hashtable instance = new Hashtable();
        for(int i=0;i<clauses.size();i++)
        {
            String clause = clauses.elementAt(i).toString();
            String pred = convertToCNF(clause);
            String sq = "term_variables(("+pred+"),LISTsimulateQuery)";
            Query q = new Query(sq);
            //QueryResult qr = queryResult("",sq);
            //Hashtable instance = new Hashtable();
            //if(qr.count > 0)
            if(q.hasSolution())
            {
                Hashtable h = q.oneSolution();
                Enumeration e = h.keys();
                //Enumeration e = qr.result[0].keys();
                while(e.hasMoreElements())
                {
                    String key = e.nextElement().toString();
                    if(!(key.equals("LISTsimulateQuery")))
                    {
                        if(!instance.containsKey(key))
                        instance.put(key,generateConstant(count));
                        count++;
                    }
                }
            }
            StringTokenizer cst = new StringTokenizer(clause,Constants.DELIM);
            while(cst.hasMoreTokens())
            {
                String nextclause = cst.nextToken();
                nextclause = unify(nextclause,unifier,null);
                nextclause = unify(nextclause,instance,null);
                if(!present(nextclause))
                {
                    uclauses.addElement(nextclause);
                    addStatementWithoutChaining(nextclause);
                }
            }
        }
        
        // RUN query
        String uqhead = unify(qhead,unifier,null);
        QueryResult qr = queryResult("",uqhead);
        boolean ret;
        if(qr.count < 0)
            ret = false;
        else
            ret = true;
        
        // REMOVE elements of 'clauses' from the database
        for(int i=0;i<uclauses.size();i++)
            removeStatementWithoutChaining(uclauses.elementAt(i).toString());
        
        return ret;
    }
    
    public void addTemporaryPredicate(String sid, String pred, String tempPred)
    {
        StringTokenizer st = new StringTokenizer(pred,Constants.DELIM);
        String fpred = st.nextToken();
        String f = "FUNCTORaddTemporaryPredicate";
        String a = "ARITYaddTemporaryPredicate";
        Query q = new Query("functor((" + fpred + ")," + f + "," + a + ")");
        Hashtable qr[] = q.allSolutions();
        if(qr.length > 0)
        {
            String key = qr[0].get(f).toString() + "_" + qr[0].get(a).toString();
            Object o = temporaryPredicates.get(key);
            Vector v;
            if(o == null)
                v = new Vector(0,1);
            else
                v = (Vector) o;
            Vector pair = new Vector(2,0);
            pair.addElement(sid);
            pair.addElement(tempPred);
            v.addElement(pair);
            temporaryPredicates.put(key,v);
        }
    }
    
    public void loadTemporaryPredicates(String lpred)
    {
        Vector ptoks = getTokens(Util.textToTerm(lpred));
        int pl = ptoks.size();
        for(int j=0;j<pl;j++)
        {
            String pred = ptoks.elementAt(j).toString();
            StringTokenizer st = new StringTokenizer(pred,Constants.DELIM);
            String fpred = st.nextToken();
            String f = "FUNCTORloadTemporaryPredicates";
            String a = "ARITYloadTemporaryPredicates";
            Query q = new Query("functor((" + fpred + ")," + f + "," + a + ")");
            Hashtable qr[] = q.allSolutions();
            if(qr.length > 0)
            {
                String key = qr[0].get(f).toString() + "_" + qr[0].get(a).toString();
                Object o = temporaryPredicates.get(key);
                Vector v;
                if(o == null)
                    continue;
                else
                    v = (Vector) o;
                int vn = v.size();
                for(int i=0;i<vn;i++)
                {
                    Vector pair = (Vector) v.elementAt(i);
                    String tpred = pair.elementAt(1).toString();
                    addStatementWithoutChaining(tpred);
                    loadTemporaryPredicates(tpred);
                }
            }
        }
    }
    
    public void unloadTemporaryPredicates(String lpred)
    {
        Vector ptoks = getTokens(Util.textToTerm(lpred));
        int pl = ptoks.size();
        for(int j=0;j<pl;j++)
        {
            String pred = ptoks.elementAt(j).toString();
            StringTokenizer st = new StringTokenizer(pred,Constants.DELIM);
            String fpred = st.nextToken();
            String f = "FUNCTORunloadTemporaryPredicates";
            String a = "ARITYunloadTemporaryPredicates";
            Query q = new Query("functor((" + fpred + ")," + f + "," + a + ")");
            Hashtable qr[] = q.allSolutions();
            if(qr.length > 0)
            {
                String key = qr[0].get(f).toString() + "_" + qr[0].get(a).toString();
                Object o = temporaryPredicates.get(key);
                Vector v;
                if(o == null)
                    continue;
                else
                    v = (Vector) o;
                int vn = v.size();
                for(int i=0;i<vn;i++)
                {
                    Vector pair = (Vector) v.elementAt(i);
                    String tpred = pair.elementAt(1).toString();
                    removeStatementWithoutChaining(tpred);
                }
            }
        }
    }
    
    public void addTemporaryAssertion(String sid, String pred)
    {
        Object oass = temporaryNegAssertions.get(sid);
        Vector vass = new Vector(0,1);
        if(oass != null)
            vass = (Vector) oass;
        vass.addElement(pred);
        temporaryNegAssertions.put(sid,vass);
    }
    
    public void removeTemporaryAssertion(String sid, String pred)
    {
        Object oass = temporaryNegAssertions.get(sid);
        if(oass == null)
            return;
        Vector vass = (Vector) oass;
        vass.remove(pred);
        temporaryNegAssertions.put(sid,vass);
    }
    
    public void removeTemporaryAssertions(String sid)
    {
        temporaryNegAssertions.remove(sid);
    }
    
    public Vector getMinDerivationTreeDepth(String kb, String head)
    {
        Vector retval = new Vector(2,0);
        Vector path = new Vector(0,1);
        retval.addElement(-1);
        retval.addElement(path);
        if(!kb.equals(""))
        {
            Query cons = new Query("consult('" + kb + "')");
            Hashtable[] consh = cons.allSolutions();
            if(consh.length <= 0)
            {
                retval.set(0,-1);
                return retval;
            }
        }
        
        head = head.trim();
        if(head.equals("true"))
        {
            retval.set(0,0);
            return retval;
        }
        if(head.equals("false"))
        {
            retval.set(0,-1);
            return retval;
        }
        
        // First check if this query is satisfiable at all
        QueryResult check = queryResult("",head);
        if(check.count < 0)
        {
            retval.set(0,-1);
            return retval;
        }
        
        int minDepth = -1;
        Vector bestSelection = new Vector(0,1);
        String bestClause = "";
        String refNum = "";
        Hashtable validBindings[] = check.result;
        for(int bindings=0;bindings<check.count || (bindings == 0 && check.count == 0);bindings++)
        {
            if(!(check.count == 0 && bindings == 0))
                head = unify(head,validBindings[bindings],null);
            
            // Run a DFS to get the minimum depth
            String b = "BgetMinDerivationTreeDepth";
            String r = "REFERENCEgetMinDerivationTreeDepth";
            String sq = "clause((" + head + ")," + b + "," + r + ")";
            QueryResult qrclause = queryResult("",sq);
            if(qrclause.count < 0)
            {
                retval.set(0,-1);
                return retval;
            }
            Hashtable ht[] = qrclause.result;       // List of clauses with 'head' as head
            // Implicit assumption that tail is CNF of ground terms; modify this later
            for(int i=0;i<ht.length;i++)
            {
                Object o = ht[i].get(b);
                String ref = ht[i].get(r).toString();
                o = replaceOldVarsAfterSubst(o.toString(),ht[i],b);
                if(o.equals("true"))
                {
                    retval.set(0,1);    // Leaf node
                    return retval;
                }
                
                QueryResult bctest = queryResult("",o.toString());
                if(bctest.count < 0)
                    continue;

                // Only clauses that satisfy the current solution binding will be examined further
                o = Util.textToTerm(o.toString());
                Vector body = getTokens((Compound)o);   // Body of the current clause under consideration
                int maxComponentDepth = 0;
                Vector childTree = new Vector(0,1);
                for(int j=0;j<body.size();j++)
                {   // Each 'pred' below necessarily reflects our current binding under consideration
                    String pred = (body.elementAt(j)).toString();
                    Vector subtree = getMinDerivationTreeDepth("",pred);
                    int depth = java.lang.Integer.parseInt(subtree.elementAt(0).toString());
                    if(depth > maxComponentDepth)
                        maxComponentDepth = depth;
                    childTree.addElement(subtree.elementAt(1));
                }
    
                if(minDepth < 0 || maxComponentDepth < minDepth)
                {
                    minDepth = maxComponentDepth;
                    bestSelection = childTree;
                    bestClause = o.toString();
                    refNum = ref;
                }
            }
        }
        path.addElement(refNum + Constants.DELIM + head + " :- " + bestClause);
        path.addElement(bestSelection);
        retval.set(0,minDepth+1);
        retval.set(1,path);
        return retval;
    }
    
    public Vector getMinNegotiationTreeDepth_March9_2008(String kb, String head, String locID, String negID,
            String exID, Hashtable policyMap)
    {
        Vector retval = new Vector(2,0);
        Vector path = new Vector(0,1);
        retval.addElement(-1);
        retval.addElement(path);
        if(!kb.equals(""))
        {
            Query cons = new Query("consult('" + kb + "')");
            Hashtable[] consh = cons.allSolutions();
            if(consh.length <= 0)
            {
                retval.set(0,-1);
                return retval;
            }
        }
        
        head = head.trim();
        String hname = getPredName(head);
        if(head.equals("true") || builtInPredicate(hname) || lowLevelPredicate(hname))
        {
            retval.set(0,0);
            return retval;
        }
        if(head.equals("false"))
        {
            retval.set(0,-1);
            return retval;
        }
        
        // First check if this query is satisfiable at all
        QueryResult check = queryResult("",head);
        System.out.println("HEAD: " + head + " ; " + check.count + " : " + check);
        if(check.count < 0)
        {
            retval.set(0,-1);
            return retval;
        }
        
        int minDepth = -1;
        Vector bestSelection = new Vector(0,1);
        String bestClause = "true";
        String refNum = "";
        Hashtable validBindings[] = check.result;
        for(int bindings=0;bindings<check.count || (bindings == 0 && check.count == 0);bindings++)
        {
            if(!(check.count == 0 && bindings == 0))
                head = unify(head,validBindings[bindings],null);
            
            // Run a DFS to get the minimum depth
            String b = "BgetMinDerivationTreeDepth";
            String r = "REFERENCEgetMinDerivationTreeDepth";
            String sq = "clause((" + head + ")," + b + "," + r + ")";
            QueryResult qrclause = queryResult("",sq);
            if(qrclause.count < 0)
            {
                retval.set(0,-1);
                return retval;
            }
            Hashtable ht[] = qrclause.result;       // List of clauses with 'head' as head
            // Implicit assumption that tail is CNF of ground terms; modify this later
            for(int i=0;i<ht.length;i++)
            {
                Object o = ht[i].get(b);
                String ref = ht[i].get(r).toString();
                Object oid = policyMap.get(Long.parseLong(ref));
                o = replaceOldVarsAfterSubst(o.toString(),ht[i],b);
                if(o.equals("true"))
                {   // Leaf node
                    if(oid != null)
                    {
                        String soid = oid.toString();
                        String phead = getPredName(head);
                        if(!(requestable(head,"") || phead.equals("access") || phead.equals("obey")
                                || phead.equals("accessInfo")))
                        {   // Not a state or request predicate
                            if(!soid.equals(exID))
                            {
                                retval.set(0,-1);
                                return retval;
                            }
                        }
                    }
                    retval.set(0,1);
                    path.addElement(ref + Constants.DELIM + head + " :- true");
                    path.addElement(new Vector(0,1));
                    retval.set(1,path);
                    return retval;
                }
                
                QueryResult bctest = queryResult("",o.toString());
                if(bctest.count < 0)
                    continue;

                // Only clauses that satisfy the current solution binding will be examined further
                int maxComponentDepth;
                Vector childTree;
                String examinerID = exID;
                if(oid != null)
                    examinerID = oid.toString();
                for(int bcc=0;bcc<bctest.count || (bcc == 0 && bctest.count == 0);bcc++)
                {
                    maxComponentDepth = 0;
                    childTree = new Vector(0,1);
                    String uno = unify(o.toString(),bctest.result[bcc],null);
                    //o = Util.textToTerm(o.toString());
                    //Vector body = getTokens((Compound)o);   // Body of the current clause under consideration
                    Term unot = Util.textToTerm(uno);
                    Vector body = getTokens((Compound)unot);   // Body of the current clause under consideration
                    for(int j=0;j<body.size();j++)
                    {   // Each 'pred' below necessarily reflects our current binding under consideration
                        String pred = (body.elementAt(j)).toString();
                        Compound cpred = (Compound) Util.textToTerm(pred);
                        String predName = cpred.name();
                        int predArity = cpred.arity();
                        String rest = "";
                        for(int k=2;k<=predArity;k++)
                        {
                            if(k == 2)
                                rest = cpred.arg(k).toString();
                            else
                                rest = rest + "," + cpred.arg(k);
                        }
                        if(predName.equals("possess") && predArity > 1)
                        {
                            String arg1 = getArgument(pred,1);
                            /*if(arg1.equals("'" + locID + "'"))
                                body.insertElementAt("access('" + negID + "'," + rest + ",'" + locID + "')",j+1);
                            else if(arg1.equals("'" + negID + "'"))
                                body.insertElementAt("access('" + locID + "'," + rest + ",'" + negID + "')",j+1);*/
                            if((examinerID.equals(locID) && arg1.equals("'" + negID + "'"))
                                    || (examinerID.equals(negID) && arg1.equals("'" + locID + "'")))
                                  {
                                      String aipred = "access('" + examinerID + "'," + rest + "," + arg1 + ")";
                                      body.insertElementAt(aipred,j+1);
                                  }
                        }
                        else if(predName.equals("action") && predArity > 2)
                        {
                            String arg1 = getArgument(pred,1);
                            String actionType = getArgument(pred,3);
                            /*if(arg1.equals("'" + locID + "'"))
                                body.insertElementAt("obey('" + negID + "'," + actionType + ",'" + locID + "')",j+1);
                            else if(arg1.equals("'" + negID + "'"))
                                body.insertElementAt("obey('" + locID + "'," + actionType + ",'" + negID + "')",j+1);*/
                            if((examinerID.equals(locID) && arg1.equals("'" + negID + "'"))
                                    || (examinerID.equals(negID) && arg1.equals("'" + locID + "'")))
                                  {
                                      String aipred = "obey('" + examinerID + "'," + actionType + "," + arg1 + ")";
                                      body.insertElementAt(aipred,j+1);
                                  }
                        }
                        else
                        //else if(!predName.equals("statePred"))
                        {
                            QueryResult spqr = queryResult("","statePred(" + predName + ")");
                            if(spqr.count < 0 && requestable(pred,""))
                            {
                                String arg1 = getArgument(pred,1);
                                /*if(global(pred,arg1) &&
                                        (arg1.equals("'" + locID + "'") || arg1.equals("'" + negID + "'")))
                                    body.insertElementAt("accessInfo(" + arg1 + "," + pred + ")",j+1);*/
                                //if(global(pred,arg1))
                                {
                                    if((examinerID.equals(locID) && arg1.equals("'" + negID + "'"))
                                      || (examinerID.equals(negID) && arg1.equals("'" + locID + "'")))
                                    {
                                        String tpred = predName + "(" + rest + ")";
                                        String aipred = "accessInfo('" + examinerID + "'," + tpred + "," + arg1 + ")";
                                        body.insertElementAt(aipred,j+1);
                                    }
                                }
                            }
                        }
                        Vector subtree = getMinNegotiationTreeDepth_March9_2008("",pred,locID,negID,examinerID,policyMap);
                        int depth = java.lang.Integer.parseInt(subtree.elementAt(0).toString());
                        if(depth < 0)
                        {
                            maxComponentDepth = -1;
                            break;
                        }
                        if(depth > maxComponentDepth)
                            maxComponentDepth = depth;
                        childTree.addElement(subtree.elementAt(1));
                    }
                    
                    if(maxComponentDepth < 0)
                        continue;
                    if(minDepth < 0 || maxComponentDepth < minDepth)
                    {
                        minDepth = maxComponentDepth;
                        bestSelection = (Vector) childTree.clone();
                        //bestClause = o.toString();
                        bestClause = uno;
                        refNum = ref;
                    }
                }
            }
        }
        if(minDepth < 0)
        {
            retval.set(0,-1);
            return retval;
        }
        path.addElement(refNum + Constants.DELIM + head + " :- " + bestClause);
        path.addElement(bestSelection);
        retval.set(0,minDepth+1);
        retval.set(1,path);
        return retval;
    }
    
    public Hashtable examinedPredDepths = new Hashtable();
    public Vector getMinNegotiationTreeDepth(String kb, String head, String locID, String negID,
            String exID, Hashtable policyMap)
    {
        Vector retval = new Vector(2,0);
        Vector path = new Vector(0,1);
        retval.addElement(-1);
        retval.addElement(path);
        if(!kb.equals(""))
        {
            Query cons = new Query("consult('" + kb + "')");
            Hashtable[] consh = cons.allSolutions();
            if(consh.length <= 0)
            {
                retval.set(0,-1);
                return retval;
            }
        }
        
        head = head.trim();
        String hname = getPredName(head);
        if(head.equals("true") || builtInPredicate(hname) || lowLevelPredicate(hname))
        {
            retval.set(0,0);
            return retval;
        }
        if(head.equals("false"))
        {
            retval.set(0,-1);
            return retval;
        }
        
        // First check if this query is satisfiable at all
        QueryResult check = queryResult("",head);
        //System.out.println("HEAD: " + head + " ; " + check.count + " ; " + check);
        if(check.count < 0)
        {
            retval.set(0,-1);
            return retval;
        }
        
        int minDepth = -1;
        Vector bestSelection = new Vector(0,1);
        String bestClause = "true";
        String refNum = "";
        Hashtable validBindings[] = check.result;
        for(int bindings=0;bindings<check.count || (bindings == 0 && check.count == 0);bindings++)
        {
            if(!(check.count == 0 && bindings == 0))
                head = unify(head,validBindings[bindings],null);
            
            // Run a DFS to get the minimum depth
            String b = "BgetMinDerivationTreeDepth";
            String r = "REFERENCEgetMinDerivationTreeDepth";
            String sq = "clause((" + head + ")," + b + "," + r + ")";
            QueryResult qrclause = queryResult("",sq);
            if(qrclause.count < 0)
            {
                retval.set(0,-1);
                return retval;
            }
            Hashtable ht[] = qrclause.result;       // List of clauses with 'head' as head
            // Implicit assumption that tail is CNF of ground terms; modify this later
            for(int i=0;i<ht.length;i++)
            {
                Object o = ht[i].get(b);
                String ref = ht[i].get(r).toString();
                Object oid = policyMap.get(Long.parseLong(ref));
                o = replaceOldVarsAfterSubst(o.toString(),ht[i],b);
                if(o.equals("true"))
                {   // Leaf node
                    if(oid != null)
                    {   // Make sure that ground predicates belong to the correct side
                        String soid = oid.toString();
                        String phead = getPredName(head);
                        if(!(requestable(head,"") || statePredicate(phead) || phead.equals("access")
                                || phead.equals("obey") || phead.equals("accessInfo")))
                        {   // Not a state or request predicate
                            if(!soid.equals(exID))
                            {
                                //retval.set(0,-1);
                                retval.set(0,-2);   // Distinguish from unsatisfiable predicates
                                return retval;
                            }
                        }
                    }
                    retval.set(0,1);
                    path.addElement(ref + Constants.DELIM + head + " :- true");
                    path.addElement(new Vector(0,1));
                    retval.set(1,path);
                    return retval;
                }
                
                String examinerID = exID;
                if(oid != null)
                    examinerID = oid.toString();
                Term unot = Util.textToTerm(o.toString());
                Vector body = getTokens((Compound)unot);   // Body of the current clause under consideration
                o = "";
                for(int j=0;j<body.size();j++)
                {   // Each 'pred' below necessarily reflects our current binding under consideration
                    String pred = (body.elementAt(j)).toString();
                    Compound cpred = (Compound) Util.textToTerm(pred);
                    String predName = cpred.name();
                    int predArity = cpred.arity();
                    String rest = "";
                    for(int k=2;k<=predArity;k++)
                    {
                        if(k == 2)
                            rest = cpred.arg(k).toString();
                        else
                            rest = rest + "," + cpred.arg(k);
                    }
                    if(predName.equals("possess") && predArity > 1)
                    {
                        String arg1 = getArgument(pred,1);
                        if((examinerID.equals(locID) && arg1.equals("'" + negID + "'"))
                                || (examinerID.equals(negID) && arg1.equals("'" + locID + "'")))
                              {
                                  String aipred = "access('" + examinerID + "'," + rest + "," + arg1 + ")";
                                  body.insertElementAt(aipred,j+1);
                              }
                    }
                    else if(predName.equals("action") && predArity > 2)
                    {
                        String arg1 = getArgument(pred,1);
                        String actionType = getArgument(pred,3);
                        if((examinerID.equals(locID) && arg1.equals("'" + negID + "'"))
                                || (examinerID.equals(negID) && arg1.equals("'" + locID + "'")))
                              {
                                  String aipred = "obey('" + examinerID + "'," + actionType + "," + arg1 + ")";
                                  body.insertElementAt(aipred,j+1);
                              }
                    }
                    else
                    {
                        QueryResult spqr = queryResult("","statePred(" + predName + ")");
                        if(spqr.count < 0 && requestable(pred,""))
                        {
                            String arg1 = getArgument(pred,1);
                            {
                                if((examinerID.equals(locID) && arg1.equals("'" + negID + "'"))
                                  || (examinerID.equals(negID) && arg1.equals("'" + locID + "'")))
                                {
                                    String tpred = predName + "(" + rest + ")";
                                    String aipred = "accessInfo('" + examinerID + "'," + tpred + "," + arg1 + ")";
                                    body.insertElementAt(aipred,j+1);
                                }
                            }
                        }
                    }
                    if(o.equals(""))
                        o = body.elementAt(j).toString();
                    else
                        o = o + "," + body.elementAt(j);
                }
                QueryResult bctest = new QueryResult();
                
                Vector vob = getTokens((Compound) Util.textToTerm(o.toString()));
                int obsize = vob.size();
                for(int obi=0;obi<obsize;obi++)
                {
                    QueryResult vqr = queryResult("",vob.elementAt(obi).toString());
                    bctest = bctest.union(vqr);
                }
                
                /*Query q = new Query(o.toString());
                Hashtable[] qnew = new Hashtable[0];
                int hcount = 0;
                while(q.hasMoreSolutions())
                {
                    Hashtable hbc = q.nextSolution();
                    if(occursHashtable(hbc,qnew))
                        continue;
                    else
                        qnew = addHashtable(qnew,hbc);
                    hcount++;
                }
                q.close();
                //bctest = queryResult("",o.toString());
                if(qnew.length == 0)
                    bctest = new QueryResult(qnew,-1);
                else if(qnew[0].size() == 0)
                    bctest = new QueryResult(qnew,0);
                else
                    bctest = new QueryResult(qnew,qnew.length);*/
                if(bctest.count < 0)
                    continue;

                // Only clauses that satisfy the current solution binding will be examined further
                int maxComponentDepth;
                Vector childTree;
                for(int bcc=0;bcc<bctest.count || (bcc == 0 && bctest.count == 0);bcc++)
                {
                    maxComponentDepth = 0;
                    childTree = new Vector(0,1);
                    //String uno = unify(o.toString(),bctest.result[bcc],null);
                    String uno = o.toString();
                    if(!(bctest.count == 0 && bcc == 0))
                        uno = unify(o.toString(),bctest.result[bcc],null);
                    unot = Util.textToTerm(uno);
                    body = getTokens((Compound)unot);   // Body of the current clause under consideration
                    Vector obody = getTokens((Compound) Util.textToTerm(o.toString()));
                    for(int j=0;j<body.size();j++)
                    {   // Each 'pred' below necessarily reflects our current binding under consideration
                        String pred = (body.elementAt(j)).toString();
                        Object osubtree = examinedPredDepths.get(pred);
                        Vector subtree;
                        if(osubtree != null)
                            subtree = (Vector) osubtree;
                        else
                        {
                            String eid = examinerID;
                            String opred = obody.elementAt(j).toString();
                            String ppred = getPredName(opred);
                            if(!(requestable(opred,"") || statePredicate(ppred) || ppred.equals("access")
                                    || ppred.equals("obey") || ppred.equals("accessInfo")))
                            {   // Handle predicates that are meant to be satisfiable by the negotiator
                                for(int k=0;k<j;k++)
                                {
                                    String kpred = obody.elementAt(k).toString();
                                    String pkpred = getPredName(kpred);
                                    if(shareVars(opred, kpred))
                                    {
                                        if(requestable(kpred,""))
                                        {
                                            Compound ckpred = (Compound) Util.textToTerm(kpred);
                                            String ckstr = ckpred.arg(1).toString();
                                            int cks = ckstr.length();
                                            eid = ckstr.substring(1, cks-1);
                                            break;
                                        }
                                    }
                                }
                            }
                            //subtree = getMinNegotiationTreeDepth("",pred,locID,negID,examinerID,policyMap);
                            subtree = getMinNegotiationTreeDepth("",pred,locID,negID,eid,policyMap);
                            int checkDepth = java.lang.Integer.parseInt(subtree.elementAt(0).toString());
                            if(checkDepth >= -1)
                                examinedPredDepths.put(pred,subtree);
                        }
                        //Vector subtree = getMinNegotiationTreeDepth("",pred,locID,negID,examinerID,policyMap);
                        int depth = java.lang.Integer.parseInt(subtree.elementAt(0).toString());
                        if(depth < 0)
                        {
                            maxComponentDepth = -1;
                            break;
                        }
                        if(depth > maxComponentDepth)
                            maxComponentDepth = depth;
                        childTree.addElement(subtree.elementAt(1));
                    }
                    
                    if(maxComponentDepth < 0)
                        continue;
                    if(minDepth < 0 || maxComponentDepth < minDepth)
                    {
                        minDepth = maxComponentDepth;
                        bestSelection = (Vector) childTree.clone();
                        //bestClause = o.toString();
                        bestClause = uno;
                        refNum = ref;
                    }
                }
            }
        }
        if(minDepth < 0)
        {
            retval.set(0,-1);
            return retval;
        }
        path.addElement(refNum + Constants.DELIM + head + " :- " + bestClause);
        path.addElement(bestSelection);
        retval.set(0,minDepth+1);
        retval.set(1,path);
        return retval;
    }
    
    public Vector getMinNegotiationTreeSteps(String kb, String head, String locID, String negID,
            String exID, Hashtable policyMap)
    {
        Vector retval = new Vector(2,0);
        Vector path = new Vector(0,1);
        retval.addElement(-1);
        retval.addElement(path);
        if(!kb.equals(""))
        {
            Query cons = new Query("consult('" + kb + "')");
            Hashtable[] consh = cons.allSolutions();
            if(consh.length <= 0)
            {
                retval.set(0,-1);
                return retval;
            }
        }
        
        head = head.trim();
        String hname = getPredName(head);
        if(head.equals("true") || builtInPredicate(hname) || lowLevelPredicate(hname))
        {
            retval.set(0,0);
            return retval;
        }
        if(head.equals("false"))
        {
            retval.set(0,-1);
            return retval;
        }
        
        // First check if this query is satisfiable at all
        QueryResult check = queryResult("",head);
        //System.out.println("HEAD: " + head + " ; " + check.count + " ; " + check);
        if(check.count < 0)
        {
            retval.set(0,-1);
            return retval;
        }
        
        int minDepth = -1;
        Vector bestSelection = new Vector(0,1);
        String bestClause = "true";
        String refNum = "";
        Hashtable validBindings[] = check.result;
        for(int bindings=0;bindings<check.count || (bindings == 0 && check.count == 0);bindings++)
        {
            if(!(check.count == 0 && bindings == 0))
                head = unify(head,validBindings[bindings],null);
            
            // Run a DFS to get the minimum depth
            String b = "BgetMinDerivationTreeDepth";
            String r = "REFERENCEgetMinDerivationTreeDepth";
            String sq = "clause((" + head + ")," + b + "," + r + ")";
            QueryResult qrclause = queryResult("",sq);
            if(qrclause.count < 0)
            {
                retval.set(0,-1);
                return retval;
            }
            Hashtable ht[] = qrclause.result;       // List of clauses with 'head' as head
            // Implicit assumption that tail is CNF of ground terms; modify this later
            for(int i=0;i<ht.length;i++)
            {
                Object o = ht[i].get(b);
                String ref = ht[i].get(r).toString();
                Object oid = policyMap.get(Long.parseLong(ref));
                o = replaceOldVarsAfterSubst(o.toString(),ht[i],b);
                if(o.equals("true"))
                {   // Leaf node
                    if(oid != null)
                    {   // Make sure that ground predicates belong to the correct side
                        String soid = oid.toString();
                        String phead = getPredName(head);
                        if(!(requestable(head,"") || statePredicate(phead) || phead.equals("access")
                                || phead.equals("obey") || phead.equals("accessInfo")))
                        {   // Not a state or request predicate
                            if(!soid.equals(exID))
                            {
                                //retval.set(0,-1);
                                retval.set(0,-2);   // Distinguish from unsatisfiable predicates
                                return retval;
                            }
                        }
                    }
                    retval.set(0,1);
                    path.addElement(ref + Constants.DELIM + head + " :- true");
                    path.addElement(new Vector(0,1));
                    retval.set(1,path);
                    return retval;
                }
                
                String examinerID = exID;
                if(oid != null)
                    examinerID = oid.toString();
                Term unot = Util.textToTerm(o.toString());
                Vector body = getTokens((Compound)unot);   // Body of the current clause under consideration
                o = "";
                for(int j=0;j<body.size();j++)
                {   // Each 'pred' below necessarily reflects our current binding under consideration
                    String pred = (body.elementAt(j)).toString();
                    Compound cpred = (Compound) Util.textToTerm(pred);
                    String predName = cpred.name();
                    int predArity = cpred.arity();
                    String rest = "";
                    for(int k=2;k<=predArity;k++)
                    {
                        if(k == 2)
                            rest = cpred.arg(k).toString();
                        else
                            rest = rest + "," + cpred.arg(k);
                    }
                    if(predName.equals("possess") && predArity > 1)
                    {
                        String arg1 = getArgument(pred,1);
                        if((examinerID.equals(locID) && arg1.equals("'" + negID + "'"))
                                || (examinerID.equals(negID) && arg1.equals("'" + locID + "'")))
                              {
                                  String aipred = "access('" + examinerID + "'," + rest + "," + arg1 + ")";
                                  body.insertElementAt(aipred,j+1);
                              }
                    }
                    else if(predName.equals("action") && predArity > 2)
                    {
                        String arg1 = getArgument(pred,1);
                        String actionType = getArgument(pred,3);
                        if((examinerID.equals(locID) && arg1.equals("'" + negID + "'"))
                                || (examinerID.equals(negID) && arg1.equals("'" + locID + "'")))
                              {
                                  String aipred = "obey('" + examinerID + "'," + actionType + "," + arg1 + ")";
                                  body.insertElementAt(aipred,j+1);
                              }
                    }
                    else
                    {
                        QueryResult spqr = queryResult("","statePred(" + predName + ")");
                        if(spqr.count < 0 && requestable(pred,""))
                        {
                            String arg1 = getArgument(pred,1);
                            {
                                if((examinerID.equals(locID) && arg1.equals("'" + negID + "'"))
                                  || (examinerID.equals(negID) && arg1.equals("'" + locID + "'")))
                                {
                                    String tpred = predName + "(" + rest + ")";
                                    String aipred = "accessInfo('" + examinerID + "'," + tpred + "," + arg1 + ")";
                                    body.insertElementAt(aipred,j+1);
                                }
                            }
                        }
                    }
                    if(o.equals(""))
                        o = body.elementAt(j).toString();
                    else
                        o = o + "," + body.elementAt(j);
                }
                QueryResult bctest = new QueryResult();
                
                Vector vob = getTokens((Compound) Util.textToTerm(o.toString()));
                int obsize = vob.size();
                for(int obi=0;obi<obsize;obi++)
                {
                    QueryResult vqr = queryResult("",vob.elementAt(obi).toString());
                    bctest = bctest.union(vqr);
                }
                
                /*Query q = new Query(o.toString());
                Hashtable[] qnew = new Hashtable[0];
                int hcount = 0;
                while(q.hasMoreSolutions())
                {
                    Hashtable hbc = q.nextSolution();
                    if(occursHashtable(hbc,qnew))
                        continue;
                    else
                        qnew = addHashtable(qnew,hbc);
                    hcount++;
                }
                q.close();
                //bctest = queryResult("",o.toString());
                if(qnew.length == 0)
                    bctest = new QueryResult(qnew,-1);
                else if(qnew[0].size() == 0)
                    bctest = new QueryResult(qnew,0);
                else
                    bctest = new QueryResult(qnew,qnew.length);*/
                if(bctest.count < 0)
                    continue;

                // Only clauses that satisfy the current solution binding will be examined further
                int maxComponentDepth;
                Vector childTree;
                for(int bcc=0;bcc<bctest.count || (bcc == 0 && bctest.count == 0);bcc++)
                {
                    maxComponentDepth = 0;
                    childTree = new Vector(0,1);
                    //String uno = unify(o.toString(),bctest.result[bcc],null);
                    String uno = o.toString();
                    if(!(bctest.count == 0 && bcc == 0))
                        uno = unify(o.toString(),bctest.result[bcc],null);
                    unot = Util.textToTerm(uno);
                    body = getTokens((Compound)unot);   // Body of the current clause under consideration
                    Vector obody = getTokens((Compound) Util.textToTerm(o.toString()));
                    for(int j=0;j<body.size();j++)
                    {   // Each 'pred' below necessarily reflects our current binding under consideration
                        String pred = (body.elementAt(j)).toString();
                        Object osubtree = examinedPredDepths.get(pred);
                        Vector subtree;
                        if(osubtree != null)
                            subtree = (Vector) osubtree;
                        else
                        {
                            String eid = examinerID;
                            String opred = obody.elementAt(j).toString();
                            String ppred = getPredName(opred);
                            if(!(requestable(opred,"") || statePredicate(ppred) || ppred.equals("access")
                                    || ppred.equals("obey") || ppred.equals("accessInfo")))
                            {   // Handle predicates that are meant to be satisfiable by the negotiator
                                for(int k=0;k<j;k++)
                                {
                                    String kpred = obody.elementAt(k).toString();
                                    String pkpred = getPredName(kpred);
                                    if(shareVars(opred, kpred))
                                    {
                                        if(requestable(kpred,""))
                                        {
                                            Compound ckpred = (Compound) Util.textToTerm(kpred);
                                            String ckstr = ckpred.arg(1).toString();
                                            int cks = ckstr.length();
                                            eid = ckstr.substring(1, cks-1);
                                            break;
                                        }
                                    }
                                }
                            }
                            //subtree = getMinNegotiationTreeSteps("",pred,locID,negID,examinerID,policyMap);
                            subtree = getMinNegotiationTreeSteps("",pred,locID,negID,eid,policyMap);
                            int checkDepth = java.lang.Integer.parseInt(subtree.elementAt(0).toString());
                            if(checkDepth >= -1)
                                examinedPredDepths.put(pred,subtree);
                        }
                        //Vector subtree = getMinNegotiationTreeSteps("",pred,locID,negID,examinerID,policyMap);
                        int depth = java.lang.Integer.parseInt(subtree.elementAt(0).toString());
                        if(depth < 0)
                        {
                            maxComponentDepth = -1;
                            break;
                        }
                        if(depth > maxComponentDepth)
                            maxComponentDepth = depth;
                        childTree.addElement(subtree.elementAt(1));
                    }
                    
                    if(maxComponentDepth < 0)
                        continue;
                    boolean checkSteps = false;
                    if(minDepth >= 0)
                    {
                        Vector newChild = new Vector(2,0);
                        newChild.addElement(refNum + Constants.DELIM + head + " :- " + uno);
                        newChild.addElement((Vector) childTree.clone());
                        newChild = CentralizedPolicyResolver.compressDerivationTree(newChild);
                        int newCompressedDepth = CentralizedPolicyResolver.getDFSDepth(newChild);
                        Vector oldChild = new Vector(2,0);
                        oldChild.addElement(refNum + Constants.DELIM + head + " :- " + bestClause);
                        oldChild.addElement((Vector) bestSelection.clone());
                        oldChild = CentralizedPolicyResolver.compressDerivationTree(oldChild);
                        int oldCompressedDepth = CentralizedPolicyResolver.getDFSDepth(oldChild);
                        if(newCompressedDepth < oldCompressedDepth)
                        {
                            maxComponentDepth = newCompressedDepth;
                            checkSteps = true;
                        }
                    }
                    else
                    {
                        Vector newChild = new Vector(2,0);
                        newChild.addElement(ref + Constants.DELIM + head + " :- " + uno);
                        newChild.addElement((Vector) childTree.clone());
                        newChild = CentralizedPolicyResolver.compressDerivationTree(newChild);
                        int newCompressedDepth = CentralizedPolicyResolver.getDFSDepth(newChild);
                        if(newCompressedDepth < maxComponentDepth)
                            maxComponentDepth = newCompressedDepth;
                    }
                    if(minDepth < 0 || maxComponentDepth < minDepth || (minDepth >= 0 && checkSteps))
                    {
                        minDepth = maxComponentDepth;
                        bestSelection = (Vector) childTree.clone();
                        //bestClause = o.toString();
                        bestClause = uno;
                        refNum = ref;
                    }
                }
            }
        }
        if(minDepth < 0)
        {
            retval.set(0,-1);
            return retval;
        }
        path.addElement(refNum + Constants.DELIM + head + " :- " + bestClause);
        path.addElement(bestSelection);
        retval.set(0,minDepth+1);
        retval.set(1,path);
        return retval;
    }
    
    public boolean solutionExists(String kb, String query)
    {
        return queryResult(kb,query).count >= 0;
    }
}
