package analyzer.object;

import java.util.*;

public class AnalyzerObjectTypeHashMap <V> extends HashMap<AnalyzerObjectType, V>{
	/**
	 * 
	 */
	private static final long serialVersionUID = 8004938744038115040L;

	public AnalyzerObjectTypeHashMap(int expectedSize){
		super(expectedSize);
	}
	
	/**
	 * Convert from HashMap into a vector of event types sorted alphabetical
	 * 
	 * @return the vector of event types sorted alphabetical
	 */
	public Vector<AnalyzerObjectType> toVector(){
		if (this.size()==0) return null;
		Set<AnalyzerObjectType> typeSet = keySet();
		Vector<AnalyzerObjectType> typeVector = new Vector<AnalyzerObjectType>(typeSet.size());
		for (AnalyzerObjectType type:typeSet){
			boolean added = false;
			for (int i=0; i<typeVector.size(); i++){
				if (type.compare(typeVector.get(i))<0) {
					typeVector.add(i, type);
					added = true;
					break;
				}
			}
			if (!added) typeVector.add(type);
		}
		return typeVector;
	}
	
}
