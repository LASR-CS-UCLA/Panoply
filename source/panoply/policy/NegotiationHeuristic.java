/**
 * 
 */
package panoply.policy;

/**
 * @author vrama
 *
 */
public class NegotiationHeuristic
{
    String goals[];
    int numGoals;
    
    public NegotiationHeuristic(String[] gl)
    {
        goals = gl.clone();
        numGoals = goals.length;
    }
    
    public boolean compareRequestsReceived(String req1, String req2)
    {
        return true;
    }
}
