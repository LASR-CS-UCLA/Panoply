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

/**
 * @author vrama
 *
 */
public class CentralizedPolicyResolver
{
    PolicyEngine peng;
    Controller controller;
    
    public CentralizedPolicyResolver(String initFile)
    throws Exception
    {
        peng = new PolicyEngine();
        peng.initProlog();
        peng.initialize(initFile);
        controller = new Controller("","",peng);
    }
    
    // Imports policies from a given file to maintain a consistent central database
    private boolean importPolicies(String localName, String negName, String policyFile)
    {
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
        Hashtable unifier = new Hashtable();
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
            peng.addStatement(head);
        else
            peng.addStatement(head + " :- " + newbody);
    }
    
    private void importPolicyFact(String localName, String negName, String policy)
    {
        String statement = "";
        if((statement = controller.possession(policy)) != null)
        {
            peng.addStatement("possess('" + localName + "'," + statement + ")");
            peng.addStatement("permitted('" + localName + "'," + statement + ")");
        }
        else if((statement = controller.action(policy)) != null)
        {
            // 'format' with sphereID
        }
        else if((statement = controller.policy(policy)) != null)
        {
            // 'format' with sphereID
        }
        peng.addStatement(policy);
        System.out.println("Importing FACT: " + policy);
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
        String goalSet1 = args[2];
        String goalSet2 = args[3];
        String policySet1 = args[4];
        String policySet2 = args[5];
        try{
            CentralizedPolicyResolver cpr = new CentralizedPolicyResolver
            ("/home/vrama/bin/eclipse/workspace/Panoply/source/panoply/policy/database/initialize.pl");
            cpr.importPolicies(sp1,sp2,args[4]);
            cpr.importPolicies(sp2,sp1,args[5]);
        } catch(Exception e) {e.printStackTrace();}
    }
}
