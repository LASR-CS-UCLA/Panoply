package panoply.policy.experiments;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Random;
import java.util.StringTokenizer;
import java.util.Vector;

import panoply.policy.Constants;
import panoply.policy.Controller;
import panoply.policy.NegotiationMessage;
import panoply.policy.NegotiationMessageType;
import panoply.policy.PolicyEngine;
import panoply.policy.oracle.CentralizedPolicyResolver;

import jpl.Compound;
import jpl.PrologException;
import jpl.Query;
import jpl.Term;
import jpl.Util;

/**
 * @author vrama
 *
 */
public class DatabaseGenerator
{
    static final int PREDICATE_NAME_LENGTH = 4;
    static final int MAX_VARIABLE_NAME_LENGTH = 3;
    static final int MAX_CONSTANT_LENGTH = 3;   // 33696 unique constants
    static long globalCounter = 0;
    objectPool pool = new objectPool();
    RandomizedFunctions rf = new RandomizedFunctions();
    PolicyEngine peng;
    Controller cont;
    CentralizedPolicyResolver cpr;
    String outputFile1 = "neg_expts/optimality_testing/negotiator1_";
    String outputFile2 = "neg_expts/optimality_testing/negotiator2_";
    String outputFile = "testCase.pl";
    String negotiator1 = "neg1:sphere1";
    String negotiator2 = "neg2:sphere2";
    
    public DatabaseGenerator()
    throws Exception
    {
        /*peng = new PolicyEngine();
        peng.setJPLModeToFalse();
        peng.initProlog();*/
        cpr = new CentralizedPolicyResolver("source/panoply/policy/database/test_initialize.pl",
                negotiator1,negotiator2);
        peng = cpr.peng;
        cont = cpr.controller;
    }

    public void runTests()
    throws IOException
    {
        /* Average must be less than or equal to the current maximum.
         * Apart from that, we can vary all parameters from 1 to the maximum specified.
         */
        int numSets = 100;
        int BMAX = 10;
        int DMAX = 20;
        for(int i=1;i<=BMAX;i++)
        {
            for(int j=1;j<=DMAX;j++)
            {
                for(int k=1;k<=numSets;k++)
                {
                    String dir = "neg_expts/optimality_testing/real/" + i + "_" + j + "/" + k + "/";
                    File f = new File(dir);
                    if(!f.exists())
                        f.mkdirs();
                    outputFile1 = dir + "negotiator1_" + outputFile;
                    outputFile2 = dir + "negotiator2_" + outputFile;
                    runTests(0,0,i,j);
                    globalCounter = 0;
                }
                System.out.println("Generated test cases for B = " + i + " ; D = " + j);
            }
        }
        
        /* The goal here is to generate a bunch of test cases:
         *      1) Policy database files; 2) Request files
         * Group the above sets based on the parameters they are characteristic of:
         *      i.e., a set of test cases with maximum branching factor 4 and maximum
         *      depth 8 will be stored under a folder indicated by max_4_8. Or a set
         *      with average branching factor 3 and average depth 12 will be stored
         *      under a folder indicated by avg_3_12.
         * Then run test results for each such folder at a time, and report results
         * characteristic of max_b_d or avg_b_d.
         */
    }

    public void runTests(int b, int d)
    throws IOException
    {
        /* Average must be less than or equal to the current maximum.
         * Apart from that, we can vary all parameters from 1 to the maximum specified.
         */
        int numSets = 100;
        for(int k=1;k<=numSets;k++)
        {
            String dir = "neg_expts/optimality_testing/real/" + b + "_" + d + "/" + k + "/";
            File f = new File(dir);
            if(!f.exists())
                f.mkdirs();
            outputFile1 = dir + "negotiator1_" + outputFile;
            outputFile2 = dir + "negotiator2_" + outputFile;
            runTests(0,0,b,d);
            globalCounter = 0;
        }
        System.out.println("Generated test cases for B = " + b + " ; D = " + d);
    }
    
    /* Given a set of predicates with blank arguments, fill it with arguments in serial order
     * We assume that the number of arguments provided is equal to that needed to fill each predicate
     */
    String[] assignArguments(String predicates[], String arguments[])
    {
        int numPreds = predicates.length;
        int numArgs = arguments.length;
        int argCount = 0;
        for(int i=0;i<numPreds;i++)
        {
            Compound cpred = (Compound) Util.textToTerm(predicates[i]);
            int carity = cpred.arity();
            String npred = "";
            for(int j=0;j<carity;j++)
            {
                if(argCount > numArgs)
                    return predicates;
                if(j == 0)
                    npred = arguments[argCount];
                else
                    npred = npred + "," + arguments[argCount];
                argCount++;
            }
            if(carity > 0)
                predicates[i] = cpred.name() + "(" + npred + ")";
        }
        return predicates;
    }
    
    String[] assignClauseHeadArguments(String[] predicates, Hashtable pmap, Hashtable smap)
    {
        int numPreds = predicates.length;
        Random r = new Random();
        for(int i=0;i<numPreds;i++)
        {
            Compound spred = (Compound) Util.textToTerm(predicates[i]);
            int sarity = spred.arity();
            String npred;
            String sname = spred.name();
            // Get mapping from request predicate to a set of state predicates
            Object ostates = (Vector) pmap.get(sname);
            Vector states = new Vector(0,1);
            if(ostates != null)
                states = (Vector) ostates;
            int ssize = states.size();
            Vector stConsts = new Vector(0,1);
            for(int j=0;j<ssize;j++)
            {
                // Get mapping from state predicate to a set of constant argument names
                Object oconsts = smap.get(states.elementAt(j));
                Vector consts = new Vector(0,1);
                if(oconsts != null)
                    consts = (Vector) oconsts;
                stConsts.addAll(consts);
            }
            if(stConsts.isEmpty())
                stConsts.addElement("VAR");
            int nconsts = stConsts.size();
            npred = spred.arg(1).toString();    // Should be 'X'
            if(sname.equals("access"))
            {
                if(sarity > 2)
                {
                    if(stConsts.contains("VAR"))
                    {
                        stConsts.remove("VAR");
                        stConsts.addElement("VARConst");
                        npred = npred + "," + stConsts.get(r.nextInt(nconsts)).toString() + ",VAR";
                    }
                    else
                        npred = npred + "," + stConsts.get(r.nextInt(nconsts)).toString() + ",VAR";
                }
                else
                    npred = npred + ",VAR";
                predicates[i] = sname + "(" + npred + ")";
                continue;
            }
            for(int j=1;j<sarity;j++)
                npred = npred + "," + stConsts.get(r.nextInt(nconsts));
            predicates[i] = sname + "(" + npred + ")";
        }
        return predicates;
    }
    
    /* Fill in arguments for association predicates using first arguments from ground predicates.
     * Remaining arguments are drawn from a data structure mapping predicate names to characteristic
     * arguments
     */
    Vector associateCharacteristic(String[] cpreds, String[] gpreds, Hashtable cmap)
    {
        int numCh = cpreds.length;
        int numGp = gpreds.length;
        String[] gnames = new String[numGp];
        int numGnames = 0;
        for(int i=0;i<gpreds.length;i++)
        {
            Compound cg = (Compound) Util.textToTerm(gpreds[i]);
            if(cg.arity() > 0)
            {
                gnames[i] = cg.arg(1).toString();
                numGnames++;
            }
        }
        Random r = new Random();
        Hashtable associations = new Hashtable();
        for(int i=0;i<numCh;i++)
        {
            Compound cpred = (Compound) Util.textToTerm(cpreds[i]);
            int carity = cpred.arity();
            int index = r.nextInt(numGnames);
            String npred = gnames[index];
            Object oconsts = cmap.get(cpred.name());
            Vector consts = new Vector(0,1);
            if(oconsts != null)
                consts = (Vector) oconsts;
            else
                consts.addElement(rf.randomString(MAX_CONSTANT_LENGTH,false));
            int nconsts = consts.size();
            for(int j=1;j<carity;j++)
                npred = npred + "," + consts.get(r.nextInt(nconsts));
            cpreds[i] = cpred.name() + "(" + npred + ")";
            
            // Add association of ground predicate and characteristic predicates
            Object assocs = associations.get(gpreds[index]);
            Vector vassoc = new Vector(0,1);
            if(assocs != null)
                vassoc = (Vector) assocs;
            if(!vassoc.contains(cpreds[i]))
                vassoc.addElement(cpreds[i]);
            associations.put(gpreds[index],vassoc);
        }
        Vector retval = new Vector(2,0);
        retval.addElement(cpreds);
        retval.addElement(associations);
        return retval;
    }
    
    /* Fill in arguments for association predicates using arguments from ground predicates.
     * Remaining arguments are drawn from a data structure mapping predicate names to characteristic
     * arguments
     */
    Vector associateState(String[] spreds, String[] gpreds, Hashtable smap)
    {
        int numSt = spreds.length;
        int numGp = gpreds.length;
        String[] gnames = new String[numGp];
        int numGnames = 0;
        for(int i=0;i<gpreds.length;i++)
        {
            Compound cg = (Compound) Util.textToTerm(gpreds[i]);
            if(cg.arity() > 0)
            {
                gnames[i] = cg.arg(1).toString();
                numGnames++;
            }
        }
        Hashtable newSmap = new Hashtable();
        Random r = new Random();
        Hashtable associations = new Hashtable();
        for(int i=0;i<numSt;i++)
        {
            Compound spred = (Compound) Util.textToTerm(spreds[i]);
            int sarity = spred.arity();
            String npred;
            String sname = spred.name();
            Object oconsts = smap.get(sname);
            Vector consts = new Vector(0,1);
            if(oconsts != null)
                consts = (Vector) oconsts;
            else
                consts.addElement(rf.randomString(MAX_CONSTANT_LENGTH,false));
            int nconsts = consts.size();
            int index = -1;
            if(sname.equals("possess"))
            {
                if(sarity > 1)
                {
                    npred = consts.get(r.nextInt(nconsts)).toString();
                    if(oconsts != null)
                    {
                        Object onsmap = newSmap.get(sname);
                        Vector vnsmap = new Vector(0,1);
                        if(onsmap != null)
                            vnsmap = (Vector) onsmap;
                        vnsmap.addElement(npred);
                        newSmap.put(sname,vnsmap);
                    }
                    // Assume the next argument will be a number
                    npred = npred + "," + rf.randomInteger(6,false);
                }
                else
                {
                    index = r.nextInt(numGnames);
                    npred = gnames[index];
                }
                spreds[i] = spred.name() + "(" + npred + ")";
            }
            else
            {
                npred = "";
                if(sarity > 0)
                {
                    npred = consts.get(r.nextInt(nconsts)).toString();
                    if(oconsts != null)
                    {
                        Object onsmap = newSmap.get(sname);
                        Vector vnsmap = new Vector(0,1);
                        if(onsmap != null)
                            vnsmap = (Vector) onsmap;
                        vnsmap.addElement(npred);
                        newSmap.put(sname,vnsmap);
                    }
                }
                if(sarity > 1)
                {
                    index = r.nextInt(numGnames);
                    npred = npred + "," + gnames[index];
                }
                for(int j=2;j<sarity;j++)
                    npred = npred + "," + rf.randomString(MAX_CONSTANT_LENGTH,false);
                spreds[i] = sname + "(" + npred + ")";
            }
            
            // Add association of ground predicate and characteristic predicates
            if(index >= 0)
            {
                Object assocs = associations.get(spreds[i]);
                Vector vassoc = new Vector(0,1);
                if(assocs != null)
                    vassoc = (Vector) assocs;
                vassoc.addElement(gpreds[index]);
                associations.put(spreds[i],vassoc);
            }
            else
                associations.put(spreds[i],new Vector(0,1));
        }
        Vector retval = new Vector(2,0);
        retval.addElement(spreds);
        retval.addElement(associations);
        Enumeration smapKeys = smap.keys();
        while(smapKeys.hasMoreElements())
        {
            String smapkey = smapKeys.nextElement().toString();
            if(newSmap.get(smapkey) == null)
                newSmap.put(smapkey,smap.get(smapkey));
        }
        retval.addElement(newSmap);
        return retval;
    }
    
