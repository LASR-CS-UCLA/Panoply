/* Class serves purely as a store for different types of IDs.
 * 
 * @author vrama
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */

package panoply.policy;

import panoply.sphere.Sphere;

public class Constants
{
    public static final int UNDEFINED = 0;
	public static final int SPHERE = 1;
    public static final int MODULE = 2;     // A local module, not an external sphere
    public static final int APPLICATION = 3;     // A sphere application
    public static final String typeName[] = {"UNDEFINED", "SPHERE", "MODULE", "APPLICATION"};
    public static final String DELIM = " ;; ";
    public static final String SPHEREVAR = "SphereName";
    public static final int startUniqueRequestIDCount = 0;
    public static final int startUniqueOfferIDCount = 0;
    public static final int startUniqueRenegotiationRequestIDCount = 20000;
    public static final long NEGLOCALTIMEOUT = 25000;   // 25 seconds
    public static final long NEGREMOTETIMEOUT = (NEGLOCALTIMEOUT + 10000)/1000;   // 35 seconds
    public static final boolean applyHeuristicInController = false;
    
    public static String getIDType(int val)
    {
        if(val<0 || val > typeName.length)
            return typeName[0];
        else
            return typeName[val];
    }
}
