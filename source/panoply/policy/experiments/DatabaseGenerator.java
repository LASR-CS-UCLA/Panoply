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
    objectPool pool = new objectPool();
    RandomizedFunctions rf = new RandomizedFunctions();
    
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
    
    /* Fill in arguments for association predicates using first arguments from ground predicates.
     * Remaining arguments are drawn from a data structure mapping predicate names to characteristic
     * arguments
     */
    String[] associateCharacteristic(String[] cpreds, String[] gpreds, Hashtable cmap)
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
        for(int i=0;i<numCh;i++)
        {
            Compound cpred = (Compound) Util.textToTerm(cpreds[i]);
            int carity = cpred.arity();
            String npred = gnames[r.nextInt(numGnames)];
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
        }
        return cpreds;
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
            spreds[i] = spred.name() + "(" + npred + ")";
        }
        return spreds;
    }
    
    public void runTests(int bavg, int davg, int bmax, int dmax)
    {
        int numVars = 30;
        int averagePolicySize = 5;  // Includes 0
        int maxPolicySize = 10;
        int dbSize = 50;
        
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
        characteristicPredicates = associateCharacteristic(characteristicPredicates,
                groundPredicates,characteristicConstants);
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
        
        // ADD a set of policies that govern possessions of these objects, i.e., who can access these,
        //     and to what extent
        // Likewise, generate set of actions.
        // For every predicate, use only a combination of constants and variables generated above
        String[] requestPredicates = rf.randomPredicates(oPool.requestNames,dbSize/oPool.requestNames.length,true);
        String[] requestPolicies = rf.randomPolicyStatements(requestPredicates,groundPredicates,dbSize,averagePolicySize);
        System.out.println("\nRULES:\n------");
        /*for(int i=0;i<groundPredicates.length;i++)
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