    String[] eliminateSimilarPredicates(String[] predicates)
    {
        String[] ret;
        Vector vpreds = new Vector(0,1);
        Vector indices = new Vector(0,1);
        for(int i=0;i<predicates.length;i++)
        {
            Compound c = (Compound) Util.textToTerm(predicates[i]);
            String s = c.name() + "/" + c.arity();
            if(!vpreds.contains(s))
            {
                vpreds.addElement(s);
                indices.addElement(i);
            }
        }
        int rs = indices.size();
        ret = new String[rs];
        for(int i=0;i<rs;i++)
            ret[i] = new String(predicates[(Integer) indices.elementAt(i)]);
        return ret;
    }
    
    String[] obfuscate(String preds[])
    {
        //Implicitly assume there is only one predicate in each array entry
        for(int i=0;i<preds.length;i++)
        {
            Compound c = (Compound) Util.textToTerm(preds[i]);
            int a = c.arity();
            String args = "";
            for(int j=1;j<=a;j++)
            {
                if(j == 1)
                    args = "VAR";
                else
                    args = args + ",VAR" + (j-1);
            }
            if(!args.equals(""))
                preds[i] = c.name() + "(" + args + ")";
        }
        return preds;
    }
    
    Vector obfuscateAndAssociateCharacteristics(String[] predicates, Hashtable associations,
            String stPred)
    {
        int pnum = predicates.length;
        Compound cstPred = (Compound) Util.textToTerm(stPred);
        String cstName = cstPred.name();
        Hashtable ch = new Hashtable();
        for(int i=1;i<=cstPred.arity();i++)
            ch.put(cstPred.arg(i).toString(),"");
        int maxcount = 0;
        for(int i=0;i<pnum;i++)
        {
            Object assoc = associations.get(predicates[i]);
            String[] sassoc;
            if(assoc != null)
            {
                Vector vassoc = (Vector) assoc;
                int vs = vassoc.size();
                String s[] = new String[vs];
                for(int j=0;j<vs;j++)
                    s[j] = vassoc.elementAt(j).toString();
                s = eliminateSimilarPredicates(s);
                //sassoc = rf.randomSelection(s,s.length);
                sassoc = rf.randomSelection(s,1);
            }
            else
                sassoc = new String[0];
            Compound cpred = (Compound) Util.textToTerm(predicates[i]);
            Hashtable h = new Hashtable();
            int car = cpred.arity();
            String obpred = cpred.name();
            for(int j=1;j<=car;j++)
            {
                String var = "";
                if(j == 1)
                    var = "VAR";
                else
                    var = "VAR" + (j-1);
                h.put(cpred.arg(j).toString(),var);
                if(ch.containsKey(cpred.arg(j).toString()))
                    ch.put(cpred.arg(j).toString(),var);
                if(j==1)
                    obpred = obpred + "(" + var;
                else
                    obpred = obpred + "," + var;
            }
            if(car >= 1)
                obpred = obpred + ")";
            int count = (car <= 0 ? 1:car);
            for(int j=0;j<sassoc.length;j++)
            {
                Compound csassoc = (Compound) Util.textToTerm(sassoc[j]);
                obpred = obpred + "," + csassoc.name();
                int cass = csassoc.arity();
                for(int k=1;k<=cass;k++)
                {
                    String carg = csassoc.arg(k).toString();
                    Object ocvar = h.get(carg);
                    String cvar = "";
                    if(ocvar == null)
                    {
                        cvar = "VAR" + count;
                        count++;
                    }
                    else
                        cvar = ocvar.toString();
                    if(k==1)
                        obpred = obpred + "(" + cvar;
                    else
                        obpred = obpred + "," + cvar;
                }
                if(cass >= 1)
                    obpred = obpred + ")";
            }
            if(count > maxcount)
                maxcount = count;
            predicates[i] = obpred;
        }
        maxcount = (maxcount <= 0 ? 1:maxcount);
        String nstPred = "";
        if(cstName.equals("accessInfo"))
            nstPred = stPred;
        else
        {
            for(int i=1;i<=cstPred.arity();i++)
            {
                String arg = cstPred.arg(i).toString();
                if(arg.equals("X"))
                {
                    if(i == 1)
                        nstPred = arg;
                    else
                        nstPred = nstPred + "," + arg;
                    continue;
                }
                if(i == 1 && (cstName.equals("member") || cstName.equals("memberIn")))
                {
                    nstPred = "X";
                    break;
                }
                String charg = ch.get(arg).toString();
                if(charg.equals(""))
                {
                    if(i == 1 && cstName.equals("action") && !arg.equals("X"))
                        charg = cstPred.arg(i).toString();
                    else if(i == 1 && cstName.equals("possess") && !arg.equals("X") && cstPred.arity() == 2)
                        charg = cstPred.arg(i).toString();
                    else if(i == 2 && cstPred.arity() > 2 && cstName.equals("action") &&
                            cstPred.arg(1).toString().equals("X"))
                        charg = cstPred.arg(i).toString();
                    else if(i == 2 && cstPred.arity() > 2 && (cstName.equals("possess")))
                        charg = cstPred.arg(i).toString();
                    else
                    {
                        charg = "VAR" + maxcount;
                        maxcount++;
                    }
                }
                if(i == 1)
                    nstPred = charg;
                else
                    nstPred = nstPred + "," + charg;
            }
            if(nstPred.equals(""))
                nstPred = cstName;
            else
                nstPred = cstName + "(" + nstPred + ")";
        }
        Vector retval = new Vector(2,0);
        retval.addElement(predicates);
        retval.addElement(nstPred);
        return retval;
    }
    
    long globalCount()
    {
        globalCounter++;
        return globalCounter-1;
    }
    
    String modifyVars(String s)
    {
        Term t = Util.textToTerm(s);
        if(t.isCompound())
        {
            Query qvars = new Query("term_variables((" + s + "),LISTmodifyVars)");
            if(!qvars.hasSolution())
                return s;
            Hashtable hvars = qvars.oneSolution();
            hvars.remove("LISTmodifyVars");
            Enumeration evars = hvars.keys();
            Hashtable modifiedhvars = new Hashtable();
            while(evars.hasMoreElements())
            {
                Object ovars = evars.nextElement();
                String varname = ovars.toString();
                if(varname.equals("X"))
                    continue;
                // If 'varname' doesn't end with an integer ('VAR', for example), add a '0'
                char lastvarchar = varname.charAt(varname.length()-1);
                if(lastvarchar < 48 || lastvarchar > 57)
                    varname = varname + "0";
                String modvarname = varname + globalCount();
                modifiedhvars.put(ovars,modvarname);
            }
            s = peng.unify(s,modifiedhvars,null);
            Compound cs = (Compound) Util.textToTerm(s);
            Vector vs = peng.getTokens(cs);
            int car = vs.size();
            for(int i=0;i<car;i++)
            {
                if(i==0)
                    s = vs.elementAt(i).toString();
                else
                    s = s + "," + vs.elementAt(i).toString();
            }
        }
        return s;
    }
    
    String newVarName(String varname)
    {
        if(varname.equals("X"))
            return varname;
        // If 'varname' doesn't end with an integer ('VAR', for example), add a '0'
        char lastvarchar = varname.charAt(varname.length()-1);
        if(lastvarchar < 48 || lastvarchar > 57)
            varname = varname + "0";
        String modvarname = varname + globalCount();
        return modvarname;
    }
    
    String addStateVar(String s)
    {
        Term t = Util.textToTerm(s);
        if(t.isCompound())
        {
            Compound c = (Compound) t;
            String n = c.name();
            int a = c.arity();
            if(a == 0)
                s = n + "(X";
            else
            {
                if(c.arg(1).toString().equals("X"))
                    s = n + "(";
                else
                    s = n + "(X";
            }
            for(int i=1;i<=a;i++)
                s = s + "," + c.arg(i);
            s = s + ")";
        }
        return s;
    }
    
    String removeStateVar(String s)
    {
        Term t = Util.textToTerm(s);
        if(t.isCompound())
        {
            Compound c = (Compound) t;
            String n = c.name();
            int a = c.arity();
            if(a > 0)
            {
                int start = 1;
                s = "";
                if(c.arg(1).toString().equals("X"))
                    start = 2;
                for(int i=start;i<=a;i++)
                {
                    if(i == start)
                        s = c.arg(i).toString();
                    else
                        s = s + "," + c.arg(i);
                }
                if(start <= a)
                    s = n + "(" + s + ")";
                else
                    s = n;
            }
        }
        return s;
    }
    
    String requestToState(String req)
    {
        Term t = Util.textToTerm(req);
        if(t.isCompound())
        {
            Compound c = (Compound) t;
            String n = c.name();
            int a = c.arity();
            if(n.equals("access"))
            {
                req = "possess(";
                assert(a>=1);
                for(int i=1;i<=a;i++)
                {
                    if(i == 1)
                        req = req + c.arg(i);
                    else
                        req = req + "," + c.arg(i);
                }
                req = req + ")";
            }
            else if(n.equals("obey"))
            {
                req = "action(";
                assert(a>=1);
                for(int i=1;i<=a;i++)
                {
                    if(i == 1)
                        req = req + c.arg(i);
                    else
                        req = req + "," + c.arg(i);
                }
                req = req + ",VAR0" + globalCount() + ")";
            }
            else if(n.equals("member"))
            {
                req = "memberIn(";
                assert(a>=1);
                for(int i=1;i<=a;i++)
                {
                    if(i == 1)
                        req = req + c.arg(i);
                    else
                        req = req + "," + c.arg(i);
                }
                req = req + ")";
            }
        }
        return req;
    }
    
