package panoply.vouchers;
/**
 * 
 * @author Jason Karuza
 *
 * This class extends the Voucher base class.  An object of type 
 * SocialVoucher should be created by a sphere server when a client
 * sphere wants to enroll in a social sphere comprised of members that
 * have to vote in some manner to allow in new members.
 */

public class VoucherOptions
{
	//Type Field Values
	public static final short LOCATION = 1;
	public static final short SOCIAL = 2;
	public static final short OTHER = 3;
	
	//General Opaque Field Values
	public static final byte SIGNATURE = (byte) -1;
	public static final byte EXTENDED = 0;
	public static final byte FULL_RIGHTS = 1;
	public static final byte RIGHTS = 2;
    public static final byte CERTIFICATE = 6;
    public static final byte NETWORK = 6;
	
	//Locational Opaque Field Values
	
	//Social Opaque Field Values
	public static final byte NUMVOTES = 3;
	public static final byte VOTE = 4;
	
	//Other Opaque Field Values
	public static final byte VOUCHFOR = 5;
	
}