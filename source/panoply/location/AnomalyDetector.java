package panoply.location;

import java.lang.Math;
import java.lang.String;

import org.placelab.core.BeaconReading;

import panoply.event.*;

/*
 * This class is the dector for each AP(access point)
 * declare this as a Thread, on Thread per AP
 */

public class AnomalyDetector extends EventReceiver implements Runnable{
	
	final static String ModuleName = "AnomalyDetector";
	
	private String AccessPointName; //name of the AP
	private double Amplifier; //the alpha constant in the equation
	private double Threshold; //the Threshold to compare
	private double EWMAFactor;
	
	private double ATBetaFactor; // the EWMA factor for the added
		//Adaptive Threshold Algorithm
	
	private double PreviousResult;   //in the equation: Gn-1
	private double PreviousMeanRate; //in the equation Un-1
	
	private double SumSquare;
	private double SumSig;
	
	private int NumInput;
	
	private double MeanRate;  // MeanRate variable
	private double InputValue; // current input variable
	private double Variance; // variance
	private double ResultSum;  //Gn CUSUM result
	private double PreviousInput; //input value of the previous run
	
	private double Result; //result fo the CUSUM calculation

	private BeaconReading BR;
	
	private int TimeProgressed; // keeps the time progressed
	
	private static final Object MutexLock = new Object(); //mutex lock
	
	private int DetectionInterval;
	
	/*
	 * The constructor pass initialize the value passed in 
	 */	
	public AnomalyDetector(String accessPointName, double amplifier, 
			double ewmaFactor, double atBetaFactor, BeaconReading br, 
			int timeProgressed, int detectionInterval)
	{
		//must be passed in from the Monitoring Program
		AccessPointName = accessPointName;
		
		//manually set, can be changed or tuned later
		Amplifier = amplifier;  // can be changed to adjust the sensitivity of he test
		
		Threshold = 0; // determine threshold once, we run some simple tests, 
			          //and see some example data
		
		EWMAFactor = ewmaFactor; // used to tune the value of the mean rate
		
		ATBetaFactor = atBetaFactor;
		
		BR = br;
		
		DetectionInterval = detectionInterval; //the interval which the thread
			//will wait for
		
		PreviousMeanRate = 0;
		PreviousResult = 0;
		
		SumSquare = 0;
		SumSig = 0;
		NumInput = 1;
		
		Result = 0;
		
		MeanRate = 0;
		InputValue = 0;
		Variance = 0;
		ResultSum = 0;
		
		PreviousInput = 0;
		
		TimeProgressed = timeProgressed;
	}
	
	public int[] getEventInterest() {
		return new int[] { EventType.EXTERNAL, EventType.LOCATION};
	}

	public String[] getUserInterest() {
		return null;
	}
	
	//function to calculate the mean rate: Un of the equation
	public double getMeanRate()
	{
		double meanRate = 0;
		double tempInputValue = 0;
		
		InputValue = BR.getNormalizedSignalStrength();
		
		if(TimeProgressed != 1)
		{
			tempInputValue = InputValue;
			InputValue = Math.abs(PreviousInput - InputValue);
			
			//artificial spike
			if((NumInput % 5) == 0){
				InputValue += 8;
			}
			
			meanRate = (EWMAFactor * PreviousMeanRate) + 
				((1 - EWMAFactor) * InputValue);
			PreviousInput = tempInputValue;
		}else{
			PreviousInput = InputValue;
			InputValue = 0;
			meanRate = InputValue;
		}	
		return meanRate;
	}
	
	//function to calculate the variance
	public double getVariance()
	{
		double variance = 0;
		double termA = 0;
		double termB = 0;
		//double localMean = 0;
		
		MeanRate = getMeanRate();
		SumSquare += Math.pow(InputValue, 2);
		//System.out.println(" inVariance SumSQ -> " + SumSquare);
		
		termA = SumSquare / NumInput;
		System.out.println(" Var termA -> " + termA);
		
		SumSig += InputValue;
		System.out.println(" Var SumSig -> " + SumSig);
		//localMean = SumSig / NumInput;
		
		termB = (2 * MeanRate * SumSig) / NumInput;
		//termB = (2 * localMean * SumSig) / NumInput;
		//System.out.println("  in termB MeanRate -> " + MeanRate);
		System.out.println(" Var termB -> " + termB);
		
		if (TimeProgressed != 1)
		{
			variance = termA - termB + Math.pow(MeanRate, 2);
			//variance = termA - termB + Math.pow(localMean, 2);
		}else{
			variance = 0;
		}
		//real case
		return variance;
	}
	