    String stateToRequest(String s, String appends)
    {
        Term t = Util.textToTerm(s);
        Random r = new Random(System.currentTimeMillis());
        if(t.isCompound())
        {
            Compound c = (Compound) t;
            String n = c.name();
            int a = c.arity();
            if(n.equals("accessInfo") && a > 1 && c.arg(1).toString().equals("X"))
            {
                String varname = c.arg(2).toString();
                Compound capp = (Compound) Util.textToTerm(appends);
                if(capp.name().equals("="))
                {
                    if(capp.arg(1).toString().equals(varname))
                        s = modifyVars(addStateVar(capp.arg(2).toString()));
                }
                else if(capp.name().equals(","))
                {
                    Vector apps = peng.getTokens(capp);
                    s = addStateVar(apps.elementAt(0).toString());
                    int asize = apps.size();
                    for(int i=1;i<asize;i++)
                        s = s + "," + apps.elementAt(i);
                    s = modifyVars(s);
                }
                else
                    s = modifyVars(addStateVar(appends));
                return s;
            }
            String args = "";
            for(int i=1;i<=a;i++)
            {
                String arg = c.arg(i).toString();
                if(i == 1)
                {
                    if(!arg.equals("X"))
                    {
                        args = args + "X";
                        if(n.equals("action") && !(arg.equals("order") || arg.equals("permission")))
                        {
                            /*boolean actionType = r.nextBoolean();
                            if(actionType)
                                args = args + ",order";
                            else
                                args = args + ",permission";*/
                            args = args + ",order";
                        }
                        args = args + "," + arg;
                    }
                    else
                        args = arg;
                    continue;
                }
                if(i == 2 && n.equals("action") && c.arg(1).toString().equals("X"))
                {
                    if(!(arg.equals("order") || arg.equals("permission")))
                    {
                        /*boolean actionType = r.nextBoolean();
                        if(actionType)
                            args = args + ",order";
                        else
                            args = args + ",permission";*/
                        args = args + ",order";
                    }
                }
                args = args + "," + arg;
            }
            if(a == 0)
                args = "X";
            s = n + "(" + args + ")";
        }
        if(appends == null || appends.equals(""))
            s = modifyVars(s);
        else
            s = modifyVars(s + "," + appends);
        return s;
    }
    
    String stateToClauseArgument(String s, String appends)
    {
        Term t = Util.textToTerm(s);
        if(t.isCompound())
        {
            Compound c = (Compound) t;
            String n = c.name();
            int a = c.arity();
            if(n.equals("accessInfo") && a > 1 && c.arg(1).toString().equals("X"))
            {
                String varname = c.arg(2).toString();
                Compound capp = (Compound) Util.textToTerm(appends);
                if(capp.name().equals("="))
                {
                    if(capp.arg(1).toString().equals(varname))
                        s = modifyVars(capp.arg(2).toString());
                }
                else if(capp.name().equals(","))
                {
                    Vector apps = peng.getTokens(capp);
                    s = apps.elementAt(0).toString();
                    int asize = apps.size();
                    for(int i=1;i<asize;i++)
                        s = s + "," + apps.elementAt(i);
                    s = modifyVars(s);
                }
                else
                    s = modifyVars(appends);
                return s;
            }
            if(n.equals("memberIn"))    // HACK
                s = "member(X)";
            else if(n.equals("member"))
                s = addStateVar(s);
            else
            {
                s = removeStateVar(s);
                c = (Compound) Util.textToTerm(s);
                a = c.arity();
                String ag = c.arg(1).toString();
                if(n.equals("action") && (ag.equals("order") || ag.equals("permission")))
                {
                    String args = "";
                    for(int i=2;i<=a;i++)
                    {
                        if(args.equals(""))
                            args = c.arg(i).toString();
                        else
                            args = args + "," + c.arg(i).toString();
                    }
                    if(args.equals(""))
                        s = n;
                    else
                        s = n + "(" + args + ")";
                }
            }
        }
        if(appends == null || appends.equals(""))
            s = modifyVars(s);
        else
            s = modifyVars(s + "," + appends);
        return s;
    }
    
