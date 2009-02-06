package panoply.sphere;


import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.util.Enumeration;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.StringTokenizer;
import java.util.Vector;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.network.IfController;
import panoply.network.PanoplyNetworkInterface;
import panoply.utils.debug.Debug;

public class SphereInterface {
    public boolean isBound = false;
    public InetAddress gateway = null;
    public InetAddress ourip = null;
	protected PanoplyNetworkInterface nif = null;
	private Object nifLock = new Object();
    protected double recvBytes = 0;
    public boolean isWireless = false;
    public String ifname;
	static boolean settingLinkLocal = false;
	static boolean updatingNif = false;
	public SphereInterface(String strnif) {
        try {
			boolean defaultaddressisbad = false;
			
            nif = PanoplyNetworkInterface.getByName(strnif);
			
			//PanoplyNetworkInterface.compare(strnif);
			Enumeration inadds = nif.getInetAddresses();
            while(inadds.hasMoreElements()) {
				//System.out.println(inadds.nextElement());
				if(inadds.nextElement().toString().trim().equals("/169.254.1.1")) {
					defaultaddressisbad = true;				
					}
            }
            if(nif==null || defaultaddressisbad)  {
				//System.out.println("nif is null");
				if(PanoplyNetworkInterface.isUp(strnif)) {
					//System.out.println("interface is up, setting link-local");
					Debug.println("SphereInterface",Debug.DETAIL,"Switching to link-local IP on iface " + strnif);
					setLinkLocal(strnif);
					nif = PanoplyNetworkInterface.getByName(strnif);
					//PanoplyNetworkInterface.compare(strnif);
				} else {
					if(!PanoplyNetworkInterface.upInterface(strnif)) {
	                System.err.println("Panoply System Error: Cannot configure " + strnif);
	                System.exit(0);
					} else {
						//System.out.println("Brought interface up, setting link-local");
						setLinkLocal(strnif);
						nif = PanoplyNetworkInterface.getByName(strnif);
						
					}
				}
            }
        } catch (NullPointerException npe) { 
            npe.printStackTrace();
        } 
		ifname = strnif;
		if(nif != null) {
            Enumeration<InetAddress> netenum = nif.getInetAddresses();
            //if the enum has any elements, there is at least one bound IP
            if(netenum.hasMoreElements()) { isBound = true;

				ourip = netenum.nextElement();
				while(netenum.hasMoreElements() && ourip.toString().lastIndexOf(':')>-1) {
					ourip = netenum.nextElement();
				}
				
				if(Debug.on) Debug.println("SphereInterface",Debug.INFO,ourip + " is bound to " + strnif );
			
            } else { //Assign a link local IP
				setLinkLocal(ifname);
            }
        }

        isWireless = checkWireless();
    }
	
	public void updateNif() {
		if(!updatingNif) {
			updatingNif = true;
		}
		else return;
		
		InetAddress localadd = null;

		synchronized(nifLock) {	
			nif = PanoplyNetworkInterface.getByName(ifname);
				//PanoplyNetworkInterface.compare(ifname);
			if(nif != null) {
		            Enumeration<InetAddress> netenum = nif.getInetAddresses();
					try {
						while(!(localadd instanceof Inet4Address)) {
							localadd = netenum.nextElement();
						}
						ourip = localadd;
					} catch (NoSuchElementException nsee){ 
						setLinkLocal(ifname);
					} 
					isBound = true;
			 }  else if(PanoplyNetworkInterface.isUp(ifname)) {
				 	setLinkLocal(ifname);
					nif = PanoplyNetworkInterface.getByName(ifname);
					//PanoplyNetworkInterface.compare(ifname);
					if(nif!=null) isBound = true;
					else isBound = false;
			 }
			 else 
				 isBound = false;
		}
			updatingNif = false;
	}
	
