package panoply.vouchers;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.UnrecoverableKeyException;
import java.security.cert.Certificate;
import java.util.Date;
import java.util.Enumeration;
import java.util.Hashtable;
import panoply.utils.StringTokenizer;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.event.DirectedEvent;
import panoply.event.Event;
import panoply.event.EventReceiver;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.MembershipQueryEvent;
import panoply.event.PolicyEvent;
import panoply.event.RegistryEvent;
import panoply.policy.PolicyManager;
import panoply.sphere.SphereHandle;
import panoply.sphere.SphereID;
import panoply.sphere.SphereManager;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;

public class VoucherManager extends EventReceiver implements Runnable
{
    static final String ModuleName = "VoucherManager";
    public static final String APPDELIM = ":";
    public static char[] spherePassword;
    static SphereManager smObject;
    static PolicyManager pmHandle;
    static Hashtable<String,String> sphereCertMap = new Hashtable<String,String>();
    static Hashtable<String,Voucher> vouchRep = new Hashtable<String,Voucher>();
    static Hashtable<String,Vector> networkSphereMap = new Hashtable<String,Vector>();
    static Hashtable<String,Vector> sphereVoucherMap = new Hashtable<String,Vector>();
    
    PriorityBlockingQueue eventQueue = new PriorityBlockingQueue(100);
    
    public void run()
    {
        while(true)
        {
            Event evt = (Event) eventQueue.poll();
            if(evt == null)
            {
                synchronized(eventQueue)
                {
                    try {
                        synchronized(eventQueue) {
                            if(eventQueue.peek() == null)
                                eventQueue.wait();
                        }
                    } catch (InterruptedException e) {} 
                    continue; 
                }
            }
            else
            {
                if(evt.getTypeVal() == EventType.MEMBERSHIP && evt.getSubTypeVal() == EventSubType.REGISTER)
                {
                    SphereHandle sh = (SphereHandle) evt.getAttachment();
                    SphereID shsid = sh.getSphereid();
                    trySendingVouchersTo(shsid);
                    continue;
                }
                else if(evt.getTypeVal() == EventType.MEMBERSHIP && evt.getSubTypeVal() == EventSubType.RESPONSE)
                {
                    SphereHandle[][] relatives = (SphereHandle[][])evt.getAttachment();
                    for(int j=0;j<3;j++)
                    {
                        for(int i=0;i<relatives[j].length;i++)
                        {
                            SphereHandle sh = relatives[j][i];
                            SphereID shsid = sh.getSphereid();
                            trySendingVouchersTo(shsid);
                        }
                    }
                    continue;
                }
                else if(evt.getTypeVal() == EventType.CREDENTIAL)
                {
                    Object atch = evt.getAttachment();
                    if(!(atch instanceof Vector))
                        continue;
                    Vector info = (Vector) atch;
                    Voucher v = null;
                    String vname = "";
                    String single = info.elementAt(0).toString();
                    if(single.equals("true"))
                    {
                        SphereID sid = (SphereID) info.elementAt(1);
                        SphereID did = (SphereID) info.elementAt(2);
                        Date sdate = (Date) info.elementAt(3);
                        Date edate = (Date) info.elementAt(4);
                        String spname = info.elementAt(5).toString();
                        String mac = info.elementAt(6).toString();
                        String essid = info.elementAt(7).toString();
                        byte[] key = null;
                        Object okey = info.elementAt(8);
                        if(okey != null)
                            key = (byte[]) okey;
                        String joinid = info.elementAt(9).toString();
                        //TODO: verify that Apps is not null!!
						String apps = null;
						if(info.elementAt(10)!=null)
							apps = info.elementAt(10).toString();
						
                        String name = info.elementAt(11).toString();
                        vname = new String(name);
                        try{
                            v = createVoucherWithNetworkInfo(sid, did, sdate, edate, spname, mac, essid, key,
                                    joinid, apps, name);
                        }
                        catch(FileNotFoundException fnfe) {fnfe.printStackTrace();}
                        catch(ClassNotFoundException cnfe) {cnfe.printStackTrace();}
                        catch(IOException ioe) {ioe.printStackTrace();}
                    }
                    else
                    {
                        SphereID sid = (SphereID) info.elementAt(1);
                        SphereID did = (SphereID) info.elementAt(2);
                        Date sdate = (Date) info.elementAt(3);
                        Date edate = (Date) info.elementAt(4);
                        String[] spname = (String[]) info.elementAt(5);
                        String[] mac = (String[]) info.elementAt(6);
                        String[] essid = (String[]) info.elementAt(7);
                        byte[][] key = null;
                        Object okey = info.elementAt(8);
                        if(okey != null)
                            key = (byte[][]) okey;
                        String[] joinid = (String[]) info.elementAt(9);
                        String[] apps = (String[]) info.elementAt(10);
                        String[] name = (String[]) info.elementAt(11);
                        vname = new String(name[0]);
                        try{
                            v = createVoucherWithNetworkInfo(sid, did, sdate, edate, spname, mac, essid, key,
                                    joinid, apps, name);
                        }
                        catch(FileNotFoundException fnfe) {fnfe.printStackTrace();}
                        catch(ClassNotFoundException cnfe) {cnfe.printStackTrace();}
                        catch(IOException ioe) {ioe.printStackTrace();}
                    }
                    if(vname == null || vname.equals(""))
                        vname = generateName(v);
                    if(evt.getSubTypeVal() == EventSubType.IN)
                    {
                        PolicyEvent pvevt = new PolicyEvent(new EventSubType(EventSubType.REGISTER));
                        Vector vcred = new Vector(2,0);
                        vcred.addElement(vname);
                        vcred.addElement(v);
                        pvevt.setAttachment(vcred);
                        smObject.queueEvent(pvevt);
                        /* We assume completely reliable (and fast) event delivery here, otherwise storing
                         * a voucher without asserting database policies will lead to inconsistency
                         */
                        storeVoucher(vname, v, true);
                        try{
                            updateIndex(vname,v);
                        }
                        catch(ClassNotFoundException cnfe) {cnfe.printStackTrace();}
                        catch(IOException ioe) {ioe.printStackTrace();}
                    }
                    else if(evt.getSubTypeVal() == EventSubType.OUT)
                    {
                        storeVoucher(vname,v,false);
                        MembershipQueryEvent mqe = new MembershipQueryEvent();
                        smObject.queueEvent(mqe);
                    }
                }
            }
        }
    }
    
