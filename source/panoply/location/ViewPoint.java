package panoply.location;

import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Vector;

import panoply.utils.SortedVector;
import panoply.utils.SparseMatrix;

import panoply.sphere.SpherePrefs;
import panoply.utils.debug.*;

public class ViewPoint {
	final static String ModuleName = "ViewPoint";

	static int chunkiness = SpherePrefs.getIntProperty("ViewPointChunkiness",20);
	static boolean useFuzzyGet = SpherePrefs.getBooleanProperty("ViewPointUseFuzzyGet",false);
	static int fuzziness = SpherePrefs.getIntProperty("ViewPointFuzziness",0);
	
	Vector<Long> timestamps;
	SortedVector<String> macs;

	TreeMap<SortedVector<String>,SparseMatrix<TreeMap<String,Integer>>> matrices;
	TreeMap<SortedVector<String>,Integer> weights;

	ViewPoint() {
		timestamps = new Vector<Long>();
	}

	ViewPoint(SortedVector<String> macs) {
		this.macs = macs;
		timestamps = new Vector<Long>();

		matrices = new TreeMap<SortedVector<String>,SparseMatrix<TreeMap<String,Integer>>>();
		weights = new TreeMap<SortedVector<String>,Integer>();

		for(SortedVector<String> pair : allPairs(macs))
			matrices.put(pair, new SparseMatrix<TreeMap<String,Integer>>(new TreeMap<String,Integer>()));
	}

	void addReadingSet(long timestamp, TreeMap<String,Double> readingSet,
					   String location) {
		timestamps.add(timestamp);
		int row, col;

		// assert macs.size() == readingSet.size();
		for(SortedVector<String> sv : matrices.keySet()) {
			row = readingSet.get(sv.get(0)).intValue()/chunkiness;
			col = readingSet.get(sv.get(1)).intValue()/chunkiness;

			updateMatrix(sv, row, col, location);
			updateWeight(sv);
		}
	}

	TreeSet<SortedVector<String>> allPairs(SortedVector<String> macs) {
		SortedVector<String> sv;
		TreeSet<SortedVector<String>> pairs;
		pairs = new TreeSet<SortedVector<String>>();

		for(int i = 0; i < macs.size(); ++i) {
			for(int j = i+1; j < macs.size(); ++j) {
				sv = new SortedVector<String>();
				sv.insert(macs.get(i));
				sv.insert(macs.get(j));
				pairs.add(sv);
			}
		}
		return pairs;
	}


	void updateMatrix(SortedVector<String> sv,
					  int row, int col, String location) {
		TreeMap<String,Integer> entry = matrices.get(sv).modify(row, col);
		int magnituge = 1;

		if(entry.containsKey(location))
			magnituge += entry.get(location);
		entry.put(location, magnituge);
	}

	void updateWeight(SortedVector<String> sv) {
		int weight = 1;

		if(weights.containsKey(sv))
			weight += weights.get(sv);
		weights.put(sv, weight);
	}

	TreeMap<String,Double> getPairProbs(TreeMap<String,Double> readings) {
		TreeMap<String,Double> probabilties = new TreeMap<String,Double>();
		SortedVector<String> sv = new SortedVector<String>();

		for(String mac : readings.keySet())
			sv.insert(mac);

		int row = readings.get(sv.get(0)).intValue()/chunkiness;
		int col = readings.get(sv.get(1)).intValue()/chunkiness;

		TreeMap<String,Integer> entry;

		if(useFuzzyGet) {
			if(Debug.on)
				Debug.println(ModuleName, Debug.EXTRAINFO, 
							  "Using fuzzyGet");
			Vector<TreeMap<String,Integer>> entrySet =
				matrices.get(sv).fuzzyGet(row, col, fuzziness);
			
			entry = mergeTreeMaps(entrySet);

			if(entry == null || entry.isEmpty()) {
				if(Debug.on)
					Debug.println(ModuleName, Debug.EXTRAINFO,
								  "(" + row + ", " + col + ") not found " + 
								  "in fuzzyGet with fuzziness " + fuzziness + 
								  "TheVoid gets a point.");
				probabilties.put("TheVoid", 1.0);
				return probabilties;
			}
		} else {
			if(Debug.on)
				Debug.println(ModuleName, Debug.EXTRAINFO, "Using exact get.");
			
			entry = matrices.get(sv).get(row, col);
			
			if(entry == null || entry.isEmpty()) {
				if(Debug.on)
					Debug.println(ModuleName, Debug.EXTRAINFO,
								  "(" + row + ", " + col + ") " + 
								  "not in matrix. " + 
								  "TheVoid gets a point.");
				probabilties.put("TheVoid", 1.0);
				return probabilties;
			}
		}

		double totalReadings = 0;
		for(Integer i : entry.values())
			totalReadings += i;

		for(String location : entry.keySet()) {
			probabilties.put(location, entry.get(location) / totalReadings);
			if(Debug.on)
				Debug.println(ModuleName, Debug.DETAIL,
							  "Found (" + row + ", " + col + ") in matrix. " +
							  "magnituge is: " + entry.get(location));
		}

		if(Debug.on) 
			Debug.println(ModuleName, Debug.DETAIL,
						  "Total readings : " + totalReadings);

		return probabilties;
	}

