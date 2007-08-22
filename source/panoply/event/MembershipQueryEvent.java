package panoply.event;



public class MembershipQueryEvent extends BlockingPairedEvent {
    
    //public SphereHandle[][] membershipInfo = null;
    //SphereHandle target = null;
    private boolean receivedResponse = false;
    public MembershipQueryEvent() {
        super();
        this.type.val = EventType.MEMBERSHIP;
        this.subType.val = EventSubType.REQUEST;
        eventinterest = new int[] {EventType.MEMBERSHIP};
        }

    public void waitForResponse() {
        while(!receivedResponse) {
            //try {
            //    Thread.sleep(500);
            //} catch (InterruptedException e) {
            //}
        }
    }

    public void queueEvent(Event event) {
		// logEventQueued(event);		// logging trace for analyzer
        if(event.uid.equals(this.uid)) {
            receivedResponse = true;
            //membershipInfo = (SphereHandle[][]) event.attachment;
        }
    }
}
