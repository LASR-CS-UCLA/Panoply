package analyzer;

public class ComponentIndices {
	int index;
	Object value = null;
	
	public ComponentIndices (int idx){
		index = idx;
	}
	
	public void setValue(Object val){
		value = val;
	}
	
	public Object getValue(){
		return value;
	}
}
