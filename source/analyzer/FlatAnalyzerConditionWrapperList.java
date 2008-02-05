package analyzer;

import java.util.Vector;

import analyzer.object.AnalyzerConditionWrapperObject;

public class FlatAnalyzerConditionWrapperList extends AnalyzerConditionWrapperList {
	Vector<AnalyzerConditionWrapperObject> conditionWrapperObjectVector = new Vector();
	
	public FlatAnalyzerConditionWrapperList(){
		super();
	}
}
