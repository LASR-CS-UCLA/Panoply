package analyzer.utils;

import java.util.*;

public class AttributeList {
	Vector<String> list = new Vector<String>();
	
	public AttributeList(String attr){
		list.add(attr);
	}
	
	public AttributeList(String attr1, String attr2){
		list.add(attr1);
		list.add(attr2);
	}
	
	public AttributeList(String attr1, String attr2, String attr3){
		list.add(attr1);
		list.add(attr2);
		list.add(attr3);
	}
	
	public void add(String attr){
		list.add(attr);
	}
	
	public boolean isAttributeMatched(String attr){
		if (attr==null) return false;
		if (list.size()<=0) return false;
		return (attr.equals(list.get(0)));
	}
	
	public String get(int i){
		if ((i>=0) && (i<list.size())){
			return list.get(i);
		}
		return null;
	}
	
	public int size(){
		return list.size();
	}
}
