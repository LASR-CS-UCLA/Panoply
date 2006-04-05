package panoply.utils;


import ptolemy.plot.*;
import java.awt.*;

//The java.io imports are only necessary for the right hand plot.
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

public class Plotter extends Frame { 
	static int numreadings = 1024;
   /** We use a constructor here so that we can call methods
    *  directly on the Frame.  The main method is static
    *  so getting at the Frame is a little trickier.
    */
	Plot leftPlot;
	Plot offscreenPlot;
	public Plotter() {
       // Instantiate the two plots.
       leftPlot = new Plot();

       // Set the size of the toplevel window.
       setSize(600,600);
	   
       leftPlot.setButtons(true);
       leftPlot.setTitle("Plot");
       leftPlot.setYRange(0,numreadings);
	   leftPlot.setXRange(127,128);
       leftPlot.addYTick("0",0);
	   leftPlot.addYTick(String.valueOf(numreadings),numreadings);
	   leftPlot.setMarksStyle("points");
	   
	   // Layout the two plots
       GridBagLayout gridbag = new GridBagLayout();
       GridBagConstraints c = new GridBagConstraints();
       setLayout(gridbag);

       // Handle the leftPlot
       c.gridx = 0;
       c.gridy = 0;
       c.gridwidth = 1;
       gridbag.setConstraints(leftPlot,c);
       add(leftPlot);
	   setVisible(true);
	   
   }
	
public void plotData(float far[]) {
		float points[] = far; //new float[numreadings];
		boolean first = true;
		
			//while(br.ready()) {
				//for(int i = 0; i < numreadings;i++) {
					//System.out.println("in for loop");
					//String fl = br.readLine();
					//System.out.println("read data");
					
					//points[i] = Float.parseFloat(fl);
					
				//}
			
		
			leftPlot.setXRange(0,1);
			leftPlot.setYRange(0,numreadings);
			leftPlot.clear(false);
			leftPlot.repaint();
			
			//update(getGraphics());
		
	       for (int i=0; i < numreadings; i++) {
			   //leftPlot.addPoint(3,points[i],0,!first);
	           leftPlot.addPoint(3,points[i],i, !first);
			   //System.out.println(points[i]);
		   }
		   //getGraphics().drawImage()
		   //leftPlot.printAll(getGraphics());
		   setVisible(true);
		
		}
		


    /** main method called in a standalone java application.
    *  We simple instantiate this class, most of the work
    *  happens in the constructor.
    */
   public static void main(String args[]) {
       Plotter plot = new Plotter();
	   //plot.plotData(System.in);
   }
}
