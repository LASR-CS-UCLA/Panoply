/* This file contains a data structure to manage results of queries,
 * for interface to/from the back end policy engine.
 * 
 * @author vrama
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */

package panoply.policy;

import java.util.Hashtable;

class QueryResult
{
	Hashtable[] result;
	int count;
	
	public QueryResult()
	{
	}
	
	public QueryResult(Hashtable[] r, int c)
	{
	    if(r == null)
	        result = null;
	    else
	    {
	        result = new Hashtable[r.length];
			for(int i=0;i<result.length;i++)
				result[i] = r[i];
	    }
		count = c;
	}
	
    public Hashtable[] first()
    {
        if(count <= 0)
            return null;
        Hashtable h[] = new Hashtable[1];
        h[0] = result[0];
        return h;
    }
    
	public String toString()
	{
		String s = "";
		for(int i=0;i<count;i++)
		{
			if(s.equals(""))
				s = result[i].toString(); 
			else
				s = s + "\n" + result[i].toString();
		}
		return s;
	}
}
