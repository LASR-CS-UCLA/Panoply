package panoply.location;

import java.util.TreeMap;
import java.util.Vector;

import panoply.location.ViewPoint;
import panoply.utils.SortedVector;

public class ViewPointSet {
    TreeMap<SortedVector<String>,ViewPoint> viewPoints;

    ViewPointSet() {
	viewPoints = new TreeMap<SortedVector<String>,ViewPoint>();
    }
    
    void add(SortedVector<String> macs, long timestamp, TreeMap readingSet,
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
    }
}
