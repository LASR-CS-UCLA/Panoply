package analyzer.log.io;

import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.Serializable;
import java.util.StringTokenizer;
import panoply.utils.debug.Debug;

public class HeaderFile implements Serializable{
	/**
	 * 
	 */
	private static final long serialVersionUID = 4229195889574969171L;
	
	public static long VERSION = 1;
	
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
	
	public HeaderFile(){
		numEntryWrittenBefore = -1;	// invalid
		partIndex = 0;
		version = VERSION;
	}
	
	public void generateHeader(PrintWriter outputFile){
		HeaderFile.generateHeader(outputFile, numEntryWrittenBefore, partIndex, version);
	}
	
	static public void generateHeader(PrintWriter outputFile, 
			long numEntryWritten, 
			long partindex,
			long theversion){
		outputFile.println(HEAD_START_TAG);
		outputFile.println(NUM_ENTRY_WRITTEN_TAG+SEPERATOR_TOKEN+numEntryWritten);
		outputFile.println(PART_INDEX_TAG+SEPERATOR_TOKEN+partindex);
		outputFile.println(VERSION_TAG+SEPERATOR_TOKEN+theversion);
		outputFile.println(HEAD_END_TAG);
	}

	static public HeaderFile getHeaderFile(BufferedReader inputFile){
		HeaderFile rhf = new HeaderFile();
		if (!HeaderFile.parseHeader(inputFile, rhf)) return null;
		return rhf;
	}
	
	/**
	 * @param inputFile
	 * @param headerfile : filled out if seen, otherwise untouched
	 * @return
	 */
	static public boolean parseHeader(BufferedReader inputFile, HeaderFile headerfile){
		try {
			// look for HEAD_START_TAG
			String line = inputFile.readLine();
			if (line==null) return false;
			if (!line.equals(HEAD_START_TAG)) return false;
			
			while (true){
				line = inputFile.readLine();
				if (line==null) return false;
				if (line.equals(HEAD_END_TAG)) break;
				if (!parseLine(line, headerfile)) return false;
			}	// while
			return true;
		} catch (Exception e){
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Error at parsing header file");
			return false;
		}
	}
	
	static public boolean parseLine(String line, HeaderFile headerfile){
		StringTokenizer st = new StringTokenizer(line, SEPERATOR_TOKEN);
		while (st.hasMoreTokens()) {
			String entrystr = st.nextToken();
			if (entrystr.equals(NUM_ENTRY_WRITTEN_TAG)) {
				if (!st.hasMoreTokens()) return false;
				entrystr = st.nextToken();
				try {
					headerfile.numEntryWrittenBefore = Long.parseLong(entrystr);
				} catch (Exception e) {
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING, "Error at header file "+entrystr+" in "+line);
					return false;
				}	// catch
			} else if (entrystr.equals(PART_INDEX_TAG)) {
				if (!st.hasMoreTokens()) return false;
				entrystr = st.nextToken();
				try {
					headerfile.partIndex = Long.parseLong(entrystr);
				} catch (Exception e) {
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING, "Error at header file "+entrystr+" in "+line);
					return false;
				}	// catch
			} else if (entrystr.equals(VERSION_TAG)) {
				if (!st.hasMoreTokens()) return false;
				entrystr = st.nextToken();
				try {
					headerfile.version = Long.parseLong(entrystr);
				} catch (Exception e) {
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING, "Error at header file "+entrystr+" in "+line);
					return false;
				}	// catch
			}  
		}	// while
		return true;
	}
}