    private void trySendingVouchersTo(SphereID shsid)
    {
        File dir = new File("vouchers/foreign/");
        if(!dir.exists())
            return;
        String[] vouchers = dir.list();
        for(int i=0;i<vouchers.length;i++)
        {
            String vname = "vouchers/foreign/" + vouchers[i];
            File fname = new File(vname);
            if(!fname.isDirectory())
            {
                try{
                    FileInputStream fis = new FileInputStream(vname);
                    ObjectInputStream ois = new ObjectInputStream(fis);
                    Voucher v = (Voucher) ois.readObject();
                    ois.close();
                    fis.close();
                    String destid = new String(v.getVoucheeID());
                    SphereID destsid = new SphereID(destid,true);
                    if(destsid.equals(shsid) || destsid.getReadablename().equals(shsid.getReadablename()))
                    {
                        boolean validity = validSignVoucher(v,"","");
                        validity = validity && !voucherExpired(v);
                        if(validity)
                        {
                            PolicyEvent pe = new PolicyEvent(new EventSubType(EventSubType.REGISTER));
                            pe.setAttachment(v);
                            DirectedEvent de = new DirectedEvent(pe,new SphereID[]{shsid});
                            if(Debug.on)
                                Debug.println(ModuleName, Debug.MOREINFO, "Delivering voucher " + vouchers[i] +
                                        " to " + shsid);
                            smObject.queueEvent(de);
                        }
                        fname.delete();
                    }
                } catch(FileNotFoundException fnfe) {
                    fnfe.printStackTrace();
                } catch(ClassNotFoundException cnfe) {
                    cnfe.printStackTrace();
                } catch(IOException ioe) {
                    ioe.printStackTrace();
                }
            }
        }
    }

    private static Voucher signVoucher(Voucher v)
    {
        KeyStore ks = null;
        FileInputStream fis = null;
        try {
            ks = KeyStore.getInstance(KeyStore.getDefaultType());
            try {
                try {
                    fis = new FileInputStream("PanoplyKeyStore");
                    ks.load(fis, spherePassword);
                } catch (FileNotFoundException fnfe) {
                        try {
                            ks.load(null, null);
                        } catch (IOException ie) {
                            ie.printStackTrace();
                        }
                    }
                } catch (java.security.cert.CertificateException ce) {
                    ce.printStackTrace();
                } finally {
                    if (fis != null)
                        fis.close();
                }
                Enumeration e = ks.aliases();
                String als = "";
                if(e.hasMoreElements())
                    als = (e.nextElement()).toString();
                PrivateKey prk = (PrivateKey)(ks.getKey(als,spherePassword));
                v.sign(prk);
        } catch (NoSuchAlgorithmException NSAE) {
            if(Debug.on) Debug.println(ModuleName,Debug.WARNING,"SSLContext cannot find JSSE protocols!");
            NSAE.printStackTrace();
        } catch (KeyStoreException kse) {
            kse.printStackTrace();
        } catch (UnrecoverableKeyException uke) {
            uke.printStackTrace();
        } catch (IOException ioe) {
            ioe.printStackTrace();
        }
        
        return v;
    }
    
    public static boolean voucherExpired(Voucher v)
    {
        long currDate = (new Date()).getTime();
        long vEDate = v.getEndDateAndTimeAsLong();
        if(currDate > vEDate)
            return true;
        return false;
    }
    
    public static boolean validSignVoucher(Voucher v, String loc, String neg)
    {
        String vsrc = new String(v.getVoucherID());
        String vdst = new String(v.getVoucheeID());
        SphereID localsphereid = smObject.sid;
        String localspname = localsphereid.getFullname();
        String keyfilename = "PanoplyKeyStore";
        // Temporary placeholder for the situation when I don't possess the public key of the voucher signer 
        if(!(localspname.equals(vsrc)))
        {
            keyfilename = sphereCertMap.get(vsrc);
            if(keyfilename == null)
            {
                /*if(loc.equals("") && neg.equals(""))
                    return true;
                if(vsrc.equals(neg) && vdst.equals(loc))
                    return true;
                else*/
                    return false;
            }
        }
        PublicKey puk = null;
        KeyStore ks = null;
        FileInputStream fis = null;
        String als = "";
        try {
            ks = KeyStore.getInstance(KeyStore.getDefaultType());
            try {
                try {
                    fis = new FileInputStream(keyfilename);
                    ks.load(fis, spherePassword);
                } catch (FileNotFoundException fnfe) {
                        try {
                            ks.load(null, null);
                        } catch (IOException ie) {
                            ie.printStackTrace();
                        }
                    }
                } catch (java.security.cert.CertificateException ce) {
                    ce.printStackTrace();
                } finally {
                    if (fis != null)
                        fis.close();
                }
                Enumeration e = ks.aliases();
                if(e.hasMoreElements())
                    als = (e.nextElement()).toString();
                Certificate[] cert = ks.getCertificateChain(als);
                puk = cert[0].getPublicKey();
        } catch (NoSuchAlgorithmException NSAE) {
            if(Debug.on) Debug.println(ModuleName,Debug.WARNING,"SSLContext cannot find JSSE protocols!");
            NSAE.printStackTrace();
        } catch (KeyStoreException kse) {
            kse.printStackTrace();
        } catch (IOException ioe) {
            ioe.printStackTrace();
        }
        if(loc.equals("") && neg.equals(""))
        {
            if(v.verify(puk))
                return true;
            else
                return false;
        }
        if(vsrc.equals(neg) && vdst.equals(loc) && v.verify(puk))
            return true;
        else
            return false;
    }
    
