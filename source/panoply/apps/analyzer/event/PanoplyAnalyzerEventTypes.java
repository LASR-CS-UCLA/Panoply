package panoply.apps.analyzer.event;

import analyzer.event.*;
import analyzer.object.DefaultStatelessAnalyzerObject;

/**
 * @author Nam Nguyen
 * 
 * Various static predefined AnalyzerEventType for Panoply
 */
public class PanoplyAnalyzerEventTypes extends AnalyzerEventType implements AnalyzerEventInterface {
	/**
	 * 
	 */
	private static final long serialVersionUID = -447321804187615171L;
	// AnalyzerEventType eventType = null;
	public static final String PANOPLY_EVENT_TYPE_STR = "panoplyevent";
	public static final String PANOPLY_POLICY_EVENT_TYPE_STR = "policyevent";

	// dummy constructor for getClass().newInstance() to work without any argument
	public PanoplyAnalyzerEventTypes() {
		super((String)null);
	}
	
	public PanoplyAnalyzerEventTypes(String[] typs) {
		super(typs);
		// eventType = new AnalyzerEventType(typs);
	}

	/**
	 * Generate an AnalyzerEvent
	 * Override the super class
	 * 
	 * @param creator
	 * @param sender
	 * @param receiver
	 * @param finalReceiver
	 * @param eventstatus:
	 *            (send/receive/queue, ...) those constants defined in
	 *            AnalyzerEvent
	 */
	public AnalyzerEvent createAnalyzerEvent(Object creator,
			Object sender, Object receiver, Object finalReceiver,
			int eventstatus // status defined in
								// AnalyzerEvent.EVENTSTATUS_????
	) {
		AnalyzerEvent e = PanoplyHelper.generateEvent(
				this, // type of event
				null, // auto generated userDefinedID
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(creator),
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(sender),
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(receiver),
				eventstatus);
		if ((eventstatus == AnalyzerEvent.EVENTSTATUS_CREATED) ||
				(eventstatus == AnalyzerEvent.EVENTSTATUS_CREATING)){
			// assign the appObject to the created object (in the receiver field)
			// so that we can keep track the state of the created
			e.setApplicationObject(e.getReceiver());
		}
		return e;
	}	

	public static PanoplyAnalyzerEventTypes getPanoplyAnalyzerEventType(
			panoply.event.Event panoplyEvent) {
		if (panoplyEvent == null)
			return null;
		else
			return new PanoplyAnalyzerEventTypes(new String[] {
					PANOPLY_EVENT_TYPE_STR, 
					AnalyzerEventType.APP_NATIVE_EVENT,
					panoplyEvent.getType().toString(),
					panoplyEvent.getSubType().toString(),
					panoplyEvent.getUserType()
			});
	}

	public static PanoplyAnalyzerEventTypes getPanoplyAnalyzerEventType(
			panoply.policy.NegotiationMessage negotiationMsg) {
		if (negotiationMsg == null)
			return null;
		else
			return new PanoplyAnalyzerEventTypes(
					new String[] {
							PANOPLY_EVENT_TYPE_STR,
							PANOPLY_POLICY_EVENT_TYPE_STR,
							panoply.policy.NegotiationMessageType.toString(negotiationMsg.getType()) });
	}

