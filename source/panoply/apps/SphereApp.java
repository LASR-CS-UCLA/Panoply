package panoply.client;

import java.util.*;
import java.net.*;

import panoply.iface.*;
//import panoply.qed.exam.*;
import panoply.policy.*;
import panoply.discovery.DiscoveryClient;
import panoply.discovery.DiscoveryMessage;
import panoply.sphere.*;
import panoply.network.*;
import panoply.util.*;

/**
 * Filler class until the QED Client is actually completed.
 */

public class PanoplyClient implements EventListener {

   /** The default name for the properties file. */
    private static final String DEFAULT_PROPERTIES_FILE = 
	"Panoply.properties";

   /** The list of properties read from the properties file */
    private static Properties props;
	private static String hostname;

    private Interface clientinterface;
    
    public static DiscoveryClient dc; 
    public static PanoplyClient qc;
    public Policy policy; 
	
    //Times for measurement
    public static String startTime;
    public static String dhcpTime;
    public static String ipsecTime;
    public static String nmapTime;

    public static Sphere sphere;

    public NetworkConfig nc;

  /**
   * This _MUST_ be implemented by whatever wants to receive the
   * events from the EDTargetProcessor
   *
   * @param m is the message we receive with the event
   */
    /*
  public void handleEDEvent(EDMessage m)
  {
    try {
      String modInfo = m.get();
      //      System.out.println(modInfo);

      // -- call off into other methods to query user
      //      Thread.sleep(2000);

      //      System.out.println("Accepting module");
      System.out.println(EDMessage.ACCEPTMODULE);
      m.set(EDMessage.ACCEPTMODULE);
    }
    catch (Exception e) {
      e.printStackTrace();
    }
    } */


  public static void main(String argv[]) throws Exception
  {
    PanoplyClient qedc = new PanoplyClient();
    PanoplyClient.qc = qedc;
    qedc.go(argv);
    
  }


 /**
    * Returns the boolean value of a property from the Conductor property
    * file.
    * @param name The name of the property to test.
    * @param defaultValue The default value to return if the property is 
    *                     not defined.
    * @return If the property is defined, returns <code>true</code> iff the 
    *         property value is "true", "1", or "yes" (case insensitive).
    *         If the property is not defined, returns the value passed
    *         as defaultValue.
    */
   public static boolean getBooleanProperty(String name, 
                                            boolean defaultValue) {
      if (props == null) {
         return defaultValue;
      }

      String value = props.getProperty(name);
      if (value == null) {
         return defaultValue;
      } else {
         return (value.equalsIgnoreCase("true") || 
                 value.equals("1") || 
                 value.equalsIgnoreCase("yes"));
      }
   }

   /**
    * Returns the integer value of a property from the Conductor property
    * file.
    * @param name The name of the property to fetch.
    * @param defaultValue The default value to return if the property is 
    *                     not defined.
    * @return If the property is defined, it's integer value is returned.
    *         If the property is not defined, the value passed
/*         as defaultValue is returned.
    */
   public static int getIntProperty(String name, int defaultValue) {
      if (props == null) {
         return defaultValue;
      }

      String value = props.getProperty(name);
      if (value == null) {
         return defaultValue;
      } else {
         return Integer.parseInt(value);
      }
   }

   /**
    * Obtain the requested property which represents a filename.  If the
    * result contains ${HOSTNAME}, this substring is replaced with the
    * hostname of the local host prior to returning the result.
    * @param name The name of the desired property
    * @param defaultValue The default value to use if the property was not 
    *                     specified.
    * @return The value of the requested property, or the default value.
    */
   public static String getFilenameProperty(String name, String defaultValue) {
      if (hostname == null) {
         try {
            hostname = InetAddress.getLocalHost().getHostName();
         } catch (UnknownHostException e) {
            throw new RuntimeException("Unexpected error: " + e);
         }
      }

      return StringOps.replace(getProperty(name, defaultValue), 
                               "${HOSTNAME}", hostname);
   }

   /**
    * Returns the string value of a property from the Conductor property
    * file.
    * @param name The name of the property to fetch.
    * @return If the property is defined, it's value is returned.  If the
    *         property is not defined, null is returned.
    */
   public static String getProperty(String name) {
      if (props == null) {
         return null;
      }
      return props.getProperty(name);
   }

