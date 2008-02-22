package panoply.apps.analyzer.log.io;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Vector;
import panoply.apps.analyzer.log.PanoplyLogDescriptorList;
import panoply.apps.analyzer.log.PanoplyLogFragmentContent;
import panoply.apps.analyzer.log.PanoplyLogFragmentDescriptor;
import panoply.apps.analyzer.log.processor.PanoplyLogProcessor;
import panoply.utils.debug.Debug;
import analyzer.log.LogEntry;
import analyzer.log.io.HeaderFile;
import analyzer.log.io.TraceLogger;
import analyzer.log.LogFragmentDescriptor;
import analyzer.event.*;

public class PanoplyFileLogger extends TraceLogger {
	public static String ModuleName = "PanoplyFileLogger";
	
	/**
	 * @param pathDir
	 * @param filename
	 * @param isParseFirstLastTraceObject:
	 *            to parse the first and last entry or not
	 * @return Descriptor of that file Null if failed Can be used for both
	 *         trace+rel files
	 */
	static public PanoplyLogFragmentDescriptor getLogFileStatus(String pathDir,
			String filename, boolean isParseFirstLastTraceObject) {
		File logFile = TraceLogger.getFile2Read(pathDir, filename, false);
		return getLogFileStatus(logFile, isParseFirstLastTraceObject);
	}

