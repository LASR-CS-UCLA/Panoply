package panoply.utils;

import java.awt.List;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.StringTokenizer;
import java.util.Vector;

public class MovingAverage {
	static int LISTSIZE = 50;

	public static void main(String args[]) {
		InputStreamReader isr = new InputStreamReader(System.in);
		BufferedReader br = new BufferedReader(isr);
		Vector vec = new Vector();
		Statistics stats = new Statistics(new FixedLengthList(LISTSIZE));
		try {
			double prevval = 0;
			while(br.ready()) {
				String str = br.readLine().trim();
				StringTokenizer st = new StringTokenizer(str);
				String timecode = (st.nextToken());
				st.nextToken();
				double val = Double.parseDouble(st.nextToken());
				try {
					if(prevval!=0 && Math.abs(prevval-val)>2*stats.stdev()) { 
						stats = new Statistics(new FixedLengthList(LISTSIZE));
						System.out.println(timecode + " -40 -40");
					}
				} catch (StatisticsException se) { }
				stats.add(val);
				prevval = val;
				System.out.println(timecode + " " + val +" "+ stats.average());
		}
			
		} catch (Exception e) { 
			e.printStackTrace();
		}
		
	}
}
