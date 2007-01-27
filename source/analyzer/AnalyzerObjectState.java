package analyzer;

import java.io.*;
import java.util.StringTokenizer;
import analyzer.event.*;

/**
 * @author Nam Nguyen
 * 
 * Each object may have a state during its lifetime
 * After doing certain action, its state may change
 *
 */
public class AnalyzerObjectState implements Serializable {
	/**
	 * 
	 */
	private static final long serialVersionUID = -46809441311099142L;

	String selfGenEventID;				//	self-generated-ID of the event that
										// logs the object when the object at this state
	
	String logFileLocation;				//	which log file contained the event
										// that logs the object when it is at that state
	
	public AnalyzerObjectState(String selfgeneventid, String logfilelocation){
		selfGenEventID = selfgeneventid;
		logFileLocation = logfilelocation;
	}
	
	/**
	 * @return the self generated ID of the event
	 * that logs the object
	 */
	public String getSelfGenEventID(){
		return selfGenEventID;
	}
	
	/**
	 * @param selfgeneventid: the self generated ID of the event that logs the object
	 */
	public void setSelfGenEventID(String selfgeneventid){
		selfGenEventID = selfgeneventid;
	}								// that logs the object when it is at that state
	
	/**
	 * @return the log file contained the event
	 * that logs the object
	 */
	public String getLogFileLocation(){
		return logFileLocation;
	}
	
	/**
	 * @param selfgeneventid: the self generated ID of the event that logs the object
	 */
	public void setLogFileLocation(String logfilelocation){
		logFileLocation = logfilelocation;
	}
	
	/**
	 * @param st: String Tokenizer with preset seperator
	 * @return AnalyzerPreConditionObject
	 * @throws EventParsingException
	 */
	public static AnalyzerObjectState parse(StringTokenizer st)
				throws EventParsingException{
		String selfid = null;
		String logfileloc = null;
		while (st.hasMoreTokens()){
			String tagName = st.nextToken();
			if (AnalyzerEvent.EVENT_STATE_SELF_ID_TAG.equals(tagName)){
				selfid = AnalyzerEvent.parseString(st);				
			} else if (AnalyzerEvent.EVENT_STATE_LOG_FILE_TAG.equals(tagName)){
				logfileloc = AnalyzerEvent.parseString(st);		
			} else if (AnalyzerEvent.STATE_CLOSE_TAG.equals(tagName)){
				return new AnalyzerObjectState (selfid, logfileloc);
			} else throw new EventParsingException(EventParsingException.INVALID_TAG);
		}
		throw new EventParsingException(EventParsingException.CLOSE_TAG_EXPECT); 
	}

	/*
	 * 
	 * the string representation of this state with tags name
	 * normally used to output to logfile
	 * 
	 */
	public String toLogString() {
		/*
		newEventState = event.EVENT_STATE_SELF_ID_TAG+event.EVENT_SEPERATOR_TOKEN
		+event.getSelfGeneratedEventID()+event.EVENT_SEPERATOR_TOKEN
		+event.EVENT_STATE_LOG_FILE_TAG+event.EVENT_SEPERATOR_TOKEN
		+TraceLogger.outputLogFileName+event.EVENT_SEPERATOR_TOKEN;
		 */
		StringBuilder sb = new StringBuilder(AnalyzerEvent.EVENT_STATE_SELF_ID_TAG);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(selfGenEventID);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(AnalyzerEvent.EVENT_STATE_LOG_FILE_TAG);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(logFileLocation);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(AnalyzerEvent.STATE_CLOSE_TAG);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		return sb.toString();
	}
}
