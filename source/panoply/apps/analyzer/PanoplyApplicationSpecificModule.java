package panoply.apps.analyzer;

import panoply.apps.analyzer.GUI.internalframe.PanoplyToolInternalFrame;
import panoply.apps.analyzer.event.EventToDrop;
import panoply.event.DropEvent;
import panoply.event.EventSubType;
import panoply.event.JoinEvent;
import panoply.network.Network;
import analyzer.ApplicationSpecificModule;
import analyzer.gui.AnalyzerFrame;
import analyzer.gui.internalframe.ToolInternalFrame;

public class PanoplyApplicationSpecificModule extends ApplicationSpecificModule{
	PanoplyApplication panoplyApplication = null;

	/* (non-Javadoc)
	 * @see analyzer.ApplicationSpecificModule#createToolInternalFrame(analyzer.gui.AnalyzerFrame)
	 */
	public ToolInternalFrame createToolInternalFrame(AnalyzerFrame parentFrame){
		return new PanoplyToolInternalFrame(parentFrame, this);
	}
	
	public void dropEvent(EventToDrop evttodrop){
		if (panoplyApplication==null) panoplyApplication = new PanoplyApplication();
        Network spherenet = new Network("131.179.192.170:1066");
        JoinEvent je = new JoinEvent(spherenet);
        je.manuallyGenerated = true;
		panoplyApplication.sendMyEvent(new DropEvent(EventSubType.REGISTER,evttodrop));
	}
	
	public void undropEvent(EventToDrop evttodrop){
		if (panoplyApplication==null) panoplyApplication = new PanoplyApplication();
        Network spherenet = new Network("131.179.192.170:1066");
        JoinEvent je = new JoinEvent(spherenet);
        je.manuallyGenerated = true;
		panoplyApplication.sendMyEvent(new DropEvent(EventSubType.UNREGISTER,evttodrop));
	}
}
