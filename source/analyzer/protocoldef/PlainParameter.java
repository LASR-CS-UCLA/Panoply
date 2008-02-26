package analyzer.protocoldef;

import java.io.Serializable;

public class PlainParameter implements Serializable {
	/**
	 * 
	 */
	private static final long serialVersionUID = 5878378281306684117L;
	String name = null;
	String value = null;
	
	public PlainParameter(){		
	}
	
	public PlainParameter(String paramname, String paramvalue){		
		set(paramname, paramvalue);
	}
	
	public String getName(){
		return name;
	}
	
	public String getValue(){
		return value;
	}
	
	public void set(String paramname, String paramvalue){
		name = paramname;
		value = paramvalue;
	}
}