    public void runTests(int bavg, int davg, int bmax, int dmax)
    throws IOException
    {
        /*int numVars = 30;
        int averagePolicySize = 5;  // Includes 0
        int maxPolicySize = 10;
        int dbSize = 50;*/
        int numRules = 28;
        Random r = new Random();
        
        (new File(outputFile1)).delete();
        (new File(outputFile2)).delete();
        FileWriter fw1 = new FileWriter(outputFile1, true);
        FileWriter fw2 = new FileWriter(outputFile2, true);
        
        /* INITIALIZE pool of objects and resources we know about;
         * this is a collection of keywords that represent constant names, predicate names and arities.
         */
        objectPool oPool = new objectPool();
        String[] reqs = oPool.requestablePredNames();
        for(int i=0;i<reqs.length;i++)
            peng.addStatement("requestable(" + reqs[i] + ")");
        String[] globs = oPool.globalPredNames();
        for(int i=0;i<globs.length;i++)
            peng.addStatement("global(" + globs[i] + ")");
        
        /* Generate a set of ground predicates corresponding to objects, services, and any
         * information we have knowledge of
         */
        String[] groundPredicates = rf.randomPredicates(oPool.objectNames,bmax,true,false);
                //oPool.union(oPool.objectNames,oPool.queryNames),bmax,true);
        int numArgs = 0;
        for(int i=0;i<groundPredicates.length;i++)
        {
            Compound gpcomp = (Compound) Util.textToTerm(groundPredicates[i]);
            numArgs = numArgs + gpcomp.arity();
        }
        
        /* Generate a unique set of constants corresponding to the arguments of ground predicates
         */
        String[] names = rf.generateUniqueRandomConstantNames(numArgs,null);
        
        /* Assign these names to the ground predicates generated above.
         * These can be known to one or both of the negotiators, an assignment
         * we make randomly.
         */
        groundPredicates = assignArguments(groundPredicates,names);
        Hashtable<String,Integer> mapStatePredsSet = new Hashtable<String,Integer>();
        //System.out.println("\nGROUND FACTS:\n------");
        for(int i=0;i<groundPredicates.length;i++)
        {
            //System.out.println(groundPredicates[i]);
            int rand = r.nextInt(3);
            mapStatePredsSet.put(groundPredicates[i],rand+1);
        }
        
        /* Generate a set of query predicates
         */
        String[] queryPredicates = rf.randomPredicates(oPool.queryNames,bmax,true,false);
        int numQArgs = 0;
        for(int i=0;i<queryPredicates.length;i++)
        {
            Compound gpcomp = (Compound) Util.textToTerm(queryPredicates[i]);
            numQArgs = numQArgs + gpcomp.arity();
        }
        
        /* Generate a unique set of constants corresponding to the arguments of ground predicates
         */
        String[] qnames = rf.generateUniqueRandomConstantNames(numQArgs,names);
        
        /* Assign these names to the ground predicates generated above.
         * These can be known to one or both of the negotiators, an assignment
         * we make randomly.
         */
        queryPredicates = assignArguments(queryPredicates,qnames);
        //System.out.println("\nQUERY FACTS:\n------");
        for(int i=0;i<queryPredicates.length;i++)
        {
            //System.out.println(queryPredicates[i]);
            int rand = r.nextInt(2);
            mapStatePredsSet.put(queryPredicates[i],rand+1);
        }
        
        /* Generate predicates that establish relationships between ground predicates
         * Some of the predicates may be arithmetic operations like =,<,>, etc.
         * These can be known to one or both of the negotiators, an assignment
         * we make randomly.
         */
        String[] characteristicPredicates = rf.randomPredicates(oPool.characteristicNames,bmax,true,false);
        Hashtable characteristicConstants = oPool.chcMap();
        for(int i=0;i<oPool.characteristicNames.length;i++)
        {
            if(!characteristicConstants.containsKey(oPool.characteristicNames[i]))
            {
                //String[] cnames = rf.generateUniqueRandomConstantNames(bmax,names);
                String[] cnames = rf.generateUniqueRandomConstantNames(bmax,oPool.union(names,qnames));
                int cn = cnames.length;
                Vector v = new Vector(0,1);
                for(int j=0;j<cn;j++)
                    v.addElement(cnames[j]);
                characteristicConstants.put(oPool.characteristicNames[i],v);
            }
        }
        Vector chPredsAssoc = associateCharacteristic(characteristicPredicates,groundPredicates,characteristicConstants);
        characteristicPredicates = (String[]) chPredsAssoc.elementAt(0);
        Hashtable groundToCharacteristic = (Hashtable) chPredsAssoc.elementAt(1);
        //System.out.println("\nCHARACTERISTIC FACTS:\n------");
        for(int i=0;i<characteristicPredicates.length;i++)
        {
            //System.out.println(characteristicPredicates[i]);
            int rand = r.nextInt(3);
            mapStatePredsSet.put(characteristicPredicates[i],rand+1);
        }
        
        /* Generate predicates that indicate states, invariants, procedures, protocols
         * such as possession, actions, relationships, etc. These all refer to some attribute of
         * the entity (sphere) and are specific to that entity as compared to the predicates
         * generated above, which indicate properties of resources and services.
         */
        String[] statePredicates = rf.randomPredicates(oPool.stateNames,bmax,true,true);
        Hashtable stateConstants = oPool.stcMap();
        Vector stPredsAssoc = associateState(statePredicates,groundPredicates,stateConstants);
        statePredicates = (String[]) stPredsAssoc.elementAt(0);
        Hashtable stateToGround = (Hashtable) stPredsAssoc.elementAt(1);
        stateConstants = (Hashtable) stPredsAssoc.elementAt(2);
        
        /* Split the predicates generated so far into two sets of equal size,
         * one for each negotiator
         */
        int[] splitSet1 = rf.generateRandomSubset(statePredicates.length,statePredicates.length/2);
        int[] splitSet2 = new int[statePredicates.length - statePredicates.length/2];
        int count = 0;
        for(int i=0;i<statePredicates.length;i++)
        {
            boolean flag = false;
            for(int j=0;j<splitSet1.length;j++)
                if(i == splitSet1[j])
                {
                    flag = true;
                    break;
                }
            if(!flag)
                splitSet2[count++] = i;
        }
        //System.out.println("\nSTATE FACTS 1:\n------");
        String[] statePredicates1 = new String[splitSet1.length];
        for(int i=0;i<statePredicates1.length;i++)
        {
            statePredicates1[i] = statePredicates[splitSet1[i]];
            //System.out.println(statePredicates1[i]);
            mapStatePredsSet.put(statePredicates[splitSet1[i]],1);
            if(stateToGround.get(statePredicates[splitSet1[i]]) != null)
            {
                Vector sgrounds = (Vector) stateToGround.get(statePredicates[splitSet1[i]]);
                int sgi = sgrounds.size();
                for(int j=0;j<sgi;j++)
                {
                    if(mapStatePredsSet.get(sgrounds.elementAt(j).toString()) == null)
                        mapStatePredsSet.put(sgrounds.elementAt(j).toString(),1);
                    else if(mapStatePredsSet.get(sgrounds.elementAt(j).toString()) == 2)
                        mapStatePredsSet.put(sgrounds.elementAt(j).toString(),3);
                    if(groundToCharacteristic.containsKey(sgrounds.elementAt(j)))
                    {
                        Vector gchars = (Vector) groundToCharacteristic.get(sgrounds.elementAt(j));
                        int gcsize = gchars.size();
                        for(int k=0;k<gcsize;k++)
                        {
                            if(mapStatePredsSet.get(gchars.elementAt(k).toString()) == null)
                                mapStatePredsSet.put(gchars.elementAt(k).toString(),1);
                            else if(mapStatePredsSet.get(gchars.elementAt(k).toString()) == 2)
                                mapStatePredsSet.put(gchars.elementAt(k).toString(),3);
                        }
                    }
                }
            }
        }
        //System.out.println("\nSTATE FACTS 2:\n------");
        String[] statePredicates2 = new String[splitSet2.length];
        for(int i=0;i<statePredicates2.length;i++)
        {
            statePredicates2[i] = statePredicates[splitSet2[i]];
            //System.out.println(statePredicates2[i]);
            mapStatePredsSet.put(statePredicates[splitSet2[i]],2);
            if(stateToGround.get(statePredicates[splitSet2[i]]) != null)
            {
                Vector sgrounds = (Vector) stateToGround.get(statePredicates[splitSet2[i]]);
                int sgi = sgrounds.size();
                for(int j=0;j<sgi;j++)
                {
                    if(mapStatePredsSet.get(sgrounds.elementAt(j).toString()) == null)
                        mapStatePredsSet.put(sgrounds.elementAt(j).toString(),2);
                    else if(mapStatePredsSet.get(sgrounds.elementAt(j).toString()) == 1)
                        mapStatePredsSet.put(sgrounds.elementAt(j).toString(),3);
                    if(groundToCharacteristic.containsKey(sgrounds.elementAt(j)))
                    {
                        Vector gchars = (Vector) groundToCharacteristic.get(sgrounds.elementAt(j));
                        int gcsize = gchars.size();
                        for(int k=0;k<gcsize;k++)
                        {
                            if(mapStatePredsSet.get(gchars.elementAt(k).toString()) == null)
                                mapStatePredsSet.put(gchars.elementAt(k).toString(),2);
                            else if(mapStatePredsSet.get(gchars.elementAt(k).toString()) == 1)
                                mapStatePredsSet.put(gchars.elementAt(k).toString(),3);
                        }
                    }
                }
            }
        }
        Enumeration mspkeys =  mapStatePredsSet.keys();
        while(mspkeys.hasMoreElements())
        {
            Object mspkey = mspkeys.nextElement();
            int rand = mapStatePredsSet.get(mspkey);
            if(rand == 1)
                fw1.append(mspkey + ".\n");
            else if(rand == 2)
                fw2.append(mspkey + ".\n");
            else
            {
                fw1.append(mspkey + ".\n");
                fw2.append(mspkey + ".\n");
            }
        }
        
        /* Generate rules: */
        /* First, generate heads of clauses drawn from request names with just variables as arguments.
         */
        String[] clauseHeads = rf.randomPredicates(oPool.requestNames,numRules/oPool.requestNames.length,true,true);
        Hashtable reqMap = oPool.RequestToStateAndQueryMap();
        clauseHeads = assignClauseHeadArguments(clauseHeads,reqMap,stateConstants);
        /* Remember the argument variable names for use in the predicates in the body.
         * Generate predicates in the body using both the depth and the branching factor as parameters.
         * Number of such clauses should be limited by the maximum depth as well.
         */
        String[] clauses = new String[clauseHeads.length];
        String bodies[] = new String[clauseHeads.length];
        String[] statePredAssocs = new String[clauseHeads.length];
        // Initialize clause by adding the primary object reference and characteristics
        int[] mapPolicyToNegotiator = new int[clauseHeads.length];
        for(int i=0;i<clauseHeads.length;i++)
        {
            Compound cchead = (Compound) Util.textToTerm(clauseHeads[i]);
            String clauseHeadPred = cchead.name();
            Object oStatePreds = reqMap.get(clauseHeadPred);
            Vector statePreds = new Vector(0,1);
            if(oStatePreds != null)
                statePreds = (Vector) oStatePreds;
            int numStPreds = statePreds.size();
            String[] bodyClause = new String[0];
            statePredAssocs[i] = clauseHeads[i];
            mapPolicyToNegotiator[i] = 0;
            boolean marked = false;
            Hashtable groundToState = new Hashtable();
            Vector statePredsAssociated = new Vector(0,1);
            for(int j=0;j<numStPreds;j++)
            {
                Vector grounds = new Vector(0,1);
                Enumeration estg = stateToGround.keys();
                String stelem = statePreds.elementAt(j).toString();
                while(estg.hasMoreElements())
                {
                    String estgkey = estg.nextElement().toString();
                    if(!match(estgkey,clauseHeads[i]))
                        continue;
                    Compound cestgkey = (Compound) Util.textToTerm(estgkey);
                    if(stelem.equals(cestgkey.name()))
                    {
                        statePredsAssociated.addElement(estgkey);
                        if(!marked)
                        {
                            statePredAssocs[i] = estgkey;
                            mapPolicyToNegotiator[i] = mapStatePredsSet.get(statePredAssocs[i]);
                            marked = true;
                        }
                        Object ogrounds = stateToGround.get(estgkey);
                        if(ogrounds == null)
                            continue;
                        Vector vgr = (Vector) ogrounds;
                        int vgs = vgr.size();
                        for(int g=0;g<vgs;g++)
                            groundToState.put(vgr.elementAt(g).toString(),estgkey);
                        grounds.addAll(vgr);
                    }
                }
                int gs = grounds.size();
                String[] nextSet = new String[gs + bodyClause.length];
                for(int k=0;k<bodyClause.length;k++)
                    nextSet[k] = new String(bodyClause[k]);
                for(int k=0;k<gs;k++)
                    nextSet[k + bodyClause.length] = grounds.elementAt(k).toString();
                bodyClause = nextSet;
            }
            /*if(bodyClause.length == 0)
                bodyClause = rf.randomSelection(groundPredicates,1);
            else
                bodyClause = rf.randomSelection(bodyClause,1);
            if(bodyClause.length > 0)
                bodyClause = rf.randomSelection(bodyClause,1);
            if(groundToState.containsKey(bodyClause[0]))
            {
                statePredAssocs[i] = groundToState.get(bodyClause[0]).toString();
                mapPolicyToNegotiator[i] = mapStatePredsSet.get(statePredAssocs[i]);
            }
            else    // This policy (clause) is going to fail as there are no matching state predicates
                statePredAssocs[i] = requestToState(statePredAssocs[i]);*/
            // Revised code below
            if(statePredsAssociated.size() == 0)
            {
                statePredAssocs[i] = requestToState(statePredAssocs[i]);
                bodyClause = new String[0];
            }
            else
            {
                int selectedStatePred = r.nextInt(statePredsAssociated.size());
                statePredAssocs[i] = statePredsAssociated.get(selectedStatePred).toString();
                mapPolicyToNegotiator[i] = mapStatePredsSet.get(statePredAssocs[i]);
                Vector vspa = (Vector) stateToGround.get(statePredAssocs[i]);
                if(vspa.size() == 0)
                    bodyClause = new String[0];
                else
                {
                    bodyClause = new String[1];
                    bodyClause[0] = vspa.elementAt(0).toString();
                }
            }
            // Done revising code
            
            Vector bassoc = obfuscateAndAssociateCharacteristics(bodyClause,groundToCharacteristic,statePredAssocs[i]);
            bodyClause = (String[]) bassoc.elementAt(0);
            statePredAssocs[i] = bassoc.elementAt(1).toString();
            if(clauseHeadPred.equals("accessInfo"))
            {
                bodyClause = rf.randomSelection(queryPredicates,1);
                bodyClause = obfuscate(bodyClause);
                for(int mb=0;mb<bodyClause.length;mb++)
                    bodyClause[mb] = modifyVars(bodyClause[mb]);
                Vector bodyPreds = peng.getTokens(Util.textToTerm(bodyClause[0]));
                int bpsize = bodyPreds.size();
                if(bpsize > 0)
                {
                    String varname = cchead.arg(2).toString();
                    int total = clauseHeads.length + bpsize -1;
                    String[] nclauseHeads = new String[total];
                    String[] nclauses = new String[total];
                    String[] nbodies = new String[total];
                    String[] nstatePredAssocs = new String[total];
                    int[] nmapPolicyToNegotiator = new int[total];
                    clauses[i] = clauseHeads[i] + " :- ";
                    if(bpsize > 0)
                    {
                        String bps = bodyPreds.elementAt(0).toString();
                        bodies[i] = varname + "=(" + modifyVars(bps) + ")";
                        clauses[i] = clauses[i] + bodies[i];
                        if(mapStatePredsSet.containsKey(bps))
                            mapPolicyToNegotiator[i] = mapStatePredsSet.get(bps);
                    }
                    for(int j=1;j<bpsize;j++)
                    {
                        nbodies[j-1] = varname + "=(" + modifyVars(bodyPreds.elementAt(j).toString()) + ")";
                        nclauses[j-1] = clauseHeads[i] + " :- " + nbodies[j-1];
                        nmapPolicyToNegotiator[j-1] = mapPolicyToNegotiator[i];
                    }
                    for(int j=bpsize-1;j<total;j++)
                    {
                        if(clauseHeads[j-bpsize+1] == null)
                            nclauseHeads[j] = null;
                        else
                            nclauseHeads[j] = new String(clauseHeads[j-bpsize+1]);
                        if(clauses[j-bpsize+1] == null)
                            nclauses[j] = null;
                        else
                            nclauses[j] = new String(clauses[j-bpsize+1]);
                        if(bodies[j-bpsize+1] == null)
                            nbodies[j] = null;
                        else
                            nbodies[j] = new String(bodies[j-bpsize+1]);
                        if(statePredAssocs[j-bpsize+1] == null)
                            nstatePredAssocs[j] = null;
                        else
                            nstatePredAssocs[j] = new String(statePredAssocs[j-bpsize+1]);
                        nmapPolicyToNegotiator[j] = mapPolicyToNegotiator[j-bpsize+1];
                    }
                    for(int j=0;j<bpsize-1;j++)
                    {
                        nclauseHeads[j] = new String(clauseHeads[i]);
                        nstatePredAssocs[j] = new String(statePredAssocs[i]);
                    }
                    clauseHeads = nclauseHeads;
                    clauses = nclauses;
                    bodies = nbodies;
                    statePredAssocs = nstatePredAssocs;
                    mapPolicyToNegotiator = nmapPolicyToNegotiator;
                    i = i + bpsize -1;
                    continue;
                }
            }
            clauses[i] = clauseHeads[i] + " :- ";
            /* 'bodyClause.length' will always be 1, since we only select one ground predicate above
             * that corresponds to a particular state predicate. More predicates are neither needed
             * nor are appropriate.
             * REVIEW this later!
             */
            for(int j=0;j<bodyClause.length;j++)
            {
                if(j == 0)
                {
                    clauses[i] = clauses[i] + bodyClause[j];
                    bodies[i] = bodyClause[j];
                }
                else
                {
                    clauses[i] = clauses[i] + "," + bodyClause[j];
                    bodies[i] = bodies[i] + "," + bodyClause[j];
                }
            }
            if(bodyClause.length == 0)
                clauses[i] = clauses[i] + "true";
        }
        // Get the list of possible goals based on the state of each negotiator
        //Vector goals = storePossibleGoals(groundPredicates,stateToGround,groundToCharacteristic,
        Vector goals = storePossibleGoals(queryPredicates,stateToGround,groundToCharacteristic,
                mapStatePredsSet,clauseHeads,mapPolicyToNegotiator);
        Vector goals1 = (Vector) goals.elementAt(0);
        Vector goals2 = (Vector) goals.elementAt(1);
        goals1 = new Vector(0,1);
        goals2 = new Vector(0,1);

        NegotiationMessage nm;
        String goal;
        Vector gtoks;
        String req;
        if(!goals1.isEmpty())
        {
            clauseHeads = expandArray(clauseHeads,1);
            clauses = expandArray(clauses,1);
            bodies = expandArray(bodies,1);
            statePredAssocs = expandArray(statePredAssocs,1);
            mapPolicyToNegotiator = expandArray(mapPolicyToNegotiator,1);
            nm = new NegotiationMessage("X", negotiator1, NegotiationMessageType.REQUEST);
            int selectedGoal2To1 = r.nextInt(goals1.size());
            goal = goals1.elementAt(selectedGoal2To1).toString();
            Compound cgoal = (Compound) Util.textToTerm(goal);
            gtoks = peng.getTokens(Util.textToTerm(goal));
            String body = "";
            if(cgoal.name().equals("accessInfo"))
            {
                String garg = cgoal.arg(2).toString();
                String newvarname = newVarName("VAR");
                body = newvarname + "=(" + modifyVars(garg) + ")";
                goal = "accessInfo(X," + newvarname + ")";
            }
            else
            {
                for(int j=1;j<gtoks.size();j++)
                    if(j == 1)
                        body = gtoks.elementAt(1).toString();
                    else
                        body = body + "," + gtoks.elementAt(j).toString();
            }
            String ogoal = new String(goal);
            goal = stateToRequest(gtoks.elementAt(0).toString(),body);
            gtoks = peng.getTokens(Util.textToTerm(goal));
            goal = removeStateVar(gtoks.elementAt(0).toString());
            if(cgoal.name().equals("accessInfo"))
            {
                clauseHeads[clauseHeads.length-1] = ogoal;
                statePredAssocs[clauseHeads.length-1] = ogoal;
                bodies[clauseHeads.length-1] = body;
                clauses[clauseHeads.length-1] = clauseHeads[clauseHeads.length-1];
                clauses[clauseHeads.length-1] = clauses[clauseHeads.length-1] + " :- " + body;
            }
            else
            {
                statePredAssocs[clauseHeads.length-1] = goal;
                nm.addEntry(goal,0);
                nm.setOption("r",0);
                bodies[clauseHeads.length-1] = "";
                for(int j=1;j<gtoks.size();j++)
                {
                    String gelem = gtoks.elementAt(j).toString();
                    nm.attachExtra(0,gelem);
                    if(j == 1)
                        bodies[clauseHeads.length-1] = gelem;
                    else
                        bodies[clauseHeads.length-1] = bodies[clauseHeads.length-1] + "," + gelem;
                }
                req = cont.generateLocalQuery(nm,0);
                clauseHeads[clauseHeads.length-1] = extractQuery(req);
                clauses[clauseHeads.length-1] = clauseHeads[clauseHeads.length-1];
                if(bodies[clauseHeads.length-1].equals(""))
                    clauses[clauseHeads.length-1] = clauses[clauseHeads.length-1] + " :- true";
                else
                    clauses[clauseHeads.length-1] = clauses[clauseHeads.length-1] + " :- " + bodies[clauseHeads.length-1];
                mapPolicyToNegotiator[clauseHeads.length-1] = 1;
                nm.flush();
            }
        }
        if(!goals2.isEmpty())
        {
            clauseHeads = expandArray(clauseHeads,1);
            clauses = expandArray(clauses,1);
            bodies = expandArray(bodies,1);
            statePredAssocs = expandArray(statePredAssocs,1);
            mapPolicyToNegotiator = expandArray(mapPolicyToNegotiator,1);
            nm = new NegotiationMessage("X", negotiator2, NegotiationMessageType.REQUEST);
            int selectedGoal1To2 = r.nextInt(goals2.size());
            goal = goals2.elementAt(selectedGoal1To2).toString();
            Compound cgoal = (Compound) Util.textToTerm(goal);
            gtoks = peng.getTokens(Util.textToTerm(goal));
            String body = "";
            if(cgoal.name().equals("accessInfo"))
            {
                String garg = cgoal.arg(2).toString();
                String newvarname = newVarName("VAR");
                body = newvarname + "=(" + modifyVars(garg) + ")";
                goal = "accessInfo(X," + newvarname + ")";
            }
            else
            {
                for(int j=1;j<gtoks.size();j++)
                    if(j == 1)
                        body = gtoks.elementAt(1).toString();
                    else
                        body = body + "," + gtoks.elementAt(j).toString();
            }
            String ogoal = new String(goal);
            goal = stateToRequest(gtoks.elementAt(0).toString(),body);
            gtoks = peng.getTokens(Util.textToTerm(goal));
            goal = removeStateVar(gtoks.elementAt(0).toString());
            if(cgoal.name().equals("accessInfo"))
            {
                clauseHeads[clauseHeads.length-1] = ogoal;
                statePredAssocs[clauseHeads.length-1] = ogoal;
                bodies[clauseHeads.length-1] = body;
                clauses[clauseHeads.length-1] = clauseHeads[clauseHeads.length-1];
                clauses[clauseHeads.length-1] = clauses[clauseHeads.length-1] + " :- " + body;
            }
            else
            {
                statePredAssocs[clauseHeads.length-1] = goal;
                nm.addEntry(goal,0);
                nm.setOption("r",0);
                bodies[clauseHeads.length-1] = "";
                for(int j=1;j<gtoks.size();j++)
                {
                    String gelem = gtoks.elementAt(j).toString();
                    nm.attachExtra(0,gelem);
                    if(j == 1)
                        bodies[clauseHeads.length-1] = gelem;
                    else
                        bodies[clauseHeads.length-1] = bodies[clauseHeads.length-1] + "," + gelem;
                }
                req = cont.generateLocalQuery(nm,0);
                clauseHeads[clauseHeads.length-1] = extractQuery(req);
                clauses[clauseHeads.length-1] = clauseHeads[clauseHeads.length-1];
                if(bodies[clauseHeads.length-1].equals(""))
                    clauses[clauseHeads.length-1] = clauses[clauseHeads.length-1] + " :- true";
                else
                    clauses[clauseHeads.length-1] = clauses[clauseHeads.length-1] + " :- " + bodies[clauseHeads.length-1];
                mapPolicyToNegotiator[clauseHeads.length-1] = 2;
                nm.flush();
            }
        }
        
        /* Expand clause by adding further clause heads, and associated objects and
         * characteristics, so that the depth criteria is maintained
         */
        r = new Random(System.currentTimeMillis());     // Re-initialize the random number generator
        int[] currDepthCount = new int[clauseHeads.length];
        Random rc = new Random(System.currentTimeMillis());
        boolean initialized = false;
        //System.out.println("\nBASIC CLAUSES\n--------------");
        for(int j=0;j<clauseHeads.length;j++)
        {
            //System.out.println("Clause " + j + ": " + clauses[j]);
            if(mapPolicyToNegotiator[j] == 0 || mapPolicyToNegotiator[j] == 3)
            {   // FIX: This shouldn't be done randomly
                if(rc.nextBoolean())
                    mapPolicyToNegotiator[j] = 1;
                else
                    mapPolicyToNegotiator[j] = 2;
            }
            
            /* Designate  some policies to have derivation tree depth = 0.
             * Probability(add) = (1/dmax); i.e., if maximum depth is given as 5, we will have 
             * 1/5th of the policies on average with depth 0. Idea is to have a uniform number
             * of policies of each unique depth value.
             */
            boolean add = r.nextInt(dmax) == 0;
            if(add)
            {
                currDepthCount[j] = 0;
                initialized = true;
            }
            else
                currDepthCount[j] = -1;
        }
        if(!initialized)    // Just select one clause at random to have depth = 0
            currDepthCount[r.nextInt(clauseHeads.length)] = 0;

        // Simplify 'accessInfo' clauses by reducing them to single predicates
        for(int j=0;j<clauseHeads.length;j++)
        {
            Compound clc = (Compound) Util.textToTerm(clauses[j]);
            if(clc.name().equals(":-"))
            {
                Compound clhead = (Compound) Util.textToTerm(clc.arg(1).toString());
                if(clhead.name().equals("accessInfo"))
                {
                    Compound firstarg = (Compound) Util.textToTerm(clc.arg(2).toString());
                    if(firstarg.name().equals("="))
                    {
                        String info = firstarg.arg(2).toString();
                        clauses[j] = clhead.name() + "(" + clhead.arg(1) + ",(" + info + ")) :- true";
                        clauseHeads[j] = clhead.name() + "(" + clhead.arg(1) + ",(" + info + "))";
                    }
                }
            }
        }

        /* Initialize list of descendants for each clause by adding self to the list.
         * We need this to prevent cycles.
         */
        Vector descendantHeads = new Vector(clauseHeads.length,0);
        for(int i=0;i<clauseHeads.length;i++)
        {
            Vector mydescendants = new Vector(0,1);
            mydescendants.addElement(clauseHeads[i]);
            descendantHeads.addElement(mydescendants);
        }
        
        /* Instead of randomly selecting clauses as possible extensions to a clause under consideration,
         * following which we test whether or not it is a valid choice, we initialize a list with all
         * valid candidate children. This prevents potentially infinite loops in the clause generation code below.
         */
        int[][] candidateChildren = new int[clauseHeads.length][];
        Hashtable classes = new Hashtable();
        for(int i=0;i<clauseHeads.length;i++)
        {
            Vector clauseChildren = new Vector(0,1);
            Enumeration cen = classes.keys();
            Object cvec = classes.get(clauseHeads[i]);
            String cvkey = clauseHeads[i];
            while(cen.hasMoreElements())
            {
                String cenkey = cen.nextElement().toString();
                if(peng.identicalTerms(cenkey,clauseHeads[i],null) != null)
                {
                    cvkey = cenkey;
                    cvec = classes.get(cenkey);
                    break;
                }
            }
            Vector vec = new Vector(0,1);
            if(cvec != null)
                vec = (Vector) cvec;
            vec.addElement(i);
            //classes.put(clauseHeads[i],vec);
            classes.put(cvkey,vec);
            if(currDepthCount[i] != 0)
            {
                for(int j=0;j<clauseHeads.length;j++)
                {
                    if(i == j)
                        continue;
                    if(currDepthCount[j] < 0)
                        continue;
                    if(peng.identicalTerms(clauseHeads[i],clauseHeads[j],null) == null)
                        clauseChildren.addElement(j);
                }
            }
            int countChildren = clauseChildren.size();
            candidateChildren[i] = new int[countChildren];
            for(int j=0;j<countChildren;j++)
                candidateChildren[i][j] = (Integer) clauseChildren.elementAt(j);
        }
        //System.out.println("\nCLASSES:\n---------\n" + classes);
        Vector[] additionsToClause = new Vector[clauseHeads.length];
        int cmax = 0;
        Vector<Integer> goalIndices = new Vector<Integer>(0,1);
        if(goals1.size() > 0)
        {
            // Set candidateChildren, currDepthCount, and descendants
            Hashtable ch = (Hashtable) classes.clone();
            int max = (dmax-1) > (classes.size()-1) ? (dmax-1):(classes.size()-1);
            int selectedProofTreeDepth2To1 = r.nextInt(max);
            if(selectedProofTreeDepth2To1 == 0)
                selectedProofTreeDepth2To1 = 1;
            int start = 0;
            if(goals2.isEmpty())
            {
                start = clauseHeads.length-1;
                String cvkey = clauseHeads[clauseHeads.length-1];
                Enumeration cen = classes.keys();
                while(cen.hasMoreElements())
                {
                    String cenkey = cen.nextElement().toString();
                    if(peng.identicalTerms(cenkey,clauseHeads[clauseHeads.length-1],null) != null)
                    {
                        cvkey = cenkey;
                        break;
                    }
                }
                ch.remove(cvkey);
            }
            else
            {
                start = clauseHeads.length-2;
                String cvkey = clauseHeads[clauseHeads.length-2];
                Enumeration cen = classes.keys();
                while(cen.hasMoreElements())
                {
                    String cenkey = cen.nextElement().toString();
                    if(peng.identicalTerms(cenkey,clauseHeads[clauseHeads.length-2],null) != null)
                    {
                        cvkey = cenkey;
                        break;
                    }
                }
                ch.remove(cvkey);
            }
            int[] treeClauses = rf.generateRandomSubset(ch.size(),selectedProofTreeDepth2To1);
            if(treeClauses.length > 0)
            {
                Enumeration tce = ch.keys();
                Vector vtc = new Vector(0,1);
                while(tce.hasMoreElements())
                {
                    Vector v = (Vector) ch.get(tce.nextElement());
                    vtc.addElement(v.elementAt(0));
                }
                currDepthCount[(Integer) vtc.elementAt(treeClauses[0])] = 0;
                System.out.println("GOAL1: " + clauseHeads[start] + " : " + treeClauses[0] + "\n" + ch + "\n" + vtc);
                for(int i=1;i<=treeClauses.length;i++)
                {
                    int source,dest;
                    if(i == treeClauses.length)
                        source = start;
                    else
                        source = (Integer) vtc.elementAt(treeClauses[i]);
                    dest = (Integer) vtc.elementAt(treeClauses[i-1]);
                    if(!goalIndices.contains(source))
                        goalIndices.addElement(source);
                    if(!goalIndices.contains(dest))
                        goalIndices.addElement(dest);
                    // Add source->dest link
                    Vector descendants = (Vector) descendantHeads.elementAt(dest);
                    String reqPredAssoc;
                    int side = mapPolicyToNegotiator[dest];
                    //if(mapPolicyToNegotiator[source] == side)
                    if(mapPolicyToNegotiator[source] != side)
                        reqPredAssoc = stateToRequest(statePredAssocs[dest],bodies[dest]);
                    else
                        reqPredAssoc = stateToClauseArgument(statePredAssocs[dest],bodies[dest]);
                    if(additionsToClause[source] == null)
                        additionsToClause[source] = new Vector(0,1);
                    additionsToClause[source].addElement(reqPredAssoc);
                    System.out.println(source + "->" + dest + " : " + reqPredAssoc);
                    Vector mydescendants = (Vector) descendantHeads.elementAt(source);
                    mydescendants.addElement(clauseHeads[dest]);
                    mydescendants.addAll(descendants);
                    descendantHeads.set(source,mydescendants);
                    if(currDepthCount[dest] >= currDepthCount[source])
                        currDepthCount[source] = currDepthCount[dest] + 1;
                    if(currDepthCount[source] > cmax)
                        cmax = currDepthCount[source];
                    // Update candidateChildren
                    for(int k=0;k<i;k++)
                    {
                        int cind = (Integer) vtc.elementAt(treeClauses[k]);
                        candidateChildren[cind] = removeArrayElement(candidateChildren[cind],source);
                        int childIndex = occurs(candidateChildren[source],cind);
                        if(childIndex >= 0)
                        {
                            int kside = mapPolicyToNegotiator[cind];
                            String krpa = "";
                            //if(mapPolicyToNegotiator[source] == kside)
                            if(mapPolicyToNegotiator[source] != kside)
                                krpa = stateToRequest(statePredAssocs[cind],bodies[cind]);
                            else
                                krpa = stateToClauseArgument(statePredAssocs[cind],bodies[cind]);
                            if(dom(additionsToClause[source],krpa))
                                candidateChildren[source] = removeArrayElement(candidateChildren[source],childIndex);
                        }
                    }
                }
            }
            else if(currDepthCount[start] < 0)
                currDepthCount[start] = 0;
        }
        if(goals2.size() > 0)
        {
            Hashtable ch = (Hashtable) classes.clone();
            int max = (dmax-1) > (classes.size()-1) ? (dmax-1):(classes.size()-1);
            int selectedProofTreeDepth1To2 = r.nextInt(max);
            // Exclude any clause that might lead to higher depth
            if(dmax-selectedProofTreeDepth1To2 < cmax)
            {
                for(int i=0;i<clauseHeads.length;i++)
                {
                    if(currDepthCount[i] > dmax-selectedProofTreeDepth1To2)
                    {   // Exclude 'i' from ch
                        Enumeration ech = ch.keys();
                        while(ech.hasMoreElements())
                        {
                            Object echkey = ech.nextElement();
                            Vector v = (Vector) ch.get(echkey);
                            v.remove((Integer)i);
                            if(!v.isEmpty())
                                ch.put(echkey,v);
                            else
                                ch.remove(echkey);
                        }
                    }
                }
            }
            int start = clauseHeads.length-1;
            String cvkey = clauseHeads[clauseHeads.length-1];
            Enumeration cen = classes.keys();
            while(cen.hasMoreElements())
            {
                String cenkey = cen.nextElement().toString();
                if(peng.identicalTerms(cenkey,clauseHeads[clauseHeads.length-1],null) != null)
                {
                    cvkey = cenkey;
                    break;
                }
            }
            ch.remove(cvkey);
            int[] treeClauses = rf.generateRandomSubset(ch.size(),selectedProofTreeDepth1To2);
            if(treeClauses.length > 0)
            {
                Enumeration tce = ch.keys();
                Vector vtc = new Vector(0,1);
                while(tce.hasMoreElements())
                {
                    Vector v = (Vector) ch.get(tce.nextElement());
                    vtc.addElement(v.elementAt(0));
                }
                System.out.println("GOAL2: " + clauseHeads[start] + " : " + treeClauses[0] + "\n" + ch + "\n" + vtc);
                currDepthCount[(Integer) vtc.elementAt(treeClauses[0])] = 0;
                for(int i=1;i<=treeClauses.length;i++)
                {
                    int source,dest;
                    if(i == treeClauses.length)
                        source = start;
                    else
                        source = (Integer) vtc.elementAt(treeClauses[i]);
                    dest = (Integer) vtc.elementAt(treeClauses[i-1]);
                    if(!goalIndices.contains(source))
                        goalIndices.addElement(source);
                    if(!goalIndices.contains(dest))
                        goalIndices.addElement(dest);
                    // Add source->dest link
                    Vector descendants = (Vector) descendantHeads.elementAt(dest);
                    String reqPredAssoc;
                    int side = mapPolicyToNegotiator[dest];
                    //if(mapPolicyToNegotiator[source] == side)
                    if(mapPolicyToNegotiator[source] != side)
                        reqPredAssoc = stateToRequest(statePredAssocs[dest],bodies[dest]);
                    else
                        reqPredAssoc = stateToClauseArgument(statePredAssocs[dest],bodies[dest]);
                    if(additionsToClause[source] == null)
                        additionsToClause[source] = new Vector(0,1);
                    additionsToClause[source].addElement(reqPredAssoc);
                    System.out.println(source + "->" + dest + " : " + reqPredAssoc);
                    Vector mydescendants = (Vector) descendantHeads.elementAt(source);
                    mydescendants.addElement(clauseHeads[dest]);
                    mydescendants.addAll(descendants);
                    descendantHeads.set(source,mydescendants);
                    if(currDepthCount[dest] >= currDepthCount[source])
                        currDepthCount[source] = currDepthCount[dest] + 1;
                    // Update candidateChildren
                    for(int k=0;k<i;k++)
                    {
                        int cind = (Integer) vtc.elementAt(treeClauses[k]);
                        candidateChildren[cind] = removeArrayElement(candidateChildren[cind],source);
                        int childIndex = occurs(candidateChildren[source],cind);
                        if(childIndex >= 0)
                        {
                            int kside = mapPolicyToNegotiator[cind];
                            String krpa = "";
                            //if(mapPolicyToNegotiator[source] == side)
                            if(mapPolicyToNegotiator[source] != kside)
                                krpa = stateToRequest(statePredAssocs[cind],bodies[cind]);
                            else
                                krpa = stateToClauseArgument(statePredAssocs[cind],bodies[cind]);
                            if(dom(additionsToClause[source],krpa))
                                candidateChildren[source] = removeArrayElement(candidateChildren[source],childIndex);
                        }
                    }
                }
            }
            else if(currDepthCount[start] < 0)
                currDepthCount[start] = 0;
        }

        for(int i=0;i<clauseHeads.length;i++)
        {
            if(currDepthCount[i] > cmax)
                cmax = currDepthCount[i];
        }
        //System.out.println("CURR MAX: " + cmax);
        
        Vector additionalClauses = new Vector(0,1);
        for(int i=0;i<bmax;i++)
        {
            for(int j=0;j<clauseHeads.length;j++)
            {
                boolean add;
                add = r.nextBoolean();
                //System.out.println("Branch " + i + ", Clause " + j + ": " + add);
                if(!add)
                    continue;
                if(goalIndices.contains(j))
                    continue;
                if(currDepthCount[j] != 0 && candidateChildren[j].length > 0)
                {
                    int selectedClause = candidateChildren[j][r.nextInt(candidateChildren[j].length)];
                    Vector descendants = (Vector) descendantHeads.elementAt(selectedClause);
                    String reqPredAssoc;
                    int side = mapPolicyToNegotiator[selectedClause];
                    //System.out.println("\tSELECTED PRED: " + selectedClause);
                    if(mapPolicyToNegotiator[j] != side)
                        reqPredAssoc = stateToRequest(statePredAssocs[selectedClause],bodies[selectedClause]);
                    else
                    {
                        reqPredAssoc = stateToClauseArgument(statePredAssocs[selectedClause],bodies[selectedClause]);
                        String oreqPredAssoc = stateToRequest(statePredAssocs[selectedClause],bodies[selectedClause]);
                        Vector additionalAlternatives = new Vector(2,0);
                        additionalAlternatives.addElement(clauseHeads[j]);
                        additionalAlternatives.addElement(clauses[j]);
                        if(currDepthCount[selectedClause] >= currDepthCount[j])
                            additionalAlternatives.addElement(currDepthCount[selectedClause]+1);
                        else
                            additionalAlternatives.addElement(currDepthCount[j]);
                        additionalAlternatives.addElement(mapPolicyToNegotiator[j]);
                        additionalAlternatives.addElement(oreqPredAssoc);
                        additionalClauses.addElement(additionalAlternatives);
                    }
                    if(additionsToClause[j] == null)
                        additionsToClause[j] = new Vector(0,1);
                    additionsToClause[j].addElement(reqPredAssoc);
                    // Add newly acquired descendants to my descendants list
                    //System.out.println("\tFORMATTED and ADDED PRED: " + reqPredAssoc);
                    Vector mydescendants = (Vector) descendantHeads.elementAt(j);
                    if(!mydescendants.contains(clauseHeads[selectedClause]))
                        mydescendants.addElement(clauseHeads[selectedClause]);
                    //mydescendants.addAll(descendants);
                    mydescendants = addWithoutDuplicates(mydescendants,descendants);
                    descendantHeads.set(j,mydescendants);
                    descendantHeads = updateDescendants(descendantHeads,clauseHeads[j],j);
                    boolean updateDepth = false;
                    if(currDepthCount[j] < 0)
                        updateDepth = true;
                    // Set maximum depth from me to a leaf
                    if(currDepthCount[selectedClause] >= currDepthCount[j])
                        currDepthCount[j] = currDepthCount[selectedClause] + 1;
                    //System.out.println("\tUPDATED DEPTH and DESCENDANTS");
                    // Update candidateChildren for each clauseHead
                    for(int k=0;k<clauseHeads.length;k++)
                    {
                        //System.out.println("\tPROCESSING OTHER CLAUSE: " + k);
                        if(k == j)
                            continue;
                        boolean ancestor = similarChild(mydescendants,clauseHeads[k]);
                        boolean similar = peng.identicalTerms(clauseHeads[j],clauseHeads[k],null) != null;
                        if(updateDepth && !similar && !ancestor)
                        {   // Add j to k's children
                            Vector newChildSet = new Vector(0,1);
                            for(int l=0;l<candidateChildren[k].length;l++)
                                newChildSet.addElement(candidateChildren[k][l]);
                            if(!newChildSet.contains(j))
                                newChildSet.addElement(j);
                            int ncsize = newChildSet.size();
                            candidateChildren[k] = new int[ncsize];
                            for(int l=0;l<ncsize;l++)
                                candidateChildren[k][l] = (Integer) newChildSet.elementAt(l);
                        }
                        //System.out.println("\t" + k + ": ADDED children");
                        //if(k == selectedClause || (currDepthCount[k] >= 0 && currDepthCount[j] >= currDepthCount[k]))
                        if(k == selectedClause || currDepthCount[j] >= dmax || ancestor)
                        {   // Remove j from k's children; 'depth(j) >= dmax' is implied here 
                            Vector newChildSet = new Vector(0,1);
                            for(int l=0;l<candidateChildren[k].length;l++)
                            {
                                if(candidateChildren[k][l] != j)
                                    newChildSet.addElement(candidateChildren[k][l]);
                            }
                            int ncsize = newChildSet.size();
                            candidateChildren[k] = new int[ncsize];
                            for(int l=0;l<ncsize;l++)
                                candidateChildren[k][l] = (Integer) newChildSet.elementAt(l);
                        }
                        //System.out.println("\t" + k + ": REMOVED children");
                        Vector kdesc = (Vector) descendantHeads.elementAt(k);
                        ancestor = similarChild(kdesc,clauseHeads[j]);
                        //if(currDepthCount[k] >= 0 && currDepthCount[j] > currDepthCount[k] && !similar && !ancestor)
                        if(currDepthCount[k] >= 0 && !similar && !ancestor)
                        {   // Add k to j's children
                            Vector newChildSet = new Vector(0,1);
                            for(int l=0;l<candidateChildren[j].length;l++)
                                newChildSet.addElement(candidateChildren[j][l]);
                            if(!newChildSet.contains(k))
                                newChildSet.addElement(k);
                            int ncsize = newChildSet.size();
                            candidateChildren[j] = new int[ncsize];
                            for(int l=0;l<ncsize;l++)
                                candidateChildren[j][l] = (Integer) newChildSet.elementAt(l);
                        }
                        //System.out.println("\t" + k + ": ADDED MORE children");
                        // Remove 'k's from j's children if dominating
                        int childIndex = occurs(candidateChildren[j],k);
                        if(childIndex >= 0)
                        {
                            int kside = mapPolicyToNegotiator[k];
                            String krpa = "";
                            //if(mapPolicyToNegotiator[j] == kside)
                            if(mapPolicyToNegotiator[j] != kside)
                                krpa = stateToRequest(statePredAssocs[k],bodies[k]);
                            else
                                krpa = stateToClauseArgument(statePredAssocs[k],bodies[k]);
                            if(dom(additionsToClause[j],krpa))
                            {
                                Vector newChildSet = new Vector(0,1);
                                for(int l=0;l<candidateChildren[j].length;l++)
                                {
                                    if(l != childIndex)
                                        newChildSet.addElement(candidateChildren[j][l]);
                                }
                                int ncsize = newChildSet.size();
                                candidateChildren[j] = new int[ncsize];
                                for(int l=0;l<ncsize;l++)
                                    candidateChildren[j][l] = (Integer) newChildSet.elementAt(l);
                            }
                        }
                        //System.out.println("\t" + k + ": REMOVED dominating children");
                        for(int m=0;m<clauseHeads.length;m++)
                        {
                            if(m == k)
                                continue;
                            Vector mdesc = (Vector) descendantHeads.elementAt(m);
                            if(similarChild(mdesc,clauseHeads[k]))
                            {   // Remove 'm' from being a candidate child of 'k'
                                Vector newChildSet = new Vector(0,1);
                                for(int l=0;l<candidateChildren[k].length;l++)
                                {
                                    if(candidateChildren[k][l] != m)
                                        newChildSet.addElement(candidateChildren[k][l]);
                                }
                                int ncsize = newChildSet.size();
                                candidateChildren[k] = new int[ncsize];
                                for(int l=0;l<ncsize;l++)
                                    candidateChildren[k][l] = (Integer) newChildSet.elementAt(l);
                            }
                            //System.out.println("\t" + k + ":" + m + ": CHECKED descendants = " + mdesc.size());
                        }
                    }
                }
            }
        }
        
        // Create additional clauses that should hopefully provide more alternatives during negotiation
        int additions = additionalClauses.size();
        int len = clauseHeads.length;
        clauses = expandArray(clauses,additions);
        clauseHeads = expandArray(clauseHeads,additions);
        currDepthCount = expandArray(currDepthCount,additions);
        mapPolicyToNegotiator = expandArray(mapPolicyToNegotiator,additions);
        additionsToClause = expandArray(additionsToClause,additions);
        for(int i=0;i<additions;i++)
        {
            Vector vadd = (Vector) additionalClauses.elementAt(i);
            clauseHeads[i+len] = vadd.elementAt(0).toString();
            clauses[i+len] = vadd.elementAt(1).toString();
            currDepthCount[i+len] = (Integer) vadd.elementAt(2);
            mapPolicyToNegotiator[i+len] = (Integer) vadd.elementAt(3);
            additionsToClause[i+len] = new Vector(1,0);
            additionsToClause[i+len].addElement(vadd.elementAt(4));
        }
        
        for(int i=0;i<clauseHeads.length;i++)
        {
            if(additionsToClause[i] == null)
                additionsToClause[i] = new Vector(0,1);
            Vector args = additionsToClause[i];
            int as = args.size();
            if(as > 0)
            {
                if(clauses[i].endsWith("true"))
                {
                    int tlen = clauses[i].length() - 4;
                    clauses[i] = clauses[i].substring(0,tlen);
                }
                else
                    clauses[i] = clauses[i] + ",";
            }
            boolean addedMember = false;    //HACK
            boolean addedMemberIn = false;  //HACK
            for(int j=0;j<as;j++)
            {
                if(args.elementAt(j).toString().startsWith("member("))
                {
                    if(addedMember)
                        continue;
                    addedMember = true;
                }
                else if(args.elementAt(j).toString().startsWith("memberIn("))
                {
                    if(addedMemberIn)
                        continue;
                    addedMemberIn = true;
                }
                if(j == 0)
                    clauses[i] = clauses[i] + args.elementAt(j).toString();
                else
                    clauses[i] = clauses[i] + "," + args.elementAt(j).toString();
            }
            //System.out.println("#DESCENDANTS of clause " + i + " = " + ((Vector) descendantHeads.elementAt(i)).size());
        }
        // REMOVE duplicate policies. DON'T need to remove dominating ones though.
        int maxRuleDepth = 0;
        //System.out.println("\nRULES:\n------");
        for(int i=clauseHeads.length-1;i>=0;i--)
        {
            /*Compound cpol = (Compound) Util.textToTerm(clauses[i]);
            if(cpol.name().equals(":-"))
            {
                String chead = cpol.arg(1).toString();
                clauses[i] = chead;
                if(!cpol.arg(2).toString().equals("true"))
                {
                    Vector bodyTokens = peng.getTokens(cpol.arg(2));
                    bodyTokens = peng.removeDuplicates(bodyTokens);
                    int bsize = bodyTokens.size();
                    clauses[i] = clauses[i] + " :- ";
                    for(int j=0;j<bsize;j++)
                    {
                        if(j == 0)
                            clauses[i] = clauses[i] + bodyTokens.elementAt(j);
                        else
                            clauses[i] = clauses[i] + "," + bodyTokens.elementAt(j);
                    }
                }
            }*/
            for(int j=i+1;j<clauseHeads.length;j++)
            {
                if(clauses[j] == null)
                    continue;
                if(peng.identicalTerms(clauses[j],clauses[i],null) != null)
                {
                    clauses[i] = null;
                    break;
                }
            }
            if(clauses[i] == null)
                continue;
            //System.out.println(i + ": [" + currDepthCount[i] + "] - " + clauses[i]);
            if(maxRuleDepth < currDepthCount[i])
                maxRuleDepth = currDepthCount[i];
            if(mapPolicyToNegotiator[i] == 1)
                fw1.append(clauses[i] + ".\n");
            else
                fw2.append(clauses[i] + ".\n");
        }
        //System.out.println("\nMAX RULE DEPTH = " + maxRuleDepth + "\n");
        fw1.close();
        fw2.close();
        //testGoals(clauseHeads,currDepthCount);
    }
    
