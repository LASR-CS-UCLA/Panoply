package panoply.apps.analyzer;

import java.util.*;
import java.io.File;
import analyzer.*;
import analyzer.log.io.TraceLogger;

public class PanoplyLogProcessor extends LogProcessor {
	Vector<PanoplyLogDescriptor> logDescriptorList = null;
	
	public PanoplyLogProcessor() {
		super();
	}

	/**
	 * @param desList: list of files
	 * process all logs in the desList
	 */
	public void add(PanoplyLogDescriptorList desList) {
		if (desList == null)
			return;
		Vector<PanoplyLogDescriptor> logDesVector = desList.toVector();
		if ((logDesVector == null) || (logDesVector.size() == 0))
			return;
		logDescriptorList = logDesVector;
		for (int i = 0; i < logDesVector.size(); i++) {
			add(logDesVector.get(i));
		}
	}

	/**
	 * @param ld
	 * process all fragments in a log descriptor ld
	 */
	public void add(PanoplyLogDescriptor ld) {
		if ((ld == null) || (ld.getFragmentCount() == 0))
			return;
		for (int i = 0; i < ld.getFragmentCount(); i++) {
			add(ld.getFragmentAt(i));
		}
	}

	/**
	 * @param lfd
	 * process the fragment lfd by reading the file
	 */
	public void add(PanoplyLogFragmentDescriptor lfd) {
		if (lfd == null)
			return;
		// get the coressponding fragment file
		File logFile = TraceLogger.getFile2Read(lfd.dirName, lfd.fileName,
				false);
		if (logFile == null)
			return;
		PanoplyLogFragmentContent lfc = new PanoplyLogFragmentContent();
		// parse the fragment files
		if (!PanoplyFileLogger.parseFile(logFile, 0, this, lfc, -1)) {
			System.out.println("Parsing error " + logFile);
		}
	}
}
