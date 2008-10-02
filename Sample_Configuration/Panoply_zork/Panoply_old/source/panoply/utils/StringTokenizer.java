/**
 * 
 */
package panoply.utils;

import java.util.NoSuchElementException;

/**
 * @author vrama
 *
 */
public class StringTokenizer {

    String param;
    String delim;
    int position;
    
    /**
     * @param param
     * @param delim
     */
    public StringTokenizer(String par, String del)
    {
        param = par;
        delim = del;
        position = 0;
    }
    
    /**
     * 
     */
    public int countTokens()
    {
        if(param == null)
            throw (new NullPointerException());
        if(position >= param.length())
            return 0;
        int tpos = position;
        int dpos;
        int count = 0;
        while(true)
        {
            dpos = param.indexOf(delim,tpos);
            count++;
            if(dpos == -1)
                break;
            tpos = dpos + delim.length();
        }
        return count;
    }
    
    /**
     *
     */
    public boolean hasMoreTokens()
    {
        if(param != null && position >= param.length())
            return false;
        else
            return true;
    }
    
    /**
     * 
     */
    public String nextToken()
    {
        if(param == null)
            throw (new NullPointerException());
        if(position >= param.length())
            throw (new NoSuchElementException());
        int dpos = param.indexOf(delim,position);
        if(dpos == -1)
            dpos = param.length();
        String ret = param.substring(position,dpos);
        position = dpos + delim.length();
        return ret;
    }
    
    /**
     * @param args
     */
    public static void main(String[] args)
    {
        StringTokenizer st = new StringTokenizer("abcd cdffgtdcd","c");
        int count = 1;
        System.out.println("Number of tokens = " + st.countTokens());
        while(st.hasMoreTokens())
            System.out.println("Token " + (count++) + ": " + st.nextToken() + " ; " + st.countTokens());
        System.out.println("Token " + (count++) + ": " + st.nextToken());
    }

}
