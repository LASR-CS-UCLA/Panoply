/**
 * 
 */
package panoply.apps.smartparty;

import java.awt.GridLayout;

import javax.swing.JFrame;
import javax.swing.JPanel;

import panoply.event.Event;
import panoply.event.EventType;
import panoply.sphere.SphereApp;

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
    
    /**
     * 
     */
    public GuestPreferencesGUI()
    {
        super();
        prefIface = new JFrame("Party Music: View and Preferences");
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
        prefIface.setLayout(new GridLayout(2,1));
        JPanel currMusic = new JPanel();
        // Set label saying "Currently playing \n Music name, genre \n Most popular genres \n Mood sombre ---- dance (% shaded)
        prefIface.setVisible(true);
        // Pick out music characteristics stored locally
        // Get what the party's main repository has.
        // Multiple panels indicating options available to the user.
    }
}
