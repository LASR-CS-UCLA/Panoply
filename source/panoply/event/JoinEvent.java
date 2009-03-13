/*
 * Created on Mar 12, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.event;

import analyzer.event.AnalyzerEvent;
import analyzer.log.AnalyzerEventParameter;
import panoply.network.Network;
/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class JoinEvent extends DoormanEvent {
    
	Runnable authenticator;
	//JoinCallback callback;
    
	/**
     * 
     */
    private static final long serialVersionUID = 3617013065720148275L;
    Network netconf = null; //network config
    
    public JoinEvent() {
        super();
        this.type.val = EventType.DOORMAN;
    }
    
    public JoinEvent(int type) {
        super();
        this.type.val = EventType.DOORMAN;
        this.subType.val = type;
    }
    
    public JoinEvent(Network net) {
        super();
        this.type.val = EventType.DOORMAN;
        this.subType.val = EventSubType.REQUEST;
        netconf = net;
    }
	
	public JoinEvent(Network net, int type) {
		super();
		this.type.val = EventType.DOORMAN;
        this.subType.val = type;
        netconf = net;
	}
	
	public void setAuthenticator(Runnable auth) {
		attachment = auth;
	}
	
	public Runnable getAuthenticator() {
		return (Runnable) attachment;
	}
    public Network getNetwork() {
        return netconf;
    }

    public void setNetwork(Network net) {
        netconf = net;
    }
    /* (non-Javadoc)
     * @see java.lang.Comparable#compareTo(T)
     */
    public int compareTo(JoinEvent o) {
        // TODO Auto-generated method stub
        return 0;
    }
	
	public boolean equals(JoinEvent e) {
		if(e.subType.val == subType.val)
			return (e.netconf.equals(netconf));
		else return false;
	}
    
	/* (non-Javadoc)
	 * @see panoply.event.Event#addExtraParameters(panoply.apps.analyzer.event.PanoplyAnalyzerEvent)
	 */
	public void addExtraParameters(AnalyzerEvent anaevt){
		super.addExtraParameters(anaevt);
		if ((netconf!=null) && (netconf.getGateway()!=null)){			
			String hostname = netconf.getGateway().getHostName();
			AnalyzerEventParameter param = new AnalyzerEventParameter("GatewayAddress", hostname + ":" + netconf.getPort());
			anaevt.addEventParameter(param);
		}
	}	

}