	/**
	 * @param logFile
	 *            must be valid
	 * @return Descriptor of that file Null if failed Can be used for both
	 *         trace+rel files
	 */
	static public PanoplyLogFragmentDescriptor getLogFileStatus(File logFile,
			boolean isParseFirstLastTraceObject) {
		
		PanoplyLogFragmentDescriptor lfd = new PanoplyLogFragmentDescriptor();
		BufferedReader inputLogFile = lfd.getHeaderFile(logFile);
		
		if (inputLogFile == null) {
			return null;
		}
		LogEntry logEntry = lfd.createDefaultLogEntry();
		if (logEntry == null) {
			if (Debug.on)
				Debug.print(Debug.WARNING, "Invalid log file "
						+ logFile.getPath());
			return null;
		}
		// get info of the first entry
		if (!TraceLogger.getNextLogEntry(inputLogFile, logEntry,
				isParseFirstLastTraceObject))
			return null;
		lfd.startEntryIndex = logEntry.subIndex;
		if (lfd.startEntryIndex < 0)
			return null;
		if (isParseFirstLastTraceObject)
			lfd.setFirstEntry(logEntry.getLogEntryObject());
		
		// get info of the last entry
		logEntry = lfd.createDefaultLogEntry();
		if (!TraceLogger.getLastLogEntry(logFile, logEntry,
				isParseFirstLastTraceObject))
			return null;
		lfd.endEntryIndex = logEntry.subIndex;
		if (isParseFirstLastTraceObject)
			lfd.setLastEntry(logEntry.getLogEntryObject());
		lfd.setVMID(getVMIDFromFileName(lfd.fileName));
		lfd.sphereOwner = null;
		return lfd;
		
		/*
		try {
			BufferedReader inputLogFile = new BufferedReader(new FileReader(
					logFile));
			PanoplyLogFragmentDescriptor lfd = new PanoplyLogFragmentDescriptor();
			lfd.headerFile = HeaderFile.getHeaderFile(inputLogFile);
			if (lfd.headerFile == null) {
				return null;
			}
			lfd.dirName = logFile.getParent();
			lfd.fileName = logFile.getName();
			LogEntry logEntry = lfd.createLogEntry();
			if (logEntry == null) {
				if (Debug.on)
					Debug.print(Debug.WARNING, "Invalid log file "
							+ logFile.getPath());
				return null;
			}
			// get info of the first entry
			if (!TraceLogger.getNextLogEntry(inputLogFile, logEntry,
					isParseFirstLastTraceObject))
				return null;
			lfd.startEntryIndex = logEntry.subIndex;
			if (lfd.startEntryIndex < 0)
				return null;
			if (isParseFirstLastTraceObject)
				lfd.setFirstEntry(logEntry.getLogEntryObject());
			// get info of the last entry
			logEntry = lfd.createLogEntry();
			if (!TraceLogger.getLastLogEntry(logFile, logEntry,
					isParseFirstLastTraceObject))
				return null;
			lfd.endEntryIndex = logEntry.subIndex;
			if (isParseFirstLastTraceObject)
				lfd.setLastEntry(logEntry.getLogEntryObject());
			lfd.setVMID(getVMIDFromFileName(lfd.fileName));
			lfd.sphereOwner = null;
			return lfd;
		} catch (Exception e) {
			return null;
		}
		*/
	}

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
		lfs.logFileDes = new Vector<PanoplyLogFragmentDescriptor>();
		lfs.relFileDes = new Vector<PanoplyLogFragmentDescriptor>();
		for (File f : parentDir.listFiles()) {
			if (f.getName().endsWith(TraceLogger.logFileExtension[EVENT_DETAIL_LOG_FILE_IDX])) {
				PanoplyLogFragmentDescriptor lfd = getLogFileStatus(f,
						isParseFirstLastTraceObject);
				if ((lfd == null) || (lfd.endEntryIndex < 0)) {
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
				PanoplyLogFragmentDescriptor lfd = getLogFileStatus(f,
						isParseFirstLastTraceObject);
				if ((lfd == null) || (lfd.endEntryIndex < 0)) {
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

	static public void updateAllLogFileStatus(String pathDir,
			HashMap<String, PanoplyLogFragmentDescriptor> logFileDesMap,
			String extension) {
		if ((pathDir == null) || (logFileDesMap == null))
			return;
		File parentDir = new File(pathDir);
		if (!parentDir.isDirectory() || !parentDir.canRead())
			return;
		for (File f : parentDir.listFiles()) {
			if (f.getName().endsWith(extension)) {
				PanoplyLogFragmentDescriptor lfd = getLogFileStatus(f, false); // no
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

	/**
	 * @param pathDir
	 *            must be valid and not null
	 * @return Called by LogViewerFrame
	 */
	static public PanoplyLogDescriptorList getAllLogDescriptor(File pathDir,
			boolean isParseFirstLastTraceObject,
			boolean includesubdir) {
		if ((pathDir == null) || !pathDir.isDirectory() || !pathDir.canRead())
			return null;
		PanoplyLogDescriptorList lds = new PanoplyLogDescriptorList();
		getAllLogDescriptor(lds, pathDir, isParseFirstLastTraceObject, includesubdir);
		if (lds.getLogCount() <= 0)
			return null;
		return lds;
	}
	
	static public void getAllLogDescriptor(PanoplyLogDescriptorList lds,
			File pathDir,
			boolean isParseFirstLastTraceObject,
			boolean includesubdir) {
		
		if ((pathDir == null) || !pathDir.isDirectory() || !pathDir.canRead())	return;
		for (File f : pathDir.listFiles()) {
			if (f.isDirectory()) {
				// if check sub dir, recursively called
				if (includesubdir) getAllLogDescriptor(lds, f, isParseFirstLastTraceObject, includesubdir);
			} else {
				if (f.getName().endsWith(TraceLogger.logFileExtension[TraceLogger.EVENT_DETAIL_LOG_FILE_IDX])) {
					PanoplyLogFragmentDescriptor lfd = getLogFileStatus(f,
							isParseFirstLastTraceObject);
					if ((lfd == null) || (lfd.endEntryIndex < 0))
						continue;
					lds.addFragment(lfd);
				}	// if trace file
			} // else (not directory)
		} // for
		
	}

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
		File logFile = TraceLogger.getFile2Read(path, filename, false);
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

	/**
	 * Parse entries from a log file starting from a certain index
	 * and stored the processed entries in myLog
	 * 
	 * @param logFile:
	 *            MUST be a valid log file
	 * @param startEntry:
	 *            starting entry to read
	 * @param myLog:
	 *            contain all the processed entries
	 * @param lfd:
	 *            contain the processed entries
	 * @param maxNumEntryToRead:
	 *            maximum number of entry to read (-1: no limit)
	 * 
	 * If no entry is found/satisfied, return false
	 * Otherwise return the entries in lfd
	 */
	public static boolean parseFile(File logFile, long startEntry,
			PanoplyLogProcessor myLog, PanoplyLogFragmentDescriptor lfd, long maxNumEntryToRead) {
		try {
			lfd.endEntryIndex = -1;
			lfd.startEntryIndex = -1;
			BufferedReader inputLogFile = lfd.getHeaderFile(logFile);
			if (startEntry == 0) {
				if (lfd.headerFile == null) {
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING,
								"Error when parsing header file "
										+ logFile.getName());
					inputLogFile.close();
					return false;
				}
			}
			EnhancedAnalyzerEventList enhancedEventList = new EnhancedAnalyzerEventList();
			String line;
			for (line = inputLogFile.readLine(); line != null; line = inputLogFile.readLine()) {
				// get the entry info
				// LogEntry logEntry = new LogEntry(new PanoplyAnalyzerEvent());
				LogEntry logEntry = lfd.createDefaultLogEntry();
				// if (!getLogEntry(line, logEntry, true, myLog.getAnalyzerObjectMap())) {
				if (!logEntry.parse(line, true, myLog.getAnalyzerObjectMap())){
					if (Debug.on){
						Debug.print(ModuleName, Debug.WARNING,
								"Error at readfile in " + line);
						System.out.println(ModuleName + "Error at readfile in " + line);
					}
					inputLogFile.close();
					return false;
				}
				// only process entry starting from startEntry
				if (logEntry.subIndex >= startEntry) {
					if (lfd.startEntryIndex == -1)
						lfd.startEntryIndex = logEntry.subIndex;
					myLog.addLogEntry(logEntry, enhancedEventList);
					lfd.endEntryIndex = logEntry.subIndex;
					if ((maxNumEntryToRead >= 0)
							&& (lfd.endEntryIndex - lfd.startEntryIndex > maxNumEntryToRead))
						break;
				}
			}
			lfd.setUserContent(enhancedEventList);
			inputLogFile.close();
			return true;
		} catch (IOException e) {
			return false;
		}
	}

	public static void appendLogFile(PanoplyLogFragmentDescriptor lfd,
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

	/**
	 * @param filename:
	 *            the file (NOT including the path)
	 * @return the vmid in the filename For example: id98288838.part3.trace will
	 *         return id98288838
	 */
	public static String getVMIDFromFileName(String filename) {
		return TraceLogger.getOriginalFileNameWithoutExtension(filename);
	}
}
