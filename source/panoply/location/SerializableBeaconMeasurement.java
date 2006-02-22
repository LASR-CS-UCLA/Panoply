package panoply.location;

import java.io.Serializable;

import org.placelab.core.BeaconMeasurement;

public class SerializableBeaconMeasurement extends BeaconMeasurement implements Serializable {
    SerializableBeaconMeasurement(long timestamp) {
	super(timestamp);
    }

}
