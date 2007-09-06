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
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.RandomAccessFile;
import java.io.StringReader;
import java.util.Calendar;
import java.util.Date;
import java.util.Dictionary;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.StringTokenizer;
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
import panoply.event.scopes.TypeSeeking;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereHandle;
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
 * 
 * TODO: Fill in code in the methods that get triggered through the two bottom buttons (Discuss with others).
 */
public class GuestPreferencesGUI extends SphereApp implements Runnable
{
    static String ModuleName = "GuestPreferencesGUI";
    static final int DEFAULT_L1 = 0;
    static final int DEFAULT_L2 = 1;
    static final int DEFAULT_L3 = 2;
    JFrame prefIface;
    JFrame jpm = new JFrame("Save");
    JFrame jpu;
    JList songChoice;
    JScrollPane songpane;
    JPanel songp;
    JList singerChoice;
    JScrollPane singerpane;
    JPanel singerp;
    JList genreChoice;
    JScrollPane genrepane;
    JPanel genrep;
    JList periodChoice;
    JScrollPane periodpane;
    JPanel periodp;
    JSlider js;
    String currSong = "UnknownSong";
    String currGenre = "UnknownGenre:UnknownPeriod";
    String currTone = "UnknownTone";
    String defaultLocation = "UnknownLocation";
    String view = "";
    Hashtable locationViews = new Hashtable();
    JTextPane currMusicText = null;
    HTMLEditorKit cmtkit = null;
    HTMLDocument cmtdoc = null;
    LinkedBlockingQueue eventQueue;
    Vector<MediaMetaData> metaData = new Vector<MediaMetaData>(0,1);
    Vector prefMap = new Vector(0,1);
    Hashtable songRatings = new Hashtable();
    Hashtable singerRatings = new Hashtable();
    Hashtable genreRatings = new Hashtable();
    Hashtable periodRatings = new Hashtable();
    Hashtable toneRatings = new Hashtable();
    int level1 = DEFAULT_L1;
    int level2 = DEFAULT_L2;
    int level3 = DEFAULT_L3;
    Color color1 = new Color(250,220,210);
    Color color2 = new Color(200,180,190);
    Color color3 = new Color(160,170,130);
    Color color4 = new Color(110,120,100);
    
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
        defaultLocation = this.getLocalSphereID().getReadablename();
		init();
    }

    class listRender extends JLabel implements ListCellRenderer
    {
        ListModel mod;
        Hashtable ratings;
        
        public listRender(ListModel lm, Hashtable rat)
        {
            mod = lm;
            ratings = rat;
            setOpaque(true);
        }
        
        public JLabel getListCellRendererComponent(JList l, Object o, int in, boolean sel, boolean foc)
        {
            setText(o.toString());
            if(sel)
                setBackground(l.getSelectionBackground());
            else
            {
                int ind = (Integer) ratings.get(o);
                if(ind < level1)
                    setBackground(color4);
                else if(ind < level2)
                    setBackground(color3);
                else if(ind < level3)
                    setBackground(color2);
                else
                    setBackground(color1);
            }
            return this;
        }
    }
    
    boolean higherLevel(int r1, int r2)
    {
        if(r2 < level1)
        {
            if(r1 >= level1)
                return true;
            else
                return false;
        }
        else if(r2 < level2)
        {
            if(r1 >= level2)
                return true;
            else
                return false;
        }
        else if(r2 < level3)
        {
            if(r1 >= level3)
                return true;
            else
                return false;
        }
        else
            return false;
    }
    
    boolean lowerLevel(int r1, int r2)
    {
        if(r2 < level1)
            return false;
        else if(r2 < level2)
        {
            if(r1 < level1)
                return true;
            else
                return false;
        }
        else if(r2 < level3)
        {
            if(r1 < level2)
                return true;
            else
                return false;
        }
        else
        {
            if(r1 < level3)
                return true;
            else
                return false;
        }
    }
    
    void sortByRatings(Vector md, Hashtable rt)
    {
        if(rt.size() != md.size())
            return;
        for(int i=0;i<md.size()-1;i++)
        {
            for(int j=0;j<md.size()-i-1;j++)
            {
                Object o1 = md.elementAt(j);
                Object o2 = md.elementAt(j+1);
                if((Integer)rt.get(o1) < (Integer)rt.get(o2))
                {
                    String tem = new String(md.elementAt(j).toString());
                    md.set(j,new String(md.elementAt(j+1).toString()));
                    md.set(j+1,tem);
                }
            }
        }
    }
    
    void savePreferencesLocally()
    {
        // One way of saving preferences here is to do an average of the ratings for every metadata item.
        String prefDump = "";
        String mediaPrefFile = SpherePrefs.getProperty("MediaPrefs","PanoplyMediaPrefs");
        try{
            FileOutputStream fos = new FileOutputStream(mediaPrefFile,false);
            DataOutputStream dos = new DataOutputStream(fos);
            for(int i=0;i<metaData.size();i++)
            {
                MediaMetaData mmd = (MediaMetaData) metaData.elementAt(i);
                int songRating = (level1 + level2)/2;
                int singerRating = (level1 + level2)/2;
                int genreRating = (level1 + level2)/2;
                int periodRating = (level1 + level2)/2;
                int toneRating = (level1 + level2)/2;
                Object oname = songRatings.get(mmd.title);
                Object osinger = songRatings.get(mmd.title);
                Object ogenre = songRatings.get(mmd.title);
                Object operiod = songRatings.get(mmd.title);
                Object otone = songRatings.get(mmd.title);
                if(oname != null)
                    songRating = (Integer) oname;
                if(osinger != null)
                    singerRating = (Integer) osinger;
                if(ogenre != null)
                    genreRating = (Integer) ogenre;
                if(operiod != null)
                    periodRating = (Integer) operiod;
                if(otone != null)
                    toneRating = (Integer) otone;
                int averageRating = (songRating + singerRating + genreRating + periodRating + toneRating)/5;
                if(oname == null && osinger == null && ogenre == null && operiod == null && otone == null)
                    averageRating = (Integer) prefMap.elementAt(i);
                prefDump = mmd.filename + ";" + averageRating;
                if(i > 0)
                    prefDump = "\n" + prefDump;
                dos.write(prefDump.getBytes());
            }
        } catch(FileNotFoundException fnfe) {
            fnfe.printStackTrace();
        } catch(IOException ioe) {
            ioe.printStackTrace();
        }
    }
    
    void sendPreferencesToMaster()
    {
        
    }
    
    void sendPrioritySuggestion()
    {
        
    }
    
    public void init()
    {
        String homeDir = SpherePrefs.getProperty("HomeDirectory");
        JFrame.setDefaultLookAndFeelDecorated(true);
        prefIface = new JFrame("Party Music: View and Preferences");
        prefIface.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        prefIface.setPreferredSize(new Dimension(1250,600));
        prefIface.addWindowListener(new WindowListener() {
            public void windowClosing(WindowEvent e)
            {
                jpm.addWindowListener(new WindowListener() {
                    public void windowOpened(WindowEvent e) {}
                    public void windowClosing(WindowEvent e) {}
                    public void windowClosed(WindowEvent e) {}
                    public void windowIconified(WindowEvent e) {}
                    public void windowDeiconified(WindowEvent e) {}
                    public void windowActivated(WindowEvent e) {}
                    public void windowDeactivated(WindowEvent e) {}
                });
                JLabel jl = new JLabel("Save Preferences?"); 
                JButton ok = new JButton("OK");
                ok.addMouseListener(new MouseAdapter() {
                   public void mouseClicked(MouseEvent me)
                   {
                       savePreferencesLocally();
                       jpm.setVisible(false);
                       prefIface.setVisible(false);
                       shutdownSphere();
                       System.exit(0);
                   }
                });
                JButton cancel = new JButton("Cancel");
                cancel.addMouseListener(new MouseAdapter() {
                    public void mouseClicked(MouseEvent me)
                    {
                        jpm.setVisible(false);
                        prefIface.setVisible(false);
                        shutdownSphere();
                        System.exit(0);
                    }
                 });
                jpm.setLayout(new BorderLayout());
                JPanel top = new JPanel();
                top.add(jl);
                jpm.add(top,BorderLayout.CENTER);
                JPanel bot = new JPanel();
                bot.add(ok);
                bot.add(cancel);
                jpm.add(bot,BorderLayout.PAGE_END);
                jpm.pack();
                int posX = (prefIface.getHeight() - 100)/2 + prefIface.getX();
                int posY = (prefIface.getWidth() - 200)/2 + prefIface.getY();
                jpm.setBounds(posY, posX, 200, 100);
                jpm.setVisible(true);
            }
            public void windowClosed(WindowEvent e) {}
            public void windowIconified(WindowEvent e) {}
            public void windowDeiconified(WindowEvent e) {}
            public void windowOpened(WindowEvent e) {}
            public void windowActivated(WindowEvent e) {}
            public void windowDeactivated(WindowEvent e) {}
        });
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
            view = viewLabel(currSong,currGenre,currTone,defaultLocation);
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
        lp1.setBackground(color1);
        JLabel lap2 = new JLabel("Like It");
        lap2.setForeground(new Color(60,60,60));
        lap2.setFont(new Font(null,Font.BOLD,12));
        JPanel lp2 = new JPanel(true);
        lp2.setBackground(color2);
        JLabel lap3 = new JLabel("No Opinion");
        lap3.setForeground(new Color(60,60,60));
        lap3.setFont(new Font(null,Font.BOLD,12));
        JPanel lp3 = new JPanel(true);
        lp3.setBackground(color3);
        JLabel lap4 = new JLabel("Hate It");
        lap4.setForeground(new Color(60,60,60));
        lap4.setFont(new Font(null,Font.BOLD,12));
        JPanel lp4 = new JPanel(true);
        lp4.setBackground(color4);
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
            if(!songs.contains(mmd.title) && !mmd.title.trim().equals(""))
                songs.addElement(mmd.title);
            if(!singers.contains(mmd.artist) && !mmd.artist.trim().equals(""))
                singers.addElement(mmd.artist);
            if(!genres.contains(mmd.genre) && !mmd.genre.trim().equals(""))
                genres.addElement(mmd.genre);
            if(!periods.contains(mmd.period) && !mmd.period.trim().equals(""))
                periods.addElement(mmd.period);
            if(!tones.contains(mmd.tone) && !mmd.tone.trim().equals(""))
                tones.addElement(mmd.tone);
        }
        int avg_rating = (level1+level2)/2 + 1;
        Vector chars[] = {songs,singers,genres,periods,tones};
        Hashtable ratings[] = {songRatings,singerRatings,genreRatings,periodRatings,toneRatings};
        for(int k=0;k<5;k++)
        {
            for(int i=0;i<chars[k].size();i++)
            {
                int tot = 0;
                int count = 0;
                for(int j=0;j<metaData.size();j++)
                {
                    MediaMetaData mmd = metaData.elementAt(j);
                    String val = "";
                    if(k==0)
                        val = mmd.title;
                    if(k==1)
                        val = mmd.artist;
                    if(k==2)
                        val = mmd.genre;
                    if(k==3)
                        val = mmd.period;
                    if(k==4)
                        val = mmd.tone;
                    if(chars[k].elementAt(i).equals(val))
                    {
						//System.out.println("PrefMap element at " + j + ":" + prefMap.elementAt(j));
                        tot = tot + Integer.parseInt(prefMap.elementAt(j).toString());
                        count++;
                    }
                }
                if(count == 0)
                    ratings[k].put(chars[k].elementAt(i),avg_rating);
                else
                    ratings[k].put(chars[k].elementAt(i),tot/count);
            }
        }
        sortByRatings(songs,songRatings);
        sortByRatings(singers,singerRatings);
        sortByRatings(genres,genreRatings);
        sortByRatings(periods,periodRatings);
        sortByRatings(tones,toneRatings);
        JPanel lowerp = new JPanel(true);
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
        songChoice.setCellRenderer(new listRender(songChoice.getModel(),songRatings));
        songpane = new JScrollPane(songChoice,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        songpane.setBorder(BorderFactory.createBevelBorder(1));
        songp.add(songpane,BorderLayout.CENTER);
        JPanel songButtons = new JPanel(true);
        JButton songmup = new JButton(new ImageIcon(homeDir + "/resources/up_arrow_small.png"));
        songmup.setPreferredSize(new Dimension(25,25));
        songmup.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Song","Up");
            }
        });
        JButton songmdown = new JButton(new ImageIcon(homeDir + "/resources/down_arrow_small.png"));
        songmdown.setPreferredSize(new Dimension(25,25));
        songmdown.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Song","Down");
            }
        });
        JButton songlup = new JButton(new ImageIcon(homeDir + "/resources/level_up_small.png"));
        songlup.setPreferredSize(new Dimension(25,25));
        songlup.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Song","Lup");
            }
        });
        JButton songldown = new JButton(new ImageIcon(homeDir + "/resources/level_down_small.png"));
        songldown.setPreferredSize(new Dimension(25,25));
        songldown.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Song","Ldown");
            }
        });
        songButtons.add(songmup);
        songButtons.add(songmdown);
        songButtons.add(songlup);
        songButtons.add(songldown);
        songp.add(songButtons,BorderLayout.PAGE_END);
        singerp = new JPanel(true);
        singerp.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
        singerp.setLayout(new BorderLayout());
        JLabel singerl = new JLabel("Set Singer Preferences:");
        singerl.setForeground(new Color(166,42,42));
        singerl.setFont(new Font(null,Font.BOLD,15));
        singerl.setBorder(BorderFactory.createEmptyBorder(0,2,5,2));
        singerp.add(singerl,BorderLayout.PAGE_START);
        singerChoice = new JList(singers);
        singerChoice.setCellRenderer(new listRender(singerChoice.getModel(),singerRatings));
        singerpane = new JScrollPane(singerChoice,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        singerpane.setBorder(BorderFactory.createBevelBorder(1));
        singerp.add(singerpane,BorderLayout.CENTER);
        JPanel singerButtons = new JPanel(true);
        JButton singermup = new JButton(new ImageIcon(homeDir + "/resources/up_arrow_small.png"));
        singermup.setPreferredSize(new Dimension(25,25));
        singermup.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Singer","Up");
            }
        });
        JButton singermdown = new JButton(new ImageIcon(homeDir + "/resources/down_arrow_small.png"));
        singermdown.setPreferredSize(new Dimension(25,25));
        singermdown.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Singer","Down");
            }
        });
        JButton singerlup = new JButton(new ImageIcon(homeDir + "/resources/level_up_small.png"));
        singerlup.setPreferredSize(new Dimension(25,25));
        singerlup.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Singer","Lup");
            }
        });
        JButton singerldown = new JButton(new ImageIcon(homeDir + "/resources/level_down_small.png"));
        singerldown.setPreferredSize(new Dimension(25,25));
        singerldown.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Singer","Ldown");
            }
        });
        singerButtons.add(singermup);
        singerButtons.add(singermdown);
        singerButtons.add(singerlup);
        singerButtons.add(singerldown);
        singerp.add(singerButtons,BorderLayout.PAGE_END);
        genrep = new JPanel(true);
        genrep.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
        genrep.setLayout(new BorderLayout());
        JLabel genrel = new JLabel("Set Genre Preferences:");
        genrel.setForeground(new Color(166,42,42));
        genrel.setFont(new Font(null,Font.BOLD,15));
        genrel.setBorder(BorderFactory.createEmptyBorder(0,2,5,2));
        genrep.add(genrel,BorderLayout.PAGE_START);
        genreChoice = new JList(genres);
        genreChoice.setCellRenderer(new listRender(genreChoice.getModel(),genreRatings));
        genrepane = new JScrollPane(genreChoice,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        genrepane.setBorder(BorderFactory.createBevelBorder(1));
        genrep.add(genrepane);
        JPanel genreButtons = new JPanel(true);
        JButton genremup = new JButton(new ImageIcon(homeDir + "/resources/up_arrow_small.png"));
        genremup.setPreferredSize(new Dimension(25,25));
        genremup.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Genre","Up");
            }
        });
        JButton genremdown = new JButton(new ImageIcon(homeDir + "/resources/down_arrow_small.png"));
        genremdown.setPreferredSize(new Dimension(25,25));
        genremdown.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Genre","Down");
            }
        });
        JButton genrelup = new JButton(new ImageIcon(homeDir + "/resources/level_up_small.png"));
        genrelup.setPreferredSize(new Dimension(25,25));
        genrelup.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Genre","Lup");
            }
        });
        JButton genreldown = new JButton(new ImageIcon(homeDir + "/resources/level_down_small.png"));
        genreldown.setPreferredSize(new Dimension(25,25));
        genreldown.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Genre","Ldown");
            }
        });
        genreButtons.add(genremup);
        genreButtons.add(genremdown);
        genreButtons.add(genrelup);
        genreButtons.add(genreldown);
        genrep.add(genreButtons,BorderLayout.PAGE_END);
        periodp = new JPanel(true);
        periodp.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
        periodp.setLayout(new BorderLayout());
        JLabel periodl = new JLabel("Set Period Preferences:");
        periodl.setForeground(new Color(166,42,42));
        periodl.setFont(new Font(null,Font.BOLD,15));
        periodl.setBorder(BorderFactory.createEmptyBorder(0,2,5,2));
        periodp.add(periodl,BorderLayout.PAGE_START);
        periodChoice = new JList(periods);
        periodChoice.setCellRenderer(new listRender(periodChoice.getModel(),periodRatings));
        periodpane = new JScrollPane(periodChoice,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        periodpane.setBorder(BorderFactory.createBevelBorder(1));
        periodp.add(periodpane);
        JPanel periodButtons = new JPanel(true);
        JButton periodmup = new JButton(new ImageIcon(homeDir + "/resources/up_arrow_small.png"));
        periodmup.setPreferredSize(new Dimension(25,25));
        periodmup.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Period","Up");
            }
        });
        JButton periodmdown = new JButton(new ImageIcon(homeDir + "/resources/down_arrow_small.png"));
        periodmdown.setPreferredSize(new Dimension(25,25));
        periodmdown.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Period","Down");
            }
        });
        JButton periodlup = new JButton(new ImageIcon(homeDir + "/resources/level_up_small.png"));
        periodlup.setPreferredSize(new Dimension(25,25));
        periodlup.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Period","Lup");
            }
        });
        JButton periodldown = new JButton(new ImageIcon(homeDir + "/resources/level_down_small.png"));
        periodldown.setPreferredSize(new Dimension(25,25));
        periodldown.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updatePreferencesList("Period","Ldown");
            }
        });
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
        int deftone = 50;
        if(tones.size() > 0)
            deftone = totval/tones.size();
        js = new JSlider(JSlider.VERTICAL,0,100,deftone);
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
        JButton updb = new JButton("Update Preferences");
        updb.addMouseListener(new MouseAdapter() {
           public void mouseClicked(MouseEvent me)
           {
               jpu = new JFrame("Save/Send");
               jpu.addWindowListener(new WindowListener() {
                   public void windowOpened(WindowEvent e) {}
                   public void windowClosing(WindowEvent e) {}
                   public void windowClosed(WindowEvent e) {}
                   public void windowIconified(WindowEvent e) {}
                   public void windowDeiconified(WindowEvent e) {}
                   public void windowActivated(WindowEvent e) {}
                   public void windowDeactivated(WindowEvent e) {}
               });
               JButton save = new JButton("Save Locally");
               save.addMouseListener(new MouseAdapter() {
                  public void mouseClicked(MouseEvent me)
                  {
                      savePreferencesLocally();
                      jpu.setVisible(false);
                  }
               });
               JButton send = new JButton("Send to Master");
               send.addMouseListener(new MouseAdapter() {
                   public void mouseClicked(MouseEvent me)
                   {
                       sendPreferencesToMaster();
                       jpu.setVisible(false);
                   }
                });
               JButton both = new JButton("Save and Send");
               both.addMouseListener(new MouseAdapter() {
                   public void mouseClicked(MouseEvent me)
                   {
                       savePreferencesLocally();
                       sendPreferencesToMaster();
                       jpu.setVisible(false);
                   }
                });
               jpu.setLayout(new GridLayout(3,1));
               jpu.add(save);
               jpu.add(send);
               jpu.add(both);
               jpu.pack();
               int posX = (prefIface.getHeight() - 150)/2 + prefIface.getX();
               int posY = (prefIface.getWidth() - 150)/2 + prefIface.getY();
               jpu.setBounds(posY, posX, 150, 150);
               jpu.setVisible(true);
           }
        });
        playp.add(updb);
        JButton playb = new JButton("Force Play Attempt");
        playb.addMouseListener(new MouseAdapter() {
           public void mouseClicked(MouseEvent me)
           {
               sendPrioritySuggestion();
           }
        });
        playp.add(playb);
        JButton forwardb = new JButton("Skip to Next Song");
        forwardb.addMouseListener(new MouseAdapter() {
           public void mouseClicked(MouseEvent me)
           {
               Event evt = new Event();
               evt.setType(EventType.APPLICATION);
               evt.setSubType(EventSubType.FORWARD);
               evt.setUserType(new String("MediaControl"));
				int []transitTypes = new int[] { SphereHandle.LOCATION_SPHERE,SphereHandle.DEVICE_SPHERE} ;
				evt.setScope(new TypeSeeking(SphereHandle.LOCATION_SPHERE,transitTypes));
               sendMyEventAndFlush (evt);
           }
        });
        playp.add(forwardb);
        JButton backb = new JButton("Play Previous Song");
        backb.addMouseListener(new MouseAdapter() {
           public void mouseClicked(MouseEvent me)
           {
               Event evt = new Event();
               evt.setType(EventType.APPLICATION);
               evt.setSubType(EventSubType.BACK);
               evt.setUserType(new String("MediaControl"));
               sendMyEventAndFlush (evt);
           }
        });
        playp.add(backb);
        prefIface.add(playp,BorderLayout.PAGE_END);
        prefIface.pack();
        prefIface.setVisible(true);
    }

    public void updatePreferencesList(String type, String btype)
    {
        int[] selections;
        ListModel lm;
        Hashtable newRatings;
        if(type.equals("Song"))
        {
            selections = songChoice.getSelectedIndices();
            lm = songChoice.getModel();
            newRatings = songRatings;
        }
        else if(type.equals("Singer"))
        {
            selections = singerChoice.getSelectedIndices();
            lm = singerChoice.getModel();
            newRatings = singerRatings;
        }
        else if(type.equals("Genre"))
        {
            selections = genreChoice.getSelectedIndices();
            lm = genreChoice.getModel();
            newRatings = genreRatings;
        }
        else if(type.equals("Period"))
        {
            selections = periodChoice.getSelectedIndices();
            lm = periodChoice.getModel();
            newRatings = periodRatings;
        }
        else
            return;
        int[] selIndices = new int[selections.length];
        Vector elements = new Vector(0,1);
        for(int i=0;i<lm.getSize();i++)
        {
            Object elem = lm.getElementAt(i);
            elements.addElement(elem);
        }
        int[] newsel = new int[selections.length];
        if(btype.equals("Up"))
        {
            int count = 0;
            while(count < selections.length && selections[count] == count)
            {
                selIndices[count] = count;
                count++;
            }
            if(count == selections.length)
                newsel = new int[0];
            else
                for(int i=count;i<selections.length;i++)
                {
                    newsel[i-count] = selections[i];
                    selIndices[i] = selections[i]-1;
                }
            selections = newsel;
        }
        else if(btype.equals("Down"))
        {
            int count = selections.length-1;
            if(count >= 0)
            {
                int ecount = elements.size() - 1;
                if(selections[selections.length-1] == elements.size()-1)
                {
                    while(count >= 0 && selections[count] == ecount)
                    {
                        selIndices[count] = ecount;
                        count--;
                        ecount--;
                    }
                }
            }
            if(count < 0)
                newsel = new int[0];
            else
                for(int i=0;i<=count;i++)
                {
                    newsel[i] = selections[i];
                    selIndices[i] = selections[i]+1;
                }
            selections = newsel;
        }
        if(btype.equals("Up"))
        {
            for(int i=0;i<selections.length;i++)
            {
                if(selections[i] > 0)
                {
                    Object selem = elements.remove(selections[i]);
                    elements.insertElementAt(selem,selections[i]-1);
                    int rat;
                    int ratl = (Integer) newRatings.get(elements.elementAt(selections[i]));
                    int rath;
                    if(selections[i] == 1)
                        rath = ratl+1;
                    else
                        rath = (Integer) newRatings.get(elements.elementAt(selections[i]-2));
                    if(rath > ratl)
                        rat = ratl+1;
                    else
                        rat = ratl;
                    if(higherLevel(rat,ratl))
                        rat = ratl;
                    newRatings.put(selem,rat);
                }
            }
        }
        else if(btype.equals("Down"))
        {
            for(int i=selections.length-1;i>=0;i--)
            {
                if(selections[i] < elements.size()-1)
                {
                    Object selem = elements.remove(selections[i]);
                    elements.insertElementAt(selem,selections[i]+1);
                    int rat;
                    int rath = (Integer) newRatings.get(elements.elementAt(selections[i]));
                    int ratl;
                    if(selections[i] == elements.size()-2)
                        ratl = rath-1;
                    else
                        ratl = (Integer) newRatings.get(elements.elementAt(selections[i]+2));
                    if(ratl < rath)
                        rat = rath-1;
                    else
                        rat = rath;
                    if(lowerLevel(rat,rath))
                        rat = rath;
                    newRatings.put(selem,rat);
                }
            }
        }
        else if(btype.equals("Lup"))
        {
            for(int i=0;i<selections.length;i++)
            {
                Object selem = elements.remove(selections[i]);
                int rat = (Integer) newRatings.get(selem);
                int level;
                if(rat < level1)
                    level = level1;
                else if(rat < level2)
                    level = level2;
                else if(rat < level3)
                    level = level3;
                else
                    level = level3 + 1;
                if(level <= level3)
                {
                    int count = 0;
                    while(count < elements.size() && (Integer)newRatings.get(elements.elementAt(count)) >= level)
                        count++;
                    elements.insertElementAt(selem,count);
                    selIndices[i] = count;
                    newRatings.put(elements.elementAt(count),level);
                }
                else
                {
                    elements.insertElementAt(selem,selections[i]);
                    selIndices[i] = selections[i];
                }
            }
        }
        else if(btype.equals("Ldown"))
        {
            for(int i=selections.length-1;i>=0;i--)
            {
                Object selem = elements.remove(selections[i]);
                int rat = (Integer) newRatings.get(selem);
                int level;
                if(rat < level1)
                    level = level1 - 1;
                else if(rat < level2)
                    level = level1;
                else if(rat < level3)
                    level = level2;
                else
                    level = level3;
                if(level >= level1)
                {
                    int count = 0;
                    while(count < elements.size() && (Integer)newRatings.get(elements.elementAt(count)) >= level)
                        count++;
                    elements.insertElementAt(selem,count);
                    selIndices[i] = count;
                    newRatings.put(elements.elementAt(count),level-1);
                }
                else
                {
                    elements.insertElementAt(selem,selections[i]);
                    selIndices[i] = selections[i];
                }
            }
        }
        sortByRatings(elements,newRatings);
        if(type.equals("Song"))
        {
            songChoice = new JList(elements);
            songChoice.setCellRenderer(new listRender(songChoice.getModel(),songRatings));
            songChoice.setSelectedIndices(selIndices);
            songp.remove(songpane);
            songp.setVisible(false);
            songpane = new JScrollPane(songChoice,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                    JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            songpane.setBorder(BorderFactory.createBevelBorder(1));
            songp.add(songpane,BorderLayout.CENTER);
            songp.setVisible(true);
        }
        else if(type.equals("Singer"))
        {
            singerChoice = new JList(elements);
            singerChoice.setCellRenderer(new listRender(singerChoice.getModel(),singerRatings));
            singerChoice.setSelectedIndices(selIndices);
            singerp.remove(singerpane);
            singerp.setVisible(false);
            singerpane = new JScrollPane(singerChoice,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                    JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            singerpane.setBorder(BorderFactory.createBevelBorder(1));
            singerp.add(singerpane,BorderLayout.CENTER);
            singerp.setVisible(true);
        }
        else if(type.equals("Genre"))
        {
            genreChoice = new JList(elements);
            genreChoice.setCellRenderer(new listRender(genreChoice.getModel(),genreRatings));
            genreChoice.setSelectedIndices(selIndices);
            genrep.remove(genrepane);
            genrep.setVisible(false);
            genrepane = new JScrollPane(genreChoice,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                    JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            genrepane.setBorder(BorderFactory.createBevelBorder(1));
            genrep.add(genrepane,BorderLayout.CENTER);
            genrep.setVisible(true);
        }
        else if(type.equals("Period"))
        {
            periodChoice = new JList(elements);
            periodChoice.setCellRenderer(new listRender(periodChoice.getModel(),periodRatings));
            periodChoice.setSelectedIndices(selIndices);
            periodp.remove(periodpane);
            periodp.setVisible(false);
            periodpane = new JScrollPane(periodChoice,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                    JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            periodpane.setBorder(BorderFactory.createBevelBorder(1));
            periodp.add(periodpane,BorderLayout.CENTER);
            periodp.setVisible(true);
        }
    }
    
    private String viewLabel(String song, String genre, String tone, String location)
    {
        return "<h2><font color=\"brown\">Currently playing</font> <font color=\"blue\"><i>" + song
        + " </i></font><font color=\"brown\">of </font><font color=\"red\"><i>" + genre +
        " </i></font><font color=\"brown\">genre, in a</font><font color=\"purple\"><i> " + tone +
        " </i></font><font color=\"brown\">tone, in location </font><font color=\"269f13\"><i>" + location + "</font></i></h2>";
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
		logEventQueued(evt);		// logging trace for analyzer
        synchronized(eventQueue)
        {
            eventQueue.offer(evt);
            eventQueue.notifyAll();
        }
    }
    
    private String[] getFilesRecursively(File dir, String path)
    {
        String flist[] = new String[0];
        if(!dir.isDirectory())
            return flist;
        String[] currList = dir.list();
        for(int i=0;i<currList.length;i++)
        {
            File file = new File(path + dir.getName() + "/" + currList[i]);
			
            String[] reclist = new String[0];
            if(file.isDirectory())
            {
                reclist = getFilesRecursively(file, path + dir.getName() + "/");
                for(int j=0;j<reclist.length;j++)
                    reclist[j] = currList[i] + "/" + reclist[j];
                String[] newlist = new String[flist.length + reclist.length];
                System.arraycopy(flist,0,newlist,0,flist.length);
                System.arraycopy(reclist,0,newlist,flist.length,reclist.length);
                flist = newlist;
            }
            else
            {
                String newlist[] = new String[flist.length + 1];
                System.arraycopy(flist,0,newlist,0,flist.length);
                newlist[newlist.length-1] = new String(currList[i]);
                flist = newlist;
            }
        }
        return flist;
    }
    
    private void loadMetaData()
    {
        String mediaDir = SpherePrefs.getProperty("MediaDir","MediaDir");
        File mediaDirFile = new File(mediaDir);
        if(!mediaDirFile.isDirectory()) {
            System.out.println(mediaDirFile + " is not a directory! Exiting...");
            System.exit(1);
        }
        String files[] = getFilesRecursively(mediaDirFile,"");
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
					
                    mmd = new MediaMetaData(new File(mediaDir,files[i]).getName(),name,singer,genre,period,tone);
                    //System.out.println(i + "\n" + name + "\n" + singer + "\n" + genre + "\n" + period + "\n" + tone);
                    metaData.addElement(mmd);
                    far.close();
                } catch(TagException te) {
                    if(Debug.on)
                        Debug.println(ModuleName,Debug.MOREINFO,"No valid ID3 tag found in file: " + files[i]);
					mmd = new MediaMetaData(new File(mediaDir,files[i]).getName(),false);
                    metaData.addElement(mmd);
                } catch(FileNotFoundException fnfe) {
                    fnfe.printStackTrace();
                } catch(IOException ioe) {
                    ioe.printStackTrace();
                }
            }
        }
        loadMediaPrefs();
    }
    
    private void loadMediaPrefs()
    {
        String ranges = SpherePrefs.getProperty("MusicPreferenceRanges");
        if(ranges != null)
        {
            StringTokenizer st = new StringTokenizer(ranges,",");
            assert(st.countTokens() == 3);
            level1 = Integer.parseInt(st.nextToken());
            level2 = Integer.parseInt(st.nextToken());
            level3 = Integer.parseInt(st.nextToken());
        }
        MediaPrefs mp = new MediaPrefs();
        for(int j=0;j<metaData.size();j++)
        {
            boolean flag = false;
            for(int i=0;i<mp.prefs.size();i++)
            {
                RatedContent rc = mp.prefs.elementAt(i);
                String fname = rc.name;
                double rating = rc.rating;
                if(fname.equals(metaData.elementAt(j).filename))
                {
                    prefMap.addElement((int) rating);
                    flag = true;
                    break;
                }
            }
            if(!flag)
                prefMap.addElement((level1+level2)/2);
        }
    }
    
    public void run()
    {
        Event mevt = new Event(new EventType(EventType.APPLICATION),new EventSubType(EventSubType.REQUEST));
        mevt.setUserType(SmartPartyConstants.mediaView);
        sendMyEvent(mevt);
        while(true)
        {
            Event evt = (Event) eventQueue.poll();
            if(evt == null)
            { //nothing in the queue
                try {
                    synchronized(eventQueue) {
                        if(eventQueue.peek() == null)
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
                        Vector atch = (Vector) evt.getAttachment();
                        String loc = atch.elementAt(0).toString();
                        MediaMetaData mmd = null;
                        if(atch.elementAt(1) == null)
                            mmd = new MediaMetaData("","","","","","");
                        else
                            mmd = (MediaMetaData) atch.elementAt(1);
						if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Got MediaView update: " + mmd);
                        if(mmd.title.equals(""))
                            currSong = "UnknownSong";
                        else
                            currSong = mmd.title;
                        if(mmd.genre.equals(""))
                            currGenre = "UnknownGenre:";
                        else
                            currGenre = mmd.genre + ":";
                        if(mmd.period.equals(""))
                            currGenre = currGenre + "UnknownPeriod";
                        else
                            currGenre = currGenre + mmd.period;
                        if(mmd.tone.equals(""))
                            currTone = "UnknownTone";
                        else
                            currTone = mmd.tone;
                        view = viewLabel(currSong,currGenre,currTone, loc);
                        if(atch.elementAt(1) == null)
                            locationViews.remove(loc);
                        else
                            locationViews.put(loc,view);
                        currMusicText.setContentType("text/html");
                        currMusicText.setEditorKit(new HTMLEditorKit());
                        cmtkit = (HTMLEditorKit) currMusicText.getEditorKit();
                        cmtdoc = (HTMLDocument) currMusicText.getDocument();
                        String dispView = "";
                        Enumeration e = locationViews.keys();
                        while(e.hasMoreElements())
                        {
                            Object val = locationViews.get(e.nextElement());
                            if(val != null && !val.equals(""))
                                dispView = dispView + val;
                        }
                        if(dispView.equals(""))     // No locations are currently playing music
                            dispView = view;
                        StringReader reader = new StringReader(dispView);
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
