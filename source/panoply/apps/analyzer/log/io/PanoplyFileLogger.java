package panoply.apps.analyzer.log.io;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Vector;
import panoply.apps.analyzer.log.PanoplyLogFragmentContent;
import panoply.apps.analyzer.log.PanoplyLogFragmentDescriptor;
import panoply.utils.debug.Debug;
import analyzer.log.LogEntry;
import analyzer.log.io.TraceLogger;
import analyzer.log.LogFragmentDescriptor;

public class PanoplyFileLogger extends TraceLogger {
	public static String ModuleName = "PanoplyFileLogger";


	static public LogFileStatus getAllLogFileStatus(
			boolean isParseFirstLastTraceObject) {
		return getAllLogFileStatus(TraceLogger.getLogDir(),
				isParseFirstLastTraceObject);
	}

	static public LogFileStatus getAllLogFileStatus(String pathDir,
			boolean isParseFirstLastTraceObject) {
		if (pathDir == null)
			return null;
		File parentDir = new File(pathDir);
		if (!parentDir.isDirectory() || !parentDir.canRead())
			return null;
		LogFileStatus lfs = new LogFileStatus();
		lfs.logDirName = pathDir;
		lfs.logFileDes = new Vector();
		lfs.relFileDes = new Vector();
		for (File f : parentDir.listFiles()) {
			if (f.getName().endsWith(TraceLogger.logFileExtension[EVENT_DETAIL_LOG_FILE_IDX])) {
				PanoplyLogFragmentDescriptor lfd = new PanoplyLogFragmentDescriptor();
				if (!loadLogFileStatus(lfd, f, isParseFirstLastTraceObject)){
					removeFile(
							pathDir,
							f.getName(),
							LogCollector.DEFAULT_COLLECTED_LOG_DIR_FILE_MARKER_NAME);
					continue;
				}
				lfd.dirName = pathDir;
				lfs.logFileDes.add(lfd);
			}
			if (f.getName().endsWith(TraceLogger.logFileExtension[EVENT_RELATION_LOG_FILE_IDX])) {
				PanoplyLogFragmentDescriptor lfd = new PanoplyLogFragmentDescriptor();
				if (!loadLogFileStatus(lfd, f, isParseFirstLastTraceObject)){
					removeFile(
							pathDir,
							f.getName(),
							LogCollector.DEFAULT_COLLECTED_LOG_DIR_FILE_MARKER_NAME);
					continue;
				}
				lfd.dirName = pathDir;
				lfs.relFileDes.add(lfd);
			}
		} // for
		return lfs;
	}

	/*
	static public void updateAllLogFileStatus(String pathDir,
			HashMap<String, LogFragmentDescriptor> logFileDesMap,
			String extension) {
		if ((pathDir == null) || (logFileDesMap == null))
			return;
		File parentDir = new File(pathDir);
		if (!parentDir.isDirectory() || !parentDir.canRead())
			return;
		for (File f : parentDir.listFiles()) {
			if (f.getName().endsWith(extension)) {
				LogFragmentDescriptor lfd = loadLogFileStatus(f, false); // no
																				// need
																				// to
																				// parse
																				// entry's
																				// detail
				if ((lfd == null) || (lfd.endEntryIndex < 0))
					continue;
				lfd.dirName = pathDir;
				logFileDesMap.put(lfd.fileName, lfd);
			}
		} // for
	}
	*/
	

	/**
	 * Read entries from a log file starting from a certain index
	 * and store all raw content in PanoplyLogFragmentContent
	 * 
	 * @param path
	 * @param filename
	 * @param startEntry: starting entry to read
	 * @param maxNumEntryToRead
	 * @return	the content (raw text data)
	 */
	public static PanoplyLogFragmentContent readFile(String path,
			String filename, long startEntry, long maxNumEntryToRead) {
		File logFile = TraceLogger.verifyFileToRead(path, filename, false);
		PanoplyLogFragmentContent lfc = new PanoplyLogFragmentContent();
		lfc.dirName = path;
		lfc.fileName = filename;
		readFile(logFile, startEntry, lfc, maxNumEntryToRead);
		if (lfc.startEntryIndex == -1)
			return null;
		else
			return lfc;
	}

