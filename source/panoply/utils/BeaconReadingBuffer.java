package panoply.utils;


import panoply.utils.TimeWindowedList;
import panoply.utils.TimeIndexedElement;

import org.placelab.core.BeaconMeasurement;
import org.placelab.core.BeaconReading;

public class BeaconReadingBuffer extends TimeWindowedList {
    /**
	 * 
	 */
	private static final long serialVersionUID = 3257847696919244856L;
	boolean mergeDuplicates;

    public BeaconReadingBuffer(long windowSize, boolean mergeDuplicates) {
    	timewindow = windowSize;
	this.mergeDuplicates = mergeDuplicates;
	
    }

    public boolean add(BeaconReading[] brs) {
	long currentTimeMillis = System.currentTimeMillis();
	BeaconMeasurement bm = new BeaconMeasurement(currentTimeMillis, brs);

	return add(new TimeIndexedElement(bm));
    }

    @Override public BeaconReading[] toArray() {
	long currentTimeMillis = System.currentTimeMillis();
	long mintime = currentTimeMillis - timewindow;
	
	TimeIndexedElement e;
	BeaconMeasurement bm = new BeaconMeasurement(currentTimeMillis,
						     mergeDuplicates);

	for(Object obj : super.toArray()) {
	    e = (TimeIndexedElement) obj;
	    if(e.time < mintime)
		super.remove(e);
	    else 
		bm.addReadings(((BeaconMeasurement) e.obj).getReadings());
	} 
	
	return bm.getReadings();
    }
}

