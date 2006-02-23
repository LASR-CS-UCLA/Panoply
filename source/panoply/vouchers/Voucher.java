package panoply.vouchers;
/**
 * @author Jason Karuza
 * This Voucher class is the base class for all types of vouchers.
 * It is able to sign itself and verify itself for creators of Vouchers.
 * All of its fields are private and can be accessed through public methods.
 * The structure for a Voucher is as follows:
 */
/************************
 *                           Voucher Structure
 *  0                   1                   2                   3
 *  0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 *  |              Type             |            Version            |
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 *  |        Voucher_ID_Size        |         Vouchee_ID_Size       |
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 *  |                      Start_Date_And_Time  ...                 |
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 *  |                 ...  Start_Date_And_Time                      |
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 *  |                       End_Date_And_Time  ...                  |
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 *  |                  ...  End_Date_And_Time                       |
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 *  |                       Opaque_Field_Size                       |
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 *  |                          Voucher_ID                           |
 *  |                               .                               |
 *  |                               .                               |
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 *  |                          Vouchee_ID                           |
 *  |                               .                               |
 *  |                               .                               |
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 *  |                    Opaque_Field (optional)                    |
 *  |                               .                               |
 *  |                               .                               |
 *  |                               .                               |
 *  |                               .                               |
 *  |                               .                               |
 *  |                               .                               |
 *  |                               .                               |
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 *
 *
 *                       Opaque Field Structure
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 *  |      Code     |     Length    |           SubField1 ...       |
 *  |-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+                               |
 *  |                               .                               |
 *  |                        ... SubField1                          |
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 *  |                               .                               |
 *  |                               .                               |
 *  |                               .                               |
 *  |                               .                               |
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 *  |      Code     |     Length    |           SubFieldN ...       |
 *  |-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+                               |
 *  |                               .                               |
 *  |                        ... SubFieldN                          |
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 *  |1 1 1 1 1 1 1 1|     Length    |            Signature          |
 *  |-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+                               |
 *  |                               .                               |
 *  |                        ... Signature                          |
 *  +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
 * 
 *  
 **************************/

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.io.*; //for ByteArray___Streams and Data___Streams
import java.security.*;

import panoply.utils.debug.Debug;

//import javax.crypto.*;


public class Voucher
{
    /*  Global fields  */
    private short Type;               //contains Voucher Type value
    private short Version;            //contains Voucher Version value
    private short Voucher_ID_Size;    //contains length of Voucher_ID field (in bytes)
    private short Vouchee_ID_Size;    //contains length of Vouchee_ID field (in bytes)
    private long Start_Date_And_Time; //contains number of milliseconds since Jan 1, 1970
    private long End_Date_And_Time;   //contains number of milliseconds since Jan 1, 1970
    private int Opaque_Field_Size;    //contains length of Opaque_Field (in bytes)
    private byte[] Voucher_ID;        //the Voucher ID
    private byte[] Vouchee_ID;        //the Vouchee ID
    private byte[] Opaque_Field;      //optional field contents


    /*  Constructors  */

    /**
     * default constructor
     **/
    Voucher()
    {
        Type = 0;
        Version = 1;
        Voucher_ID_Size = 0;
        Vouchee_ID_Size = 0;
        Start_Date_And_Time = 0;
        End_Date_And_Time = 0;
        Opaque_Field_Size = 0;
        Voucher_ID = new byte[0];
        Vouchee_ID = new byte[0];
        Opaque_Field = new byte[0];
    }//end Voucher default constructor

    
    /**
     * full constructor with data structures
     * @param type
     * @param start
     * @param end
     * @param voucher
     * @param vouchee
     * @param opaque
     */
    Voucher(short type, Date start, Date end, String voucher,
    		String vouchee, String opaque)
    {
        Type = type;
        Version = 1;
        Voucher_ID = voucher.getBytes();
        Vouchee_ID = vouchee.getBytes();
        Voucher_ID_Size = (short) voucher.length();
        Vouchee_ID_Size = (short) vouchee.length();
        Start_Date_And_Time = start.getTime();
        End_Date_And_Time = end.getTime();
        Opaque_Field = opaque.getBytes();
        Opaque_Field_Size = opaque.length();
    }//end Voucher full constructor
    
