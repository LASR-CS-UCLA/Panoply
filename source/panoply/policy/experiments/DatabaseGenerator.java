package panoply.policy.experiments;

import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Random;
import java.util.StringTokenizer;
import java.util.Vector;

import panoply.policy.PolicyEngine;

import jpl.Compound;
import jpl.Query;
import jpl.Term;
import jpl.Util;

/**
 * @author vrama
 *
 */
public class DatabaseGenerator
{
    static final int MAX_VAR_LENGTH = 5;
    static final int PREDICATE_NAME_LENGTH = 4;
    static final int MAX_VARIABLE_NAME_LENGTH = 3;
    static final int MAX_CONSTANT_LENGTH = 3;   // 33696 unique constants
    static long globalCounter = 0;
    objectPool pool = new objectPool();
    RandomizedFunctions rf = new RandomizedFunctions();
    PolicyEngine peng = new PolicyEngine();
    
    public DatabaseGenerator()
    {
    }

    public void runTests()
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
            Object ostates = (Vector) pmap.get(sname);
            Vector states = new Vector(0,1);
            if(ostates != null)
                states = (Vector) ostates;
            int ssize = states.size();
            Vector stConsts = new Vector(0,1);
            for(int j=0;j<ssize;j++)
            {
                Object oconsts = (Vector) smap.get(states.elementAt(j));
                Vector consts = new Vector(0,1);
                if(oconsts == null)
                    consts.addElement("VAR");
                else
                    consts = (Vector) oconsts;
                stConsts.addAll(consts);
            }
            int nconsts = stConsts.size();
            if(nconsts == 0)
                stConsts.addElement("VAR");
            npred = spred.arg(1).toString();
            if(sname.equals("access"))
            {
                if(sarity > 2)
                    npred = npred + "," + stConsts.get(r.nextInt(nconsts)).toString() + ",VAR";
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
    String[] associateState(String[] spreds, String[] gpreds, Hashtable smap)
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
            if(sname.equals("possess"))
            {
                if(sarity > 1)
                {
                    npred = consts.get(r.nextInt(nconsts)).toString();
                    // Assume the next argument will be a number
                    npred = npred + "," + rf.randomInteger(6,false);
                }
                else
                    npred = gnames[r.nextInt(numGnames)];
                spreds[i] = spred.name() + "(" + npred + ")";
                continue;
            }
            npred = consts.get(r.nextInt(nconsts)).toString();
            npred = npred + "," + gnames[r.nextInt(numGnames)];
            for(int j=2;j<sarity;j++)
                npred = npred + "," + rf.randomString(MAX_CONSTANT_LENGTH,false);
            spreds[i] = sname + "(" + npred + ")";
        }
        return spreds;
    }
    
    String[] obfuscateAndAssociateCharacteristics(String[] predicates, Hashtable associations)
    {
        int pnum = predicates.length;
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
                sassoc = rf.randomSelection(s,vs);
            }
            else
                sassoc = new String[0];
            Compound cpred = (Compound) Util.textToTerm(predicates[i]);
            Hashtable h = new Hashtable();
            int car = cpred.arity();
            String obpred = cpred.name();
            int varcount = 0;
            for(int j=1;j<=car;j++)
            {
                String var = "";
                if(varcount == 0)
                    var = "VAR";
                else
                    var = "VAR" + (j-1);
                h.put(cpred.arg(j).toString(),var);
                if(j==1)
                    obpred = obpred + "(" + var;
                else
                    obpred = obpred + "," + var;
            }
            if(car >= 1)
                obpred = obpred + ")";
            int count = car;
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
                        cvar = "VAR" + count;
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
            predicates[i] = obpred;
        }
        return predicates;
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
    
    public void runTests(int bavg, int davg, int bmax, int dmax)
    {
        int numVars = 30;
        int averagePolicySize = 5;  // Includes 0
        int maxPolicySize = 10;
        int dbSize = 50;
        int numRules = 20;
        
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
        
        /* Assign these names to the ground predicates generated above
         */
        groundPredicates = assignArguments(groundPredicates,names);
        System.out.println("\nGROUND FACTS:\n------");
        for(int i=0;i<groundPredicates.length;i++)
            System.out.println(groundPredicates[i]);
        
        /* Generate predicates that establish relationships between ground predicates
         * Some of the predicates may be arithmetic operations like =,<,>, etc.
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
        Vector predsAssoc = associateCharacteristic(characteristicPredicates,
                groundPredicates,characteristicConstants);
        characteristicPredicates = (String[]) predsAssoc.elementAt(0);
        Hashtable groundToCharacteristic = (Hashtable) predsAssoc.elementAt(1);
        System.out.println("\nCHARACTERISTIC FACTS:\n------");
        for(int i=0;i<characteristicPredicates.length;i++)
            System.out.println(characteristicPredicates[i]);
        
        /* Generate predicates that indicate states, invariants, procedures, protocols
         * such as possession, actions, relationships, etc. These all refer to some attribute of
         * the entity (sphere) and are specific to that entity as compared to the predicates
         * generated above, which indicate properties of resources and services.
         */
        String[] statePredicates = rf.randomPredicates(oPool.stateNames,bmax,true);
        Hashtable stateConstants = oPool.stcMap();
        statePredicates = associateState(statePredicates,groundPredicates,stateConstants);
        System.out.println("\nSTATE FACTS:\n------");
        for(int i=0;i<statePredicates.length;i++)
            System.out.println(statePredicates[i]);
        
        /* Generate rules: */
        /* First, generate heads of clauses drawn from request names with just variables as arguments.
         */
        String[] clauseHeads = rf.randomPredicates(oPool.requestNames,numRules,true);
        Hashtable reqMap = oPool.RequestToStateAndQueryMap();
        clauseHeads = assignClauseHeadArguments(clauseHeads,reqMap,stateConstants);
        /* Remember the argument variable names for use in the predicates in the body.
         * Generate predicates in the body using both the depth and the branching factor as parameters.
         * Number of such clauses should be limited by the maximum depth as well.
         */
        String[] clauses = new String[clauseHeads.length];
        System.out.println("\nRULES:\n------");
        String[] selection = oPool.union(groundPredicates,characteristicPredicates,statePredicates);
        int[] currDepthCount = new int[clauseHeads.length];
        for(int i=0;i<clauseHeads.length;i++)
            currDepthCount[i] = -1;
        String bodies[] = new String[clauseHeads.length];
        // Initialize clause by adding the primary object reference and characteristics
        for(int i=0;i<clauseHeads.length;i++)
        {
            //String[] bodyClause = rf.randomSelection(selection,bmax);
            String[] bodyClause = rf.randomSelection(groundPredicates,1);
            bodyClause = obfuscateAndAssociateCharacteristics(bodyClause,groundToCharacteristic);
            clauses[i] = clauseHeads[i] + " :- ";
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
        Random r = new Random();
        /*for(int i=0;i<clauseHeads.length;i++)
        {
            int numAdditions = r.nextInt(bmax);
            for(int j=0;j<numAdditions;j++)
            {
                while(true)
                {
                    int selectedClause = r.nextInt(clauseHeads.length);
                    if(selectedClause == j)
                        selectedClause++;
                    if(currDepthCount[selectedClause] >= dmax)
                        continue;
                    clauses[i] = clauses[i] + "," + clauseHeads[selectedClause] + "," + bodies[selectedClause];
                    if(currDepthCount[selectedClause] >= currDepthCount[i])
                        currDepthCount[i] = currDepthCount[selectedClause] + 1;
                    break;
                }
            }
            System.out.println(currDepthCount[i] + ": " + clauses[i]);
        }*/
        
        int currMaxDepth = -1;
        for(int i=0;i<bmax;i++)
        {
            for(int j=0;j<clauseHeads.length;j++)
            {
                boolean add;
                /*if(currMaxDepth < 0)
                    add = r.nextBoolean();
                else
                    // BIAS: P(true) = (currMaxDepth+2)/(currMaxDepth+3)
                    add = r.nextInt(currMaxDepth+3) < (currMaxDepth+2);*/
                add = r.nextInt(dmax-currMaxDepth-1) == 0;  // Equal probability for policies of each depth
                if(!add)
                    continue;
                if(currMaxDepth < 0)
                {
                    currDepthCount[j] = 0;
                    continue;
                }
                if(currDepthCount[j] < 0)
                {
                    while(true)
                    {
                        int selectedClause = r.nextInt(clauseHeads.length);
                        if(selectedClause == j)
                            continue;
                        if(currDepthCount[selectedClause] < 0)
                            continue;
                        if(currDepthCount[selectedClause] > currMaxDepth)
                            continue;
                        if(currDepthCount[selectedClause] >= dmax)
                            continue;
                        clauses[j] = clauses[j] + "," + modifyVars(clauseHeads[selectedClause] + "," + bodies[selectedClause]);
                        if(currDepthCount[selectedClause] >= currDepthCount[j])
                            currDepthCount[j] = currDepthCount[selectedClause] + 1;
                        break;
                    }
                }
            }
            currMaxDepth++;
        }
        for(int i=0;i<clauseHeads.length;i++)
            System.out.println(currDepthCount[i] + ": " + clauses[i]);
        
        // ADD a set of policies that govern possessions of these objects, i.e., who can access these,
        //     and to what extent
        // Likewise, generate set of actions.
        // For every predicate, use only a combination of constants and variables generated above
        String[] requestPredicates = rf.randomPredicates(oPool.requestNames,dbSize/oPool.requestNames.length,true);
        String[] requestPolicies = rf.randomPolicyStatements(requestPredicates,groundPredicates,dbSize,averagePolicySize);
        /*System.out.println("\nRULES:\n------");
        for(int i=0;i<requestPolicies.length;i++)
            System.out.println(requestPolicies[i]);*/
        System.out.println();
        // For each designated predicate (that we know about and handle in a specific way), assign suitable
        //     variables and constants to each argument at the right positions.
        // For each clause, only choose predicates drawn from the above generated ones.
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
    {
        DatabaseGenerator dg = new DatabaseGenerator();
        int size;
        if(args.length > 0)
        {
            if(args.length > 1)
                size = Integer.parseInt(args[1]);
            else
                size = -1;
            //int[] set = dg.generateRandomSet(null,size,6,10);
            int[] set = dg.rf.generateRandomIntegerSet(size,7,10);
            for(int i=0;i<size;i++)
                System.out.print(set[i] + ",");
            System.out.println();
            /*if(args[0].equals("0"))
                dg.testSize(size);
            else
                dg.testPosition(size);*/
        }
        //dg.runTests();
        dg.runTests(3,3,5,5);
    }
}