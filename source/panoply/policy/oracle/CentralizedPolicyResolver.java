/**
 * 
 */
package panoply.policy.oracle;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.FileReader;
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
    PolicyEngine peng;
    Controller controller;
    Hashtable<Long,String> policyMap;
    
    public CentralizedPolicyResolver(String initFile)
    throws Exception
    {
        peng = new PolicyEngine();
        peng.initProlog();
        peng.initialize(initFile);
        controller = new Controller("","",peng);
        policyMap = new Hashtable<Long,String>();
    }
    
    // Imports policies from a given file to maintain a consistent central database
    private boolean importPolicies(String localName, String negName, String policyFile)
    {
        importPolicyFact(localName, negName, "localSphereID('" + localName + "')");
        importPolicyFact(localName, negName, "negotiator('" + negName + "',negThread)");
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
                                importPolicyFact(localName,negName,pred);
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
            String bterm = mbody.elementAt(i).toString();
            Compound cbterm = (Compound) Util.textToTerm(bterm);
            if(!cbterm.name().equals("localSphereID") && !cbterm.name().equals("negotiator")
                    && !cbterm.name().equals("candidateSphere"))
            {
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
            String addStmt = head + " :- " + newbody;
            if(peng.addStatement(addStmt))
            {
                long addRef = peng.getClauseRef(addStmt);
                policyMap.put(addRef,localName);
            }
        }
    }
    
    private void importPolicyFact(String localName, String negName, String policy)
    {
        String statement = "";
        String addStmt = "";
        long addRef;
        if((statement = controller.possession(policy)) != null)
        {
            addStmt = "possess('" + localName + "'," + statement + ")";
            if(peng.addStatement(addStmt))
            {
                addRef = peng.getClauseRef(addStmt);
                policyMap.put(addRef,localName);
            }
            addStmt = "permitted('" + localName + "'," + statement + ")";
            if(peng.addStatement(addStmt))
            {
                addRef = peng.getClauseRef(addStmt);
                policyMap.put(addRef,localName);
            }
        }
        else if((statement = controller.action(policy)) != null)
        {
            String type = peng.getArgument(policy,2);
            if(!type.equals("permission"))
            {
                addStmt = "action('" + localName + "',order," + statement + ")";
                if(peng.addStatement(addStmt))
                {
                    addRef = peng.getClauseRef(addStmt);
                    policyMap.put(addRef,localName);
                }
            }
            else
            {
                Compound cstmt = (Compound) Util.textToTerm(policy);
                addStmt = "action('" + localName + "'";
                for(int i=2;i<=cstmt.arity();i++)
                    addStmt = addStmt + "," + cstmt.arg(i);
                addStmt = addStmt + ")";
                if(peng.addStatement(addStmt))
                {
                    addRef = peng.getClauseRef(addStmt);
                    policyMap.put(addRef,localName);
                }
            }
        }
        else if((statement = controller.policy(policy)) != null)
        {
            String fst = controller.format(statement,"'" + localName + "'");
            if(peng.addStatement(fst))
            {
                addRef = peng.getClauseRef(fst);
                policyMap.put(addRef,localName);
            }
        }
        else
        {
            String polpred = peng.getPredName(policy);
            String spolpred = controller.getStateFromRequest(polpred);
            if(!spolpred.equals(polpred))
            {
                addStmt = controller.format(spolpred,"'" + localName + "'");
                if(peng.addStatement(addStmt))
                {
                    addRef = peng.getClauseRef(addStmt);
                    policyMap.put(addRef,localName);
                }
            }
        }
        if(peng.addStatement(policy))
        {
            addRef = peng.getClauseRef(policy);
            policyMap.put(addRef,localName);
        }
        //System.out.println("Importing FACT: " + policy);
    }
    
    /* Eliminate every clause that is derived from a clause owned by the same entity.
     * The result is a negotiation (policy) tree where every edge lies between two clauses owned
     * by different entities.
     */
    Vector compressDerivationTree(Vector tree)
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
            String cs = cnode.elementAt(0).toString();
            StringTokenizer cst = new StringTokenizer(cs,Constants.DELIM);
            Long cref = Long.parseLong(cst.nextToken());
            String csid = policyMap.get(cref);
            if(sid.equals(csid))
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
        return tree;
    }
    
    int getDFSDepth(Vector tree)
    {
        int children = tree.size();
        int maxDepth = 0;
        for(int i=0;i<children;i++)
        {
            int depth = getDFSDepth((Vector) tree.elementAt(i));
            if(maxDepth < depth)
                maxDepth = depth;
        }
        return maxDepth+1;
    }
    
    /* Given a query (request), figure out the decision tree and compress it to find out the minimum
     * number of negotiation steps it would require to reach the result.
     */
    int computeNegotiationSteps(String request, String localName, String negName)
    {
        String req = controller.format(request,"'" + negName + "'");
        Vector dtree = peng.getMinNegotiationTreeDepth("",req,localName,negName);
        dtree = compressDerivationTree(dtree);
        int maxDepth = getDFSDepth((Vector) dtree.elementAt(1));
        printTree(0,(Vector) dtree.elementAt(1));
        maxDepth = 2 * maxDepth + 1;    // Policy examination results in offer, plus termination step
        return maxDepth;
    }
    
    boolean negotiationFeasible(String request, String localName, String negName)
    {
        String req = controller.format(request,"'" + negName + "'");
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
        System.out.println(printStr + "(" + ref + ")");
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
    /** This program takes two sets of goals and policy sets as input,
      * and produces a resolution result as output.
      * It also produces the minimum number of steps that a negotiation can be achieved in.
     */
    public static void main(String[] args)
    {
        String sp1 = args[0];
        String sp2 = args[1];
        // Each of the below should be .pl files
        /*String goalSet1 = args[2];
        String goalSet2 = args[3];
        String policySet1 = args[4];
        String policySet2 = args[5];*/
        try{
            CentralizedPolicyResolver cpr;
            cpr = new CentralizedPolicyResolver("source/panoply/policy/database/initialize.pl");
            //cpr.importPolicies(sp1,sp2,args[4]);
            //cpr.importPolicies(sp2,sp1,args[5]);
            String policyFile = "/home/vrama/Panoply_test/source/panoply/policy/database/policy.pl";
            cpr.importPolicies(sp1,sp2,policyFile);
            policyFile = "source/panoply/policy/database/policy.pl";
            cpr.importPolicies(sp1,sp2,policyFile);
            int dep = cpr.computeNegotiationSteps("member('" + sp2 + "')",sp1,sp2);
            System.out.println("NEG TREE: " + dep);
            String query = "dhas(X)";
            //Vector treeDepth = cpr.peng.getMinDerivationTreeDepth(policyFile,query);
            Vector treeDepth = cpr.peng.getMinNegotiationTreeDepth(policyFile,query,sp1,sp2);
            int depth = Integer.parseInt(treeDepth.elementAt(0).toString());
            Vector tree = (Vector) treeDepth.elementAt(1);
            System.out.println("DEPTH of " + query + " = " + depth);
            if(tree.size() > 0)
            {
                System.out.println("Policies examined:\n------------------");
                cpr.printTree(0,tree);
            }
        } catch(Exception e) {e.printStackTrace();}
    }
}
