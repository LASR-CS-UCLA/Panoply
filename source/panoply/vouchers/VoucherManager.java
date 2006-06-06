package panoply.vouchers;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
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
import java.security.PublicKey;
import java.security.cert.Certificate;
import java.util.Date;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.StringTokenizer;
import java.util.Vector;

import panoply.policy.PolicyManager;
import panoply.sphere.SphereID;
import panoply.sphere.SphereManager;
import panoply.utils.debug.Debug;

public class VoucherManager
{
    static final String ModuleName = "VoucherManager";
    static char[] spherePassword;
    static SphereManager smObject;
    static PolicyManager pmHandle;
    static Hashtable<String,Voucher> vouchRep = new Hashtable<String,Voucher>();
    static Hashtable<String,Vector> networkSphereMap = new Hashtable<String,Vector>();
    static Hashtable<String,Vector> sphereVoucherMap = new Hashtable<String,Vector>();
    
    public static boolean validVoucher(Voucher v, String loc, String neg)
    {
        String vsrc = new String(v.getVoucherID());
        String vdst = new String(v.getVoucheeID());
        long currDate = (new Date()).getTime();
        long vSDate = v.getStartDateAndTimeAsLong();
        long vEDate = v.getEndDateAndTimeAsLong();
        if((currDate < vSDate) ||(currDate > vEDate))
            return false;
        PublicKey puk = null;
        KeyStore ks = null;
        FileInputStream fis = null;
        String als = "";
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
            if(v.verify(puk))
                return true;
        if(vsrc.equals(neg) && vdst.equals(loc) && v.verify(puk))
            return true;
        else
            return false;
    }
    
    // wpaKey: Typically 256 bit key, or 32 bytes
    public static void addNetworkInfoToVoucher(Voucher v, String spname, String mac, String essid, byte[] wpaKey)
    throws IOException, ClassNotFoundException
    {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream (baos);
        oos.writeObject(spname);
        oos.writeObject(mac);
        oos.writeObject(essid);
        oos.writeObject(wpaKey);
        v.appendSubField(VoucherOptions.NETWORK,baos.toByteArray());
    }
    
    public static void addNetworkInfoToVoucher(Voucher v, String spname[], String mac[], String essid[], byte[][] wpaKey)
    throws IOException, ClassNotFoundException
    {
        for(int i=0;i<spname.length;i++)
        {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ObjectOutputStream oos = new ObjectOutputStream (baos);
            oos.writeObject(spname);
            oos.writeObject(mac);
            oos.writeObject(essid);
            oos.writeObject(wpaKey);
            v.appendSubField(VoucherOptions.NETWORK,baos.toByteArray());
        }
    }
    
    public static SocialVoucher createVoucherWithNetworkInfo(SphereID ver, SphereID vee, Date start, Date end,
            String spname, String mac, String essid, byte[] wpaKey)
    throws IOException, ClassNotFoundException
    {
        SocialVoucher sv = new SocialVoucher(start,end,ver.toString(),vee.toString(),"");
        addNetworkInfoToVoucher(sv,spname,mac,essid,wpaKey);
        return sv;
    }
    
    public static SocialVoucher createVoucherWithNetworkInfo(SphereID ver, SphereID vee, Date start, Date end,
            String spname[], String mac[], String essid[], byte[][] wpaKey)
    throws IOException, ClassNotFoundException
    {
        SocialVoucher sv = new SocialVoucher(start,end,ver.toString(),vee.toString(),"");
        addNetworkInfoToVoucher(sv,spname,mac,essid,wpaKey);
        return sv;
    }
    