    public static boolean validVoucher(Voucher v, String loc, String neg)
    {
        String vsrc = new String(v.getVoucherID());
        String vdst = new String(v.getVoucheeID());
        long currDate = (new Date()).getTime();
        long vSDate = v.getStartDateAndTimeAsLong();
        long vEDate = v.getEndDateAndTimeAsLong();
        if((currDate < vSDate) || (currDate > vEDate))
            return false;
        SphereID localsphereid = smObject.sid;
        String localspname = localsphereid.getFullname();
        String keyfilename = "PanoplyKeyStore";
        // Temporary placeholder for the situation when I don't possess the public key of the voucher signer 
        if(!(localspname.equals(vsrc)))
        {
            keyfilename = sphereCertMap.get(vsrc);
            if(keyfilename == null)
            {
                /*if(loc.equals("") && neg.equals(""))
                    return true;
                if(vsrc.equals(neg) && vdst.equals(loc))
                    return true;
                else*/
                    return false;
            }
        }
        PublicKey puk = null;
        KeyStore ks = null;
        FileInputStream fis = null;
        String als = "";
        try {
            ks = KeyStore.getInstance(KeyStore.getDefaultType());
            try {
                try {
                    fis = new FileInputStream(keyfilename);
                    ks.load(fis, spherePassword);
                } catch (FileNotFoundException fnfe) {
                        try {
                            ks.load(null, null);
                        } catch (IOException ie) {
                            ie.printStackTrace();
                        }
                    }
                } catch (java.security.cert.CertificateException ce) {
                    ce.printStackTrace();
                } finally {
                    if (fis != null)
                        fis.close();
                }
                Enumeration e = ks.aliases();
                if(e.hasMoreElements())
                    als = (e.nextElement()).toString();
                Certificate[] cert = ks.getCertificateChain(als);
                puk = cert[0].getPublicKey();
        } catch (NoSuchAlgorithmException NSAE) {
            if(Debug.on) Debug.println(ModuleName,Debug.WARNING,"SSLContext cannot find JSSE protocols!");
            NSAE.printStackTrace();
        } catch (KeyStoreException kse) {
            kse.printStackTrace();
        } catch (IOException ioe) {
            ioe.printStackTrace();
        }
        if(loc.equals("") && neg.equals(""))
        {
            if(v.verify(puk))
                return true;
            else
                return false;
        }
        if(vsrc.equals(neg) && vdst.equals(loc) && v.verify(puk))
            return true;
        else
            return false;
    }
    
    // wpaKey: Typically 256 bit key, or 32 bytes; joinid: Either G:sphereGroupID or I:InetAddrAndPort
    public static void addNetworkInfoToVoucher(Voucher v, String spname, String mac, String essid, byte[] wpaKey,
            String joinid, String relevantapps, String usertext)
    throws IOException, ClassNotFoundException
    {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream (baos);
        oos.writeObject(new Integer(1));
        oos.flush();
        oos.reset();
        if(spname == null)
            oos.writeObject("");
        else
            oos.writeObject(spname);
        oos.flush();
        oos.reset();
        if(mac == null)
            oos.writeObject("");
        else
            oos.writeObject(mac);
        oos.flush();
        oos.reset();
        if(essid == null)
            oos.writeObject("");
        else
            oos.writeObject(essid);
        oos.flush();
        oos.reset();
        if(wpaKey == null)
        {
            byte[] b = new byte[0];
            oos.writeObject(b);
        }
        else
            oos.writeObject(wpaKey);
        oos.flush();
        oos.reset();
        if(joinid == null)
            oos.writeObject("");
        else
            oos.writeObject(joinid);
        oos.flush();
        oos.reset();
        if(relevantapps == null)        // A series of Strings separated by a delimited (":")
            oos.writeObject("");
        else
            oos.writeObject(relevantapps);
        oos.flush();
        oos.reset();
        if(usertext == null)
            oos.writeObject("");
        else
            oos.writeObject(usertext);
        oos.flush();
        oos.reset();
        v.appendSubField(VoucherOptions.NETWORK,baos.toByteArray());
    }
    
    public static void addNetworkInfoToVoucher(Voucher v, String spname[], String mac[], String essid[], byte[][] wpaKey,
            String joinid[], String relevantapps[], String usertext[])
    throws IOException, ClassNotFoundException
    {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream (baos);
        oos.writeObject(new Integer(spname.length));
        for(int i=0;i<spname.length;i++)
        {
            if(spname == null || spname[i] == null)
                oos.writeObject("");
            else
                oos.writeObject(spname[i]);
            oos.flush();
            oos.reset();
            if(mac == null || mac[i] == null)
                oos.writeObject("");
            else
                oos.writeObject(mac[i]);
            oos.flush();
            oos.reset();
            if(essid == null || essid[i] == null)
                oos.writeObject("");
            else
                oos.writeObject(essid[i]);
            oos.flush();
            oos.reset();
            if(wpaKey == null || wpaKey[i] == null)
            {
                byte[] b = new byte[0];
                oos.writeObject(b);
            }
            else
                oos.writeObject(wpaKey[i]);
            oos.flush();
            oos.reset();
            if(joinid == null || joinid[i] == null)
                oos.writeObject("");
            else
                oos.writeObject(joinid[i]);
            oos.flush();
            oos.reset();
            if(relevantapps == null || relevantapps[i] == null)     // A series of Strings separated by a delimited (":")
                oos.writeObject("");
            else
                oos.writeObject(relevantapps);
            oos.flush();
            oos.reset();
            if(usertext == null || usertext[i] == null)
                oos.writeObject("");
            else
                oos.writeObject(usertext[i]);
            oos.flush();
            oos.reset();
        }
        v.appendSubField(VoucherOptions.NETWORK,baos.toByteArray());
    }
    