    /**
     * full constructor with basic types
     * @param type
     * @param start
     * @param end
     * @param voucher
     * @param vouchee
     * @param opaque
     */  
    Voucher(short type, long start, long end, byte[] voucher,
    		byte[] vouchee, byte[] opaque)
    {
        Type = type;
        Version = 1;
        Voucher_ID = voucher;
        Vouchee_ID = vouchee;
        Voucher_ID_Size = (short) Voucher_ID.length;
        Vouchee_ID_Size = (short) Vouchee_ID.length;
        Start_Date_And_Time = start;
        End_Date_And_Time = end;
        Opaque_Field = opaque;
        Opaque_Field_Size = Opaque_Field.length;
    }//end Voucher full constructor
    
    
    /**
     * byte array constructor
     * @param data
     */
    Voucher(byte[] data)
	{
    	setData(data);
	}//end byte array constructor

    
    /*  Public methods  */

    /**
     * public short getType() returns the value of the Type field
     * @return short
     */
    public short getType()
    {
         return Type;
    }//end getType method


    /**
     * public void setType(short value) sets the value of the Type field
     * @param value
     **/
    public void setType(short value)
    {
         Type = value;
    }//end setType method
    
    
    /**
     * public short getVersion() returns the value of the Version field
     * @return short
     **/
    public short getVersion()
    {
         return Version;
    }//end getVersion method


    /**
     * public void setVersion(short value) sets the value of the Version field
     * @param value
     **/
    public void setVersion(short value)
    {
         Version = value;
    }//end setVersion method

    
    /**
     * public short getVoucherIDSize() returns the value of the 
     * Voucher_ID_Size field
     * @return short
     **/
    public short getVoucherIDSize()
    {
         return Voucher_ID_Size;
    }//end getVoucherIDSize method


    /**
     * public void setVoucherIDSize(short value) sets the value 
     * of the Voucher_ID_Size field
     * @param value
     **/
    public void setVoucherIDSize(short value)
    {
         Voucher_ID_Size = value;
    }//end setVoucherIDSize method

    
    /**
     * public short getVoucheeIDSize() returns the value of the 
     * Vouchee_ID_Size field
     * @return short
     **/
    public short getVoucheeIDSize()
    {
         return Vouchee_ID_Size;
    }//end getVoucheeIDSize method


    /**
     * public void setVoucheeIDSize(short value) sets the value 
     * of the Vouchee_ID_Size field
     * @param value
     **/
    public void setVoucheeIDSize(short value)
    {
         Vouchee_ID_Size = value;
    }//end setVoucheeIDSize method

    
    /**
     * public Date getStartDateAndTimeAsDate() returns the value of the 
     * Start_Date_And_Time field as a Date object
     * @return Date
     **/
    public Date getStartDateAndTimeAsDate()
    {
         return new Date(Start_Date_And_Time);
    }//end getStartDateAndTimeAsDate method


    /**
     * public void setStartDateAndTimeAsDate(Date value) sets the value 
     * of the Start_Date_And_Time field
     * @param date
     **/
    public void setStartDateAndTimeAsDate(Date date)
    {
         Start_Date_And_Time = date.getTime();
    }//end setStartDateAndTimeAsDate method


    /**
     * public Date getEndDateAndTimeAsDate() returns the value of the 
     * End_Date_And_Time field as a Date object
     * @return Date
     **/
    public Date getEndDateAndTimeAsDate()
    {
         return new Date(End_Date_And_Time);
    }//end getEndDateAndTimeAsDate method


    /**
     * public void setEndDateAndTimeAsDate(Date value) sets the value 
     * of the End_Date_And_Time field
     * @param date
     **/
    public void setEndDateAndTimeAsDate(Date date)
    {
         End_Date_And_Time = date.getTime();
    }//end setEndDateAndTimeAsDate method

    
    /**
     * public Date getStartDateAndTimeAsLong() returns the value of the 
     * Start_Date_And_Time field as a long
     * @return long
     **/
    public long getStartDateAndTimeAsLong()
    {
         return Start_Date_And_Time;
    }//end getStartDateAndTimeAsLong method


