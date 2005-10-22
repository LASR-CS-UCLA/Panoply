/**
 * 
 */
package panoply.policy;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.security.cert.*;
import java.util.Hashtable;
import java.util.StringTokenizer;
import java.util.Vector;

import jpl.Query;

import panoply.event.DirectedEvent;
import panoply.event.EventReceiver;
import panoply.event.MembershipQueryResponse;
import panoply.event.StateEvent;
import panoply.event.MembershipQueryEvent;
import panoply.security.PanoplyX509KeyManager;
import panoply.security.PanoplyX509TrustManager;
import panoply.security.PasswordField;
import panoply.sphere.Sphere;
import panoply.sphere.SphereHandle;
import panoply.sphere.SphereID;
import panoply.sphere.SphereManager;
import panoply.utils.debug.Debug;
import sun.security.krb5.internal.crypto.l;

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
        list.addElement(list.elementAt(list.size()-1));
        for(int i=list.size()-1;i>0;i--)
            list.setElementAt(list.elementAt(i-1),i);
    }
    
    public Object dequeue()
    {
        return list.remove(list.elementAt(list.size()-1));
    }
}

class Helper
{
    static char[] spherePassword;
    static SphereManager smObject;
    static Hashtable stateMap;
    static boolean relSemaphore;
    static boolean stateSemaphore;
    static {
        stateMap = new Hashtable();
    }
        
    public Helper()
    {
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
    
    static String getStateParameter(EventReceiver sh, SphereID[] path, String var)
    {
        DirectedEvent de = new DirectedEvent(new StateEvent(var),path);
        stateSemaphore = true;
        sh.queueEvent(de);
        // Wait on flag
        System.out.println("Helper: Waiting for flag");
        while(stateSemaphore)
        {
            try {
                Thread.sleep(1000); //yield to other threads
            } catch (InterruptedException e) {}
        }
        System.out.println("Helper: Returning param flag");
        return stateMap.get(var).toString();
    }
    
    public static String getLocation()
    {
        SphereID[] path = new SphereID[1];
        path[0] = smObject.sid;
        String val = getStateParameter(smObject, path, "SphereClass");
        if(val.equals("location"))
            return smObject.sid.toString();
        else
        {
            Queue handles = new Queue();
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
                SphereHandle qh = (SphereHandle) handles.dequeue();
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
            }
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
            if(Debug.on) Debug.println("SSLContext cannot find JSSE protocols!");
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

        return true;
    }
    
}
