import java.util.Hashtable;
import jpl.*;
import jpl.Query;
import java.lang.reflect.*;

public final class Family
{
	public static void
	main( String argv[] )
	{

		String t1 = "consult('family.pl')";
		Query q1 = new Query(t1);

		System.out.println( t1 + " " + (q1.hasSolution() ? "succeeded" : "failed") );

		//--------------------------------------------------

		String t2 = "child_of(joe, ralf)";
		Query q2 = new Query(t2);

		System.out.println( t2 + " is " + (q2.hasSolution() ? "provable" : "not provable") );

		//--------------------------------------------------

		String t3 = "descendent_of(steve, ralf)";
		Query q3 = new Query(t3);

		System.out.println( t3 + " is " +(q3.hasSolution() ? "provable" : "not provable") );

		//--------------------------------------------------

		String t4 = "descendent_of(X, ralf)";
		Query q4 = new Query(t4);

		System.out.println( "first solution of " + t4 + ": X = " + q4.oneSolution().get("X"));
		System.out.println( "first solution of " + t4 + ": X = " + q4.oneSolution().toString());

		//--------------------------------------------------

		java.util.Hashtable[] ss4 = q4.allSolutions();

		System.out.println( "all solutions of " + t4);
		System.out.println( "all solutions of " + Array.getLength(ss4)+" : "+ss4[1].toString());
		for ( int i=0 ; i<ss4.length ; i++ ) {
			System.out.println( "X = " + ss4[i].get("X"));
		}

		//--------------------------------------------------

		System.out.println( "each solution of " + t4);
		while ( q4.hasMoreSolutions() ){
			java.util.Hashtable s4 = q4.nextSolution();
			System.out.println( "X = " + s4.get("X"));
		}

		//--------------------------------------------------

		String t5 = "descendent_of(X,Y)";
		Query q5 = new Query(t5);

		System.out.println( "each solution of " + t5 );
		System.out.println( "first solution of " + t5 + ": " + q5.oneSolution().toString());
		while ( q5.hasMoreSolutions() ){
			java.util.Hashtable s5 = q5.nextSolution();
			System.out.println( "X = " + s5.get("X") + ", Y = " + s5.get("Y"));
		}
	
		Variable Z = new Variable("Z");
		Variable W = new Variable("W");
		Query que = new Query("child_of", new Term[] {Z,W});
		Hashtable[] sol = que.allSolutions();
		for(int i=0;i<sol.length;i++)
			System.out.println(sol[i].toString());

	}

}


