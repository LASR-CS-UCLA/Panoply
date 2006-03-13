package panoply.location;

import java.util.TreeMap;
import java.util.Vector;

import panoply.location.ViewPoint;
import panoply.utils.SortedVector;
import panoply.utils.debug.*;

public class ViewPointSet {
    final static String ModuleName = "ViewPointSet";

    TreeMap<SortedVector<String>,ViewPoint> viewPoints;

    ViewPointSet() {
	viewPoints = new TreeMap<SortedVector<String>,ViewPoint>();
    }
    
    /*void add(SortedVector<String> macs, long timestamp, TreeMap readingSet,
	     String location) {
	if(macs == null) return;

	ViewPoint vp;
	if(viewPoints.containsKey(macs)) {
	    vp = viewPoints.get(macs);
	} else {
	    vp = new ViewPoint(macs);
	    viewPoints.put(macs, vp);
	}
	vp.addReadingSet(timestamp, readingSet, location);
	}*/

    void add(Measurement measurement) {
	SortedVector<String> macs = measurement.getMacSet();
	long timestamp = measurement.getTimestamp();
	TreeMap<String,Double> readingSet = measurement.getReadingSet();
	String location = measurement.getLocation();

	ViewPoint vp = viewPoints.get(macs);
	if(vp == null) {
	    vp = new ViewPoint(macs);
	    viewPoints.put(macs, vp);
	}
	
	vp.addReadingSet(timestamp, readingSet, location);
    }

    ViewPoint getClosestMatchingViewPoint(SortedVector<String> macSet) {
	if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
				   "Getting closest match...");

	ViewPoint match = viewPoints.get(macSet);
 	
	SortedVector<String> lastsv = null;
	if(match == null) {
	    if(Debug.on)
		Debug.println(ModuleName, Debug.EXTRAINFO,
			      "Can't find exact match");

	    for(SortedVector<String> sv : viewPoints.keySet()) {
		if(sv.compareTo(macSet) > 0) {
		    if(Debug.on)
			Debug.println(ModuleName, Debug.EXTRAINFO,
				      "Following macSet: " + sv.toString());
		}
	    lastsv = sv;
	    }
	}
	if(Debug.on && lastsv != null)
	    Debug.println(ModuleName, Debug.EXTRAINFO,
			  "Preceeding macSet: " +
			  lastsv.toString());
	if(Debug.on && match != null)
	    Debug.println(ModuleName, Debug.EXTRAINFO,
			  "Found exact match: " + match.toString());
	return match;
    }
}