    public static SocialVoucher createVoucherWithNetworkInfo(SphereID ver, SphereID vee, Date start, Date end,
            String spname, String mac, String essid, byte[] wpaKey, String joinid, String relevantapps, String usertext)
    throws IOException, ClassNotFoundException
    {
        SocialVoucher sv = new SocialVoucher(start,end,ver.toString(),vee.toString(),"");
        addNetworkInfoToVoucher(sv,spname,mac,essid,wpaKey,joinid,relevantapps,usertext);
        if(joinid.startsWith("G:"))
        {
            StringTokenizer st = new StringTokenizer(joinid,":");
            st.nextToken();
            String gname = st.nextToken();
            while(st.hasMoreTokens())
                gname = gname + ":" + st.nextToken();
            sv.appendSubField(VoucherOptions.CERTIFICATE,new String("socialSphere('" + gname + "')").getBytes());
        }
        else
            sv.appendSubField(VoucherOptions.CERTIFICATE,new String("socialSphere('" + ver.toString() + "')").getBytes());
        sv = (SocialVoucher) signVoucher(sv);
        return sv;
    }
    
    public static SocialVoucher createVoucherWithNetworkInfo(SphereID ver, SphereID vee, Date start, Date end, String spname[],
            String mac[], String essid[], byte[][] wpaKey, String joinid[], String relevantapps[], String usertext[])
    throws IOException, ClassNotFoundException
    {
        SocialVoucher sv = new SocialVoucher(start,end,ver.toString(),vee.toString(),"");
        addNetworkInfoToVoucher(sv,spname,mac,essid,wpaKey,joinid,relevantapps,usertext);
        if(joinid[0].startsWith("G:"))
        {
            StringTokenizer st = new StringTokenizer(joinid[0],":");
            st.nextToken();
            String gname = st.nextToken();
            while(st.hasMoreTokens())
                gname = gname + ":" + st.nextToken();
            sv.appendSubField(VoucherOptions.CERTIFICATE,new String("socialSphere('" + gname + "')").getBytes());
        }
        else
            sv.appendSubField(VoucherOptions.CERTIFICATE,new String("socialSphere('" + ver.toString() + "')").getBytes());
        sv = (SocialVoucher) signVoucher(sv);
        return sv;
    }
    
    public static Vector lookupNetworkInfoFromVoucher(String mac)
    {
        Vector ret = new Vector(0,1);
        Vector spnames = networkSphereMap.get(mac);
        if(spnames == null)
			return ret;			
        for(int i=0;i<spnames.size();i++)
        {
            Vector vnames = sphereVoucherMap.get(spnames.elementAt(i));
            for(int j=0;j<vnames.size();j++)
            {
                //StringTokenizer st = new StringTokenizer(vnames.elementAt(j).toString(),":");
                //st.nextToken();
                try{
                    /*FileInputStream fis = new FileInputStream("vouchers/" + st.nextToken());
                    ObjectInputStream ois = new ObjectInputStream(fis);
                    Voucher v = (Voucher) ois.readObject();
                    ois.close();
                    fis.close();*/
                    Voucher v = vouchRep.get(vnames.elementAt(j).toString());
                    if(v == null)
                        continue;
                    byte[] netInfo = v.getSubField(VoucherOptions.NETWORK);
                    if(netInfo == null)
                        continue;
                    ByteArrayInputStream bais = new ByteArrayInputStream(netInfo);
                    ObjectInputStream ois = new ObjectInputStream(bais);
                    int num = ((Integer) ois.readObject()).intValue();
                    for(int k=0;k<num;k++)
                    {
                        String spname = ois.readObject().toString();
                        String macadd = ois.readObject().toString();
                        String essid = ois.readObject().toString();
                        byte[] wpaKey = (byte[]) ois.readObject();
                        String joinid = ois.readObject().toString();
                        String apps = ois.readObject().toString();
                        String usertext = ois.readObject().toString();
                        if(spname.equals(spnames.elementAt(i)) && macadd.equals(mac))
                        {
                            Vector vec = new Vector(2,0);
                            vec.addElement(essid);
                            vec.addElement(wpaKey);
                            vec.addElement(joinid);
                            Vector<String> applist = new Vector(0,1);
                            if(!apps.equals(""))
                            {
                                StringTokenizer st = new StringTokenizer(apps,APPDELIM);
                                while(st.hasMoreTokens())
                                    applist.addElement(st.nextToken());
                            }
                            vec.addElement(applist);
                            vec.addElement(usertext);
                            ret.addElement(vec);
                        }
                    }
                } catch(FileNotFoundException fnfe)
                {
                    fnfe.printStackTrace();
                } catch(IOException ioe)
                {
                    ioe.printStackTrace();
                } catch(ClassNotFoundException cnfe)
                {
                    cnfe.printStackTrace();
                }
            }
        }
        return ret;
    }
    
