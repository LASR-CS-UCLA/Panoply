package panoply.security.llse.daemon;

import javax.crypto.*;
import javax.crypto.interfaces.*;
import javax.crypto.spec.*;
import java.io.*;
import java.security.*;
import java.security.spec.*;
import java.util.*;
import panoply.security.llse.util.*;

/**
 * LLSEDaemon.java
 * @author Glenn Glazer
 * <p>
 * LLSEDaemon is the daemon process which runs as both client and server in
 * the Location Limited Sideband Enrollment Protocol.  In its most basic form,
 * the daemon senses the insertion of a USB drive, checks the files in protocol
 * directory to determine which phase of the protocol it is in, performs the phase
 * computation and writes and deletes any files to the drive that the phase requires.
 * <p>
 * The four phases are:
 * <ul>
 * <li> Setup phase 0: runs once at program start, verifies OS, chooses DH params, creates private nonce key
 * <li> Alice phase 1: Generates DH key half, writes PK and nonce to drive and stores in keychains, 
 *                     sends wireless data and starts timeout. Corresponds to initProto()
 * <li> Bob phase 2: Reads phase 1 files, computes second half of DH keys, writes PK and new wireless to drive.
 *                   Corresponds to sendResponse()
 * <li> Alice Phase 3: Reads PK, verifies nonce, decrypts wireless info and wipes protocol dir on drive.
 *                     Corresponds to gotResponse()
 * </ul
 * <p>
 * In all cases, the response to cryptographic errors is to wipe the protocol directory on the USB drive.  Likewise, this
 * is both the start and end state of the drive with respect to the protocol, so the execution is idempotent with respect
 * to files on the drive and can be executed repeatedly with the same drive and same or different players.
 * <p>
 * As the same code instance can be both client and server, anyone running it can be both Alice and Bob simultaneously in
 * different exchanges and any Alice can keep multiple Bobs separate by using the randomly generated nonce as a 
 * temporary session key.  These nonces are used as keys into hashmaps to construct temporary keyrings.
 * <p>
 * This code uses strong encryption and may be subject to export restrictions.
 * <p>
 * Created on May 30, 2005, 10:21 AM
 */
public class LLSEDaemon {

    
    /**
     * Creates a new instance of LLSEServer
     */
    public LLSEDaemon() {
    }
    
