package panoply.location;

import java.io.File;
import java.io.BufferedWriter;
import java.io.FileWriter;

import java.util.HashMap;
import java.util.Hashtable;
import java.util.Vector;
import java.util.StringTokenizer;
import java.util.concurrent.LinkedBlockingQueue;

import org.placelab.core.BeaconMeasurement;
import org.placelab.core.BeaconReading;
import org.placelab.core.WiFiReading;

import panoply.event.*;
import panoply.sphere.*;
import panoply.utils.SortedVector;
import panoply.utils.TimeWindowedList;
import panoply.utils.debug.*;

import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;



public class SemanticLocationScanner extends EventReceiver implements Runnable {
	final static String ModuleName = "SemanticLocationScanner";
	final static String beginScanCommand = "beginScan";
	final static String endScanCommand = "endScan";  

	boolean assertionsEnabled;

	static Vector<File> locationFiles = new Vector<File>();
	static String databaseDirName;
	static String databaseName;
	static File databaseDir;
	static File traceDir;

	Thread slsThread;
	LinkedBlockingQueue eventQueue;

	long timeout;

	boolean scanning;
	String currentLocation;
	HashMap<String,Vector<String>> macEntrys;
	boolean tagging;
	String tag;
	 
	File file;
	BufferedWriter bufferedWriter;
	EntropyReporter er;

	public void init() {
		assertionsEnabled = false;
		assert assertionsEnabled = true;
		if(Debug.on && !assertionsEnabled)
			Debug.println(ModuleName, Debug.INFO,
						  "Warning: SemanticLocationScanner contains " +
						  "assertions, but assertions are not\nenabled.  " +
						  "you can enable them with java -ea");

		eventQueue = new LinkedBlockingQueue();

		timeout = SpherePrefs.getIntProperty("SemanticLocationScannerTimeout",
											 5000);
		databaseDirName = SpherePrefs.getProperty("LocationMapperTestAppDBdir",
												  SemanticLocationMapper.defaultDatabaseDirName);
		databaseName = SpherePrefs.getProperty(SemanticLocationMapper.DefaultDBStringTag,
				  null);

		databaseDir = new File(databaseDirName);
		assert databaseDir != null: "databaseDir != null";
		assert databaseDir.isDirectory() || databaseDir.mkdir() :
			"databaseDir.isDirectory()";
			assert databaseDir.canWrite(): "databaseDir.canWrite()";

				traceDir = new File(databaseDir, "NewTraces");
				assert traceDir.isDirectory() || traceDir.mkdir():
					"traceDir.isDirectory() || traceDir.mkdir()";
					assert traceDir.canWrite(): "traceDir.canWrite()";

						macEntrys = new HashMap<String,Vector<String>>();
						scanning = false;

						tag = "NoTag";
						tagging = false;

	}

