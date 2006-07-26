/**
 * 
 */
package panoply.apps.smartparty;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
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
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.Vector;
import java.util.concurrent.LinkedBlockingQueue;

import javax.swing.*;
import javax.swing.border.BevelBorder;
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
    JPanel lowerp;
    JList songChoice;
    JScrollPane songpane;
    JPanel songp;
    JList singerChoice;
    JList genreChoice;
    JList periodChoice;
    JSlider js;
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
        prefIface.setPreferredSize(new Dimension(1250,600));
        //prefIface.setLayout(new GridLayout(2,1));
        prefIface.setLayout(new BorderLayout());
        JPanel currMusic = new JPanel(true);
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
        currMusic.setBorder(BorderFactory.createEmptyBorder(10,5,20,5));
        prefIface.add(currMusic,BorderLayout.PAGE_START);
        JPanel levelKey = new JPanel(true);
        levelKey.setLayout(new BorderLayout());
        JLabel lap1 = new JLabel("Love It");
        lap1.setForeground(new Color(60,60,60));
        lap1.setFont(new Font(null,Font.BOLD,12));
        JPanel lp1 = new JPanel(true);
        lp1.setBackground(new Color(180,150,150));
        JLabel lap2 = new JLabel("Like It");
        lap2.setForeground(new Color(60,60,60));
        lap2.setFont(new Font(null,Font.BOLD,12));
        JPanel lp2 = new JPanel(true);
        lp2.setBackground(new Color(200,170,170));
        JLabel lap3 = new JLabel("No Opinion");
        lap3.setForeground(new Color(60,60,60));
        lap3.setFont(new Font(null,Font.BOLD,12));
        JPanel lp3 = new JPanel(true);
        lp3.setBackground(new Color(220,190,190));
        JLabel lap4 = new JLabel("Hate It");
        lap4.setForeground(new Color(60,60,60));
        lap4.setFont(new Font(null,Font.BOLD,12));
        JPanel lp4 = new JPanel(true);
        lp4.setBackground(new Color(240,210,210));
        JPanel labels = new JPanel(true);
        labels.setLayout(new GridLayout(4,1));
        labels.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
        labels.add(lap1);
        labels.add(lap2);
        labels.add(lap3);
        labels.add(lap4);
        JPanel colors = new JPanel(true);
        colors.setLayout(new GridLayout(4,1));
        colors.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
        colors.add(lp1);
        colors.add(lp2);
        colors.add(lp3);
        colors.add(lp4);
        levelKey.add(labels,BorderLayout.WEST);
        levelKey.add(colors,BorderLayout.EAST);
        prefIface.add(levelKey,BorderLayout.WEST);
        
        // Pick out music characteristics stored locally
        loadMetaData();
        Vector songs = new Vector(0,1);
        Vector singers = new Vector(0,1);
        Vector genres = new Vector(0,1);
        Vector periods = new Vector(0,1);
        Vector tones = new Vector(0,1);
        for(int i=0;i<metaData.size();i++)
        {
            MediaMetaData mmd = metaData.elementAt(i);
            if(!songs.contains(mmd.name) && !mmd.name.trim().equals(""))
                songs.addElement(mmd.name);
            if(!singers.contains(mmd.singer) && !mmd.singer.trim().equals(""))
                singers.addElement(mmd.singer);
            if(!genres.contains(mmd.genre) && !mmd.genre.trim().equals(""))
                genres.addElement(mmd.genre);
            if(!periods.contains(mmd.period) && !mmd.period.trim().equals(""))
                periods.addElement(mmd.period);
            if(!tones.contains(mmd.tone) && !mmd.tone.trim().equals(""))
                tones.addElement(mmd.tone);
        }
        lowerp = new JPanel(true);
        lowerp.setLayout(new GridLayout(1,5));
        songp = new JPanel(true);
        songp.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
        songp.setLayout(new BorderLayout());
        JLabel songl = new JLabel("Set Song Preferences:");
        songl.setForeground(new Color(166,42,42));
        songl.setFont(new Font(null,Font.BOLD,15));
        songl.setBorder(BorderFactory.createEmptyBorder(0,2,5,2));
        songp.add(songl,BorderLayout.PAGE_START);
        songChoice = new JList(songs);
        songpane = new JScrollPane(songChoice,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        songpane.setBorder(BorderFactory.createBevelBorder(1));
        songp.add(songpane,BorderLayout.CENTER);
        JPanel songButtons = new JPanel(true);
        JButton songmup = new JButton(new ImageIcon("resources/up_arrow_small.png"));
        songmup.setPreferredSize(new Dimension(25,25));
        songmup.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                int[] selections = songChoice.getSelectedIndices();
                Vector elements = new Vector(0,1);
                ListModel lm = songChoice.getModel();
                for(int i=0;i<lm.getSize();i++)
                {
                    Object elem = lm.getElementAt(i);
                    elements.addElement(elem);
                }
                for(int i=0;i<selections.length;i++)
                {
                    if(selections[i] > 0)
                    {
                        Object selem = elements.remove(selections[i]);
                        elements.insertElementAt(selem,selections[i]-1);
                    }
                }
                /*songChoice = new JList(elements);
                songpane = new JScrollPane(songChoice,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                        JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
                songpane.setBorder(BorderFactory.createBevelBorder(1));*/
            }
        });
        JButton songmdown = new JButton(new ImageIcon("resources/down_arrow_small.png"));
        songmdown.setPreferredSize(new Dimension(25,25));
        JButton songlup = new JButton(new ImageIcon("resources/level_up_small.png"));
        songlup.setPreferredSize(new Dimension(25,25));
        JButton songldown = new JButton(new ImageIcon("resources/level_down_small.png"));
        songldown.setPreferredSize(new Dimension(25,25));
        songButtons.add(songmup);
        songButtons.add(songmdown);
        songButtons.add(songlup);
        songButtons.add(songldown);
        songp.add(songButtons,BorderLayout.PAGE_END);
        JPanel singerp = new JPanel(true);
        singerp.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
        singerp.setLayout(new BorderLayout());
        JLabel singerl = new JLabel("Set Singer Preferences:");
        singerl.setForeground(new Color(166,42,42));
        singerl.setFont(new Font(null,Font.BOLD,15));
        singerl.setBorder(BorderFactory.createEmptyBorder(0,2,5,2));
        singerp.add(singerl,BorderLayout.PAGE_START);
        singerChoice = new JList(singers);
        JScrollPane singerpane = new JScrollPane(singerChoice,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        singerpane.setBorder(BorderFactory.createBevelBorder(1));
        singerp.add(singerpane,BorderLayout.CENTER);
        JPanel singerButtons = new JPanel(true);
        JButton singermup = new JButton(new ImageIcon("resources/up_arrow_small.png"));
        singermup.setPreferredSize(new Dimension(25,25));
        JButton singermdown = new JButton(new ImageIcon("resources/down_arrow_small.png"));
        singermdown.setPreferredSize(new Dimension(25,25));
        JButton singerlup = new JButton(new ImageIcon("resources/level_up_small.png"));
        singerlup.setPreferredSize(new Dimension(25,25));
        JButton singerldown = new JButton(new ImageIcon("resources/level_down_small.png"));
        singerldown.setPreferredSize(new Dimension(25,25));
        singerButtons.add(singermup);
        singerButtons.add(singermdown);
        singerButtons.add(singerlup);
        singerButtons.add(singerldown);
        singerp.add(singerButtons,BorderLayout.PAGE_END);
        JPanel genrep = new JPanel(true);
        genrep.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
        genrep.setLayout(new BorderLayout());
        JLabel genrel = new JLabel("Set Genre Preferences:");
        genrel.setForeground(new Color(166,42,42));
        genrel.setFont(new Font(null,Font.BOLD,15));
        genrel.setBorder(BorderFactory.createEmptyBorder(0,2,5,2));
        genrep.add(genrel,BorderLayout.PAGE_START);
        genreChoice = new JList(genres);
        JScrollPane genrepane = new JScrollPane(genreChoice,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        genrepane.setBorder(BorderFactory.createBevelBorder(1));
        genrep.add(genrepane);
        JPanel genreButtons = new JPanel(true);
        JButton genremup = new JButton(new ImageIcon("resources/up_arrow_small.png"));
        genremup.setPreferredSize(new Dimension(25,25));
        JButton genremdown = new JButton(new ImageIcon("resources/down_arrow_small.png"));
        genremdown.setPreferredSize(new Dimension(25,25));
        JButton genrelup = new JButton(new ImageIcon("resources/level_up_small.png"));
        genrelup.setPreferredSize(new Dimension(25,25));
        JButton genreldown = new JButton(new ImageIcon("resources/level_down_small.png"));
        genreldown.setPreferredSize(new Dimension(25,25));
        genreButtons.add(genremup);
        genreButtons.add(genremdown);
        genreButtons.add(genrelup);
        genreButtons.add(genreldown);
        genrep.add(genreButtons,BorderLayout.PAGE_END);
        JPanel periodp = new JPanel(true);
        periodp.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
        periodp.setLayout(new BorderLayout());
        JLabel periodl = new JLabel("Set Period Preferences:");
        periodl.setForeground(new Color(166,42,42));
        periodl.setFont(new Font(null,Font.BOLD,15));
        periodl.setBorder(BorderFactory.createEmptyBorder(0,2,5,2));
        periodp.add(periodl,BorderLayout.PAGE_START);
        periodChoice = new JList(periods);
        JScrollPane periodpane = new JScrollPane(periodChoice,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        periodpane.setBorder(BorderFactory.createBevelBorder(1));
        periodp.add(periodpane);
        JPanel periodButtons = new JPanel(true);
        JButton periodmup = new JButton(new ImageIcon("resources/up_arrow_small.png"));
        periodmup.setPreferredSize(new Dimension(25,25));
        JButton periodmdown = new JButton(new ImageIcon("resources/down_arrow_small.png"));
        periodmdown.setPreferredSize(new Dimension(25,25));
        JButton periodlup = new JButton(new ImageIcon("resources/level_up_small.png"));
        periodlup.setPreferredSize(new Dimension(25,25));
        JButton periodldown = new JButton(new ImageIcon("resources/level_down_small.png"));
        periodldown.setPreferredSize(new Dimension(25,25));
        periodButtons.add(periodmup);
        periodButtons.add(periodmdown);
        periodButtons.add(periodlup);
        periodButtons.add(periodldown);
        periodp.add(periodButtons,BorderLayout.PAGE_END);
        JPanel tonep = new JPanel(true);
        tonep.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
        tonep.setLayout(new BorderLayout());
        JLabel tonel = new JLabel("Set Tone Preferences:");
        tonel.setForeground(new Color(166,42,42));
        tonel.setFont(new Font(null,Font.BOLD,15));
        tonel.setBorder(BorderFactory.createEmptyBorder(0,2,5,2));
        tonep.add(tonel,BorderLayout.PAGE_START);
        /*JList toneChoice = new JList(tones);
        JScrollPane tonepane = new JScrollPane(toneChoice,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        tonepane.setBorder(BorderFactory.createBevelBorder(1));*/
        int totval = 0;
        for(int i=0;i<tones.size();i++)
        {
            String ts = tones.elementAt(i).toString();
            int val = 50;
            try{
                Integer ton = Integer.parseInt(ts);
                totval = totval + ton;
            } catch(NumberFormatException nfe) {
                if(ts.equals("Very Fast"))
                    val = 100;
                else if(ts.equals("Fast"))
                    val = 75;
                else if(ts.equals("Medium"))
                    val = 50;
                else if(ts.equals("Slow"))
                    val = 25;
                else if(ts.equals("Very Slow"))
                    val = 0;
                totval = totval + val;
            }
        }
        js = new JSlider(JSlider.VERTICAL,0,100,totval/tones.size());
        js.setOrientation(JSlider.VERTICAL);
        js.setPaintLabels(true);
        js.setPaintTicks(true);
        Hashtable sld = new Hashtable();
        sld.put(0,new JLabel("Very Slow"));
        sld.put(25,new JLabel("Slow"));
        sld.put(50,new JLabel("Medium"));
        sld.put(75,new JLabel("Fast"));
        sld.put(100,new JLabel("Very Fast"));
        js.setLabelTable(sld);
        js.setLayout(new BorderLayout());
        js.setBorder(BorderFactory.createEmptyBorder(20,5,20,5));
        //tonep.add(tonepane);
        tonep.add(js);
        lowerp.add(songp);
        lowerp.add(singerp);
        lowerp.add(genrep);
        lowerp.add(periodp);
        lowerp.add(tonep);
        prefIface.add(lowerp,BorderLayout.CENTER);
        JPanel playp = new JPanel(true);
        JButton playb = new JButton("Force Play Attempt");
        playp.add(playb);
        prefIface.add(playp,BorderLayout.PAGE_END);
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
                    boolean flagv1 = false;
                    if(mp3f.hasID3v1Tag())
                    {
                        mid = new ID3v1(far);
                        if(Debug.on)
                            Debug.println(ModuleName,Debug.MOREINFO,"ID3v1 tag found in file: " + files[i]);
                        flagv1 = true;
                    }
                    if(mp3f.hasID3v2Tag())
                    {
                        try{
                            mid = new ID3v2_2(far);
                            if(Debug.on)
                                Debug.println(ModuleName,Debug.MOREINFO,"ID3v2.2 tag found in file: " + files[i]);
                        } catch(TagException tnfe) {
                            try{
                                mid = new ID3v2_3(far);
                                if(Debug.on)
                                    Debug.println(ModuleName,Debug.MOREINFO,"ID3v2.3 tag found in file: " + files[i]);
                            } catch(TagException tne) {
                                try{
                                    mid = new ID3v2_4(far);
                                    if(Debug.on)
                                        Debug.println(ModuleName,Debug.MOREINFO,"ID3v2.4 tag found in file: " + files[i]);
                                } catch(TagException tfe) {
                                    if(flagv1)
                                        mid = new ID3v1(far);
                                    else
                                    {
                                        mid = null;
                                        if(Debug.on)
                                            Debug.println(ModuleName,Debug.MOREINFO,"No valid ID3 tag found in file: " + files[i]);
                                    }
                                }
                            }
                        }
                    }
                    if(mid == null)
                        throw new TagException();
                    String name = mid.getSongTitle();
                    if(mid.getAlbumTitle() != null && !mid.getAlbumTitle().equals(""))
                        name = name + " (" + mid.getAlbumTitle() + ")";
                    String genre = mid.getSongGenre();
                    if(genre == null || genre.equals("") || genre.equals("-1"))
                        genre = "Unknown";
                    else
                    {
                        if(genre != null)
                        {
                            if(genre.startsWith("(") && genre.endsWith(")"))
                                genre = genre.substring(1,genre.length()-1);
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
                    String singer = mid.getLeadArtist();
                    String per = mid.getYearReleased();
                    if(per == null || !(per.length() == 4))
                        per = Integer.toString(Calendar.getInstance().get(Calendar.YEAR));
                    String period = per.substring(0,per.length()-1) + "0s";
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