	public synchronized void setLinkLocal(String ifname) {
		if(!settingLinkLocal) {
			settingLinkLocal = true;
		} else
			return;
		IfController ifcon = IfController.getIfController(ifname);

		/*
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				ifcon,	// createdObject
				this, 		// creatorObject
				null		// no causer
				);
				*/

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectAssociated(
				null,		// protocolID, 
				ifcon,		// sourceObject
				this, 		// destObject
				null		// conditionEvent
				);
		
		try {
			String hwaddr = SpherePrefs.getProperty("NetworkHardwareAddress",null);
			if(hwaddr==null) {
				System.out.println("NetworkHardwareAddress needs to be configured in Panoply.properties");
				System.exit(1);
			}
			hwaddr = hwaddr.toLowerCase();
			int addr = hwaddr.hashCode();
			int tmp;
			int first = ((0xFF) & (addr));
			if(first<0) first = 256+first;
			int second =  ((0xFF) & (addr>>8));
			if(second<0) second = 256+second;  
			int third =   ((0xFF) & (addr>>16));
			if(third<0) third = 256+third;
			int fourth = ((0XFF) & (addr>>24));
			if(fourth<0) fourth = 256+fourth;
			
			
			
			if(third==0 || third==255) //1 in 128  
				third = second;
			if(third==0 || third==255) //1 in 128
				third = first;
			if(third==0 || third==255) { //1 in 128
				third = ((new Random(System.currentTimeMillis()).nextInt())%254)+1; //between 1 and 254 inclusive
				if(Debug.on) Debug.println("SphereInterface", Debug.WARNING,"Would have picked address in illegal range, assigning randomly.");
			}
			String ip = "169.254." +  third + "." +  fourth;
			
			ourip = InetAddress.getByName(ip);
			
			Debug.println("SphereInterface",Debug.DETAIL,"Setting IP to " + ourip);
			ifcon.SetIfParameters(ourip,null,InetAddress.getByName("169.254.255.255"),InetAddress.getByName("255.255.0.0"));
			
			//ifcon.SetIfParameters(ourip,null,null,null);
		} catch (UnknownHostException e) {
			if(Debug.on) Debug.print("SphereInterface",Debug.WARNING,"Can't assign link local address");
		}			
		settingLinkLocal = false;
	}
	
	public boolean isMyAddress(InetAddress addr) {
		updateNif();
		synchronized(nifLock) {
			if(nif != null) {
	            Enumeration netenum = nif.getInetAddresses();
	            //if the enum has any elements, there is at least one bound IP
	            while(netenum.hasMoreElements()) { 
					if(netenum.nextElement().equals(addr)) return true;
	            }
	        } 
		}
		return false;
	}
    public SphereInterface(PanoplyNetworkInterface nif) {
        this.nif = nif;
        if(nif != null) {
            Enumeration netenum = nif.getInetAddresses();
            //if the enum has any elements, there is at least one bound IP
            if(netenum.hasMoreElements()) isBound = true;
            else isBound = false;
        } else isBound = false;
        isWireless = checkWireless();
    }
    
    public void update() {
        updateNif();
		synchronized(nifLock) {
			if(nif != null) {
	            Enumeration netenum = nif.getInetAddresses();
	            //if the enum has any elements, there is at least one bound IP
	            if(netenum.hasMoreElements()) isBound = true;
	            else isBound = false;
	        } else isBound = false;
		}
    }
    
    public PanoplyNetworkInterface getNif() {
        updateNif();
		synchronized(nifLock) {
			return nif;
		}
    }
	
    
    
