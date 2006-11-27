package panoply.vouchers;
import java.util.Date;


/**
 * 
 * @author Jason Karuza
 *
 * This class extends the Voucher base class.  An object of type 
 * SocialVoucher should be created by a sphere server when a client
 * sphere wants to enroll in a social sphere comprised of members that
 * have to vote in some manner to allow in new members.
 */

public class SocialVoucher extends Voucher
{
	private short Type = (short) VoucherOptions.SOCIAL;
	  /*  Constructors  */
	
	/**
	 * default constructor
	 */
	public SocialVoucher()
	{
		super();
		initialize();
	}//end SocialVoucher default constructor
	
	/**
	 * byte array constructor
	 * @param data
	 */
	public SocialVoucher(byte[] data)
	{
		super(data);
		initialize();
	}//end SocialVoucher byte array constructor
	
    /**
     * byte array constructor
     * @param data
     * @param noInit
     */
    public SocialVoucher(byte[] data, boolean noInit)
    {
        super(data);
        //initialize();
    }//end SocialVoucher byte array constructor
    
	/**
	 * data structure constructor
	 * @param start
	 * @param end
	 * @param voucher
	 * @param vouchee
	 * @param opaque
	 */
    public SocialVoucher(Date start, Date end, String voucher,
    		String vouchee, String opaque)
    {
        super((short) VoucherOptions.SOCIAL, 
        		start, end, voucher, vouchee, opaque);
    }//end SocialVoucher data structure constructor
    
    /**
     * data structure constructor without Date values
     * @param voucher
     * @param vouchee
     * @param opaque
     */
    public SocialVoucher(String voucher, String vouchee, String opaque)
    {
        super((short) VoucherOptions.SOCIAL, 
        		new Date(), new Date(), voucher, vouchee, opaque);
        initialize();
    }//end SocialVoucher data structure constructor without times
    
    /**
     * basic types constructor
     * @param start
     * @param end
     * @param voucher
     * @param vouchee
     * @param opaque
     */
    public SocialVoucher(long start, long end, byte[] voucher,
    		byte[] vouchee, byte[] opaque)
    {
    	super((short) VoucherOptions.SOCIAL, 
    			start, end, voucher, vouchee, opaque);
    }//end SocialVoucher basic type constructor
    
    /**
     * basic types constructor without Date values
     * @param voucher
     * @param vouchee
     * @param opaque
     */
    public SocialVoucher(byte[] voucher, byte[] vouchee, byte[] opaque)
    {
    	super((short) VoucherOptions.SOCIAL, 
    			(long) 0, (long) 0, voucher, vouchee, opaque);
    	initialize();
    }//end SocialVoucher basic type constructor without times
    
    /**
     * data structure constructor with names only
     * @param voucher
     * @param vouchee
     */
    public SocialVoucher(String voucher, String vouchee)
    {
        super((short) VoucherOptions.SOCIAL, 
        		new Date(), new Date(), voucher, vouchee, new String());
        initialize();
    }//end SocialVoucher data structure constructor only names
    
    /**
     * basic types constructor with names only
     * @param voucher
     * @param vouchee
     */
    public SocialVoucher(byte[] voucher, byte[] vouchee)
    {
    	super((short) VoucherOptions.SOCIAL, 
    			(long) 0, (long) 0, voucher, vouchee, 
    			new String().getBytes());
    	initialize();
    }//end SocialVoucher basic type constructor without times
	
    /*  Public methods  */
    
    /**
     * initialize function sets the Start time, End time
     */
    public void initialize()
    {
    	long socialDuration = 259200000; //one month
		setStart();
		setEnd(socialDuration);
		appendSubField(VoucherOptions.NUMVOTES, toBytes(3));
		
    }//end initialize method
    
    /**
     * sets the start time and date of the voucher
     *
     */
	private void setStart()
	{
		Date d = new Date();
		setStartDateAndTimeAsDate(d);
	}//end setStart method
	
	/**
	 * sets the end time and date of the voucher
	 * @param duration
	 */
	private void setEnd(long duration)
	{
		setEndDateAndTimeAsLong(getStartDateAndTimeAsLong() 
				+ duration);
	}//end setEnd method
	
	/**
	 * returns the number of votes in this voucher, or -1 if not specified
	 * @return int
	 */
	public int getNumVotes()
	{
		if(getSubField(VoucherOptions.NUMVOTES) == null)
			return -1;
		return toInt(getSubField(VoucherOptions.NUMVOTES));	
	}//end getNumVotes method
	
	/**
	 * sets a NUMVOTES subfield. If subfield already exists, it is erased first
	 * @param num
	 */
	public void setNumVotes(int num)
	{
		if(getSubField(VoucherOptions.NUMVOTES) == null){}
		else
			extractSubField(VoucherOptions.NUMVOTES);
		appendSubField(VoucherOptions.NUMVOTES, toBytes(num));			
	}//end getNumVotes method
	
	/**
	 * returns a vote subfield if it exists
	 * @return byte[]
	 */
	public byte[] getVote()
	{		
		return extractSubField(VoucherOptions.VOTE);
	}//end getVote method
	
	/**
	 * appends a vote to the voucher
	 * @param vote
	 */
	public void addVote(byte[] vote)
	{
		appendSubField(VoucherOptions.VOTE, vote);
	}//end addVote method
    
    /**
     * tests for equality of SocialVoucher objects
     */
    public boolean equals(SocialVoucher sv)
    {
        Voucher v1 = new Voucher(this.getData());
        Voucher v2 = new Voucher(sv.getData());
        if(!v1.equals(v2))
            return false;
        String cert1 = new String(getSubField(VoucherOptions.CERTIFICATE));
        String cert2 = new String(sv.getSubField(VoucherOptions.CERTIFICATE));
        if(!cert1.equals(cert2))
            return false;
        return true;
    }
}//end SocialVoucher class