    Vector addWithoutDuplicates(Vector sink, Vector source)
    {
        int sourceSize = source.size();
        for(int i=0;i<sourceSize;i++)
        {
            Object sobj = source.elementAt(i);
            if(!sink.contains(sobj))
                sink.addElement(sobj);
        }
        return sink;
    }
    
    Vector updateDescendants(Vector desc, String clhead, int index)
    {
        int dsize = desc.size();
        Vector cv = (Vector) desc.elementAt(index);
        for(int i=0;i<dsize;i++)
        {
            if(i == index)
                continue;
            Vector di = (Vector) desc.elementAt(i);
            int dis = di.size();
            boolean found = false;
            for(int j=0;j<dis;j++)
            {
                String chead = di.elementAt(j).toString();
                if(peng.identicalTerms(chead,clhead,null) != null)
                {
                    found = true;
                    break;
                }
            }
            if(found)
            {
                //di.addAll(cv);
                di = addWithoutDuplicates(di,cv);
                desc.setElementAt(di, i);
            }
        }
        return desc;
    }
    
    void testGoals(String clauseHeads[], int currDepthCount[])
    throws FileNotFoundException, IOException
    {
        cpr.importPolicies(negotiator1,negotiator2,outputFile1);
        cpr.importPolicies(negotiator2,negotiator1,outputFile2);
        /*if(clauseHeads != null)
        {
            for(int i=0;i<clauseHeads.length;i++)
            {
                if(currDepthCount[i] <= 0)
                {   // Run Prolog query to see if it is satisfiable
                    System.out.println(i + " : " + clauseHeads[i] + ": " + peng.queryResult("",clauseHeads[i]));
                }
            }
        }*/
        int maxSteps = 0;
        String maxDirection = "";
        String maxReq = "";
        System.out.println("\nTESTING GOALS through CPR:\n----------------------------");
        File f1 = new File(outputFile1);
        String dir1 = f1.getParent();
        FileReader c1 = new FileReader(dir1 + "/cpr_requests1");
        BufferedReader b1 = new BufferedReader(c1);
        System.out.println("GOALS from 2 to 1\n-------------------");
        while(true)
        {
            String g1 = b1.readLine();
            if(g1 == null)
                break;
            g1 = g1.trim();
            int depth = cpr.computeNegotiationSteps(g1,negotiator1,negotiator2);
            if(maxSteps < depth)
            {
                maxSteps = depth;
                maxDirection = "2->1";
                maxReq = g1;
            }
            System.out.println("DEPTH for " + g1 + ": " + depth);
        }
        b1.close();
        c1.close();
        File f2 = new File(outputFile2);
        String dir2 = f2.getParent();
        FileReader c2 = new FileReader(dir2 + "/cpr_requests2");
        BufferedReader b2 = new BufferedReader(c2);
        System.out.println("\nGOALS from 1 to 2\n-------------------");
        while(true)
        {
            String g2 = b2.readLine();
            if(g2 == null)
                break;
            g2 = g2.trim();
            int depth = cpr.computeNegotiationSteps(g2,negotiator2,negotiator1);
            if(maxSteps < depth)
            {
                maxSteps = depth;
                maxDirection = "1->2";
                maxReq = g2;
            }
            System.out.println("DEPTH for " + g2 + ": " + depth);
        }
        b2.close();
        c2.close();
        System.out.println("\nLONGEST NEGOTIATION: " + maxDirection + " : " + maxReq + " : " + maxSteps);
    }

