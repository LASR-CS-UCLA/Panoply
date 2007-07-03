package panoply.security.llse.util;
import java.lang.*;
import java.io.*;
import java.util.*;

/**
 * USBAdapter.java
 * 
 * <p>
 * USBAdapter does the following:
 * <ul>
 * <li> polls for new or missing devices (generateEvent)
 * <li> on correct event, tries to mount or umount drive
 * <li> masks OS differences (mount points, interaction counting) from caller
 * </ul>
 * <p>
 * @author Glenn Glazer
 */
public class USBAdapter extends Thread {
    
    private USBEvent ue;
    private String prefix;
    private String basename;
    private String os;
    private String mntPoint;
    //generics new in JDK 1.5, ensures only objects of type <foo> added to vector
    private Vector <String> devices = new Vector <String> ();
    private File devBasename;
    
    /**
     * Constructs a new USBAdapter
     * @param ue Communication event for this adapter
     */
    public USBAdapter(USBEvent ue){
        super();
        
        //do some system specific testing here, so that code afterwards is os-agnostic
        //NOTE: linux machines require creating /mnt/flash* mount points, chmod 755 and changing /etc/fstab.  See notes.
        this.ue = ue;
        os = System.getProperty("os.name");
        if(os.equalsIgnoreCase("sunos")){
            prefix = new String("rmdisk");
            basename = new String("/rmdisk/");
            devBasename = new File (basename);
         } else if(os.equalsIgnoreCase("linux")){
            /*prefix = new String("flash");
            basename = new String("/mnt/");*/
			 prefix = new String("usbdisk");
			 basename = new String("/media/");
            devBasename = new File (basename);
        } else {
            //implicit null basename/prefix, tested for in daemon
            System.out.println("Only Solaris and Linux supported as of now."+os);
        }
    }
    
    /**
     * Gets current OS
     * @return the current OS type: sunos or linux.
     */
    public String getOS() {
        return this.os;
    }
    
    /**
     * Gets the iterated mount directory for removable devices
     * @return Either "rmdisk" for Solaris or "flash" for linux
     */
    public String getPrefix (){
        return this.prefix;
    }
    
    /**
     * Gets the top of the removable mount hierarchy
     * @return Either "/rmdisk" for Solaris or "/mnt" for Linux
     */
    public String getBasename (){
        return this.basename;
    }
       
    /**
     * Returns the path to the mount point.  
     * For linux, as an arg to mount and for solaris, as an arg to volrmmount.
     * @param dev getBasename()
     * @param os getOS()
     * @return Iterated instance just added.
     * For example "/rmdisk/rmdisk2" for Solaris 
     * or "/dev/sdb1 /mnt/flash1"
     */
    public String mountMap(String dev, String os) {
        Runtime mntProc = Runtime.getRuntime();  
        if (os.toLowerCase().equals("linux")) {
            char iteration = dev.charAt(dev.length() - 1);
            String iterStr = null;
            if (iteration == 'h') {
                iterStr="/dev/sda1 /mnt/flash";
            } else {
                //convert unicode 1 (1) (the /mnt/flash?) to ascii b (11) (the /dev/sd?1), 2 to c, etc.
                //e.g., convert /mnt/flash1 to /dev/sdb1
                int iterInt = Character.getNumericValue(iteration)+10;
                iterStr = new String ("/dev/sd"+String.valueOf(iterInt)+"1 "+dev);
            }
                //do the mount
                try {
                    mntProc.exec("sudo mount "+iterStr);
                } catch (SecurityException se) {
                    System.err.println("mount failed, system or sudo misconfigured: "+"sudo mount "+iterStr);
                    System.err.println(se.getMessage());
                    se.printStackTrace();
                    return null;
                } catch (IOException ioe) {
                    System.err.println("mount I/O failed - check disk still connected: "+"sudo mount "+iterStr);
                    System.err.println(ioe.getMessage());
                    ioe.printStackTrace();
                    return null;
                } catch (Exception e) {
                    System.err.println("Malformed command while trying to mount: "+"sudo mount "+iterStr);
                    System.err.println(e.getMessage());
                    e.printStackTrace();
                    return null;
                }
                return basename+dev;
        }
        if (os.toLowerCase().equals("sunos")) {
            char iteration = dev.charAt(dev.length() - 1);
            //mount done by scripts
            return "/rmdisk/rmdisk"+iteration;
        } else return null;
    }
        
