package panoply.utils;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

import panoply.sphere.SphereApp;
import panoply.utils.debug.Debug;

public class ApplicationLoader {	
	public static SphereApp launchApplication(String appName) {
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
			System.out.println(appName+ ":" + lims);
			if(lims==null || lims[1] < lims[0])
				sa = (SphereApp) appclass.newInstance();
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
