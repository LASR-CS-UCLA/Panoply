package analyzer.log.io;

import java.io.BufferedReader;

public class RelHeaderFile extends HeaderFile{

	/**
	 * 
	 */
	private static final long serialVersionUID = 7818944458385261970L;

	static public RelHeaderFile getRelHeaderFile(BufferedReader inputFile){
		RelHeaderFile rhf = new RelHeaderFile();
		if (!HeaderFile.parseHeader(inputFile, rhf)) return null;
		return rhf;
	}
}