   /**
    * Returns the string value of a property from the Conductor property
    * file.
    * @param name The name of the property to fetch.
    * @param defaultValue The default value to return if the property is 
    *                     not defined.
    * @return If the property is defined, it's value is returned.
    *         If the property is not defined, the value passed
    *         as defaultValue is returned.
    */
   public static String getProperty(String name, String defaultValue) {
      if (props == null) {
         return null;
      }
      return props.getProperty(name, defaultValue);
   }

/**
    * Reads the properties file into the <code>props</code> variable.
    * If the file is not found or is inaccessible, no properties are loaded
    * and no warning occurs.
    * @param filename The name of the file to read the properties from.
    * @return No return value.
    */
   private static void readPropertiesFile(String filename) {
      /* if the user specified a null filename, don't read any properties */
      if (filename.length() == 0) {
         props = new Properties();
         return;
      }

      /* read the properties file */
      props = PropsLoader.readProps(filename, true);
      if (props == null) {
         props = new Properties();
         // Verbosity is not set yet, so just go ahead and warn the user
         System.err.println("Warning: error reading properties file");
      }
   }

   /**
    * Update the value of a property using the given string.  The string
    * should either be the name of a property or in the form "propname=value".
    * If only the name of a property is given (ie, no equals sign), then
    * the value is set to "true".
    * @param propString A string containing a property name or both a 
    *                   property name and value.
    */
   private static void updateProperty(String propString) {
      int index = propString.indexOf('=');

      if (index == -1) {
         props.put(propString, "true");
      } else {
         String property = propString.substring(0, index);
         String value = propString.substring(index + 1, propString.length());
         props.put(property, value);
      }
   }
/**
    * Determine the name of the file containing the application properties.
    * If a filename is specified as an option on the command line, it will be
    * returned, otherwise, the default file name will be returned.
    * @param args The arguments passed to the application at startup.
    * @return The name of the file containing the application properties
    */
   private String getPropsFilename(String[] args) {
      String propsFilename = DEFAULT_PROPERTIES_FILE;

      for (int i=0; i < args.length; i++) {
         if (args[i].startsWith("-P")) {
            propsFilename = args[i].substring(2,args[i].length());
         }
      }

      return propsFilename;
   }
 /**
    * Given the command line arguments, initialize the global data 
    * structures, and start the required daemon threads.  In particular,
    * the properites file is read, the verbosity and measurement levels
    * are set, and threads are started to handle interception and planning
    * services.
    * @param args The command line arguments given to Conductor.
    * @return No return value.
    */
   private void initialize(String[] args) {
      int debugLevel = 0;
      boolean measure = false;
      boolean isEdgeNode = false;

      readPropertiesFile(getPropsFilename(args));
      
      /* look for options */
      //for (int i = 0; i < args.length ; i++) {
	  
      //}
      
      if (debugLevel > 0) {
         if (Debug.on) {
            Debug.setLevel(debugLevel);
            Debug.println("Verbosity level: " + debugLevel);
         } else {
            System.out.println("Debugging not enabled, verbosity not set!");
         }
      }

      
      //System.out.println("Starting EDTarget");
      //PanoplyClient qedc = new PanoplyClient();
      // argv is the platform string. see exam.conf ...
      //EDTarget ed = new EDTarget(getProperty("Distribution"));
      //ed.addListener(qedc);
      //Thread edthread = new Thread(ed);
      
      //edthread.start();
      sphere = new Sphere(getProperty("SphereName"),getProperty("NetworkDevice"));
      Thread spherethread = new Thread(sphere);
      spherethread.start();

      nc = new NetworkConfig();
      dc =  new DiscoveryClient(sphere);
      //dc.setSphereTimeout(600000);
      
      
   }

   /**
    * Start QED interface running.  Calls <code>initialize()</code> to get
    * everything ready and then calls the Interface code to handle any
    * command-line or graphics interface that might have been requested.
    * @param args The command line arguments given to Conductor.
    * @return No return value.
    * @see FMG.Conductor.iface.Interface#createAndStart
    */
   void go(String[] args) {
      try {
         initialize(args);
      } catch (Throwable e) {
         e.printStackTrace();
         System.exit(1);
      }

      if (Debug.on) {
	  Debug.println("Ready for incoming connections");
      }
      
      
      policy = Policy.createAndStart(); 
      Interface.createAndStart();

      // now just chill and wait for an event
   }


}