    boolean match(String ps, String s)
    {
        Compound c = (Compound) Util.textToTerm(s);
        if(!(c.name().equals("obey") || c.name().equals("access")))
                return true;
        String arg = c.arg(2).toString();
        Compound cps = (Compound) Util.textToTerm(ps);
        if(cps.name().equals("action") && c.name().equals("obey"))
        {
            if(!cps.arg(1).toString().equals(arg))
                return false;
            else
                return true;
        }
        else if(cps.name().equals("possess") && c.name().equals("access"))
        {
            if(c.arity() != (cps.arity() + 1))
                return false;
            if(cps.arity() == 2 && !cps.arg(1).toString().equals(arg))
                return false;
            else
                return true;
        }
        else
            return false;
    }
    
    int[] removeArrayElement(int[] arr,int source)
    {
        Vector vcind = new Vector(0,1);
        for(int j=0;j<arr.length;j++)
        {
            if(arr[j] != source)
                vcind.addElement(arr[j]);
        }
        int vcs = vcind.size();
        arr = new int[vcs];
        for(int j=0;j<vcs;j++)
            arr[j] = (Integer) vcind.elementAt(j);
        return arr;
    }
    
    String extractQuery(String request)
    {
        Vector rtoks = peng.getTokens(Util.textToTerm(request));
        int rsize = rtoks.size();
        String query = "";
        if(request.contains("action"))
        {
            for(int i=0;i<rsize;i++)
            {
                String tok = rtoks.elementAt(i).toString();
                if(tok.startsWith("obey"))
                    return tok;
            }
        }
        else if(request.contains("possess"))
        {
            for(int i=0;i<rsize;i++)
            {
                String tok = rtoks.elementAt(i).toString();
                if(tok.startsWith("access"))
                    return tok;
            }
        }
        else
            return request;
        return query;
    }
    
