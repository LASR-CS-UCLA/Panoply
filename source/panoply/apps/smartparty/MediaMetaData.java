/**
 * 
 */
package panoply.apps.smartparty;

/**
 * @author vrama
 *
 */
public class MediaMetaData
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
}
