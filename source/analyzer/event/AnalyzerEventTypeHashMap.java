package analyzer.event;

import java.util.*;

public class AnalyzerEventTypeHashMap<V> extends HashMap<AnalyzerEventType, V>{
	public AnalyzerEventTypeHashMap(int expectedSize){
		super(expectedSize);
	}
	
	public Vector<AnalyzerEventType> toVector(){
		if (this.size()==0) return null;
		Set<AnalyzerEventType> typeSet = keySet();
		Vector<AnalyzerEventType> typeVector = new Vector<AnalyzerEventType>(typeSet.size());
		for (AnalyzerEventType type:typeSet){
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
