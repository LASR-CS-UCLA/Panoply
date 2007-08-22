package panoply.location;

import java.lang.String;
import java.util.HashMap;
import org.placelab.core.BeaconMeasurement;
import org.placelab.core.BeaconReading;
import panoply.event.*;
import panoply.sphere.*;

/*
 * This class will create a series of Threads
 * Each Threads is will run an AnomalyDetector object
 * This class will obtain the input values
 * Input Values are the frequency, and also the access point
 *    that correlates to them
 */
public class AnomalyMonitor extends EventReceiver{
	
	private int MonitorInterval = 1000;
	private double EWMAFactor = .5; 
		// the higher the value, the less impact the 
		//input value will have.
	private double Amplifier =  .4;
		// the higher the value, the more sensitive
		// the detector is.
	private double ATBetaFactor = .4;
	private SphereManager sm;

	private HashMap Detectors; //table to contain all the Detectors
	
	private int TimeProgressed; //keeps the time progressed
	
	private String testCase; //test
	
	//private Hashtable BeaconReaders; //table to contain all the collected
		//beaconReaders
	
	public AnomalyMonitor(SphereManager mySphere) {
		Detectors = new HashMap();
		TimeProgressed = 0;
		sm = mySphere;
		setOutgoingEventHandler(sm);
		sendMyEvent(new RegistryEvent(this));
	}
	
	// This funcion will get the MAC address(unique ID) for each of the AP
	@Override
	public void queueEvent(Event evt) {
		logEventQueued(evt);		// logging trace for analyzer
		
		//System.out.println("AnomalyMonitor received an event! " + evt);
		if(evt.getTypeVal() == EventType.EXTERNAL 
				&& evt.getSubTypeVal() == EventSubType.DISCOVERY) {
			BeaconMeasurement m = (BeaconMeasurement) evt.getAttachment();
			BeaconReading[] brs = m.getReadings();
			
			//progressing time
			TimeProgressed ++;
			testCase = "00:13:D4:68:D5:A6".toLowerCase();
			//debugger just test one of them
			/*if(TimeProgressed == 1){
				BeaconReading brt = brs[0];
				testCase = brt.getId();
			}*/
			
			if(brs.length == 0){
				System.out.println("brs is empty");
			}
			
			for(BeaconReading br : brs) 
			{
				
			  if(br.getId().equals(testCase)){ //testcase
					
				if(!Detectors.containsKey(br.getId()))
				{
					System.out.println("Added AP -> " + br.getId());
					
					//creating and add a new thread
					Runnable detector = new AnomalyDetector(br.getId(),
						Amplifier, EWMAFactor, ATBetaFactor, br, TimeProgressed, 
						MonitorInterval);
					
					Detectors.put(br.getId(), detector);
					//BeaconReaders.put(br.getId(), br);
					//System.out.println("Add complete");
					
					//create thread
					Thread thread = new Thread(detector);
					thread.setName(br.getId());
					thread.start();
				} else {
					System.out.println(" - No New AP - ");
					AnomalyDetector job = 
						(AnomalyDetector) Detectors.get(br.getId());
					job.reRun(br, TimeProgressed);
				}//close else
			  }//close testcase
			  /*else{
				  System.out.println("systerm got -> "
						  + m.getReadingById(testCase));
				  System.out.println("first up is -> "
						  + br.getHumanReadableName() + " "
						  + br.getId());
			  }*/
			} //close for loop
		}// close if(evt. get ...
		System.out.println("end of queueEvent, Time Progressed-> "
				+ TimeProgressed);
    }
	
	public int[] getEventInterest() {
		return new int[] { EventType.EXTERNAL, EventType.LOCATION};
	}

	public String[] getUserInterest() {
		return null;
	}
	
	public void main()
	{
		
	}
}
