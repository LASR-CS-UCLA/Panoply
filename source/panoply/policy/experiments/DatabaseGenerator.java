package panoply.policy.experiments;

import java.io.File;
import java.io.FileWriter;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Random;
import java.util.StringTokenizer;
import java.util.Vector;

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
    CentralizedPolicyResolver cpr;
    String outputFile1 = "neg_expts/optimality_testing/negotiator1_";
    String outputFile2 = "neg_expts/optimality_testing/negotiator2_";
    String outputFile = "testCase.pl";
    String negotiator1 = "neg1";
    String negotiator2 = "neg2";
    
    public DatabaseGenerator()
    throws Exception
    {
        peng = new PolicyEngine();
        peng.setJPLModeToFalse();
        peng.initProlog();
        //cpr = new CentralizedPolicyResolver("source/panoply/policy/database/initialize.pl",negotiator1,negotiator2);
        //peng = cpr.peng;
    }

    public void runTests()
    throws IOException
    {
        /* Average must be less than or equal to the current maximum.
         * Apart from that, we can vary all parameters from 1 to the maximum specified.
         */
        int BMAX = 20;
        int DMAX = 20;
        for(int i=1;i<=DMAX;i++)
            for(int j=1;j<=BMAX;j++)
                for(int k=1;k<=i;k++)
                    for(int l=1;l<=j;l++)
                        runTests(i,j,k,l);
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
            npred = spred.arg(1).toString();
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
        Random r = new Random();
        Hashtable associations = new Hashtable();
        for(int i=0;i<numSt;i++)
        {
            Compound spred = (Compound) Util.textToTerm(spreds[i]);
            int sarity = spred.arity();
            String npred;
            String sname = spred.name();
            Object oconsts = smap.get(spred.name());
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
                    npred = consts.get(r.nextInt(nconsts)).toString();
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
        }
        Vector retval = new Vector(2,0);
        retval.addElement(spreds);
        retval.addElement(associations);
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
                sassoc = rf.randomSelection(s,s.length);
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
                String charg = ch.get(arg).toString();
                if(charg.equals(""))
                {
                    if(i == 1 && cstName.equals("action"))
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
                if(c.arg(1).equals("X"))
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
                if(c.arg(1).equals("X"))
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
                        if(n.equals("action"))
                        {
                            boolean actionType = r.nextBoolean();
                            if(actionType)
                                args = args + ",order";
                            else
                                args = args + ",permission";
                        }
                        args = args + "," + arg;
                    }
                    else
                        args = arg;
                    continue;
                }
                if(i == 2 && n.equals("action") && c.arg(1).toString().equals("X"))
                {
                    boolean actionType = r.nextBoolean();
                    if(actionType)
                        args = args + ",order";
                    else
                        args = args + ",permission";
                }
                args = args + "," + arg;
            }
            if(a == 0)
                args = "X";
            s = n + "(" + args + ")";
        }
        s = modifyVars(s + "," + appends);
        return s;
    }
    
    String stateToClauseArgument(String s, String appends)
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
            s = removeStateVar(s);
        }
        s = modifyVars(s + "," + appends);
        return s;
    }
    
    public void runTests(int bavg, int davg, int bmax, int dmax)
    throws IOException
    {
        int numVars = 30;
        int averagePolicySize = 5;  // Includes 0
        int maxPolicySize = 10;
        int dbSize = 50;
        int numRules = 20;
        Random r = new Random();
        
        (new File(outputFile1)).delete();
        (new File(outputFile2)).delete();
        FileWriter fw1 = new FileWriter(outputFile1, true);
        FileWriter fw2 = new FileWriter(outputFile2, true);
        
        /* INITIALIZE pool of objects and resources we know about;
         * this is a collection of keywords that represent constant names, predicate names and arities.
         */
        objectPool oPool = new objectPool();
        
        /* Generate a set of ground predicates corresponding to objects, services, and any
         * information we have knowledge of
         */
        String[] groundPredicates = rf.randomPredicates(
                oPool.union(oPool.objectNames,oPool.queryNames),bmax,true);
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
        System.out.println("\nGROUND FACTS:\n------");
        for(int i=0;i<groundPredicates.length;i++)
        {
            System.out.println(groundPredicates[i]);
            int rand = r.nextInt(3);
            mapStatePredsSet.put(groundPredicates[i],rand+1);
        }
        
        /* Generate predicates that establish relationships between ground predicates
         * Some of the predicates may be arithmetic operations like =,<,>, etc.
         * These can be known to one or both of the negotiators, an assignment
         * we make randomly.
         */
        String[] characteristicPredicates = rf.randomPredicates(oPool.characteristicNames,bmax,true);
        Hashtable characteristicConstants = oPool.chcMap();
        for(int i=0;i<oPool.characteristicNames.length;i++)
        {
            if(!characteristicConstants.containsKey(oPool.characteristicNames[i]))
            {
                String[] cnames = rf.generateUniqueRandomConstantNames(bmax,names);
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
        System.out.println("\nCHARACTERISTIC FACTS:\n------");
        for(int i=0;i<characteristicPredicates.length;i++)
        {
            System.out.println(characteristicPredicates[i]);
            int rand = r.nextInt(3);
            mapStatePredsSet.put(characteristicPredicates[i],rand+1);
        }
        
        /* Generate predicates that indicate states, invariants, procedures, protocols
         * such as possession, actions, relationships, etc. These all refer to some attribute of
         * the entity (sphere) and are specific to that entity as compared to the predicates
         * generated above, which indicate properties of resources and services.
         */
        String[] statePredicates = rf.randomPredicates(oPool.stateNames,bmax,true);
        Hashtable stateConstants = oPool.stcMap();
        Vector stPredsAssoc = associateState(statePredicates,groundPredicates,stateConstants);
        statePredicates = (String[]) stPredsAssoc.elementAt(0);
        Hashtable stateToGround = (Hashtable) stPredsAssoc.elementAt(1);
        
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
        System.out.println("\nSTATE FACTS 1:\n------");
        String[] statePredicates1 = new String[splitSet1.length];
        for(int i=0;i<statePredicates1.length;i++)
        {
            statePredicates1[i] = statePredicates[splitSet1[i]];
            System.out.println(statePredicates1[i]);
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
        System.out.println("\nSTATE FACTS 2:\n------");
        String[] statePredicates2 = new String[splitSet2.length];
        for(int i=0;i<statePredicates2.length;i++)
        {
            statePredicates2[i] = statePredicates[splitSet2[i]];
            System.out.println(statePredicates2[i]);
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
        String[] clauseHeads = rf.randomPredicates(oPool.requestNames,numRules/oPool.requestNames.length,true);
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
            for(int j=0;j<numStPreds;j++)
            {
                Vector grounds = new Vector(0,1);
                Enumeration estg = stateToGround.keys();
                String stelem = statePreds.elementAt(j).toString();
                while(estg.hasMoreElements())
                {
                    String estgkey = estg.nextElement().toString();
                    Compound cestgkey = (Compound) Util.textToTerm(estgkey);
                    if(stelem.equals(cestgkey.name()))
                    {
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
            if(bodyClause.length == 0)
                bodyClause = rf.randomSelection(groundPredicates,1);
            else
                bodyClause = rf.randomSelection(bodyClause,1);
            if(groundToState.containsKey(bodyClause[0]))
            {
                statePredAssocs[i] = groundToState.get(bodyClause[0]).toString();
                mapPolicyToNegotiator[i] = mapStatePredsSet.get(statePredAssocs[i]);
            }
            else
                statePredAssocs[i] = requestToState(statePredAssocs[i]);
            Vector bassoc = obfuscateAndAssociateCharacteristics(bodyClause,groundToCharacteristic,statePredAssocs[i]);
            bodyClause = (String[]) bassoc.elementAt(0);
            statePredAssocs[i] = bassoc.elementAt(1).toString();
            if(clauseHeadPred.equals("accessInfo"))
            {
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
        /* Expand clause by adding further clause heads, and associated objects and
         * characteristics, so that the depth criteria is maintained
         */
        r = new Random(System.currentTimeMillis());     // Re-initialize the random number generator
        int[] currDepthCount = new int[clauseHeads.length];
        Random rc = new Random(System.currentTimeMillis());
        boolean initialized = false;
        for(int j=0;j<clauseHeads.length;j++)
        {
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

        /* Instead of randomly selecting clauses as possible extensions
         * to a clause under consideration, following which we test whether or not
         * it is a valid choice, we initialize a list with all valid candidate children.
         * This prevents potentially infinite loops in the clause generation code below.
         */
        int[][] candidateChildren = new int[clauseHeads.length][];
        Hashtable classes = new Hashtable();
        System.out.println("\nCANDIDATE CHILDREN\n------------------");
        for(int i=0;i<clauseHeads.length;i++)
        {
            Vector clauseChildren = new Vector(0,1);
            Object cvec = classes.get(clauseHeads[i]);
            Vector vec = new Vector(0,1);
            if(cvec != null)
                vec = (Vector) cvec;
            vec.addElement(i);
            classes.put(clauseHeads[i],vec);
            for(int j=0;j<clauseHeads.length;j++)
            {
                if(i == j)
                    continue;
                if(currDepthCount[j] < 0)
                    continue;
                if(peng.identicalTerms(clauseHeads[i],clauseHeads[j],null) == null)
                    clauseChildren.addElement(j);
            }
            int countChildren = clauseChildren.size();
            candidateChildren[i] = new int[countChildren];
            System.out.print(i + "; " + clauseHeads[i] + " : ");
            for(int j=0;j<countChildren;j++)
            {
                candidateChildren[i][j] = (Integer) clauseChildren.elementAt(j);
                System.out.print(candidateChildren[i][j] + " ");
            }
            System.out.println();
        }
        System.out.println("\nCLASSES:\n---------\n" + classes);
        Vector[] additionsToClause = new Vector[clauseHeads.length];
        for(int i=0;i<bmax;i++)
        {
            for(int j=0;j<clauseHeads.length;j++)
            {
                boolean add;
                add = true;//r.nextBoolean();
                if(!add)
                    continue;
                if(currDepthCount[j] != 0)
                {
                    System.out.print(i + "," + j + "; " + clauseHeads[j] + " : ");
                    for(int k=0;k<candidateChildren[j].length;k++)
                        System.out.print(candidateChildren[j][k] + " ");
                    System.out.println();
                    while(true)
                    {
                        if(candidateChildren[j].length <= 0)
                            break;
                        int selectedClause = candidateChildren[j][r.nextInt(candidateChildren[j].length)];
                        /*int selectedClause = r.nextInt(clauseHeads.length);
                        if(selectedClause == j)
                            continue;
                        if(currDepthCount[selectedClause] < 0)
                            continue;
                        if(currDepthCount[j] > 0 && currDepthCount[j] <= currDepthCount[selectedClause])
                            continue;
                        if(currDepthCount[selectedClause] >= dmax)
                            continue;*/
                        Vector descendants = (Vector) descendantHeads.elementAt(selectedClause);
                        /*int dsize = descendants.size();
                        boolean foundMatch = false;
                        for(int k=0;k<dsize;k++)
                        {
                            if(peng.identicalTerms(
                                    clauseHeads[j],descendants.elementAt(k).toString(),null) != null)
                            {
                                foundMatch = true;
                                break;
                            }
                        }
                        if(foundMatch)
                            continue;
                        if(descendants.contains(clauseHeads[j]))
                            continue;*/
                        String reqPredAssoc;
                        int side = mapPolicyToNegotiator[selectedClause];
                        if(mapPolicyToNegotiator[j] == side)
                            reqPredAssoc = stateToRequest(statePredAssocs[selectedClause],bodies[selectedClause]);
                        else
                            reqPredAssoc = stateToClauseArgument(statePredAssocs[selectedClause],bodies[selectedClause]);
                        if(additionsToClause[j] == null)
                            additionsToClause[j] = new Vector(0,1);
                        int atcsize = additionsToClause[j].size();
                        boolean found = false;
                        for(int k=0;k<atcsize;k++)
                        {
                            if(peng.dominatesTerm(reqPredAssoc,additionsToClause[j].elementAt(k).toString(),null) != null)
                            {
                                found = true;   // Don't add dominating term
                                break;
                            }
                            if(peng.dominatesTerm(additionsToClause[j].elementAt(k).toString(),reqPredAssoc,null) != null)
                            {
                                found = true;
                                additionsToClause[j].set(k,reqPredAssoc);   // Replace dominating term
                                break;
                            }
                        }
                        if(!found)
                            additionsToClause[j].addElement(reqPredAssoc);
                        /*if(clauses[j].endsWith("true"))
                        {
                            int tlen = clauses[j].length() - 4;
                            clauses[j] = clauses[j].substring(0,tlen);
                        }
                        else
                            clauses[j] = clauses[j] + ",";
                        clauses[j] = clauses[j] + reqPredAssoc;*/
                        
                        // Add newly acquired descendants to my descendants list
                        Vector mydescendants = (Vector) descendantHeads.elementAt(j);
                        mydescendants.addElement(clauseHeads[selectedClause]);
                        mydescendants.addAll(descendants);
                        descendantHeads.set(j,mydescendants);
                        // Remove this clause from being a candidate child of 'selectedClause'
                        /*if(candidateChildren[selectedClause].length >= 1)
                        {
                            int[] newChildSet = new int[candidateChildren[selectedClause].length - 1];
                            for(int k=0;k<candidateChildren[selectedClause].length;k++)
                            {
                                if(k < candidateChildren[selectedClause].length - 1)
                                    newChildSet[k] = candidateChildren[selectedClause][k];
                                if(candidateChildren[selectedClause][k] == j)
                                {
                                    for(int l=k;l<candidateChildren[selectedClause].length-1;l++)
                                        newChildSet[l] = candidateChildren[selectedClause][l+1];
                                    candidateChildren[selectedClause] = newChildSet;
                                    break;
                                }
                            }
                        }*/
                        boolean updateDepth = false;
                        if(currDepthCount[j] < 0)
                            updateDepth = true;
                        // Set maximum depth from me to a leaf
                        if(currDepthCount[selectedClause] >= currDepthCount[j])
                            currDepthCount[j] = currDepthCount[selectedClause] + 1;
                        /*if(currDepthCount[j] >= dmax)
                        {   // Remove current clauseHead from candidateChildren of all other clauses
                            for(int k=0;k<clauseHeads.length;k++)
                            {
                                if(k == j)
                                    continue;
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
                            updateDepth = false;
                        }
                        if(updateDepth)
                        {   // Add current clauseHead to candidateChildren of all other clauses
                            for(int k=0;k<clauseHeads.length;k++)
                            {
                                if(k == j)
                                    continue;
                                if(peng.identicalTerms(clauseHeads[k],clauseHeads[j],null) != null)
                                    continue;   // Similar clauseHeads can't be children
                                if(similarChild(mydescendants,clauseHeads[k]))
                                    continue;   // I can't be an ancestor and a child
                                int[] newChildSet = new int[candidateChildren[k].length + 1];
                                for(int l=0;l<candidateChildren[k].length;l++)
                                    newChildSet[l] = candidateChildren[k][l];
                                newChildSet[candidateChildren[k].length] = j;
                                candidateChildren[k] = newChildSet;
                            }
                        }
                        if(currDepthCount[j] > 0)
                        {
                            for(int k=0;k<clauseHeads.length;k++)
                            {
                                if(k == j)
                                    continue;
                                if(currDepthCount[j] >= currDepthCount[k])
                                {   // 'j' cannot be a child of 'k'
                                    Vector newChildSet = new Vector(0,1);
                                    int ncsize;
                                    if(currDepthCount[j] < dmax)    // Case handled above
                                    {
                                        for(int l=0;l<candidateChildren[k].length;l++)
                                        {
                                            if(candidateChildren[k][l] != j)
                                                newChildSet.addElement(candidateChildren[k][l]);
                                        }
                                        ncsize = newChildSet.size();
                                        candidateChildren[k] = new int[ncsize];
                                        for(int l=0;l<ncsize;l++)
                                            candidateChildren[k][l] = (Integer) newChildSet.elementAt(l);
                                    }
                                    
                                    if(peng.identicalTerms(clauseHeads[k],clauseHeads[j],null) != null)
                                        continue;   // Similar clauseHeads can't be children or parents
                                    Vector kdesc = (Vector) descendantHeads.elementAt(k);
                                    if(similarChild(kdesc,clauseHeads[j]))
                                        continue;   // 'k' can't be an ancestor and a child
                                    if(currDepthCount[j] > currDepthCount[k])
                                    {   // 'k' can now be a child of 'j'
                                        newChildSet = new Vector(0,1);
                                        for(int l=0;l<candidateChildren[j].length;l++)
                                            newChildSet.addElement(candidateChildren[j][l]);
                                        if(!newChildSet.contains(k))
                                            newChildSet.addElement(k);
                                        ncsize = newChildSet.size();
                                        candidateChildren[j] = new int[ncsize];
                                        for(int l=0;l<ncsize;l++)
                                            candidateChildren[j][l] = (Integer) newChildSet.elementAt(l);
                                    }
                                }
                            }
                        }*/
                        
                        // Combine all the above in one loop
                        for(int k=0;k<clauseHeads.length;k++)
                        {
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
                            if(k == selectedClause || currDepthCount[j] >= currDepthCount[k])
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
                            Vector kdesc = (Vector) descendantHeads.elementAt(k);
                            ancestor = similarChild(kdesc,clauseHeads[j]);
                            if(currDepthCount[j] > currDepthCount[k] && !similar && !ancestor)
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
                        }
                        break;
                    }
                }
            }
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
            for(int j=0;j<as;j++)
            {
                if(j == 0)
                    clauses[i] = clauses[i] + args.elementAt(j).toString();
                else
                    clauses[i] = clauses[i] + "," + args.elementAt(j).toString();
            }
        }        
        // REMOVE duplicate policies. DON'T need to remove dominating ones though.
        int maxRuleDepth = 0;
        System.out.println("\nRULES:\n------");
        for(int i=0;i<clauseHeads.length;i++)
        {
            Compound cpol = (Compound) Util.textToTerm(clauses[i]);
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
            }
            //System.out.println("\nREC: " + currDepthCount[i] + ": " + recordClauses[i]);
            System.out.println(currDepthCount[i] + ": " + clauses[i]);
            if(maxRuleDepth < currDepthCount[i])
                maxRuleDepth = currDepthCount[i];
            if(mapPolicyToNegotiator[i] == 1)
                fw1.append(clauses[i] + ".\n");
            else
                fw2.append(clauses[i] + ".\n");
        }
        System.out.println("\nMAX RULE DEPTH = " + maxRuleDepth);
        fw1.close();
        fw2.close();
        storePossibleGoals(stateToGround,groundToCharacteristic,mapStatePredsSet);
        //cpr.importPolicies(negotiator1,negotiator2,outputFile1);
        //cpr.importPolicies(negotiator2,negotiator1,outputFile2);
    }
    
    void storePossibleGoals(Hashtable stg, Hashtable gtc, Hashtable mapNeg)
    {
        try{
            File f1 = new File(outputFile1);
            String dir1 = f1.getParent();
            (new File(dir1 + "/goals1")).delete();
            FileWriter fg1 = new FileWriter(dir1 + "/goals1",true);
            File f2 = new File(outputFile2);
            String dir2 = f2.getParent();
            (new File(dir2 + "/goals2")).delete();
            FileWriter fg2 = new FileWriter(dir2 + "/goals2",true);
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
                    if(side == 1 || side == 3)
                        fg1.append(state + "," + grounds[0] + "\n");
                    if(side == 2 || side == 3)
                        fg2.append(state + "," + grounds[0] + "\n");
                }
            }
            fg1.close();
            fg2.close();
        } catch(IOException ioe) {ioe.printStackTrace();}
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
        if(args.length > 0)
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
                /*if(args[1].equals("0"))
                    dg.testSize(size);
                else
                    dg.testPosition(size);*/
            }
            else
                dg.outputFile = args[1];
        }
        dg.outputFile1 = dg.outputFile1 + dg.outputFile;
        dg.outputFile2 = dg.outputFile2 + dg.outputFile;
        try{
            //dg.runTests();
            //dg.runTests(4,4,7,7);
            dg.runTests(1,1,10,10);
        } catch(IOException ioe) {ioe.printStackTrace();}
    }
}