	TreeMap<String,Double> checkReadingSet(TreeMap<String,Double> readingSet) {
		TreeMap<String,Double> probabilities = new TreeMap<String,Double>();

		if(readingSet == null) {
			if(Debug.on) Debug.println(ModuleName, Debug.WARNING,
									   "readingSet is null! returning null!");
			return null;
		}
		if(readingSet.size() == 0) {
			if(Debug.on)
				Debug.println(ModuleName, Debug.INFO,
							  "Got empty reading set. Returning TheVoid.");
			probabilities.put("TheVoid", 1.0);
			return probabilities;
		}

		SortedVector<String> macs = new SortedVector<String>();
		TreeMap<String,Double> pair = new TreeMap<String,Double>();
		double total = 0;

		for(String mac : readingSet.keySet())
			macs.insert(mac);

		SortedVector<String> intersection = macs.intersection(this.macs);
		TreeSet<SortedVector<String>> pairs = allPairs(intersection);

		if(pairs.size() > 0) {
			for(SortedVector<String> sv : pairs) {
				pair.clear();
				for(String mac : sv)
					pair.put(mac, readingSet.get(mac));

				incrementProbs(probabilities, getPairProbs(pair));
				++total;
			}
		} else {
			if(Debug.on)
				Debug.println(ModuleName, Debug.MOREINFO,
							  "Reading intersection produced no pairs... ");
			if(Debug.on) Debug.println(ModuleName, Debug.WARNING,
									   "TODO: retrieve singleton readings");
		}

		return avgProbs(probabilities,total);
	}

	void incrementProbs(TreeMap<String,Double> oldProbs,
						TreeMap<String,Double> newProbs) {
		/*if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
		  "probs1 has keySet size: " +
		  probs1.keySet().size() + 
		  " and probs2 has keySet size: " +
		  probs2.keySet().size());

		  assert (probs1.keySet().equals(probs2.keySet()) ||
		  probs1.keySet().size() == 0 ||
		  (probs1.keySet().size() == probs2.keySet().size()+1 &&
		  !probs1.containsKey("TheVoid") && 
		  probs2.containsKey("TheVoid")) ||
		  (probs2.keySet().size() == probs1.keySet().size()+1 &&
		  probs1.containsKey("TheVoid") &&
		  !probs2.containsKey("TheVoid")));*/

		for(String location : newProbs.keySet()) {
			double oldProb = 0;
			if(oldProbs.containsKey(location))
				oldProb = oldProbs.get(location);

			if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
									   "Adding " + oldProb +
									   " and " + newProbs.get(location) + 
									   " for location: " + location);
			oldProbs.put(location, oldProb + newProbs.get(location));
		}
	}

	TreeMap<String,Double> avgProbs(TreeMap<String,Double> probs, double total) {
		TreeMap<String,Double> avgProbs = new TreeMap<String,Double>();

		for(String location : probs.keySet())
			avgProbs.put(location, probs.get(location) / total);

		return avgProbs;
	}

	public int numMacs() {
		return macs.size();
	}

	public String toString() {
		return "(" + timestamps + ", " + macs + 
			", timestamps: " + timestamps.size() +
			", macs: " + macs.size() + ")";
	}

	TreeMap<String,Integer> mergeTreeMaps(Vector<TreeMap<String,Integer>> v) {
		TreeMap<String,Integer> mergedMap = new TreeMap<String,Integer>();
		for(TreeMap<String,Integer> t : v)
			for(Map.Entry<String,Integer> e : t.entrySet()) {
				String key = e.getKey();
				int value = e.getValue();
				
				if(mergedMap.containsKey(key))
					value += mergedMap.get(key);
				mergedMap.put(key, value);
			}
		return mergedMap;
	}
}