    public static void loadVouchers()
    {
        try{
            File vdir = new File("vouchers/");
            if(vdir.exists())
            {
                /* INDEX file contains the following:
                 * A hash table mapping network (MAC) address to relevant spheres and voucher names (mapped to file names)
                 * format :- {<MAC><nl>{<SN><nl>{<VN><nl>}*<sub-separator>}*<separator>}*
                 */
                File find = new File("vouchers/index");
                if(find.exists())
                {
                    FileInputStream ind = new FileInputStream("vouchers/index");
                    ObjectInputStream oind = null;
                    try{
                    oind = new ObjectInputStream(ind);
                    } catch(EOFException eofe) {
                        if(Debug.on) Debug.println(ModuleName,Debug.EXTRAINFO,"Empty index file");
                    }
                    if(oind != null)
                    {
                        while(true)
                        {
                            boolean flag1 = false;
                            Object o = null;
                            try{
                                o = oind.readObject();
                            } catch(EOFException eofe) {
                                break;
                            }
                            String mac = o.toString().trim();
                            Vector spnames = networkSphereMap.get(mac);
                            if(spnames == null)
                                spnames = new Vector(0,1);
                            while(true)
                            {
                                boolean flag2 = false;
                                try{
                                    o = oind.readObject();
                                } catch(EOFException eofe) {
                                    flag1 = true;
                                    break;
                                }
                                if(o.toString().trim().equals("<SEP>"))
                                    break;
                                String spname = new String(o.toString().trim());
                                spnames.addElement(spname);
                                Vector vnames = sphereVoucherMap.get(spname);
                                if(vnames == null)
                                    vnames = new Vector(0,1);
                                while(true)
                                {
                                    try{
                                        o = oind.readObject();
                                    } catch(EOFException eofe) {
                                        flag2 = true;
                                        break;
                                    }
                                    if(o.toString().trim().equals("<SUB-SEP>") || o.toString().trim().equals("<SEP>"))
                                        break;
                                    String vname = new String(o.toString().trim());
                                    if(!(vnames.contains(vname)))
                                        vnames.addElement(vname);
                                }
                                sphereVoucherMap.put(spname,vnames);
                                if(flag2 || o.toString().trim().equals("<SEP>"))
                                    break;
                            }
                            networkSphereMap.put(mac,spnames);
                            if(flag1)
                                break;
                        }
                        oind.close();
                    }
                    ind.close();
                }
                else
                {
                    find.createNewFile();
                    FileOutputStream fos = new FileOutputStream("vouchers/index");
                    /*ObjectOutputStream oos = new ObjectOutputStream(fos);
                    oos.write(("").getBytes());
                    oos.close();*/
                    fos.close();
                }
                String[] vlist = vdir.list();
                for(int i=0;i<vlist.length;i++)
                {
                    if((vlist[i]).equals("index") || (new File("vouchers/" + vlist[i])).isDirectory())
                        continue;
                    FileInputStream fis = new FileInputStream("vouchers/" + vlist[i]);
                    ObjectInputStream ois = new ObjectInputStream(fis);
                    Voucher v = (Voucher) ois.readObject();
                    ois.close();
                    fis.close();
                    StringTokenizer vst = new StringTokenizer(vlist[i],":");
                    vst.nextToken();
                    String vname = vst.nextToken();
                    while(vst.hasMoreTokens())
                        vname = vname + ":" + vst.nextToken();
                    if(Debug.on) Debug.println(ModuleName,Debug.MOREINFO,"Trying to LOAD voucher: " + vname);
                    if(validSignVoucher(v,"","") && !voucherExpired(v))
                    {
                        vouchRep.put(vname,v);
                        //pmHandle.oneNegThread().controller.recordCredentials(vname,v);
                        PolicyEvent pvevt = new PolicyEvent(new EventSubType(EventSubType.REGISTER));
                        Vector vcred = new Vector(2,0);
                        vcred.addElement(vname);
                        vcred.addElement(v);
                        pvevt.setAttachment(vcred);
                        smObject.queueEvent(pvevt);
						if(Debug.on) Debug.println(ModuleName,Debug.MOREINFO,"LOADED Voucher: " + vname);
                    }
                    else {
						if(Debug.on) Debug.println(ModuleName,Debug.MOREINFO,"DESTROYED voucher: " + vname);
						destroyVoucher(vname,v);
                    }
                }

				//Reconcile voucher directory with index
				
				for(String vname : vouchRep.keySet()) {
					Voucher vouch = vouchRep.get(vname);
					updateIndex(vname,vouch);
				}
				
                // Reconcile the index to the voucher directory
                Enumeration e = sphereVoucherMap.keys();

                Vector spRemList = new Vector(0,1);

				while(e.hasMoreElements())
                {
                    Object key = e.nextElement();
                    Vector vnames = sphereVoucherMap.get(key);
                    if(vnames == null)
                    {
                        spRemList.addElement(key);
                        continue;
                    }
                    int count = 0;
                    while(count < vnames.size())
                    {
                        String vname = vnames.elementAt(count).toString();
                        if(!(vouchRep.containsKey(vname)))
                            vnames.remove(count);
                        else
                            count++;
                    }
                    if(vnames.isEmpty())
                        spRemList.addElement(key);
                    sphereVoucherMap.put(key.toString(),vnames);
                }

				
				
				for(int i=0;i<spRemList.size();i++)
                    sphereVoucherMap.remove(spRemList.elementAt(i));
                Vector macRemList = new Vector(0,1);
                e = networkSphereMap.keys();
                while(e.hasMoreElements())
                {
                    Object key = e.nextElement();
                    Vector spnames = networkSphereMap.get(key);
                    if(spnames == null)
                    {
                        macRemList.addElement(key);
                        continue;
                    }
                    int count = 0;
                    while(count < spnames.size())
                    {
                        String spname = spnames.elementAt(count).toString();
                        if(!(sphereVoucherMap.containsKey(spname)))
                            spnames.remove(count);
                        else
                            count++;
                    }
                    if(spnames.isEmpty())
                        macRemList.addElement(key);
                    networkSphereMap.put(key.toString(),spnames);
                }
                for(int i=0;i<macRemList.size();i++)
                    networkSphereMap.remove(macRemList.elementAt(i));
				saveIndexToFile();
            }
        } catch(FileNotFoundException fnfe)
        {
            fnfe.printStackTrace();
        } catch(IOException ioe)
        {
            ioe.printStackTrace();
        } catch(Exception e)
        {
            e.printStackTrace();
        }
    }
    
