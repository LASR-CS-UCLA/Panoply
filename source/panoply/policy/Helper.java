/**
 * 
 */
package panoply.policy;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.UnrecoverableKeyException;
import java.security.cert.*;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.StringTokenizer;
import java.util.Vector;

import jpl.Query;

import panoply.event.CacheEvent;
import panoply.event.DirectedEvent;
import panoply.event.Event;
import panoply.event.EventReceiver;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.MembershipQueryResponse;
import panoply.event.StateEvent;
import panoply.event.MembershipQueryEvent;
import panoply.security.PanoplyX509KeyManager;
import panoply.security.PanoplyX509TrustManager;
import panoply.sphere.SphereHandle;
import panoply.sphere.SphereID;
import panoply.sphere.SphereManager;
import panoply.utils.debug.Debug;

import panoply.vouchers.LocationVoucher;
import panoply.vouchers.SocialVoucher;
import panoply.vouchers.Voucher;
import panoply.vouchers.VoucherOptions;



/**
 * @author vrama
 *
 */
class Queue
{
    Vector list;
    
    public Queue()
    {
        list = new Vector(0,1);
    }
    
    public boolean empty()
    {
        if(list.size() == 0)
            return true;
        else
            return false;
    }
    
    public void enqueue(Object o)
    {
        if(empty())
        {
            list.addElement(o);
            return;
        }
        list.addElement(list.elementAt(list.size()-1));
        for(int i=list.size()-2;i>0;i--)
            list.setElementAt(list.elementAt(i-1),i);
        list.setElementAt(o,0);
    }
    
    public Object dequeue()
    {
        if(empty())
            return null;
        return list.remove(list.size()-1);
    }
}

class EventTimer extends Thread
{
    static final String ModuleName = "EventTimer";
    long time;
    EventReceiver erobj;
    Event evt;
    
    public EventTimer(long t, EventReceiver er, Event e)
    {
        time = t;
        erobj = er;
        evt = e;
    }
    
    public void run()
    {
        if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Must send an Event after " + time + " seconds");
        try{
            sleep(1000*time);
        } catch(InterruptedException ie) {}
        erobj.queueEvent(evt);
    }
}

class Helper
{
    static final String ModuleName = "PolicyManagerHelper";
    static char[] spherePassword;
    static SphereManager smObject;
    static Hashtable stateMap;
    static Hashtable<String,Voucher> vouchRep = new Hashtable<String,Voucher>();
    static boolean relSemaphore;
    static boolean stateSemaphore;
    static Event returnEvent;
    static {
        stateMap = new Hashtable();
    }
        
    public Helper()
    {
    }
    
    public static void initProlog()
    {
        (new Query("set_prolog_flag(unknown,warning)")).oneSolution();
        (new Query("assert((user:message_hook(_,warning,_) :- !))")).oneSolution();
    }
    
    public static String sphereName(String sid)
    {
        StringTokenizer st = new StringTokenizer(sid,":");
        return st.nextToken();
    }
    
    public static int countFacts(String term)
    {
        Query pres = new Query("clause(" + term + ",P,Ref),clause_property(Ref, fact)");
        Hashtable[] h  = pres.allSolutions();
        if(h.length == 0)
            return 0;
        if(h[0].size() == 0)
            return 0;
        return h.length;
    }
    
