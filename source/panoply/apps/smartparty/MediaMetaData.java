/**
 * 
 */
package panoply.apps.smartparty;

import java.io.Serializable;

/**
 * @author vrama
 *
 */
public class MediaMetaData implements Serializable
{
    String filename = "";
    String name = "";
    String singer = "";
    String genre = "";
    String period = "";
    String tone = "";
    
    public MediaMetaData(String fname)
    {
        filename = fname;
        int idot = fname.lastIndexOf(".");
        if(idot < 0)
            name = fname;
        else
            name = fname.substring(0,idot);
    }
    
    public MediaMetaData(String fname, String n, String s, String g, String p, String t)
    {
        filename = fname;
        name = n;
        singer = s;
        genre = g;
        period = p;
        tone = t;
    }
	
	public String toString() {
		return filename+":"+name+":"+singer+":"+genre+":"+period+":"+tone;
	}
}