    public static void storeVoucher(String name, Voucher v, boolean local)
    {
        if(name.startsWith("voucher_"))
            name = name.substring(8,name.length());
        try{
            String dir = "";
            if(local)
                dir = "vouchers/";
            else
                dir = "vouchers/foreign/";
            File f = new File(dir);
            if(!f.exists())
                f.mkdirs();
            String vouchee = new String(v.getVoucheeID());
            FileOutputStream fos;
            if(local)
                fos = new FileOutputStream(dir + v.getClass().getSimpleName() + ":" + name,true);
            else
                fos = new FileOutputStream(dir + "[" + vouchee + "]" + v.getClass().getSimpleName() + ":" + name,true);
            ObjectOutputStream oos = new ObjectOutputStream(fos);
            oos.writeObject(v);
            oos.flush();
            oos.reset();
            oos.close();
            fos.close();
            try{
                if(local)
                {
                    vouchRep.put(name,v);
                    //pmHandle.oneNegThread().controller.recordCredentials(name,v);
                }
            } catch(Exception e) {e.printStackTrace();}
        } catch(IOException ioe) {ioe.printStackTrace();}
    }
    
    public static void updateIndex(String name, Voucher v)
    throws IOException, ClassNotFoundException
    {
        byte[] netInfo = v.getSubField(VoucherOptions.NETWORK);
        if(netInfo == null)
            return;
        ByteArrayInputStream bais = new ByteArrayInputStream(netInfo);
        ObjectInputStream ois = new ObjectInputStream(bais);
        int num = ((Integer) ois.readObject()).intValue();
        for(int k=0;k<num;k++)
        {
            String spname = ois.readObject().toString();
            String macadd = ois.readObject().toString();
            Vector vlist = sphereVoucherMap.get(spname);
            if(vlist == null)
                vlist = new Vector(0,1);
            if(!(vlist.contains(name)))
            {
                vlist.addElement(name);
                sphereVoucherMap.put(spname,vlist);
            }
            Vector slist = networkSphereMap.get(macadd);
            if(slist == null)
                slist = new Vector(0,1);
            if(!(slist.contains(spname)))
            {
                slist.addElement(spname);
                networkSphereMap.put(macadd,slist);
            }
        }
        ois.close();
        bais.close();
        saveIndexToFile();
    }
    
    public static void saveIndexToFile()
    throws IOException, ClassNotFoundException
    {
		
		File vdir = new File("vouchers");
        if(!(vdir.exists()))
            vdir.mkdirs();
        Vector writtenVouchers = new Vector(0,1);
        FileOutputStream fos = new FileOutputStream("vouchers/index");
        ObjectOutputStream oos = new ObjectOutputStream(fos);
        Enumeration e = networkSphereMap.keys();
        
		while(e.hasMoreElements())
        {
            String mac = e.nextElement().toString();
            oos.writeObject(mac);
            oos.flush();
            oos.reset();
            Vector spnames = networkSphereMap.get(mac);
            if(spnames == null || spnames.size() == 0)
            {
                oos.writeObject("<SEP>");
                oos.flush();
                oos.reset();
                continue;
            }
            for(int i=0;i<spnames.size();i++)
            {
                String spname = spnames.elementAt(i).toString();
                oos.writeObject(spname);
                oos.flush();
                oos.reset();
                Vector vnames = sphereVoucherMap.get(spname);
                if(vnames == null || vnames.size() == 0)
                {
                    if(i == spnames.size() -1)
                        oos.writeObject("<SEP>");
                    else
                        oos.writeObject("<SUB-SEP>");
                    oos.flush();
                    oos.reset();
                    continue;
                }
                for(int j=0;j<vnames.size();j++)
                {
                    String vname = vnames.elementAt(j).toString();
                    if(!(writtenVouchers.contains(vname)))
                    {
                        oos.writeObject(vname);
                        oos.flush();
                        oos.reset();
                        writtenVouchers.addElement(vname);
                    }
                }
                if(i == spnames.size() -1)
                    oos.writeObject("<SEP>");
                else
                    oos.writeObject("<SUB-SEP>");
                oos.flush();
                oos.reset();
            }
        }
        oos.close();
        fos.close();
    }
    public static Voucher retreiveVoucher(String name)
    {
        if(name.startsWith("voucher_"))
            name = name.substring(8,name.length());
        Voucher retv = vouchRep.get(name);
        long currDate = (new Date()).getTime();
        long vSDate = retv.getStartDateAndTimeAsLong();
        long vEDate = retv.getEndDateAndTimeAsLong();
        if((currDate < vSDate) || (currDate > vEDate))
        {
            if(currDate > vEDate)
            {
                Voucher exp = vouchRep.remove(name);
                destroyVoucher(name,exp);
            }
            return null;
        }
        return retv;
    }
    