    Vector[] expandArray(Vector[] arr, int expansion)
    {
        Vector newarr[] = new Vector[arr.length + expansion];
        for(int i=0;i<arr.length;i++)
            newarr[i] = arr[i];
        return newarr;
    }
    
    String[] expandArray(String[] arr, int expansion)
    {
        String newarr[] = new String[arr.length + expansion];
        for(int i=0;i<arr.length;i++)
            newarr[i] = arr[i];
        return newarr;
    }
    
    int[] expandArray(int[] arr, int expansion)
    {
        int newarr[] = new int[arr.length + expansion];
        for(int i=0;i<arr.length;i++)
            newarr[i] = arr[i];
        return newarr;
    }
    
    int occurs(int[] arr, int num)
    {
        for(int i=0;i<arr.length;i++)
            if(num == arr[i])
                return i;
        return -1;
    }
    
    boolean dom(Vector v, String reqPredAssoc)
    {
        if(v == null)
            return false;
        int atcsize = v.size();
        for(int k=0;k<atcsize;k++)
        {
            if(peng.dominatesTerm(reqPredAssoc,v.elementAt(k).toString(),null) != null ||
                    peng.dominatesTerm(v.elementAt(k).toString(),reqPredAssoc,null) != null)
                return true;
        }
        return false;
    }
    
