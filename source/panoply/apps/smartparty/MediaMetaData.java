/**
 * 
 */
package panoply.apps.smartparty;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.io.Serializable;
import java.util.Calendar;

import org.farng.mp3.MP3File;
import org.farng.mp3.TagConstant;
import org.farng.mp3.TagException;
import org.farng.mp3.TagNotFoundException;
import org.farng.mp3.id3.AbstractID3;
import org.farng.mp3.id3.ID3v1;
import org.farng.mp3.id3.ID3v2_2;
import org.farng.mp3.id3.ID3v2_3;
import org.farng.mp3.id3.ID3v2_4;
import analyzer.log.AnalyzerEventParameter;

import panoply.apps.analyzer.event.ParameterName;
import panoply.utils.debug.Debug;

/**
 * @author vrama
 *
 */
public class MediaMetaData implements Serializable
{
    static String ModuleName = "MediaMetaData";
    String filename = "";
    String title = "";
    String album = "";
    String artist = "";
    String genre = "";
    String period = "";
    String tone = "";
    transient String absolutePath = "";	// absolute path is local to us
    
    public MediaMetaData(String fname, boolean checkFile)
    {
        filename = fname;
        String lname = (new File(fname)).getName();
        int idot = lname.lastIndexOf(".");
        if(idot < 0)
            title = lname;
        else
            title = lname.substring(0,idot);
        if(checkFile)
        {
            File f = new File(fname);
            if(!f.exists() || f.isDirectory())
                return;     // If we can't find the file, we don't try to do anything more
            try{
                // Only handling ID3v1 tags for now
                RandomAccessFile far = new RandomAccessFile(fname,"r");
                MP3File mp3f = new MP3File(fname);
                AbstractID3 mid = null;
                boolean flagv1 = false;
                if(mp3f.hasID3v1Tag())
                {
                    mid = new ID3v1(far);
                    flagv1 = true;
                }
                if(mp3f.hasID3v2Tag())
                {
                    try{
                        mid = new ID3v2_2(far);
                    } catch(TagNotFoundException tnfe) {
                        try{
                            mid = new ID3v2_3(far);
                        } catch(TagNotFoundException tne) {
                            try{
                                mid = new ID3v2_4(far);
                            } catch(TagNotFoundException tfe) {
                                if(flagv1)
                                    mid = new ID3v1(far);
                                else
                                    mid = null;
                            }
                        }
                    }
                }
                if(mid == null)
                    throw new TagException();
                title = homogenizeString(mid.getSongTitle());
                if(mid.getAlbumTitle() != null && !mid.getAlbumTitle().equals("")){
                	String album = homogenizeString(mid.getAlbumTitle());
                	//title = title + " (" + album + ")";
                	this.album = album;
                }
                genre = mid.getSongGenre();
                if(genre == null || genre.equals("") || genre.equals("-1"))
                    genre = "Unknown";
                else
                {
                    if(genre != null)
                    {
                        if(genre.startsWith("(") && genre.endsWith(")"))
                            genre = genre.substring(1,genre.length()-1);
                        genre = homogenizeString(genre);
                        Long gval = (long)-1;
                        boolean flag = false;
                        try{
                            gval = Long.parseLong(genre);
                        } catch(NumberFormatException nfe) {flag = true;}
                        Object gen = null;
                        if(flag)
                            gen = TagConstant.genreIdToString.get(genre);
                        else
                            gen = TagConstant.genreIdToString.get(gval);
                        if(gen != null)
                            genre = gen.toString();
                    }
                }
                artist = homogenizeString(mid.getLeadArtist());
                String per = mid.getYearReleased();
                if(per == null || !(per.length() == 4))
                    per = Integer.toString(Calendar.getInstance().get(Calendar.YEAR));
                period = per.substring(0,per.length()-1) + "0s";
                tone = mid.getSongComment();
            } catch(TagException te) {
                if(Debug.on)
                    Debug.println(ModuleName,Debug.MOREINFO,"No valid ID3 tag found in file: " + fname);
            } catch(FileNotFoundException fnfe) {
                fnfe.printStackTrace();
            } catch(IOException ioe) {
                ioe.printStackTrace();
            } catch(StringIndexOutOfBoundsException sioobe) {
            	// one MP3 threw this exception. quick fix. JJS
            	sioobe.printStackTrace();
            } catch(UnsupportedOperationException uoe) {
            	// another threw this one. quick fix. JJS
            	uoe.printStackTrace();
            }
        }
    }
    
