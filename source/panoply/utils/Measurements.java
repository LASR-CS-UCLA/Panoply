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
		System.out.println("MatchVoucher:  " + (matchVoucher - sphereUp));
		System.out.println("ActivateVoucher:  " + (activateVoucher - matchVoucher));
		System.out.println("NetworkConfigured:  " + (networkConfigured-activateVoucher));
		System.out.println("BeganNegotiation:  " + (startingNegotiation-networkConfigured));
		System.out.println("NegotiationDuration:  " + (endingNegotiation-startingNegotiation));
		System.out.println("JoinVoucherSpecifiedGroup:  " + (joinVoucherSpecifiedGroup-networkConfigured));
		System.out.println("ReceiveLocalizationMap:  " + (receiveLocalizationMap-joinVoucherSpecifiedGroup));
		System.out.println("ApplyLocalizationMap:  " + (applyLocalizationMap-receiveLocalizationMap));
		System.out.println("Localize:  " + (localize-applyLocalizationMap));
		System.out.println("JoinLocationGroup:  " + (joinLocationGroup-localize));
		System.out.println("Total:  " + (joinLocationGroup-sphereUp));
		System.out.println("TotalNoLoco:  " + ((joinLocationGroup-sphereUp)-(localize-applyLocalizationMap)));
	}
	
}
