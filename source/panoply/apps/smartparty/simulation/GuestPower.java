package panoply.apps.smartparty.simulation;

public class GuestPower {
	static int POWERCAPACITY = 40000; //in mWh
	static int MINUTEBURNRATE = 300; //mW per minute 
	static int TRANSFERBURNRATE = 5; //extra mW, per minute
	double remainingCapacity = POWERCAPACITY;
	
	public GuestPower() {
		
		
	}
	
	public boolean dischargeMinutes(int numMinutes) {
		remainingCapacity -= numMinutes*MINUTEBURNRATE;
		if(remainingCapacity <= 0) remainingCapacity = 0;
		if(remainingCapacity>0) return true;
		else return false;
	}
	
	public boolean dischargeTransfer(double seconds) {
		remainingCapacity -= (seconds*(TRANSFERBURNRATE))/60.0;
		if(remainingCapacity <= 0) remainingCapacity = 0;
		if(remainingCapacity>0) return true;
		else return false;
	}
	
	public double remainingPower() {
		return remainingCapacity;
	}
	
}
