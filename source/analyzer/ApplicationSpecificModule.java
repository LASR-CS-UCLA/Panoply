package analyzer;

import analyzer.event.AnalyzerEvent;
import analyzer.gui.AnalyzerFrame;
import analyzer.gui.internalframe.ToolInternalFrame;

public class ApplicationSpecificModule {
	public static ApplicationSpecificModule MODULE_INSTANCE = new ApplicationSpecificModule();
	
	/**
	 * Create a new instance of AnalyzerEvent.  Should be
	 * overidden by subclass to create specific instance (such as PanoplyAnalyzerEvent) 
	 * @return
	 */
	public AnalyzerEvent createAnalyzerEvent(){
		return new AnalyzerEvent();
	}	

	public ToolInternalFrame createToolInternalFrame(AnalyzerFrame parentFrame){
		return new ToolInternalFrame(parentFrame);
	}
}