    Vector storePossibleGoals(String[] gPreds, Hashtable stg, Hashtable gtc, Hashtable mapNeg,
            String cheads[], int mapCh[])
    {
        Vector v = new Vector(2,0);
        Vector v1 = new Vector(0,1);
        Vector v2 = new Vector(0,1);
        try{
            File f1 = new File(outputFile1);
            String dir1 = f1.getParent();
            (new File(dir1 + "/goals1")).delete();
            FileWriter fg1 = new FileWriter(dir1 + "/goals1",true);
            (new File(dir1 + "/cpr_requests1")).delete();
            FileWriter c1 = new FileWriter(dir1 + "/cpr_requests1",true);
            (new File(dir1 + "/dpr_requests1.pl")).delete();
            FileWriter d1 = new FileWriter(dir1 + "/dpr_requests1.pl",true);
            File f2 = new File(outputFile2);
            String dir2 = f2.getParent();
            (new File(dir2 + "/goals2")).delete();
            FileWriter fg2 = new FileWriter(dir2 + "/goals2",true);
            (new File(dir2 + "/cpr_requests2")).delete();
            FileWriter c2 = new FileWriter(dir2 + "/cpr_requests2",true);
            (new File(dir2 + "/dpr_requests2.pl")).delete();
            FileWriter d2 = new FileWriter(dir2 + "/dpr_requests2.pl",true);
            Enumeration estg = stg.keys();
            while(estg.hasMoreElements())
            {
                String state = estg.nextElement().toString();
                Vector sGrounds = (Vector) stg.get(state);
                int sgsize = sGrounds.size();
                int side = (Integer) mapNeg.get(state);
                for(int i=0;i<sgsize;i++)
                {
                    String ground = sGrounds.elementAt(i).toString();
                    String[] grounds = {ground};
                    Vector obf = obfuscateAndAssociateCharacteristics(grounds,gtc,state);
                    grounds = (String[]) obf.elementAt(0);
                    state = obf.elementAt(1).toString();
                    Compound cstate = (Compound) Util.textToTerm(state);
                    String cname = cstate.name();
                    String scomp = state + "," + grounds[0];
                    if(cname.equals("action"))
                    {
                        int csa = cstate.arity();
                        String args = "";
                        for(int j=1;j<=csa;j++)
                        {
                            String arg = cstate.arg(j).toString();
                            if(j == 1 && !(arg.equals("order") || arg.equals("permission")))
                                args = "order," + arg;
                            else
                                args = args + "," + arg;
                        }
                        scomp = cname + "(" + args + ")," + grounds[0];
                    }
                    if(side == 1 || side == 3)
                    {
                        if(!v1.contains(scomp))
                        {
                            fg1.append(scomp + "\n");
                            c1.append(scomp + "\n");
                            d1.append("request((" + scomp + "),r)\n");
                            v1.addElement(state + "," + grounds[0]);
                        }
                    }
                    if(side == 2 || side == 3)
                    {
                        if(!v2.contains(scomp))
                        {
                            fg2.append(scomp + "\n");
                            c2.append(scomp + "\n");
                            d2.append("request((" + scomp + "),r)\n");
                            v2.addElement(state + "," + grounds[0]);
                        }
                    }
                }
            }
            for(int i=0;i<cheads.length;i++)
            {   // HACK-HACK-HACK
                if(cheads[i].startsWith("member"))
                {
                    if(mapCh[i] == 1)
                    {
                        if(!v1.contains("member"))
                        {
                            v1.addElement("member");
                            fg1.append("member\n");
                            c1.append("member\n");
                            d1.append("request(member,r)\n");
                        }
                    }
                    else
                    {
                        if(!v2.contains("member"))
                        {
                            v2.addElement("member");
                            fg2.append("member\n");
                            c2.append("member\n");
                            d2.append("request(member,r)\n");
                        }
                    }
                }
            }
            // Below are actually query predicates, and not ground predicates
            for(int i=0;i<gPreds.length;i++)
            {
                int side = (Integer) mapNeg.get(gPreds[i]);
                String[] grounds = {gPreds[i]};
                grounds = obfuscate(grounds);
                assert(!grounds[0].equals(""));
                String goalStr = "accessInfo(X," + grounds[0] + ")";
                if(side == 1 || side == 3)
                {
                    if(!v1.contains(goalStr))
                    {
                        fg1.append(goalStr + "\n");
                        c1.append(grounds[0] + "\n");
                        d1.append("request((" + grounds[0] + "),q)\n");
                        v1.addElement(goalStr);
                    }
                }
                if(side == 2 || side == 3)
                {
                    if(!v2.contains(goalStr))
                    {
                        fg2.append(goalStr + "\n");
                        c2.append(grounds[0] + "\n");
                        d2.append("request((" + grounds[0] + "),q)\n");
                        v2.addElement(goalStr);
                    }
                }
            }
            fg1.close();
            c1.close();
            d1.close();
            fg2.close();
            c2.close();
            d2.close();
        } catch(IOException ioe) {ioe.printStackTrace();}
        v.addElement(v1);
        v.addElement(v2);
        return v;
    }
    
    boolean similarChild(Vector v, String c)
    {
        int dsize = v.size();
        for(int k=0;k<dsize;k++)
        {
            if(peng.identicalTerms(c,v.elementAt(k).toString(),null) != null)
                return true;
        }
        return false;
    }
    
    Vector<String> satisfiableGoals(Vector<Vector<String>> statements)
    {
        Vector<String> goals = new Vector<String>(0,1);
        Vector<String> clauses = statements.elementAt(3);
        int numClauses = clauses.size();
        for(int i=0;i<numClauses;i++)
        {
            String clause = clauses.elementAt(i);
            String goal = "";   // Generate goal
            if(satisfiable(goal) != 0)
                goals.addElement(goal);
        }
        return goals;
    }
    
    int satisfiable(String goal)
    {
        if(cpr.negotiationFeasible(goal,negotiator1,negotiator2))
            return 1;
        if(cpr.negotiationFeasible(goal,negotiator2,negotiator1))
            return 2;
        return 0;
    }
    
    /**
     * @param args
     * Design a database using a POOL of given policy types.
     * A POOL consists of a set of standard predicate names, arities, and clause bodies,
     * also consists of a set of service types, a set of entities (sphereID here),
     * a set of resource types, action types, info (for query) types, states.
     * 
     * Parameters (that we can vary) will consist of the number of each policy type,
     * number of policies relevant to the other policy negotiator,
     * a dependency factor that indicates how inter-dependent the policies are to each other,
     * Number of resources possessed,
     * number of services offered, for each type of service,
     * number of states offered to clients,
     * number of pieces of info possessed and guarded.
     */
    public static void main(String[] args)
    throws Exception
    {
        DatabaseGenerator dg = new DatabaseGenerator();
        int size;
        /*if(args.length > 0)
        {
            if(args[0].equals("0"))
            {
                if(args.length > 2)
                    size = Integer.parseInt(args[2]);
                else
                    size = -1;
                //int[] set = dg.generateRandomSet(null,size,6,10);
                int[] set = dg.rf.generateRandomIntegerSet(size,7,10);
                for(int i=0;i<size;i++)
                    System.out.print(set[i] + ",");
                System.out.println();
                //if(args[1].equals("0"))
                //    dg.testSize(size);
                //else
                //    dg.testPosition(size);
            }
            else
                dg.outputFile = args[1];
        }*/
        dg.outputFile1 = dg.outputFile1 + dg.outputFile;
        dg.outputFile2 = dg.outputFile2 + dg.outputFile;
        try{
            if(args.length == 0)
                dg.runTests();
            else if(args.length == 2)
                dg.runTests(Integer.parseInt(args[0]),Integer.parseInt(args[1]));
            //dg.runTests(4,4,7,7);
            //dg.runTests(1,1,6,17);
        } catch(IOException ioe) {ioe.printStackTrace();}
    }
}