    public boolean hasRoute() {
        //if(gateway == null)
            getRoute();
        if(gateway == null) {
            return false;
        } else return true;
    }
    
    
    public boolean routeAvailable() {
        if(gateway == null) return false;
        try {
            if(gateway.isReachable(10000)) {
                return true;
            }
        }	catch (SocketException se) {
				
		} catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        } 
        return false;
        }
        
    
    
    public boolean receivingPackets() {
        StringTokenizer tokenizer;
        String dest;
        String gw;
        String ifinfo;
        double rxbytes = 0;
        
        File devfile = new File("/proc/net/dev");
        if(!devfile.canRead()) System.out.println("SphereIf: can't read " + devfile.getPath());
        FileInputStream fis;
        try {
            fis = new FileInputStream(devfile);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
            System.err.println("**ERROR** SphereInterface: Linux specific interface called");
            //umm -- not running Linux?
            return false;
        }
        InputStreamReader isr = new InputStreamReader(fis);
        BufferedReader br = new BufferedReader(isr);
        
        try {
            br.readLine();
            while(br.ready()) {
                
            ifinfo = br.readLine();
			if(nif == null) return false;
			String trimmednif = nif.getDisplayName().trim();
			if(ifinfo == null) {
				System.err.println("Got null line reading from /proc/net/dev");
				return true;
			}
            if(ifinfo.trim().startsWith(trimmednif)) {
                tokenizer = new StringTokenizer(ifinfo," :\t"); //TODO: fix -- colon parsing will break subfields!!
                tokenizer.nextToken(); //interface name
                rxbytes = Double.parseDouble(tokenizer.nextToken()); //rx'ed bytes
				
			
            }
           }
        } catch (IOException ie) { ie.printStackTrace(); }
		finally { try { fis.close(); } catch (IOException ie) {} }
        //if(Debug.on) Debug.println("receivingBytes: old: " + this.recvBytes + " new: " + rxbytes); 
        if(rxbytes > this.recvBytes) {
            this.recvBytes = rxbytes;
            return true;
        } else if (rxbytes < this.recvBytes && (rxbytes != 0)) {
            this.recvBytes = rxbytes;
            return true;
        }
        else {
            //if(Debug.on) Debug.println("SphereInterface: Not receiving any bytes!");
            return false;
        }
    }
    
    
    public boolean isLinked() {
        StringTokenizer tokenizer;
        String dest;
        String gw;
        String ifinfo;
        int linkquality = 100;
        
        File devfile = new File("/proc/net/wireless");
        if(!devfile.canRead()) System.out.println("SphereIf: can't read " + devfile.getPath());
        FileInputStream fis;
        try {
            fis = new FileInputStream(devfile);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
            System.err.println("**ERROR** SphereInterface: Linux specific interface called");
            //umm -- not running Linux?
            return true;
        }
        InputStreamReader isr = new InputStreamReader(fis);
        BufferedReader br = new BufferedReader(isr);
        
        try {
            br.readLine();
            while(br.ready()) {
                
            ifinfo = br.readLine();
			if(nif==null) return false;
			else if(ifinfo.contains(nif.getDisplayName().trim())) {
                tokenizer = new StringTokenizer(ifinfo," .\r\n\t",false);
                tokenizer.nextToken();
                tokenizer.nextToken();
                linkquality = Integer.parseInt(tokenizer.nextToken());
            }
           }
        } catch (IOException ie) { ie.printStackTrace(); }
		finally { try { fis.close(); } catch (IOException ie) {} }
        if(linkquality>0) return true;
        else return false;
        
    }
    
    public boolean checkWireless() {
        StringTokenizer tokenizer;
        String dest;
        String gw;
        String ifinfo;
        int linkquality = 100;
        
        File devfile = new File("/proc/net/wireless");
        if(!devfile.canRead()) System.out.println("SphereIf: can't read " + devfile.getPath());
        FileInputStream fis;
        try {
            fis = new FileInputStream(devfile);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
            System.err.println("**ERROR** SphereInterface: Linux specific interface called");
            //umm -- not running Linux?
            return true;
        }
        InputStreamReader isr = new InputStreamReader(fis);
        BufferedReader br = new BufferedReader(isr);
        
        try {
            br.readLine();
            while(br.ready()) {
                
            ifinfo = br.readLine();
            //if(ifinfo.contains(nif.getDisplayName().trim()))
            if (nif==null){
            	System.out.println("nif=null, please check if the network interface " + ifname + " is up");
            	System.exit(1);
            }
			
			if(ifinfo.trim().startsWith(nif.getDisplayName().trim()))
                return true;
           }
        } catch (IOException ie) { ie.printStackTrace(); }
		finally { try { fis.close(); } catch (IOException ie) {} }
        return false;
    }
    
    //Platform dependent getRoute
    public void getRoute() {
        
        Vector<String> routingtable = new Vector();
        String routinginfo;
        StringTokenizer tokenizer;
        String dest;
        String gw;
        
        File routefile = new File("/proc/net/route");
        if(!routefile.canRead()) System.out.println("SphereIf: can't read " + routefile.getPath());
        FileInputStream fis;
        try {
            fis = new FileInputStream(routefile);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
            System.err.println("**ERROR** SphereInterface: Linux specific interface called");
            //error -- not called under Linux
            return;
        }
        InputStreamReader isr = new InputStreamReader(fis);
        BufferedReader br = new BufferedReader(isr);
		update();
		try {
		    br.readLine();
            while(br.ready()) {
                
            routinginfo = br.readLine();
            update();
			if(nif == null) return;
			if(routinginfo.trim().startsWith(nif.getDisplayName().trim())) {
                tokenizer = new StringTokenizer(routinginfo);
                tokenizer.nextToken();
                dest = tokenizer.nextToken();
                gw = tokenizer.nextToken();
                
                /** IPv4 specific code **/
                /** TODO: test if IPv6 and deal appropriately **/
                
                if(dest.equals("00000000") && !gw.equals("00000000")) { //we have a default route
                        byte[] bytes = new byte[4];
                        //convert network order address to byte array
                        //
                        for(int i = 0; i<4; i++) {

                            bytes[3-i] = (byte) Integer.parseInt(gw.substring(i*2,i*2+2),16);
                        }
                        gateway = InetAddress.getByAddress(bytes);
                        //if(Debug.on) Debug.println("SphereInterface: Interface " + nif.getDisplayName() + " has a default gateway of " + gateway.getHostAddress());
                        return;
                }
            }
        }
        } catch (IOException ie) { ie.printStackTrace();}
		finally { try { fis.close(); } catch (IOException ie) {} }
		gateway = null;
    }
 
