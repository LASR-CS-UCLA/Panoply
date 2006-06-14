package panoply.sphere;

import java.util.*;
import java.lang.reflect.Constructor;
import java.net.*;

import panoply.event.*;
import panoply.iface.Interface;
import panoply.network.*;
import panoply.utils.*;
import panoply.utils.debug.*;

public class SpherePrefs implements Runnable {

	/** The default name for the properties file. */
	private static final String DEFAULT_PROPERTIES_FILE = "Panoply.properties";

	/** The list of properties read from the properties file */
	private static Properties props;

	private static String hostname;

	private Interface clientinterface;

	public Network nc;

	protected static Sphere mainsphere;

	protected static SphereApp sphereapp;

	protected static SpherePrefs instance;

	public boolean usesJessie = false;
	
	public String storedPassword = null;
	
	public boolean hasStoredPassword = false;
	
	public boolean noPassword = false;
	
	Vector cmds = new Vector();

	Vector cmdrcvrs = new Vector();

	public SpherePrefs(String[] args) {
		try {
			localSetup(args);
		} catch (Throwable e) {
			e.printStackTrace();
			System.exit(1);
		}
		instance = this;
	}

	/**
	 * Returns the boolean value of a property from the Panoply property file.
	 * 
	 * @param name
	 *            The name of the property to test.
	 * @param defaultValue
	 *            The default value to return if the property is not defined.
	 * @return If the property is defined, returns <code>true</code> iff the
	 *         property value is "true", "1", or "yes" (case insensitive). If
	 *         the property is not defined, returns the value passed as
	 *         defaultValue.
	 */
	public static boolean getBooleanProperty(String name, boolean defaultValue) {
		if (props == null) {
			return defaultValue;
		}

		String value = props.getProperty(name);
		if (value == null) {
			return defaultValue;
		} else {
			return (value.equalsIgnoreCase("true") || value.equals("1") || value
					.equalsIgnoreCase("yes"));
		}
	}

	/**
	 * Returns the integer value of a property from the Panoply property file.
	 * 
	 * @param name
	 *            The name of the property to fetch.
	 * @param defaultValue
	 *            The default value to return if the property is not defined.
	 * @return If the property is defined, its integer value is returned. If
	 *         the property is not defined, the value passed /* as defaultValue
	 *         is returned.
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
	 * Returns the double value of a property from the Panoply property file.
	 * 
	 * @param name
	 *            The name of the property to fetch.
	 * @param defaultValue
	 *            The default value to return if the property is not defined.
	 * @return If the property is defined, its double value is returned. If
	 *         the property is not defined, the value passed /* as defaultValue
	 *         is returned.
	 */
	public static double getDoubleProperty(String name, double defaultValue) {
		if (props == null) {
			return defaultValue;
		}

		String value = props.getProperty(name);
		if (value == null) {
			return defaultValue;
		} else {
			return Double.parseDouble(value);
		}
	}

	/**
	 * Obtain the requested property which represents a filename. If the result
	 * contains ${HOSTNAME}, this substring is replaced with the hostname of the
	 * local host prior to returning the result.
	 * 
	 * @param name
	 *            The name of the desired property
	 * @param defaultValue
	 *            The default value to use if the property was not specified.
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
	 * Returns the string value of a property from the Panoply property file.
	 * 
	 * @param name
	 *            The name of the property to fetch.
	 * @return If the property is defined, it's value is returned. If the
	 *         property is not defined, null is returned.
	 */
	public static String getProperty(String name) {
		if (props == null) {
			return null;
		}
		return props.getProperty(name);
	}

	/**
	 * Returns the string value of a property from the Panoply property file.
	 * 
	 * @param name
	 *            The name of the property to fetch.
	 * @param defaultValue
	 *            The default value to return if the property is not defined.
	 * @return If the property is defined, it's value is returned. If the
	 *         property is not defined, the value passed as defaultValue is
	 *         returned.
	 */
	public static String getProperty(String name, String defaultValue) {
		if (props == null) {
			return null;
		}
		return props.getProperty(name, defaultValue);
	}

	public static void setProperty(String name, String value) {
		props.setProperty(name, value);
		PropsWriter.writeProps(props, DEFAULT_PROPERTIES_FILE);
	}

