package panoply.policy.experiments;

import jpl.*;
import java.io.*;

public class queryPerf {

    static panoply.policy.PolicyEngine peng;
    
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

    public static void testAddition(int num)
    throws IOException
    {
        long startTime = System.currentTimeMillis();
        /*for(int i=0;i<num;i++)
        {
            String args = "c" + i;
            for(int j=0;j<10;j++) args = args + ",c" + i;
            (new Query("assert(newPred(" + args + "))")).oneSolution();
            //(new Query("assert(newPred(const" + i + "))")).oneSolution();
        }*/
        //System.out.println("TIME: " + (System.currentTimeMillis() - startTime));
        long t[] = new long[5];
        for(int k=1;k<=5;k++)
        {
            startTime = System.currentTimeMillis();
            for(int i=0;i<num;i++)
            {
                String args = "c" + i;
                for(int j=0;j<k;j++)
                    args = args + ",c" + i;
                peng.addStatement("newPred(" + args + ")");
            }
            t[k-1] = System.currentTimeMillis() - startTime;
        }
        FileWriter fw = new FileWriter("peng_add",true);
        fw.append(t[0] + " " + t[1] + " " + t[2] + " " + t[3] + " " + t[4] + "\n");
        fw.close();
        //System.out.println("TIME: " + (System.currentTimeMillis() - startTime));
    }
    
    public static void testRemoval(int num)
    throws IOException
    {
        long startTime = System.currentTimeMillis();
        /*for(int i=0;i<num;i++)
        {
            String args = "c" + i;
            for(int j=0;j<10;j++) args = args + ",c" + i;
            (new Query("retract(newPred(" + args + "))")).oneSolution();
            //(new Query("assert(newPred(const" + i + "))")).oneSolution();
        }*/
        //System.out.println("TIME: " + (System.currentTimeMillis() - startTime));
        long t[] = new long[5];
        for(int k=1;k<=5;k++)
        {
            startTime = System.currentTimeMillis();
            for(int i=0;i<num;i++)
            {
                String args = "c" + i;
                for(int j=0;j<k;j++)
                    args = args + ",c" + i;
                peng.removeStatement("newPred(" + args + ")");
            }
            t[k-1] = System.currentTimeMillis() - startTime;
        }
        FileWriter fw = new FileWriter("peng_remove",true);
        fw.append(t[0] + " " + t[1] + " " + t[2] + " " + t[3] + " " + t[4] + "\n");
        fw.close();
        //System.out.println("TIME: " + (System.currentTimeMillis() - startTime));
    }
    
