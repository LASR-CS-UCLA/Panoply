package panoply.event;
;

public class BlockingPairedEvent extends PairedEvent {
    /**
	 * 
	 */
	private static final long serialVersionUID = 4051326734320285494L;
	int [] eventinterest;
    String []suppinterest;
    boolean receivedResponse = false;
    
    public BlockingPairedEvent() {
        super();
        
    }
    
    public int[] getEventInterest() {
        return eventinterest;
    }
    
    public String[] getSupplementalEventInterest() {
        return suppinterest;        
    }
    
    public void queueEvent(Event event) {
        if(event.userType == userType) receivedResponse = true;
    }

    public boolean isLive() {
        // TODO Auto-generated method stub
        return !receivedResponse;
    }
}
