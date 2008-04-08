package panoply.apps.analyzer.log.io;

import panoply.sphere.SphereID;
import analyzer.log.LogFragmentDescriptor;

/**
 * @author Nam Nguyen
 * 
 * For raw content (PanoplyLogFragmentDescriptor for cooked content)
 *
 */
public class PanoplyLogFragmentContent extends LogFragmentDescriptor{
	/**
	 * 
	 */
	private static final long serialVersionUID = -6760307353424872638L;
	public SphereID sphereOwner = null;
	
	public StringBuffer getRawContent(){
		return (StringBuffer) getUserContent();
	}
	
	public void setRawContent(StringBuffer sb){
		setUserContent(sb);
	}
}
