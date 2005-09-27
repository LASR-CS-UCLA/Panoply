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

import panoply.security.PanoplyX509KeyManager;
import panoply.security.PanoplyX509TrustManager;
import panoply.security.PasswordField;
import panoply.sphere.Sphere;
import panoply.utils.debug.Debug;

/**
 * @author vrama
 *
 */
class Helper
{
    static char[] spherePassword;
    
    public Helper()
    {
    }
    
    static Certificate generateCert()
    {
        return null;
    }

    boolean attachCertToMessage(NegotiationMessage nm, int reqID, Certificate c)
    {
        if(c == null)
            return false;
        // Check if c is still valid. If it isn't, try to get a valid one.
        nm.attachExtra(reqID,c);
        return true;
    }
    
    // For now, let us just send a file as URL, and let the recipient download it
    boolean attachFileToMessage(NegotiationMessage nm, int reqID, String url)
    {
        if(url.equals(""))
            return false;
        // Make sure the permissions on the file are set correctly so that it is accessible 
        nm.attachExtra(reqID,url);
        return true;
    }
    
    boolean attachInfoToMessage(NegotiationMessage nm, int reqID, String s)
    {
        nm.attachExtra(reqID,s);
        return true;
    }
    
    static boolean validCertificate(Certificate c)
    {   // Do we really want this method to be static?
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
            return false;
        } catch (KeyStoreException kse) {
            return false;
        } catch (IOException ioe) {
            return false;
        } catch(CertificateException ce) {
            return false;
        }

        return true;
    }
    
    
}
