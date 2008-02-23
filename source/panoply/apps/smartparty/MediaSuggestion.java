package panoply.apps.smartparty;

import java.io.Serializable;
import java.util.Vector;

import analyzer.object.DefaultAnalyzerObject;
import panoply.sphere.SphereID;

public class MediaSuggestion extends DefaultAnalyzerObject implements Serializable {
	
	Vector<String> suggestion;
	SphereID producerid;
	int suggestionType;
	

	
	public MediaSuggestion(Vector sugg, SphereID pid, int type) {
		super.setObjectStateAllowed(true);
		suggestion = sugg;
		producerid = pid;
		suggestionType = type;
	}
	
	public String toString() {
		StringBuffer sb = new StringBuffer();
		for(int i = 0; i<suggestion.size();i++)
			sb.append(suggestion.elementAt(i).toString()+", ");
		sb.append(" from " + producerid);
		return new String(sb);
	}
	
	public String getSuggestionAt(int i) {
		if (i < suggestion.size())
			return suggestion.elementAt(i);
		
		return null;
	}
}