	/**
	 * Reads the properties file into the <code>props</code> variable. If the
	 * file is not found or is inaccessible, no properties are loaded and no
	 * warning occurs.
	 * 
	 * @param filename
	 *            The name of the file to read the properties from.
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
	 * Update the value of a property using the given string. The string should
	 * either be the name of a property or in the form "propname=value". If only
	 * the name of a property is given (ie, no equals sign), then the value is
	 * set to "true".
	 * 
	 * @param propString
	 *            A string containing a property name or both a property name
	 *            and value.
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
	 * Determine the name of the file containing the application properties. If
	 * a filename is specified as an option on the command line, it will be
	 * returned, otherwise, the default file name will be returned.
	 * 
	 * @param args
	 *            The arguments passed to the application at startup.
	 * @return The name of the file containing the application properties
	 */
	private String getPropsFilename(String[] args) {
		String propsFilename = DEFAULT_PROPERTIES_FILE;

		for (int i = 0; i < args.length; i++) {
			if (args[i].startsWith("-P")) {
				propsFilename = args[i].substring(2, args[i].length());
			}
		}

		return propsFilename;
	}

	/**
	 * Given the command line arguments, initialize the global data structures,
	 * and start the required daemon threads. In particular, the properites file
	 * is read, the verbosity and measurement levels are set, and threads are
	 * started to handle interception and planning services.
	 * 
	 * @param args
	 *            The command line arguments given to Panoply.
	 * @return No return value.
	 */
public void localSetup(String[] args) {
      int debugLevel = 0;
      boolean measure = false;
      
      readPropertiesFile(getPropsFilename(args));
	  debugLevel = (SpherePrefs.getIntProperty("DebugLevel",0));
	  
         if (Debug.on) {
            Debug.setLevel(debugLevel);
            Debug.println("Verbosity level: " + debugLevel);
         } else {
            System.out.println("Debugging not enabled, verbosity not set!");
         }
      
	  String moduleDebugLevels = SpherePrefs.getProperty("ModuleDebugLevels");
	  if(moduleDebugLevels !=null) {
		  panoply.utils.StringTokenizer st = new panoply.utils.StringTokenizer(moduleDebugLevels, ",");
			while (st.hasMoreTokens()) {
				String module = st.nextToken();
				int value = Integer.parseInt(st.nextToken());
				Debug.setLevel(module,value);
			}
	  }

	  usesJessie = getBooleanProperty("UsesJessie",false);
	  noPassword = SpherePrefs.getBooleanProperty("NoPassword",false);
	  storedPassword = SpherePrefs.getProperty("Password");
	  hasStoredPassword = (storedPassword == null ? false : true);
	  
}
	public static SpherePrefs getInstance() {
		if (SpherePrefs.instance == null) {
			SpherePrefs.instance = new SpherePrefs(new String[] {});
			if(Debug.on) Debug.println("SpherePrefs",Debug.WARNING,"Sphere preferences instance was null, returning new SpherePrefs");
		}
		return SpherePrefs.instance;
	}

	/*
	 * getEventReceiver
	 * 
	 * Returns the "main" event receiver inside the current JVM.
	 * 
	 * This should only be used for the CLI to determine if the entity it 
	 * is attached to is a sphere, or only an application running in it's own
	 * JVM. This method cannot distinguish between multiple SphereApps running 
	 * inside the same JVM, so do not use it for anything else. 
	 * 
	 */
	
	public static EventReceiver getEventReceiver() {
		if (mainsphere != null) {
			return mainsphere;
		} else {
			return sphereapp;
		}
	}

	public void registerAppInterface(String[] cmd, SphereApp er) {
		synchronized(cmds) {
			for (int i = 0; i < cmd.length; i++) {
				cmds.add(cmd[i].trim());
				cmdrcvrs.add(er);
			}
		}
	}

	public SphereApp findApp(String cmd) {
		
		// for(int j = 0; j<cmds.size(); j++)
		// System.out.println(cmds.elementAt(j));
		int i = cmds.indexOf(cmd.trim());
		if (i >= 0)
			return (SphereApp) cmdrcvrs.elementAt(i);
		else
			return null;
	}

	public Vector getCmds() {
		return cmds;
	}
	public void run() {
	}

	public static Sphere getMainSphere() {
		return mainsphere;
	}

	public static void setMainSphere(Sphere mainsphere) {
		SpherePrefs.mainsphere = mainsphere;
	}

	public static SphereApp getSphereApp() {
		return SpherePrefs.sphereapp;
	}
	

	public static void setSphereApp(SphereApp sphereapp) {
		SpherePrefs.sphereapp = sphereapp;
	};
}
