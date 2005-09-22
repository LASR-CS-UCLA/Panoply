/**
 * 
 */
package panoply.policy;

import java.security.cert.Certificate;

/**
 * @author vrama
 *
 */
class Helper
{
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
    
    static boolean verifyCertificate(Certificate c)
    {
        return true;
    }
    
    
}