	/*
	 * calculation of the CUSUM -- Result
	 */
	//public boolean detectorResult()
	public double detectorResult()
	{
		//boolean normal = true;
		double termB = 0; //temp variable
		double termC = 0; //temp variable
		
		Variance = getVariance();
		
		if (Variance != 0){
			termB = (Amplifier * PreviousMeanRate) / Variance;
		}else{
			termB = 0;
		}
		//debug
		System.out.println(" In dR termB -> " + termB);
		
		termC = InputValue - PreviousMeanRate 
			- ((Amplifier * PreviousMeanRate) / 2);
		//debug
		System.out.println(" In dR termC -> " + termC);
		System.out.println(" In dR PreviousResult -> " + PreviousResult);
		
		ResultSum = PreviousResult + (termB * termC);
		
		//debug
		System.out.println( " In dR CUSUM ResultSum -> " + ResultSum);
		
		if (ResultSum < 0)
		{
			ResultSum = 0;
		}
		
		//debug
		System.out.println("prvious Mean rate -> " + PreviousMeanRate);
		
		//commented out on 4.11.07 for the adaptive Th componenet.
		//PreviousResult = ResultSum;
		//PreviousMeanRate = MeanRate;
		
		//return normal;
		return ResultSum;
	}
	/*
	 * this function will take a CUSUM result and
	 * pass it thru the adaptive threshold algorithm
	 * to adapt to network and/or APs with different
	 * variance
	 */
	public boolean adaptiveThreshold()
	{
		System.out.println("adaptive result is -> " 
				+ ((ATBetaFactor + 1) * PreviousResult));
		return (ResultSum > ((ATBetaFactor + 1) * PreviousResult));
	}
	
	public int getTimeProgressed()
	{
		return TimeProgressed;
	}
	
	public void reRun(BeaconReading br, int timeProgressed)
	{
		BR = br;
		TimeProgressed = timeProgressed;
		//run();
		synchronized(MutexLock)
		{
		  MutexLock.notifyAll();
		}
	}
	
	public void run()
	{
		while(true)
		{
			Result = detectorResult();
			//System.out.println(AccessPointName + " Woke Up ->" 
					//+ " num of Run " + Thread.activeCount());
			
			System.out.println("");
			System.out.println("Time Progresssed -> " + TimeProgressed);
			
			System.out.println("In Thread AP -> " + AccessPointName + " "
				+ BR.getHumanReadableName() + " -> " 
				+ BR.getNormalizedSignalStrength());		
			
			//debugger - to taken out
			System.out.println(BR.getId()
				+ " Gn Result -> " + Result);
			
			//testing against the threshold
			//if(Result > 0.15){
			if(adaptiveThreshold() == true){
				System.out.println("------**** ANOMALY DETECTED at "
						+ TimeProgressed + " ****------");
			}
		
			System.out.println(BR.getId()
				+ " Variance -> " + Variance);
		
			System.out.println(BR.getId()
				+ " MeanRate -> " + MeanRate);
			
			//test
			System.out.println("Moded Input Val -> " + InputValue);
		
			System.out.println(AccessPointName + " numInput -> " + NumInput);
		
			System.out.println("");
			//end debugger
		
			//at the end
			NumInput ++;
			PreviousResult = ResultSum;
			PreviousMeanRate = MeanRate;
			
			
			try {
				synchronized(MutexLock)
				{
					//MutexLock.wait(DetectionInterval);
					MutexLock.wait();
				}
			} catch (InterruptedException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
		}//close while(true)
	}
}