	public static final PanoplyAnalyzerEventTypes DOOR_CONTROLLER_DOOR_CLOSE = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "DoorControllerDoorClose"});
	public static final PanoplyAnalyzerEventTypes DOOR_CONTROLLER_DOOR_OPEN = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "DoorControllerDoorOpen"});
	public static final PanoplyAnalyzerEventTypes DOOR_CONTROLLER_PORT_FOUND = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "DoorControllerPortFound"});
	public static final PanoplyAnalyzerEventTypes DOOR_CONTROLLER_PORT_OPEN = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "DoorControllerPortOpen"});
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_COMMUNITY_MAP_ADD = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "CommunityMapAdd" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_COMMUNITY_MAP_REMOVE = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "CommunityMapAdd" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_DHCP_SUCCEED = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "DHCPSucceed" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_DOORMAN_JOIN_MANAGER_SOCKET_CONNECT = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "DoormanJoinManagerSocketConnect" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_DOORMAN_JOIN_THREAD = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "DoormanJoinThread" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_ESI_SESSION_SOCK_HANDSHAKE = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "ESISessionSockHandshake" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_ESI_REBINDED = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "ESIRebinded" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_ESI_SSL_INITIALIZED = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "ESISSLInitialized" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_BEACON_MEASUREMENT = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "LocationBeaconMeasurement" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_EST_LOC = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "LocationEstimateLocation" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_EXPORT = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "LocationMapExport" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_IMPORT = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "LocationMapExport" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_ADD = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "LocationMapAdd" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_RELOAD = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "LocationMapReload" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_REMOVE = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "LocationMapRemove" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_SET_DEFAULT = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "LocationMapSetDefault" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_SERIALIZE_OUT = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "LocationMapSerializeOut" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_MAP_SERIALIZE_IN = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "LocationMapSerializeIn" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_SCANNER = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "LocationScanner" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_LOCATION_PROCESS_TRACE = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "LocationProcessTrace" });
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_NEGOTIATION_TERMINATED = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "NegotiationTerminated" });
	
	
	public static final PanoplyAnalyzerEventTypes MULCAST_BEACON_EMIT_AD = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "MulCastBeaconEmitAd" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_NET_IF_UP = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "NetInterfaceUp" });
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_OBJECT_ASSOCIATION = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR,
					AnalyzerEventType.OBJECT_ASSOCIATION_EVENT });
	public static final PanoplyAnalyzerEventTypes PANOPLY_OBJECT_CREATION = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR,
					AnalyzerEventType.OBJECT_CREATION_EVENT });
	public static final PanoplyAnalyzerEventTypes PANOPLY_OBJECT_UNASSOCIATION = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR,
					AnalyzerEventType.OBJECT_UNASSOCIATION_EVENT });
	
	public static final PanoplyAnalyzerEventTypes UDP_BEACON_EMIT_AD = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "UDPBeaconEmitAd" });

	public static final PanoplyAnalyzerEventTypes PANOPLY_TIMEOUT = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "PanoplyTimeout" });
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_WARNING = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "WarningMsg" });
	
	public static final PanoplyAnalyzerEventTypes PANOPLY_WIFI_SETUP_FOO = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "WifiSetupFoo" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_WIFI_SETUP_PANOPLY = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "WifiSetupPanoply" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_WIFI_START_DISCOVERY = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "WifiStartDiscovery" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_WIFI_STOP_DISCOVERY = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "WifiStartDiscovery" });
	public static final PanoplyAnalyzerEventTypes PANOPLY_WIFI_MEASUREMENT = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "WifiMeasurement" });	


	public static final PanoplyAnalyzerEventTypes PANOPLY_COMMAND_LINE_IF(
			String command) {
		if (command == null)
			command = "";
		return new PanoplyAnalyzerEventTypes(new String[] {
				PANOPLY_EVENT_TYPE_STR, "CommandLineIF", command });
	}

	public static final PanoplyAnalyzerEventTypes PANOPLY_SEND_CMD_LINE_TO_APP = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "SendCmdLineToApp" });
	
	public static final PanoplyAnalyzerEventTypes SMART_PARTY_FADE_OUT_AUDIO = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "FadeOutAudio" });
	
	public static final PanoplyAnalyzerEventTypes SMART_PARTY_MEDIA_FILE_RECV = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "MediaFileRecv" });
	
	public static final PanoplyAnalyzerEventTypes SMART_PARTY_MEDIA_FILE_PLAY = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "MediaFilePlay" });
	
	public static final PanoplyAnalyzerEventTypes SMART_PARTY_SPLA_NEED_NEW_SONG = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "RoomNeedNewSong" });
	
	public static final PanoplyAnalyzerEventTypes SMART_PARTY_SPLA_SONG_QUEUE_NOT_FULL = new PanoplyAnalyzerEventTypes(
			new String[] { PANOPLY_EVENT_TYPE_STR, "SongQueueNotFull" });
	
	
}