/*
 	public boolean isInMyNet(InetAddress addr) {
		IfController ifc = new IfController(ifname);
		String addrstr = addr.getHostAddress();
		String bcaddrstr = ifc.getBroadcastAddress().getHostAddress();
		String nwipstr = ifc.getNetwork().getHostAddress();
		if(addrstr.compareTo(nwipstr)>=0 && addrstr.compareTo(bcaddrstr)<=0)
			return true;
		return false;
		
	}*/
	
	
	/*
	 * Check if the contacts are in our local subnet. If so, stick them in result.
	 * Return true if we have multiple local contacts, otherwise return false.
	 */
	public boolean hasMultipleBcastContacts(Vector<SphereHandle> contacts, Vector result) {
		int count = 0;
		IfController ifc = IfController.getIfController(ifname);

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				ifc,		// createdObject
				this, 		// creatorObject
				null		// no causer
				);
		
		for(SphereHandle contact : contacts) {
			if(ifc.addressInNetwork(contact.getExternal().getGateway())) {
				result.add(contact);
				count++;
			}
			
		}
		if(count>=2) 
			return true;
		return false;
	}

	public boolean isInSubnet(InetAddress addr) {
		IfController ifc = IfController.getIfController(ifname);
		
		/*
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				ifc,		// createdObject
				this, 		// creatorObject
				null		// no causer
				);
		*/
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectAssociated(
				null,		// protocolID, 
				ifc,		// sourceObject
				this, 		// destObject
				null		// conditionEvent
				);
		
		if(ifc.addressInNetwork(addr))
			return true;
		return false;
	}

}
