import java.io.*;
import java.lang.*;
import java.net.*;
import java.util.*;
import jpl.*;

class PolicyManager
{
	public static boolean TERMINATE_NEG;
	public static final int START_STATE = 0;
	public static int state;
	public static DatagramSocket intEventIface;
	static BufferedReader nmesg;

	public static String knowledgeBase = "policy.pl"; //Prolog file containing facts and rules

	public boolean addFact()
	{
		return true;
	}

	public boolean addRule()
	{
		return true;
	}

	public String queryResult(String kb, String query)
	{
		String result = "";
		
		String kbq = "consult('" + kb + "')";
		Query q = new Query(kbq);
		if(!q.hasSolution())
			return null;

		Query q1 = new Query(query);
		// test by case whether query returns:
		// * yes or no
		// * one variable solution
		// multiple variable solutions
		return result;
	}

	public static String processPolicy(String pol)
	throws Exception
	{
		if(state == START_STATE || nmesg == null)
		{
			TERMINATE_NEG = false;
			nmesg = new BufferedReader(new FileReader("neg_mesg.pl"));
			String kb = "consult('" + knowledgeBase + "')";
			Query q = new Query(kb);
			if(!q.hasSolution())
				return "";
			state++;
		}
		
		String next = nmesg.readLine();
		if(next == null)
		{
			TERMINATE_NEG = true;
			return "";
		}
		next = next.trim();
		if(pol.equals(""))
			return next;
		System.out.println("QUESTION: "+pol);
		Query negq = new Query(pol.trim());
		System.out.println("ANSWER: " + negq.oneSolution().toString());
		return next;
	}
}

class SphereManager
{
	static PolicyManager pm;
	static DatagramSocket sphereManager;
	static InetAddress localAddr;
	
	public static String negRecv()
	throws IOException
	{
		byte buf[]=new byte[100];
		DatagramPacket dp=new DatagramPacket(buf,buf.length);
		sphereManager.receive(dp);
		String mesg = new String(dp.getData());
		return mesg;
	}

	public static void negSend(String mesg, int port)
	throws IOException
	{
		byte buf[]=new byte[100];
		buf = mesg.getBytes();
		sphereManager.send(new DatagramPacket(buf,mesg.length(),localAddr,port));
	}
	
	public static void main(String args[])
	throws Exception
	{
		String spol;
		String rpol = "";
		localAddr = InetAddress.getLocalHost();
		
		pm.state = pm.START_STATE;
		
		if((args[0]).equals("1"))
		{
			sphereManager=new DatagramSocket(5555,localAddr);
			while(true)
			{
				rpol = negRecv();
				spol = pm.processPolicy(rpol);
				negSend(spol, 5556);
				if(pm.TERMINATE_NEG)
					break;
			}
		}
		else
		{
			sphereManager=new DatagramSocket(5556,localAddr);
			while(true)
			{
				if(pm.state == pm.START_STATE)
					rpol = "";
				spol = pm.processPolicy(rpol);
				if(pm.TERMINATE_NEG)
				{
					negSend("", 5555);
					break;
				}
				negSend(spol, 5555);
				rpol = negRecv();
			}
		}
	}
}
