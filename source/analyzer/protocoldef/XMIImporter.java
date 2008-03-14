package analyzer.protocoldef;

import java.util.*;

import javax.jmi.model.ModelPackage;
import javax.jmi.reflect.RefPackage;

import org.netbeans.api.xmi.XMIReader;
import org.netbeans.api.xmi.XMIReaderFactory;
import org.netbeans.lib.jmi.xmi.InputConfig;

import org.omg.uml.foundation.core.Classifier;
import org.omg.uml.foundation.core.Parameter;
import org.omg.uml.foundation.datatypes.Expression;
import org.omg.uml.foundation.datatypes.TransitionRelation;
import org.omg.uml.foundation.datatypes.TransitionRelationEnum;
import org.omg.uml.modelmanagement.Model;
import org.omg.uml.UmlPackage;

import org.omg.uml.behavioralelements.statemachines.*;


import analyzer.event.AnalyzerEvent;

/**
 * @author Nam Nguyen
 * 
 * This class import protocol definition from XMI file
 * XMI file is created from ArgoUML
 *
 */
public class XMIImporter {
    static final String MOF_EXTENT_NAME = "MOF Extent";

    static final String MODEL_EXTENT_NAME = "model extent";

    /**
     * UML 1.4 metamodel definition in XMI format.
     */
    static final String METAMODEL_URL = "file:/root/workspace/Panoply/resources/mof/01-02-15_Diff.xml";
    
    XMIReader XMIreader = null;
    protected RefPackage refPackage = null;
    
    // Top level MOF extent.
    protected ModelPackage mofExtent = null;
    
    // Collection xmiModelCollection = null;
    
    public class UEL implements org.netbeans.lib.jmi.xmi.UnknownElementsListener {
        /*
         * @see org.netbeans.lib.jmi.xmi.UnknownElementsListener#elementFound(java.lang.String)
         */
        public void elementFound(String name) {
        }
    }

    public XMIImporter() {
		// Connect to the repository          
	    org.netbeans.api.mdr.MDRepository repository =
	    	org.netbeans.api.mdr.MDRManager.getDefault().getDefaultRepository();	    
	    
	    // MOF Package containing UML metamodel (M2).
	    javax.jmi.model.MofPackage mofPackage = null;	
	    
	    // Top level MOF extent.
	    mofExtent = (ModelPackage) repository.getExtent(MOF_EXTENT_NAME);
	    	
	    // Create an extent and read in our metamodel (M2 model)
	    if (mofExtent == null) {
	
	        try {
	            mofExtent = 
	                (ModelPackage) repository.createExtent(MOF_EXTENT_NAME);
	        } catch (org.netbeans.api.mdr.CreationFailedException e) {
	        	e.printStackTrace();
	            // throw new UmlException(e);
	        }
	        System.out.println("MDR Init - created MOF extent");
	        XMIreader = XMIReaderFactory.getDefault().createXMIReader();
	        System.out.println("MDR Init - created XMI reader");
	        java.net.URL resource = null;
	        System.out.println("reader = " + XMIreader + " resource = " + resource + " mofExtent = " + mofExtent);
	        try {
	        	resource = new java.net.URL(METAMODEL_URL);
	        } catch (java.net.MalformedURLException e){
	        	e.printStackTrace();
	        }
	        try {
	        	XMIreader.read(resource.toString(), mofExtent);
	        } catch (java.io.IOException e) {
	        	e.printStackTrace();
	            // throw new UmlException(e);
	        } catch (javax.jmi.xmi.MalformedXMIException e) {
	        	e.printStackTrace();
	            // throw new UmlException(e);
	        }
	        System.out.println("MDR Init - read UML metamodel");
	    }
	
	    for (Iterator iter =
	            mofExtent.getMofPackage().refAllOfClass().iterator();
	        iter.hasNext();) {
	        javax.jmi.model.MofPackage pkg = (javax.jmi.model.MofPackage) iter.next();
	        if ("UML".equals(pkg.getName())) {
	            mofPackage = pkg;
	            break;
	        }
	    }
	    
	    refPackage = repository.getExtent(MODEL_EXTENT_NAME);
	    System.out.println("MDR Init - tried to get UML extent");
	    if (refPackage == null) {
	        try {
	            refPackage =
	                repository.createExtent(
	                        MODEL_EXTENT_NAME, mofPackage);
	        } catch (org.netbeans.api.mdr.CreationFailedException e) {
	        	e.printStackTrace();
	            // throw new UmlException(e);
	        }
	        System.out.println("MDR Init - created UML extent");
	    }
	
	    if (refPackage == null) {
	    	System.out.println("Could not find MofPackage UML");
	        System.exit(1);
	        return;
	    } 
	    
	    // XMIReaderImpl.java
	    InputConfig config = new InputConfig();
	    // config.setUnknownElementsListener(this);
	    config.setUnknownElementsIgnored(true);
	    XMIreader = XMIReaderFactory.getDefault().createXMIReader(config);
    }
    
