package panoply.location;

import java.util.TreeMap;
import java.util.Vector;

import panoply.location.ViewPoint;
import panoply.utils.SortedVector;
import panoply.utils.debug.*;

public class ViewPointSet {
    final static String ModuleName = "ViewPointSet";

    TreeMap<SortedVector<String>,ViewPoint> viewPointsByMacSet;
    TreeMap<Long,ViewPoint> viewPointsByTimestamp;

    ViewPointSet() {
	viewPointsByMacSet = new TreeMap<SortedVector<String>,ViewPoint>();
	viewPointsByTimestamp = new TreeMap<Long,ViewPoint>();
    }
    
    void add(SortedVector<String> macs, long timestamp, TreeMap readingSet,
	     String location) {
	if(macs == null) return;

	ViewPoint vp;
	if(viewPointsByMacSet.containsKey(macs)) {
	    vp = viewPointsByMacSet.get(macs);
	} else {
	    vp = new ViewPoint(macs);
	    viewPointsByMacSet.put(macs, vp);
	}
	vp.addReadingSet(timestamp, readingSet, location);
    }

    void add(Measurement measurement) {
	
    }

    ViewPoint getClosestMatchingViewPoint(SortedVector<String> macSet) {
	if(Debug.on) Debug.println(ModuleName, Debug.WARNING,
				   "Getting closest match...");

	ViewPoint match = viewPointsByMacSet.get(macSet);
 	
	if(match == null) {
	    for(SortedVector<String> sv : viewPointsByMacSet.keySet())
		if(sv.compareTo(macSet) < 0) {
		    if(Debug.on)
			Debug.println(ModuleName, Debug.WARNING,
				      "Following macSet: " + sv.toString());
		}
	}

	return match;
    }

    void indexByMacSet() {
	
    }
}

