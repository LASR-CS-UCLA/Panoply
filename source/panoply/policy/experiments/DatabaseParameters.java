/**
 * 
 */
package panoply.policy.experiments;

/**
 * @author vrama
 *
 */
class DatabaseParameters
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
    
    DatabaseParameters(int ts, int lp, int gp, int apl)
    {
        totalSize = ts;
        localPolicies = lp;
        globalPolicies = gp;
        averagePolicyLength = apl;
    }
}
