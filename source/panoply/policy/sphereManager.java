/* For now, a dummy SphereManager class is implemented here that
 * contains a 'main' function in order to run and test the code pre-integration.
 * 
 * @author vrama
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */

package panoply.policy;

import java.io.*;
import java.lang.*;
import java.net.*;
import java.util.*;

public class sphereManager
{
	static PolicyManager_old pm;
	//static DatagramSocket sphereManager;
	//static ServerSocket sphereManager;
	//Socket sphereConnection;
	static InetAddress localAddr;
	
	public static NegotiationMessage negRecv()
	throws IOException
	{
		/*byte buf[]=new byte[100];
		DatagramPacket dp=new DatagramPacket(buf,buf.length);
		sphereManager.receive(dp);
		String mesg = new String(dp.getData());
		return mesg;*/
		return null;
	}

	public static void negSend(String mesg, int port)
	throws IOException
	{
		/*byte buf[]=new byte[100];
		buf = mesg.getBytes();
		sphereManager.send(new DatagramPacket(buf,mesg.length(),localAddr,port));*/
	}

	public static void main(String args[])
	throws Exception
	{
		/*String spol;
		String rpol = "";
		NegotiationMessage rmesg;
		NegotiationMessage smesg;*/
		localAddr = InetAddress.getLocalHost();
	
		pm = new PolicyManager_old();
		pm.start(args[0], Integer.parseInt(args[1]));
		//pm.prepareForNegotiation();
	}
}