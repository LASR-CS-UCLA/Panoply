package panoply.iface;

import java.util.*;

import panoply.sphere.SpherePrefs;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;

import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;


/**
 * The Interface class allows an extension module to provide an interface for 
 * Conductor.  The default interface simply prints a message indicating
 * that conductor is initialized and ready for connections before returning.
 * <p>
 * More sophistocated interfaces can be constructed by subclassing the 
 * Interface class and over-riding the <code>runInterface</code> method.
 *
 * @author Mark Yarvis (yarvis@fmg.cs.ucla.edu)
 * @version $Revision: 1.7 $
 */

public class Interface extends DefaultStatelessAnalyzerObject implements EventListener {

   /**
    * Creates a new interface of the class specified in the properties
    * file and starts it running by calling runInterface.  If no interface
    * is specified, an instance of this class is created by default.  This 
    * method may or may not return, so it must be called as the last function
    * in the Conductor startup sequence.
    * @return No return value.  May not return.
    */
   public static Interface createAndStart() {
      String interfaceName = SpherePrefs.getProperty("InterfaceClass");
      Interface iface = null;
      if (interfaceName == null) {
         iface = new Interface();
      } else {
         try {
            Class interfaceClass = Class.forName(interfaceName);
            iface = (Interface) interfaceClass.newInstance();
            if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(iface, Thread.currentThread(), null);
         } catch (Exception e) {
            System.out.println("Failure loading interface: " + interfaceName);
            e.printStackTrace();
            System.exit(1);
         }
      }
      return iface.runInterface();

   }


   /**
    * Run the interface.  This call may or may not return.  This method
    * should only be called by <code>createAndStart()</code>.  You should
    * override this method in a sub-class to implement a new interface.
    * @return No return value.  May not return.
    */
    protected Interface runInterface() {
    return this;
    }
	
    //public void handleDiscoveryEvent(DiscoveryMessage dm) {
          //placeholder


}
