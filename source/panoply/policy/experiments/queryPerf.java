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
    
    /**
     * @param args
     */
    public static void main(String[] args) throws IOException
    {
        if(args.length > 2)
            createFile(java.lang.Integer.parseInt(args[1]));
        if(args[0].equals("static"))
            staticStatements(java.lang.Integer.parseInt(args[1]));
        else
            dynamicStatements(java.lang.Integer.parseInt(args[1]));
    }

}