    /**
     * public void setStartDateAndTimeAsLong(long date) sets the value 
     * of the Start_Date_And_Time field
     * @param date
     **/
    public void setStartDateAndTimeAsLong(long date)
    {
         Start_Date_And_Time = date;
    }//end setStartDateAndTimeAsLong method

    /**
     * public Date getEndDateAndTimeAsLong() returns the value of the 
     * End_Date_And_Time field as a long
     * @return long
     **/
    public long getEndDateAndTimeAsLong()
    {
         return End_Date_And_Time;
    }//end getEndDateAndTimeAsLong method


    /**
     * public void setEndDateAndTimeAsLong(long date) sets the value 
     * of the End_Date_And_Time field
     * @param date
     **/
    public void setEndDateAndTimeAsLong(long date)
    {
         End_Date_And_Time = date;
    }//end setEndDateAndTimeAsLong method


    /**
     * public int getOpaqueFieldSize() returns the value of the 
     * Opaque_Field_Size field as a long
     * @return int
     **/
    public int getOpaqueFieldSize()
    {
         return Opaque_Field_Size;
    }//end getOpaqueFieldSize method


    /**
     * public void setOpaqueFieldSize(int value) sets the value 
     * of the Opaque_Field_Size field
     * @param value
     **/
    public void setOpaqueFieldSize(int value)
    {
         Opaque_Field_Size = value;
    }//end setOpaqueFieldSize method


    /**
     * public String getVoucherID() gets the value 
     * of the Voucher_ID field
     * @return byte[]
     **/
    public byte[] getVoucherID()
    {
        return Voucher_ID;
    }//end getVoucherID method


    /**
     * public void setVoucherID(String id) sets the value 
     * of the Voucher_ID field and calls setVoucherIDSize()
     * with the length of the new value passed in
     * @param id
     **/
    public void setVoucherID(byte[] id)
    {
        Voucher_ID = id;
        setVoucherIDSize((short) id.length);
    }//end setVoucherID method

    
    /**
     * public String getVoucheeID() gets the value 
     * of the Vouchee_ID field
     * @return byte[]
     **/
    public byte[] getVoucheeID()
    {
        return Vouchee_ID;
    }//end getVoucheeID method


    /**
     * public void setVoucheeID(String id) sets the value 
     * of the Vouchee_ID field and calls setVoucheeIDSize()
     * with the length of the new value passed in
     * @param id
     **/
    public void setVoucheeID(byte[] id)
    {
        Vouchee_ID = id;
        setVoucheeIDSize((short) id.length);
    }//end setVoucheeID method

    
    /**
     * public String getOpaqueField() gets the value 
     * of the Opaque_Field field
     * @return byte[]
     **/
    public byte[] getOpaqueField()
    {
        return Opaque_Field;
    }//end getOpaqueField method