    /**
     * Main
     * @param args Not used.  Runtime params are taken from the properties file
     */
    public static void main(String[] args) {
        boolean success = true;
        boolean wirelessOverride=true;
        boolean DEBUG = false;
        
        Cipher deCypher = null; 
        Cipher enCypher = null;        

        File mount;
        File ourDir;        
        
        //flag value meaning no timeout.  If set to a positive value, this is in milliseconds
        int timeout = -1;
        
        //Assume I've run the protocol with many people, how does SoI
        //know which key to use?  We use the following maps to distiguish
        //establishing a form of identity
        //
        //keyring maps
        //key: my pub key, value: shared key
        Map<String, KeyAgreement> validInKeys = new HashMap<String, KeyAgreement>();
        //key: their pub key, value: shared key
        Map<String, KeyAgreement> validOutKeys = new HashMap<String, KeyAgreement>();
        //tables to store keys keyed to nonce values
        //have to store these as strings because HashMap needs a reference
        //and there is no wrapper class for byte[]
        Map<Integer, KeyAgreement> validKeyAgs = new HashMap<Integer, KeyAgreement>();
        Map<Integer, String> validPubKeys = new HashMap<Integer, String>();
        Map<Integer, Timer> transactionTimer = new HashMap<Integer, Timer>();
        
        Properties properties = new Properties();

        //DH setup vars, 256 is a low default, but settable in properties file
        //This can go all the way up to 1024, however at that level, genParam takes forever
        int dhBits = 256;
        SecretKeySpec nonceKeySpec = null;
        DHParameterSpec dhSpec = null;
        
        String fileSep = System.getProperty("file.separator");
        String[] ls;
        final String wDir = "LLSE";
        String wirelessTmp = null;        

        USBEvent ue = new USBEvent("no_event");
        USBAdapter ua = new USBAdapter(ue);
        
        //I/O variables
        char retn;
        boolean ret;

        //mandate that the properties file be in the same directory as the program
        //you could parameterize this in args[], but it is getting silly
        try {
            System.out.println(System.currentTimeMillis()+": Beginning Setup.");
            FileInputStream fis = new FileInputStream(System.getProperty("user.dir")+fileSep+"LLSE.properties");
            properties.load(fis);
        } catch (FileNotFoundException fnfe) {
            System.err.println("Can't find config file.");
            System.err.println("Defaulting to no timeout, /tmp/wireless and no override.");
            properties=null;
        } catch (IOException ioe) {
            System.err.println("Can't read config file.");
            System.err.println("Defaulting to no timeout, /tmp/wireless and no override.");
            properties=null;
        } 
        
        if(properties != null) {
            String check = properties.getProperty("timeout");
            if(check != null) {
                timeout = Integer.parseInt(check);
            }
            check = properties.getProperty("wireless.data");
            if(check != null) {
                wirelessTmp = check;
            }
            check = properties.getProperty("wireless.override");
            if(check != null) {
                wirelessOverride = Boolean.parseBoolean(check);
            }
            check = properties.getProperty("debug");
            if(check != null) {
                DEBUG = Boolean.parseBoolean(check);
            }
            check = properties.getProperty("DHbits");
            if(check != null) {
                dhBits = Integer.parseInt(check);
            }
        }
        
        //all of the non-File vars have defaults set when initialized
        //wirelessTmp takes a little more work, as we want to verify 
        //that the default file exists.
        if(wirelessTmp == null) {
            //discover temp dir
            try {
                File temp = File.createTempFile("temp", null);
                String tempBase = temp.getParent()+fileSep;
                temp.delete();
                //default search location is a file called wireless in the temp dir
                //e.g., /tmp/wireless on Solaris
                wirelessTmp = tempBase+"wireless";
                File test = new File(wirelessTmp);
                if (! test.exists()) {
                    System.out.println("Can't find wireless data at "+wirelessTmp);
                    System.exit(-1);
                }
            } catch (IOException ioe) {
                System.err.println("Can't read wireless data file at "+wirelessTmp);
                System.err.println(ioe.getMessage());
                ioe.printStackTrace();
                System.exit(-1);
            }
        }
         
        if(ua.getPrefix() == null) {
            System.out.println(System.currentTimeMillis()+": Unsupported OS"+ua.getOS());
            System.exit(-1);
        } else {
            System.out.println(System.currentTimeMillis()+": Supported OS: "+ua.getOS());
        }
        
        //make a private symmetric key for encrypting and decrypting nonce
        //begin key gen incantations for DES secret key
        try {
            System.out.println(System.currentTimeMillis()+": Generating symmetric key for nonce ciphers.");
            KeyGenerator nonceKG = KeyGenerator.getInstance("DES");
            SecretKey nonceKey = nonceKG.generateKey();
            byte [] encNonceKey = nonceKey.getEncoded();
            nonceKeySpec = new SecretKeySpec(encNonceKey, "DES");
            System.out.println(System.currentTimeMillis()+": Symmetric key generation complete.");
        } catch (NoSuchAlgorithmException nsae) {
            //from KG.getInstance
            System.err.println("Bad Java configuration, can't find DES.  Check java.security file.");
            System.err.println(nsae.getMessage());
            nsae.printStackTrace();
        }
        
        //now set up the ciphers to do the work
        try {
            System.out.println(System.currentTimeMillis()+": Generating nonce ciphers.");
            enCypher = Cipher.getInstance("DES/ECB/PKCS5Padding");
            deCypher = Cipher.getInstance("DES/ECB/PKCS5Padding");
            enCypher.init(Cipher.ENCRYPT_MODE, nonceKeySpec);
            deCypher.init(Cipher.DECRYPT_MODE, nonceKeySpec);
            System.out.println(System.currentTimeMillis()+": Nonce cipher generation complete.");            
        } catch (NoSuchAlgorithmException nsae) {
            //all of these are from Cipher.getInstance
            System.err.println("Bad Java configuration, can't find DES.  Check java.security file.");
            System.err.println(nsae.getMessage());
            nsae.printStackTrace();
        } catch (InvalidKeyException ike) {
            System.err.println("Bad Java configuration, can't find DES with ECB and PKCS5.");
            System.err.println(ike.getMessage());
            ike.printStackTrace();
        }  catch (NoSuchPaddingException nspe) {
            System.err.println("Bad Java configuration, can't find PKCS5 padding.");
            System.err.println(nspe.getMessage());
            nspe.printStackTrace();
        }
        
        //sets up DH object, including modulus and generator
        try {
            System.out.println (System.currentTimeMillis()+": Generating my initial DH params.");
            AlgorithmParameterGenerator apg = AlgorithmParameterGenerator.getInstance("DH");
            System.out.println (System.currentTimeMillis()+": getInstance done");
            apg.init(dhBits);
            System.out.println (System.currentTimeMillis()+": init done.");
            AlgorithmParameters ap = apg.generateParameters();
            System.out.println (System.currentTimeMillis()+": genParam done.");
            dhSpec = (DHParameterSpec) ap.getParameterSpec(DHParameterSpec.class);
            System.out.println(System.currentTimeMillis()+": Initial DH generation complete.");
        } catch (NoSuchAlgorithmException nsae) {
            System.err.println("Crypto provider does not recognize this algorithm.");
            System.err.println(nsae.getMessage());
            nsae.printStackTrace(); 
        } catch (IllegalArgumentException iae) {
            System.err.println("Null algorithm.");
            System.err.println(iae.getMessage());
            iae.printStackTrace();             
        } catch (InvalidParameterSpecException ipse) {
            System.err.println("DHParam spec not recognized by AlgorithmParameters.");
            System.err.println(ipse.getMessage());
            ipse.printStackTrace();             
        }
        
        //start the adapter thread to detect changes in USB mount state
        ua.start();
        System.out.println(System.currentTimeMillis()+": Setup complete.");
        waitMsg("Safe to insert USB drive.  Press space and return when done.");
        
        while (true) {
            success = true;
                if (ue.getState()==1) {
					System.out.println("Getting mount point for usb: " + ue.getMntPoint());
                    mount = new File (ue.getMntPoint());
                    //using our own directory for protocol messages.  This directory will
                    //be emptied after every protocol step, but the remaining contents of the drive will
                    //not be touched.
                    ourDir = new File (new String(mount.getPath()+fileSep+wDir));
                    //test for protocol directory, make it if it doesn't exist
                    //first check to see if mount completed, if not wait out race condition
                    ls = mount.list();
                   
					if (ls.length == 0) {
                        Thread myThread = Thread.currentThread();
                        try {
                            myThread.sleep(500);
                        } catch (InterruptedException ie) { }
                    }   
                    if(! ourDir.exists()) {
                        System.out.println(System.currentTimeMillis()+": Protocol directory does not exist, creating.");
                        try {
                            ourDir.mkdir();
                        } catch (SecurityException se) {
                            System.err.println("Could not write to disk.");
                            System.err.println(se.getMessage());
                            se.printStackTrace();
                        }
                    }                   
                    //determine protocol state, call function to execute that state
                    //any reason for failure wipes the disk. 
                    ls = ourDir.list();                   
                    if (ls == null || ls.length == 0) {
                         success = initProto(ourDir, wirelessTmp, ua, ue, dhSpec, enCypher, validPubKeys, validKeyAgs, timeout, transactionTimer, DEBUG);
                         System.out.println(System.currentTimeMillis()+": init finished "+success);
                        if(! success) {
                            wiper(ourDir);        
                            System.out.println(System.currentTimeMillis()+": Initial Protocol failed.  Press any character and return when done.");
                            ret = true;
                            DataInputStream dis = new DataInputStream(System.in);
                            try {
                                retn = dis.readChar();
                            } catch (IOException ioe) {
                                System.err.println("Cannot read STDIN!");
                                System.err.println(ioe.getMessage());
                                ioe.printStackTrace();
                            }
                        }
                        ourDir=null;
                        waitMsg("Safe to remove USB drive.  Press space and return when done.");
                    }
                    else {
                        
                        //apparently, Solaris and Linux can't agree on case.  Sigh.
                        File sdh = new File(ourDir.getAbsolutePath()+fileSep+"sdh");
                        File SDH = new File(ourDir.getAbsolutePath()+fileSep+"SDH");
                        File cdh = new File(ourDir.getAbsolutePath()+fileSep+"cdh");
                        File CDH = new File(ourDir.getAbsolutePath()+fileSep+"CDH");
                        File no = new File(ourDir.getAbsolutePath()+fileSep+"NO");
                        
                        if (no.exists()) {
                            //this is a trap to keep the daemon from starting the protocol if you just
                            //want to put a disk in and use it.  Alternatively, you could kill the daemon. :(
                        }
                        else if (cdh.exists() || CDH.exists()) {
                            //client init
                            success = sendResponse(ourDir, wirelessOverride, wirelessTmp, ua, ue, validInKeys, validOutKeys, DEBUG);
                            System.out.println(System.currentTimeMillis()+": send finished "+success);
                            if(! success) {
                                wiper(ourDir);
                                System.out.println(System.currentTimeMillis()+": Send Protocol failed.  Press any character and return when done.");
                                ret = true;
                                DataInputStream dis = new DataInputStream(System.in);
                                try {
                                    retn = dis.readChar();
                                } catch (IOException ioe) {
                                    System.err.println("Cannot read STDIN!");
                                    System.err.println(ioe.getMessage());
                                    ioe.printStackTrace();
                                }
                            } 
                            ourDir=null;
                            waitMsg("Safe to remove USB drive.  Press space and return when done.");
                        }
                        else if (sdh.exists() || SDH.exists()) {
                            //server returning
                            success = gotResponse(ourDir, deCypher, ua, ue, validPubKeys, validKeyAgs, validInKeys, validOutKeys, transactionTimer, DEBUG);
                            System.out.println(System.currentTimeMillis()+": recv finished "+success);
                            if(! success) {
                                wiper(ourDir);
                                System.out.println(System.currentTimeMillis()+": Receive Protocol failed.  Press any character and return when done.");
                                ret = true;
                                DataInputStream dis = new DataInputStream(System.in);
                                try {
                                    retn = dis.readChar();
                                } catch (IOException ioe) {
                                    System.err.println("Cannot read STDIN!");
                                    System.err.println(ioe.getMessage());
                                    ioe.printStackTrace();
                                }
                            }  
                            ourDir=null;
                            waitMsg("Safe to remove USB drive.  Press space and return when done.");
                        }
                        else {
                            //error condition
                            System.out.println(System.currentTimeMillis()+": Error: files not received properly.");
                            System.exit(1);
                            wiper(ourDir);
                        }
                    }
                }
        }
    }
       
