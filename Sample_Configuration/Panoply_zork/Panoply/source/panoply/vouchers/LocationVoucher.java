package panoply.vouchers;
import java.util.Date;
import java.util.Random; //just for randomizing demo


/**
 * 
 * @author Jason Karuza
 *
 * This class extends the Voucher base class.  An object of type 
 * LocationVoucher should be created by a sphere server when a client
 * sphere is close enough to request enrollment directly.
 */

public class LocationVoucher extends Voucher
{
	private short Type = (short) VoucherOptions.LOCATION;
	  /*  Constructors  */
	
	/**
	 * default constructor
	 */
	public LocationVoucher()
	{
		super();
		initialize();
	}//end LocationVoucher default constructor
	
	/**
	 * byte array constructor
	 * @param data
	 */
	public LocationVoucher(byte[] data)
	{
		super(data);
		initialize();
	}//end LocationVoucher byte array constructor
	
    /**
     * byte array constructor
     * @param data
     * @param noInit
     */
    public LocationVoucher(byte[] data, boolean noInit)
    {
        super(data);
        //initialize();
    }//end LocationVoucher byte array constructor
    
	/**
	 * data structure constructor
	 * @param start
	 * @param end
	 * @param voucher
	 * @param vouchee
	 * @param opaque
	 */
    LocationVoucher(Date start, Date end, String voucher,
    		String vouchee, String opaque)
    {
        super((short) VoucherOptions.LOCATION, 
        		start, end, voucher, vouchee, opaque);
    }//end LocationVoucher data structure constructor
    
    /**
     * data structure constructor without Date values
     * @param voucher
     * @param vouchee
     * @param opaque
     */
    public LocationVoucher(String voucher,	String vouchee, String opaque)
    {
        super((short) VoucherOptions.LOCATION, 
        		new Date(), new Date(), voucher, vouchee, opaque);
        initialize();
    }//end LocationVoucher data structure constructor without times
    
    /**
     * basic types constructor
     * @param start
     * @param end
     * @param voucher
     * @param vouchee
     * @param opaque
     */
    LocationVoucher(long start, long end, byte[] voucher,
    		byte[] vouchee, byte[] opaque)
    {
    	super((short) VoucherOptions.LOCATION, 
    			start, end, voucher, vouchee, opaque);
    }//end LocationVoucher basic type constructor
    
    /**
     * basic types constructor without Date values
     * @param voucher
     * @param vouchee
     * @param opaque
     */
    LocationVoucher(byte[] voucher,	byte[] vouchee, byte[] opaque)
    {
    	super((short) VoucherOptions.LOCATION, 
    			(long) 0, (long) 0, voucher, vouchee, opaque);
    	initialize();
    }//end LocationVoucher basic type constructor without times
    
    /**
     * data structure constructor with names only 
     * @param voucher
     * @param vouchee
     */
    LocationVoucher(String voucher,	String vouchee)
    {
        super((short) VoucherOptions.LOCATION, 
        		new Date(), new Date(), voucher, vouchee, new String());
        initialize();
    }//end LocationVoucher data structure constructor only names
    
    /**
     * basic types constructor with names only
     * @param voucher
     * @param vouchee
     */
    LocationVoucher(byte[] voucher,	byte[] vouchee)
    {
    	super((short) VoucherOptions.LOCATION, 
    			(long) 0, (long) 0, voucher, vouchee, 
    			new String().getBytes());
    	initialize();
    }//end LocationVoucher basic type constructor only names
	
    /*  Public methods  */
    
    /**
     * initialize function sets the Start time, End time
     */
    public void initialize()
    {
    	long locationDuration = 3600000; //one hour
		setStart();
		setEnd(locationDuration);
		if(new Random().nextBoolean())
		{
			appendSubField(VoucherOptions.FULL_RIGHTS, null);
		}
		else
		{
			appendSubField(VoucherOptions.RIGHTS,	
					new String("FILES:Read-Write+NETWORK:Full").getBytes());
		}
    }//end initialize function
    
    /**
     * sets the start time and date of the voucher
     **/
	private void setStart()
	{
		Date d = new Date();
		setStartDateAndTimeAsDate(d);
	}//end setStart
	
	/**
	 * sets the end time and date of the voucher
	 * @param duration
	 **/
	private void setEnd(long duration)
	{
		setEndDateAndTimeAsLong(getStartDateAndTimeAsLong() 
				+ duration);
	}//end setEnd
    
    /**
     * tests for equality of LocationVoucher objects
     */
    public boolean equals(LocationVoucher lv)
    {
        Voucher v1 = new Voucher(this.getData());
        Voucher v2 = new Voucher(lv.getData());
        if(!v1.equals(v2))
            return false;
        String cert1 = new String(getSubField(VoucherOptions.CERTIFICATE));
        String cert2 = new String(lv.getSubField(VoucherOptions.CERTIFICATE));
        if(!cert1.equals(cert2))
            return false;
        return true;
    }
	
}//end LocationVoucher class

