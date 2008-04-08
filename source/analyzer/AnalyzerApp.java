package analyzer;

import analyzer.gui.AnalyzerFrame;

public class AnalyzerApp implements Runnable {
	static String ModuleName = "PanoplyAnalyzerApp";
	protected AnalyzerFrame analyzerFrame = null;
	
	public AnalyzerApp(){
	}

	protected void init(){
		ApplicationSpecificModule.MODULE_INSTANCE = new ApplicationSpecificModule();
		
		ArgoClient argoClient = new ArgoClient();
		
		analyzerFrame = new AnalyzerFrame();
		analyzerFrame.setVisible(true);		
		analyzerFrame.setArgoClient(argoClient);
		
		argoClient.setAnalyzerViewerInstance(analyzerFrame);		
	}

	public static void main(String args[]) {
		AnalyzerApp lv = new AnalyzerApp();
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