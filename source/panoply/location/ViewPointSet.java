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
    //static int substitutionMaxDiff = SpherePrefs.getIntProperty("ViewPointSetSubstitutionMaxDiff",2);
    //static int substitutionMaxSubs = SpherePrefs.getIntProperty("ViewPointSetSubstitutionMaxSubs",3);
    static int substitutionMaxInserts = SpherePrefs.getIntProperty("ViewPointSetSubstitutionMaxInserts",2);
    static int substitutionMaxDeletes = SpherePrefs.getIntProperty("ViewPointSetSubstitutionMaxDeletes",3);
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
					Debug.println(ModuleName, Debug.WARNING,
								  "Exact match is smaller than " +
								  minMatchMacs +
								  ". Returning exact match anyway...");
			}
			return match;
		}
		if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO,
								   "Can't find exact match.");
	
		match = getSubset(macSet, subSetMaxDiff, minMatchMacs);
	
		if(match != null) {
			if(Debug.on) {
				Debug.println(ModuleName, Debug.EXTRAINFO, 
							  "Found subset match: ");
				Debug.println(ModuleName, Debug.DETAIL, match.toString());
			}
			return match;
		}
	
		match = getSuperset(macSet, superSetMaxDiff, minMatchMacs);
	
		if(match != null) {
			if(Debug.on) {
				Debug.println(ModuleName, Debug.EXTRAINFO,
							  "Found superset match: ");
				Debug.println(ModuleName, Debug.EXTRAINFO, match.toString());
			}
			return match;
		}
	
		match = getSubstitution(macSet,
								substitutionMaxInserts,
								substitutionMaxDeletes,
								minMatchMacs);
	
		if(match != null) {
			if(Debug.on) {
				Debug.println(ModuleName, Debug.EXTRAINFO,
							  "Found substitution match: ");
				Debug.println(ModuleName, Debug.EXTRAINFO, match.toString());
			}
			return match;
		}

		if(Debug.on)
			Debug.println(ModuleName, Debug.EXTRAINFO,
						  "Didn't end up finding any acceptable match.");
		return null;
    }
    
    ViewPoint getSubset(SortedVector<String> macSet,
						int maxDiff,
						int minMatchMacs) {
		ViewPoint match;
	
		for(SortedVector<String> sv : viewPoints.keySet()) {
			if(sv.size() < macSet.size() - maxDiff)
				continue;
			if(sv.isSubset(macSet)) {
				if(sv.intersection(macSet).size() >= minMatchMacs)
					return viewPoints.get(sv);
				if(Debug.on)
					Debug.println(ModuleName, Debug.EXTRAINFO,
								  "Intersection is smaller than " +
								  minMatchMacs +
								  ". Skipping...");
			}
		}
		return null;
    }
    
    ViewPoint getSuperset(SortedVector<String> macSet,
						  int maxDiff,
						  int minMatchMacs) {
		for(SortedVector<String> sv : viewPoints.keySet()) {
			if(sv.size() > macSet.size() + maxDiff)
				continue;
			if(sv.isSuperset(macSet)) {	
				if(sv.intersection(macSet).size() >= minMatchMacs)
					return viewPoints.get(sv);
				if(Debug.on)
					Debug.println(ModuleName, Debug.EXTRAINFO,
								  "Intersection is smaller than " +
								  minMatchMacs +
								  ". Skipping...");
			}
		}
		return null;
    }
    
    ViewPoint getSubstitution(SortedVector<String> macSet, 
							  int maxInserts,
							  int maxDeletes,
							  int minMatchMacs) {
		SortedVector<String> intersection;
		int intersectionSize;

		for(SortedVector<String> sv : viewPoints.keySet()) {
			intersection = sv.intersection(macSet);	
			intersectionSize = intersection.size();
	    
			if(intersectionSize < macSet.size() - maxDeletes) {
				if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
										   "More than " + maxDeletes +
										   " deletes. Skipping...");
				continue;
			}

			if(intersectionSize + maxInserts < sv.size()) {
				if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
										   "More than " + maxInserts +
										   " inserts. Skipping...");
				continue;
			}

			if(intersectionSize < minMatchMacs) {
				if(Debug.on)
					Debug.println(ModuleName, Debug.EXTRAINFO,
								  "Intersection is smaller than " +
								  minMatchMacs +
								  ". Skipping...");		
				continue;
			}
	    
			return viewPoints.get(sv);
		}
		if(Debug.on)
			Debug.println(ModuleName, Debug.DETAIL,
						  "Too many substitutions required, giving up...");
		return null;
	}

    /*    ViewPoint getSubstitution(SortedVector<String> macSet, 
		  int maxSubs,
		  int maxDiff,
		  int minMatchMacs) {
		  SortedVector<String> intersection;
		  int minIntersectionSize;
	
		  minIntersectionSize = Math.max(macSet.size() - maxSubs, minMatchMacs);
	
	
		  for(SortedVector<String> sv : viewPoints.keySet()) {
		  if(sv.size() < macSet.size() - maxDiff ||
		  sv.size() > macSet.size() + maxDiff)
		  continue;
	    
		  intersection = sv.intersection(macSet);	
		  if(intersection.size() >= minIntersectionSize)
		  return viewPoints.get(sv);
	    
		  if(Debug.on)
		  if(intersection.size() < minMatchMacs) {
		  Debug.println(ModuleName, Debug.EXTRAINFO,
		  "Match is smaller than " +
		  minMatchMacs +
		  ". Skipping...");
		  } else {
		  Debug.println(ModuleName, Debug.DETAIL,
		  "Too many substitutions, giving up...");
		  }
		  }
		  return null;
		  }*/
}
