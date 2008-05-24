/**
 * 
 */
package panoply.policy.oracle;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Hashtable;
import java.util.Vector;

import jpl.Compound;
import jpl.Query;
import jpl.Term;
import jpl.Util;
import panoply.policy.*;
import panoply.utils.StringTokenizer;

/**
 * @author vrama
 *
 */
public class CentralizedPolicyResolver
{
    public PolicyEngine peng;
    public Controller controller;
    static Hashtable<Long,String> policyMap;
    boolean shared = false;
    static long globalCounter = 0;
    
    boolean testDepthNeg = false;
    
    // Results of running a test
    int numFacts = 0;
    int numRules = 0;
    int optimalSteps;
    int fullDepth;
    int nodesExamined;
    long timeTaken;
    
    public CentralizedPolicyResolver(String initFile)
    throws Exception
    {
        peng = new PolicyEngine();
        peng.setJPLModeToFalse();
        peng.initProlog();
        peng.negotiating = false;
        peng.initialize(initFile);
        controller = new Controller("","",peng);
        policyMap = new Hashtable<Long,String>();
    }
    
    public CentralizedPolicyResolver(String initFile, String localName, String negName)
    throws Exception
    {
        peng = new PolicyEngine();
        peng.setJPLModeToFalse();
        peng.initProlog();
        peng.negotiating = false;
        controller = new Controller(peng);
        policyMap = new Hashtable<Long,String>();
        shared = true;
        importPolicies(localName,negName,initFile);
        importPolicies(negName,localName,initFile);
        shared = false;
        peng.initialize("");
    }
    
