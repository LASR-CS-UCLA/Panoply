package panoply.event;

public class PairedEvent extends Event {

    //currently just a placeholder
    public PairedEvent() {
        super();
        paired = true;
    }
    
    //generate a response to a PairedEvent event
    public PairedEvent(PairedEvent ping) {
        super();
        paired = true;
        setSupplemental(ping.getUniqueID().toString());
        //was the event local?
    }
 
    static Event generateResponse(PairedEvent ping) {
        Event pong = null;
        if(ping.visitedSpheres.size() > 1)  {//not a local event, send a DirectedEvent as a reponse
            pong = new DirectedEvent(ping);
        } else { //event was local
            
        }
        return pong;    
    }
}
