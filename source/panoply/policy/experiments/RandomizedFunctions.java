/**
 * 
 */
package panoply.policy.experiments;

import java.util.Hashtable;
import java.util.Random;
import java.util.StringTokenizer;
import java.util.Vector;

import jpl.Compound;
import jpl.Query;
import jpl.Util;

/**
 * @author vrama
 *
 */
class RandomizedFunctions
{
    RandomizedFunctions()
    {
    }
    
    /* Generate a set of 'size' integers whose average corresponds to the parameter 'average'
     */
    int[] generateRandomIntegerSet(int size, int average, int max)
    {
        if(size <= 0)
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

    int[] generateRandomSubset(int max, int num)
    {
        if(max <= 0)
            return new int[0];
        if(num > max)
            num = max;
        Vector v = new Vector(max,0);
        for(int i=0;i<max;i++)
            v.addElement(i);
        Random r = new Random();
        int[] selection = new int[num];
        int count = 0;
        for(int i=0;i<num;i++)
        {
            int sel = r.nextInt(v.size());
            selection[count] = (Integer) v.remove(sel);
            count++;
        }
        return selection;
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
        s = randomPredicate(null,maxPredicateArity);
        Compound c;
        if(size > 0)
        {
            String clause = s + " :- ";
            for(int i=0;i<size;i++)
            {
                String bc = randomPredicate(null,maxPredicateArity);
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
                String bc = randomPredicate(null,maxPredicateArity);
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
    
    public String randomPredicate(String predName, int maxPredicateArity)
    {
        Random r = new Random();
        int arity = maxPredicateArity;
        String s = predName;
        if(predName == null || predName.equals(""))
        {
            s = randomConstantName(DatabaseGenerator.PREDICATE_NAME_LENGTH,1);
            while(true)
            {
                String e = "ERRORTRAPrandomPredicate";
                Query test = new Query("catch(dynamic(" + s + "/" + arity + ")," + e + ",fail)");
                if(test.hasSolution())
                    break;
                s = randomConstantName(DatabaseGenerator.PREDICATE_NAME_LENGTH,1);
            }
        }
        else
        {
            String e = "ERRORTRAPrandomPredicate";
            Query test = new Query("catch(dynamic(" + s + "/" + arity + ")," + e + ",fail)");
            if(!test.hasSolution())
                return null;
        }
        for(int i=0;i<arity;i++)
        {
            double type = r.nextDouble();
            String term = "";
            if(type <= 0.5)
                term = randomVariableName();
            else
                term = randomConstantName(DatabaseGenerator.MAX_CONSTANT_LENGTH,2);
            if(i == 0)
                s = s + "(" + term;
            else
                s = s + "," + term;
        }
        if(arity > 0)
            s = s + ")";
        return s.toString();
    }
    
    public String[] randomPredicates(String predNames[], int maxEach, boolean dummyArgs, boolean maximize)
    {
        Random r = new Random();
        r.setSeed(System.currentTimeMillis());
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
            int max;
            if(maximize)
                max = maxEach;
            else
                max = r.nextInt(maxEach+1);
            if(max <= 0)
                max = 1;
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
                    String term = "";
                    if(dummyArgs)   // We put placeholders in the arguments, to be instantiated later
                        term = "X";
                    else
                    {
                        double type = r.nextDouble();
                        if(type <= 0.5)
                            term = randomVariableName();    // MAKE more deterministic
                        else
                            term = randomConstantName(DatabaseGenerator.MAX_CONSTANT_LENGTH,2);     // MAKE more deterministic
                    }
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

    public String[] randomSelection(String predicates[], int maxEach)
    {
        Random r = new Random();
        int num = predicates.length;
        Vector strings = new Vector(0,1);
        int[] selectedIndices = generateRandomSubset(num,maxEach);
        int nsel = selectedIndices.length;
        for(int j=0;j<nsel;j++)
            strings.addElement(predicates[selectedIndices[j]]);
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
        String randomConstant = randomConstantName(DatabaseGenerator.MAX_VARIABLE_NAME_LENGTH,1);
        if(randomConstant.startsWith("'"))
            randomConstant = randomConstant.substring(1);
        if(randomConstant.endsWith("'"))
            randomConstant = randomConstant.substring(0,randomConstant.length()-1);
        return (firstChar + randomConstant).trim();
    }
    
    public String[] generateRandomVariableNames(int num, String[] excludedStrings)
    {
        String[] varNames = new String[num];
        Hashtable h = new Hashtable();
        if(excludedStrings != null)
        {
            int es = excludedStrings.length;
            for(int i=0;i<es;i++)
                h.put(excludedStrings,"");
        }
        for(int i=0;i<num;i++)
        {
            while(true)
            {
                varNames[i] = randomVariableName();
                if(!h.containsKey(varNames[i]))
                {
                    h.put(varNames[i],"");
                    break;
                }
            }
        }
        return varNames;
    }
    
    public String randomString(int maxLength, boolean fixedLength)
    {
        Random r = new Random();
        int length = (maxLength == 0 ? 1:maxLength);
        if(!fixedLength)
            length = (maxLength == 0 ? 1:r.nextInt(maxLength)) + 1;
        char chars[] = new char[length];
        chars[0] = (char) (r.nextInt(26) + 97);
        for(int i=2;i<=length;i++)
        {
            int ch = r.nextInt(36);
            if(ch < 10)
                chars[i-1] = (char) (ch + 48);
            else
                chars[i-1] = (char) (ch + 87);
        }
        String schars = new String(chars);
        Query builtInTest = new Query("predicate_property(" + schars + ",built_in)");
        if(builtInTest.hasSolution())
            schars = "'" + schars + "'";
        return schars;
    }
    
    public int randomInteger(int maxLength, boolean fixedLength)
    {
        Random r = new Random();
        int length = (maxLength == 0 ? 1:maxLength);
        if(!fixedLength)
            length = (maxLength == 0 ? 1:r.nextInt(maxLength)) + 1;
        long mult = 1;
        for(int i=1;i<=length;i++)
            mult = mult * 10;
        return (int) (r.nextDouble() * mult);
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
    
    public String[] generateUniqueRandomConstantNames(int num, String[] excludedStrings)
    {
        String[] names = new String[num];
        Hashtable h = new Hashtable();
        if(excludedStrings != null)
        {
            int es = excludedStrings.length;
            for(int i=0;i<es;i++)
                h.put(excludedStrings,"");
        }
        for(int i=0;i<num;i++)
        {
            while(true)
            {
                names[i] = randomString(DatabaseGenerator.MAX_CONSTANT_LENGTH,false);
                if(!h.containsKey(names[i]))
                {
                    h.put(names[i],"");
                    break;
                }
            }
        }
        return names;
    }
}
