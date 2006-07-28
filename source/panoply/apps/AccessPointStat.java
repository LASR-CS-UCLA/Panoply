package panoply.apps;

import java.io.*;
import java.util.*;


public class AccessPointStat {
	int windowPeriod = 0;
	File minFile, maxFile, avgFile;
	
	BufferedWriter outMinFile, outMaxFile, outAvgFile;

	public AccessPointStat() {
	}
	
	public void run(){
    	File dirFile = new File("./");
    	File outDir = new File(dirFile,""+windowPeriod+"-period");
    	if (!outDir.isDirectory()) outDir.mkdir();
    	minFile = new File(outDir, "min.data");
    	maxFile = new File(outDir, "max.data");
    	avgFile = new File(outDir, "avg.data");
    	try {
    		outMinFile = new BufferedWriter(new FileWriter(minFile));
    		outMaxFile = new BufferedWriter(new FileWriter(maxFile));
    		outAvgFile = new BufferedWriter(new FileWriter(avgFile));
	        for (File f: dirFile.listFiles()){
				if (f.getName().endsWith(".trace")){
					processTrace(f);
				}
	        }	//for
	        outMinFile.close();
	        outMaxFile.close();
	        outAvgFile.close();
    	} catch (Exception e) {
    		System.out.println (e);
    		return;
    	}        
	}
	
	public void processTrace(File file){
		String filename = file.getName();
		// System.out.println(file.getName());
		StringTokenizer st = new StringTokenizer(filename, "-");
		if (!st.hasMoreTokens()) return;
		int x = Integer.parseInt(st.nextToken());
		if (!st.hasMoreTokens()) return;
		int y = Integer.parseInt(st.nextToken());
		
		// System.out.println(x+ " "+y);
		
		LineEntry le = new LineEntry();
		long lastWindow = 0;
		long numAP = 0;
		long minNumAP = 1000;	// big enough
		long maxNumAP = 0;	// small enough
		long numWindow = 0;
		long totalAP = 0;
		try {
			BufferedReader inputfile = new BufferedReader (new FileReader(file));
			for (;;) {
				String entry = inputfile.readLine();
				if (entry == null) break;
				readLine(entry, le);
				if (le.timestamp-lastWindow>windowPeriod) {
					if (lastWindow!=0) {
						if (numAP < minNumAP) minNumAP = numAP;
						if (numAP > maxNumAP) maxNumAP = numAP;
						numWindow++;
						totalAP = totalAP+numAP;
						// if (minNumAP==1) System.out.println("TS = "+le.timestamp + " "+lastWindow);
						// System.out.println(numAP);
					}
					lastWindow = le.timestamp;
					numAP = 0;
				}
				numAP++;
			}
			inputfile.close();
		} catch (Exception e){
			System.out.println(e);
		}
		
		try {
			outMinFile.write(x+" "+y+" "+minNumAP);
			outMinFile.newLine();
			outMaxFile.write(x+" "+y+" "+maxNumAP);
			outMaxFile.newLine();
			outAvgFile.write(x+" "+y+" "+(totalAP/numWindow));
			outAvgFile.newLine();
		} catch (Exception e) {
			System.out.println(e);
		}	
		System.out.println(x+" "+y+" "+minNumAP+ " "+maxNumAP+" "+(totalAP/numWindow));
	}
	
	public void readLine(String line, LineEntry le){
		le.timestamp = 0;
		StringTokenizer st = new StringTokenizer(line);
		if (st.hasMoreTokens()) {
			String tsstr = st.nextToken();
			le.timestamp = Long.parseLong(tsstr);
		}
		if (st.hasMoreTokens()) {
			le.mac = st.nextToken();
		}
	}
	
    public static void main(String args[]) {
    	AccessPointStat aps = new AccessPointStat();
    	if (args.length>0) {
    		try {
    			aps.windowPeriod = Integer.parseInt(args[0]);
    		} catch (Exception e) {
    			
    		}
    	}
    	aps.run();
    }	// main
    

    public class LineEntry{
    	public long timestamp;
    	public String mac;
    }
}