    /**
     * public void setOpaqueField(String field) sets the value 
     * of the Opaque_Field field and calls setOpaqueFieldSize()
     * with the length of the new value passed in
     * @param field
     **/
    public void setOpaqueField(byte[] field)
    {
        Opaque_Field = field;
        setOpaqueFieldSize(field.length);
    }//end setOpaqueField method
    
    
    /**
     * public byte[] getSubField(byte code)
     * This function will look up the subfield with type "code" and
     * will return the contents of that subfield without changing
     * the Opaque_Field.  If the subfield is found and an extended
     * subfield type is found to immediately follow, the extended
     * contents will be attached at the end of this subfield's data.
     * 
     * If the code is not found, then null is returned
     * @param code
     * @return byte[]
     */
    public byte[] getSubField(byte code)
    {
    	int len = getOpaqueFieldSize();
		byte[] opaque_field = getOpaqueField();
		int index = 0, done = 0;
		byte[] subfield = null; 
		
		//This while loop parses through the opaque field to
		//segregate the subfield from the rest of the opaque
		//subfields
		while(done == 0 && index < len)
		{
			if(opaque_field[index] == code)//found subfield
			{
				short subfield_length = (short) (opaque_field[index + 1] & 0x00FF);
				subfield = new byte[subfield_length];
				System.arraycopy(opaque_field, index + 2, 
						subfield, 0, subfield_length);	
				while((index + subfield_length + 2) < len &&
						opaque_field[index + subfield_length + 2] 
				                   == VoucherOptions.EXTENDED)
				{
					index += subfield_length + 2;
					byte[] temp = new byte[subfield.length];
					System.arraycopy(subfield, 0, 
							temp, 0, subfield.length); //copy subfield into temp
					subfield_length = (short) (opaque_field[index + 1] & 0x00FF);
					subfield = new byte[temp.length + subfield_length]; //expand
                    System.arraycopy(temp, 0, subfield, 0, temp.length);
                    System.arraycopy(opaque_field, index + 2, 
                            subfield, temp.length, subfield_length);
				}
				done = 1;
			}//end if
			else //skip this subfield
			{
				index += 2 + (short) (opaque_field[index + 1] & 0x00FF); 				
			}//end else
		}//end while
		if(done == 0) //not found
		{
            if(Debug.on) Debug.println("Could not find subfield with type " + code);
			return null;
		}
        if(Debug.on) Debug.print(4,"Found subfield of type " + code + " with value: ");
    	printBytes(subfield);
		return subfield;
    }//end getSubField method
    
    
    /**
     * public byte[] extractSubField(byte code)
     * This function will look up the subfield with type "code" and
     * will return the contents of that subfield as well as remove
     * the subfield from the Opaque_Field.  If the subfield is found and an extended
     * subfield type is found to immediately follow, the extended
     * contents will be attached at the end of this subfield's data.
     * 
     * If the code is not found, then null is returned
     * @param code
     * @return byte[]
     */
    public byte[] extractSubField(byte code)
    {
    	int len = getOpaqueFieldSize();
		byte[] opaque_field = getOpaqueField();
        if(Debug.on) Debug.print(4,"Opaque_Field before extract: ");
		printBytes(opaque_field);
		int index = 0, done = 0;
		byte[] subfield = null; 
		short subfield_length = 0;
        int total_length = 0;
        int start_index = 0;
		
		//This while loop parses through the opaque field to
		//segregate the subfield from the rest of the opaque
		//subfields
		while(done == 0 && index < len)
		{
			if(opaque_field[index] == code)//found subfield
			{
				subfield_length = (short) (opaque_field[index + 1] & 0x00FF);
				subfield = new byte[subfield_length];
				System.arraycopy(opaque_field, index + 2, 
						subfield, 0, subfield_length);
                total_length = subfield_length;
                start_index = index;
				while((index + subfield_length + 2) < len &&
						opaque_field[index + subfield_length + 2] 
				                   == VoucherOptions.EXTENDED)
				{
					index += subfield_length + 2;
					byte[] temp = new byte[subfield.length];
					System.arraycopy(subfield, 0, 
							temp, 0, subfield.length); //copy subfield into temp
					subfield_length = (short) (opaque_field[index + 1] & 0x00FF);
					subfield = new byte[temp.length + subfield_length]; //expand
					System.arraycopy(temp, 0, subfield, 0, temp.length);
                    System.arraycopy(opaque_field, index + 2, 
							subfield, temp.length, subfield_length);
                    total_length += subfield_length + 2;
				}
				done = 1;
			}//end if
			else //skip this subfield
			{
				index += 2 + (short) (opaque_field[index + 1] & 0x00FF); 				
			}//end else
		}//end while
		if(done == 0) //not found
		{
            if(Debug.on) Debug.println("Could not find subfield with type " + code);
			return null;
		}
		//byte[] copy = new byte[len - subfield_length - 2];
        byte[] copy = new byte[len - total_length - 2];
		//System.arraycopy(opaque_field, 0, copy, 0, index);
        System.arraycopy(opaque_field, 0, copy, 0, start_index);
		/*System.arraycopy(opaque_field, index + subfield_length + 2, 
				copy, index, copy.length - index);*/
        if(index + subfield_length + 2 < len)
            System.arraycopy(opaque_field, index + subfield_length + 2, 
                copy, start_index, len - index - subfield_length - 2);
		setOpaqueField(copy);
        if(Debug.on) Debug.print(4,"Extracted subfield of type " + code + " with value: ");
    	printBytes(subfield);
		return subfield;
    }//end extractSubField method
    
    
    /**
     * public void appendSubField(byte code, byte[] value)
     * This method will append the subfield with type "code" and
     * value "value" to the end of Opaque_Field.
     * @param code
     * @param value
     */
    public void appendSubField(byte code, byte[] value)
    {
    	if(value == null)//in case of only appending field code
    	{
    		value = new byte[0];
    	}
        if(Debug.on) Debug.print(4,"Appending subfield of type " + code + " with value: ");
    	printBytes(value);
    	if(value.length > 255)
    	{
    		int index = 0;
    		appendSubField(code, subArray(value, index, 255));
    		index = 255;
    		while(index < value.length)
    		{
    			appendSubField(VoucherOptions.EXTENDED, 
    					subArray(value, index, 255));
    			index += 255;
    		}
    	}
    	else
    	{
	    	byte[] sub = new byte[2 + value.length];
			sub[0] = code;
			sub[1] = (byte) value.length;
			System.arraycopy(value, 0, sub, 2, value.length);
	    	byte[] data = getOpaqueField();		
			byte[] res = new byte[data.length + sub.length];
			System.arraycopy(data, 0, res, 0, data.length);
			System.arraycopy(sub, 0, res, data.length, sub.length);
			setOpaqueField(res);
    	}
    }//end appendSubField method
    
    
    /**
     * public byte[] getData() gets the value of all fields 
     * of this voucher concatenated together and returned as
     * a byte array.
     * @return byte[]
     **/
    public byte[] getData()
    {
    	ByteArrayOutputStream byte_out = new ByteArrayOutputStream ();
    	DataOutputStream data_out = new DataOutputStream (byte_out);
    	try
		{
	    	data_out.writeShort(getType());
	    	data_out.writeShort(getVersion());
	    	data_out.writeShort(getVoucherIDSize());
	    	data_out.writeShort(getVoucheeIDSize());
	    	data_out.writeLong(getStartDateAndTimeAsLong());
	    	data_out.writeLong(getEndDateAndTimeAsLong());
	    	data_out.writeInt(getOpaqueFieldSize());
	    	data_out.write(getVoucherID(), 0, getVoucherIDSize());
	    	data_out.write(getVoucheeID(), 0, getVoucheeIDSize());
	    	data_out.write(getOpaqueField(), 0, getOpaqueFieldSize());
	    	
			byte_out.close();
			data_out.close();
		}catch(IOException io)
		{
            if(Debug.on) Debug.println("IOException getData "+ io);
		}//end catch
		catch(Exception e)
		{
            if(Debug.on) Debug.println("Exception getData " + e);
		}		
    	return byte_out.toByteArray();
    }//end getData method
    
    
    /**
     * public void setData(byte[] data) sets the values 
     * of the fields for the Voucher
     * @param data
     **/
    public void setData(byte[] data)
	{
    	ByteArrayInputStream byte_in = new ByteArrayInputStream (data);
    	DataInputStream data_in = new DataInputStream (byte_in);
    	try
		{
	    	setType(data_in.readShort());
	    	
	    	setVersion(data_in.readShort());

	    	setVoucherIDSize(data_in.readShort());

	    	setVoucheeIDSize(data_in.readShort());

	    	setStartDateAndTimeAsLong(data_in.readLong());

	    	setEndDateAndTimeAsLong(data_in.readLong());

	    	setOpaqueFieldSize(data_in.readInt());
	    	
	    	byte[] b = new byte[Voucher_ID_Size];
	    	data_in.read(b);

	    	setVoucherID(b);
	    	b = new byte[Vouchee_ID_Size];
	    	data_in.read(b);
	    	setVoucheeID(b);
	    	b = new byte[data.length - 28 - Voucher_ID_Size - Vouchee_ID_Size];
	    	data_in.read(b);

	    	setOpaqueField(b);
	    	
	    	byte_in.close();
			data_in.close();
		}catch(IOException io)
		{
            if(Debug.on) Debug.println("IOException setData "+ io);
		}//end catch
		catch(Exception e)
		{
            if(Debug.on) Debug.println("Exception setData " + e);
		}
		
	}//end setData method
    
    
    /**
     * Method will print byte data in formatted style
	 **/
    public void printData()
    {
    	byte[] data = this.getData();
//    	System.out.println("\n\n");
    	for(int a = 0; a < data.length; a++)
    	{
    		if(a % 4 == 3)
    		{
                if(Debug.on) Debug.print(null,4,data[a] + "",false,false);
    		}//end if
    		else
    		{
                if(Debug.on) Debug.print(null,4,data[a] + " ",false,false);
    		}//end else
    	}//end for
    }//end printData method
    
    
   /**
    * Print fields
    **/ 
    public void printFields()
    {
//    	if(Debug.on) Debug.println("\n\n");
        if(Debug.on) Debug.println("Type: " + getType());
        if(Debug.on) Debug.println("Version: " + getVersion());
        if(Debug.on) Debug.println("Voucher_ID_Size: " + getVoucherIDSize());
        if(Debug.on) Debug.println("Voucher_ID: " + getVoucherID());
        if(Debug.on) Debug.println("Vouchee_ID_Size: " + getVoucheeIDSize());
        if(Debug.on) Debug.println("Vouchee_ID: " + getVoucheeID());
        if(Debug.on) Debug.println("Start: " + getStartDateAndTimeAsLong());
        if(Debug.on) Debug.println("End: " + getEndDateAndTimeAsLong());
        if(Debug.on) Debug.println("Opaque_Size: " + getOpaqueFieldSize());
        if(Debug.on) Debug.println("Opaque_Field: " + getOpaqueField());
    }//end printFields method
    
    
    /**
     * A helper function used to verify byte array contents
     * @param value
     **/
    static void printBytes(byte[] value)
    {
    	for(int a = 0; a < value.length; a++)
    	{
            if(Debug.on) Debug.print(null,4,value[a] + ",",false,false);
    	}//end for
        if(Debug.on) Debug.println(4,"");
    }//end printBytes method
    
    
    /**
     * Handles the fingerprint of the voucher
     * @return byte[]
     **/ 
	private byte[] digest()
	{
		byte[] data = getData();
		byte[] digest = new byte[0];
		try
		{
			MessageDigest md = MessageDigest.getInstance("MD5");
			md.update(data);
			digest = md.digest();
            if(Debug.on) Debug.print(4,"created digest:");
			Voucher.printBytes(digest);
		}
		catch(NoSuchAlgorithmException nsae)
		{
            if(Debug.on) Debug.println("digest error: " + nsae);
		}
		catch(Exception e)
		{
            if(Debug.on) Debug.println("digest error: " + e);
		}
		return digest;
		
	}//end digest function
	
	
	/**
	 * Takes a key and calls digest() to get a value to sign.
	 * Signed digest is then appended to the end of the Opaque_Field
	 * @param key
	 **/ 
	public void sign(PrivateKey key)
	{
		try
		{
			byte[] digest = digest();
			Signature s = Signature.getInstance("MD5withRSA");
			s.initSign(key);
			s.update(digest);              // Data to sign; can throw SignatureException			
			byte[] signature = s.sign();
			
            if(Debug.on) Debug.print(4,"Signed digest: ");
			printBytes(signature);
			
			appendSubField((byte) VoucherOptions.SIGNATURE, signature);
		}catch(SignatureException se)
		{
            if(Debug.on) Debug.println("In sign(): " + se);
		}
		catch(Exception e)
		{
            if(Debug.on) Debug.println("In sign(): " + e);
		}
	}//end sign method
	
	
	/**
	 * Takes a key and verifies signature as well as digest value.
	 * Returns True if verification succeeds.  Returns false otherwise.
	 * @param key
	 * @return boolean
	 **/
	public boolean verify(PublicKey key)
	{
		boolean check = false;
		try
		{
			Signature s = Signature.getInstance("MD5withRSA"); // Or some other algorithm
			s.initVerify(key);                            // Setup for verification
			
			byte[] signature = extractSubField((byte) VoucherOptions.SIGNATURE);
			if(signature == null)
			{
                if(Debug.on) Debug.println("This Voucher was not signed. It cannot be verified");
				return false;		
			}
			byte[] data = digest();
			
			s.update(data);                               // Specify signed data
			check = s.verify(signature);       // Verify signature data
		}catch(SignatureException se)
		{
            if(Debug.on) Debug.println("In verify(): " + se);
		}
		catch(Exception e)
		{
            if(Debug.on) Debug.println("In verify(): " + e);
		}
		if(check == true)
		{
            if(Debug.on) Debug.println("Voucher Verification Succeeded.\n");
		}//end if
		else
		{
            if(Debug.on) Debug.println("Voucher Verification Failed.");
		}//end else
		return check;
	}//end verify method
	