    public MediaMetaData(String fname, String n, String s, String g, String p, String t)
    {
        filename = fname;
        title = n;
        artist = s;
        genre = g;
        period = p;
        tone = t;
    }
	
	public String toString() {
		return filename+":"+title+":"+artist+":"+genre+":"+period+":"+tone;
	}

	public static String getModuleName() {
		return ModuleName;
	}

	public String getArtist() {
		return artist;
	}

	public String getFilename() {
		return filename;
	}

	public String getGenre() {
		return genre;
	}

	public String getPeriod() {
		return period;
	}

	public String getTitle() {
		return title;
	}

	public String getTone() {
		return tone;
	}
	@Override
	public boolean equals(Object o) {
		MediaMetaData other = (MediaMetaData) o;
		if(filename.equals(other.filename)) return true;
		else return false;
	}
	
	@Override
	public int hashCode() {
		return filename.hashCode();
	}
	
	/*
	 * fields that were equivalent were not matching
	 * this was because sometimes strings had same content,
	 * but iterating through characters yielded different sequences.
	 * this happened about half the time in my music, depended on file
	 * this function is a hack to return homogenous strings in MediaMetaData objects.
	 */
	public String homogenizeString(String s) {
		if (s != null && s.length() >= 2 && s.charAt(0) == 65533 && s.charAt(1) == 65533){
			s = s.substring(2);
	
			String r = new String();
			for (int i = 0; i < s.toCharArray().length; i += 2)
				r += s.toCharArray()[i];
			return r;
		}
		return s;
	}
	
	/**
	 * NAM NGUYEN
	 * 
	 * @return
	 */
	public AnalyzerEventParameter getAnalyzerEventParameter(){
		AnalyzerEventParameter param = new AnalyzerEventParameter();
		if ((filename!=null) && !filename.isEmpty()){
			param.addSubParameter(new AnalyzerEventParameter(ParameterName.SongName, filename));
		}
		if ((title!=null) && !title.isEmpty()){
			param.addSubParameter(new AnalyzerEventParameter(ParameterName.SongTitle, title));
		}
		if (param.getSubParameterCount()<=0) return null;
		return param;
	}
	
	public void setAbsolutePath(String p){ absolutePath = p; }
	
	public String getAbsolutePath() { return absolutePath; }
	
	/**
	 * Used to create a key for being able to quickly look up songs by artist and title
	 * @param artist
	 * @param title
	 * @return String with artist, title concatentated together, spaces and case removed, leading "the" and "a" removed, trailing ", the" and ", a" removed.
	 */
	static public String generalizeArtistTitle(String artist, String title){
		if (artist == null || title == null) return null;
		
		String a = artist.trim().toLowerCase();
		String t = title.trim().toLowerCase();
		
		if (t.startsWith("a "))
			t = t.substring(2);
		if (t.startsWith("the "))
			t = t.substring(4);
		if (t.endsWith(", a"))
			t = t.substring(0,t.length() - 3);
		if (t.endsWith(", the"))
			t = t.substring(0,t.length() - 5);
	
		if (a.startsWith("a "))
			a = a.substring(2);
		if (a.startsWith("the "))
			a = a.substring(4);
		if (a.endsWith(", a"))
			a = a.substring(0,t.length() - 3);
		if (a.endsWith(", the"))
			a = a.substring(0,t.length() - 5);
		
		// concatenate artist and title
		String cat = a + t;
		String ret = "";
		
		// remove whitespace
		for (int i = 0; i < cat.length(); i++ ){
			if (!Character.isWhitespace(cat.charAt(i))){
				ret += cat.charAt(i);
			}
		}
		System.out.println("MediaMetaData: generalizeArtistTitle: "+ ret);
		
		return ret;
	}
	
}
