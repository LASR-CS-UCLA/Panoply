/**
 * 
 */
package panoply.apps.smartparty;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.Serializable;
import java.util.Calendar;

import org.farng.mp3.TagConstant;
import org.farng.mp3.TagNotFoundException;
import org.farng.mp3.id3.ID3v1;

import panoply.utils.debug.Debug;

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
        File f = new File(fname);
        if(!f.exists() || f.isDirectory())
            return;     // If we can't find the file, we don't try to do anything more
        try{
            // Only handling ID3v1 tags for now
            ID3v1 mid = new ID3v1(new java.io.RandomAccessFile(fname, "r"));
            name = mid.getSongTitle();
            if(mid.getAlbumTitle() != null && !mid.getAlbumTitle().equals(""))
                name = name + " (" + mid.getAlbumTitle() + ")";
            if(mid.getSongGenre().equals("-1"))
                mid.setSongGenre("7");
            genre = mid.getSongGenre();
            if(genre == null || genre.equals("") || genre.equals("-1"))
            {
                byte[] b = new byte[1];
                b[0] = 12;
                genre = new String(b);
            }
            Object gen = TagConstant.genreIdToString.get(genre);
            if(gen == null)
                genre = "Other";
            singer = mid.getArtist();
            String per = mid.getYearReleased();
            if(per == null || !(per.length() == 4))
                per = Integer.toString(Calendar.getInstance().get(Calendar.YEAR));
            period = per.substring(0,per.length()-1) + "0";
            tone = mid.getComment();
        } catch(TagNotFoundException tnfe) {
            tnfe.printStackTrace();
        } catch(FileNotFoundException fnfe) {
            fnfe.printStackTrace();
        } catch(IOException ioe) {
            ioe.printStackTrace();
        }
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
