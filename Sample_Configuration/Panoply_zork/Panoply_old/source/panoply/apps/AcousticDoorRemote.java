/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.apps;


import java.awt.HeadlessException;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Vector;
import javax.swing.plaf.SliderUI;
import panoply.event.*;
import panoply.iface.*;
import panoply.sphere.SphereApp;
import panoply.sphere.SpherePrefs;
import panoply.utils.*;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class AcousticDoorRemote extends SphereApp implements Runnable  {
    
    SpherePrefs sp;
    static int threshold = 150; //sound intensity threshold for a knock
	static double lowthreshold = 0.05;
	static double medthreshold = 0.03;
	static double highthreshold = 0.02;
	public static int numreadings = 512;
    InputStream fis;
	OutputStream fos;
	Plotter plotter;
	public AcousticDoorRemote(InputStream is,Plotter plotter) {
        super(new String[0]);
        initialize(this);
		fis = is;
		this.plotter = plotter;
        sp =  SpherePrefs.getInstance();
		Thread thr = new Thread(this);
		thr.start();
    }

	public void run() {
        //sp.registerAppInterface(commands, this);
			try {
			
			float b;
			FloatBuffer fb = FloatBuffer.allocate(numreadings);//+AntiAliasFilter.getFilterTaps());
			float fftb[] = new float[numreadings];
			int readingidx = 0;
			long timetorun = 0;
			long lastknock = 0;
			boolean opening = false;
			boolean singleknock = false;
			boolean doubleknock = false;
			boolean tripleknock = false;
			long fftwindow = 200;
			long ffttime = System.currentTimeMillis() + fftwindow;
			FastFourierTransform fft = new FastFourierTransform();
			float low[] = new float[numreadings/6];
			float med[] = new float[numreadings/6];
			float high[] = new float[numreadings/6];
			double lowavg, medavg, highavg;
			double lowsd, medsd, highsd;
			int numknocks = 0;
			boolean anomaly = false;
			while(true) {
				while((b = fis.read()) != -1) {
					if(fb.position()==fb.capacity()) {
						
						float max = 0;
						float farr[] = fb.array();
						
						//queueEvent(new ObservableEvent()
						
						//float aadata[] = AntiAliasFilter.filter(fb.array());
						//System.arraycopy(aadata,AntiAliasFilter.getFilterTaps(),fftb,0,numreadings);
						//plotter.plotData(fft.fftMag(fftb),1);
						fftb = fft.fftMag(farr);
						fftb[0] = 0;
						//Find max value
						for(int j = 0;j<fftb.length;j++) {
							if(fftb[j]>max) max = fftb[j];
						}
						System.out.println("Max value is " + max);
						
						if(plotter!=null)
							plotter.plotData(fftb,2,true);
						
						try {
							System.arraycopy(fftb,0,low,0,numreadings/6);
							System.arraycopy(fftb,numreadings/6,med,0,numreadings/6);
							System.arraycopy(fftb,2*numreadings/6,high,0,numreadings/6);
							lowavg = Statistics.average(low);
							medavg = Statistics.average(med);
							highavg = Statistics.average(high);
							if(lowavg>3*lowthreshold) { System.out.println("Low freq avg: " + lowavg);  }
							if(lowavg>12*lowthreshold) {System.out.println("Low freq range is high"); anomaly = true;}
							if(medavg>3*medthreshold) {System.out.println("Med freq avg: " + medavg); }
							if(medavg>17*medthreshold) {System.out.println("Med freq range is high"); anomaly = true;}
							if(highavg>3*highthreshold) {System.out.println("High freq avg: " + highavg); }
							if(highavg>17*highthreshold) {System.out.println("High freq range is high"); anomaly = true; }
							
							if(lowavg>.45 && medavg < .40 && highavg < .30) System.out.println("FFT: knock?");
							//System.out.println();
							//System.out.println("LFreq: " + Statistics.average(low) + " s:" + Statistics.stdev(low));
							//System.out.println("MFreq: " + Statistics.average(med) + " s:" + Statistics.stdev(med));
							//System.out.println("HFreq: " + Statistics.average(high) + " s:" + Statistics.stdev(high));
						} catch (StatisticsException se) { se.printStackTrace(); }
						fb.clear();
					
						if(anomaly) {
							anomaly = false;
							numknocks++;
							if(numknocks%10 == 2) numknocks++;
							plotter.shiftNewPlot(fftb,false,numknocks%10);
							//plotter.plotData(fftb,numknocks%10,false);
						}
					}
					
					fb.put(b);
					
					long currtime = System.currentTimeMillis();
					
					String timestr = String.valueOf(currtime);
					
					if(timetorun < System.currentTimeMillis()) { 
					if(opening == true)  { stop(); opening = false; }
						if(b>threshold && opening==false)  {
							
							if(currtime-lastknock>1000) {
								singleknock = false;
								doubleknock = false;
								tripleknock = false;
							}
							if(!singleknock) {
								System.out.println("Got single knock");
								anomaly = true;
								singleknock = true;
								doubleknock = false;
								tripleknock = false;
								lastknock = System.currentTimeMillis();
							} else if(!doubleknock) {
								
								if(currtime-lastknock>100) { 
									if(currtime-lastknock>1000) {
										anomaly = true;
										singleknock = true;
										doubleknock = false;
										tripleknock = false;
									} else {
										anomaly = true;
										singleknock = false;
										doubleknock = true;
										tripleknock = false;
								
									System.out.println("Got double knock");
										lastknock = currtime;
									}
								}
							}
					
							if(doubleknock) {
							System.out.println("Opening door.");
							singleknock = false;
							doubleknock = false;
							tripleknock = false;
							opening = true;
							start();
							timetorun = System.currentTimeMillis() + 4000;
							}
							
						} 
					}
					
				}
				try {
					//System.out.println("Sleeping");
					Thread.sleep(250);
				} catch (InterruptedException ie) { 
					ie.printStackTrace();
				}
			}
			} catch (IOException ie) {
				ie.printStackTrace();
			}
			
    }
    
    
    public void start() {
        Event evt = new Event();
        evt.setType(EventType.APPLICATION);
        evt.setSubType(EventSubType.START);
        evt.setUserType(new String("DoorControl"));
        localsphere.deliverEvent(evt);
        
        localsphere.flushEvents();
    }

    public void stop() {
        Event evt = new Event();
        evt.setType(EventType.APPLICATION);
        evt.setSubType(EventSubType.STOP);
        evt.setUserType(new String("DoorControl"));
        localsphere.deliverEvent(evt);
        localsphere.flushEvents();
    }

    public void executeCommand(String s) {
        if(s.equals("open")) {
            start();
        }
        else if(s.equals("close")) {
            stop();
        }
    }
    
    
    public static void main(String args[]) {
		Plotter plotter = null;
		try {
			try {
				plotter = new Plotter();
			} catch (HeadlessException he) {
				
			}
			AcousticDoorRemote ta = new AcousticDoorRemote(new FileInputStream("/dev/dsp"),plotter);
		} catch (FileNotFoundException fnfe) {
			System.out.println("File not found!");
		} 

        Interface.createAndStart();
    }
    
    
    public int [] getEventInterest() { return null; }
    public String[] getUserInterest() { return null; }
    
    public void queueEvent(Event evt) { };    

}
