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
    static final int MAX_STRING_LENGTH = 10;
    static final int MAX_CONSTANT_LENGTH = 10;
    objectPool pool;
    
    class objectPool
    {
        // All predicate names specified below will have associated arity in the following syntax:
        // 'predName/Arity'; e.g., "possess/2"
        String[] globalNames = {"sphere/1","localSphereID/1","negotiator/2"};
        String[] requestNames = {"possess/2-3","action/2-5","accessInfo/2","obey/2","access/2-3"};
        String[] stateNames = {"member/1"};
        String[] queryNames = {};
        String[] objectNames = {"voucher/2-5","printer/2"};
        String[] actionNames = {"run","closePort","prohibit","play"};
        String[] characteristicNames = {};
        String[] constantNames = {};
        
        String[] req(int num, String poolPredName, String vars[], String cons[])
        {
            boolean present = false;
            int minArity = 0;
            int maxArity = 0;
            for(int i=0;i<requestNames.length;i++)
            {
                StringTokenizer st = new StringTokenizer(requestNames[i],"/-");
                if(!st.hasMoreTokens())
                    return new String[0];
                String predName = st.nextToken();
                if(!predName.equals(poolPredName))
                    continue;
                present = true;
                if(st.hasMoreTokens())
                {
                    minArity = Integer.parseInt(st.nextToken());
                    maxArity = minArity;
                }
                if(st.hasMoreTokens())
                    maxArity = Integer.parseInt(st.nextToken());
                break;
            }
            if(!present)
                return null;
            String preds[] = new String[num];
            return preds;
        }
        
        String[] instantiate(int num, String poolPredName, String vars[], String cons[])
        {
            String preds[];
            preds = req(num,poolPredName,vars,cons);
            if(preds != null)
                return preds;
            return preds;
        }
        
        objectPool()
        {
        }
    }
    
    class databaseParameters
    {
        int totalSize;
        int localPolicies;
        int globalPolicies;
        int averagePolicyLength;
        int requestPolicies;
        int statePolicies;
        int possessionPolicies;
        int actionPolicies;
        int infoPolicies;
        
        databaseParameters(int ts, int lp, int gp, int apl)
        {
            totalSize = ts;
            localPolicies = lp;
            globalPolicies = gp;
            averagePolicyLength = apl;
        }
    }
    
    public DatabaseGenerator()
    {
        pool = new objectPool();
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
    
    public String[] randomPolicyStatements(String[] heads, String[] bodies, int numPols, int avgPolSize)
    {
        Vector strings = new Vector(0,1);
        Random r = new Random();
        int num = numPols/heads.length;
        int rem = numPols % heads.length;
        for(int i=0;i<heads.length;i++)
        {
            String head = heads[i];
            int numSet = (i<rem ? num+1 : num);
            int sizes[] = generateRandomIntegerSet(numSet,avgPolSize,10);
            for(int j=0;j<num;j++)
            {
                int size = (sizes[j] > bodies.length ? bodies.length:sizes[j]);
                String clause = head;
                if(size > 0)
                {
                    clause = head + " :- ";
                    Vector choices = new Vector(bodies.length,0);
                    for(int k=0;k<bodies.length;k++)
                        choices.addElement(bodies[k]);
                    for(int k=0;k<size;k++)
                    {
                        int index = r.nextInt(choices.size());
                        String bc = choices.remove(index).toString();
                        if(k > 0)
                            bc = " , " + bc;
                        clause = clause + bc;
                    }
                }
                strings.addElement(clause);
            }
        }
        int siz = strings.size();
        String s[] = new String[strings.size()];
        for(int i=0;i<siz;i++)
            s[i] = strings.elementAt(i).toString().trim();
        return s;
    }
    
    public String randomPredicate(int maxPredicateArity)
    {
        Random r = new Random();
        int arity = (maxPredicateArity == 0 ? 0:r.nextInt(maxPredicateArity));
        String s = randomPredicateName();
        while(true)
        {
            String e = "ERRORTRAPrandomPredicate";
            Query test = new Query("catch(dynamic(" + s + "/" + arity + ")," + e + ",fail)");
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
        String e = "ERRORTRAPrandomPredicate";
        Query test = new Query("catch(dynamic(" + s + "/" + arity + ")," + e + ",fail)");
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
    
    
    public String[] randomPredicates(String predNames[], int maxEach)
    {
        Random r = new Random();
        int num = predNames.length;
        int minArities[] = new int[num];
        int maxArities[] = new int[num];
        for(int i=0;i<num;i++)
        {
            StringTokenizer st = new StringTokenizer(predNames[i],"/-");
            String name = st.nextToken();
            minArities[i] = 0;
            maxArities[i] = 0;
            predNames[i] = name;
            if(st.hasMoreTokens())
            {
                minArities[i] = Integer.parseInt(st.nextToken());
                maxArities[i] = minArities[i];
                if(st.hasMoreTokens())
                    maxArities[i] = Integer.parseInt(st.nextToken());
            }
        }
        Vector strings = new Vector(0,1);
        for(int j=0;j<num;j++)
        {
            int max = r.nextInt(maxEach+1);
            for(int k=0;k<max;k++)
            {
                int arity = minArities[j];
                if(maxArities[j] > minArities[j])
                    arity = r.nextInt(maxArities[j]-minArities[j]+1) + minArities[j];
                String s = predNames[j];
                String e = "ERRORTRAPrandomPredicates";
                Query test = new Query("catch(dynamic(" + s + "/" + arity + ")," + e + ",fail)");
                if(!test.hasSolution())
                    continue;
                for(int i=0;i<arity;i++)
                {
                    double type = r.nextDouble();
                    String term = "";
                    if(type <= 0.5)
                        term = randomVariableName();    // MAKE more deterministic
                    else
                        term = randomConstantName(MAX_STRING_LENGTH,2);     // MAKE more deterministic
                    if(i == 0)
                        s = s + "(" + term;
                    else
                        s = s + "," + term;
                }
                if(arity > 0)
                    s = s + ")";
                strings.addElement(s);
            }
        }
        int siz = strings.size();
        String[] ret = new String[siz];
        for(int i=0;i<siz;i++)
            ret[i] = strings.elementAt(i).toString().trim();
        return ret;
    }
    
    public String randomVariableName()
    {
        // First character can be underscore or any capital letter
        Random r = new Random();
        int fChar = r.nextInt(27);
        char firstChar = (fChar == 0 ? '_':(char)(fChar + 64));
        String randomConstant = randomConstantName(MAX_VAR_LENGTH,1);
        if(randomConstant.startsWith("'"))
            randomConstant = randomConstant.substring(1);
        if(randomConstant.endsWith("'"))
            randomConstant = randomConstant.substring(0,randomConstant.length()-1);
        return (firstChar + randomConstant).trim();
    }
    
    public String[] generateRandomVariableNames(int num)
    {
        String[] varNames = new String[num];
        for(int i=0;i<num;i++)
        {
            while(true)
            {
                varNames[i] = randomVariableName();
                boolean duplicate = false;
                for(int j=0;j<i;j++)
                    if(varNames[j].equals(varNames[i]))
                    {
                        duplicate = true;
                        break;
                    }
                if(!duplicate)
                    break;
            }
        }
        return varNames;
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
    
    /* Generate a set of 'size' integers whose average corresponds to the parameter 'average'
     */
    int[] generateRandomIntegerSet(int size, int average, int max)
    {
        if(size == 0)
            return new int[0];
        if(size == 1)
            return (new int[]{average});
        Random r = new Random();
        int[] partitions = new int[size-1];
        int[] set = new int[size];
        int curr = 0;
        int total = average * size;
        int left = total;
        for(int i=0;i<size-1;i++)
        {
            int bound = max;
            if(left <= max)
                bound = left-1;
            partitions[i] = r.nextInt(bound) + curr;
            set[i] = partitions[i] - curr;
            curr = partitions[i];
            left = left - set[i];
        }
        int rem = total - partitions[size-2];
        if(rem > max)
            set[size-1] = 0;
        else
        {
            set[size-1] = rem;
            return set;
        }
        while(rem > max)
        {
            // Distribute remaining numbers over the allocated numbers
            for(int i=size-1;i>=0;i--)
            {
                if(set[i] == max)
                    continue;
                int part = r.nextInt(max-set[i]) + 1;
                if(part > rem)
                    part = rem;
                set[i] = set[i] + part;
                rem = rem - part;
                if(rem <= 0)
                    break;
            }
        }
        return set;
    }
    
    int[] generateSet(Random r, int size, double average, int max)
    {
        if(size <= 0)
            return new int[0];
        if(r == null)
            r = new Random();
        int[] set = new int[size];
        if(average <= 0)
        {
            for(int i=0;i<size;i++)
                set[i] = 0;
            return set;
        }
        if(average >= max)
        {
            for(int i=0;i<size;i++)
                set[i] = max;
            return set;
        }
        if(size == 1)
        {
            set[0] = (int) average;
            return set;
        }
        set[0] = r.nextInt(max+1);
        double newavg = (size*average - set[0])/(size-1);
        int[] rest = generateSet(r,size-1,newavg,max);
        for(int i=1;i<size;i++)
            set[i] = rest[i-1];
        return set;
    }
    
    int[] generateRandomSet(Random r, int size, double average, int max)
    {
        int[] set = generateSet(r,size,average,max);
        // SHUFFLE the numbers around
        if(r == null)
            r = new Random();
        Vector olds = new Vector(set.length,0);
        Vector news = new Vector(set.length,0);
        for(int i=0;i<size;i++)
            olds.addElement(set[i]);
        for(int i=0;i<size;i++)
        {
            int index = r.nextInt(olds.size());
            news.addElement(olds.remove(index));
        }
        for(int i=0;i<size;i++)
            set[i] = (Integer)news.elementAt(i);
        return set;
    }

    public void runTests()
    {
        // COMPLETELY RANDOM SET OF PREDICATES
        //injectRandomDatabase(-1);
        
        // ADD 'member' predicates except completely trivial ones
        //injectRandomDatabase("member",10000);
        //(new Query("retract(member(M))")).oneSolution();
        
        int numVars = 30;
        int averagePolicySize = 5;  // Includes 0
        int maxPolicySize = 10;
        int dbSize = 50;
        
        // CREATE a POOL of objects and resources we know about
        objectPool oPool = new objectPool();
        // FIRST, generate a set of variables representing the things we care about, like sphere names,
        //     object names (voucher names, printer types, protocol names, version names, etc.)
        String varNames[] = generateRandomVariableNames(numVars);
        // SECOND, generate constants corresponding to each of the above
        // ADD predicates that establish relationships between these objects
        // ADD dummy predicates that specify dummy characteristics of these objects (including arithmetic
        //     connectives like =,<, etc. for integer arguments)
        String[] groundPredicates = randomPredicates(oPool.objectNames,5);
        for(int i=0;i<groundPredicates.length;i++)
            System.out.println(groundPredicates[i]);
        // ADD a set of policies that govern possessions of these objects, i.e., who can access these,
        //     and to what extent
        // Likewise, generate set of actions.
        // For every predicate, use only a combination of constants and variables generated above
        String[] requestPredicates = randomPredicates(oPool.requestNames,dbSize/oPool.requestNames.length);
        String[] requestPolicies = randomPolicyStatements(requestPredicates,groundPredicates,dbSize,averagePolicySize);
        for(int i=0;i<groundPredicates.length;i++)
            System.out.println(requestPolicies[i]);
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
            int[] set = dg.generateRandomIntegerSet(size,7,10);
            for(int i=0;i<size;i++)
                System.out.print(set[i] + ",");
            System.out.println();
            /*if(args[0].equals("0"))
                dg.testSize(size);
            else
                dg.testPosition(size);*/
        }
        dg.runTests();
    }
}