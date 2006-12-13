package panoply.apps.analyzer;

import java.util.*;
import java.io.File;
import analyzer.*;
import analyzer.log.io.TraceLogger;

public class PanoplyLogProcessor extends LogProcessor {
	public PanoplyLogProcessor() {
		super();
	}

	public void add(PanoplyLogDescriptorList desList) {
		if (desList == null)
			return;
		Vector<PanoplyLogDescriptor> logDesVector = desList.toVector();
		if ((logDesVector == null) || (logDesVector.size() == 0))
			return;
		for (int i = 0; i < logDesVector.size(); i++) {
			add(logDesVector.get(i));
		}
	}

	public void add(PanoplyLogDescriptor ld) {
		if ((ld == null) || (ld.getFragmentCount() == 0))
			return;
		for (int i = 0; i < ld.getFragmentCount(); i++) {
			add(ld.getFragmentAt(i));
		}
	}

	public void add(PanoplyLogFragmentDescriptor lfd) {
		if (lfd == null)
			return;
		File logFile = TraceLogger.getFile2Read(lfd.dirName, lfd.fileName,
				false);
		if (logFile == null)
			return;
		PanoplyLogFragmentContent lfc = new PanoplyLogFragmentContent();
		if (!PanoplyFileLogger.parseFile(logFile, 0, this, lfc, -1)) {
			System.out.println("Parsing error " + logFile);
		}
	}
}
