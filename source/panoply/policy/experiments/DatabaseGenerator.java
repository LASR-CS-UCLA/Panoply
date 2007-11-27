package panoply.policy.experiments;

import java.util.Random;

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
        int arity = r.nextInt(maxPredicateArity);
        String s = randomPredicateName();
        (new Query("dynamic(" + s + "/" + arity + ")")).oneSolution();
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
        (new Query("catch(dynamic(" + s + "/" + arity + "),ETrap,fail)")).oneSolution();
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
        return firstChar + randomConstant;
    }
    
    public String randomConstantName(int maxLength, int constraint)
    {
        Random r = new Random();
        double type = r.nextDouble();
        int length = r.nextInt(maxLength) + 1;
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
        return new String(chars);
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
        Random r = new Random();
        int size = r.nextInt(100);
        if(args.length > 0)
            size = Integer.parseInt(args[0]);
        int queryPol = r.nextInt(size);
        String queryPolicy = "";
        DatabaseGenerator dg = new DatabaseGenerator();
        for(int i=0;i<size;i++)
        {
            //System.out.println(dg.randomConstantName(MAX_CONSTANT_LENGTH));
            //System.out.println(dg.randomPolicyStatement(8,5));
            //System.out.println(dg.randomPolicyStatement("possess"));
            String policy = dg.randomPolicyStatement(8,5);
            (new Query("catch(assert((" + policy + ")),ET,fail)")).oneSolution();
            if(i == queryPol)
                queryPolicy = policy;
        }
        Compound c = (Compound) Util.textToTerm(queryPolicy);
        String cname = c.arg(1).toString();
        //String qc = "catch((" + cname + "),ErrorTrap,fail)";
        String qc = cname;
        long time1 = System.currentTimeMillis();
        (new Query(qc)).oneSolution();
        long time2 = System.currentTimeMillis();
        System.out.println("------------\n" + (time2-time1) + "msec\n-------------");
    }

}
