import java.io.*;
import java.lang.*;
import java.net.*;
import java.util.*;
import jpl.*;

class PolicyManager
{

	public static byte buf[]=new byte[100];
	public static DatagramSocket sphereManager;
	public static DatagramSocket intEventIface;

	public static String knowledgeBase = "policy.pl"; //Prolog file containing facts and rules

	public boolean addFact()
	{
	}

	public boolean addRule()
	{
	}

	public String queryResult(String kb, String query)
	{
		String result;
		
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

	public static void clien()
	throws IOException
	{
		while(true){
		DatagramPacket dp=new DatagramPacket(buf,buf.length);
		sphereManager.receive(dp);
		System.out.println(new String(dp.getData()));
		buf[0]=(byte)'0';
		buf[1]=(byte)'1';
		buf[2]=(byte)'\0';
		sphereManager.send(new DatagramPacket(buf,2,InetAddress.getByName("131.179.192.156"),5555));
	}}

	public static void serve()
	throws IOException
	{
		DataInputStream data=new DataInputStream(System.in);
		while(true)
		{
			int i=0;
			String str=data.readLine();
			for(i=0;i<str.length();i++)
				buf[i]=(byte)(str.charAt(i));
			buf[i]=(byte)'\0';
			System.out.println(buf[0]+buf[1]);
			sphereManager.send(new DatagramPacket(buf,i,InetAddress.getByName("131.179.192.156"),5556));
			System.out.println("Sent");
			DatagramPacket dp=new DatagramPacket(buf,buf.length);
			sphereManager.receive(dp);
			System.out.println(new String(dp.getData()));
		}
	}	

	public static void main(String args[])
	throws Exception
	{
		InetAddress ia=InetAddress.getByName("131.179.192.156");
		System.out.println(ia);
		System.out.println(args.length);
		if(args.length==1)
		{
			sphereManager=new DatagramSocket(5555,ia);
			serve();
		}
		else
		{
			sphereManager=new DatagramSocket(5556,ia);
			clien();
		}
	}
}