	/**
	 * Read entries from a log file starting from a certain index
	 * and store all raw content as string buffer in lfc
	 * 
	 * @param logFile:
	 *            MUST be a valid log file
	 * @param startEntry:
	 *            starting entry to read
	 * @param lfc:
	 *            return entry
	 * @param maxNumEntryToRead:
	 *            maximum number of entry to read
	 * 
	 * If no entry is found/satisfied, return lfc.startEntryIndex==-1
	 */
	protected static void readFile(File logFile, long startEntry,
			PanoplyLogFragmentContent lfc, long maxNumEntryToRead) {
		try {
			lfc.endEntryIndex = -1;
			lfc.startEntryIndex = -1;
			BufferedReader inputLogFile = lfc.getHeaderFile(logFile);
			if (startEntry == 0) {
				if (lfc.headerFile == null) {
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING,
								"Error when parsing header file "
										+ logFile.getName());
					inputLogFile.close();
					return;
				}
			}
			String line;
			StringBuffer sb = new StringBuffer();
			lfc.setRawContent(sb);
			for (line = inputLogFile.readLine(); line != null; line = inputLogFile.readLine()) {
				// get the entry info
				LogEntry logEntry = new LogEntry();
				//if (!getLogEntry(line, logEntry, false, null)) {
				if (!logEntry.parse(line, false, null)){
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING,
								"Error at readfile in " + line);
					inputLogFile.close();
					return;
				}
				// only process entry starting from startEntry
				if (logEntry.subIndex >= startEntry) {
					if (lfc.startEntryIndex == -1)
						lfc.startEntryIndex = logEntry.subIndex;
					sb.append(line);
					sb.append("\r\n");
					lfc.endEntryIndex = logEntry.subIndex;
					if (lfc.endEntryIndex - lfc.startEntryIndex > maxNumEntryToRead)
						break;
				}
			}
			inputLogFile.close();
			return;
		} catch (IOException e) {
			return;
		}
	}
	
	public static void appendLogFile(LogFragmentDescriptor lfd,
			PanoplyLogFragmentContent lfc) {
		if (lfd.dirName == null)
			return;
		File parentDBDir = new File(lfd.dirName);
		if ((parentDBDir == null) || !parentDBDir.isDirectory()
				|| !parentDBDir.canWrite()) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Invalid Dir Name "
						+ lfd.dirName + " when performing deleting log "
						+ lfd.fileName);
			return;
		}
		File logFile = new File(parentDBDir, lfd.fileName);
		try {
			if ((logFile == null)
					|| (!logFile.exists() && !logFile.createNewFile())) {
				if (Debug.on)
					Debug.print(ModuleName, Debug.WARNING,
							"Cannot create log file " + lfd.dirName + " "
									+ lfd.fileName);
				return;
			}
		} catch (Exception e) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING,
						"Cannot create log file " + lfd.dirName + " "
								+ lfd.fileName);
			return;
		}
		if (lfd.endEntryIndex != lfc.startEntryIndex - 1) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Mismatch entry index "
						+ lfd.endEntryIndex + " " + lfc.startEntryIndex);
			return;
		}
		StringBuffer sb = lfc.getRawContent();
		if (sb == null)
			return;
		try {
			PrintWriter outputLogFile = new PrintWriter(new BufferedWriter(
					new FileWriter(logFile, true)));
			if (lfc.startEntryIndex == 0) {
				// first entry, need to generate headerfile
				if (lfc.headerFile == null) {
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING,
								"Cannot find header in PanoplyLogFragmentContent to append to log file "
										+ lfd.dirName + " " + lfd.fileName);
					return;
				}
				lfc.headerFile.generateHeader(outputLogFile);
			}
			outputLogFile.print(sb.toString());
			if (Debug.on)
				Debug.print(ModuleName, Debug.INFO, "Appended "
						+ (lfc.endEntryIndex - lfc.startEntryIndex + 1)
						+ " entries from " + lfc.startEntryIndex + " to "
						+ lfc.endEntryIndex + " for log file " + lfd.fileName);
			outputLogFile.close();
		} catch (Exception e) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Error appending "
						+ (lfc.endEntryIndex - lfc.startEntryIndex)
						+ " entries from " + lfc.startEntryIndex + " to "
						+ lfc.endEntryIndex + " for log file " + lfd.fileName);
		}
		// get the info of the last entry
		LogEntry logEntry = new LogEntry();
		if (!getLastLogEntry(logFile, logEntry, false)
				|| (logEntry.subIndex < 0)) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING,
						"Invalid entry count in log file " + lfd.fileName);
			return;
		}
		lfd.endEntryIndex = logEntry.subIndex;
		if (Debug.on)
			Debug.print(ModuleName, Debug.INFO, "Entry written = "
					+ lfd.endEntryIndex);
	}
}
