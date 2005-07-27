package panoply.policy;

import java.io.*;
import java.lang.*;
import java.net.*;
import java.util.*;

import jpl.*;

class PolicyTest
{
	public static void main(String args[])
	{
		PolicyEngine peng = new PolicyEngine();
		JPL.setDTMMode(false);
		Hashtable uni = new Hashtable();
		uni.put("X","cat");
		uni.put("Z","Y");
		String query = "func(Y,crab(Z,tooth),print(X))";
		System.out.println("QVal: "+peng.unify(query,uni,null));
		//Query q = new Query("consult('database/server_policy.pl')");
		
		/*QueryResult q1 = peng.queryResult("database/server_policy.pl","listing(validCertificate)");
		System.out.println(q1);
		System.out.println(peng.addStatement("validCertificate(google)"));
		QueryResult q2 = peng.queryResult("","listing(validCertificate)");
		System.out.println(q2);
		Hashtable q[] = new Hashtable[5];
		Object o1 = q.getClass();
		Object o2 = (q2.result).getClass();
		System.out.println(o1);
		System.out.println(o2);
		if(o1 == o2)
		    System.out.println("Equal");*/
		
		// Testing the recursive request generating function in the PolicyEngine class (getValidOptionsRecursively)
        String cstring = "','(bum(A),','(dum(F),gum(G)))";
        Compound com = (Compound)(Util.textToTerm(cstring));
        System.out.println(com.name() + " ; " + com.arity());
        peng.setKB("database/client_policy.pl");
        Vector tok = peng.getTokens(com);
        for(int i=0;i<tok.size();i++)
            System.out.println(tok.elementAt(i));
		Hashtable unifier = new Hashtable();
		unifier.put("S","tool");
		String head = "mem(S)";
        System.out.println(peng.replaceVar("bum(_2,_3)","S","_2"));
		Vector requests = peng.getValidOptionsRecursively("database/PolicyTest.pl", head, unifier);
		//Vector requests = peng.getValidOptions("database/PolicyTest.pl", head, unifier);
		System.out.println("REQ: "+requests.size());
		Vector v = new Vector(0,1);
		for(int j=0;j<requests.size();j++)
		{
		    System.out.print("Option "+j+": ");
		    v = (Vector)(requests.elementAt(j));
		    for(int i=0;i<v.size();i++)
		        System.out.print((v.elementAt(i)).toString() + " ; ");
		    System.out.println("");
		}
        System.out.print("Testing white space removal:  ");
		System.out.println(peng.removeWhiteSpaces(" bund (S, mor )"));
	}
}