    //server begins protocol, target is empty
    /**
     * Alice Phase 1: Generates DH key half, writes PK and nonce to drive and stores in keychains, sends wireless data and starts timeout.
     * @param target location of protocol directory on USB Drive
     * @param wd name of wireless data file
     * @param siua USB adapter object
     * @param siue USB Event object
     * @param dhSpec Diffie-Hellman parameters
     * @param enCypher Cipher object for nonces
     * @param pubKeys DH Public Keys
     * @param KeyAgs DH Key Agreement object
     * @param timeout timeout is milliseconds, -1 flags no timeout
     * @param transactionTimer timeout timer object
     * @param DEBUG boolean true turns on debugging info
     * @return boolean success
     */            
    private static boolean initProto (File target, String wd, USBAdapter siua, USBEvent siue, DHParameterSpec dhSpec, Cipher enCypher, Map<Integer, String> pubKeys, Map<Integer, KeyAgreement> KeyAgs, int timeout, Map<Integer,Timer> transactionTimer, boolean DEBUG) {
        String fileSep = System.getProperty("file.separator");
        try {                    
            
            //roll the dice, make a key pair, get public key
            System.out.println(System.currentTimeMillis()+": Generating DH keys.");
            KeyPairGenerator clientKPG = KeyPairGenerator.getInstance("DH");
            clientKPG.initialize(dhSpec);
            KeyPair clientKP = clientKPG.generateKeyPair();           
            byte[] clientPubKey = clientKP.getPublic().getEncoded();
            System.out.println(System.currentTimeMillis()+": Key generation complete.");
            if(DEBUG) {
                System.out.println("DEBUG: Public Key is: "+CryptoUtil.toHexString(clientPubKey));
            }
            
            //Start protocol, initialized with private key
            System.out.println(System.currentTimeMillis()+": Initializing protocol engine.");
            KeyAgreement clientKA = KeyAgreement.getInstance("DH");
            clientKA.init(clientKP.getPrivate());
            System.out.println(System.currentTimeMillis()+": Engine Initialized.");
            
            //create a HELO file <=> client starts protocol
            //include sequence number, collision chance is 1/(2^32), 
            //collision => retry and max 2^32 simultaneous transactions
            System.out.println(System.currentTimeMillis()+": Begin writing protocol data to disk.");           
            SecureRandom sr = new SecureRandom();
            int nonce = sr.nextInt();
            while (KeyAgs.containsKey(nonce)) {
                nonce = sr.nextInt();
            }
            
            try {
                //all nonces encrypted with the same key, not the key used for any shared secrets
                byte [] nonceCrypt = enCypher.doFinal(Integer.toString(nonce).getBytes("UTF-8"));
                File outputFileH = new File(target.getAbsolutePath()+fileSep+"HELO");
                outputFileH.createNewFile();
                FileOutputStream outH = new FileOutputStream(outputFileH);
                outH.write(nonceCrypt);
                outH.close();
            } catch (IllegalBlockSizeException ibse) { 
                //from Cipher.doFinal
                System.err.println("Padding failed, cipher block size incorrect.");
                System.err.println(ibse.getMessage());
                ibse.printStackTrace();
                return false;
            } catch (BadPaddingException bpe) {
                //from Cipher.doFinal
                System.err.println("Padding found, but failed to pad correctly.");
                System.err.println(bpe.getMessage());
                bpe.printStackTrace();
                return false;
            } catch (IOException ioe) {
                System.err.println("Could not write nonce to disk.");
                System.err.println(ioe.getMessage());
                ioe.printStackTrace();
                return false;
            }
                        
            //xfer wireless data to usb disk
            File inputFileW = new File(wd);            
            File outputFileW = new File(target.getAbsolutePath()+fileSep+"WD");
            FileReader inW = new FileReader(inputFileW);
            FileWriter outW = new FileWriter(outputFileW);
            int ch;            
            while ((ch = inW.read()) != -1) {
                outW.write(ch);
            }
            inW.close();
            outW.close();            
           
            //create file "client DH" to put public key into
            File outputFileK = new File(target.getAbsolutePath()+fileSep+"CDH");
            FileOutputStream outK = new FileOutputStream(outputFileK);
            outK.write(clientPubKey);
            System.out.println(System.currentTimeMillis()+": Finished writing protocol data to disk.");
            outK.close();
            
            //update hashmaps
            pubKeys.put(nonce, clientPubKey.toString());
            KeyAgs.put(nonce, clientKA);
            
            //set timeout, how this works is a little inobvious:
            //The TimeoutTask implements TimerTask and the schedule method kicks off the timing count
            //If the timer reaches its limit, it calls the run method of TimeoutTask
            //and the run method of TimeoutTask deletes the map entries for this session as identified
            //by the nonce.  Later, when we check for timeout, we just check for the nonce in the map.
            //If it is still there, then the timeout has not elapsed and we cancel the timeout task.
            //Otherwise, we fail appropriately for timing out.
            //
            //If timeout is negative, put a dummy value in the map, so that later we don't think it has been deleted.
            Timer timer = new Timer();
            if (timeout > -1) {
                transactionTimer.put((Integer)nonce, timer);
                timer.schedule(new TimeoutTask((Object) nonce, pubKeys, KeyAgs, transactionTimer), timeout); 
            } else {
                transactionTimer.put((Integer)nonce, timer);
            }
            
        } catch (NoSuchAlgorithmException nsae) {
            //NoSuchAlgorithmException for APG.getInstance, KPG.getInstance, KA.getInstance
            System.err.println("Bad Java Environment, DH Algorithm not found.");
            System.err.println(nsae.getMessage());
            nsae.printStackTrace();
            return false;
        } catch (InvalidAlgorithmParameterException iape) {
            //InvalidAlgorithmParameterException from AP.generateParams, KPG.initialize
            System.err.println("Bad Java Environment, DH Parameters Not Set Correctly.");
            System.err.println(iape.getMessage());
            iape.printStackTrace();
            return false;
        } catch (InvalidKeyException ike) {
            //InvalidKeyException from KA.init
            System.err.println("Key generation failed, cannot get private key.");
            System.err.println(ike.getMessage());
            ike.printStackTrace(); 
            return false;
        } catch (IOException ioe) {
            //IOException for createnewfile, FileOutputStream.write, FileReader & FileWriter
            System.err.println("File I/O Error writing protocol data to disk.");
            System.err.println(ioe.getMessage());
            ioe.printStackTrace();
            return false;
        }
        
        //courtesy umount
        siua.umount(siue);
        return true;
    }
    
