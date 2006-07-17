/**
 * 
 */
package panoply.apps.smartparty;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.util.concurrent.LinkedBlockingQueue;

import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.html.HTMLDocument;
import javax.swing.text.html.HTMLEditorKit;

import panoply.event.Event;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.sphere.SphereApp;
import panoply.sphere.SpherePrefs;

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
    JFrame prefIface;
    String currSong = "UnknownSong";
    String currGenre = "UnknownGenre";
    String currTone = "UnknownMood";
    String view = "";
    JTextPane currMusicText = null;
    HTMLEditorKit cmtkit = null;
    HTMLDocument cmtdoc = null;
    LinkedBlockingQueue eventQueue;
    
    /**
     * 
     */
    public GuestPreferencesGUI()
    {
        super();
        eventQueue = new LinkedBlockingQueue();
        setAppName("GuestsPreferencesGUI");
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
        String mediaDir = SpherePrefs.getProperty("MediaDir","MediaDir");
        File mediaDirFile = new File(mediaDir);
        if(!mediaDirFile.isDirectory()) {
            System.err.println(mediaDirFile + " is not a directory! Exiting...");
            System.exit(1);
        }
        String files[] = mediaDirFile.list();
        JList songChoice = new JList(files);
        JPanel lowerp = new JPanel();
        lowerp.setLayout(new GridLayout(1,5));
        JPanel songp = new JPanel();
        songp.add(songChoice);
        lowerp.add(songp);
        prefIface.add(lowerp);
        // Get what the party's main repository has.
        // Multiple panels indicating options available to the user.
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
                        currSong = mmd.name;
                        currGenre = mmd.genre + ":" + mmd.period;
                        currTone = mmd.tone;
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
        gfui.run();
    }
}
