package panoply.location;

import java.util.TreeMap;
import java.util.Vector;

import panoply.location.ViewPoint;
import panoply.sphere.SpherePrefs;
import panoply.utils.SortedVector;
import panoply.utils.debug.*;

public class ViewPointSet {
    final static String ModuleName = "ViewPointSet";

    static int subSetMaxDiff = SpherePrefs.getIntProperty("ViewPointSetSubSetMaxDiff",2);
    static int superSetMaxDiff = SpherePrefs.getIntProperty("ViewPointSetSuperSetMaxDiff",2);
    static int substitutionMaxDiff = SpherePrefs.getIntProperty("ViewPointSetSubstitutionMaxDiff",2);
    static int substitutionMaxSubs = SpherePrefs.getIntProperty("ViewPointSetSubstitutionMaxSubs",3);

    static int minMatchMacs = SpherePrefs.getIntProperty("ViewPointSetMinMatchMacs",2);
    
    TreeMap<SortedVector<String>,ViewPoint> viewPoints;

    ViewPointSet() {
	viewPoints = new TreeMap<SortedVector<String>,ViewPoint>();
    }
    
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
 	
	if(match != null) {
	    if(Debug.on)
		Debug.println(ModuleName, Debug.EXTRAINFO,
			      "Found exact match: " + match.toString());
	    if(match.numMacs() < minMatchMacs) {
		if(Debug.on)
		    Debug.println(ModuleName, Debug.EXTRAINFO,
				  "Match is smaller than " + minMatchMacs +
				  ". Skipping...");
	    } else return match;

	} else if(Debug.on)
	    Debug.println(ModuleName, Debug.EXTRAINFO,
			  "Can't find exact match.");
	
	match = getSubset(macSet, subSetMaxDiff);
	
	if(match != null) {
	    if(Debug.on)
		Debug.println(ModuleName, Debug.EXTRAINFO,
			      "Found subset match: " + match.toString());
	    if(match.numMacs() < minMatchMacs) {
		if(Debug.on)
		    Debug.println(ModuleName, Debug.EXTRAINFO,
				  "Match is smaller than " + minMatchMacs +
				  ". Skipping...");
	    } else return match;
	}
	
	match = getSuperset(macSet, superSetMaxDiff);
	
	if(match != null) {
	    if(Debug.on)
		Debug.println(ModuleName, Debug.EXTRAINFO,
			      "Found superset match: " + match.toString());
	    if(match.numMacs() < minMatchMacs) {
		if(Debug.on)
		    Debug.println(ModuleName, Debug.EXTRAINFO,
				  "Match is smaller than " + minMatchMacs +
				  ". Skipping...");
	    } else return match;
	}
	
	match = getSubstitution(macSet,
				substitutionMaxSubs,
				substitutionMaxDiff);
	
	if(match != null) {
	    if(Debug.on)
		Debug.println(ModuleName, Debug.EXTRAINFO,
			      "Found substitution match: " + match.toString());
	    if(match.numMacs() < minMatchMacs) {
		if(Debug.on)
		    Debug.println(ModuleName, Debug.EXTRAINFO,
				  "Match is smaller than " + minMatchMacs +
				  ". Skipping..."); 
	    } else return match;
	}

	if(Debug.on)
	    Debug.println(ModuleName, Debug.EXTRAINFO,
			  "Didn't end up finding any acceptable match.");
	return null;
    }

    ViewPoint getSubset(SortedVector<String> macSet, int maxDiff) {
	for(SortedVector<String> sv : viewPoints.keySet()) {
	    if(sv.size() < macSet.size() - maxDiff)
		continue;
	    if(sv.isSubset(macSet))
		return viewPoints.get(sv);
	}
	return null;
    }

    ViewPoint getSuperset(SortedVector<String> macSet, int maxDiff) {
	for(SortedVector<String> sv : viewPoints.keySet()) {
	    if(sv.size() > macSet.size() + maxDiff)
		continue;
	    if(sv.isSuperset(macSet))
		return viewPoints.get(sv);
	}
	return null;
    }

    ViewPoint getSubstitution(SortedVector<String> macSet, 
			      int maxSubs,
			      int maxDiff) {
	SortedVector<String> intersection;

	for(SortedVector<String> sv : viewPoints.keySet()) {
	    if(sv.size() < macSet.size() - maxDiff ||
	       sv.size() > macSet.size() + maxDiff)
		continue;
	    intersection = sv.intersection(macSet);	
	    
	    if(intersection.size() < macSet.size() - maxSubs)
		continue;
	    return viewPoints.get(sv);
	}
	    
	return null;
    }
}

