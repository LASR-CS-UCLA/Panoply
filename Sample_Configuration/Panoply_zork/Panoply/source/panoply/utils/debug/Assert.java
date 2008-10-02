package panoply.utils.debug;

/**
 * The Assert class is intended to add informative print statements to
 * assertions.  The print and println methods of the Assert class
 * return booleans, and can therefore be used in the body of an assert()
 * statement.  For example:
 *
 *    assert(foo != null || Assert.print("foo != null"));
 *
 * would produce the message: "Assertion: foo != null" if and only if
 * the statement assert(foo != null) would fail.  
 *
 * For those not comfortable with short-circuit logic, the print
 * methods can also be invoked as in the following example:
 * 
 *    assert(Assert.print(bar > 0, "entering 2nd loop, bar must be > 0"));
 *
 * would produce the text: "Assertion: entering 2nd loop, bar must be > 0"
 * if and only if the statement assert(bar > 0) would fail.
 * 
 * Using these methods, if you run with assertions enabled, and your
 * assertions fail, you will see these messages.  If you run with
 * assertions disabled, your assert statements will not be evaluated
 * and you will not see these messages, regardless of whether or not
 * your assertions would succeed or fail. 
 * 
 */

public class Assert {
    public static boolean print(String string) {
	return print(false, string);
    }

    public static boolean println(String string) {
	return println(false, string);
    }

    public static boolean print(boolean assertion, String string) {
	if(!assertion) System.out.print("Assertion: " + string);
	return assertion;
    }
    
    public static boolean println(boolean assertion, String string) {
	if(!assertion) System.out.println("Assertion: " + string);
	return assertion;
    }
}
