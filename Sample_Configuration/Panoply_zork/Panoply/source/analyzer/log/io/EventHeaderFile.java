package analyzer.log.io;

import java.io.BufferedReader;

public class EventHeaderFile extends HeaderFile {

	/**
	 * 
	 */
	private static final long serialVersionUID = 2256471596349720137L;

	static public EventHeaderFile getEventHeaderFile(BufferedReader inputFile){
		EventHeaderFile ehf = new EventHeaderFile();
		if (!HeaderFile.parseHeader(inputFile, ehf)) return null;
		return ehf;
	}
}
