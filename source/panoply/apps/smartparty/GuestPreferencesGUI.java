/**
 * 
 */
package panoply.apps.smartparty;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.RandomAccessFile;
import java.io.StringReader;
import java.util.Calendar;
import java.util.Date;
import java.util.Vector;
import java.util.concurrent.LinkedBlockingQueue;

import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.html.HTMLDocument;
import javax.swing.text.html.HTMLEditorKit;

import org.farng.mp3.MP3File;
import org.farng.mp3.TagConstant;
import org.farng.mp3.TagException;
import org.farng.mp3.TagNotFoundException;
import org.farng.mp3.filename.FilenameTag;
import org.farng.mp3.filename.FilenameTagBuilder;
import org.farng.mp3.id3.AbstractID3;
import org.farng.mp3.id3.AbstractID3v2;
import org.farng.mp3.id3.ID3v1;
import org.farng.mp3.id3.ID3v2_2;
import org.farng.mp3.id3.ID3v2_3;
import org.farng.mp3.id3.ID3v2_4;

import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.RegistryEvent;
import panoply.sphere.SphereApp;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;

/**
 * @author vrama
 * This application is launched when a 'NEW' guest (or demo guest) comes in, and wants to manually select preferences.
 * The media information stored on the local device sphere is first collected and presented in a suitable form for the
 * guest to select.
 * After this is done, functionality will be added to get similar info from the smart party master in order to present
 * the guest with a wider selection of choices.
 * The current status (characteristics of music being played) is also displayed in some suitable form for the guest to
 * inspect, monitor, and observe changes triggered by their preferences.
 */
public class GuestPreferencesGUI extends SphereApp implements Runnable
{
    static String ModuleName = "GuestPreferencesGUI";
    JFrame prefIface;
    String currSong = "UnknownSong";
    String currGenre = "UnknownGenre";
    String currTone = "UnknownMood";
    String view = "";
    JTextPane currMusicText = null;
    HTMLEditorKit cmtkit = null;
    HTMLDocument cmtdoc = null;
    LinkedBlockingQueue eventQueue;
    Vector<MediaMetaData> metaData = new Vector<MediaMetaData>(0,1);
    
