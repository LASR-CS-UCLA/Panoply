/* This file contains the main policy manager class. It implements the
 * front end, interfaces with the Sphere Manager, manages events and runs
 * the basic negotiation protocol state machine. It manages multiple
 * threads, each presumably mapping to a SphereHandle that identifies
 * a unique negotiating partner.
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
import jpl.*;
import jpl.fli.Prolog;

import panoply.network.*;
import panoply.sphere.*;
import panoply.utils.debug.Debug;
import panoply.apps.*;
import panoply.event.*;

public class PolicyManager_old
{
	static final int MAX_QUEUE_LENGTH = 100;	// Number of entities we can simultaneously negotiate with
	static DatagramSocket intEventIface;		// Placeholder for some kind of event listener channel
	//static BufferedReader nmesg;
	static Negotiation_old connections[];			// Threads handling negotiation with each entity
	static int qlen = 0;
	//static AppSphereHandle localsphere;

	public void subscribeForEvents()
	{
	}

	public void listenForEvents()
	{
	}

	/* This is a placeholder for the local sphere wanting
	 * to query the policy manager about anything related
	 *  to policy. Exact arguments, return type TBD later.
	 */
	public void poseQuery()
	{
	}
	
	/*public void reset(Negotiation_old n)
	{
		n.interrupt();
		n.destroy();
	}
	
	public void resetAll()
	{
		for(int i=0;i<qlen;i++)
		{
			connections[i].interrupt();
			connections[i].destroy();
		}
	}*/
	
	public PolicyManager_old()
	{
		qlen = 0;
		connections = new Negotiation_old[MAX_QUEUE_LENGTH];
	}
	
	public void start(String arg, int port)
	throws Exception
	{
		ServerSocket sphereManager;
		Socket sphereConnection;
        
        // RAMA -- Random query for testing JPL robustness with threading
        //Query q = new Query("consult('database/requests.pl')");
        //q.hasSolution();
        String argv[] = new String[6];
        argv[0] = "pl";
        argv[1] = "-nosignals";
        argv[2] = "-nodebug";
        argv[3] = "-q";
        argv[4] = "-g";
        argv[5] = "true";
        Prolog.set_default_init_args(argv);
        JPL.setDTMMode(false);
        (new Negotiation_old(null,false)).controller.pEngine.queryResult("database/requests.pl","");
		
		if(arg.equals("host"))
		{
			//sphereManager=new DatagramSocket(5555,localAddr);
			System.out.println("Starting POLICY Manager: Listening for events on port 5555");
			sphereManager = new ServerSocket(port, MAX_QUEUE_LENGTH);
			
			while(true)
			{
				sphereConnection = sphereManager.accept();
				connections[qlen++] = new Negotiation_old(sphereConnection,false);
                (connections[qlen-1]).start();
                //(connections[qlen-1]).run();
			}
		}
		else
		{
			//sphereManager=new DatagramSocket(5556,localAddr);
			System.out.println("Starting POLICY Manager: Listening for events on port 5556");
			sphereManager = new ServerSocket(port, MAX_QUEUE_LENGTH);
			sphereConnection = new Socket(InetAddress.getByName("131.179.192.156"),5555);

			System.out.println("Initiating POLICY Negotiation");
			connections[qlen++] = new Negotiation_old(sphereConnection,true);
            (connections[qlen-1]).start();
            //(connections[qlen-1]).run();
			while(true)
			{
				sphereConnection = sphereManager.accept();
				connections[qlen++] = new Negotiation_old(sphereConnection,false);
                (connections[qlen-1]).start();
                //(connections[qlen-1]).run();
			}
		}
	}
	
	/*public static void main(String args[])
	{
	    // Create a network interface and event receiver and pass them as arguments
	    localsphere = new AppSphereHandle(negNet,evRecv);
	}*/
}