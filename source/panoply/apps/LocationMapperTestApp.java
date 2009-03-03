package panoply.apps;

import java.io.File;

import java.util.Vector;

import org.placelab.core.BeaconReading;
import org.placelab.core.WiFiReading;

import panoply.location.Database;
import panoply.location.SemanticLocationMapper;
import panoply.location.TraceProcessor;
import panoply.sphere.*;

import panoply.utils.debug.*;

public class LocationMapperTestApp {
    final static String ModuleName = "LocationMapperTestApp";

    static String defaultDatabaseDirName = "/home/matt/Panoply/LocationDB";
    //    static File databaseDir;

    public static void main(String args[]) {
	SpherePrefs.getInstance();
	String databaseDirName;
	databaseDirName= SpherePrefs.getProperty(SemanticLocationMapper.DefaultDBDirStringTag,
						  defaultDatabaseDirName);

	//	databaseDir = new File(databaseDirName);
	//	Database db = new Database();
	//	db.importDB(databaseDirName);
	
	TraceProcessor tp = new TraceProcessor(databaseDirName,null);
	tp.checkTraces();

	//	for(File f : databaseDir.listFiles()) {
	//    locationFiles.add(f.getAbsoluteFile());
	//	}
	
	/*	SemanticLocationMapper test = 
	  new SemanticLocationMapper(locationFiles);*/

	//	LocationSpotter spotter = new LocationSpotter();
	//
	//	spotter.start();
	//	spotter.measure();
	
	//	wfrs = spotter.getReadings();
	//	brs = spotter.getReadings();
	
	//	System.out.print(test.estimateLocation(brs));

	//	spotter.print();
    }

    
}