    /**
     * Unmounts the drive specified by the event object.
     * @param ue The drive to be unmounted.
     */
    public void umount(USBEvent ue) {
        Runtime umntProc = Runtime.getRuntime();
        if(this.os.toLowerCase() == "sunos") {
            try {
                umntProc.exec("volrmmount -e "+ue.getMntPoint());
            } catch (SecurityException se) {
                System.err.println("volrmmount failed, system permissions misconfigured: "+"volrmmount -e rmmount"+ue.getMntPoint());
                System.err.println(se.getMessage());
                se.printStackTrace();
            } catch (IOException ioe) {
                System.err.println("volrmmount I/O failed - check disk still connected: "+"volrmmount -e rmmount"+ue.getMntPoint());
                System.err.println(ioe.getMessage());
                ioe.printStackTrace();
            } catch (Exception e) {
                System.err.println("Malformed command while trying to mount: "+"volrmmount -e rmmount"+ue.getMntPoint());
                System.err.println(e.getMessage());
                e.printStackTrace();
            }
        } else if (this.os == "linux") {
            String umount = new String(ue.getMntPoint().substring(ue.getMntPoint().indexOf("/mnt")));
            try {
                umntProc.exec("sudo umount "+umount);
            } catch (SecurityException se) {
                System.err.println("umount failed, system or sudo misconfigured: "+"sudo umount"+ue.getMntPoint());
                System.err.println(se.getMessage());
                se.printStackTrace();
            } catch (IOException ioe) {
                System.err.println("umount I/O failed - check disk still connected: "+"sudo umount"+ue.getMntPoint());
                System.err.println(ioe.getMessage());
                ioe.printStackTrace();
            } catch (Exception e) {
                System.err.println("Malformed command while trying to umount: "+"sudo umount"+ue.getMntPoint());
                System.err.println(e.getMessage());
                e.printStackTrace();
            }
        }
    }
    
    //USBEvent generateEvent() {
    /**
     * Main function loop.  Detects inserts and removals and tracks USB slots.
     */
    private void generateEvent() {        
        //get list of all currently plugged in devices, os independent
        String[] dirList = devBasename.list( );
        
        //presumes that only one USB device is being added at a time, thread poll << human speed 
        //vice versa for device removed
        //'contains' is simple way of testing for the enumerated devices, /rmdisk/rmdisk* or /mnt/flash*
        //though it is really testing for /rmdisk/*rmdisk* or /mnt/*flash*
        Vector <String> newList = new Vector <String>();
        for(int i=0; i<dirList.length; i++) {
            if (dirList[i].contains(prefix)) {
                //newList.add(new String(basename+dirList[i]));
                newList.add(dirList[i]);
            }
        }      
        Enumeration nL = newList.elements();
        Enumeration nD = devices.elements();
              
        //in dirList and not in devices implies device added
        //note that the setter methods are synchronized and notify
        //hence no return values.       
        while(nL.hasMoreElements()) {
            String test = nL.nextElement().toString();
            if (! devices.contains(test)) {
                System.out.println(System.currentTimeMillis()+": adding device "+test);
                devices.add(test);
				System.out.println(System.currentTimeMillis()+": added device to devices Vector "+test);
				ue.setName(test);
				System.out.println(System.currentTimeMillis()+": finished setName "+test);
                ue.setMntPoint(this.mountMap(test,os));
				System.out.println(System.currentTimeMillis()+": set Mnt point "+test);
                ue.setState(1);
                System.out.println(System.currentTimeMillis()+": added device "+test);
            }           
        }

        //in devices and not in dirList implies that the device was removed
        while(nD.hasMoreElements()) {
            String test = nD.nextElement().toString();
            //isEmpty takes care of the base case where the last directory is unmounted.
            if (newList.isEmpty()){
                System.out.println(System.currentTimeMillis()+": removing last device "+test);
                devices.remove(test);
                ue.reset();     
            }
            else if (! newList.contains(test)) {
                System.out.println(System.currentTimeMillis()+": removing device "+test);
                devices.remove(test);
                ue.reset();
            }
        }
    }  
    
    /**
     * Thread run method
     */
    public void run(){
        while (true) {
            generateEvent();            
        }
    } 
}