    //other guy has begun the protocol
    //no timeout mechanism as we will never get a response within the LLSE protocol
    /**
     * Bob Phase 2: Reads phase 1 files, computes second half of DH keys, writes PK and new wireless to drive.
     * @param target Location of protocol directory
     * @param wirelessOverride Whether Bob wants to override Alice's wireless info
     * @param wd Bob's wireless info
     * @param ciua USB Adapter object
     * @param ciue USB Event Object
     * @param inKeys Keyring of Bob's keys
     * @param outKeys Keyring of Alice keys
     * @param DEBUG boolean true turns on debugging info
     * @return boolean success
     */
    private static boolean sendResponse (File target, boolean wirelessOverride, String wd, USBAdapter ciua, USBEvent ciue, Map<String, KeyAgreement> inKeys, Map<String, KeyAgreement> outKeys, boolean DEBUG) {
        String fileSep = System.getProperty("file.separator");
        File CDH = new File(target.getAbsolutePath()+fileSep+"CDH");
        File cdh = new File(target.getAbsolutePath()+fileSep+"cdh");
        File WD = new File(target.getAbsolutePath()+fileSep+"WD");
        int ch;
        byte[] theirKey = new byte[2048];
        System.out.println(System.currentTimeMillis()+": Reading incoming protocol data.");
        try {
            //open up the file with the public key in it, read the key
            FileInputStream in = null;
            if(cdh.exists()) {
                in = new FileInputStream(cdh);
            } else if (CDH.exists())  {
                in = new FileInputStream(CDH);
            } else {
                System.out.println(System.currentTimeMillis()+": Can't find cdh file");
                return false;
            }
            in.read(theirKey);
            //copy wireless file if we aren't overriding it with our own
            if(!wirelessOverride) {
                //use a datestamp to produce unique filenames                
                File temp = File.createTempFile("wirelessData", ""+System.currentTimeMillis());
                FileOutputStream out = new FileOutputStream(temp);
                in = new FileInputStream(WD);            
                while ((ch = in.read()) != -1) {
                    out.write(ch);
                }            
                in.close();   
                out.close();
            }
        } catch (IOException ioe) {
            System.err.println("Can't read/write public key or wireless data from files on USB disk.");
            System.err.println(ioe.getMessage());
            ioe.printStackTrace();
            return false;
        }      
        System.out.println(System.currentTimeMillis()+": Received Public Key.");
        if(DEBUG) {
            System.out.println("DEBUG: Received Public Key is: "+CryptoUtil.toHexString(theirKey));   
        }
        
        //remove incoming protocol data
        cdh.delete();
        CDH.delete();
        WD.delete();
        

        try {                    
            //sets up DH object, including modulus and generator
            System.out.println (System.currentTimeMillis()+": Retrieving DH params from key.");
            KeyFactory kf = KeyFactory.getInstance("DH");
            X509EncodedKeySpec xekSpec = new X509EncodedKeySpec(theirKey);
            PublicKey theirPubKey = kf.generatePublic(xekSpec);
            DHParameterSpec dhSpec = ((DHPublicKey) theirPubKey).getParams();
            System.out.println(System.currentTimeMillis()+": DH param retrieval complete.");
            
            //This is the same code as in the init function to generate half of a DH key
            //except now we are generating in response to having received the other half
            //so we will do more work afterwards and not create a nonce
            
            //roll the dice, make a key pair, get public key
            System.out.println(System.currentTimeMillis()+": Generating DH keys.");
            KeyPairGenerator serverKPG = KeyPairGenerator.getInstance("DH");
            serverKPG.initialize(dhSpec);
            KeyPair serverKP = serverKPG.generateKeyPair();           
            byte[] serverPubKey = serverKP.getPublic().getEncoded();
            System.out.println(System.currentTimeMillis()+": Key generation complete.");
            if(DEBUG){
                System.out.println("DEBUG: Server Public Key is: "+CryptoUtil.toHexString(serverPubKey));
            }
            
            //Start protocol engine, initialized with private key
            System.out.println(System.currentTimeMillis()+": Initializing protocol engine.");
            KeyAgreement serverKA = KeyAgreement.getInstance("DH","SunJCE");
            serverKA.init(serverKP.getPrivate());
            System.out.println(System.currentTimeMillis()+": Engine Initialized.");   
                       
            System.out.println(System.currentTimeMillis()+": Generating shared key.");
            //lastPhase is true as this is only a two party protocol
            serverKA.doPhase(theirPubKey, true);
            SecretKey theDESKey = serverKA.generateSecret("DES");
            System.out.println(System.currentTimeMillis()+": Shared key generation complete.");
            
            System.out.println(System.currentTimeMillis()+": Begin writing data to USB disk.");                   
            //create file to put public key into
            File outputFileK = new File(target.getAbsolutePath()+fileSep+"SDH");
            FileOutputStream outK = new FileOutputStream(outputFileK);
            outK.write(serverPubKey);
            System.out.println(System.currentTimeMillis()+": Finished writing key to USB disk.");
            outK.close();
            
            if (wirelessOverride) {
                //xfer encrypted wireless data to usb disk
                //generate a secret key from KA
                //unlike writing a small nonce, this requires a stream cipher     
                SecureRandom random = SecureRandom.getInstance("SHA1PRNG");
                byte IVbytes[] = new byte[8];
                random.nextBytes(IVbytes);
                
                Cipher serverCypher = Cipher.getInstance("DES/CFB8/PKCS5Padding");
                IvParameterSpec iv = new IvParameterSpec(IVbytes);
                serverCypher.init(Cipher.ENCRYPT_MODE, theDESKey, iv);

                File IV = new File(target.getAbsolutePath()+fileSep+"IV");
                FileOutputStream fosiv = new FileOutputStream(IV);
                fosiv.write(iv.getIV());
                fosiv.close();
                
                File inputFileW = new File(wd);         
                CipherInputStream cis = new CipherInputStream(new FileInputStream(inputFileW),serverCypher);                
                File outputFileW = new File(target.getAbsolutePath()+fileSep+"WD");
                FileOutputStream fos = new FileOutputStream(outputFileW);
                byte[] putCypherBytes = new byte[8];
                int i=0;
                while((i=cis.read(putCypherBytes)) !=  -1) {
                    fos.write(putCypherBytes, 0, i);
                }
                inputFileW.delete();
            }                      
            
            //update hashmaps
            //duplicate keys are VERY unlikely, in production code, 
            //putting keygen in while loop would solve first case, but not second
            if(! inKeys.containsKey(serverPubKey)) {
                inKeys.put(serverPubKey.toString(), serverKA);
            } else {
                System.out.println(System.currentTimeMillis()+": Duplicate key created.");
                return false;
            }
            
            if(! outKeys.containsKey(theirPubKey)) {
                outKeys.put(theirPubKey.toString(), serverKA);
            } else {
                System.out.println(System.currentTimeMillis()+": Duplicate key received.");
                return false;
            }            
            
            System.out.println(System.currentTimeMillis()+": Finished writing protocol data to disk."); 
            
        } catch (NoSuchAlgorithmException nsae) {
            //NoSuchAlgorithmException for APG.getInstance, KPG.getInstance, KA.getInstance
            System.err.println("Bad Java Environment, DH Algorithm not found.");
            System.err.println(nsae.getMessage());
            nsae.printStackTrace();
            return false;
        } catch (InvalidAlgorithmParameterException iape) {
            //InvalidAlgorithmParameterException from AP.generateParams, KPG.initialize
            System.err.println("Bad Java Environment, DH Parameters Not Set Correctly.");
            System.err.println(iape.getMessage());
            iape.printStackTrace();
            return false;
        } catch (InvalidKeyException ike) {
            //InvalidKeyException from KA.init
            System.err.println("Key generation failed, cannot get private key.");
            System.err.println(ike.getMessage());
            ike.printStackTrace(); 
            return false;
        } catch (InvalidKeySpecException ikse)  {
            //InvalidKeySpecException from KF.genPub
            System.err.println("Probably read a bad public key. "+ikse.toString());
            System.err.println(ikse.getMessage());
            ikse.printStackTrace();
            return false;
        } catch (NoSuchPaddingException nspe) {
            System.err.println("Bad Java configuration, can't find PKCS5 padding.");
            System.err.println(nspe.getMessage());
            nspe.printStackTrace();   
            return false;
        } catch (IllegalStateException ise) {
            System.err.println("Either this is the first protocol call to KA or there have been more than two calls to KA.");
            System.err.println(ise.getMessage());
            ise.printStackTrace();
            return false;
        } catch (GeneralSecurityException gse) {
            //from KA.getInstance
            System.err.println("Bad Java configuration, can't find SunJCE.");
            System.err.println(gse.getMessage());
            gse.printStackTrace();
            return false;
        }
        catch (IOException ioe) {
            //IOException for various and sundry I/O calls.
            System.err.println("File I/O Error reading or writing protocol data to disk.");
            System.err.println(ioe.getMessage());
            ioe.printStackTrace();
            return false;
        }       
        
        //courtesy umount
        ciua.umount(ciue);       
        return true;
    }
    