    public static boolean execAction(String name, String param1, String param2)
    {
        if(name.equals("CacheEvent"))
        {
            CacheEvent ce = new CacheEvent(new Vector(0,1));
            ce.setSubType(EventSubType.RESPONSE);
            Event evt = new Event();
            StringTokenizer ptok = new StringTokenizer(param1,":");
            SphereID sid = new SphereID(ptok.nextToken());
            sid.setSphereVMID(ptok.nextToken());
            evt.eventproducer = sid;
            evt.visitedSphere(sid);
            smObject.queueEvent(new DirectedEvent(evt,ce));
        }
        else if(name.equals("Hint"))
        {
            String s[] = new String[2];
            s[0] = "hint";
            s[1] = param2;
            StateEvent se = new StateEvent(s);
            Event evt = new Event();
            StringTokenizer ptok = new StringTokenizer(param1,":");
            SphereID sid = new SphereID(ptok.nextToken());
            sid.setSphereVMID(ptok.nextToken());
            evt.eventproducer = sid;
            evt.visitedSphere(sid);
            //smObject.queueEvent(new DirectedEvent(evt,se));
            smObject.queueEvent(new DirectedEvent(returnEvent,se));
            if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Sending hint to " + param1 + " : " + param2);
        }
        else if(name.equals("Alert"))
        {
            String s[] = new String[2];
            s[0] = "alert";
            s[1] = param2;
            StateEvent se = new StateEvent(s);
            Event evt = new Event();
            StringTokenizer ptok = new StringTokenizer(param1,":");
            SphereID sid = new SphereID(ptok.nextToken());
            sid.setSphereVMID(ptok.nextToken());
            evt.eventproducer = sid;
            evt.visitedSphere(sid);
            //smObject.queueEvent(new DirectedEvent(evt,se));
            smObject.queueEvent(new DirectedEvent(returnEvent,se));
            if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Sending alert to " + param1 + " : " + param2);
        }
        else if(name.equals("Event"))
        {
            StringTokenizer st = new StringTokenizer(param1,":");
            String type = st.nextToken();
            String subtype = st.nextToken();
            String usertype = st.nextToken();
            int t = Integer.parseInt(param2);
            /*if(t > 0)
            {
                if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Must send an Event after " + t + " seconds");
                try {
                    Thread.sleep(1000*t);
                } catch (InterruptedException e) {}
            }*/
            EventType et = new EventType(EventType.parseEventType(type));
            EventSubType est = new EventSubType(EventSubType.parseEventSubType(subtype));
            Event evt = new Event(et,est);
            evt.setUserType(new String(usertype));
            if(t > 0)
                (new EventTimer(t,smObject,evt)).start();
            else
                smObject.queueEvent(evt);
        }
        return true;
    }
    
    static String getStateParameter(EventReceiver sh, SphereID[] path, String var)
    {
        DirectedEvent de = new DirectedEvent(new StateEvent(var),path);
        stateSemaphore = true;
        sh.queueEvent(de);
        // Wait on flag
        if(Debug.on) Debug.println(ModuleName,Debug.EXTRAINFO,"Waiting for flag");
        while(stateSemaphore)
        {
            try {
                Thread.sleep(1000); //yield to other threads
            } catch (InterruptedException e) {}
        }
        if(Debug.on) Debug.println(ModuleName,Debug.EXTRAINFO,"Returning param flag");
        return stateMap.get(var).toString();
    }
    
    public static String getLocationSphere()
    {
        SphereID[] path = new SphereID[1];
        path[0] = smObject.sid;
        String val = getStateParameter(smObject, path, "SphereClass");
        if(val.equals("location"))
            return smObject.sid.toString();
        else
        {
            // Shelved for the time being
            /*Queue handles = new Queue();
            Queue paths = new Queue();
            // Find parents and add to q
            MembershipQueryEvent mqe = new MembershipQueryEvent();
            relSemaphore = true;
            smObject.queueEvent(mqe);
            while(relSemaphore)
            {
                try {
                    Thread.sleep(1000); //yield to other threads
                } catch (InterruptedException e) {}
            }
            MembershipQueryResponse mqr = (MembershipQueryResponse) stateMap.get("relations");
            SphereHandle[][] sh = (SphereHandle[][]) mqr.getAttachment();
            path = mqr.getVisitedSpheres();
            for(int i=0;i<sh[0].length;i++)
            {
                handles.enqueue(sh[0][i]);
                paths.enqueue(path.clone());
            }
            while(!handles.empty())
            {
                Object hdeq = handles.dequeue();
                SphereHandle qh = (SphereHandle) hdeq;
                SphereID[] qp = (SphereID[]) paths.dequeue();
                val = getStateParameter(qh, qp, "SphereClass");
                if(val.equals("location"))
                    return qh.getSphereid().toString();
                qh.queueEvent(mqe);
                while(relSemaphore)
                {
                    try {
                        Thread.sleep(1000); //yield to other threads
                    } catch (InterruptedException e) {}
                }
                mqr = (MembershipQueryResponse) stateMap.get("relations");
                sh = (SphereHandle[][]) mqr.getAttachment();
                path = mqr.getVisitedSpheres();
                for(int i=0;i<sh[0].length;i++)
                {
                    handles.enqueue(sh[0][i]);
                    paths.enqueue(path.clone());
                }
            }*/
        }
        return "unknown";
    }
    
