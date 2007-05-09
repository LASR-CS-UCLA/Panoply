package panoply.utils;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

import panoply.sphere.SphereApp;
import panoply.utils.debug.Debug;

public class ApplicationLoader {	
    public static SphereApp launchApplication(String appName) {
        return launchApplication(appName,new Object[0]);
    }
	public static SphereApp launchApplication(String appName, Object args[]) {
		String strarr[] = new String[1];
		SphereApp sa = null;
		if(Debug.on)Debug.println("ApplicationLoader",Debug.WARNING,"trying to launch " + appName);
		try {
			Class[] params = new Class[1];
			params[0] = strarr.getClass();
			Object fargs[] = new Object[1];
			String foo[] = new String[1];
			foo[0] = ""; // create empty args
			fargs[0] = foo; // empty string array
			Class appclass = Class.forName(appName);
			int lims[] = SphereApp.limits.get(appName);
			
            
			if(lims==null || lims[1] < lims[0]) {
			    Class argClasses[] = new Class[args.length];
                for(int i  = 0 ; i<args.length;i++)
                    argClasses[i] = args[i].getClass();
                try {
                sa = (SphereApp) appclass.getConstructor(argClasses).newInstance(args);
                } catch (NoSuchMethodException nsme) {
                    if(Debug.on) Debug.println("ApplicationLoader",Debug.ERROR,"Cannot find constructor specified with classes: ");
                    for(int i  = 0 ; i<args.length;i++) 
                        if(Debug.on) Debug.println("ApplicationLoader",Debug.ERROR,argClasses[i].toString());
                } catch (InvocationTargetException ite) {
                    if(Debug.on) Debug.println("ApplicationLoader",Debug.ERROR,"Invocation target exception launching constructor");
                }
            }
			else
				if(Debug.on) Debug.println("ApplicationLoader",Debug.WARNING,"Not launching application as app limit would be exceeded");
			//SphereApp.
			
			//Constructor appconstructor = appclass.getConstructor;params);
			 //appconstructor.newInstance(null);
			return sa;
		/*} catch (NoSuchMethodException nsme) {
			nsme.printStackTrace();
		} catch (InvocationTargetException ite) {
			ite.printStackTrace();
			*/
		} catch (ClassNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (InstantiationException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IllegalAccessException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return null;
	}
}
