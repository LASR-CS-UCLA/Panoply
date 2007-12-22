/**
 * 
 */
package panoply.policy.experiments;

import java.util.Hashtable;
import java.util.StringTokenizer;
import java.util.Vector;

/**
 * @author vrama
 *
 */
class objectPool
{
    // All predicate names specified below will have associated arity in the following syntax:
    // 'predName/Arity'; e.g., "possess/2"
    String[] globalNames = {"sphere/1","localSphereID/1","negotiator/2"};
    String[] requestNames = {"accessInfo/2","obey/2","access/2-3","member/1"};
    String[] stateNames = {"possess/1-2","action/2-3","memberIn/1"};
    String[] queryNames = {"location/1"};
    //String[] objectNames = {"voucher/2-5","printer/2"};
    String[] objectNames = {"voucher/1","printer/1","file/1","display/1","door/1"};
    String[] actionNames = {"run","closePort","prohibit","play","open","close"};
    String[] possessionNames = {"diskSpace"};
    String[] characteristicNames = {"type/2","directory/2","group/2","brand/2"};
    String[] constantNames = {"type-color","type-bw","brand-hp4150","brand-hp7100","group-ucla",
            "group-acm","group-ieee"};
    
    String[] union(String[] set1, String[] set2)
    {
        String[] uni = new String[set1.length + set2.length];
        for(int i=0;i<set1.length;i++)
            uni[i] = set1[i];
        for(int i=set1.length;i<set1.length+set2.length;i++)
            uni[i] = set2[i-set1.length];
        return uni;
    }
    
    Hashtable chcMap()
    {
        Hashtable h = new Hashtable();
        int cn = constantNames.length;
        for(int i=0;i<cn;i++)
        {
            StringTokenizer st = new StringTokenizer(constantNames[i],"-");
            String pred = st.nextToken();
            String arg = st.nextToken();
            Vector v = new Vector(0,1);
            if(h.containsKey(pred))
                v = (Vector) h.get(pred);
            v.addElement(arg);
            h.put(pred,v);
        }
        return h;
    }
    
    // CHANGE this to make it relevant to state keywords
    Hashtable stcMap()
    {
        Hashtable h = new Hashtable();
        Vector pv = new Vector(0,1);
        for(int i=0;i<possessionNames.length;i++)
            pv.addElement(possessionNames[i]);
        h.put("possess",pv);
        Vector av = new Vector(0,1);
        for(int i=0;i<actionNames.length;i++)
            av.addElement(actionNames[i]);
        h.put("action",av);
        return h;
    }
    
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
