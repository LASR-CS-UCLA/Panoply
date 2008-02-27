package panoply.apps.smartparty;

import java.io.Serializable;
import analyzer.log.AnalyzerEventParameter;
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
	
	/**
	 * NAM NGUYEN
	 * 
	 * @return
	 */
	public AnalyzerEventParameter getAnalyzerEventParameter(){
		AnalyzerEventParameter param = new AnalyzerEventParameter();
		if (nomination!=null) param.mergeSubParameter(nomination.getAnalyzerEventParameter());
		if (producerid!=null) param.addSubParameter(producerid.getAnalyzerEventParameter());
		if (param.getSubParameterCount()<=0) return null;
		else return param;
	}
}