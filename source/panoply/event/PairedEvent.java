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
 
}
