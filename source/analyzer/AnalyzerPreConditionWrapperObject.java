package analyzer;

import java.util.*;
import javax.swing.JTextField;

import analyzer.event.AnalyzerEvent;
import analyzer.event.EventParsingException;

/**
 * @author Nam Nguyen
 * 
 * The condition object is the pre
 *
 */
public class AnalyzerPreConditionWrapperObject extends AnalyzerConditionWrapperObject{

	public AnalyzerPreConditionWrapperObject (AnalyzerObject conditionobj, 
			AnalyzerObjectState conditionstate, 
			Vector<AnalyzerConditionWrapperObject> lowerlevelconditionlst){
		super(conditionobj, conditionstate, 
				lowerlevelconditionlst);
	}
	
	public AnalyzerPreConditionWrapperObject (AnalyzerObject conditionobj, 
			AnalyzerObjectState conditionstate){
		super(conditionobj, conditionstate);
	}
	
	public AnalyzerPreConditionWrapperObject (AnalyzerObject conditionobj){
		super(conditionobj, conditionobj.getAnalyzerObjectState());
	}
	
	public AnalyzerPreConditionWrapperObject (AnalyzerObject conditionobj, 
			AnalyzerConditionWrapperObject lowerlevelcondition){		
		this(conditionobj);
		lowerLevelConditionList = new Vector<AnalyzerConditionWrapperObject>();
		lowerLevelConditionList.add(lowerlevelcondition);
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerConditionWrapperObject#isMatch(analyzer.AnalyzerConditionWrapperObject)
	 * 
	 * For a full match, only the state needs to check.  Once the states match,
	 * the condition objects must match too:
	 * 		Why? The state contains the ID of the condition object so once the states matches,
	 * 		the condition object match
	 * 
	 */
	public boolean isMatch(AnalyzerConditionWrapperObject conditionWrapperObject){
		if (conditionWrapperObject==null) return false;
		if (conditionState==null) return false;
		return (conditionState.isMatch(conditionWrapperObject.getAnalyzerObjectState()));
	}
	
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerConditionWrapperObject#isSubConditionOf(analyzer.AnalyzerConditionWrapperObject)
	 */
	public boolean isSubConditionOf(AnalyzerConditionWrapperObject conditionWrapperObject){
		if ((conditionWrapperObject==null) || (conditionWrapperObject.getAnalyzerObjectState()==null)) return false; 
		return conditionWrapperObject.getAnalyzerObjectState().isSubStateOf(getAnalyzerObjectState());
	}
	
	public static void buildHierachyCond(AnalyzerEvent anaevent){
		Vector<AnalyzerConditionWrapperObject> flatCondLst =
			anaevent.getDirectPreCondEventWrapperList();		

		Vector<AnalyzerConditionWrapperObject> hierachyCondLst = new Vector<AnalyzerConditionWrapperObject>();
		for (int i=0; i<flatCondLst.size(); i++){
			AnalyzerConditionWrapperObject newcond = flatCondLst.get(i);
			merge(hierachyCondLst, newcond, flatCondLst);
		}
		
		// run again to make sure all sub condition repetition are added
		for (int i=0; i<flatCondLst.size(); i++){
			AnalyzerConditionWrapperObject newcond = flatCondLst.get(i);
			merge(hierachyCondLst, newcond, flatCondLst);
		}
		
		anaevent.setHierachyDirectPreCondEventWrapperList(hierachyCondLst);
	}
	
	public static AnalyzerPreConditionWrapperObject getPreConditionObjectFromComponentIndices(
			Vector<ComponentIndices> compindices){
		String objid = null;
		String objtyp = null;
		AnalyzerObjectState objstate = null;
		for (int i=0; i<compindices.size(); i++){
			ComponentIndices comp = compindices.get(i);
			switch (comp.getIndex()){
			case COND_OBJ_ID_COMPONENT_IDX:
				Object[] pairvalues = (Object[]) comp.getValue(); 
				if (pairvalues[1] instanceof JTextField){
					objid = ((JTextField) pairvalues[1]).getText();
					if ((objid!=null) && objid.isEmpty()) objid = null;
				}
				break;
			case COND_OBJ_TYPE_COMPONENT_IDX:
				pairvalues = (Object[]) comp.getValue(); 
				if (pairvalues[1] instanceof JTextField){
					objtyp = ((JTextField) pairvalues[1]).getText();
					if ((objtyp!=null) && objtyp.isEmpty()) objtyp = null;
				}
				break;
			case COND_OBJ_STATE_COMPONENT_IDX: 
				objstate = AnalyzerObjectState.createObjectStateFromComponentIndices(
						(Vector<ComponentIndices>) comp.getValue());
				break;
			}
		}	// for
		
		if ((objid==null) && (objtyp==null) && (objstate==null)) return null;		
		return  new AnalyzerPreConditionWrapperObject(
				new DefaultStatelessAnalyzerObject(objid, AnalyzerObjectType.parseObjectType(objtyp)), objstate);		
	}
	
	/**
	 * @param st: String Tokenizer with preset seperator
	 * @return AnalyzerPreConditionObject (never NULL)
	 * @throws EventParsingException
	 */	
	public static AnalyzerPreConditionWrapperObject parse(StringTokenizer st,
			HashMap<String,AnalyzerObject> analyzerobjmap)
				throws EventParsingException{
		AnalyzerObjectType atype = null;
		String aid = null;
		AnalyzerObjectState astate = null;
		Vector<AnalyzerConditionWrapperObject> lowerlevelcondlst = new Vector<AnalyzerConditionWrapperObject>();
		while (st.hasMoreTokens()){
			String tagName = st.nextToken();
			if (AnalyzerEvent.PRE_COND_TYPE_TAG.equals(tagName)){
				atype = AnalyzerObjectType.parseObjectType(st);				
			} else if (AnalyzerEvent.PRE_COND_UID_TAG.equals(tagName)){
				aid = AnalyzerEvent.parseString(st);		
			} else if (AnalyzerEvent.STATE_OPEN_TAG.equals(tagName)){
				astate = AnalyzerObjectState.parse(st);
			} else if (AnalyzerEvent.PRE_COND_TAG.equals(tagName)){
				// recursively parse
				AnalyzerPreConditionWrapperObject subcondobj = AnalyzerPreConditionWrapperObject.parse(st, analyzerobjmap);
				lowerlevelcondlst.add(subcondobj);
			} else if (AnalyzerEvent.PRE_COND_CLOSE_TAG.equals(tagName)){
				AnalyzerObject anaobj = null;
				if (analyzerobjmap!=null) anaobj = analyzerobjmap.get(aid);
				if (anaobj==null) anaobj = new DefaultStatelessAnalyzerObject(aid, atype);
				return new AnalyzerPreConditionWrapperObject(anaobj, astate, lowerlevelcondlst);
			} else throw new EventParsingException(EventParsingException.INVALID_TAG);
		}
		throw new EventParsingException(EventParsingException.CLOSE_TAG_EXPECT); 
	}
}
