package analyzer.log.io;

import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.Serializable;
import java.util.*;
import panoply.utils.debug.Debug;
import analyzer.*;
import analyzer.utils.AttributeList;

public class HeaderFile implements Serializable{
	/**
	 * 
	 */
	private static final long serialVersionUID = 4229195889574969171L;
	
	public static long CURRENT_VERSION = 2;
	
	public static String ModuleName = "HeaderFile";
	public static String HEAD_START_TAG = "<head-start>";
	public static String HEAD_END_TAG = "<head-end>";
	public static String SEPERATOR_TOKEN = "^";
	public static String NUM_ENTRY_WRITTEN_TAG = "num-written";
	public static String PART_INDEX_TAG = "part-index";
	public static String VERSION_TAG = "version";
	
	public long numEntryWrittenBefore;
	public long partIndex;
	public long version;
	
	Vector<AttributeList> attributeListVector = new Vector<AttributeList>();
	
	
	public HeaderFile(){
		numEntryWrittenBefore = -1;	// invalid
		partIndex = 0;
		version = CURRENT_VERSION;
	}
	
	public void setAttributeListVector(Vector<AttributeList> attributelistvector){
		attributeListVector = attributelistvector;
	}
	
	public void addAttributeList(AttributeList attrlst){
		attributeListVector.add(attrlst);
	}
	
	public AttributeList findAttribute(String attr){
		if (attributeListVector==null) return null;
		for (int i=0; i<attributeListVector.size(); i++){
			AttributeList attrlst = attributeListVector.get(i);
			if (attrlst.isAttributeMatched(attr)) return attrlst;
		}
		return null;
	}
	
	public void generateHeader(PrintWriter outputFile){
		HeaderFile.generateHeader(outputFile, numEntryWrittenBefore, 
					partIndex, version, attributeListVector);
	}
	
	static public void generateHeader(PrintWriter outputFile, 
			long numEntryWritten, 
			long partindex,
			long theversion,
			Vector<AttributeList>extratags){
		outputFile.println(HEAD_START_TAG);
		outputFile.println(VERSION_TAG+SEPERATOR_TOKEN+theversion);
		outputFile.println(NUM_ENTRY_WRITTEN_TAG+SEPERATOR_TOKEN+numEntryWritten);
		outputFile.println(PART_INDEX_TAG+SEPERATOR_TOKEN+partindex);
		if (extratags!=null){
			for (int i=0; i<extratags.size(); i++){
				AttributeList attrlst = extratags.get(i);
				for (int j=0; j<attrlst.size(); j++){
					outputFile.print(attrlst.get(j)+SEPERATOR_TOKEN);
				}
				outputFile.println();
			}
		}
		outputFile.println(HEAD_END_TAG);
		outputFile.flush();
	}

	static public HeaderFile getHeaderFile(BufferedReader inputFile){
		HeaderFile rhf = new HeaderFile();
		if (!rhf.parseHeader(inputFile)) return null;
		return rhf;
	}
	
	/**
	 * @param inputFile
	 * @param headerfile : filled out if seen, otherwise untouched
	 * @return
	 */
	public boolean parseHeader(BufferedReader inputFile){
		try {
			// look for HEAD_START_TAG
			String line = inputFile.readLine();
			if (line==null) return false;
			if (!line.equals(HEAD_START_TAG)) return false;
			
			while (true){
				line = inputFile.readLine();
				if (line==null) return false;
				if (line.equals(HEAD_END_TAG)) break;
				if (!parseLine(line)) return false;
			}	// while
			return true;
		} catch (Exception e){
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Error at parsing header file");
			return false;
		}
	}
	
	public boolean parseLine(String line){
		StringTokenizer st = new StringTokenizer(line, SEPERATOR_TOKEN);
		while (st.hasMoreTokens()) {
			String entrystr = st.nextToken();
			if (entrystr.equals(NUM_ENTRY_WRITTEN_TAG)) {
				if (!st.hasMoreTokens()) return false;
				entrystr = st.nextToken();
				try {
					numEntryWrittenBefore = Long.parseLong(entrystr);
				} catch (Exception e) {
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING, "Error at header file "+entrystr+" in "+line);
					return false;
				}	// catch
			} else if (entrystr.equals(PART_INDEX_TAG)) {
				if (!st.hasMoreTokens()) return false;
				entrystr = st.nextToken();
				try {
					partIndex = Long.parseLong(entrystr);
				} catch (Exception e) {
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING, "Error at header file "+entrystr+" in "+line);
					return false;
				}	// catch
			} else if (entrystr.equals(VERSION_TAG)) {
				if (!st.hasMoreTokens()) return false;
				entrystr = st.nextToken();
				try {
					version = Long.parseLong(entrystr);
				} catch (Exception e) {
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING, "Error at header file "+entrystr+" in "+line);
					return false;
				}	// catch
				if (version!=CURRENT_VERSION){
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING, "Version "+version+" is different from current version "+CURRENT_VERSION);
					return false;
				}
			} else {
				AttributeList lst = new AttributeList(entrystr);
				while (st.hasMoreTokens()){
					entrystr = st.nextToken();
					lst.add(entrystr);
				}
				attributeListVector.add(lst);
			}
		}	// while
		return true;
	}
}
