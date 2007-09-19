package analyzer.log.processor;

import analyzer.event.*;

public class PossibleProblem {
	AnalyzerEvent suspectAnalyzerEvent = null;
	String problemDetail = null;
	
	public static final String ERROR_AT_LOWER_LEVEL = "Possibly due to error at lower layer";
	
	public PossibleProblem(AnalyzerEvent suspectanaevent, String problemdetail){
		suspectAnalyzerEvent = suspectanaevent;
		problemDetail = problemdetail;
	}
	
	public PossibleProblem(AnalyzerEvent suspectanaevent){
		this(suspectanaevent, null);
	}
	
	public AnalyzerEvent getSuspectAnalyzerEvent(){
		return suspectAnalyzerEvent;
	} 
	
	public String getProblemDetail(){
		return problemDetail;
	}
	
	public void setProblemDetail(String problemdetail){
		problemDetail = problemdetail;		
	}
}
