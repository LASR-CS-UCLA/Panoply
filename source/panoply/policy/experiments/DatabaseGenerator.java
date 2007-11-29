package panoply.policy.experiments;

import java.util.Random;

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
    static final int MAX_STRING_LENGTH = 10;
    static final int MAX_CONSTANT_LENGTH = 10;
    
    public DatabaseGenerator()
    {
    }

    public String randomPolicyStatement(int maxClauseBodySize, int maxPredicateArity)
    {
        String s = "";
        Random r = new Random();
        double type = r.nextDouble();
        int size = -1;
        if(type <= 0.5)
            size = 0;
        if(size < 0)
            size = r.nextInt(maxClauseBodySize);
        s = randomPredicate(maxPredicateArity);
        Compound c;
        if(size > 0)
        {
            String clause = s + " :- ";
            for(int i=0;i<size;i++)
            {
                String bc = randomPredicate(maxPredicateArity);
                if(i > 0)
                    bc = " , " + bc;
                clause = clause + bc;
            }
            s = clause;
        }
        c = (Compound) Util.textToTerm(s);
        return s;
    }
    
    public String randomPolicyStatement(String predName)
    {
        int maxClauseBodySize,maxPredicateArity;
        String s = "";
        Random r = new Random();
        if(predName.equals("possess"))
            maxPredicateArity = 2;
        else if(predName.equals("action"))
            maxPredicateArity = 4;
        else if(predName.equals("access"))
            maxPredicateArity = 2;
        else
            maxPredicateArity = r.nextInt(5);
        maxClauseBodySize = r.nextInt(10) + 1;
        double type = r.nextDouble();
        int size = -1;
        if(type <= 0.5)
            size = 0;
        if(size < 0)
            size = r.nextInt(maxClauseBodySize);
        s = randomPredicate(predName,maxPredicateArity);
        Compound c;
        if(size > 0)
        {
            String clause = s + " :- ";
            for(int i=0;i<size;i++)
            {
                String bc = randomPredicate(maxPredicateArity);
                if(i > 0)
                    bc = " , " + bc;
                clause = clause + bc;
            }
            s = clause;
        }
        c = (Compound) Util.textToTerm(s);
        return s;
    }
    
    public String randomPredicate(int maxPredicateArity)
    {
        Random r = new Random();
        int arity = (maxPredicateArity == 0 ? 0:r.nextInt(maxPredicateArity));
        String s = randomPredicateName();
        while(true)
        {
            Query test = new Query("catch(dynamic(" + s + "/" + arity + "),ErrorTrap,fail)");
            if(test.hasSolution())
                break;
            s = randomPredicateName();
        }
        for(int i=0;i<arity;i++)
        {
            double type = r.nextDouble();
            String term = "";
            if(type <= 0.5)
                term = randomVariableName();
            else
                term = randomConstantName(MAX_STRING_LENGTH,2);
            if(i == 0)
                s = s + "(" + term;
            else
                s = s + "," + term;
        }
        if(arity > 0)
            s = s + ")";
        return s.toString();
    }
    
    public String randomPredicate(String predName, int maxPredicateArity)
    {
        Random r = new Random();
        int arity = maxPredicateArity;
        String s = predName;
        Query test = new Query("catch(dynamic(" + s + "/" + arity + "),ErrorTrap,fail)");
        if(!test.hasSolution())
            return "";
        for(int i=0;i<arity;i++)
        {
            double type = r.nextDouble();
            String term = "";
            if(type <= 0.5)
                term = randomVariableName();
            else
                term = randomConstantName(MAX_STRING_LENGTH,2);
            if(i == 0)
                s = s + "(" + term;
            else
                s = s + "," + term;
        }
        if(arity > 0)
            s = s + ")";
        return s.toString();
    }
    
    public String randomPredicateName()
    {
        return randomConstantName(MAX_STRING_LENGTH,1);
    }
    
    public String randomVariableName()
    {
        // First character can be underscore or any capital letter
        Random r = new Random();
        int fChar = r.nextInt(27);
        char firstChar = (fChar == 0 ? '_':(char)(fChar + 64));
        String randomConstant = randomConstantName(MAX_STRING_LENGTH,1);
        if(randomConstant.startsWith("'"))
            randomConstant = randomConstant.substring(1);
        if(randomConstant.endsWith("'"))
            randomConstant = randomConstant.substring(0,randomConstant.length()-1);
        return firstChar + randomConstant;
    }
    
    public String randomConstantName(int maxLength, int constraint)
    {
        Random r = new Random();
        double type = r.nextDouble();
        int length = (maxLength == 0 ? 0:r.nextInt(maxLength)) + 1;
        if(constraint == 0)
            type = 0;
        if(constraint == 1)
            type = 1;
        if(type <= 0.5)
        {
            long mult = 1;
            for(int i=1;i<=length;i++)
                mult = mult * 10;
            return Integer.toString((int) (r.nextDouble() * mult));
        }
        
        // Just deal with strings below for now. We can extend this to include lists,
        // strings guarded by quotations, and so on
        char chars[] = new char[length];
        chars[0] = (char) (r.nextInt(26) + 97);
        for(int i=2;i<=length;i++)
            chars[i-1] = (char) (r.nextInt(26) + 97);
        String schars = new String(chars);
        Query builtInTest = new Query("predicate_property(" + schars + ",built_in)");
        if(builtInTest.hasSolution())
            schars = "'" + schars + "'";
        return schars;
    }
    
    /* This method will typically be called from a Panoply component (most likely the PolicyEngine)
     * and we use PolicyEngine.addStatement(...) to add policies.
     */
    public String[] injectRandomDatabase(int size)
    {
        Random r = new Random();
        if(size < 0)
            size = r.nextInt(10000) + 1;
        String[] policies = new String[size];
        System.out.println("\nINJECTING " + size + " POLICIES\n");
        int injCount = 0;
        for(int i=0;i<size;i++)
        {
            policies[i] = randomPolicyStatement(8,5);
            if(!(new Query(policies[i])).hasSolution())
            {
                (new Query("assert((" + policies[i] + "))")).oneSolution();
                injCount++;
            }
        }
        System.out.println("\nINJECTED " + injCount + " POLICIES\n");
        return policies;
    }
    
    /* This method will typically be called from a Panoply component (most likely the PolicyEngine)
     * and we use PolicyEngine.addStatement(...) to add policies.
     */
    public String[] injectRandomDatabase(String predName, int size)
    {
        Random r = new Random();
        if(size < 0)
            size = r.nextInt(10000) + 1;
        String[] policies = new String[size];
        System.out.println("\nINJECTING " + size + " POLICIES\n");
        int injCount = 0;
        for(int i=0;i<size;i++)
        {
            policies[i] = randomPolicyStatement(predName);
            if(!(new Query(policies[i])).hasSolution())
            {
                (new Query("assert((" + policies[i] + "))")).oneSolution();
                injCount++;
            }
        }
        System.out.println("\nINJECTED " + injCount + " POLICIES\n");
        return policies;
    }
    
    void testSize(int origSize)
    {
        int size;
        if(origSize < 0)
            size = 1;
        else
            size = origSize;
        int count = 0;
        Random r = new Random();
        while(true)
        {
            int queryPol = r.nextInt(size);
            String queryPolicy = "";
            for(int i=0;i<size;i++)
            {
                //System.out.println(randomConstantName(MAX_CONSTANT_LENGTH));
                //System.out.println(randomPolicyStatement(8,5));
                //System.out.println(randomPolicyStatement("possess"));
                String policy = randomPolicyStatement(8,5);
                //(new Query("catch(assert((" + policy + ")),ET,fail)")).oneSolution();
                (new Query("assert((" + policy + "))")).oneSolution();
                if(i == queryPol)
                    queryPolicy = policy;
            }
            Compound c = (Compound) Util.textToTerm(queryPolicy);
            String cname;
            if(c.name().equals(":-"))
                cname = c.arg(1).toString();
            else
                cname = queryPolicy;
            String qc = cname;
            long time1 = System.nanoTime();
            (new Query(qc)).oneSolution();
            long time2 = System.nanoTime();
            long tdiff = time2-time1;
            System.out.println(size + " " + tdiff);
            size = size*2;
            count++;
            if(count == 17)
                break;
            if(origSize > 0)
                break;
        }
    }
    
    void testPosition(int size)
    {
        int count = 0;
        int qcnt = 0;
        String queries[] = new String[10];
        for(int i=0;i<size;i++)
        {
            String policy = randomPolicyStatement(8,5);
            (new Query("assert((" + policy + "))")).oneSolution();
            if(i == count || (i == size-1 && qcnt < 10))
            {
                queries[qcnt++] = new String(policy);
                count+= size/10;
            }
        }
        Random r = new Random();
        count = 0;
        for(int i=0;i<qcnt;i++)
        {
            String queryPolicy = queries[i];
            Compound c = (Compound) Util.textToTerm(queryPolicy);
            String cname;
            if(c.name().equals(":-"))
                cname = c.arg(1).toString();
            else
                cname = queryPolicy;
            String qc = cname;
            long time1 = System.nanoTime();
            (new Query(qc)).oneSolution();
            long time2 = System.nanoTime();
            long tdiff = time2-time1;
            System.out.println(size + " " + count + " " + tdiff);
            count+= size/10;
        }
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
            if(args[0].equals("0"))
                dg.testSize(size);
            else
                dg.testPosition(size);
        }
    }
}