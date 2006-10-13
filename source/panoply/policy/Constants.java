/* Class serves purely as a store for different types of IDs.
 * 
 * @author vrama
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */

package panoply.policy;

class Constants
{
	public static final int SPHERE = 1;
    public static final int MODULE = 2;     // A local module, not an external sphere
    public static final int APPLICATION = 3;     // A sphere application
    public static final String typeName[] = {"SPHERE", "MODULE", "APPLICATION"};
    public static final String DELIM = " ;; ";
    public static final String SPHEREVAR = "SphereName";
    public static final int startUniqueRequestIDCount = 0;
    public static final int startUniqueOfferIDCount = 0;
}