	public SemanticLocationScanner(SphereManager sm) {
		init();
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				this,		// createdObject
				sm, 		// creatorObject
				sm			// conditionEvent
				);
		setOutgoingEventHandler(sm);				// where all outgoing event will be sent to
		sendMyEvent(new RegistryEvent(this));
		er = new EntropyReporter();
		Thread ert = new Thread(er,"EntropyReporter for SemanticLocationScanner");
		ert.start();
		start();
	}

	public void start() {
		if(Debug.on) Debug.println(ModuleName, Debug.INFO, "Starting...");
		slsThread = new Thread(this, "SemanticLocationScanner Thread");
		slsThread.start();
	}

	public void stop() {
		if(Debug.on) Debug.println(ModuleName, Debug.INFO, "Stopping..");
		slsThread = null;
		//eventQueue.notifyAll();
	}

	public int[] getEventInterest() {
		return new int[] {EventType.EXTERNAL}; 
	}

	public String[] getUserInterest() {
		return new String[] {"SLSControl"};
	}

	public void queueEvent(Event event) {
		logEventQueued(event);		// logging trace for analyzer	
		if(event.getSubTypeVal() == EventSubType.DISCOVERY || 
		   event.getUserType() != null &&
		   event.getUserType().equals("SLSControl") ) {
			synchronized(eventQueue) {
				eventQueue.offer(event);
				eventQueue.notifyAll();
			}
		}
	}

	public void run() {
		Event event;

		while(slsThread == Thread.currentThread()) {
			synchronized(eventQueue) {
				for(event = (Event) eventQueue.poll();
					event == null && slsThread == Thread.currentThread();
					event = (Event) eventQueue.poll()) {
					try {
						eventQueue.wait(timeout);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
				}
			}
			assert event != null : "event != null";
			
			PanoplyAnalyzerEvent anaEvent = null;
			if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventProcessing(event, this);

			if(scanning && event.getSubTypeVal() == EventSubType.DISCOVERY) {
				if(Debug.on) Debug.println(ModuleName, Debug.MOREINFO,
										   "Processing measurement");
				
				if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
						null,		// protocolID
						PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_BEACON_MEASUREMENT,	// eventtype
						null,															// unknown sender
						this,															// receiver
						anaEvent														// event causer
						);
						
				recordMeasurement((BeaconMeasurement)event.getAttachment());
			} else if(event.getUserType() != null &&
					  event.getUserType().equals("SLSControl")) {
				if(Debug.on) Debug.println(ModuleName, Debug.MOREINFO,
										   "Processing command.");

				if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
						null,					// protocolID
						PanoplyAnalyzerEventTypes.PANOPLY_COMMAND_LINE_IF((String) event.getAttachment()),	// eventtype
						null,					// unknown sender
						this,					// receiver
						anaEvent				// event causer
						);
				
				processCommand((String) event.getAttachment());
			}

		}
		if(Debug.on) Debug.println(ModuleName, Debug.INFO, "stopped");
	}

	public void recordMeasurement(BeaconMeasurement bm) {
		WiFiReading wfr;

		er.report(bm);
		if(bm == null) {
			if(Debug.on)
				Debug.println(ModuleName, Debug.WARNING,
							  "BeaconMeasurement is null. " +
							  "THIS SHOULDN'T EVER HAPPEN.");
			System.exit(-1);
			return;
		}

		try {
			for(BeaconReading br : bm.getReadings()) {
				wfr = (WiFiReading) br;

				if(wfr.getIsInfrastructure()) {
				bufferedWriter.write(bm.getTimestamp() + "\t" +
									 wfr.getBssid() + "\t" +
									 wfr.getNormalizedSignalStrength() +
									 "\t" +
									 wfr.getRssi() + "\t" + 
									 wfr.getSsid() + "\t" +
									 tag + "\t" + wfr.getBeacontime() + "\n");
				bufferedWriter.flush();
				} else if(Debug.on)
				  Debug.println(ModuleName, Debug.MOREINFO,
						  "Reading is not infrastructure mode. " +
						  "Skipping...");
			}

		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public void processReadings(BeaconReading[] brs) {
		WiFiReading wfr;
		String mac;
		Vector<String> readings;

		for(BeaconReading br : brs) {
			wfr = (WiFiReading) br;
			mac = wfr.getBssid();

			if(!macEntrys.containsKey(mac)) {
				macEntrys.put(mac, new Vector<String>());
			}

			readings = macEntrys.get(mac);
			readings.add(wfr.getNormalizedSignalStrength() + "\t" + 
						 wfr.getRssi() + "\n");
		}
	}

	public void beginScan(String location) {
		if(Debug.on) Debug.println(ModuleName, Debug.INFO,
								   "Beginning scan for: \"" + location + "\"");
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_SCANNER,	// eventtype
				this												// processor
				);	
		
		currentLocation = location;
		macEntrys.clear();
		er.reset();
		
		file = new File(traceDir, location + ".trace");
		if(Debug.on) Debug.println(ModuleName, Debug.INFO, 
								   "Writing to: " + file.getAbsoluteFile());
		try {
			bufferedWriter = new BufferedWriter(new FileWriter(file, true));
		} catch (Exception e) {
			e.printStackTrace();
		}
		er.reset();
		scanning = true;
	}

	public void beginAntiScan(String location) {
		beginScan("Anti-" + location);
	}

	public void endScan() {
		if(Debug.on) Debug.println(ModuleName, Debug.INFO, "Ending scan.");
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessed(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_SCANNER,	// eventtype
				this												// processor
				);	
		
		String mac;
		File f;
		BufferedWriter bw;

		for(Object obj : macEntrys.keySet()) {
			mac = (String) obj;
			f = new File(traceDir, mac);
			if(Debug.on)
				Debug.println(ModuleName, Debug.INFO,
							  "Writing file:" + f.getAbsoluteFile());
			try {
				bw = new BufferedWriter(new FileWriter(f, true));

				for(String entry : macEntrys.get(mac)) {
					bw.write(currentLocation + "\t" + entry);
				}

				bw.close();
			} catch (Exception e) {
				e.printStackTrace();
			}
		}

		macEntrys.clear();
		scanning = false;
		if(Debug.on) Debug.println(ModuleName, Debug.INFO, "Scan ended.");
	}

	public void pauseScan() {
		scanning = false;
		if(Debug.on) Debug.println(ModuleName, Debug.INFO, "Scan paused.");
	}

	public void resumeScan() {
		if(Debug.on) Debug.println(ModuleName, Debug.INFO, "Resuming scan.");
		scanning = true;
	}

	public void abortScan() {
		macEntrys.clear();
		scanning = false;
		if(Debug.on)
			Debug.println(ModuleName, Debug.INFO, "Scan aborted.");
	}

	public void beginTag(String tag) {
		if(tagging && Debug.on)
			Debug.println(ModuleName, Debug.WARNING,
						  "Warning: Already tagging with \"" + tag + "\""); 
		tagging = true;
		this.tag = tag;
	}

	public void endTag() {
		tag = "NoTag";
		tagging = false;
	}

	protected void processTraces(String cmdline, StringTokenizer st) {
		if ((cmdline==null) || (st==null)) {
			if (Debug.on)
				Debug.println(ModuleName, Debug.DETAIL,
						  "Passing null pointer in processTraces");
			return;
		}
		String dbname = null;
		if (st.hasMoreTokens()) dbname = st.nextToken();
		if (dbname==null) {
			if (Debug.on)
				Debug.println(ModuleName, Debug.DETAIL,
						  "Please specify DB (map) name or '-d' to overwrite the default db "+databaseName);
			return;
		}
		if (dbname.equalsIgnoreCase("-d")) {
			if (databaseName==null) {
				if (Debug.on)
					Debug.println(ModuleName, Debug.DETAIL,
							  SemanticLocationMapper.ERROR_MSG_NO_DEFINED_DB);
				return;				
			}			
		} else {
			databaseName = dbname;
		}
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_PROCESS_TRACE,	// eventtype
				this														// processor
				);	
		
		TraceProcessor traceproc = new TraceProcessor(databaseDirName, databaseName);
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				traceproc,		// createdObject
				this, 			// creatorObject
				null			// unknown causer
				);
		
		traceproc.processTraces(databaseDirName, databaseName);
	}

	public void playTrace(String trace) {
		new TraceProcessor(databaseDirName, null).playTrace(trace);
	}

	public void processCommand(String s) {
		assert s != null : "s != null";
		StringTokenizer st = new StringTokenizer(s);
		String cmd;

		if(st.hasMoreTokens()) {
			cmd = st.nextToken();

			if(cmd.equalsIgnoreCase(beginScanCommand)) {
				beginScan(st.nextToken());
			} else if(cmd.equalsIgnoreCase("beginAntiScan")) {
				beginAntiScan(st.nextToken());
			} else if(cmd.equalsIgnoreCase(endScanCommand)) {
				endScan();
			} else if(cmd.equalsIgnoreCase("pauseScan")) {
				pauseScan();
			} else if(cmd.equalsIgnoreCase("resumeScan")) {
				resumeScan();
			} else if(cmd.equalsIgnoreCase("abortScan")) {
				abortScan();
			} else if(cmd.equalsIgnoreCase("beginTag")) {
				beginTag(st.nextToken());
			} else if(cmd.equalsIgnoreCase("endTag")) {
				endTag();
			} else if(cmd.startsWith ("processTraces")) {
				processTraces(s, st);
			} else if(cmd.equalsIgnoreCase("playTrace")) {
				playTrace(st.nextToken());
			} else {
				System.out.println("Unrecognized command: \"" + cmd + "\""); 
			}
		} else {
			System.out.println("Null command: \"" + s + "\"");
		}
	}
}

