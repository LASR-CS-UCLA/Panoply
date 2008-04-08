package panoply.apps.analyzer;

import analyzer.ApplicationSpecificModule;
import analyzer.ArgoClient;
import analyzer.gui.AnalyzerFrame;

public class PanoplyAnalyzerApp implements Runnable{
	static String ModuleName = "PanoplyAnalyzerApp";
	protected AnalyzerFrame analyzerFrame = null;
	
	public PanoplyAnalyzerApp(){
		init();
	}

	protected void init(){
		ApplicationSpecificModule.MODULE_INSTANCE = new PanoplyApplicationSpecificModule();
		
		ArgoClient argoClient = new ArgoClient();
		
		analyzerFrame = new AnalyzerFrame();
		analyzerFrame.setVisible(true);		
		analyzerFrame.setArgoClient(argoClient);
		
		argoClient.setAnalyzerViewerInstance(analyzerFrame);		
	}

	public static void main(String args[]) {
		PanoplyAnalyzerApp lv = new PanoplyAnalyzerApp();
	}

	/* (non-Javadoc)
	 * @see java.lang.Runnable#run()
	 */
	public void run() {
		while (true) {
			try {
				Thread.sleep(100);
			} catch (Exception e) {
			}
		}
	}
}