    static Certificate getCert(String cname)
    {
        if(cname.equals(""))
            return null;
        KeyStore ks = null;
        FileInputStream fis = null;
        PanoplyX509KeyManager pkm = null;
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
                pkm = new PanoplyX509KeyManager(ks, spherePassword);    // create PKM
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
        X509Certificate[] cert = pkm.getCertificateChain(cname);
        if(cert == null)
            return null;
        if(Debug.on)
            Debug.println(ModuleName,Debug.MOREINFO,"Certificate " + cname + " available");
        return cert[0];
    }

    static NegotiationMessage attachCertToMessage(NegotiationMessage nm, int reqID, Certificate c)
    {
        // Check if c is still valid. If it isn't, try to get a valid one.
        if(c != null)
            nm.attachExtra(reqID,c);
        return nm;
    }
    
    // For now, let us just send a file as URL, and let the recipient download it
    static boolean attachFileToMessage(NegotiationMessage nm, int reqID, String url)
    {
        if(url.equals(""))
            return false;
        // Make sure the permissions on the file are set correctly so that it is accessible 
        nm.attachExtra(reqID,url);
        return true;
    }
    
    static boolean attachInfoToMessage(NegotiationMessage nm, int reqID, String s)
    {
        nm.attachExtra(reqID,s);
        return true;
    }
    
    static boolean validCertificate(Certificate c)
    {   // Do we really want this method to be static?
        if(c == null)
            return false;
        FileInputStream fis = null;
        KeyStore ks = null;
        PanoplyX509TrustManager ptm = null;
        
        try {            
            if(c instanceof X509Certificate)
            {
                X509Certificate xc = (X509Certificate) c;
                xc.checkValidity();
            }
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
            
            ptm = new PanoplyX509TrustManager(ks); //create PTM
            X509Certificate x5c[] = new X509Certificate[1];
            x5c[0] = (X509Certificate) c;
            ptm.checkServerTrusted(x5c,"");     // Use this only for single certificates, not for certificate chains
        } catch (NoSuchAlgorithmException NSAE) {
            if(Debug.on)
                NSAE.printStackTrace();
            return false;
        } catch (KeyStoreException kse) {
            if(Debug.on)
                kse.printStackTrace();
            return false;
        } catch (IOException ioe) {
            if(Debug.on)
                ioe.printStackTrace();
            return false;
        } catch(CertificateException ce) {
            if(Debug.on)
                ce.printStackTrace();
            return false;
        }

        if(Debug.on)
            Debug.println(ModuleName,Debug.MOREINFO,"Certificate validated");
        return true;
    }

    static boolean validVoucher(Voucher v, String loc, String neg)
    {
        String vsrc = new String(v.getVoucherID());
        String vdst = new String(v.getVoucheeID());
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
        if(vsrc.equals(neg) && vdst.equals(loc) && v.verify(puk))
            return true;
        else
            return false;
    }
    
    static NegotiationMessage attachLocVoucher(NegotiationMessage nm, int reqID, String src, String dst, String loc)
    {
        String locs = getLocationSphere();
        if(locs.equals("unknown"))
            locs = loc;
        LocationVoucher lv = new LocationVoucher(src,dst,"");
        lv.appendSubField(VoucherOptions.CERTIFICATE,(new String("locationSphere('" + locs + "')")).getBytes());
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
                lv.sign(prk);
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
        nm.attachExtra(reqID,lv.getData());
        if(Debug.on)
            Debug.println(ModuleName,Debug.MOREINFO,"Found a suitable location voucher");
        return nm;
    }
    
    static NegotiationMessage attachSocVoucher(NegotiationMessage nm, int reqID, String src, String dst, String group)
    {
        SocialVoucher sv = new SocialVoucher(src,dst,"");
        sv.appendSubField(VoucherOptions.CERTIFICATE,(new String("socialSphere('" + group + "')")).getBytes());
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
                sv.sign(prk);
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
        nm.attachExtra(reqID,sv.getData());
        if(Debug.on)
            Debug.println(ModuleName,Debug.MOREINFO,"Found a suitable social voucher");
        return nm;
    }
    
    static void storeVoucher(String name, Voucher v)
    {
        vouchRep.put(name,v);
    }
    
    static Voucher retreiveVoucher(String name)
    {
        return vouchRep.get(name);
    }
}