    // Imports policies from a given file to maintain a consistent central database
    public boolean importPolicies(String localName, String negName, String policyFile)
    {
        //importPolicyFact(localName, negName, "localSphereID('" + localName + "')");
        //importPolicyFact(localName, negName, "negotiator(negThread,'" + negName + "')");
        importPolicyFact(localName, negName, "sphere('" + localName + "')");
        importPolicyFact(localName, negName, "sphere('" + negName + "')");
        try{
            FileReader fr = new FileReader(policyFile);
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
                    Vector toks = peng.getTokens(Util.textToTerm("(" + astmt + ")"));
                    if(toks != null)
                    {   // toks.size() should always be 1
                        int tsize = toks.size();
                        for(int i=0;i<tsize;i++)
                        {
                            String pred = toks.elementAt(i).toString();
                            Compound c = (Compound) Util.textToTerm(pred);
                            if(c.name().equals(":-"))
                            {
                                if(!shared) numRules++;
                                if(c.arity() == 1)
                                {
                                    Compound c1 = (Compound) c.arg(1);
                                    if(c1.name().equals("dynamic"))
                                        (new Query(c1.toString())).oneSolution();
                                }
                                else
                                {
                                    String head = c.arg(1).toString();
                                    Compound body = (Compound) c.arg(2);
                                    importPolicyRule(localName,negName,head,body);
                                }
                            }
                            else
                            {
                                if(!shared) numFacts++;
                                importPolicyFact(localName,negName,pred);
                            }
                        }
                        stmt = "";
                    }
                }
            }
            br.close();
            fr.close();
        } catch(FileNotFoundException fnfe) {
            fnfe.printStackTrace();
            return false;
        } catch(IOException ioe) {
            ioe.printStackTrace();
            return false;
        }
        return true;
    }
    
    /* Imports a policy into the central database.
     * CONVERT policy statement into something that indicates ownership by a particular sphere/entity,
     * the same way we do with controller.format(...) and controller.makeQuery(...)
     */
    private void importPolicyRule(String localName, String negName, String head, Compound body)
    {
        String sLocalName = "'" + localName + "'";
        String sNegName = "'" + negName + "'";
        Vector components = peng.getTokens(body);
        int consize = components.size();
        Hashtable<String,String> unifier = new Hashtable<String,String>();
        for(int i=0;i<consize;i++)
        {
            Term cont = Util.textToTerm(components.elementAt(i).toString());
            if(cont.isCompound())
            {
                Compound ccont = (Compound) cont; 
                String pname = ccont.name();
                if(pname.equals("localSphereID"))
                {
                    Term lt = ccont.arg(1);
                    if(!lt.isVariable())
                    {
                        if(!lt.toString().equals(sLocalName))
                            return;
                        else
                            continue;
                    }
                    String lvarname = lt.toString();
                    unifier.put(lvarname,sLocalName);
                }
                if(pname.equals("negotiator"))
                {
                    Term nt = ccont.arg(2);
                    if(!nt.isVariable())
                    {
                        if(!nt.toString().equals(sNegName))
                            return;
                        else
                            continue;
                    }
                    String nvarname = nt.toString();
                    unifier.put(nvarname,sNegName);
                }
                if(pname.equals("candidateSphere"))
                {
                    Term nt = ccont.arg(1);
                    if(!nt.isVariable())
                    {
                        if(!nt.toString().equals(sNegName))
                            return;
                        else
                            continue;
                    }
                    if(consize == 1)
                    {
                        String nvarname = nt.toString();
                        unifier.put(nvarname,sNegName);
                    }
                }
            }
        }
        head = peng.unify(head,unifier,null);
        String sbody = peng.unify(body.toString(),unifier,null);
        Vector mbody = peng.getTokens(Util.textToTerm(sbody));
        int msize = mbody.size();
        String newbody = "";
        for(int i=0;i<msize;i++)
        {
            String bterm = mbody.elementAt(i).toString().trim();
            if(bterm.equals("true"))
                continue;
            Compound cbterm = (Compound) Util.textToTerm(bterm);
            if(!shared && peng.modifierPredicate(cbterm.name()))
                continue;
            if(!cbterm.name().equals("localSphereID") && !cbterm.name().equals("negotiator")
                    && !cbterm.name().equals("candidateSphere"))
            {
                bterm = transform(bterm.toString(),localName,true);
                if(newbody.equals(""))
                    newbody = bterm;
                else
                    newbody = newbody + "," + bterm;
            }
        }
        if(newbody.equals(""))
            importPolicyFact(localName, negName, head);
        else
        {
            head = transform(head,localName,false);
            String addStmt = head + " :- " + newbody;
            boolean addr = true;
            try{
                addr = peng.addStatement(addStmt);
            } catch(StackOverflowError soe) {
                System.out.println("Offending policy rule: " + addStmt);
                return;
                }
            if(addr)
            {
                long addRef = peng.getClauseRef(addStmt);
                if(!shared && !policyMap.containsKey(addRef)) policyMap.put(addRef,localName);
            }
        }
    }
    
    /* Make sure requestable predicates are formatted correctly to indicate which party
     * they are indicating properties of
     */
    private String transform(String predicate, String localName, boolean bodyPred)
    {
        String predname = peng.getPredName(predicate);
        String statement = "";
        if((statement = controller.action(predicate)) != null)
        {
            String type = peng.getArgument(predicate,2);
            if(!(type.equals("permission") || type.equals("order")))
                predicate = "action('" + localName + "',order," + statement + ")";
        }
        else if((statement = controller.possession(predicate)) != null)
        {
            Compound c1 = (Compound) Util.textToTerm(predicate);
            if(c1.arity() == 1)
                predicate = "possess('" + localName + "'," + statement + ")";
            else if(c1.arity() == 2)
            {
                String a1 = peng.getArgument(predicate,1);
                if(Util.textToTerm(a1).isAtom())
                    if(!controller.isSphere(a1))
                        predicate = "possess('" + localName + "'," + statement + ")";
            }
        }
        else if((statement = controller.policy(predicate)) != null)
            predicate = controller.format(statement,"'" + localName + "'");
        else if(predname.equals("access") || predname.equals("obey") || predname.equals("accessInfo"))
        {
            Compound cp = (Compound) Util.textToTerm(predicate);
            String args = "";
            for(int i=1;i<=cp.arity();i++)
                if(i == 1)
                    args = cp.arg(i).toString();
                else
                    args = args + "," + cp.arg(i);
            if(args.equals(""))
                args = "'" + localName + "'";
            else
                args = args + ",'" + localName + "'";
            return cp.name() + "(" + args + ")";
        }
        else
        {
            Compound cpred = (Compound) Util.textToTerm(predicate);
            String polpred = cpred.name();
            String spolpred = controller.getRequestFromState(polpred);
            String rpolpred = controller.getStateFromRequest(polpred);
            if(!spolpred.equals(polpred))
            {
                String npred = "";
                for(int i=1;i<=cpred.arity();i++)
                {
                    if(i == 1)
                        npred = cpred.arg(i).toString();
                    else
                        npred = npred + "," + cpred.arg(i);
                }
                if(!npred.equals(""))
                    predicate = spolpred + "(" + npred + ")";
                else
                    predicate = spolpred;
                predicate = controller.format(predicate,"'" + localName + "'");
            }
            else if(!rpolpred.equals(polpred))
            {
                String npred = "";
                for(int i=1;i<=cpred.arity();i++)
                {
                    if(i == 1)
                        npred = cpred.arg(i).toString();
                    else
                        npred = npred + "," + cpred.arg(i);
                }
                if(npred.equals(""))
                    npred = "'" + localName + "'";
                else
                    npred = npred + ",'" + localName + "'";
                // 'npred' cannot be blank below
                predicate = polpred + "(" + npred + ")";
            }
            else if(peng.requestable(predicate,""))
            {   // HACK: Assume that any of these predicates can have no more than arity = 1
                Compound cp = (Compound) Util.textToTerm(predicate);
                if(cp.arity() == 1)
                    predicate = controller.format(predicate,"'" + localName + "'");
            }
        }
        return predicate;
    }
    
    private void importPolicyFact(String localName, String negName, String policy)
    {
        String statement = "";
        String addStmt = "";
        long addRef;
        if((statement = controller.possession(policy)) != null)
        {
            addStmt = "possess('" + localName + "'," + statement + ")";
            if(peng.present(addStmt))
            {
                addRef = peng.getClauseRef(addStmt);
                policyMap.remove(addRef);
            }
            else if(peng.addStatement(addStmt))
            {
                addRef = peng.getClauseRef(addStmt);
                if(!shared) policyMap.put(addRef,localName);
            }
            addStmt = "permitted('" + localName + "'," + statement + ")";
            if(peng.present(addStmt))
            {
                addRef = peng.getClauseRef(addStmt);
                policyMap.remove(addRef);
            }
            else if(peng.addStatement(addStmt))
            {
                addRef = peng.getClauseRef(addStmt);
                if(!shared) policyMap.put(addRef,localName);
            }
            return;
        }
        else if((statement = controller.action(policy)) != null)
        {
            String type = peng.getArgument(policy,2);
            if(!type.equals("permission"))
            {
                addStmt = "action('" + localName + "',order," + statement + ")";
                if(peng.present(addStmt))
                {
                    addRef = peng.getClauseRef(addStmt);
                    policyMap.remove(addRef);
                }
                else if(peng.addStatement(addStmt))
                {
                    addRef = peng.getClauseRef(addStmt);
                    if(!shared) policyMap.put(addRef,localName);
                }
            }
            else
            {
                Compound cstmt = (Compound) Util.textToTerm(policy);
                addStmt = "action('" + localName + "'";
                for(int i=2;i<=cstmt.arity();i++)
                    addStmt = addStmt + "," + cstmt.arg(i);
                addStmt = addStmt + ")";
                if(peng.present(addStmt))
                {
                    addRef = peng.getClauseRef(addStmt);
                    policyMap.remove(addRef);
                }
                else if(peng.addStatement(addStmt))
                {
                    addRef = peng.getClauseRef(addStmt);
                    if(!shared) policyMap.put(addRef,localName);
                }
            }
            return;
        }
        else if((statement = controller.policy(policy)) != null)
        {
            String fst = controller.format(statement,"'" + localName + "'");
            if(peng.present(fst))
            {
                addRef = peng.getClauseRef(fst);
                policyMap.remove(addRef);
            }
            else if(peng.addStatement(fst))
            {
                addRef = peng.getClauseRef(fst);
                if(!shared) policyMap.put(addRef,localName);
            }
            return;
        }
        else
        {
            Compound cpred = (Compound) Util.textToTerm(policy);
            String polpred = cpred.name();
            String spolpred = controller.getRequestFromState(polpred);
            if(!spolpred.equals(polpred))
            {
                String npred = "";
                for(int i=1;i<=cpred.arity();i++)
                {
                    if(i == 1)
                        npred = cpred.arg(i).toString();
                    else
                        npred = npred + "," + cpred.arg(i);
                }
                if(!npred.equals(""))
                    addStmt = spolpred + "(" + npred + ")";
                else
                    addStmt = spolpred;
                addStmt = controller.format(addStmt,"'" + localName + "'");
                if(peng.present(addStmt))
                {
                    addRef = peng.getClauseRef(addStmt);
                    policyMap.remove(addRef);
                }
                else if(peng.addStatement(addStmt))
                {
                    addRef = peng.getClauseRef(addStmt);
                    if(!shared) policyMap.put(addRef,localName);
                }
                return;
            }
            spolpred = controller.getStateFromRequest(polpred);
            if(!spolpred.equals(polpred) || polpred.equals("accessInfo") || polpred.equals("access")
                    || polpred.equals("obey"))
            {
                String npred = "";
                for(int i=1;i<=cpred.arity();i++)
                {
                    if(i == 1)
                        npred = cpred.arg(i).toString();
                    else
                        npred = npred + "," + cpred.arg(i);
                }
                if(npred.equals(""))
                    npred = "'" + localName + "'";
                else
                    npred = npred + ",'" + localName + "'";
                // 'npred' cannot be blank below
                addStmt = polpred + "(" + npred + ")";
                if(peng.present(addStmt))
                {
                    addRef = peng.getClauseRef(addStmt);
                    policyMap.remove(addRef);
                }
                else if(peng.addStatement(addStmt))
                {
                    addRef = peng.getClauseRef(addStmt);
                    if(!shared) policyMap.put(addRef,localName);
                }
                return;
            }
            if(peng.requestable(policy,""))
            {
                String ppred = controller.format(policy,"'" + localName + "'");
                if(peng.present(ppred))
                {
                    addRef = peng.getClauseRef(ppred);
                    policyMap.remove(addRef);
                }
                else if(peng.addStatement(ppred))
                {
                    addRef = peng.getClauseRef(ppred);
                    if(!shared) policyMap.put(addRef,localName);
                    return;
                }
            }
        }
        if(peng.present(policy))
        {
            addRef = peng.getClauseRef(policy);
            policyMap.remove(addRef);
        }
        else if(peng.addStatement(policy))
        {
            addRef = peng.getClauseRef(policy);
            if(!shared) policyMap.put(addRef,localName);
        }
    }
    
    /* Eliminate every clause that is derived from a clause owned by the same entity.
     * The result is a negotiation (policy) tree where every edge lies between two clauses owned
     * by different entities.
     */
    public static Vector compressDerivationTree(Vector tree)
    {
        if(tree == null)
            return null;
        if(tree.size() == 0)
            return tree;
        String s = tree.elementAt(0).toString();
        StringTokenizer st = new StringTokenizer(s,Constants.DELIM);
        Long ref = Long.parseLong(st.nextToken());
        String sid = policyMap.get(ref);
        Vector child = (Vector) tree.elementAt(1);
        for(int i=0;i<child.size();i++)
        {
            Vector cnode =  (Vector) child.elementAt(i);
            if(cnode.size() == 0)
            {
                child.remove(i);
                i--;
                continue;
            }
            String cs = cnode.elementAt(0).toString();
            StringTokenizer cst = new StringTokenizer(cs,Constants.DELIM);
            Long cref = Long.parseLong(cst.nextToken());
            String csid = policyMap.get(cref);
            // Eliminate policies from the same side, or shared ones (like: from 'initialize.pl')
            if(sid.equals(csid) || csid == null)
            {
                // Replace root of subtree with the root's children
                Vector grandchild = (Vector) cnode.elementAt(1);
                child.remove(i);
                int gc = grandchild.size();
                for(int j=0;j<gc;j++)
                    child.insertElementAt(grandchild.elementAt(j),i+j);
                i--;
            }
            else
            {
                // Root is definitely a policy owned by the other side
                cnode = compressDerivationTree(cnode);
                child.set(i,cnode);
            }
        }
        tree.set(1,child);
        return tree;
    }
  
    public static int getDFSDepth(Vector tree)
    {
        if(tree == null || tree.size() < 2)
            return 0;
        Vector branches = (Vector) tree.elementAt(1);
        int children = branches.size();
        //int children = tree.size();
        int maxDepth = 0;
        for(int i=0;i<children;i++)
        {
            //int depth = getDFSDepth((Vector) tree.elementAt(i));
            int depth = getDFSDepth((Vector) branches.elementAt(i));
            if(maxDepth < depth)
                maxDepth = depth;
        }
        return maxDepth+1;
    }
    
    int countNodesInTree(Vector tree)
    {
        if(tree == null || tree.size() < 2)
            return 0;
        int numNodes = 1;
        Vector branches = (Vector) tree.elementAt(1);
        int children = branches.size();
        for(int i=0;i<children;i++)
            numNodes = numNodes + countNodesInTree((Vector) branches.elementAt(i));
        return numNodes;
    }
    
    String newClauseHead()
    {
        String s = "dummyClause" + globalCounter;
        globalCounter++;
        return s;
    }
    
    /* 'req' --> request generated for negotiation through Controller.generateLocalQuery(....)
     * Return request that is suited for oracular resolution.
     */
    String formQuery(String req, String localName)
    {
        Vector rtoks = peng.getTokens(Util.textToTerm(req));
        int size = rtoks.size();
        String retval = req;
        for(int i=0;i<size;i++)
        {
            String tok = rtoks.elementAt(i).toString();
            Compound c = (Compound) Util.textToTerm(tok);
            String cn = c.name();
            int ca = c.arity();
            String args = "";
            for(int j=1;j<=ca;j++)
                if(j == 1)
                    args = c.arg(j).toString();
                else
                    args = args + "," + c.arg(j);
            if(cn.equals("obey") || cn.equals("access") || cn.equals("accessInfo"))
            {
                if(args.equals(""))
                    tok = cn + "('" + localName + "')";
                else
                    tok = cn + "(" + args + ",'" + localName + "')";
            }
            else if(cn.equals("action"))
            {
                String arg2 = c.arg(2).toString();
                if(!(arg2.equals("permission") || arg2.contains("order")))
                {
                    if(args.equals(""))
                        tok = cn + "('" + localName + "',order)";
                    else
                        tok = cn + "('" + localName + "',order," + args + ")";
                }
            }
            else if(cn.equals("possess"))
            {
                if(args.equals(""))
                    tok = cn + "('" + localName + "')";
                else
                    tok = cn + "('" + localName + "'," + args + ")";
            }
            else
            {
                String stPred = controller.getStateFromRequest(cn);
                if(!stPred.equals(cn))
                {
                    if(args.equals(""))
                        tok = cn + "('" + localName + "')";
                    else
                        tok = cn + "(" + args + ",'" + localName + "')";
                }
                else if(peng.requestable(tok,""))
                {
                    if(args.equals(""))
                        tok = cn + "('" + localName + "')";
                    else
                        tok = cn + "('" + localName + "'," + args + ")";
                }
            }
            if(i == 0)
                retval = new String(tok);
            else
                retval = retval + "," + tok;
        }
        return retval;
    }
    
    /* Given a query (request), figure out the decision tree and compress it to find out the minimum
     * number of negotiation steps it would require to reach the result.
     */
    public int computeNegotiationSteps(String request, String localName, String negName)
    {
        //String req = controller.format(request,"'" + negName + "'");
        //String req = "action('" + negName + "',order,play,fod)";
        NegotiationMessage nm = new NegotiationMessage(
                "'" + negName + "'", "'" + localName + "'", NegotiationMessageType.REQUEST);
        Vector rtoks = peng.getTokens(Util.textToTerm(request));
        String rname = rtoks.elementAt(0).toString();
        nm.addEntry(rname,0);
        String rpredname = ((Compound) Util.textToTerm(rname)).name();
        if(controller.queryPred(rpredname))
            nm.setOption("q",0);
        else
            nm.setOption("r",0);
        for(int j=1;j<rtoks.size();j++)
        {
            String gelem = rtoks.elementAt(j).toString();
            nm.attachExtra(0,gelem);
        }
        String req = controller.generateLocalQuery(nm,0);
        req = formQuery(req,localName);
        Vector reqToks = peng.getTokens(Util.textToTerm(req));
        String addedSt = "";
        long addRef = 0;
        if(reqToks.size() > 1)
        {
            String nch = newClauseHead();
            addedSt = nch + " :- " + req;
            peng.addStatement(addedSt);
            addRef = peng.getClauseRef(addedSt);
            policyMap.put(addRef,localName);
            req = nch;
        }
        long startTime = System.currentTimeMillis();
        Vector dtree;
        if(!testDepthNeg)
            dtree = peng.getMinNegotiationTreeDepth("",req,localName,negName,localName,policyMap);
        else
            dtree = peng.getMinNegotiationTreeSteps("",req,localName,negName,localName,policyMap);
        long resolutionTime = System.currentTimeMillis() - startTime;
        //TEST-----
        Vector tree = (Vector) dtree.elementAt(1);
        /*if(tree.size() > 0)
        {
            System.out.println("UNCOMPRESSED TREE:\n------------------");
            printTree(0,tree);
            System.out.println("UNCOMPRESSED TREE DONE:\n------------------");
        }*/
        //-----TEST
        int derivationTreeDepth = (Integer)dtree.elementAt(0);
        if(derivationTreeDepth < 0)
            derivationTreeDepth = -1;   // Because it sometimes may return -2 as well.
        fullDepth = derivationTreeDepth;
        nodesExamined = countNodesInTree(tree);
        timeTaken = resolutionTime;
        if(derivationTreeDepth <= 0)
        {
            optimalSteps = -1;
            System.out.println("\tOracular Policy Resolution Time: " + resolutionTime + " milliseconds");
            return derivationTreeDepth;
        }
        
        dtree = compressDerivationTree(tree);
        Vector v = new Vector(2,0);
        v.addElement(0);
        v.addElement(dtree);
        dtree = v;
        //TEST-----
        tree = (Vector) dtree.elementAt(1);
        /*if(tree.size() > 0)
        {
            System.out.println("COMPRESSED TREE:\n------------------");
            printTree(0,tree);
            System.out.println("COMPRESSED TREE DONE:\n------------------");
        }*/
        //-----TEST
        int maxDepth = getDFSDepth((Vector) dtree.elementAt(1));
        System.out.println("\tMinimum depth of an Oracular Policy Resolution Tree: " + maxDepth);
        System.out.println("\tOracular Policy Resolution Time: " + resolutionTime + " milliseconds");
        if(reqToks.size() > 1)
        {
            //maxDepth--;
            peng.removeStatement(addedSt);
            policyMap.remove(addRef);
        }
        maxDepth = 2 * maxDepth + 1;    // Policy examination results in offer, plus termination step
        optimalSteps = maxDepth;
        return maxDepth;
    }
    
    public boolean negotiationFeasible(String request, String localName, String negName)
    {
        NegotiationMessage nm = new NegotiationMessage(
                "'" + negName + "'", "'" + localName + "'", NegotiationMessageType.REQUEST);
        Vector rtoks = peng.getTokens(Util.textToTerm(request));
        String rname = rtoks.elementAt(0).toString();
        nm.addEntry(rname,0);
        if(controller.queryPred(rname))
            nm.setOption("q",0);
        else
            nm.setOption("r",0);
        for(int j=1;j<rtoks.size();j++)
        {
            String gelem = rtoks.elementAt(j).toString();
            nm.attachExtra(0,gelem);
        }
        String req = controller.generateLocalQuery(nm,0);
        //String req = controller.format(request,"'" + negName + "'");
        return peng.solutionExists("",req);
    }
    
    void printTerm(String s, String ref)
    {
        Term t = Util.textToTerm(s);
        if(t.isCompound())
        {
            Compound c = (Compound) t;
            if(c.name().equals(":-"))
            {
                System.out.print(c.arg(1) + " :- ");
                s = c.arg(2).toString();
            }
        }
        String printStr = s;
        Vector comps = peng.getTokens(Util.textToTerm(s));
        int args = comps.size();
        for(int i=0;i<args;i++)
        {
            if(i == 0)
                printStr = comps.elementAt(0).toString();
            else
                printStr = printStr + " , " + comps.elementAt(i).toString();
        }
        System.out.println(printStr + " (" + ref + ")");
    }
    
    void printTree(int level, Vector tree)
    {
        if(tree == null)
            return;
        if(tree.size() == 0)
            return;
        String s = tree.elementAt(0).toString();
        System.out.print(level + ": ");
        StringTokenizer st = new StringTokenizer(s,Constants.DELIM);
        String ref = st.nextToken();
        String term = st.nextToken();
        printTerm(term,ref);
        /*if(i != tree.size()-1)
            System.out.println("          ||\n          \\/");
        else
            System.out.print("    ||    ");*/
        Vector child = (Vector) tree.elementAt(1);
        for(int i=0;i<child.size();i++)
            printTree(level+1, (Vector) child.elementAt(i));
    }
    
    static void testOracle(String sp1, String sp2)
    {
        String policySet1,policySet2; // Last 4 should be .pl files
        policySet1 = "/home/vrama/Panoply_test/source/panoply/policy/database/policy.pl";
        policySet2 = "/home/vrama/bin/eclipse/workspace/Panoply/source/panoply/policy/database/policy.pl";
        /*goalSet1 = "/home/vrama/Panoply_test/source/panoply/policy/database/requests.pl";
        goalSet2 = "/home/vrama/bin/eclipse/workspace/Panoply/source/panoply/policy/database/requests.pl";*/
        
        /*policySet1 = "/home/vrama/Panoply_test/source/panoply/policy/database/test_policy.pl";
        policySet2 = "/home/vrama/bin/eclipse/workspace/Panoply/source/panoply/policy/database/test_policy.pl";*/
        try{
            CentralizedPolicyResolver cpr = new CentralizedPolicyResolver(
                    "source/panoply/policy/database/initialize.pl",sp1,sp2);
            cpr.importPolicies(sp1,sp2,policySet1);
            cpr.importPolicies(sp2,sp1,policySet2);
            //String req = "action(order,play,VAR),voucher(VAR)";//"voucher(VAR)";
            //String req = "member('" + sp1 + "')";
            String req = "member";
            String neg1 = sp1;
            String neg2 = sp2;
            int dep = cpr.computeNegotiationSteps(req,neg1,neg2);
            //int dep = cpr.computeNegotiationSteps("member",sp2,sp1);
            System.out.println("NEG TREE: " + dep);
            
            String query = "dhas(X)";
            //Vector treeDepth = cpr.peng.getMinDerivationTreeDepth(policyFile,query);
            Vector treeDepth = cpr.peng.getMinNegotiationTreeDepth(policySet1,query,sp1,sp2,sp1,cpr.policyMap);
            int depth = Integer.parseInt(treeDepth.elementAt(0).toString());
            System.out.println("DEPTH of " + query + " = " + depth);
            Vector tree = (Vector) treeDepth.elementAt(1);
            if(tree.size() > 0)
            {
                System.out.println("Policies examined:\n------------------");
                cpr.printTree(0,tree);
            }
        } catch(Exception e) {e.printStackTrace();}
        System.exit(0);
    }
    
    /** This program takes two sets of goals and policy sets as input,
      * and produces a resolution result as output.
      * It also produces the minimum number of steps that a negotiation can be achieved in.
     */
    public static void main(String[] args)
    {
        String sp1,sp2,policySet1,policySet2,goalSet1,goalSet2; // Last 4 should be .pl files
        sp1 = "rsphere:11d1def534ea1be0:-15ca2ca4:104444f1577:-8000";
        sp2 = "nsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000";
        
        if(args.length > 0 && args[0].equals("TEST")) testOracle(sp1,sp2);
        
        policySet1 = "neg_expts/optimality_testing/negotiator1_testCase.pl";
        policySet2 = "neg_expts/optimality_testing/negotiator2_testCase.pl";
        goalSet1 = "neg_expts/optimality_testing/cpr_requests1";
        goalSet2 = "neg_expts/optimality_testing/cpr_requests2";
        
        if(args.length > 0)
        {
            if(args.length == 1)
                sp1 = args[0];
            else if(args.length == 2)
            {
                sp1 = args[0];
                sp2 = args[1];
            }
            else if(args.length == 3)
            {
                sp1 = args[0];
                sp2 = args[1];
                policySet1 = args[2];
            }
            else if(args.length == 4)
            {
                sp1 = args[0];
                sp2 = args[1];
                policySet1 = args[2];
                policySet2 = args[3];
            }
            else if(args.length == 5)
            {
                sp1 = args[0];
                sp2 = args[1];
                policySet1 = args[2];
                policySet2 = args[3];
                goalSet1 = args[4];
            }
            else
            {
                sp1 = args[0];
                sp2 = args[1];
                policySet1 = args[2];
                policySet2 = args[3];
                goalSet1 = args[4];
                goalSet2 = args[5];
            }
        }
        try{
            CentralizedPolicyResolver cpr = new CentralizedPolicyResolver(
                    "source/panoply/policy/database/test_initialize.pl",sp1,sp2);
            cpr.importPolicies(sp1,sp2,policySet1);
            cpr.importPolicies(sp2,sp1,policySet2);
            //cpr.peng.getPolicyList("");
            
            File mark = new File(policySet1);
            String dirname = mark.getParent();
            
            for(int i=0;i<2;i++)
            {
                String gset = i == 0 ? goalSet1:goalSet2;
                String neg1 = i == 0 ? sp1:sp2;
                String neg2 = i == 0 ? sp2:sp1;
                String resultFile = i == 0 ? dirname + "/cpr_results1":dirname + "/cpr_results2";
                FileWriter fw = new FileWriter(resultFile,true);
                FileReader fr = new FileReader(gset);
                BufferedReader br = new BufferedReader(fr);
                int count = 0;
                System.out.println("\nGoals posed by " + neg2 + " to " + neg1 + ":\n----------------");
                while(true)
                {
                    String req = br.readLine();
                    if(req == null)
                        break;
                    req = req.trim();
                    if(req.startsWith("%"))
                        continue;
                    System.out.println("\nREQ " + (count++) + ": " + req);
                    int dep = cpr.computeNegotiationSteps(req,neg1,neg2);
                    System.out.println("\tNumber of Steps in an Optimal Negotiation: " + dep);
                    fw.append(cpr.optimalSteps + " " + cpr.fullDepth + " " + cpr.nodesExamined + " " +
                            cpr.timeTaken + " " + cpr.numFacts + " " + cpr.numRules + "\n");
                    cpr.peng.examinedPredDepths = new Hashtable();
                }
                fw.close();
                br.close();
                fr.close();
            }
            
            cpr.testDepthNeg = true;
            cpr.peng.examinedPredDepths = new Hashtable();
            for(int i=0;i<2;i++)
            {
                String gset = i == 0 ? goalSet1:goalSet2;
                String neg1 = i == 0 ? sp1:sp2;
                String neg2 = i == 0 ? sp2:sp1;
                String resultFile = i == 0 ? dirname + "/cpr_results_nsteps1":dirname + "/cpr_results_nsteps2";
                FileWriter fw = new FileWriter(resultFile,true);
                FileReader fr = new FileReader(gset);
                BufferedReader br = new BufferedReader(fr);
                int count = 0;
                System.out.println("\nGoals posed by " + neg2 + " to " + neg1 + ":\n----------------");
                while(true)
                {
                    String req = br.readLine();
                    if(req == null)
                        break;
                    req = req.trim();
                    if(req.startsWith("%"))
                        continue;
                    System.out.println("\nREQ " + (count++) + ": " + req);
                    int dep = cpr.computeNegotiationSteps(req,neg1,neg2);
                    System.out.println("\tNumber of Steps in an Optimal Negotiation: " + dep);
                    fw.append(cpr.optimalSteps + " " + cpr.fullDepth + " " + cpr.nodesExamined + " " +
                            cpr.timeTaken + " " + cpr.numFacts + " " + cpr.numRules + "\n");
                    cpr.peng.examinedPredDepths = new Hashtable();
                }
                fw.close();
                br.close();
                fr.close();
            }
        } catch(Exception e) {e.printStackTrace();}
    }
}