	/*
	 * gets the rights and permissions for this voucher
	 * @return byte[]
	 */
	public byte[] getRights()
	{
		byte[] field = getSubField(VoucherOptions.FULL_RIGHTS);
		if(field != null)
		{
			field = new byte[1];
			field[0] = VoucherOptions.FULL_RIGHTS;
            if(Debug.on) Debug.println("This Voucher Grants Full Rights");
		}
		else
		{
			field = getSubField(VoucherOptions.RIGHTS);
			if(field == null)
			{
                if(Debug.on) Debug.println("This Voucher Grants No Rights");
			}
		}
		return (field);
	}
	
	/*
	 * toBytes method for long
	 * @param i
	 * @return byte[]
	 */
	public byte[] toBytes(long i)
	{
		byte[] arr = new byte[4];
		for(int x = 7; x > -1; x--)
		{
			arr[x] = (byte) (i & 0xFF);
			i >>= 8;
		}
		return arr;	
	}//end toBytes method for long
	
	/*
	 * toInt method takes a byte array and returns
	 * long equivalent
	 * @param arr
	 * @return long
	 */
	public long toLong(byte[] arr)
	{
		if(arr == null)
			return (long) 0;
		long i = 0;
		for(int x = 0; x < 8; x++)
		{
			i += arr[x];
			i <<= 8;
		}
		return i;
	}//end toLong method
	
