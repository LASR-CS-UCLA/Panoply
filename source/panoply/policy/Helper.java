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
        nm.attachExtra(reqID,c);
        return true;
    }
    
    static boolean verifyCertificate()
    {
        return true;
    }
    
    
}
