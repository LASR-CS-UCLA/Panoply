package panoply.apps.analyzer;

import panoply.network.PanoplyNetworkInterface;
import analyzer.event.*;

public class DefaultPanoplyExtraEventTypes {
	public static AnalyzerEventType SMART_PARTY_FADE_OUT_AUDIO = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"FadeOutAudio"
			});
	public static AnalyzerEventType PANOPLY_NET_IF_UP = new AnalyzerEventType(new String[]{
			PanoplyAnalyzerEvent.PANOPLY_EVENT,
			"NetInterfaceUp"
			}); 
}
