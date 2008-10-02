package panoply.vouchers;
import java.util.Date;


/**
 * 
 * @author Jason Karuza
 *
 * This class extends the Voucher base class.  An object of type 
 * OtherVoucher should be created by a sphere server when a client
 * sphere wants to enroll in some other manner.
 */

class OtherVoucher extends Voucher
{
	private short Type = (short) VoucherOptions.OTHER;
	  /*  Constructors  */
	
	/**
	 * default constructor
	 */
	OtherVoucher()
	{
		super();
		initialize();
	}//end OtherVoucher default constructor
	
	/**
	 * byte array constructor
	 * @param data
	 */
	OtherVoucher(byte[] data)
	{
		super(data);
		initialize();
	}//end OtherVoucher byte array constructor
	
	/**
	 * data structure constructor
	 * @param start
	 * @param end
	 * @param voucher
	 * @param vouchee
	 * @param opaque
	 */
    OtherVoucher(Date start, Date end, String voucher,
    		String vouchee, String opaque)
    {
        super((short) VoucherOptions.OTHER, 
        		start, end, voucher, vouchee, opaque);
    }//end OtherVoucher data structure constructor
    
    /**
     * data structure constructor without Date values
     * @param voucher
     * @param vouchee
     * @param opaque
     */
    OtherVoucher(String voucher,	String vouchee, String opaque)
    {
        super((short) VoucherOptions.OTHER, 
        		new Date(), new Date(), voucher, vouchee, opaque);
        initialize();
    }//end OtherVoucher data structure constructor without times
    
    /**
     * basic types constructor
     * @param start
     * @param end
     * @param voucher
     * @param vouchee
     * @param opaque
     */
    OtherVoucher(long start, long end, byte[] voucher,
    		byte[] vouchee, byte[] opaque)
    {
    	super((short) VoucherOptions.OTHER, 
    			start, end, voucher, vouchee, opaque);
    }//end OtherVoucher basic type constructor
    
    /**
     * basic types constructor without Date values
     * @param voucher
     * @param vouchee
     * @param opaque
     */
    OtherVoucher(byte[] voucher, byte[] vouchee, byte[] opaque)
    {
    	super((short) VoucherOptions.OTHER, 
    			(long) 0, (long) 0, voucher, vouchee, opaque);
    	initialize();
    }//end OtherVoucher basic type constructor without times
    
    /**
     * data structure constructor with names only
     * @param voucher
     * @param vouchee
     */
    OtherVoucher(String voucher, String vouchee)
    {
        super((short) VoucherOptions.OTHER, 
        		new Date(), new Date(), voucher, vouchee, new String());
        initialize();
    }//end OtherVoucher data structure constructor only names
    
    /**
     * basic types constructor with names only
     * @param voucher
     * @param vouchee
     */
    OtherVoucher(byte[] voucher, byte[] vouchee)
    {
    	super((short) VoucherOptions.OTHER, 
    			(long) 0, (long) 0, voucher, vouchee, 
    			new String().getBytes());
    	initialize();
    }//end OtherVoucher basic type constructor without times
	
    /*  Public methods  */
    
    /**
     * initialize function sets the Start time, End time
     */
    public void initialize()
    {
    	long otherDuration = 360000; //one hour
		setStart();
		setEnd(otherDuration);
    }//end initialize function
    
    /**
     * sets the start time and date of the voucher
     *
     */
	private void setStart()
	{
		Date d = new Date();
		setStartDateAndTimeAsDate(d);
	}//end setStart
	
	/**
	 * sets the end time and date of the voucher
	 * @param duration
	 */
	private void setEnd(long duration)
	{
		setEndDateAndTimeAsLong(getStartDateAndTimeAsLong() 
				+ duration);
	}//end setEnd
}//end OtherVoucher class

