/**
 * 
 */
package panoply.policy.experiments;

import java.util.Random;

import jpl.Compound;
import jpl.Query;
import jpl.Util;

/**
 * @author vrama
 *
 */
class DatabaseTests
{
    RandomizedFunctions rf;
    
    DatabaseTests(RandomizedFunctions rfunc)
    {
        rf = rfunc;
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
                String policy = rf.randomPolicyStatement(8,5);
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
            String policy = rf.randomPolicyStatement(8,5);
            (new Query("assert((" + policy + "))")).oneSolution();
            if(i == count || (i == size-1 && qcnt < 10))
            {
                queries[qcnt++] = new String(policy);
                count+= size/10;
            }
        }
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
            policies[i] = rf.randomPolicyStatement(8,5);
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
            policies[i] = rf.randomPolicyStatement(predName);
            if(!(new Query(policies[i])).hasSolution())
            {
                (new Query("assert((" + policies[i] + "))")).oneSolution();
                injCount++;
            }
        }
        System.out.println("\nINJECTED " + injCount + " POLICIES\n");
        return policies;
    }
    
    public void addPredicatesToDatabase()
    {
        // COMPLETELY RANDOM SET OF PREDICATES
       injectRandomDatabase(-1);
        
        // ADD 'member' predicates except completely trivial ones
        injectRandomDatabase("member",10000);
        (new Query("retract(member(M))")).oneSolution();
    }
}
