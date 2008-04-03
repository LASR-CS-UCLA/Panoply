/* This file contains a data structure to manage results of queries,
 * for interface to/from the back end policy engine.
 * 
 * @author vrama
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */

package panoply.policy;

import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Vector;

class QueryResult
{
	Hashtable[] result;
	int count;
	
	public QueryResult()
	{
        count = 0;
        result = new Hashtable[0];
	}
	
	public QueryResult(Hashtable[] r, int c)
	{
	    if(r == null)
	        result = null;
	    else
	    {
	        result = new Hashtable[r.length];
			for(int i=0;i<result.length;i++)
				result[i] = (Hashtable) r[i].clone();
	    }
		count = c;
	}
	
    public void add(String key, String val)
    {
        if(count == 0)
        {
            result = new Hashtable[1];
            result[0] = new Hashtable();
            result[0].put(key,val);
            count = 1;
        }
        else
        {
            if(!result[0].containsKey(key))
            {
                for(int i=0;i<count;i++)
                    result[i].put(key,val);
            }
            else
            {
                if(!val.equals(result[0].get(key)))
                {
                    Hashtable app[] = new Hashtable[count];
                    for(int i=0;i<count;i++)
                    {
                        app[i] = (Hashtable) result[i].clone();
                        app[i].remove(key);
                        app[i].put(key,val);
                    }
                    Hashtable[] newres = new Hashtable[2*count];
                    for(int i=0;i<count;i++)
                        newres[i] = (Hashtable) result[i].clone();
                    for(int i=0;i<count;i++)
                        newres[i+count] = (Hashtable) app[i].clone();
                    result = newres;
                    count = 2*count;
                }
            }
        }
    }
    
    public void add(Hashtable h)
    {
        int oldcount = count;
        if(count < 0)
            oldcount = 0;
        Hashtable[] newresult = new Hashtable[oldcount+1];
        for(int i=0;i<oldcount;i++)
            newresult[i] = (Hashtable) result[i].clone();
        newresult[oldcount] = (Hashtable) h.clone();
        result = newresult;
        count = oldcount + 1;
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
        if(count < 0)
            s = "FALSE";
        if(count == 0)
            s = "TRUE";
		for(int i=0;i<count;i++)
		{
			if(s.equals(""))
				s = result[i].toString(); 
			else
				s = s + "\n" + result[i].toString();
		}
		return s;
	}

    public void retainVars(Vector presentVars)
    {
        if(count > 0)
        {
            Vector excludeVars = new Vector(0,1);
            java.util.Enumeration e = result[0].keys();
            while(e.hasMoreElements())
            {
                Object ekey = e.nextElement();
                if(!presentVars.contains(ekey))
                    excludeVars.addElement(ekey);
            }
            int vlen = excludeVars.size();
            for(int i=0;i<count;i++)
            {
                Hashtable h = result[i];
                for(int j=0;j<vlen;j++)
                    h.remove(excludeVars.elementAt(j));
                if(h.isEmpty())
                {
                    result = new Hashtable[0];
                    count = 0;
                    return;
                }
                result[i] = (Hashtable) h.clone();
            }
        }
    }
    
    public QueryResult union(QueryResult qr)
    {
        if(count < 0 || qr.count < 0)
            return new QueryResult(null,-1);
        if(count == 0)
            return qr;
        if(qr.count == 0)
            return this;
        int counter = 0;
        Hashtable[] h = new Hashtable[0];
        for(int i=0;i<result.length;i++)
        {
            Hashtable hi = result[i];
            String si = "";
            Enumeration ei = hi.keys();
            Hashtable ki = new Hashtable();
            while(ei.hasMoreElements())
            {
                Object oi = ei.nextElement();
                ki.put(oi,oi);
                if(si.equals(""))
                    si = oi + "=" + hi.get(oi);
                else
                    si = si + "," + oi + "=" + hi.get(oi);
            }
            for(int j=0;j<qr.result.length;j++)
            {
                Hashtable hj = qr.result[j];
                String sj = "";
                Enumeration ej = hj.keys();
                Hashtable kj = (Hashtable) ki.clone();
                while(ej.hasMoreElements())
                {
                    Object oj = ej.nextElement();
                    kj.put(oj,oj);
                    if(sj.equals(""))
                        sj = oj + "=" + hj.get(oj);
                    else
                        sj = sj + "," + oj + "=" + hj.get(oj);
                }
                String sij = si;
                if(sij.equals(""))
                    sij = sj;
                else if(!sj.equals(""))
                    sij = sij + "," + sj;
                if(sij.equals(""))
                {
                    h = expandArray(h,1);
                    h[counter] = new Hashtable();
                    counter++;
                    continue;
                }
                jpl.Query qh = new jpl.Query(sij);
                if(!qh.hasSolution())
                {
                    qh.close();
                    continue;
                }
                Hashtable hij = qh.oneSolution();
                qh.close();
                Enumeration ke = kj.keys();
                while(ke.hasMoreElements())
                {
                    Object oke = ke.nextElement();
                    kj.put(oke,hij.get(oke));
                }
                h = expandArray(h,1);
                h[counter] = kj;
                counter++;
            }
        }
        if(counter == 0)
            return new QueryResult(null,-1);
        if(h[0].size() == 0)
            return new QueryResult(h,0);
        return new QueryResult(h,counter);
    }
    
    Hashtable[] expandArray(Hashtable[] arr, int expansion)
    {
        Hashtable newarr[] = new Hashtable[arr.length + expansion];
        for(int i=0;i<arr.length;i++)
            newarr[i] = arr[i];
        return newarr;
    }
}
