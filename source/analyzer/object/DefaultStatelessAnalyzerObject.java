package analyzer.object;

import java.io.Serializable;

/**
 * @author Nam Nguyen
 * 
 * Stateless default analyzer object.  No state is recorded/stored so
 * don't attempt to get a state on object of this type
 *
 */
public class DefaultStatelessAnalyzerObject extends DefaultAnalyzerObject implements Serializable{	
	public DefaultStatelessAnalyzerObject(){
		super();
		setObjectStateAllowed(false);
	}
	
	public DefaultStatelessAnalyzerObject(String id, AnalyzerObjectType type){
		super(id, type);
		setObjectStateAllowed(false);
	}
	
	public DefaultStatelessAnalyzerObject(String stringObject){
		super(stringObject);
		setObjectStateAllowed(false);
	}
	
	public DefaultStatelessAnalyzerObject(Class classObject){
		super(classObject);
		setObjectStateAllowed(false);
	}
	
	/**
	 * Create a default stateless analyzer object wrapper for an obj
	 * @param obj
	 * @return
	 */
	public final static AnalyzerObject createStatelessAnalyzerObject(Object obj){
		if (obj==null) return null;
		if (obj instanceof AnalyzerObject) return (AnalyzerObject) obj;
		return new DefaultStatelessAnalyzerObject(obj.toString(), new AnalyzerObjectType(obj.getClass().getCanonicalName()));
	}
}