    //at this point in the protocol, we have our own key pair and a nonce
    //and receive the nonce, the other guy's public key and possibly new wireless data
    //timeout mechanism is in
    /**
     * Alice Phase 3: Reads PK, verifies nonce, decrypts wireless info and wipes protocol dir on drive.
     * @param target Location of protocol directory
     * @param deCypher Cipher object for nonces
     * @param siua USB Adapter object
     * @param siue USB Event Object
     * @param pubKeys DH public keys
     * @param KeyAgs DH Key Agreement object
     * @param inKeys Keyring of Alice keys
     * @param outKeys Keyring of Bob keys
     * @param transactionTimer timeout timer object
     * @param DEBUG boolean true turns on debugging info
     * @return boolean success
     */
    private static boolean gotResponse (File target, Cipher deCypher, USBAdapter siua, USBEvent siue, Map<Integer, String> pubKeys, Map<Integer, KeyAgreement> KeyAgs, Map<String, KeyAgreement> inKeys, Map<String, KeyAgreement> outKeys, Map<Integer,Timer> transactionTimer, boolean DEBUG) {
        String fileSep = System.getProperty("file.separator");
        File HELO = new File(target.getAbsolutePath()+fileSep+"HELO");
        File SDH = new File(target.getAbsolutePath()+fileSep+"SDH");
        File sdh = new File(target.getAbsolutePath()+fileSep+"sdh");
        File wd = new File(target.getAbsolutePath()+fileSep+"wd");
        File WD = new File(target.getAbsolutePath()+fileSep+"WD");
        File IV = new File(target.getAbsolutePath()+fileSep+"IV");
        
        try {
            //first get nonce
            System.out.println(System.currentTimeMillis()+": Reading data from disk.  SDH: "+SDH.toString());
            FileInputStream fis = new FileInputStream(HELO);
            byte [] temp= new byte[fis.available()];
            fis.read(temp);
            int nonce = Integer.parseInt(new String(deCypher.doFinal(temp)));  
                        
            if(! pubKeys.containsKey(nonce)) {
                System.out.println(System.currentTimeMillis()+": Invalid nonce on key, aborting.");
                KeyAgs.remove(nonce);  
                wiper(target);
                return false;
            }
            
            //check for timeout
            //If the timeout has expired, the timeout task will have already pulled the entries out of the maps.
            if(transactionTimer.containsKey((Object)nonce)) {
                //need to stop the timer so it doesn't yank the values from the map before we are done with them.
                //do the positive case first to try and avoid races between the last seconds of the timeout
                //and when the USB key was stuck in.
                transactionTimer.get((Object)nonce).cancel();
                transactionTimer.get((Object)nonce).purge();
            } else {
                System.out.println(System.currentTimeMillis()+": Timeout expired, discarding all protocol data.");
                wiper(target);
                return false;
            } 
            
            //then get key
            if (SDH.exists()) {
                fis = new FileInputStream(SDH);
            } else if (sdh.exists()) {
                fis = new FileInputStream(sdh);
            } else {
                System.out.println(System.currentTimeMillis()+": Can't read SDH file.");
                return false;
            }
            byte [] temp1 = new byte[fis.available()];
            fis.read(temp1);
            if(DEBUG){
                System.out.println("DEBUG: Received Server Public Key is: "+CryptoUtil.toHexString(temp1));
            }
            
            //transform byte[] to PubKey
            KeyFactory clientKF = KeyFactory.getInstance("DH");
            X509EncodedKeySpec cx509KeySpec = new X509EncodedKeySpec(temp1);
            PublicKey theirPubKey = clientKF.generatePublic(cx509KeySpec);     
            System.out.println(System.currentTimeMillis()+": Data read complete, nonce and key found.");
            
            System.out.println(System.currentTimeMillis()+": Generating shared key.");
            //lastPhase is true as this is only a two party protocol
            KeyAgreement clientKA = KeyAgs.get(nonce);
            clientKA.doPhase(theirPubKey, true);
            SecretKey clientDESKey = clientKA.generateSecret("DES");
            System.out.println(System.currentTimeMillis()+": Shared key generation complete.");

            if(WD.exists() || wd.exists()) {
                System.out.println(System.currentTimeMillis()+": Reading in new wireless data.");
                Cipher sharedCypher = Cipher.getInstance("DES/CFB8/PKCS5Padding"); 
                
                FileInputStream fisiv = new FileInputStream(IV);
                byte [] temp2 = new byte[fisiv.available()];
                fisiv.read(temp2);
                IvParameterSpec iv = new IvParameterSpec(temp2); 
                
                SecretKeySpec DESKeySpec = new SecretKeySpec(clientDESKey.getEncoded(), "DES");
                sharedCypher.init(Cipher.DECRYPT_MODE, DESKeySpec, iv);
                CipherInputStream cis = null;
                if(WD.exists()) {
                    cis = new CipherInputStream(new FileInputStream(WD), sharedCypher);      
                } else if (wd.exists()) {
                    cis = new CipherInputStream(new FileInputStream(wd), sharedCypher);
                } else {
                    System.out.println(System.currentTimeMillis()+": Couldn't read wireless file.");
                    return false;
                }
                String time = ""+System.currentTimeMillis();
                File outputFileW = new File("/tmp/new_wireless_data."+time);
                System.out.println(System.currentTimeMillis()+": Output file is "+outputFileW.getAbsolutePath());
                outputFileW.createNewFile();
                FileOutputStream fos = new FileOutputStream(outputFileW);
                byte[] putCypherBytes = new byte[8];
                int i=0;
                while((i=cis.read(putCypherBytes)) !=  -1) {
                    fos.write(putCypherBytes, 0, i);
                }
                System.out.println(System.currentTimeMillis()+": New wireless data obtained.");
            }
            
            //update hashes
            String myPub = pubKeys.get(nonce).toString();
            inKeys.put(myPub, clientKA);
            outKeys.put(theirPubKey.toString(), clientKA);
            pubKeys.remove(nonce);
            KeyAgs.remove(nonce);
            
            //cleanup
            wiper(target);
            
        } catch (IllegalBlockSizeException ibse) {
            //from Cipher.doFinal
            System.err.println("Padding failed, cipher block size incorrect.");
            System.err.println(ibse.getMessage());
            ibse.printStackTrace();
            return false;           
        } catch (NoSuchAlgorithmException nsae) {
            //from KF.getInstance, genSecret
            System.err.println("Bad Java configuration, can't find DES.  Check java.security file.");
            System.err.println(nsae.getMessage());
            nsae.printStackTrace();
        } catch (InvalidKeyException ike) {
            //from doPhase
            System.err.println("Bad Java configuration, can't find DES with ECB and PKCS5.");
            System.err.println(ike.getMessage());
            ike.printStackTrace();
        } catch (InvalidAlgorithmParameterException iape) {
            //InvalidAlgorithmParameterException from init with DECRYPT
            System.err.println("Bad Java Environment, Cipher Parameters Not Set Correctly.");
            System.err.println(iape.getMessage());
            iape.printStackTrace();
            return false;
        } catch (InvalidKeySpecException ikse)  {
            //InvalidKeySpecException from KF.genPub
            System.err.println("Probably read a bad public key.");
            System.err.println(ikse.getMessage());
            ikse.printStackTrace();
        } catch (BadPaddingException bpe) {
            //from Cipher.doFinal
            System.err.println("Padding found, but failed to pad correctly.");
            System.err.println(bpe.getMessage());
            bpe.printStackTrace();
            return false;
        } catch (NoSuchPaddingException nspe) {
            //from Cipher.getInstance
            System.err.println("Bad Java configuration, can't find PKCS5 padding.");
            System.err.println(nspe.getMessage());
            nspe.printStackTrace(); 
        } catch (IOException ioe) {
            System.err.println("Could not read or write to USB or disk.");
            System.err.println(ioe.getMessage());
            ioe.printStackTrace();
            return false;
        }     
        return true;
    }
    
    //simple print message and wait for user routine
    /**
     * Waits for user to perform some USB action, accepts kbd input when they are done
     * @param s User action requested
     */
    private static void waitMsg(String s) {
        //System.out.println(System.currentTimeMillis()+": ");
        System.out.println(System.currentTimeMillis()+": "+s);
        char retn;
        boolean ret = true;
        DataInputStream dis = new DataInputStream(System.in);
        try {
            retn = dis.readChar();
        } catch (IOException ioe) {
            System.err.println("Cannot read STDIN!");
            System.err.println(ioe.getMessage());
            ioe.printStackTrace();
        }
    }
    
    /**
     * Deletes all files in the protocol directory
     * @param target Protocol directory path
     */
    private static void wiper (File target) {
        //wipes out everything in working directory.
        //note that since this is often called in response to an exception
        //already having happened, this is a best effort try.  No attempt
        //is made to recover from further exceptions.
        String fileSep = System.getProperty("file.separator");
        String [] ls = target.list();
        for (int i=0; i<ls.length; i++) {
             File del = new File(target.getAbsolutePath()+fileSep+ls[i]);
             try {
                 del.delete();
             } catch (Exception e) {
                 //do nothing, keep trying with other files.
             }
        }
    }
}