    public static Vector lookupNetworkInfoFromVoucher(String mac)
    {
        Vector ret = new Vector(0,1);
        Vector spnames = networkSphereMap.get(mac);
        for(int i=0;i<spnames.size();i++)
        {
            Vector vnames = sphereVoucherMap.get(spnames.elementAt(i));
            for(int j=0;j<vnames.size();j++)
            {
                StringTokenizer st = new StringTokenizer(vnames.elementAt(j).toString(),":");
                st.nextToken();
                try{
                    FileInputStream fis = new FileInputStream("vouchers/" + st.nextToken());
                    ObjectInputStream ois = new ObjectInputStream(fis);
                    Voucher v = (Voucher) ois.readObject();
                    ois.close();
                    fis.close();
                    byte[] netInfo = v.getSubField(VoucherOptions.NETWORK);
                    if(netInfo == null)
                        continue;
                    ByteArrayInputStream bais = new ByteArrayInputStream(netInfo);
                    ois = new ObjectInputStream(bais);
                    String spname = ois.readObject().toString();
                    String macadd = ois.readObject().toString();
                    String essid = ois.readObject().toString();
                    byte[] wpaKey = (byte[]) ois.readObject();
                    if(spname.equals(spnames.elementAt(i)))
                    {
                        Vector vec = new Vector(2,0);
                        vec.addElement(essid);
                        vec.addElement(wpaKey);
                        ret.addElement(vec);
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
                 * format :- {<MAC><nl>{<SN><nl><sub-separator>{<VN><nl>}*}*<separator>}*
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
                                if(o.toString().trim().equals("<SEP"))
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
                                    if(o.toString().trim().equals("<SUB-SEP>") || o.toString().trim().equals("<SEP"))
                                        break;
                                    String vname = new String(o.toString().trim());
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
                    if((vlist[i]).equals("index"))
                        continue;
                    FileInputStream fis = new FileInputStream("vouchers/" + vlist[i]);
                    ObjectInputStream ois = new ObjectInputStream(fis);
                    Voucher v = (Voucher) ois.readObject();
                    ois.close();
                    fis.close();
                    StringTokenizer vst = new StringTokenizer(vlist[i],":");
                    vst.nextToken();
                    String vname = vst.nextToken();
                    if(Debug.on) Debug.println(ModuleName,Debug.MOREINFO,"LOADED Voucher: " + vname);
                    if(validVoucher(v,"",""))
                    {
                        vouchRep.put(vname,v);
                        pmHandle.oneNegThread().controller.recordCredentials(vname,v);
                    }
                    else
                        destroyVoucher(vname,v);
                }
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
    
    public static void storeVoucher(String name, Voucher v)
    {
        vouchRep.put(name,v);
        try{
            File f = new File("vouchers/");
            if(!f.exists())
                f.mkdirs();
            FileOutputStream fos = new FileOutputStream("vouchers/" + v.getClass().getSimpleName() + ":" + name,true);
            ObjectOutputStream oos = new ObjectOutputStream(fos);
            oos.writeObject(v);
            oos.close();
            fos.close();
        } catch(IOException ioe) {ioe.printStackTrace();}
    }
    
    public static Voucher retreiveVoucher(String name)
    {
        Voucher retv = vouchRep.get(name);
        long currDate = (new Date()).getTime();
        long vSDate = retv.getStartDateAndTimeAsLong();
        long vEDate = retv.getEndDateAndTimeAsLong();
        if((currDate < vSDate) ||(currDate > vEDate))
        {
            Voucher exp = vouchRep.remove(name);
            destroyVoucher(name,exp);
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
            for(int i=0;i<spheres.size();i++)
            {
                String sphere = spheres.elementAt(i).toString();
                Vector vouchers = sphereVoucherMap.get(sphere);
                if(vouchers.contains(name))
                {
                    vouchers.removeElementAt(vouchers.indexOf(name));
                    if(vouchers.isEmpty())
                        sphereVoucherMap.remove(sphere);
                }
            }
        }
        try{
            pmHandle.oneNegThread().controller.expungeCredentials(name,v);
        } catch(Exception e) {e.printStackTrace();}
    }
    
    public VoucherManager(SphereManager sm, PolicyManager pm)
    {
        spherePassword = sm.password;
        pmHandle = pm;
        if(Debug.on)
            Debug.println(ModuleName,Debug.INFO, "Initialized");
        loadVouchers();
    }

}