    public static void testClauseLookup(int num)
    throws IOException
    {
        int counter = 0;
        for(int arity=1;arity<=5;arity++)
        {
            String arg = "A0";
            for(int j=1;j<arity;j++) arg = arg + ",A" + j;
            for(int i=0;i<100;i++)
            {
                int numPredsInBody = i%10;
                String args = "body(c" + counter + ")";
                for(int j=0;j<numPredsInBody-1;j++) args = args + ",body(c" + counter + ")";
                if(numPredsInBody == 0)
                    args = "true";
                else
                    counter++;
                (new Query("assert((newClause(" + arg + ") :- " + args + "))")).oneSolution();
            }
        }
        long startTime = System.currentTimeMillis();
        long t[] = new long[5];
        for(int arity=1;arity<=5;arity++)
        {
            String arg = "A0";
            for(int j=1;j<arity;j++) arg = arg + ",A" + j;
            startTime = System.currentTimeMillis();
            for(int i=0;i<num;i++)
            {
                //peng.queryResult("","clause(newClause(" + arg + "),Body,Ref)");
                (new Query("clause(newClause(" + arg + "),Body,Ref)")).allSolutions();
            }
            t[arity-1] = System.currentTimeMillis() - startTime;
        }
        FileWriter fw = new FileWriter("peng_clause_lookup",true);
        fw.append(t[0] + " " + t[1] + " " + t[2] + " " + t[3] + " " + t[4] + "\n");
        fw.close();
        //System.out.println("TIME: " + (System.currentTimeMillis() - startTime));
    }
    
    
    public static void testScaleSolutions(int num)
    throws IOException
    {
        int counter = 0;
        for(int k=0;k<=5;k++)
        {
            if(k > 0)
            {
                for(int i=0;i<10;i++)
                {
                    for(int na=1;na<=5;na++)
                    {
                        String args = "c" + counter;
                        counter++;
                        for(int j=1;j<na;j++) args = args + ",c" + counter;
                        counter++;
                        (new Query("assert(pred" + na + "(" + args + "))")).oneSolution();
                    }
                }
            }
            long startTime = System.currentTimeMillis();
            long t[] = new long[5];
            for(int arity=1;arity<=5;arity++)
            {
                String arg = "A0";
                for(int j=1;j<arity;j++) arg = arg + ",A" + j;
                startTime = System.currentTimeMillis();
                for(int i=0;i<num;i++)
                {
                    peng.queryResult("","pred" + arity + "(" + arg + ")");
                    //(new Query("clause(newPred(" + arg + "),Body,Ref)")).allSolutions();
                }
                t[arity-1] = System.currentTimeMillis() - startTime;
                //System.out.println("TIME: " + arity + "," + t[arity-1]);
            }
            FileWriter fw = new FileWriter("peng_qr",true);
            fw.append(t[0] + " " + t[1] + " " + t[2] + " " + t[3] + " " + t[4] + " ");
            fw.close();
        }
        FileWriter fw = new FileWriter("peng_qr",true);
        fw.append("\n");
        fw.close();
        //System.out.println("TIME: " + (System.currentTimeMillis() - startTime));
    }

    
    public static void testScaleSolutionsClauses(int num, int bodySize)
    throws IOException
    {
        String body = "";
        for(int i=0;i<bodySize;i++)
        {
            if(i == 0)
                body = "bodyPred(c0)";
            else
                body = body + ",bodyPred(c" + i + ")";
            (new Query("assert(bodyPred(c" + i + "))")).oneSolution();
        }
        if(bodySize <= 0)
            body = "true";
        int counter = 0;
        for(int k=0;k<=5;k++)
        {
            if(k > 0)
            {
                for(int i=0;i<10;i++)
                {
                    for(int na=1;na<=5;na++)
                    {
                        String args = "a" + counter;
                        counter++;
                        for(int j=1;j<na;j++) args = args + ",a" + counter;
                        counter++;
                        (new Query("assert((pred" + na + "(" + args + ") :- " + body + "))")).oneSolution();
                    }
                }
            }
            long startTime = System.currentTimeMillis();
            long t[] = new long[5];
            for(int arity=1;arity<=5;arity++)
            {
                String arg = "A0";
                for(int j=1;j<arity;j++) arg = arg + ",A" + j;
                startTime = System.currentTimeMillis();
                for(int i=0;i<num;i++)
                {
                    peng.queryResult("","pred" + arity + "(" + arg + ")");
                    //(new Query("clause(newPred(" + arg + "),Body,Ref)")).allSolutions();
                }
                t[arity-1] = System.currentTimeMillis() - startTime;
                //System.out.println("TIME: " + arity + "," + t[arity-1]);
            }
            FileWriter fw = new FileWriter("peng_qr" + bodySize,true);
            fw.append(t[0] + " " + t[1] + " " + t[2] + " " + t[3] + " " + t[4] + " ");
            fw.close();
        }
        FileWriter fw = new FileWriter("peng_qr" + bodySize,true);
        fw.append("\n");
        fw.close();
        //System.out.println("TIME: " + (System.currentTimeMillis() - startTime));
    }
    
    /**
     * @param args
     */
    public static void main(String[] args) throws IOException
    {
        peng = new panoply.policy.PolicyEngine();
        peng.setJPLModeToFalse();
        peng.initProlog();
        peng.initialize("source/panoply/policy/database/initialize.pl");
        /*if(args.length > 2)
            createFile(java.lang.Integer.parseInt(args[1]));
        if(args[0].equals("static"))
            staticStatements(java.lang.Integer.parseInt(args[1]));
        else
            dynamicStatements(java.lang.Integer.parseInt(args[1]));
	    */
        //testScale(100);
    	//testArityScale(1000);
    	//testBacktrackScale(1000);
        //testAddition(1000);
        //testRemoval(1000);
        //testClauseLookup(1000);
        //testScaleSolutions(100);
        testScaleSolutionsClauses(100,java.lang.Integer.parseInt(args[0]));
    }

}
