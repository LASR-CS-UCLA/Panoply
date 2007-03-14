package panoply.utils;

public class Measurements {
	
	public static long sphereUp = 0;
	public static long matchVoucher = 0;
	public static long activateVoucher = 0; //configure the interface with network
	public static long networkConfigured = 0; //
	public static long startingNegotiation = 0;
	public static long endingNegotiation = 0;
	public static long joinVoucherSpecifiedGroup = 0;
	public static long receiveLocalizationMap = 0;
	public static long applyLocalizationMap = 0;
	public static long localize = 0;
	public static long joinLocationGroup = 0;
	public static boolean exit = true;
	
	
	public static void printStats() {
		System.err.println("MatchVoucher:  " + (matchVoucher - sphereUp));
		System.err.println("ActivateVoucher:  " + (activateVoucher - matchVoucher));
		System.err.println("NetworkConfigured:  " + (networkConfigured-activateVoucher));
		System.err.println("BeganNegotiation:  " + (startingNegotiation-networkConfigured));
		System.err.println("NegotiationDuration:  " + (endingNegotiation-startingNegotiation));
		System.err.println("JoinVoucherSpecifiedGroup:  " + (joinVoucherSpecifiedGroup-networkConfigured));
		System.err.println("ReceiveLocalizationMap:  " + (receiveLocalizationMap-joinVoucherSpecifiedGroup));
		System.err.println("ApplyLocalizationMap:  " + (applyLocalizationMap-receiveLocalizationMap));
		System.err.println("Localize:  " + (localize-applyLocalizationMap));
		System.err.println("JoinLocationGroup:  " + (joinLocationGroup-localize));
		System.err.println("Total:  " + (joinLocationGroup-sphereUp));
		System.err.println("TotalNoLoco:  " + ((joinLocationGroup-sphereUp)-(localize-applyLocalizationMap)));
	}
	
}