    /**
     * Read the XMI model file and store the model list in xmiModelCollection
     * and return it
     * 
     * @param fileURI ("file:/root/tmp.xmi")
     * @return all models in the XMI file
     */
    public ProtocolProject read(String fileURI){	    
	    try {
	    	Collection xmiModelCollection =
	            XMIreader.read(fileURI, refPackage);

			Iterator iterator =  xmiModelCollection.iterator();
			while (iterator.hasNext()) {
				Model model = (Model) iterator.next();
				System.out.println(model.getName() + " - " + model.getOwnedElement());
			}
			
	    	if (xmiModelCollection!=null) return new ProtocolProject(this, xmiModelCollection);
	    } catch (javax.jmi.xmi.MalformedXMIException e) {
	    	e.printStackTrace();
	        // throw new org.argouml.model.XmiException(e);
	    } catch (java.io.IOException e) {
	    	e.printStackTrace();
	        // throw new org.argouml.model.XmiException(e);
	    }	    
	
	    /*
		System.out.println("XMIImporter: Done reading " + fileURI);
		System.out.println(newElements.size() + " " + newElements.toString());
		
		
		Iterator iterator =  newElements.iterator();
		while (iterator.hasNext()) {
			Model model = (Model) iterator.next();
			System.out.println(model.getName() + " - " + model.getOwnedElement());
			System.out.println("ClientDep");
			printCollection(model.getClientDependency());
			System.out.println("getComment");
			printCollection(model.getComment());
			System.out.println("getConstraint");
			printCollection(model.getConstraint());
			System.out.println("getElementImport");
			printCollection(model.getElementImport());
			System.out.println("getGeneralization");
			printCollection(model.getGeneralization());
			System.out.println("getOwnedElement");
			printCollection(model.getOwnedElement());
			System.out.println("getSourceFlow");
			printCollection(model.getSourceFlow());
			System.out.println("getStereotype");
			printCollection(model.getStereotype());
			System.out.println("getTaggedValue");
			printCollection(model.getTaggedValue());
			System.out.println("getTargetFlow");
			printCollection(model.getTargetFlow());
			System.out.println("getTemplateParameter");
			printCollection(model.getTemplateParameter());
	
			
			// Collection diagrams = org.argouml.model.Model.getModelManagementHelper()
	        // .getAllModelElementsOfKind(model,OMGMetaType.StateMachine);
			Collection diagrams = OMGMetaType.getAllModelElementsOfKind(
					getModelPackage(), getUmlPackage(), model,OMGMetaType.StateMachine);
			System.out.println(diagrams);
			
			Collection ownedElements = org.argouml.model.Model.getFacade().getOwnedElements(model);
			System.out.println("Owned elements " + ownedElements);
			Iterator elements = ownedElements.iterator();
		    while (elements.hasNext()) {
				Object element = elements.next();
				System.out.println(element);
				System.out.println(org.argouml.model.Model.getFacade().getName(element));
		    }
		    
		}
		
		
		Collection stateMachineDiagrams = getAllStateMachineDiagrams(newElements);

		iterator =  stateMachineDiagrams.iterator();
		while (iterator.hasNext()) {
			StateMachine stateMachine = (StateMachine) iterator.next();
			printStateMachine(stateMachine);
		}
		*/
	    
		return null;
    }

