package panoply.utils;

public class Measurements {
	
	
	public static long sphereUp = 0;
	public static long matchVoucher = 0;
	public static long activateVoucher = 0; //configure the interface with network
	public static long addressAcquired = 0;
	
	public static long startingNegotiation = 0;
	public static long endingNegotiation = 0;
	public static long joinVoucherSpecifiedGroup = 0;
	public static long receiveLocalizationMap = 0;
	public static long applyLocalizationMap = 0;
	public static long localize = 0;
	public static long joinLocationGroup = 0;
	public static long completedAuthentication = 0;
    
	//For IF
	public static long requestRescuer = 0;
	public static long gotRescuer = 0;
	public static long gotLocationDescription = 0;
	
	public static int SMARTPARTYOH = 1;
	public static int INTFICRESCUE = 2;
	public static int measurementMode = INTFICRESCUE;
	
	public static boolean on = true; //are we measuring?
	public static boolean exit = false;
	
	
	
	public static void printStats() {
		System.err.println("MatchVoucher:  " + (matchVoucher - sphereUp));
		System.err.println("NetworkConfigured:  " + (activateVoucher - matchVoucher));
		System.err.println("AddressAcquired:  " + (addressAcquired-activateVoucher));
		System.err.println("BeganNegotiation:  " + (startingNegotiation-addressAcquired));
		System.err.println("NegotiationDuration:  " + (endingNegotiation-startingNegotiation));
		System.err.println("JoinVoucherSpecifiedGroup:  " + (joinVoucherSpecifiedGroup-addressAcquired));
		System.err.println("ReceiveLocalizationMap:  " + (receiveLocalizationMap-joinVoucherSpecifiedGroup));
		System.err.println("ApplyLocalizationMap:  " + (applyLocalizationMap-receiveLocalizationMap));
		System.err.println("Localize:  " + (localize-applyLocalizationMap));
		System.err.println("JoinLocationGroup:  " + (joinLocationGroup-localize));
		System.err.println("Total:  " + (joinLocationGroup-sphereUp));
		System.err.println("TotalNoLoco:  " + ((joinLocationGroup-sphereUp)-(localize-applyLocalizationMap)));
	}

	
	public static void printStats2() {
		System.err.println("Localize: " + (localize-sphereUp)); //localization
		System.err.println("NetworkConfigured: " + (activateVoucher-localize));//configurde network
		System.err.println("AddressAcquired: " + (addressAcquired-activateVoucher)); //get address
		System.err.println("CompletedAuthentication: " + (completedAuthentication-addressAcquired)); //authenticator completed
		System.err.println("RequestedRescuer: " + (requestRescuer-sphereUp)); //time from rescuerRequest to getting rescuer
		System.err.println("GotRescuer: " + (gotRescuer-requestRescuer)); //time from rescuerRequest to getting rescuer
		System.err.println("ReceivedContent: " + (gotLocationDescription-localize));//time from localizing to getting content
		System.err.println("Total:  " + (gotLocationDescription-sphereUp));
		
		
		//triggered ad hoc rescue mode
		//got ad hoc rescuer
		//got location content
	}
    

	
	
	
}