    public static void destroyVoucher(String name, Voucher v)
    {
        File f = new File("vouchers/" + v.getClass().getSimpleName() + ":" + name);
        f.delete();
        Enumeration<String> macs = networkSphereMap.keys();
        while(macs.hasMoreElements())
        {
            Vector spheres = networkSphereMap.get(macs.nextElement());
            if(spheres == null)
                continue;
            for(int i=0;i<spheres.size();i++)
            {
                String sphere = spheres.elementAt(i).toString();
                Vector vouchers = sphereVoucherMap.get(sphere);
                if(vouchers == null)
                {
                    if(sphereVoucherMap.containsKey(sphere))
                        sphereVoucherMap.remove(sphere);
                    continue;
                }
                if(vouchers.contains(name))
                {
                    vouchers.removeElementAt(vouchers.indexOf(name));
                    if(vouchers.isEmpty())
                        sphereVoucherMap.remove(sphere);
                }
            }
        }
        Vector macRemList = new Vector(0,1);
        Enumeration e = networkSphereMap.keys();
        while(e.hasMoreElements())
        {
            Object key = e.nextElement();
            Vector spnames = networkSphereMap.get(key);
            if(spnames == null)
            {
                macRemList.addElement(key);
                continue;
            }
            int count = 0;
            while(count < spnames.size())
            {
                String spname = spnames.elementAt(count).toString();
                if(!(sphereVoucherMap.containsKey(spname)))
                    spnames.remove(count);
                else
                    count++;
            }
            if(spnames.isEmpty())
                macRemList.addElement(key);
            networkSphereMap.put(key.toString(),spnames);
        }
        for(int i=0;i<macRemList.size();i++)
            networkSphereMap.remove(macRemList.elementAt(i));
        try{
            PolicyEvent pvevt = new PolicyEvent(new EventSubType(EventSubType.UNREGISTER));
            Vector vcred = new Vector(2,0);
            vcred.addElement(name);
            vcred.addElement(v);
            pvevt.setAttachment(vcred);
            smObject.queueEvent(pvevt);
            //pmHandle.oneNegThread().controller.expungeCredentials(name,v);
            saveIndexToFile();
        } catch(Exception ex) {ex.printStackTrace();}
    }
    