	/*
	 * toBytes method for int
	 * @param i
	 * @return byte[]
	 */
	public byte[] toBytes(int i)
	{
		byte[] arr = new byte[4];
		for(int x = 3; x > -1; x--)
		{
			arr[x] = (byte) (i & 0xFF);
			i >>= 8;
		}
		return arr;	
	}//end toBytes method for int
	
	/*
	 * toInt method takes a byte array and returns
	 * int equivalent
	 * @param arr
	 * @return int
	 */
	public int toInt(byte[] arr)
	{
		if(arr == null)
			return 0;
		int i = 0, x;
		for(x = 0; x < 3; x++)
		{
			i += arr[x];
			i <<= 8;
		}
		i += arr[x];
		return i;
	}//end toInt method
	
	/*
	 * toBytes method for short
	 * @param i
	 * @return byte[]
	 */
	public byte[] toBytes(short i)
	{
		byte[] arr = new byte[4];
		for(int x = 1; x > -1; x--)
		{
			arr[x] = (byte) (i & 0xFF);
			i >>= 8;
		}
		return arr;	
	}//end toBytes method for short
	
	/*
	 * toInt method takes a byte array and returns
	 * short equivalent
	 * @param arr
	 * @return short
	 */
	public short toShort(byte[] arr)
	{
		if(arr == null)
			return (short) 0;
		short i = 0;
		for(int x = 0; x < 2; x++)
		{
			i += arr[x];
			i <<= 8;
		}
		return i;
	}//end toShort method
	
	/*
	 * subArray method returns byte array of length bytes, in
	 * arr, starting at index
	 * @param arr
	 * @param index
	 * @param length
	 * @return byte[]
	 */
	public byte[] subArray(byte[] arr, int index, int length)
	{
		if(index >= arr.length)
			return null;
		if(index + length > arr.length)
			length = arr.length - index;
		byte[] temp = new byte[length];
		System.arraycopy(arr, index, temp, 0, length);
		return temp;
	}//end subArray method
}//end Voucher class
