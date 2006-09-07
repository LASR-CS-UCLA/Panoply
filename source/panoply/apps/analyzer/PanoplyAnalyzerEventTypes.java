package panoply.apps.analyzer;

import analyzer.*;
import analyzer.event.*;

public class PanoplyAnalyzerEventTypes implements AnalyzerEventInterface{
	AnalyzerEventType eventType = null;
	
	public PanoplyAnalyzerEventTypes(String[] typs){
		eventType = new AnalyzerEventType(typs);
	}
		
	/**
	 * Generate an AnalyzerEvent
	 * @param creator
	 * @param sender
	 * @param receiver
	 * @param finalReceiver
	 * @param eventstatus:		(send/receive/queue, ...) those constants defined in AnalyzerEvent
	 */
	public PanoplyAnalyzerEvent createAnalyzerEvent(
					Object creator, 
					Object sender, 
					Object receiver,
					Object finalReceiver,
					long eventstatus				// status defined in AnalyzerEvent.EVENTSTATUS_????
					){
		PanoplyAnalyzerEvent e = PanoplyAnalyzerEvent.generateExtraEvent(
    			eventType, 	// type of event
    			null, 		// auto generated userDefinedID
    			DefaultAnalyzerObject.createAnalyzerObject(creator), 
    			DefaultAnalyzerObject.createAnalyzerObject(sender), 
    			DefaultAnalyzerObject.createAnalyzerObject(receiver), 
    			eventstatus);
		return e;
	}

	public static final PanoplyAnalyzerEventTypes SMART_PARTY_FADE_OUT_AUDIO = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"FadeOutAudio"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_COMMUNITY_MAP_ADD =  new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"CommunityMapAdd"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_COMMUNITY_MAP_REMOVE =  new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"CommunityMapAdd"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_DHCP_SUCCEED =  new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"DHCPSucceed"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_DOORMAN_JOIN_THREAD =  new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"DoormanJoinThread"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_ESI_SESSION_SOCK_HANDSHAKE =  new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"ESISessionSockHandshake"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_ESI_REBINDED =  new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"ESIRebinded"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_ESI_SSL_INITIALIZED =  new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"ESISSLInitialized"
			});
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_BEACON_MEASUREMENT = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationBeaconMeasurement"
			});
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_EST_LOC = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationEstimateLocation"
			});
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_EXPORT = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapExport"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_IMPORT = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapExport"
			});
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_ADD = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapAdd"
			});
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_RELOAD = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapReload"
			});
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_REMOVE= new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapRemove"
			});
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_SET_DEFAULT = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapSetDefault"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_SERIALIZE_OUT = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapSerializeOut"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_SERIALIZE_IN = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapSerializeIn"
			});  
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_SCANNER = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationScanner"
			});  
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_PROCESS_TRACE = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationProcessTrace"
			});  
	
	public static final PanoplyAnalyzerEventTypes MULCAST_BEACON_EMIT_AD = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"MulCastBeaconEmitAd"
			});
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_NET_IF_UP = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"NetInterfaceUp"
			});
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_OBJECT_CREATION = new PanoplyAnalyzerEventTypes(new String[] {
			PanoplyAnalyzerEvent.PANOPLY_EVENT, 
			AnalyzerEventType.OBJECT_CREATION_EVENT
			});
	
	public static final PanoplyAnalyzerEventTypes UDP_BEACON_EMIT_AD = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"UDPBeaconEmitAd"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_WARNING =  new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"WarningMsg"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_WIFI_SETUP_FOO =  new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"WifiSetupFoo"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_WIFI_SETUP_PANOPLY =  new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"WifiSetupPanoply"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_WIFI_START_DISCOVERY = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"WifiStartDiscovery"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_WIFI_STOP_DISCOVERY = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"WifiStartDiscovery"
			}); 
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_WIFI_MEASUREMENT = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"WifiMeasurement"
			});   
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_COMMAND_LINE_IF(String command){
		if (command==null) command = "";
		return new PanoplyAnalyzerEventTypes(new String[]{
				PanoplyAnalyzerEvent.PANOPLY_EVENT,
				"CommandLineIF",
				command
				}); 
	}
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_SEND_CMD_LINE_TO_APP = new PanoplyAnalyzerEventTypes(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"SendCmdLineToApp"
			}); 
}
