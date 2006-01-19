package panoply.vouchers;
//import java.util.*;
import java.io.*;
import java.util.*;
import java.security.*;
import java.security.cert.X509Certificate;


//import javax.crypto.*;

public class Sphere
{
	private static String ID;
	private static int signlen;
	
	/**
	 * An example method to represent how a vote could be made as long as
	 * signatures will be the same length.
	 * @param ID
	 * @param key
	 * @return byte[]
	 */
	private static byte[] makeVote(String ID, PrivateKey key)
	{
		byte[] vote = null;
		try
		{
			Signature s = Signature.getInstance("MD5withRSA");
			s.initSign(key);
			s.update(ID.getBytes());
			byte[] signature = s.sign();
			signlen = signature.length;

			vote = new byte[ID.length() + signlen];
			System.arraycopy(ID.getBytes(), 0, vote, 0, ID.length());
			System.arraycopy(signature, 0, vote, ID.length(), signlen);
		}catch(Exception e)
		{
			System.out.println("In makeVote(): " + e);
		}
		return vote;
	}//end makeVote method
	
	/**
	 * An example method to represent how a vote could be checked assuming
	 * the signatures are the same length.
	 * @param key
	 * @param vote
	 * @return boolean
	 */
	private static boolean checkVote(PublicKey key, byte[] vote)
	{
		boolean check = false;
		if(vote == null)
		{
			System.out.println("Insufficient Number of Votes");
			return check;
		}
		try
		{
			Signature s = Signature.getInstance("MD5withRSA"); // Or some other algorithm
			s.initVerify(key);                            // Setup for verification
			
			s.update(subArray(vote, 0, vote.length - signlen));                               // Specify signed data
			check = s.verify(subArray(vote, vote.length - signlen, signlen));       // Verify signature data
		}catch(Exception e)
		{
			System.out.println("In checkVote(): " + e);
		}
		return check;
	}//end checkVote method
	
	/**
	 * A static copy of the Voucher method subArray()
	 * @param arr
	 * @param index
	 * @param length
	 * @return byte[]
	 */
	public static byte[] subArray(byte[] arr, int index, int length)
	{
		if(index >= arr.length)
			return null;
		if(index + length > arr.length)
			length = arr.length - index;
		byte[] temp = new byte[length];
		System.arraycopy(arr, index, temp, 0, length);
		return temp;
	}//end subArray method
	
	/**
	 * Main method
	 * @param args
	 */
	public static void main(String args[])
	{
		if(args.length != 7)
		{
			System.out.println("java Sphere SPHERE_ALIAS CLIENT_ALIAS (lserver | sserver | oserver)" +
					" KEYSTORE_FILE KEYSTORE_PASS TRUSTSTORE_FILE TRUSTSTORE_PASS");
			System.exit(0);
		}
		ID = new String(args[0]); //set ID of this sphere
		try
		{
			KeyStore keystore = KeyStore.getInstance(KeyStore.getDefaultType());
		    keystore.load(new BufferedInputStream(new FileInputStream(args[3])), args[4].toCharArray());
		    
		    KeyStore truststore = KeyStore.getInstance(KeyStore.getDefaultType());
		    truststore.load(new BufferedInputStream(new FileInputStream(args[5])), args[6].toCharArray());
		    
			if(args[2].equals("lserver")) //LocationVoucher Demo
			{
				while(true)
				{
					PrivateKey key = (PrivateKey) keystore.getKey(args[0], args[4].toCharArray());
					java.security.cert.Certificate cert[] = keystore.getCertificateChain(args[0]);
					PublicKey publickey = cert[0].getPublicKey();  // Get the public key from it
                    LocationVoucher lv = new LocationVoucher(args[0], args[1]);
					System.out.println("**Location Voucher Created");
					lv.sign(key);
                    lv.getSubField(VoucherOptions.SIGNATURE);
					if(lv.verify(publickey))
					{
						System.out.println("Voucher Verification Succeeded.\n");
					}//end if
					else
					{
						System.out.println("Voucher Verification Failed.");
					}//end else
					System.out.println("Getting Location Voucher Rights");
					byte[] rights = lv.getRights();
					System.out.println("This Voucher Grants " + new String(rights));
					System.exit(0);
				}//end while forever
			}
			else if(args[2].equals("sserver")) //SocialVoucher Demo
			{
				while(true)
				{
					PrivateKey key = (PrivateKey) keystore.getKey(args[0], args[4].toCharArray());
					java.security.cert.Certificate cert = keystore.getCertificate(args[0]);
					PublicKey publickey = cert.getPublicKey();  // Get the public key from it
					SocialVoucher sv = new SocialVoucher(args[0], args[1]);
					System.out.println("**Social Voucher Created");
					sv.addVote(makeVote(ID, key));
					if(new Random().nextBoolean())
						sv.addVote(makeVote(ID, key));
					sv.setNumVotes(2);
					System.out.println("2 Votes added");
					sv.sign(key);
					System.out.println("**Social Voucher Signed");
					if(sv.verify(publickey))
					{
						System.out.println("Voucher Verification Succeeded.\n");
					}//end if
					else
					{
						System.out.println("Voucher Verification Failed.");
					}//end else
					System.out.println("**Verifying Votes");
					int numvotes = sv.getNumVotes();
					if(numvotes < 0)
					{
						System.out.println("No NumVotes Subfield Exists");
						System.exit(0);
					}
					System.out.println("Checking " + numvotes + " Votes");					
					boolean check = true;
					
					for(int a = 0; a < numvotes; a++)
					{
						if(!checkVote(publickey, sv.getVote()))
							check = false;
					}
					if(check)
					{
						System.out.println("Votes Verified");
					}
					else
					{
						System.out.println("Vote Verification Failed");
					}
					System.exit(0);
				}//end while forever
			}
			else if(args[2].equals("oserver")) //OtherVoucher Demo (does nothing currently)
			{
				while(true)
				{
					PrivateKey key = (PrivateKey) keystore.getKey(args[0], args[4].toCharArray());
					java.security.cert.Certificate cert = keystore.getCertificate(args[0]);
					PublicKey publickey = cert.getPublicKey();  // Get the public key from it
					OtherVoucher ov = new OtherVoucher(args[0], args[1]);
					ov.sign(key);
					if(ov.verify(publickey))
					{
						System.out.println("Voucher Verification Succeeded.\n");
					}//end if
					else
					{
						System.out.println("Voucher Verification Failed.");
					}//end else
					System.exit(0);
				}//end while forever
			}
			else if(args[2].equals("client"))
			{
				while(true)
				{
					System.exit(0);
				}//end while forever
			}
		}catch(KeyStoreException kse)
		{
			System.out.println("in Sphere:" + kse);
		}//end catch
		catch(Exception e)
		{
			System.out.println("in Sphere:" + e);
		}//catch
	}//end main function
	
}//end Sphere class