package panoply.policy.experiments;

import jpl.*;
import java.io.*;

public class queryPerf {

    static void createFile(int count) throws IOException
    {
        FileWriter fw = new FileWriter("test.pl");
        String s = "";
        for(int i=0;i<count;i++)
            s = s + "access('file" + i + "').\n";
        fw.write(s);
        fw.close();
    }
    
    static void staticStatements(int count)
    {
        Query q = new Query("consult('test.pl')");
        q.oneSolution();
        Query q1 = new Query("access(F)");
        System.out.println("QUERYING.");
        long time1 = System.currentTimeMillis();
        q1.allSolutions();
        long time2 = System.currentTimeMillis();
        System.out.println("QUERIED in " + (time2-time1) + " milliseconds.");
    }
    
    static void dynamicStatements(int count)
    {
        Query q;
        for(int i=0;i<count;i++)
        {
            q = new Query("assert(access('file" + i + "'))");
            q.oneSolution();
        }
        Query q1 = new Query("access(F)");
        System.out.println("QUERYING.");
        long time1 = System.currentTimeMillis();
        q1.allSolutions();
        long time2 = System.currentTimeMillis();
        System.out.println("QUERIED in " + (time2-time1) + " milliseconds.");
    }

    public static void testScale(int n)
    {
    	RandomizedFunctions rf = new RandomizedFunctions();
		String[] constants = rf.generateUniqueRandomConstantNames(4,null);
		panoply.policy.PolicyEngine peng = new panoply.policy.PolicyEngine();
		peng.setJPLModeToFalse();
		peng.initProlog();
		peng.initialize("source/panoply/policy/database/test_initialize.pl");
		for(int i=0;i<4;i++)
		{
		    peng.addStatementWithoutChaining("pred(" + constants[i] + ")");
            //(new Query("assert(pred(" + constants[i] + "))")).oneSolution();
		}
		String queryPred = "";
		for(int i=0;i<n;i++)
		{
		    if(queryPred.equals(""))
		        queryPred = "pred(C" + i + ")";
            else
		        queryPred = queryPred + ",pred(C" + i + ")";
		    /*if(queryPred.equals(""))
		        queryPred = "pred(C)";
            else
		        queryPred = queryPred + ",pred(C)";*/
		    long startTime = System.currentTimeMillis();
		    //(new Query(queryPred)).allSolutions();
            peng.queryResult("",queryPred);
		    long processingTime = System.currentTimeMillis() - startTime;
		    System.out.println((i+1) + " " + processingTime);
		}
    }
    
    public static void testArityScale(int n)
    {
    	RandomizedFunctions rf = new RandomizedFunctions();
		String[] constants = rf.generateUniqueRandomConstantNames(n,null);
		panoply.policy.PolicyEngine peng = new panoply.policy.PolicyEngine();
		peng.setJPLModeToFalse();
		peng.initProlog();
		peng.initialize("source/panoply/policy/database/test_initialize.pl");
		String args = "";
		for(int i=0;i<n;i++)
		{
			if(args.equals(""))
				args = constants[i];
			else
				args = args + "," + constants[i];
		    //peng.addStatementWithoutChaining("pred(" + args + ")");
			(new Query("assert(pred(" + args + "))")).oneSolution();
		}
	    String queryPred = "";
		for(int i=0;i<n;i++)
		{
		    if(queryPred.equals(""))
		        queryPred = "C" + i;
            else
		        queryPred = queryPred + ",C" + i;
		    /*if(queryPred.equals(""))
		        queryPred = "C";
            else
		        queryPred = queryPred + ",C";*/
		    String qp = "pred(" + queryPred + ")";
		    long startTime = System.currentTimeMillis();
		    (new Query(qp)).allSolutions();
            //peng.queryResult("",qp);
		    long processingTime = System.currentTimeMillis() - startTime;
		    System.out.println((i+1) + " " + processingTime);
		}
    }
    
    public static void testBacktrackScale(int n)
    {
    	RandomizedFunctions rf = new RandomizedFunctions();
		String[] constants = rf.generateUniqueRandomConstantNames(n,null);
		panoply.policy.PolicyEngine peng = new panoply.policy.PolicyEngine();
		peng.setJPLModeToFalse();
		peng.initProlog();
		//peng.negotiating = false;
		peng.initialize("source/panoply/policy/database/test_initialize.pl");
		String args = "";
		for(int i=0;i<n;i++)
		{
			if(args.equals(""))
				args = constants[i];
			else
				args = args + "," + constants[i];
			(new Query("assert(pred" + i + "(c" + i + "))")).oneSolution();
		}
	    String queryPred = "";
		for(int i=0;i<n;i++)
		{
		    if(queryPred.equals(""))
		        queryPred = "pred" + i + "(C)";
            else
		        queryPred = queryPred + ",pred" + i + "(C)";
		    long startTime = System.currentTimeMillis();
		    //(new Query(queryPred)).allSolutions();
            peng.queryResult("",queryPred);
		    long processingTime = System.currentTimeMillis() - startTime;
		    System.out.println((i+1) + " " + processingTime);
		}
    }

    /**
     * @param args
     */
    public static void main(String[] args) throws IOException
    {
        /*if(args.length > 2)
            createFile(java.lang.Integer.parseInt(args[1]));
        if(args[0].equals("static"))
            staticStatements(java.lang.Integer.parseInt(args[1]));
        else
            dynamicStatements(java.lang.Integer.parseInt(args[1]));
	    */
        //testScale(100);
    	//testArityScale(1000);
    	testBacktrackScale(1000);
    }

}