    public VoucherManager(SphereManager sm, PolicyManager pm)
    {
        smObject = sm;
        spherePassword = sm.password;
		
        pmHandle = pm;
        smObject.queueEvent(new RegistryEvent(this));
        if(Debug.on)
            Debug.println(ModuleName,Debug.INFO, "Initialized");
        loadPublicKeys();
        loadVouchers();
        (new Thread(this,"VoucherManager")).start();
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				this,		// createdObject
				sm, 		// creatorObject
				sm			// unknown conditionEvent
				);
    }
    
    static String voucherCertificate(Voucher v)
    {
        byte[] carr = v.getSubField(VoucherOptions.CERTIFICATE);
        if(carr == null)
            return null;
        String cert = new String(carr);
        java.util.StringTokenizer st = new java.util.StringTokenizer(cert,"(");
        st.nextToken();
        String args = st.nextToken();
        st = new java.util.StringTokenizer(args,",)");
        cert = st.nextToken();
        if(cert.startsWith("'"))
            cert = cert.substring(1);
        if(cert.endsWith("'"))
            cert = cert.substring(0,cert.length()-1);
        return cert;
    }
    
    public static String generateName(Voucher v)
    {
        String name = "";
        if(v instanceof LocationVoucher || v instanceof SocialVoucher)
        {
            try{
                //name = pmHandle.oneNegThread().controller.voucherCertificate(v);
                name = voucherCertificate(v);
                if(name == null || name.equals(""))
                {
                    if(v instanceof LocationVoucher)
                        name = "miscLocationVoucher";
                    else if(v instanceof SocialVoucher)
                        name = "miscSocialVoucher";
                    else
                        name = "miscVoucher";
                }
            } catch(Exception e) {e.printStackTrace();}
        }
        else
            name = "miscVoucher";
        boolean first = true;
        int count = 0;
        while(true)
        {
            if(vouchRep.containsKey(name))
            {
                if(first)
                {
                    name = name + "_" + count;
                    first = false;
                    count++;
                }
                else
                {
                    int occ = name.lastIndexOf('_');
                    name = name.substring(0,occ) + "_" + count;
                    count++;
                }
            }
            else
                break;
        }
        return name;
    }
    
    public void queueEvent(Event evt)
    {
		logEventQueued(evt);		// logging trace for analyzer
        synchronized(eventQueue) {
            eventQueue.offer(evt);
            eventQueue.notifyAll();
        }
    }
    
    public int [] getEventInterest()
    {
        return new int[] {EventType.MEMBERSHIP, EventType.CREDENTIAL};
    }
    
    public String[] getUserInterest()
    {
        return null;
    }

    public static void savePublicKey(String sid, String filename, byte[] fbytes)
    {
        File dir = new File("keys/");
        if(!dir.exists())
            dir.mkdir();
        try{
            FileOutputStream fos = new FileOutputStream("keys/" + filename);
            DataOutputStream dos = new DataOutputStream(fos);
            dos.write(fbytes);
            dos.close();
            fos.close();
        } catch(IOException ioe) {
            ioe.printStackTrace();
        }
        sphereCertMap.put(sid,"keys/" + filename);
    }

    public static void loadPublicKeys()
    {
        String negTest = SpherePrefs.getProperty("NegotiationTesting");
        if(negTest != null && negTest.equals("on"))
            return;
        
        File dir = new File("keys/");
        Vector add = new Vector(0,1);
        Vector tadd = new Vector(0,1);
        if(dir.exists())
        {
            File[] keyfiles = dir.listFiles();
            int nkeys = keyfiles.length;
            for(int i=0;i<nkeys;i++)
            {
                String filename = keyfiles[i].getName();
                StringTokenizer st = new StringTokenizer(filename,":PublicKey");
                String spname = st.nextToken();
                sphereCertMap.put(spname,"keys/" + filename);
                String keyname = "PublicKey:" + filename;
                add.addElement("file('" + filename + "','keys/')");
                add.addElement("possess('" + keyname + "')");
                add.addElement("possess('" + filename + "')");
                add.addElement("possess('" + spname + "','" + keyname + "')");
                String antecedent = "voucherKey(V,'" + keyname + "')";
                String consequent = "voucher(V,A,'" + spname + "')";
                add.addElement(antecedent + " :- " + consequent);
                add.addElement("publicKey('" + keyname + "','" + filename + "','keys/')");
                Vector tv = new Vector(3,0);
                tv.addElement("'" + spname + "'");
                tv.addElement("verifiable('" + spname + "',V)");
                tv.addElement(consequent);
                tadd.addElement(tv);
                tv = new Vector(3,0);
                tv.addElement("'" + spname + "'");
                tv.addElement("verifiable(V)");
                tv.addElement(consequent);
                tadd.addElement(tv);
                consequent = "voucher(V,'" + spname + "')";
                add.addElement(antecedent + " :- " + consequent);
                tv = new Vector(3,0);
                tv.addElement("'" + spname + "'");
                tv.addElement("verifiable('" + spname + "',V)");
                tv.addElement(consequent);
                tadd.addElement(tv);
                tv = new Vector(3,0);
                tv.addElement("'" + spname + "'");
                tv.addElement("verifiable(V)");
                tv.addElement(consequent);
                tadd.addElement(tv);
            }
        }
        String havecert = SpherePrefs.getProperty("HaveCertificates");
        if(havecert != null)
        {
            StringTokenizer certs = new StringTokenizer(havecert,",");
            while(certs.hasMoreTokens())
            {
                String spname = certs.nextToken();
                if(!certs.hasMoreTokens())
                    break;
                String filename = certs.nextToken();
                if(!sphereCertMap.containsKey(spname))
                {
                    sphereCertMap.put(spname,filename);
                    File fil = new File(filename);
                    String fullname = new String(filename);
                    filename = fil.getName();
                    String dirname = fullname.substring(0,fullname.length()-filename.length()-1);
                    String keyname = "PublicKey:" + spname + ":" + filename;
                    add.addElement("file('" + filename + "','" + dirname + "')");
                    add.addElement("possess('" + keyname + "')");
                    add.addElement("possess('" + filename + "')");
                    add.addElement("possess('" + spname + "','" + keyname + "')");
                    String antecedent = "voucherKey(V,'" + keyname + "')";
                    String consequent = "voucher(V,A,'" + spname + "')";
                    add.addElement(antecedent + " :- " + consequent);
                    add.addElement("publicKey('" + keyname + "','" + filename + "','" + dirname + "')");
                    Vector tv = new Vector(3,0);
                    tv.addElement("'" + spname + "'");
                    tv.addElement("verifiable('" + spname + "',V)");
                    tv.addElement(consequent);
                    tadd.addElement(tv);
                    tv = new Vector(3,0);
                    tv.addElement("'" + spname + "'");
                    tv.addElement("verifiable(V)");
                    tv.addElement(consequent);
                    tadd.addElement(tv);
                    consequent = "voucher(V,'" + spname + "')";
                    add.addElement(antecedent + " :- " + consequent);
                    tv = new Vector(3,0);
                    tv.addElement("'" + spname + "'");
                    tv.addElement("verifiable('" + spname + "',V)");
                    tv.addElement(consequent);
                    tadd.addElement(tv);
                    tv = new Vector(3,0);
                    tv.addElement("'" + spname + "'");
                    tv.addElement("verifiable(V)");
                    tv.addElement(consequent);
                    tadd.addElement(tv);
                }
            }
        }
        String lsid = smObject.sid.toString();
        if(!sphereCertMap.containsKey(lsid))
        {
            String lfile = "PanoplyKeyStore";
            sphereCertMap.put(lsid, lfile);
            String keyname = "PublicKey:" + lfile;
            add.addElement("file('" + lfile + "','.')");
            add.addElement("possess('" + lfile + "')");
            add.addElement("possess('" + keyname + "')");
            String antecedent = "voucherKey(V,'" + keyname + "')";
            String consequent = "voucher(V,A,'" + lsid + "')";
            add.addElement(antecedent + " :- " + consequent);
            add.addElement("publicKey('" + keyname + "','" + lfile + "','.')");
            Vector tv = new Vector(3,0);
            tv.addElement("'" + lsid + "'");
            tv.addElement("verifiable('" + lsid + "',V)");
            tv.addElement(consequent);
            tadd.addElement(tv);
            tv = new Vector(3,0);
            tv.addElement("'" + lsid + "'");
            tv.addElement("verifiable(V)");
            tv.addElement(consequent);
            tadd.addElement(tv);
            consequent = "voucher(V,'" + lsid + "')";
            add.addElement(antecedent + " :- " + consequent);
            tv = new Vector(3,0);
            tv.addElement("'" + lsid + "'");
            tv.addElement("verifiable('" + lsid + "',V)");
            tv.addElement(consequent);
            tadd.addElement(tv);
            tv = new Vector(3,0);
            tv.addElement("'" + lsid + "'");
            tv.addElement("verifiable(V)");
            tv.addElement(consequent);
            tadd.addElement(tv);
        }
        Vector rem = new Vector(0,1);
        Vector all = new Vector(3,0);
        all.addElement(add);
        all.addElement(rem);
        all.addElement(tadd);
        PolicyEvent pevt = new PolicyEvent(new EventSubType(EventSubType.UPDATE));
        pevt.setAttachment(all);
        smObject.queueEvent(pevt);
    }
}
