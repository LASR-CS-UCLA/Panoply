package panoply.apps.analyzer;

import analyzer.event.*;

public final class DefaultPanoplyExtraEventTypes {
	public static final AnalyzerEventType SMART_PARTY_FADE_OUT_AUDIO = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"FadeOutAudio"
			}); 
	
	public static final AnalyzerEventType PANOPLY_COMMUNITY_MAP_ADD =  new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"CommunityMapAdd"
			}); 
	
	public static final AnalyzerEventType PANOPLY_COMMUNITY_MAP_REMOVE =  new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"CommunityMapAdd"
			}); 
	
	public static final AnalyzerEventType PANOPLY_DHCP_SUCCEED =  new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"DHCPSucceed"
			}); 
	
	public static final AnalyzerEventType PANOPLY_DOORMAN_JOIN_THREAD =  new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"DoormanJoinThread"
			}); 
	
	public static final AnalyzerEventType PANOPLY_ESI_SESSION_SOCK_HANDSHAKE =  new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"ESISessionSockHandshake"
			}); 
	
	public static final AnalyzerEventType PANOPLY_ESI_REBINDED =  new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"ESIRebinded"
			}); 
	
	public static final AnalyzerEventType PANOPLY_ESI_SSL_INITIALIZED =  new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"ESISSLInitialized"
			});
	
	public static final AnalyzerEventType PANOPLY_LOCATION_BEACON_MEASUREMENT = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationBeaconMeasurement"
			});
	
	public static final AnalyzerEventType PANOPLY_LOCATION_EST_LOC = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationEstimateLocation"
			});
	
	public static final AnalyzerEventType PANOPLY_LOCATION_MAP_EXPORT = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapExport"
			}); 
	
	public static final AnalyzerEventType PANOPLY_LOCATION_MAP_IMPORT = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapExport"
			});
	
	public static final AnalyzerEventType PANOPLY_LOCATION_MAP_ADD = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapAdd"
			});
	
	public static final AnalyzerEventType PANOPLY_LOCATION_MAP_RELOAD = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapReload"
			});
	
	public static final AnalyzerEventType PANOPLY_LOCATION_MAP_REMOVE= new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapRemove"
			});
	
	public static final AnalyzerEventType PANOPLY_LOCATION_MAP_SET_DEFAULT = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapSetDefault"
			}); 
	
	public static final AnalyzerEventType PANOPLY_LOCATION_MAP_SERIALIZE_OUT = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapSerializeOut"
			}); 
	
	public static final AnalyzerEventType PANOPLY_LOCATION_MAP_SERIALIZE_IN = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationMapSerializeIn"
			});  
	
	public static final AnalyzerEventType PANOPLY_LOCATION_SCANNER = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationScanner"
			});  
	
	public static final AnalyzerEventType PANOPLY_LOCATION_PROCESS_TRACE = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"LocationProcessTrace"
			});  
	
	public static final AnalyzerEventType MULCAST_BEACON_EMIT_AD = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"MulCastBeaconEmitAd"
			});
	
	public static final AnalyzerEventType PANOPLY_NET_IF_UP = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"NetInterfaceUp"
			});
	
	public static final AnalyzerEventType PANOPLY_OBJECT_CREATION = new AnalyzerEventType(new String[] {
			PanoplyAnalyzerEvent.PANOPLY_EVENT, 
			AnalyzerEventType.OBJECT_CREATION_EVENT
			});
	
	public static final AnalyzerEventType UDP_BEACON_EMIT_AD = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"UDPBeaconEmitAd"
			}); 
	
	public static final AnalyzerEventType PANOPLY_WARNING =  new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"WarningMsg"
			}); 
	
	public static final AnalyzerEventType PANOPLY_WIFI_SETUP_FOO =  new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"WifiSetupFoo"
			}); 
	
	public static final AnalyzerEventType PANOPLY_WIFI_SETUP_PANOPLY =  new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"WifiSetupPanoply"
			}); 
	
	public static final AnalyzerEventType PANOPLY_WIFI_START_DISCOVERY = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"WifiStartDiscovery"
			}); 
	
	public static final AnalyzerEventType PANOPLY_WIFI_STOP_DISCOVERY = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"WifiStartDiscovery"
			}); 
	
	public static final AnalyzerEventType PANOPLY_WIFI_MEASUREMENT = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"WifiMeasurement"
			});   
	
	public static final AnalyzerEventType PANOPLY_COMMAND_LINE_IF(String command){
		if (command==null) command = "";
		return new AnalyzerEventType(new String[]{
				PanoplyAnalyzerEvent.PANOPLY_EVENT,
				"CommandLineIF",
				command
				}); 
	}
	
	public static final AnalyzerEventType PANOPLY_SEND_CMD_LINE_TO_APP = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"SendCmdLineToApp"
			}); 
}