class EntropyReporter extends DefaultStatelessAnalyzerObject implements Runnable {
	LinkedBlockingQueue queue;
	Hashtable hash;
	long time;
	Long diffsyms =new Long(0);
	Long wordsyms =new Long(0);
	TimeWindowedList twl = new TimeWindowedList(10000);
	TimeWindowedList symlist = new TimeWindowedList(10000);

	
	public EntropyReporter() {
		hash = new Hashtable();
		queue = new LinkedBlockingQueue();	
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
	}
	
	public void report(BeaconMeasurement m) {
    	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved (
    			null,		// protocolID
    			PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_BEACON_MEASUREMENT,	// eventtype
    			null,		// sender
    			this,		// receiver
    			null		// condition
    			);
		synchronized(queue) {
			if(m==null) return;
			queue.offer(m);
			queue.notifyAll();
		}
		
	}
	
	public void reset() {
		time = System.currentTimeMillis();
		hash = new Hashtable();
		//queue = new PriorityBlockingQueue();	
	}
	
	public void run() {
		
		BeaconMeasurement m;
		WiFiReading wr;
		Long first = new Long(0);
		Long last = new Long(0);
		Long sfirst = new Long(0);
		Long slast = new Long(0);
		while(true) {
				m = (BeaconMeasurement) queue.poll();
				if(m==null) {
					try {
									
                        synchronized(queue) {
                            if(queue.peek() == null)
                                queue.wait();
                        }
					}catch (InterruptedException ie) {}
				} else {
			    	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
			    			PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_BEACON_MEASUREMENT,	// eventtype
			    			this															// processor
			    			);
					for(int i = 0;i<m.numberOfReadings();i++) {
						 wr = (WiFiReading) m.getReading(i);
						 
						 if(hash.get(wr.getBssid() + ":" +  wr.getRssi())==null) { 
							 diffsyms = diffsyms+1;
							 symlist.add(diffsyms);
							 hash.put(wr.getBssid() + ":" +  wr.getRssi(),1);
							 //ymlist.toArray();
							 //sfirst = (Long) ((TimeIndexedElement) symlist.get(0)).getObj();
							 //slast = (Long) ((TimeIndexedElement) symlist.get(symlist.size()-1)).getObj();
							 slast = slast+1;
						 }
					}
					
					String flatRep = flattenMeasurements(m);	
					if(hash.get(flatRep) == null) {
							 wordsyms = wordsyms+1;
							 twl.add(wordsyms);
							 
							 hash.put(flatRep,1);
							 //float symrate = ((float) diffsyms) / (System.currentTimeMillis() - time);
							 //twl.toArray();
							 //first = (Long) ((TimeIndexedElement) twl.get(0)).getObj();
							 last = last+1;
							 
							 }
						 
					symlist.toArray();
					twl.toArray();
					if(Debug.on) Debug.println("EntropyReporter",Debug.INFO,"Symbol Rate: " + symlist.size());
					if(Debug.on) Debug.println("EntropyReporter",Debug.INFO,"TotalS: " + slast);
					if(Debug.on) Debug.println("EntropyReporter",Debug.INFO,"Word Rate: " + twl.size());	
					if(Debug.on) Debug.println("EntropyReporter",Debug.INFO,"TotalW: " + last);
				}
		}
			
		}
		
	

	public String flattenMeasurements(BeaconMeasurement bm) {
		SortedVector<String> sv = new SortedVector();
		WiFiReading wr;
		for(int i = 0;i<bm.numberOfReadings();i++) {
			wr = (WiFiReading) bm.getReading(i);
			//sv.insert(wr.getBssid() + ":" +  wr.getRssi());
			sv.insert(wr.getBssid());
		}
		StringBuffer ret = new StringBuffer();
		for(int j = 0;j<sv.size();j++) {
			ret.append((String) sv.get(j));
		}
		return new String(ret);
	}
}
