package panoply.apps.smartparty;

import java.io.Serializable;
import panoply.sphere.SphereID;


public class MediaNomination implements Serializable {
	MediaMetaData nomination; // metadata for nomination
	SphereID producerid;
	
	public MediaNomination(MediaMetaData nom, SphereID pid) {
		nomination = nom;
		producerid = pid;
	}
	
	public String toString() {
		StringBuffer sb = new StringBuffer();
		sb.append(nomination.toString());
		sb.append(" from " + producerid);
		return new String(sb);
	}

}