    /**
     * @return Top level MOF extent.
     */
    public ModelPackage getModelPackage() {
        return mofExtent;
    }
    
    /**
     * @return Returns the root UML Factory package for user model.
     */
    public RefPackage getRefPackage() {
        return refPackage;
    }
    
    /**
     * @return Returns the root UML Factory package for user model.
     */
    public UmlPackage getUmlPackage() {
        return (UmlPackage) refPackage;
    }
    
    /**
     * Get all the transitions contained in a collection of state machines
     * 
     * @param stateMachineList: collection of state machines
     * @return				: all transitions
     */
    /*
    public static Collection<Transition> getAllTransitions(Collection<StateMachine> stateMachineList){
    	if (stateMachineList==null) return null;
    	Vector<Transition> transList = new Vector<Transition>();
		Iterator iterator =  stateMachineList.iterator();
		while (iterator.hasNext()) {
			StateMachine stateMachine = (StateMachine) iterator.next();
			transList.addAll(stateMachine.getTransitions());
		}
		if (transList.size()==0) return null;
		return transList;
    }
    */
    
    /*
    public static boolean isSourceTransition(Transition transition){
    	StateVertex sourceVertex = transition.getSource();
    	Collection incomingTransitions = sourceVertex.getIncoming();
    	if ((incomingTransitions==null) || (incomingTransitions.size()==0)) return true;
    	else return false;
    }
    */
    
    /**
     * Get possible post-transitions of a transition and store in vector
     * where each element is a sub-vector represent a possibility outcome.
     * Each subvector contains all the post-transition (AND relationship)
     *  
     * @param transition
     * @return				: a vector of subvector (OR of all AND)
     */
    /*
    public static Collection<Collection> getHierachyOutTransitionListOf(Transition transition){
		StateVertex outvertex = transition.getTarget();
		if (outvertex==null) return null;	
				
		Collection<Transition> outtransitionlst = outvertex.getOutgoing();
		if ((outtransitionlst==null) || (outtransitionlst.size()<=0)) return null;
		
		// check if the out relation is an OR
		// printTransition(transition);
		if (isOutTransitionRelationAnOR(transition)){
			// out relation is an OR, create a vector of possibilities
			Vector<Collection> result = new Vector<Collection>();
			Iterator iter = outtransitionlst.iterator();
			while (iter.hasNext()){
				Transition outtransition = (Transition) iter.next();
				if (!isFakeTransition(outtransition)){
					// a real transition
					Vector<Transition> subvector = new Vector<Transition>();
					subvector.add(outtransition);
					result.add(subvector);
				} else{
					// it a fake transition --> it must be a combination of transition 
					// make sure the next out relation has to be AND
					if (!isOutTransitionRelationAnAND(outtransition)){
						System.out.println("Incorrect protocol defition 1: An AND has to follow an OR relation");
						System.exit(0);
					}
					result.add(getOutTransitionListOf(outtransition));
				}
			}			
			return result;
		}
		
		// the out relation is not an OR, so it has to be an AND
		if (!isOutTransitionRelationNull(transition) && !isOutTransitionRelationAnAND(transition)){
			System.out.println("Incorrect protocol defition 2: A transition has to be either AND or OR");
			System.exit(0);			
		}
		Vector<Collection> result = new Vector<Collection>();
		result.add(getOutTransitionListOf(transition));
		return result;
    }
    */
}
