package panoply.network;

import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;

public class WiFiController extends DefaultStatelessAnalyzerObject {
    public static int MANAGED = 0;
    public static int ADHOC   = 1;
    private static boolean library_loaded = false;
    private String device = null;
    private String essid = null;
    private int    mode  = 0;
    private int    chan  = 0;
    private String wep = null;
   
    public WiFiController(String device) {
        this.device = device;
        init();
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
    }
    
    private void init() {
        if(!library_loaded) {
            try {
                System.loadLibrary("wificontroller");
                } catch (Exception e) {e.printStackTrace();}

            library_loaded = true;
        }
        
    }
    //Set default essid, assume managed, assume no wep
    public void SetWiFiParameters(String essid) {
        ConfigureWiFiInterface(device,"e,"+essid+",|");
    }

	//Key is specified in Hex characters
	public void SetWiFiParameters(String essid, String key) {
		ConfigureWiFiInterface(device,"e,"+essid+",w,"+key+",|");
	}

    protected native void ConfigureWiFiInterface(String device, String params);

    public int getChan() {
        return chan;
    }

    public void setChan(int chan) {
        ConfigureWiFiInterface(device,"c,"+chan+",|");
        this.chan = chan;
    }

    public String getDevice() {
        return device;
    }

    public void setDevice(String device) {
        this.device = device;
    }

    public String getEssid() {
        return essid;
    }

    public void setEssid(String essid) {
        this.essid = essid;
    }

    public int getMode() {
        return mode;
    }

    public void setMode(int mode) {
        ConfigureWiFiInterface(device,"m,"+mode+",|");
		this.mode = mode;
    }

    public String getWep() {
        return wep;
    }

    public void setWep(String key) {
        this.wep = key;
		ConfigureWiFiInterface(device,"w,"+key+",|");
    }
    
    public static void main(String args[]) {
        WiFiController wf = new WiFiController(args[0]);
        wf.SetWiFiParameters(args[1]);
    }
    
    
}
