package panoply.utils;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import panoply.sphere.SphereApp;

public class ApplicationLoader {	
	public static void launchApplication(String appName) {
		String strarr[] = new String[1];
		try {
			Class[] params = new Class[1];
			params[0] = strarr.getClass();
			Object fargs[] = new Object[1];
			String foo[] = new String[1];
			foo[0] = ""; // create empty args
			fargs[0] = foo; // empty string array
			Class appclass = Class.forName(appName);
			Constructor appconstructor = appclass
					.getConstructor(params);
			SphereApp sa = (SphereApp) appconstructor
					.newInstance(fargs);
	
		} catch (NoSuchMethodException nsme) {
			nsme.printStackTrace();
		} catch (InvocationTargetException ite) {
			ite.printStackTrace();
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
	
	}
}
