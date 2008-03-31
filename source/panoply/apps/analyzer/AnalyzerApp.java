package panoply.apps.analyzer;

import panoply.apps.analyzer.GUI.PanoplyAnalyzerFrame;
import analyzer.ArgoClient;

public class AnalyzerApp implements Runnable {
	static String ModuleName = "LogViewer";
	PanoplyAnalyzerFrame analyzerFrame = null;

	public AnalyzerApp() {
		initialize();
	}

	public void initialize() {
		ArgoClient argoClient = new ArgoClient();
		
		analyzerFrame = new PanoplyAnalyzerFrame(this);
		analyzerFrame.setVisible(true);		
		analyzerFrame.setArgoClient(argoClient);
		argoClient.setAnalyzerViewerInstance(analyzerFrame);
	}

	public void run() {
		while (true) {
			try {
				Thread.sleep(100);
			} catch (Exception e) {
			}
		}
	}

	public static void main(String args[]) {
		AnalyzerApp lv = new AnalyzerApp();
	}
}