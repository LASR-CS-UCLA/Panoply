package panoply.utils;


import panoply.test.AcousticDoorRemote;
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
import javax.swing.JFrame;

public class Plotter extends JFrame { 
	static int numreadings = AcousticDoorRemote.numreadings/2;
   /** We use a constructor here so that we can call methods
    *  directly on the Frame.  The main method is static
    *  so getting at the Frame is a little trickier.
    */
	Plot leftPlot;
	Plot offscreenPlot;
	GridBagLayout gridbag;
    GridBagConstraints c;
	int lastplotx = 0;
	int lastploty = 0;
	public Plotter() {
       leftPlot = new Plot();
       // Set the size of the toplevel window.
       setSize(500,500);
	   leftPlot.setMinimumSize(new Dimension(200,200));
	   leftPlot.setSize(new Dimension(200,200));
       leftPlot.setButtons(true);
       leftPlot.setTitle("Plot");
       leftPlot.setYRange(0,1);
	   leftPlot.setXRange(0,numreadings);
	   leftPlot.addXTick(".5 Khz",.5*.2558593750*numreadings);
	   leftPlot.addXTick("1 Khz",.2558593750*numreadings);
	   leftPlot.addXTick("2 Khz",2*.2558593750*numreadings);
	   leftPlot.addXTick("4 Khz",4*.2558593750*numreadings);
       leftPlot.addYTick("0",0);
	   leftPlot.addYTick("0.5",0.5);
	   leftPlot.addYTick("1",1);
	   leftPlot.addYTick(String.valueOf(numreadings),numreadings);
	   leftPlot.setMarksStyle("points");
	   //leftPlot.setImpulses(true);
	   // Layout the two plots
       gridbag = new GridBagLayout();
       c = new GridBagConstraints();
       setLayout(gridbag);

       // Handle the leftPlot
       c.gridx = 0;
       c.gridy = 0;
       c.gridwidth = 1;
       gridbag.setConstraints(leftPlot,c);
	   //pack();
	   
       add(leftPlot);
	   setVisible(true);
	   
   }
	
public void plotData(float far[],int dataset, boolean clear) {
		float points[] = far; //new float[numreadings];
		boolean first = true;
			if(clear) leftPlot.clearDataset(dataset);
			leftPlot.repaint();
		   for (int i=0; i < numreadings; i++) {
		       if(points[i]>2) continue;
			   leftPlot.addPoint(dataset,i,points[i],!first);
			   first = false;
		   }
		}

public void plotData(Plot plot, float far[],int dataset, boolean clear) {
	float points[] = far; //new float[numreadings];
	boolean first = true;
		if(clear) plot.clearDataset(dataset);
		plot.repaint();
	   for (int i=0; i < numreadings; i++) {
	       if(points[i]>2) continue;
		   plot.addPoint(dataset,i,points[i],!first);
		   first = false;
	   }
	}

public void shiftNewPlot(float data[], boolean clear, int dataset) {
		Plot newPlot = new Plot();
		
		newPlot.setMinimumSize(new Dimension(200,200));
		newPlot.setSize(new Dimension(200,200));
		newPlot.setYRange(0,1);
		newPlot.setXRange(0,numreadings);
		newPlot.addXTick(".5 Khz",.5*.2558593750*numreadings);
		newPlot.addXTick("1 Khz",.2558593750*numreadings);
		newPlot.addXTick("2 Khz",2*.2558593750*numreadings);
		newPlot.addXTick("4 Khz",4*.2558593750*numreadings);
		newPlot.addYTick("0",0);
		newPlot.addYTick("0.5",0.5);
		newPlot.addYTick("1",1);
		newPlot.addYTick(String.valueOf(numreadings),numreadings);
		newPlot.setMarksStyle("points");
		int plotlocx = (lastplotx >= 3) ? 0 : lastplotx+1;
		int plotlocy = (plotlocx == 0) ? lastploty+1 : lastploty;
		lastplotx = plotlocx;
		lastploty = plotlocy;
		c.gridx  = plotlocx;
		c.gridy = plotlocy;
		gridbag.setConstraints(newPlot,c);
		add(newPlot);
		
		setSize(gridbag.minimumLayoutSize(this));
		pack();
		//newPlot.setVisible(true);
		newPlot.repaint();
		System.out.println("added new plot");

		//newPlot.setVisible(true);
		
		
		plotData(newPlot, data, dataset, clear);
		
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