    /**
     * 
     */
    public GuestPreferencesGUI()
    {
        super();
        eventQueue = new LinkedBlockingQueue();
        setAppName("GuestsPreferencesGUI");
        initialize(this);
        EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(), getUserInterest());        
        sendMyEvent(new RegistryEvent(ed));
		new Thread(this).start();
		init();
    }

    public void init()
    {
        prefIface = new JFrame("Party Music: View and Preferences");
        prefIface.setSize(new Dimension(900,600));
        prefIface.setLayout(new GridLayout(2,1));
        JPanel currMusic = new JPanel();
        currMusicText = new JTextPane();
        currMusicText.setEditable(false);
        currMusicText.setBackground(Color.LIGHT_GRAY);
        try
        {
            currMusicText.setContentType("text/html");
            currMusicText.setEditorKit(new HTMLEditorKit());
            cmtkit = (HTMLEditorKit) currMusicText.getEditorKit();
            cmtdoc = (HTMLDocument) currMusicText.getDocument();
            view = viewLabel(currSong,currGenre,currTone);
            StringReader reader = new StringReader(view);
            cmtkit.read(reader, cmtdoc, 0);
            currMusicText.repaint();
        } catch(BadLocationException ble) {
            ble.printStackTrace();
        } catch(IOException ioe) {
            ioe.printStackTrace();
        }
        currMusic.setBackground(Color.WHITE);
        currMusic.add(currMusicText);
        prefIface.add(currMusic);
        
        // Pick out music characteristics stored locally
        loadMetaData();
        Vector songs = new Vector(0,1);
        Vector singers = new Vector(0,1);
        Vector genres = new Vector(0,1);
        Vector periods = new Vector(0,1);
        Vector tones = new Vector(0,1);
        for(int i=0;i<metaData.size();i++)
        {
            MediaMetaData mmd = (MediaMetaData) metaData.elementAt(i);
            songs.addElement(mmd.name);
            singers.addElement(mmd.singer);
            genres.addElement(mmd.genre);
            periods.addElement(mmd.period);
            tones.addElement(mmd.tone);
        }
        JPanel lowerp = new JPanel();
        lowerp.setLayout(new GridLayout(1,5));
        JPanel songp = new JPanel();
        JList songChoice = new JList(songs);
        songp.add(songChoice);
        JPanel singerp = new JPanel();
        JList singerChoice = new JList(singers);
        singerp.add(singerChoice);
        JPanel genrep = new JPanel();
        JList genreChoice = new JList(genres);
        genrep.add(genreChoice);
        JPanel periodp = new JPanel();
        JList periodChoice = new JList(periods);
        periodp.add(periodChoice);
        JPanel tonep = new JPanel();
        JList toneChoice = new JList(tones);
        tonep.add(toneChoice);
        lowerp.add(songp);
        lowerp.add(singerp);
        lowerp.add(genrep);
        lowerp.add(periodp);
        lowerp.add(tonep);
        prefIface.add(lowerp);
        // Get what the party's main repository has.
        // Multiple panels indicating options available to the user.
        prefIface.pack();
        prefIface.setVisible(true);
		
		
    }
    
    private String viewLabel(String song, String genre, String tone)
    {
        return "<h2><font color=\"brown\">Currently playing</font> <font color=\"blue\"><i>" + song
        + " </i></font><font color=\"brown\">of </font><font color=\"red\"><i>" + genre +
        " </i></font><font color=\"brown\">genre, in a</font><font color=\"purple\"><i> " + tone +
        " </i></font><font color=\"brown\">tone</font></h2>";
    }
    
    public int [] getEventInterest()
    {
        return new int[] {EventType.APPLICATION};
    }
    
    public String[] getUserInterest()
    {
        return new String[]{"MediaView"};   // REQUEST & RESPONSE, for state of the currently playing media.
    }
    
    public void queueEvent(Event evt)
    {
		System.out.println("Got event " + evt);
        synchronized(eventQueue)
        {
            eventQueue.offer(evt);
            eventQueue.notifyAll();
        }
    }
    
    private void loadMetaData()
    {
        String mediaDir = SpherePrefs.getProperty("MediaDir","MediaDir");
        File mediaDirFile = new File(mediaDir);
        if(!mediaDirFile.isDirectory()) {
            System.err.println(mediaDirFile + " is not a directory! Exiting...");
            System.exit(1);
        }
        String files[] = mediaDirFile.list();
        for(int i=0;i<files.length;i++)
        {
            if(files[i].endsWith(".mp3"))   // Only handling mp3 files for now
            {
                MediaMetaData mmd = null;
                try{
                    RandomAccessFile far = new RandomAccessFile(mediaDir + "/" + files[i],"r");
                    MP3File mp3f = new MP3File(mediaDir + "/" + files[i]);
                    AbstractID3 mid = null;
                    if(mp3f.hasID3v1Tag())
                    {
                        mid = new ID3v1(far);
                        if(Debug.on)
                            Debug.println(ModuleName,Debug.MOREINFO,"ID3v1 tag found in file: " + files[i]);
                    } else if(mp3f.hasID3v2Tag())
                    {
                        try{
                            mid = new ID3v2_2(far);
                            if(Debug.on)
                                Debug.println(ModuleName,Debug.MOREINFO,"ID3v2.2 tag found in file: " + files[i]);
                        } catch(TagNotFoundException tnfe) {
                            try{
                                mid = new ID3v2_3(far);
                                if(Debug.on)
                                    Debug.println(ModuleName,Debug.MOREINFO,"ID3v2.3 tag found in file: " + files[i]);
                            } catch(TagNotFoundException tne) {
                                try{
                                    mid = new ID3v2_4(far);
                                    if(Debug.on)
                                        Debug.println(ModuleName,Debug.MOREINFO,"ID3v2.4 tag found in file: " + files[i]);
                                } catch(TagNotFoundException tfe) {
                                }
                            }
                        }
                    } else throw new TagException();
                    if(mid == null)
                        throw new TagException();
                    String name = mid.getSongTitle();
                    if(mid.getAlbumTitle() != null && !mid.getAlbumTitle().equals(""))
                        name = name + " (" + mid.getAlbumTitle() + ")";
                    if(mid.getSongGenre().equals("-1"))
                        mid.setSongGenre("7");
                    String genre = mid.getSongGenre();
                    if(genre == null || genre.equals("") || genre.equals("-1"))
                    {
                        byte[] b = new byte[1];
                        b[0] = 12;
                        genre = new String(b);
                    }
                    Object gen = TagConstant.genreIdToString.get(genre);
                    if(gen == null)
                        genre = "Other";
                    String singer = mid.getLeadArtist();
                    String per = mid.getYearReleased();
                    if(per == null || !(per.length() == 4))
                        per = Integer.toString(Calendar.getInstance().get(Calendar.YEAR));
                    String period = per.substring(0,per.length()-1) + "0";
                    String tone = mid.getSongComment();
                    mmd = new MediaMetaData(files[i],name,singer,genre,period,tone);
                    //System.out.println(i + "\n" + name + "\n" + singer + "\n" + genre + "\n" + period + "\n" + tone);
                    metaData.addElement(mmd);
                    far.close();
                } catch(TagException te) {
                    if(Debug.on)
                        Debug.println(ModuleName,Debug.MOREINFO,"No valid ID3 tag found in file: " + files[i]);
                    mmd = new MediaMetaData(files[i],false);
                    metaData.addElement(mmd);
                } catch(FileNotFoundException fnfe) {
                    fnfe.printStackTrace();
                } catch(IOException ioe) {
                    ioe.printStackTrace();
                }
            }
        }
    }
    
    public void run()
    {
        Event mevt = new Event(new EventType(EventType.APPLICATION),new EventSubType(EventSubType.REQUEST));
        mevt.setUserType(SmartPartyLocationApplication.mediaView);
        sendMyEvent(mevt);
        while(true)
        {
            Event evt = (Event) eventQueue.poll();
            if(evt == null)
            { //nothing in the queue
                try {
                    synchronized(eventQueue) {
                        eventQueue.wait();
                    }
                } catch (InterruptedException e) {} 
                continue;
            } else
            {
                if(evt.getTypeVal() == EventType.APPLICATION && evt.getSubTypeVal() == EventSubType.UPDATE)
                {
                    try
                    {
                        MediaMetaData mmd = (MediaMetaData) evt.getAttachment();
						if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Got MediaView update: " + mmd);
                        currSong = mmd.name;
                        currGenre = mmd.genre + ":" + mmd.period;
                        currTone = mmd.tone;
                        view = viewLabel(currSong,currGenre,currTone);
                        currMusicText.setContentType("text/html");
                        currMusicText.setEditorKit(new HTMLEditorKit());
                        cmtkit = (HTMLEditorKit) currMusicText.getEditorKit();
                        cmtdoc = (HTMLDocument) currMusicText.getDocument();
                        view = viewLabel(currSong,currGenre,currTone);
                        StringReader reader = new StringReader(view);
                        cmtkit.read(reader, cmtdoc, 0);
                        currMusicText.repaint();
                    } catch(BadLocationException ble) {
                        ble.printStackTrace();
                    } catch(IOException ioe) {
                        ioe.printStackTrace();
                    }
                }
            }
        }
    }
    
    public static void main(String args[])
    {
        GuestPreferencesGUI gfui = new GuestPreferencesGUI();
    }
}
