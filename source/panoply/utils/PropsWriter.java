package panoply.utils;

import panoply.utils.debug.*;
import java.util.*;
import java.io.*;

/**
 * This class simplifies the writing of properties files.  
 * 
 * @author Kevin Eustice (kfe@cs.ucla.edu)
 * @version $Revision: 1.1 $
 */


public class PropsWriter {
    public static boolean writeProps(Properties props, String name) {
        return writeProps(props, new File(name));
    }
    
   public static boolean writeProps(Properties props, File propsFile) {
           try {
            props.store(new FileOutputStream(propsFile,false),null);
        } catch (FileNotFoundException e) {
            return false;
        }
          catch (IOException e) {
              return false;
        }
        return true;
   }
}
