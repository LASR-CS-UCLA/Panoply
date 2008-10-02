package analyzer.log.io;

import java.io.File;
import panoply.utils.debug.Debug;

public class FileUtils {
	public static final String ModuleName = "FileUtils";
	/**
	 * Check directory for write:
	 * 	If dir not exist, create one
	 * 	Check if directory allowed to write
	 * @param outputDirName
	 * @return null if failed
	 */
	static public File prepareDirToWrite(String outputDirName){
		if (outputDirName==null) return null;
		File parentDir = new File (outputDirName);
		if ((parentDir==null) || (!parentDir.isDirectory() && !parentDir.mkdir())){
			if (Debug.on) 
				Debug.print(ModuleName, Debug.WARNING, "Cannot find/create dir "+outputDirName);
			return null;
		}
		if (!parentDir.canWrite()) {
			if (Debug.on) 
				Debug.print(ModuleName, Debug.WARNING, "Directory "+outputDirName+" doesn't have write access");
			return null;
		}
		return parentDir;		
	}
	
	/**
	 * Check directory for write:
	 * 	If dir not exist, create one
	 * 	Check if directory allowed to write
	 * @param outputDirName
	 * @return null if failed
	 */
	static public File prepareDirToRead(String inputDirName, boolean createDirIfNotExisted){
		if (inputDirName==null) return null;
		File parentDir = new File (inputDirName);
		if (parentDir==null) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Invalid Dir Name "+inputDirName);
			return null;
		}
		if (!parentDir.isDirectory()) {
			if (!createDirIfNotExisted || (createDirIfNotExisted && !parentDir.mkdir())){
				if (Debug.on) 
					Debug.print(ModuleName, Debug.WARNING, "Cannot find/create dir "+inputDirName);
				return null;
			}
		}

		if (!parentDir.canRead()) {
			if (Debug.on) 
				Debug.print(ModuleName, Debug.WARNING, "Directory "+inputDirName+" doesn't have read access");
			return null;
		}
		return parentDir;		
	}
}
