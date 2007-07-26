package analyzer.protocoldef;

import java.util.*;
import javax.jmi.model.ModelPackage;
import javax.jmi.model.MofClass;
import javax.jmi.reflect.InvalidObjectException;
import javax.jmi.reflect.RefClass;
import javax.jmi.reflect.RefObject;
import javax.jmi.reflect.RefPackage;

import org.omg.uml.behavioralelements.statemachines.*;
import org.omg.uml.modelmanagement.Model;

public class OMGMetaType {
	public static Class StateMachine = StateMachine.class;
    
    /*
     * ModelManagementHelperMDRImpl
     * @see org.argouml.model.ModelManagementHelper#getAllModelElementsOfKind(java.lang.Object, java.lang.Object)
     */
    public static Collection getAllModelElementsOfKind(ModelPackage mofmodelpkg,
    		RefPackage umlpkg,
    		Model nsa, Class type) {
        if (nsa == null || type == null) {
            return Collections.EMPTY_LIST;
        }

        /*
         * Because we get the metatype class stripped of its reflective
         * proxies, we need to jump through a hoop or two to find it
         * in the metamodel, then work from there to get its proxy.
         */
        String name = type.getName();
        name = name.substring(name.lastIndexOf(".") + 1);
        if (name.startsWith("Uml")) name = name.substring(3);

        Collection allOfType = Collections.EMPTY_LIST;
        // Get all (UML) metaclasses and search for the requested one
        Collection metaTypes = mofmodelpkg.getMofClass()
                .refAllOfClass();
        for (Iterator it = metaTypes.iterator(); it.hasNext();) {
            MofClass elem = (MofClass) it.next();
            // TODO: Generalize - assumes UML type names are unique
            // without the qualifying package names - true for UML 1.4
            if (name.equals(elem.getName())) {
                List names = elem.getQualifiedName();
                // TODO: Generalize to handle more than one level of package
                // OK for UML 1.4 because of clustering
                RefPackage pkg = umlpkg.refPackage(
                        (String) names.get(0));
                // Get the metatype proxy and use it to find all instances
                RefClass classProxy = pkg.refClass((String) names.get(1));
                allOfType = classProxy.refAllOfType();
                break;
            }
        }

        // Remove any elements not in requested namespace
        Collection returnElements = new ArrayList();
        for (Iterator i = allOfType.iterator(); i.hasNext();) {
            Object me = i.next();
            // TODO: Optimize for root model case? - tfm
            if (contained(nsa, me)) {
                returnElements.add(me);
            } 
        }
        return returnElements;
    }

    /*
     * ModelManagementHelperMDRImpl
     * Check whether model element is contained in given namespace/container.
     * TODO: Investigate a faster way to do this
     */
    static private boolean contained(Object container, Object candidate) {
        Object current = candidate;
        while (current != null) {
            if (container.equals(current))
                return true;
            current = getModelElementContainer(current);
        }
        return false;
    }

    /**
     * FacadeMDRImpl
     * @see org.argouml.model.Facade#getModelElementContainer(java.lang.Object)
     */
    static public Object getModelElementContainer(Object handle) {
        try {
            if (handle instanceof RefObject) {
                return ((RefObject) handle).refImmediateComposite();
            }
        } catch (InvalidObjectException e) {
            return null;
        }
        return null;
    }
}
