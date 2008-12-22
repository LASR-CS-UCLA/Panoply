package panoply.apps.analyzer;

import java.io.FileNotFoundException;

import analyzer.ApplicationSpecificModule;
import analyzer.ArgoClient;
import analyzer.analyze.simulation.Simulation;
import analyzer.gui.AnalyzerFrame;

public class PanoplyAnalyzerApp implements Runnable{
	static String ModuleName = "PanoplyAnalyzerApp";
	static String SIMONLY_ARG = "sim";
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
		if (args.length>0){
			if (args[0].equals(SIMONLY_ARG)){
				Simulation simultion = new Simulation(null);
				try{
					simultion.setup();
				} catch (FileNotFoundException e){
					System.out.println(e);
				}
			} else{
				System.out.println("Invalid argument" + args[0]);
			}
		} else{
			PanoplyAnalyzerApp lv = new PanoplyAnalyzerApp();
		}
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
