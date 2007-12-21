package panoply.policy.experiments;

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
            if(npred.equals(""))
                predicates[i] = cpred.name();
            else
                predicates[i] = cpred.name() + "(" + npred + ")";
        }
        return predicates;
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
        String[] groundPredicates = rf.randomPredicates(oPool.objectNames,bmax,true);
        int numArgs = 0;
        for(int i=0;i<groundPredicates.length;i++)
        {
            Compound gpcomp = (Compound) Util.textToTerm(groundPredicates[i]);
            numArgs = numArgs + gpcomp.arity();
        }
        
        /* Generate a unique set of constants corresponding to the arguments of ground predicates
         */
        String[] names = rf.generateUniqueRandomConstantNames(numArgs);
        
        /* Assign these names to the ground predicates generated above
         */
        groundPredicates = assignArguments(groundPredicates,names);
        System.out.println("FACTS:\n------");
        for(int i=0;i<groundPredicates.length;i++)
            System.out.println(groundPredicates[i]);
        
        /* Generate predicates that establish relationships between ground predicates
         * Some of the predicates may be arithmetic operations like =,<,>, etc.
         */
        
        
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