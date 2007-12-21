/**
 * 
 */
package panoply.policy.experiments;

import java.util.StringTokenizer;

/**
 * @author vrama
 *
 */
class objectPool
{
    // All predicate names specified below will have associated arity in the following syntax:
    // 'predName/Arity'; e.g., "possess/2"
    String[] globalNames = {"sphere/1","localSphereID/1","negotiator/2"};
    String[] requestNames = {"possess/2-3","action/2-5","accessInfo/2","obey/2","access/2-3"};
    String[] stateNames = {"member/1"};
    String[] queryNames = {"location/2"};
    //String[] objectNames = {"voucher/2-5","printer/2"};
    String[] objectNames = {"voucher/1","printer/1","file/1","display/1","door/1"};
    String[] actionNames = {"run","closePort","prohibit","play","open","close"};
    String[] characteristicNames = {"color/2","directory/2","group/2"};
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
