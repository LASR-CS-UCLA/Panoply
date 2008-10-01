/* This file contains definition for the Controller layer of the 
 * policy manager, which is passed messages by the front end,
 * maintains request and offer history through a negotiation, guides
 * the negotiation strategy, and runs queries to the policy engine
 * for decision making. Formation and disassembling of negotiation
 * messages is a function of this layer.
 * 
 * @author vrama
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */

package panoply.policy;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Vector;

import jpl.Compound;
import jpl.Term;
import jpl.Util;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.event.MemberEvent;
import panoply.sphere.SpherePrefs;
import panoply.utils.StringTokenizer;
import panoply.utils.debug.Debug;
import panoply.vouchers.LocationVoucher;
import panoply.vouchers.SocialVoucher;
import panoply.vouchers.Voucher;
import panoply.vouchers.VoucherManager;
import panoply.vouchers.VoucherOptions;
import analyzer.object.DefaultStatelessAnalyzerObject;

public class Controller extends DefaultStatelessAnalyzerObject
{
    public static final long serialVersionUID = 17299271176178L;
    static final String ModuleName = "PolicyManagerController";
	PolicyEngine pEngine;
	String localPolicy;
	Hashtable requestsMade;
	Hashtable reqMadeStatus;
	Hashtable requestsRecv;
	Hashtable reqRecvStatus;
	Hashtable assocMadeRecv;
    Hashtable assocRecvMade;
    Hashtable backupReqRecv;
    Hashtable reqDeclineMesg;
    Hashtable alternativeRequests;
    Hashtable alternativeOffers;
    Hashtable alternativePolicies;
    static Hashtable grantedOffers;
    static Hashtable receivedOffers;
    Hashtable policyRequest;
    boolean negForMember;   // Indicates whether or not this is a negotiation for membership
    boolean success;        // Currently used to indicate whether or not a membership request succeeded
    String negThreadName;   // Name of the negotiation thread that calls this instance of Controller;
    String failureMessage = "";  // Use quotation marks around it when calling a Query
    boolean proofFirstPassFailed;
    NegotiationMessage pendingPoliciesMessage;
    NegotiationMessage pendingRequestsMessage;
    String spName = "";
    
	static int reqCount = Constants.startUniqueRequestIDCount;
    static int renegReqCount = Constants.startUniqueRenegotiationRequestIDCount;
    static int offCount = Constants.startUniqueOfferIDCount;
    static int localReqCount = Constants.startUniqueRequestIDCount-2;   // -1 is reserved for a NULL ID
	static final int MADE = 0;
	static final int RECV = 1;
	
	//Testing purposes
	int numAlts = 0;
	Hashtable<Integer,Integer> numAltsMap = new Hashtable<Integer,Integer>();
    Hashtable<String,Integer> subtreeDepthMap = new Hashtable<String,Integer>();
    Hashtable<String,Vector<String>> reqTree = new Hashtable<String,Vector<String>>();
    String reqTreeRoot = null;
    Hashtable<String,String> parentRef = new Hashtable<String,String>();
	int numAltsExmd = 0;
	int numAltsExmdValid = 0;
	int validAltsCounter = 0;
	int numIntReq = 0;
	int numIntReqSat = 0;
    int fullPolTreeDepth = 0;
    int numPolTreeNodesExamined = 0;

    public Controller(PolicyEngine peHandle)
    throws Exception
    {
        pEngine = peHandle;
        requestsMade = new Hashtable();
        requestsRecv = new Hashtable();
        reqMadeStatus = new Hashtable();
        reqRecvStatus = new Hashtable();
        assocMadeRecv = new Hashtable();
        assocRecvMade = new Hashtable();
        backupReqRecv = new Hashtable();
        alternativeRequests = new Hashtable();
        alternativeOffers = new Hashtable();
        alternativePolicies = new Hashtable();
        if(grantedOffers == null)
            grantedOffers = new Hashtable();
        if(receivedOffers == null)
            receivedOffers = new Hashtable();
        reqDeclineMesg = new Hashtable();
        policyRequest = new Hashtable();
        success = false;
        negForMember = false;
        failureMessage = "";
    }
    
	public Controller(String parentName, String sphereName, PolicyEngine peHandle)
    throws Exception
	{
        negThreadName = parentName;
		//pEngine = new PolicyEngine(parentName);
        pEngine = peHandle;
		requestsMade = new Hashtable();
		requestsRecv = new Hashtable();
		reqMadeStatus = new Hashtable();
		reqRecvStatus = new Hashtable();
		assocMadeRecv = new Hashtable();
        assocRecvMade = new Hashtable();
        backupReqRecv = new Hashtable();
        alternativeRequests = new Hashtable();
        alternativeOffers = new Hashtable();
        alternativePolicies = new Hashtable();
        if(grantedOffers == null)
            grantedOffers = new Hashtable();
        if(receivedOffers == null)
            receivedOffers = new Hashtable();
        reqDeclineMesg = new Hashtable();
        policyRequest = new Hashtable();
        success = false;
        negForMember = false;
        failureMessage = "";
        spName = new String(sphereName);
        initDatabase(sphereName);

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);        
	}
    
    private void initDatabase(String sphereName)
    throws Exception
    {
        pEngine.initialize();
        localPolicy = SpherePrefs.getProperty("DefaultPolicyDatabase");
        if(localPolicy == null)
            return;
        File lp = new File(localPolicy);
        if(!lp.exists())
        {
            if(Debug.on)
                Debug.println(ModuleName,Debug.MOREINFO,"Initializing Policy Database for Negotiation");
            lp.createNewFile();
        }
        // Initializing local policy. May remove this later.
        pEngine.queryResult(localPolicy,"");
        //controller.addSrcToFile("'" + Sphere.getSpherename() + "'");
        addSrcToFile("'" + sphereName + "'");
    }
	
    void reset()
    {
        pEngine.resetDatabase();
		requestsMade = new Hashtable();
		requestsRecv = new Hashtable();
		reqMadeStatus = new Hashtable();
		reqRecvStatus = new Hashtable();
		assocMadeRecv = new Hashtable();
        assocRecvMade = new Hashtable();
        backupReqRecv = new Hashtable();
        alternativeRequests = new Hashtable();
        alternativeOffers = new Hashtable();
        alternativePolicies = new Hashtable();
        reqDeclineMesg = new Hashtable();
        policyRequest = new Hashtable();
        success = false;
        negForMember = false;
        failureMessage = "";
        /*try{
        	initDatabase(spName);
        } catch(Exception ioe) {ioe.printStackTrace();}*/
        pendingPoliciesMessage = null;
        pendingRequestsMessage = null;
        grantedOffers = new Hashtable();
        receivedOffers = new Hashtable();
    	reqCount = Constants.startUniqueRequestIDCount;
        renegReqCount = Constants.startUniqueRenegotiationRequestIDCount;
        offCount = Constants.startUniqueOfferIDCount;
        localReqCount = Constants.startUniqueRequestIDCount-2;
    	
        // Reset statistics
    	numAlts = 0;
    	numAltsMap = new Hashtable<Integer,Integer>();
        subtreeDepthMap = new Hashtable<String,Integer>();
        reqTree = new Hashtable<String,Vector<String>>();
        reqTreeRoot = null;
        parentRef = new Hashtable<String,String>();
    	numAltsExmd = 0;
    	numAltsExmdValid = 0;
    	validAltsCounter = 0;
    	numIntReq = 0;
    	numIntReqSat = 0;
        fullPolTreeDepth = 0;
        numPolTreeNodesExamined = 0;
    }
    
	void queueRequest(String val, int key, int ref, int flag)
	{
		if(flag == MADE)
		{
			if(requestsMade == null)
				requestsMade = new Hashtable();
			requestsMade.put(java.lang.Integer.toString(key),val);
			
            //Testing purposes
            String negTest = SpherePrefs.getProperty("NegotiationTesting");
            if(negTest != null && negTest.equals("on"))
            {
                if(ref >= Constants.startUniqueRequestIDCount)
                {
                    numIntReq++;
                    parentRef.put("M:"+key,"R:"+ref);
                    Vector children = reqTree.get("R:"+ref);
                    if(children == null)
                        children = new Vector(0,1);
                    children.addElement("M:"+key);
                    reqTree.put("R:"+ref,children);
                    if(reqTreeRoot == null)
                        reqTreeRoot = "R:"+ref;
                    subtreeDepthMap.put("M:"+key,0);
                }
            }
            
			assocMadeRecv.put(java.lang.Integer.toString(key),java.lang.Integer.toString(ref));
		}
		else
		{
			if(requestsRecv == null)
				requestsRecv = new Hashtable();
			requestsRecv.put(java.lang.Integer.toString(key),val);
            backupReqRecv.put(java.lang.Integer.toString(key),val);
            
            //Testing purposes
            String negTest = SpherePrefs.getProperty("NegotiationTesting");
            if(negTest != null && negTest.equals("on"))
            {
                parentRef.put("R:"+key,"M:"+ref);
                Vector children = reqTree.get("M:"+ref);
                if(children == null)
                    children = new Vector(0,1);
                children.addElement("R:"+key);
                reqTree.put("M:"+ref,children);
                if(reqTreeRoot == null)
                    reqTreeRoot = "M:"+ref;
            }
            
            assocRecvMade.put(java.lang.Integer.toString(key),java.lang.Integer.toString(ref));
		}
	}
	
	String getStoredRequest(int key, int flag)
	{
		if(flag == MADE)
		{
			if(requestsMade == null)
				return "";
            Object req = requestsMade.get(java.lang.Integer.toString(key));
            if(req == null)
                return "";
            else
                return req.toString();
		}
		else
		{
			if(requestsRecv == null)
				return "";
            Object req = requestsRecv.get(java.lang.Integer.toString(key));
            if(req == null)
                return "";
            else
                return req.toString();
		}
	}
    
    void appendMessage(int key, String mesg, int flag)
    {
        if(flag == RECV)
        {
            if(reqDeclineMesg == null)
                reqDeclineMesg = new Hashtable();
            Object curr = reqDeclineMesg.get(java.lang.Integer.toString(key));
            Vector v = new Vector(0,1);
            if(curr != null)
                v = (Vector) curr;
            v.addElement(mesg);
            reqDeclineMesg.put(java.lang.Integer.toString(key),v);
        }
    }
	
	boolean setReqStatus(int key, Object val, int flag)
	{
		if(flag == MADE)
		{
			if(reqMadeStatus == null)
				return false;
			if(reqMadeStatus.get(Integer.toString(key)) != null)
				reqMadeStatus.remove(java.lang.Integer.toString(key));
		    reqMadeStatus.put(java.lang.Integer.toString(key),val);
			return true;
		}
		else
		{
			if(reqRecvStatus == null)
				return false;
			if(reqRecvStatus.get(Integer.toString(key)) != null)
				reqRecvStatus.remove(java.lang.Integer.toString(key));
		    reqRecvStatus.put(java.lang.Integer.toString(key),val);
            
            //Testing purposes
            String negTest = SpherePrefs.getProperty("NegotiationTesting");
            if(negTest != null && negTest.equals("on"))
            {
                if(!(val.equals("false") || val.equals("")))
                {
                    if(numAltsMap.containsKey(key))
                    {
                        numAltsExmdValid = numAltsExmdValid + numAltsMap.get(key);
                        validAltsCounter++;
                    }
                }
            }
            
			return true;
		}
	}
    
    Object getReqStatus(int key, int flag)
    {
        if(flag == MADE)
        {
            if(reqMadeStatus == null)
                return "";
            return reqMadeStatus.get(java.lang.Integer.toString(key));
        }
        else
        {
            if(reqRecvStatus == null)
                return "";
            return reqRecvStatus.get(java.lang.Integer.toString(key));
        }
    }
	
	int uniqueReqID(String req)
	{
		reqCount++;
		return reqCount-1;
	}

    int uniqueLocalReqID(String req)
    {
        localReqCount--;
        return localReqCount+1;
    }

    int uniqueRenegReqID(String req)
    {
        renegReqCount++;
        return renegReqCount-1;
    }

    int uniqueOffID(String off)
    {
        offCount--;
        return offCount;
    }
    
    boolean localRequest(int id)
    {
        if(id < Constants.startUniqueRequestIDCount-1)
            return true;
        else
            return false;
    }
    
    boolean requestsRecvEmpty()
    {
        if(requestsRecv.size() == 0)
            return true;
        Enumeration e = requestsRecv.keys();
        while(e.hasMoreElements())
        {
            if(!localRequest(Integer.parseInt(e.nextElement().toString())))
                return false;
        }
        return true;
    }

    int computePolicyTreeDepth(String root)
    {
    	if(root == null)
		return 0;
        // Get subtree values and compute maximum
        Vector children = reqTree.get(root);
        int mydepth = 0;
        if(children == null)
        {
            if(!subtreeDepthMap.containsKey(root))
                return 0;
            mydepth = subtreeDepthMap.get(root);
            return mydepth;
        }
        if(subtreeDepthMap.containsKey(root))
            mydepth = subtreeDepthMap.get(root);
        int cs = children.size();
        int maxd = 0;
        for(int i=0;i<cs;i++)
        {
            String child = children.elementAt(i).toString();
            int di = computePolicyTreeDepth(child);
            if(di > maxd)
                maxd = di;
        }
        return maxd + mydepth;
    }
    
	NegotiationMessage createMessage(int type)
	{
		QueryResult res = pEngine.queryResult(localPolicy,"localSphereID(S)");
		String src = "";
		String dst = "";
		if(res.count == 1)
			src = (res.result[0].get("S")).toString();
		res = pEngine.queryResult("","negotiator('" + negThreadName + "',P)");
		if(res.count == 1)
			dst = (res.result[0].get("P")).toString();
		NegotiationMessage mesg = new NegotiationMessage(src, dst, type);
		mesg.sidType = Constants.SPHERE;
        mesg.didType = Constants.SPHERE;
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				mesg,	// createdObject
				this, 	// creatorObject
				null	// unknown conditionEvent
				);
        
        //Testing purposes
        String negTest = SpherePrefs.getProperty("NegotiationTesting");
        if(negTest != null && negTest.equals("on"))
        {
            if(type == NegotiationMessageType.TERMINATE)
                fullPolTreeDepth = computePolicyTreeDepth(reqTreeRoot);
        }
        
		return mesg;
	}
    
    NegotiationMessage createMessage(int type, int subtype)
    {
        QueryResult res = pEngine.queryResult(localPolicy,"localSphereID(S)");
        String src = "";
        String dst = "";
        if(res.count == 1)
            src = (res.result[0].get("S")).toString();
        res = pEngine.queryResult("","negotiator('" + negThreadName + "',P)");
        if(res.count == 1)
            dst = (res.result[0].get("P")).toString();
        NegotiationMessage mesg = new NegotiationMessage(src, dst, type, subtype);
        mesg.sidType = Constants.SPHERE;
        mesg.didType = Constants.SPHERE;
        if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
                mesg,   // createdObject
                this,   // creatorObject
                null    // unknown conditionEvent
                );
        return mesg;
    }
    
    // Create message with source as negotiator and destination as local sphere;
    // This is for messages that we want to create locally in order to query; these won't be sent anywhere.
    NegotiationMessage createMessageReverse(int type)
    {
        QueryResult res = pEngine.queryResult(localPolicy,"localSphereID(S)");
        String src = "";
        String dst = "";
        if(res.count == 1)
            src = (res.result[0].get("S")).toString();
        res = pEngine.queryResult("","negotiator('" + negThreadName + "',P)");
        if(res.count == 1)
            dst = (res.result[0].get("P")).toString();
        NegotiationMessage mesg = new NegotiationMessage(dst, src, type);
        mesg.sidType = Constants.SPHERE;
        mesg.didType = Constants.SPHERE;
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				mesg,	// createdObject
				this, 	// creatorObject
				null	// unknown conditionEvent
				);
        return mesg;
    }
    
    Vector getPredicatesFromFile(String filename)
    throws Exception
    {
        FileReader fr = new FileReader(filename);
        BufferedReader br = new BufferedReader(fr);
        Vector preds = new Vector(0,1);
        String predlist = "";
        String s;
        while(true)
        {
            s = br.readLine();
            if(s == null)
                break;
            s = s.trim();
            predlist = predlist + s;
        }
        StringTokenizer st = new StringTokenizer(predlist,".");
        while(st.hasMoreTokens())
            preds.addElement((st.nextToken()).toString() + ".");
        br.close();
        fr.close();
        return preds;
    }

    void addSrcToFile(String src)
    throws Exception
    {
        pEngine.addStatement("sphere(" + src + ")");
        pEngine.replaceStatement("localSphereID(" + src + ")");
        /*Vector preds = getPredicatesFromFile(localPolicy);
        QueryResult qr = pEngine.queryResult(localPolicy,"localSphereID(S)");
        boolean mark[];
        boolean flag = false;
        if(!(qr.count == 1 && ((qr.result[0].get("S")).toString()).equals(src)))
        {
            preds.insertElementAt("localSphereID(" + src + ").",0);
            mark = new boolean[preds.size()];
            mark[0] = false;
            for(int i=1;i<preds.size();i++)
            {
                String pred = (preds.elementAt(i)).toString();
                if(pred.startsWith("localSphereID("))
                    mark[i] = true;
                else
                    mark[i] = false;
            }
            Vector npreds = new Vector(0,1);
            for(int i=0;i<preds.size();i++)
                if(!mark[i])
                    npreds.addElement(preds.elementAt(i));
            preds = npreds;
            flag = true;
        }
        if(flag)
        {
            FileWriter fw = new FileWriter(localPolicy);
            for(int i=0;i<preds.size();i++)
                if(i == preds.size()-1)
                    fw.write((preds.elementAt(i)).toString());
                else
                    fw.write((preds.elementAt(i)).toString() + "\n");
            fw.close();
        }*/
    }

    void addDstToFile(String dest)
    throws Exception
    {
        pEngine.addStatement("sphere(" + dest + ")");
        pEngine.addStatement("negotiator('" + negThreadName + "'," + dest + ")");
        /*pEngine.replaceStatement("negotiator(" + dest + ")");
        Vector preds = getPredicatesFromFile(localPolicy);
        QueryResult qr = pEngine.queryResult(localPolicy,"negotiator(S)");
        boolean mark[];
        boolean flag = false;
        if(!(qr.count == 1 && ((qr.result[0].get("S")).toString()).equals(dest)))
        {
            preds.insertElementAt("negotiator(" + dest + ").",0);
            mark = new boolean[preds.size()];
            mark[0] = false;
            for(int i=1;i<preds.size();i++)
            {
                String pred = (preds.elementAt(i)).toString();
                if(pred.startsWith("negotiator("))
                    mark[i] = true;
                else
                    mark[i] = false;
            }
            Vector npreds = new Vector(0,1);
            for(int i=0;i<preds.size();i++)
                if(!mark[i])
                    npreds.addElement(preds.elementAt(i));
            preds = npreds;
            flag = true;
        }
        if(flag)
        {
            FileWriter fw = new FileWriter(localPolicy);
            for(int i=0;i<preds.size();i++)
                if(i == preds.size()-1)
                    fw.write((preds.elementAt(i)).toString());
                else
                    fw.write((preds.elementAt(i)).toString() + "\n");
            fw.close();
        }*/
    }

    void assertCandidacy(String sid)
    {
        pEngine.addStatement("candidateSphere(" + sid + ")");
    }
    
    void addMemberRequestToFile()
    throws Exception
    {
        String reqFileName = SpherePrefs.getProperty("PolicyTestRequests");
        if(reqFileName != null && !reqFileName.equals(""))
        {
            File reqFile = new File(reqFileName);
            if(reqFile.exists())
            {
                FileReader fr = new FileReader(reqFileName);
                BufferedReader br = new BufferedReader(fr);
                String s = "";
                while(true)
                {
                    s = br.readLine();
                    if(s == null)
                        break;
                    if(s.startsWith("%"))
                        continue;
                    s = s.trim();
                    pEngine.addStatementWithoutChaining(s);
                }
                br.close();
                fr.close();
            }
            return;
        }
        QueryResult qr = null;
        qr = pEngine.queryResult(localPolicy,"request(R,T)");
        boolean entryExists = false;
        for(int i=0;i<qr.count;i++)
        {
            if(((qr.result[0].get("R")).toString()).equals("member") &&
                    ((qr.result[0].get("T")).toString()).equals("r"))
            {
                entryExists = true;
                break;
            }
        }
        if(!entryExists)
            pEngine.addStatement("request(member,r)");
    }
    
    static String removeApostrophes(String ss)
    {
        String s = new String(ss);
        if(s.startsWith("'"))
            s = s.substring(1);
        int len = s.length() - 1;
        if(s.endsWith("'"))
            s = s.substring(0,len);
        return s;
    }
    
    public String voucherCertificate(Voucher v)
    {
        byte[] carr = v.getSubField(VoucherOptions.CERTIFICATE);
        if(carr == null)
            return null;
        String cert = new String(carr);
        cert = pEngine.getArgument(cert,1);
        cert = removeApostrophes(cert);
        return cert;
    }
    
    public void recordCredentials(String name, Object cred)
    {
        String negTest = SpherePrefs.getProperty("NegotiationTesting");
        if(negTest != null && negTest.equals("on"))
            return;
        
        name = removeApostrophes(name);
        if(cred instanceof X509Certificate)
        {
            X509Certificate xc = (X509Certificate) cred;
            String issuer = xc.getIssuerX500Principal().toString();
            issuer = removeApostrophes(issuer);
            pEngine.addStatement("certificate('" + name + "')");
            pEngine.addStatement("certificateIssuer('" + name + "','" + issuer + "')");
            pEngine.addStatement("possess('" + name + "')");
        }
        else if (cred instanceof X509Certificate[])
        {   // Check whether these assertions are consistent with certificate chain definitions
            X509Certificate[] xc = (X509Certificate[]) cred;
            String root = xc[xc.length - 1].getIssuerX500Principal().toString();
            root = removeApostrophes(root);
            pEngine.addStatement("certificate('" + name + "')");
            pEngine.addStatement("possess('" + name + "')");
            if(xc.length > 0)
            {
                pEngine.addStatement("certificateChain('" + name + "')");
                pEngine.addStatement("certificateChainRoot('" + name + "','" + root + "')");
            }
            for(int i=0;i<xc.length;i++)
            {
                String issuer = xc[i].getIssuerX500Principal().toString();
                issuer = removeApostrophes(issuer);
                String subject = xc[i].getSubjectX500Principal().toString();
                subject = removeApostrophes(subject);
                if(i == 0)
                    pEngine.addStatement("certificateIssuer('" + name + "','" + issuer + "')");
                else
                    pEngine.addStatement("certificateIssuer('" + name + "','" + issuer + "','" + subject + "')");
            }
        }
        else if(cred instanceof Voucher)
        {
            if(!name.startsWith("voucher_"))
                name = "voucher_" + name;
            Voucher v = (Voucher) cred;
            String ver = new String(v.getVoucherID());
            ver = removeApostrophes(ver);
            String vee = new String(v.getVoucheeID());
            vee = removeApostrophes(vee);
            pEngine.addStatement("possess('" + name + "')");
            QueryResult lq = pEngine.queryResult("","localSphereID(S)");
            String localID = "";
            if(lq.count == 1)
                localID = lq.result[0].get("S").toString();
            if(cred instanceof LocationVoucher)
            {
                pEngine.addStatement("locationVoucher('" + name + "','" + ver + "','" + vee + "')");
                if(localID.equals("'" + vee + "'"))
                    pEngine.addStatement("locationVoucher('" + name + "','" + ver + "')");
                String locert = new String(((LocationVoucher) cred).getSubField(VoucherOptions.CERTIFICATE));
                String vloc = pEngine.getArgument(locert,1);
                vloc = removeApostrophes(vloc);
                pEngine.addStatement("locationCertification('" + name + "','" + vloc + "')");
            }
            else if(cred instanceof SocialVoucher)
            {
                String grcert = new String(((SocialVoucher) cred).getSubField(VoucherOptions.CERTIFICATE));
                pEngine.addStatement(grcert);
                String vgrp = pEngine.getArgument(grcert,1);
                vgrp = removeApostrophes(vgrp);
                pEngine.addStatement("socialVoucher('" + name + "','" + vgrp + "')");
                pEngine.addStatement("socialVoucher('" + name + "','" + vgrp + "','" + ver + "','" + vee + "')");
                if(localID.equals("'" + vee + "'"))
                    pEngine.addStatement("socialVoucher('" + name + "','" + vgrp + "','" + ver + "')");
                Vector certlist = new Vector(0,1);
                certlist.addElement(((SocialVoucher) cred).extractSubField(VoucherOptions.CERTIFICATE));
                while(true)
                {
                    byte ncbyte[] = ((SocialVoucher) cred).extractSubField(VoucherOptions.CERTIFICATE);
                    if(ncbyte == null)
                        break;
                    certlist.addElement(ncbyte);
                    String nextCert = new String(ncbyte);
                    String pred = pEngine.getPredName(nextCert) + "('" + name + "'";
                    //Compound c = (Compound) Util.textToTerm(nextCert);
                    Compound c = (Compound) pEngine.convertStringToTerm(nextCert);
                    for(int i=0;i<c.arity();i++)
                        pred = pred + ",'" + c.arg(i+1) + "'";
                    pred = pred + ")";
                    pEngine.addStatement(pred);
                }
                for(int i=0;i<certlist.size();i++)
                    ((SocialVoucher) cred).appendSubField(VoucherOptions.CERTIFICATE,(byte[])certlist.elementAt(i));
            }
            else
            {
                pEngine.addStatement("voucher('" + name + "','" + ver + "','" + vee + "')");
                if(localID.equals("'" + vee + "'"))
                    pEngine.addStatement("voucher('" + name + "','" + ver + "')");
            }
        }
    }
    
    public void expungeCredentials(String name, Object cred)
    {
        name = removeApostrophes(name);
        if(cred instanceof Voucher)
        {
            if(!name.startsWith("voucher_"))
                name = "voucher_" + name;
            Voucher v = (Voucher) cred;
            String ver = new String(v.getVoucherID());
            ver = removeApostrophes(ver);
            String vee = new String(v.getVoucheeID());
            vee = removeApostrophes(vee);
            pEngine.removeStatement("possess('" + name + "')");
            if(cred instanceof LocationVoucher)
            {
                pEngine.removeStatement("locationVoucher('" + name + "','" + ver + "','" + vee + "')");
                pEngine.removeStatement("locationVoucher('" + name + "','" + ver + "')");
                QueryResult qloc = pEngine.queryResult("","locationCertification('" + name + "',L)");
                if(qloc.count > 0)
                {
                    String vloc = removeApostrophes(qloc.result[0].get("G").toString());
                    pEngine.removeStatement("locationCertification('" + name + "','" + vloc + "')");
                }
            }
            else if(cred instanceof SocialVoucher)
            {
                QueryResult qgrp = pEngine.queryResult("","socialVoucher('" + name + "',G)");
                if(qgrp.count > 0)
                {
                    String grp = removeApostrophes(qgrp.result[0].get("G").toString());
                    pEngine.removeStatement("socialVoucher('" + name + "','" + grp + "')");
                }
                qgrp = pEngine.queryResult("","socialVoucher('" + name + "',G,'" + ver + "')");
                if(qgrp.count > 0)
                {
                    String grp = removeApostrophes(qgrp.result[0].get("G").toString());
                    pEngine.removeStatement("socialVoucher('" + name + "','" + grp + "','" + ver + "')");
                }
                qgrp = pEngine.queryResult("","socialVoucher('" + name + "',G,'" + ver + "','" + vee + "')");
                if(qgrp.count > 0)
                {
                    String grp = removeApostrophes(qgrp.result[0].get("G").toString());
                    pEngine.removeStatement("socialVoucher('" + name + "','" + grp + "','" + ver + "','" + vee + "')");
                }
            }
            else
            {
                pEngine.removeStatement("voucher('" + name + "','" + ver + "','" + vee + "')");
                pEngine.removeStatement("voucher('" + name + "','" + ver + "')");
            }
        }
    }
    
    void initialize(NegotiationMessage nmesg)
    {
        int size = nmesg.numberOfEntries();
        int[] ids = nmesg.entryIDs();
        String rqent[] = nmesg.entries();
        for(int i=0;i<size;i++)
        {
            // Parse 'extra'; check for strings and append them with colon delimiters
            Vector rex = nmesg.extras(ids[i]);
            String rq = rqent[i];
            for(int j=0;j<rex.size();j++)
            {
                Object re = rex.elementAt(j);
                if(re instanceof String)
                    rq = rq + Constants.DELIM + re.toString();
                else if(re instanceof Vector)
                    rq = rq + Constants.DELIM + ((Vector) re).elementAt(0);
            }
            queueRequest(rq,ids[i],-1,MADE);
            setReqStatus(ids[i],"",MADE);
        }
    }
    
	/* If initiating negotiation, figure out what to send
	 * (i.e. requests, queries, etc.); might require parameters
	 * like identity of the opposite party to be passed, which
	 * will be decided later.
	 */
	public NegotiationMessage initNegMesg()
	{
		String req;
		int id;
		NegotiationMessage init = createMessage(NegotiationMessageType.REQUEST);
        QueryResult res = null;
        res = pEngine.queryResult(localPolicy,"request(R,T)");
		if(res.count < 1)
			return null;
		//init.entry = new String[res.count];
		for(int i=0;i<res.count;i++)
		{
			req = (res.result[i].get("R")).toString();
			id = uniqueReqID(req);
            //Vector rst = pEngine.getTokens((Compound)Util.textToTerm(req));
            Vector rst = pEngine.getTokens((Compound) pEngine.convertStringToTerm(req));
			//init.addEntry(req, id);
            String rname = (rst.elementAt(0)).toString();
            init.addEntry(rname,id);
            init.addEntryRef(-1,id);
            String rs = rname;
            for(int j=1;j<rst.size();j++)
            {
                Object osup = getSupportObject((rst.elementAt(j)).toString());
                if(osup != null)
                    init.attachExtra(id, osup);
                // Try alternatives here in the 'else' part
                //init.attachExtra(id,(rst.elementAt(j)).toString());
                rs = rs + Constants.DELIM + (rst.elementAt(j)).toString();
            }
			init.setOption((res.result[i].get("T")).toString(), id);
			//queueRequest(req,id,-1,MADE);
			// Since we are sending this request, we don't need to store object associations
            queueRequest(rs,id,-1,MADE);
			setReqStatus(id,"",MADE);
		}
		
        // Requests unrelated to membership and join, and that are going to require alternative generation
        res = pEngine.queryResult("","localRequest(R,T)");
        if(res.count >= 1)
        {
            NegotiationMessage linit = createMessageReverse(NegotiationMessageType.REQUEST);
            //linit.entry = new String[res.count];
            int nid;
            for(int i=0;i<res.count;i++)
            {
                req = (res.result[i].get("R")).toString();
                Vector rst = pEngine.getTokens((Compound) pEngine.convertStringToTerm(req));
                String rname = (rst.elementAt(0)).toString();
                nid = uniqueLocalReqID(req);
                linit.addEntry(rname,nid);
                linit.addEntryRef(-1,nid);
                String rs = rname;
                for(int j=1;j<rst.size();j++)
                {
                    Object osup = getSupportObject((rst.elementAt(j)).toString());
                    if(osup != null)
                        linit.attachExtra(nid, osup);
                    // Try alternatives here in the 'else' part
                    //init.attachExtra(id,(rst.elementAt(j)).toString());
                    rs = rs + Constants.DELIM + (rst.elementAt(j)).toString();
                }
                linit.setOption((res.result[i].get("T")).toString(), nid);
            }
            NegotiationMessage reqs = serviceRequest(linit);
            if(reqs.getType() == NegotiationMessageType.REQUEST)
                init = init.append(reqs);
        }
		
        checkForOffers(init.getDst());
		return init;
	}

	private String actionType(String action)
	{
		//Compound c = (Compound) Util.textToTerm(action);
        Compound c = (Compound) pEngine.convertStringToTerm(action);
		if(c.arity() >= 2)
			return c.arg(2).toString();
		else
			return "";
	}
	
	public String action(String s)
	{
        //Compound c = (Compound) Util.textToTerm(s);
        Compound c = (Compound) pEngine.convertStringToTerm(s);
        if((pEngine.getPredName(s)).equals("action"))
        {
            String ret = "";
            for(int i=0;i<c.arity();i++)
            {
                if(i==0)
                    ret = c.arg(1).toString();
                else
                    ret = ret + "," + c.arg(i+1);
            }
            return ret;
        }
		/*if(s.startsWith("action"))
			return s.substring(7,s.length()-1);*/
		return null;
	}
	
	public String possession(String s)
	{
        //Compound c = (Compound) Util.textToTerm(s);
        Compound c = (Compound) pEngine.convertStringToTerm(s);
        if((pEngine.getPredName(s)).equals("possess"))
        {
            String ret = "";
            for(int i=0;i<c.arity();i++)
            {
                if(i==0)
                    ret = c.arg(1).toString();
                else
                    ret = ret + "," + c.arg(i+1);
            }
            return ret;
        }
		/*if(s.startsWith("possess"))
			return s.substring(8,s.length()-1);*/
		return null;
	}
	
    public String policy(String s)
    {
        StringTokenizer st = new StringTokenizer(s, Constants.DELIM);
        String ss = st.nextToken();
        //Compound c = (Compound) Util.textToTerm(s);
        Compound c = (Compound) pEngine.convertStringToTerm(ss);
        if((pEngine.getPredName(ss)).equals("policy"))
        {
            String ret = "";
            for(int i=0;i<c.arity();i++)
            {
                if(i==0)
                    ret = c.arg(1).toString();
                else
                    ret = ret + "," + c.arg(i+1);
            }
            return ret;
        }
        /*if(s.startsWith("possess"))
            return s.substring(8,s.length()-1);*/
        return null;
    }
    
    public boolean stateRequest(String s)
    {
        QueryResult qr = pEngine.queryResult("","statePred((" + s + "))");
        if(qr.count < 0)
            return false;
        else
            return true;
    }
    
    public boolean queryPred(String s)
    {   // This is sort of a hack. We may need to modify this later.
        if(possession(s) != null)
            return false;
        if(action(s) != null)
            return false;
        if(stateRequest(s))
            return false;
        else if(pEngine.requestable(s,""))
            return true;
        else
            return false;
    }
    
	public String format(String pred, String name)
	{
		/*if(pred.equals(""))
			return "true";
		// Convention is that 'sphere ID' will always be the first argument in a predicate
		if(pred.indexOf('(') == -1)
			return pred + "(" + name + ")";
		return pred.substring(0,pred.indexOf('(')+1) + name + "," + pred.substring(pred.indexOf('(')+1);*/
        if(name == null || name.equals(""))
            return pred;
        //Compound c = (Compound) Util.textToTerm(pred);
        Compound c = (Compound) pEngine.convertStringToTerm(pred);
        if((pEngine.getPredName(pred)).equals("action"))
        {
            String ret = "";
            for(int i=0;i<c.arity();i++)
            {
                if(i==0)
                {
                    String s = c.arg(1).toString();
                    if(s.equals("permission"))
                        ret = name + ",permission";
                }
                else
                {
                    if(ret.equals(""))
                        ret = c.arg(i+1).toString();
                    else
                        ret = ret + "," + c.arg(i+1);
                }
            }
            if(ret.equals(""))
                return pred;    // This should never happen
            ret = c.name() + "(" + ret + ")";
            return ret;
        }
        else if((pEngine.getPredName(pred)).equals("policy"))
        {
            String ret = name;
            c = (Compound) c.arg(1);
            for(int i=0;i<c.arity();i++)
                ret = ret + "," + c.arg(i+1);
            ret = c.name() + "(" + ret + ")";
            return ret;
        }
        else if((pEngine.getPredName(pred)).equals("obey"))
        {
            String ret = "";
            for(int i=0;i<c.arity();i++)
            {
                if(i==0)
                {
                    String s = c.arg(1).toString();
                    if(s.equals("permission"))
                        ret = name + ",permission";
                    else if(s.equals("order"))
                        ret = name;
                }
                else
                {
                    if(ret.equals(""))
                        ret = c.arg(i+1).toString();
                    else
                        ret = ret + "," + c.arg(i+1);
                }
            }
            if(ret.equals(""))
                return pred;    // This should never happen
            ret = c.name() + "(" + ret + ")";
            return ret;
        }
        else
        {
            String ret = name;
            for(int i=0;i<c.arity();i++)
                ret = ret + "," + c.arg(i+1);
            ret = c.name() + "(" + ret + ")";
            return ret;
        }
	}
	
	public String generateLocalQuery(NegotiationMessage recv, int id) 
	{   // 'id' is the array index of the entry we are interested in within the message 'recv'
		String query = "true";
		int num = recv.numberOfEntries();
		String ent[] = recv.entries();
		
		if(recv.getSrc() != null)
			if(recv.sidType == Constants.SPHERE)
				query = format("sphere", recv.getSrc());
		
		if(recv.getType() == NegotiationMessageType.REQUEST)
		{
            int eid[] = recv.entryIDs();
			if(id >= 0)
			{
				String op = null;
				Object opr = recv.getOption(eid[id]);
				if(opr.getClass() == (new String("")).getClass())
				    op = opr.toString();
				if(op == null || op.equals("r"))
				{
					String s = "";
					if((s = action(ent[id])) != null)
					{
					    Compound cact = (Compound) Util.textToTerm(ent[id]);
					    String actionMode = cact.arg(1).toString();
					    if(actionMode.equals("order")) {
                        //query = query + "," + format("obey(" + actionType(ent[id]) + ")",recv.getSrc());
						query = query + "," + format("obey(" + s + ")",recv.getSrc());
						query = query + "," + format("action(" + s + ")",recv.getSrc());}
					    else {
	                        query = query + "," + format("action(" + s + ")",recv.getSrc());
					    }
					}
					else if((s = possession(ent[id])) != null)
						query = query + ",possess(" + s + "), " + format("access(" + s + ")",recv.getSrc());
					else
						query = query + "," + format(ent[id],recv.getSrc());
				}
				else if(op.equals("q"))
                {
					query = query + "," + ent[id];
                    //Vector qelems = pEngine.getTokens((Compound)(Util.textToTerm(ent[id])));
                    Vector qelems = pEngine.getTokens((Compound)(pEngine.convertStringToTerm(ent[id])));
                    for(int i=0;i<qelems.size();i++)
                        query = query + "," + format("accessInfo(" + (qelems.elementAt(i)).toString() + ")",recv.getSrc());
                }
                Vector vp = recv.extras(eid[id]);
                for(int i=0;i<vp.size();i++)
                {
                    Object oi = vp.elementAt(i);
                    if(oi instanceof String)
                        query = query + "," + oi.toString();
                    if(oi instanceof Vector)
                    {
                        String desc = ((Vector) oi).elementAt(0).toString();
                        Object obj = ((Vector) oi).elementAt(1);
                        if((desc = checkSupportObject(desc,obj)) == null)
                        {
                            setReqStatus(eid[id],"false",RECV);
                            appendMessage(eid[id],"It cannot satisfy " + desc,RECV);
                            break;
                        }
                        else
                            query = query + "," + desc;
                    }
                }
                if(!query.equals("true") && query.startsWith("true,"))
                    query = query.substring(5);
				return query;
			}
			// Cycle through all requests
			for(int i=0;i<num;i++)
			{
				String op = null;	// For now, assume return value is a String
				Object opr = recv.getOption(eid[i]);
				if(opr.getClass() == (new String("")).getClass())
				    op = opr.toString();
				if(op == null || op.equals("r"))
				{
					String s = "";
					if((s = action(ent[i])) != null)
					{
                        Compound cact = (Compound) Util.textToTerm(ent[i]);
                        String actionMode = cact.arg(1).toString();
                        if(actionMode.equals("order")) {
						//query = query + "," + format("obey(" + actionType(ent[i]) + ")",recv.getSrc());
                        query = query + "," + format("obey(" + s + ")",recv.getSrc());
						query = query + "," + format("action(" + s + ")",recv.getSrc());}
                        else {
                            query = query + "," + format("action(" + s + ")",recv.getSrc());
                        }
					}
					else if((s = possession(ent[i])) != null)
						query = query + ",possess(" + s + "), " + format("access(" + s + ")",recv.getSrc());
					else
						query = query + "," + format(ent[i],recv.getSrc());
				}
				else if(op.equals("q"))
                {
					query = query + "," + ent[i];
                    //Vector qelems = pEngine.getTokens((Compound)(Util.textToTerm(ent[i])));
                    Vector qelems = pEngine.getTokens((Compound)(pEngine.convertStringToTerm(ent[i])));
                    for(int j=0;j<qelems.size();j++)
                        query = query + "," + format("accessInfo(" + (qelems.elementAt(j)).toString() + ")",recv.getSrc());
                }
                Vector vp = recv.extras(eid[i]);
                for(int j=0;j<vp.size();j++)
                {
                    Object oi = vp.elementAt(j);
                    if(oi instanceof String)
                        query = query + "," + oi.toString();
                    if(oi instanceof Vector)
                    {
                        String desc = ((Vector) oi).elementAt(0).toString();
                        Object obj = ((Vector) oi).elementAt(1);
                        if((desc = checkSupportObject(desc,obj)) == null)
                        {
                            setReqStatus(eid[i],"false",RECV);
                            appendMessage(eid[i],"It cannot satisfy " + desc,RECV);
                            break;
                        }
                        else
                            query = query + "," + desc;
                    }
                }
			}
            if(!query.equals("true") && query.startsWith("true,"))
                query = query.substring(5);
			return query;
		}

		if(recv.getType() == NegotiationMessageType.POLICY)
		{
            int eid[] = recv.entryIDs();
            if(id >= 0)
            {
                String pstring = ent[id];
                if((pstring = policy(pstring)) != null)
                    query = query + "," + makeQuery(pstring);
                else
                    query = query + "," + makeQuery(ent[id]);
                // Add support predicates as well
                Vector vp = recv.extras(eid[id]);
                for(int j=0;j<vp.size();j++)
                {
                    Object oi = vp.elementAt(j);
                    if(oi instanceof String)
                        query = query + "," + oi.toString();
                    if(oi instanceof Vector)
                    {
                        String desc = ((Vector) oi).elementAt(0).toString();
                        Object obj = ((Vector) oi).elementAt(1);
                        if((desc = checkSupportObject(desc,obj)) == null)
                        {
                            setReqStatus(eid[id],"false",RECV);
                            appendMessage(eid[id],"It cannot satisfy " + desc,RECV);
                            break;
                        }
                        else
                            query = query + "," + desc;
                    }
                }
                if(!query.equals("true") && query.startsWith("true,"))
                    query = query.substring(5);
                return query;
            }
			// Cycle through all policies
			for(int i=0;i<num;i++)
            {
                String pstring = ent[i];
                if((pstring = policy(pstring)) != null)
                    query = query + "," + makeQuery(pstring);
                else
                    query = query + "," + makeQuery(ent[i]);
                // Add support predicates as well
                Vector vp = recv.extras(eid[i]);
                for(int j=0;j<vp.size();j++)
                {
                    Object oi = vp.elementAt(j);
                    if(oi instanceof String)
                        query = query + "," + oi.toString();
                    if(oi instanceof Vector)
                    {
                        String desc = ((Vector) oi).elementAt(0).toString();
                        Object obj = ((Vector) oi).elementAt(1);
                        if((desc = checkSupportObject(desc,obj)) == null)
                        {
                            setReqStatus(eid[i],"false",RECV);
                            appendMessage(eid[i],"It cannot satisfy " + desc,RECV);
                            break;
                        }
                        else
                            query = query + "," + desc;
                    }
                }
            }
            if(!query.equals("true") && query.startsWith("true,"))
                query = query.substring(5);
			return query;
		}

		if(recv.getType() == NegotiationMessageType.OFFER)
		{
            if(!query.equals("true") && query.startsWith("true,"))
                query = query.substring(5);
			return query;
		}

		if(recv.getType() == NegotiationMessageType.TERMINATE)
		{
            if(!query.equals("true") && query.startsWith("true,"))
                query = query.substring(5);
			return query;
		}
		
		return null;
	}

	private String convertToRequest(String s)
	{   // Note: (If we change this code) 's' will be a clause followed by other clauses separated by a Constants.DELIM
        /* Only the first token is the request string, and that may contain more than one argument
         * If the request is for a possession or action, typically the first argument of 's' will be
         * a variable representing a sphere name, intended to map to the negotiator, which will be followed
         * by one or more variables representing the actual requests.
         */
	    /*String pre,post;
	    pre = s.substring(0,s.indexOf('(') + 1);
	    post = s.substring(s.indexOf(',',s.indexOf('(')) + 1);
	    return pre + post;*/
        StringTokenizer st = new StringTokenizer(s,Constants.DELIM);
        String main = st.nextToken();
        String rest = "";
        while(st.hasMoreTokens())
            rest = rest + Constants.DELIM + st.nextToken();
        String cmain = pEngine.getPredName(main);
        // Get the equivalent request string if different from 'cmain'
        // No reason why there shouldn't be exactly one solution
        QueryResult qr = pEngine.queryResult("","stateToRequest((" + cmain + "),Req)");
        if(qr.count > 0)
            cmain = qr.result[0].get("Req").toString();
        //Compound c = (Compound) Util.textToTerm(main);
        Compound c = (Compound) pEngine.convertStringToTerm(main);
        String args = "";
        for(int i=1;i<c.arity();i++)
        {
            if(i==1)
                args = c.arg(2).toString();
            else
                args = args + "," + c.arg(i+1);
        }
        if(!args.equals(""))
            cmain = cmain + "(" + args + ")";
        return cmain + rest;
	}
	
    public String getStateFromRequest(String req)
    {
        QueryResult stateQuery = pEngine.queryResult("","stateToRequest(State,(" + req + "))");
        if(stateQuery.count > 0)
            return stateQuery.result[0].get("State").toString();
        return req;
    }
    
    public String getRequestFromState(String state)
    {
        QueryResult stateQuery = pEngine.queryResult("","stateToRequest((" + state + "),Req)");
        if(stateQuery.count > 0)
            return stateQuery.result[0].get("Req").toString();
        return state;
    }
    
	private boolean privacyReq()	// For now, just a hack and a placeholder for real logic
	{
		return true;
	}
	
	private boolean preferable(Vector v1, Vector v2)
	{
		if(v1.size() == 0)
			return false;
		if(v2.size() == 0)
			return true;
        if(!Constants.applyHeuristicInController)
            return false;
		if(v1.size() < v2.size())
		    return true;  // Simple 'number of requests' heuristic
        if(v1.size() > v2.size())
            return false;  // Simple 'number of requests' heuristic
		if(v1.size() == v2.size())
		{
		    v1 = orderLexicographically(v1);
		    v2 = orderLexicographically(v2);
		    int size = v1.size();
		    int merits = 0;
		    for(int i=0;i<size;i++)
		    {
		        String s1 = (new StringTokenizer(v1.elementAt(i).toString(),Constants.DELIM)).nextToken();
                String s2 = (new StringTokenizer(v2.elementAt(i).toString(),Constants.DELIM)).nextToken();
                QueryResult qr = pEngine.queryResult("", "preferable((" + s1 + "),(" + s2 + "))");
                if(qr.count >= 0)
                    merits++;
                qr = pEngine.queryResult("", "preferable((" + s2 + "),(" + s1 + "))");
                if(qr.count >= 0)
                    merits--;
		    }
		    if(merits >= 0)
		        return true;
		    else
		        return false;
		}
		return false;
	}
	
    Vector orderLexicographically(Vector alternatives)
    {
        int as = alternatives.size();
        for(int i=0;i<as-1;i++)
        {
            for(int j=0;j<as-i-1;j++)
            {
                String s1 = alternatives.elementAt(j).toString();
                String s2 = alternatives.elementAt(j+1).toString();
                if(s1.compareTo(s2) > 0)
                {
                    String temp = new String(s1);
                    s1 = new String(s2);
                    s2 = temp;
                    alternatives.set(j,s1);
                    alternatives.set(j+1,s2);
                }
            }
        }
        return alternatives;
    }
    
	Vector orderByHeuristic(Vector alternatives)
	{
	    if(!Constants.applyHeuristicInController)
	        return alternatives;
	    int as = alternatives.size();
	    for(int i=0;i<as-1;i++)
	    {
	        for(int j=0;j<as-i-1;j++)
	        {
	            Vector v1 = (Vector) alternatives.elementAt(j);
	            Vector v2 = (Vector) alternatives.elementAt(j+1);
	            if(preferable(v2,v1))
	            {
	                Vector temp = new Vector(0,1);
	                temp.addAll(v1);
	                v1 = new Vector(0,1);
	                v1.addAll(v2);
	                v2 = temp;
                    alternatives.set(j,v1);
                    alternatives.set(j+1,v2);
	            }
	        }
	    }
	    return alternatives;
	}
	
	/* This function takes a policy that must be satisfied,
	 * and generates a set of requests that can be communicated to
	 * the negotiating entity in a NegotiationMessage.
	 */
	public Vector generateRequests(String pol, Hashtable unif, QueryResult support, String destID, int ref)
	{
		Vector reqList,polList,polReq,res,newres,pres;
		res = new Vector(0,1);
        reqList = new Vector(0,1);
        polList = new Vector(0,1);
        polReq = new Vector(0,1);
		/* Get the valid options. Then check which of them are public items
		 * that can be globally understood; select a set of items that are 
		 * functionally complete in terms of satisfying the request. 
		 */
        int iterations = support.count;
        if(iterations <= 0)
            iterations = 1;
        //System.out.println("GEN REQ: " + iterations + " ; " + support + " ; " + pol);
        Vector scannedPols = new Vector(0,1);
        int treeDepth = 1;
        for(int supb=0;supb<iterations;supb++)
        {
            String unipol = pol;
            if(support.count > 0)
            {
                unipol = pEngine.unify(pol,support.result[supb],null);
                Vector tempbind = new Vector(0,1);
                Enumeration tempe = unif.keys();
                while(tempe.hasMoreElements())
                    tempbind.addElement(tempe.nextElement());
                unipol = pEngine.replaceVars(unipol,pEngine.tempQueryResult.result[0],tempbind);
            }
            if(supb == 0)
                scannedPols.addElement(unipol);
            else if(scannedPols.contains(unipol))
                continue;   // Don't try to generate counter-requests for the same predicate
            //System.out.println("COUNTER-REQ for: " + supb + " ; " + unipol);
            long t1 = System.currentTimeMillis();
            //reqList.addAll(pEngine.getValidOptionsRecursively(localPolicy,unipol,unif,null,null,null));
            reqList.addAll(pEngine.getRequestsAndPoliciesRecursively(localPolicy,unipol,unif,null,null,null));
            long t2 = System.currentTimeMillis();
            if(Debug.on)
                Debug.println(ModuleName,Debug.EXTRAINFO,
                        "Time taken for generating counter requests for '" + unipol + "' : " + (t2-t1));
            
            String negTest = SpherePrefs.getProperty("NegotiationTesting");
            if(negTest != null && negTest.equals("on"))
            {
                if(pEngine.fullDepth > treeDepth)
                    treeDepth = treeDepth + pEngine.fullDepth;
                numPolTreeNodesExamined = numPolTreeNodesExamined + pEngine.numNodesExamined;
                pEngine.fullDepth = 1;
                pEngine.numNodesExamined = 0;
                pEngine.depthPath = 0;
            }
        }
        String negTest = SpherePrefs.getProperty("NegotiationTesting");
        if(negTest != null && negTest.equals("on"))
            subtreeDepthMap.put("R:"+ref,treeDepth);
        
        reqList = pEngine.minimize(reqList);
        int marker = 0;
        
        negTest = SpherePrefs.getProperty("NegotiationTesting");
        if(negTest != null && negTest.equals("on"))
        {
            numAlts = numAlts + reqList.size();
            numAltsMap.put(ref,1);
        }
        
		for(int j=0;j<reqList.size();j++)
		{
            pres = new Vector(0,1);
            newres = new Vector(0,1);
			Vector arg = (Vector)(reqList.elementAt(j));
			for(int k=0;k<arg.size();k++)
			{
				String s = (arg.elementAt(k)).toString();
                String st = (new StringTokenizer(s,Constants.DELIM)).nextToken();
                //boolean rtest = pEngine.requestable(s,destID);
				boolean rtest = pEngine.requestable(st,destID);
				if(rtest)
				{	// Maybe there are some requests that don't invove IDs;
				    // If we discover such later on, add code to handle them.
				    String fs = convertToRequest(s);
					newres.addElement(fs);
				}
                else
                {
                    String fs = convertToRequest(s);
                    pres.addElement(fs);
                }
			}
            polList.addElement((Vector)(pres.clone()));
            if(j == 0)
                polReq = (Vector)(pres.clone());
			if(preferable(newres,res))
            {
				res = (Vector)(newres.clone());
                marker = j;
                polReq = (Vector)(pres.clone());
            }
		}
        if(polReq != null && polReq.size() > 0)
            policyRequest.put(Integer.toString(ref),polReq);
        if(reqList.size() > 0)
        {
            Vector vv = (Vector)(reqList.clone());
            vv.removeElementAt(marker);
            polList.remove(marker);
            for(int i=0;i<vv.size();i++)
            {
                Vector arg = (Vector) vv.elementAt(i);
                Vector argReq = new Vector(0,1);
                for(int j=0;j<arg.size();j++)
                {
                    String s = (String) (arg.elementAt(j));
                    String vvs = convertToRequest(s);
                    String st = (new StringTokenizer(s,Constants.DELIM)).nextToken();
                    boolean rtest = pEngine.requestable(st,destID);
                    arg.setElementAt(vvs,j);
                    if(rtest)
                        argReq.addElement(vvs);
                }
                //vv.setElementAt(arg,i);
                vv.setElementAt(argReq,i);
            }
            if(vv.size() > 0)
            {
                vv = orderByHeuristic(vv);
                alternativeRequests.put(Integer.toString(ref),vv);
                polList = orderByHeuristic(polList);
                alternativePolicies.put(Integer.toString(ref),polList);
            }
        }
        if(res != null && res.size() > 0)
        {
            negTest = SpherePrefs.getProperty("NegotiationTesting");
            if(negTest != null && negTest.equals("on"))
                numAltsExmd++;
        }
        return res;
	}
    
	
	/* This function takes a policy statement that is unsatisfied, and generates policy rules
     * that could be communicated to the negotiating entity.
	 */
	public Vector generatePolicies(String stmt, Hashtable unif, QueryResult support, String destID, int ref)
	{
        Vector polList = new Vector(0,1);
        int iterations = support.count;
        if(iterations <= 0)
            iterations = 1;
        for(int supb=0;supb<iterations;supb++)
        {
            String unipol = stmt;
            if(support.count > 0)
            {
                unipol = pEngine.unify(stmt,support.result[supb],null);
                Vector tempbind = new Vector(0,1);
                Enumeration tempe = unif.keys();
                while(tempe.hasMoreElements())
                    tempbind.addElement(tempe.nextElement());
                unipol = pEngine.replaceVars(unipol,pEngine.tempQueryResult.result[0],tempbind);
            }
            polList.addAll(pEngine.getRelevantPoliciesRecursively(localPolicy,unipol,unif,null,null,null));
        }
        polList = pEngine.minimize(polList);
		return polList;
	}
	
    public Vector checkForCompromise(String pol, Hashtable unif, QueryResult support, String destID, int ref)
    {
        Vector offList,res,newres;
        res = new Vector(0,1);
        newres = new Vector(0,1);
        offList = new Vector(0,1);
        /* Get the valid options. Then check which of them are public items
         * that can be globally understood; select a set of items that are 
         * functionally complete in terms of satisfying the request. 
         */
        int iterations = support.count;
        if(iterations <= 0)
            iterations = 1;
        //System.out.println("GEN OFF: " + iterations + " ; " + support + " ; " + pol);
        for(int supb=0;supb<iterations;supb++)
        {
            String unipol = pol;
            if(support.count > 0)
            {
                unipol = pEngine.unify(pol,support.result[supb],null);
                Vector tempbind = new Vector(0,1);
                Enumeration tempe = unif.keys();
                while(tempe.hasMoreElements())
                    tempbind.addElement(tempe.nextElement());
                unipol = pEngine.replaceVars(unipol,pEngine.tempQueryResult.result[0],tempbind);
            }
            //System.out.println("ALT-OFF for: " + supb + " ; " + unipol);
            long t1 = System.currentTimeMillis();
            offList.addAll(pEngine.getValidAlternativeOffers(localPolicy,unipol,unif,null,null,null));
            long t2 = System.currentTimeMillis();
            if(Debug.on)
                Debug.println(ModuleName,Debug.EXTRAINFO,
                        "Time taken for generating alternative offers for '" + unipol + "' : " + (t2-t1));
        }
        offList = pEngine.minimize(offList);

        Vector remOff = new Vector(0,1);
        int marker = -1;
        for(int j=0;j<offList.size();j++)
        {
            newres = new Vector(0,1);
            Vector arg = (Vector)(offList.elementAt(j));
            String s = (arg.elementAt(0)).toString();
            String fs = convertToRequest(s);
            newres.addElement(fs);
            remOff.addElement(fs);
            if(preferable(newres,res))
            {
                res = (Vector)(newres.clone());
                marker = j;
            }
        }
        if(marker >= 0)
            remOff.removeElementAt(marker);
        if(remOff != null && remOff.size() > 0)
            alternativeOffers.put(ref,remOff);
        
        return res;
    }
    
    private void checkForOffers(String sphere)
    {
        String req;
        int id;
        QueryResult off = pEngine.queryResult("","offer(R,T)");
        for(int i=0;i<off.count;i++)
        {
            req = (off.result[i].get("R")).toString();
            id = uniqueOffID(req);
            //Vector rst = pEngine.getTokens((Compound)Util.textToTerm(req));
            Vector rst = pEngine.getTokens((Compound) pEngine.convertStringToTerm(req));
            String rname = (rst.elementAt(0)).toString();
            String rs = rname;
            String reqSt = "(" + rname;
            // Assume no support objects need to be associated with the 'extra' strings,
            // since we are sending a gratuitous offer
            for(int j=1;j<rst.size();j++)
            {
                rs = rs + Constants.DELIM + (rst.elementAt(j)).toString();
                reqSt = reqSt + "," + (rst.elementAt(j)).toString();
            }
            reqSt = reqSt + ")";
            queueRequest(rs,id,-1,RECV);
            setReqStatus(id,"",RECV);
            String sols = (off.result[i].get("T")).toString();
            String solSt = "";
            boolean bchanged = false;
            if(sols.equals("nil") && pEngine.containsVariables(req))
            {
                bchanged = true;
                QueryResult bindings = pEngine.queryResult("",req);
                if(bindings.count > 0)
                {
                    for(int k=0;k<bindings.count;k++)
                    {
                        Enumeration bk = bindings.result[k].keys();
                        Object key = bk.nextElement();
                        String set = key + "=" + bindings.result[k].get(key);
                        while(bk.hasMoreElements())
                        {
                            key = bk.nextElement();
                            set = set + "," + key + "=" + bindings.result[k].get(key);
                        }
                        if(k==0)
                            sols = set;
                        else
                            sols = sols + "," + set;
                    }
                }
            }
            if(sols.equals("nil"))
                solSt = "nil";
            else
            {
                //Compound solc = (Compound) Util.textToTerm(sols);
                Compound solc = (Compound) pEngine.convertStringToTerm(sols);
                QueryResult store = new QueryResult();
                String soln = solc.name();
                if(soln.equals("="))
                {
                    String var = solc.arg(1).toString();
                    String val = solc.arg(2).toString();
                    store.add(var,val);
                    solSt = "(" + var + "=" + val + ")";
                }
                else if(soln.equals(","))
                {
                    solSt = "(";
                    Vector solToks = pEngine.getTokens(solc);
                    int numSolToks = solToks.size();
                    //for(int j=0;j<solc.arity();j++)
                    for(int j=0;j<numSolToks;j++)
                    {
                        //Term tsol = solc.arg(j+1);
                        Term tsol = (Term) solToks.elementAt(j);
                        if(tsol instanceof Compound)
                        {
                            Compound csol = (Compound) tsol;
                            String pred = csol.name();
                            if(pred.equals("="))
                            {
                                String var = csol.arg(1).toString();
                                String val = csol.arg(2).toString();
                                store.add(var,val);
                                solSt = solSt + var + "=" + val;
                                //if(j < solc.arity() - 1)
                                if(j < numSolToks - 1)
                                    solSt = solSt + ",";
                            }
                        }
                    }
                    solSt = solSt + ")";
                }
                setReqStatus(id,store.result,RECV);
                for(int j=0;j<store.count;j++)
                {
                    String stmt = format(pEngine.unify(rname,store.result[j],null),sphere);
                    pEngine.addStatement(stmt);
                }
            }
            if(bchanged)
                solSt = "nil";
            pEngine.removeStatement("offer(" + reqSt + "," + solSt + ")");
        }
    }
    
	/* This function takes a set of alternative offers if requests
	 * cannot be completely satisfied; input to the function is a
	 * set of requests unsatisfied and the policies that prevent them
	 * from being satisfied.
	 */
	public Vector generateOffers()
	{
		return null;
	}
	
	public String makeQuery(String srq)
	{
        String sr = (new StringTokenizer(srq,Constants.DELIM)).nextToken();
		String s = "";
		if((s = action(sr)) != null)
		{
            Compound cact = (Compound) Util.textToTerm(sr);
            String actionMode = cact.arg(1).toString();
			//String ret = format("obey(" + actionType(sr) + ")",Constants.SPHEREVAR);
            String ret = format("obey(" + s + ")",Constants.SPHEREVAR);
            if(actionMode.equals("order")) {
			ret = ret + "," + format("action(" + s + ")",Constants.SPHEREVAR);}
            else {
                ret = format("action(" + s + ")",Constants.SPHEREVAR);
            }
			return ret;
		}
		else if((s = possession(sr)) != null)
			return format("access(" + s + ")",Constants.SPHEREVAR);
        else if(queryPred(sr))
        {
            String req = sr;
            Vector qelems = pEngine.getTokens(Util.textToTerm(sr));
            for(int i=0;i<qelems.size();i++)
                req = req + "," + format("accessInfo(" + (qelems.elementAt(i)).toString() + ")",Constants.SPHEREVAR);
            return req;
        }
		else
			return format(sr,Constants.SPHEREVAR);
	}
	
	NegotiationMessage clearOffersToMessage(NegotiationMessage reply)
	{
        if(reply.getType() != NegotiationMessageType.OFFER)
        {
            if(Debug.on)
                Debug.println(ModuleName, Debug.INFO, "clearOffersToMessage(): Passed parameter not of type OFFER");
            return reply;
        }
		Enumeration keys = requestsRecv.keys();
		Vector markedForRemoval = new Vector(0,1);
		for(int i=0;i<requestsRecv.size();i++)
		{
			String ind = (keys.nextElement()).toString();
		    int index = java.lang.Integer.parseInt(ind);
		    if(localRequest(index))
		        continue;
		    String offer = getStoredRequest(index,RECV);
            StringTokenizer offst = new StringTokenizer(offer,Constants.DELIM);
            String off = offst.nextToken();
            negotiationForMembership(off);
            if(index < 0)
                reply.attachExtra(index,offer);
			Object st = getReqStatus(java.lang.Integer.parseInt(ind),RECV);
            if(st.getClass() != (new String("")).getClass() || !st.toString().equals("false"))
            {
                // We are granting the request. Save this information
                String dst = reply.getDst();
                Object ogoffs = grantedOffers.get(dst);
                Vector goffs;
                if(ogoffs == null)
                    goffs = new Vector(0,1);
                else
                    goffs = (Vector) ogoffs;
                goffs.addElement(offer);
                grantedOffers.put(dst,goffs);
            }
			if(st.getClass() == (new String("")).getClass())
			{
                String sts = st.toString();
				if(!(sts.equals("")))
				{
					//reply.addEntry(sts,index);
					markedForRemoval.add(ind);
                    if(sts.equals("true"))
                    {
                        reply.addEntry(sts,index);
                        checkMemberRequest(off);
                        if(!offst.hasMoreTokens())  // Commit changes
                            reply = handleExtra(reply,index,off,null);
                        while(offst.hasMoreTokens())
                        {
                            String ofex = offst.nextToken();
                            reply = handleExtra(reply,index,off,ofex);
                        }
                        pEngine.chainEventAction("");   // Check for gratuitous offers
                    }
                    else if(sts.equals("false"))
                    {
                        // Add call to 'applyHeuristic' and 'alternativeOffer' HERE
                        boolean compromise;
                        Object priorReqMade = assocRecvMade.get(ind);
                        if(priorReqMade == null)
                            // I have no incentive to compromise
                            compromise = false;
                        else
                        {
                            int pindex = java.lang.Integer.parseInt(priorReqMade.toString());
                            compromise = applyHeuristic(index,pindex,null);
                        }
                        if(compromise)
                        {
                            // Inspect what the alternative is and set it as in the else part
                        }
                        else
                        {
                            /* REVOKE assertions from the Policy Database, if made. This is necessary,
                             * and will take effect only in case of failed re-negotiations.
                             */
                            String supportStr = "";
                            while(offst.hasMoreTokens())
                            {
                                String nextTok = offst.nextToken();
                                if(supportStr.equals(""))
                                    supportStr = "(" + nextTok + ")";
                                else
                                    supportStr = supportStr + ",(" + nextTok + ")";
                            }
                            String statement = "";
                            if((statement = action(off)) != null)
                            {
                                Compound c = (Compound) pEngine.convertStringToTerm("action(" + statement + ")");
                                if(c.arity() > 0)
                                {
                                    String mode = c.arg(1).toString();
                                    if(mode.equals("order"))
                                        statement = "action(" + reply.getDst() + "," + statement + ")";
                                    if(mode.equals("permission"))
                                        statement = "permitted(" + reply.getDst() + ",action(" + statement + "))";
                                    if(supportStr.equals(""))
                                    {
                                        pEngine.removeStatement(statement);
                                        pEngine.removeTemporaryAssertion(reply.getDst(),statement);
                                    }
                                    else
                                    {
                                        pEngine.removeStatement(statement + ":-" + supportStr);
                                        pEngine.removeTemporaryAssertion(reply.getDst(),statement + ":-" + supportStr);
                                    }
                                }
                            }
                            else if((statement = possession(off)) != null)
                            {
                                // Possessions cannot be revoked after granting (at least easily), so we don't
                                // handle temporary assertions here.
                                if(supportStr.equals(""))
                                {
                                    pEngine.removeStatement("possess(" + reply.getDst() + "," + statement + ")");
                                    pEngine.removeStatement("permitted(" + reply.getDst() + "," + statement + ")");
                                }
                                else
                                {
                                    pEngine.removeStatement("possess(" + reply.getDst() + "," + statement + ") :- " + supportStr);
                                    pEngine.removeStatement("permitted(" + reply.getDst() + "," + statement + ") :- " + supportStr);
                                }
                            }
                            else if((statement = policy(off)) != null)
                            {
                                String fst = format(statement,reply.getDst());
                                if(supportStr.equals(""))
                                {
                                    pEngine.removeStatement(fst);
                                    pEngine.removeTemporaryAssertion(reply.getDst(),fst);
                                }
                                else
                                {
                                    pEngine.removeStatement(fst + " :- " + supportStr);
                                    pEngine.removeTemporaryAssertion(reply.getDst(),fst + " :- " + supportStr);
                                }
                            }
                            else
                            {
                                String reqpred = pEngine.getPredName(off);
                                QueryResult stateQuery = pEngine.queryResult("","stateToRequest(State,(" + reqpred + "))");
                                if(stateQuery.count > 0)
                                {
                                    statement = format(stateQuery.result[0].get("State").toString(),reply.getDst());
                                    if(supportStr.equals(""))
                                    {
                                        pEngine.removeStatement(statement);
                                        pEngine.removeTemporaryAssertion(reply.getDst(),statement);
                                    }
                                    else
                                    {
                                        pEngine.removeStatement(statement + ":-" + supportStr);
                                        pEngine.removeTemporaryAssertion(reply.getDst(),statement + ":-" + supportStr);
                                    }
                                }
                            }
                            // ******** DONE Revoking assertions from the Policy Database **********
                            
                            reply.addEntry(sts,index);
                            String mesg = setExplanatoryMessage(index);
                            if(!mesg.equals(""))
                                reply.attachExtra(index,mesg);
                        }
                    }
                    else
                    {
                        reply.addEntry("",index);
                        StringTokenizer sst = new StringTokenizer(sts,Constants.DELIM);
                        // This can only mean an alternative offer
                        String altoff = sst.nextToken();
                        reply.setOption(altoff,index);
                        Vector vst = new Vector(0,1);
                        if(!sst.hasMoreTokens())  // Commit changes
                            reply = handleExtra(reply,index,altoff,null);
                        while(sst.hasMoreTokens())
                        {
                            String ofex = sst.nextToken();
                            vst.addElement(ofex);
                            reply = handleExtra(reply,index,altoff,ofex);
                        }
                        Vector vext = reply.extras(index);
                        Vector nvext = new Vector(2,0);
                        nvext.addElement(vst);
                        nvext.addElement(vext);
                        reply.setExtra(index,nvext);
                        pEngine.chainEventAction("");   // Check for gratuitous offers
                    }
				}
			}
			else
		    {
		        reply.addEntry("",index);
		        reply.setOption(st,index);
				markedForRemoval.add(ind);
                if(!offst.hasMoreTokens())  // Commit changes
                    reply = handleExtra(reply,index,off,null);
                // No need to unify the request (plus extras) strings with the binding (from hashtable 'st'),
                // because we do that while processing the offer
                while(offst.hasMoreTokens())
                {
                    String ofex = offst.nextToken();
                    if(st instanceof Hashtable[])
                    {
                        Hashtable[] hst = (Hashtable[])st;
                        if(hst.length > 0)
                            reply = handleExtra(reply,index,off,pEngine.unify(ofex,hst[0],null));
                    }
                    else
                        reply = handleExtra(reply,index,off,ofex);
                }
                pEngine.chainEventAction("");   // Check for gratuitous offers
		    }
            
            // Save alternative offers for later consideration
            if(!queryPred(off) && st instanceof Hashtable[])
            {
                Hashtable[] cst = (Hashtable[])st;
                Hashtable[] copy = new Hashtable[cst.length - 1];
                for(int l=0;l<copy.length;l++)
                    copy[l] = (Hashtable) (cst[l+1].clone());
                alternativeOffers.put(index,copy);
            }
		}
		for(int i=0;i<markedForRemoval.size();i++)
		{
			requestsRecv.remove(markedForRemoval.elementAt(i));
			reqRecvStatus.remove(markedForRemoval.elementAt(i));
		}
        
        int oldsize = requestsRecv.size();
        checkForOffers(reply.getDst());
        int newsize = requestsRecv.size();
        if(oldsize < newsize)
            reply = clearOffersToMessage(reply);
		return reply;
	}
	
	private void checkMemberRequest(String reqName)
    {
        // REMEMBER: 'reqName' might have support strings following it separated by colons.
        if((reqName.trim()).startsWith("member"))
            success = true;
    }
    
    private String setExplanatoryMessage(int reqID)
    {
        Object mlist = reqDeclineMesg.get(java.lang.Integer.toString(reqID));
        Vector vlist = new Vector(0,1);
        if(mlist != null)
            vlist = (Vector) mlist;
        String mesg = "";
        for(int i=0;i<vlist.size();i++)
        {
            if(i==0)
                mesg = vlist.elementAt(i).toString();
            else
                mesg = mesg + " AND " + vlist.elementAt(i).toString();
        }
        reqDeclineMesg.remove(java.lang.Integer.toString(reqID));
        if(mesg.equals(""))
            return "";
        else
            return new String(mesg);
    }

    public NegotiationMessage serviceRequest(NegotiationMessage req)
	{
		NegotiationMessage reply = createMessage(NegotiationMessageType.OFFER);

		String query;
        QueryResult res;
        int[] ids = req.entryIDs();
		String rqent[] = req.entries();
		for(int i=0;i<req.numberOfEntries();i++)
		{
            // Parse 'extra'; check for strings and append them with colon delimiters
            Vector rex = req.extras(ids[i]);
            String rq = rqent[i];
            for(int j=0;j<rex.size();j++)
            {
                Object re = rex.elementAt(j);
                if(re instanceof String)
                    rq = rq + Constants.DELIM + re.toString();
                else if(re instanceof Vector)
                	rq = rq + Constants.DELIM + ((Vector) re).elementAt(0);
            }
			queueRequest(rq,ids[i],req.getEntryRef(ids[i]),RECV);
			setReqStatus(ids[i],"",RECV);
		}
        // The following was a temporary HACK to fix a hole in the PolicyEngine computation, whereby
        // multiple bindings could be obtained at the receiver (where only one was intended to be correct)
        // due to the absence of certain support predicates. That PolicyEngine hole has now been fixed.
        /*query = generateLocalQuery(req,-1);
        res = pEngine.queryResult("",query);
        if(res.count >= 0)
        {
            if(res.count == 0)
            {
                for(int i=0;i<req.numberOfEntries();i++)
                    setReqStatus(ids[i],"true",RECV);
            }
            if(res.count > 0)
            {
                for(int i=0;i<req.numberOfEntries();i++)
                {
                    String glq = generateLocalQuery(req,i);
                    Vector presentVars = pEngine.variables(glq);
                    QueryResult ires = new QueryResult(res.result,res.count);
                    ires.retainVars(presentVars);
                    if(ires.count == 0)
                        setReqStatus(ids[i],"true",RECV);
                    else
                        setReqStatus(ids[i],ires.result,RECV);
                }
            }
            reply = clearOffersToMessage(reply);
            return reply;
        }*/
		Hashtable ht = new Hashtable();
		//ht.put(Constants.SPHEREVAR, req.getSrc());
        ht.put(Constants.SPHEREVAR, reply.getDst());
		for(int i=0;i<req.numberOfEntries();i++)
		{
			query = generateLocalQuery(req,i);
			res = pEngine.queryResult("",query);
            //System.out.println("Controller: Service request query = " + query + " ; " + res.count);
			if(res.count == -1)
			{
			    /*if(((String)req.getOption(ids[i])).equals("q"))
					setReqStatus(ids[i],"false",RECV);
			    else*/
			    {
					/* Some possibilities; make alternative offer, or
					 * send what policy caused conflict (reason why request wasn't satisfied), or
					 * send a request for something that will satisfy the policy, or
					 * say cannot satisfy.
					 *   OR
					 * Offer only when it can completely be satisfied or there is alternative
					 * else propose counter request or inform about policy, depending on privacy requirements
					 */
					String reqStr = makeQuery(rqent[i]);
					Vector st = new Vector(0,1);
                    
                    /* First check if we know enough about this request and can satisfy it before trying to satisfy it.
                     * Use extras from the received message to make this judgement.
                     */
                    Vector rex = req.extras(ids[i]);
                    String support = "";
                    for(int j=0;j<rex.size();j++)
                    {
                        Object re = rex.elementAt(j);
                        if(re instanceof String)
                        {
                            if(support.equals(""))
                                support = re.toString();
                            else
                                support = support + "," + re.toString();
                        }
                        if(re instanceof Vector)
                        {
                            String desc = ((Vector) re).elementAt(0).toString();
                            Object obj = ((Vector) re).elementAt(1);
                            if((desc = checkSupportObject(desc,obj)) == null)
                            {
                                setReqStatus(ids[i],"false",RECV);
                                appendMessage(ids[i],"It cannot satisfy " + desc,RECV);
                                continue;
                            }
                            else
                            {
                                if(support.equals(""))
                                    support = desc;
                                else
                                    support = support + "," + desc;
                            }
                        }
                    }
                    QueryResult supq = pEngine.queryResult("",support);
                    if(supq.count < 0)
                    {
                        setReqStatus(ids[i],"false",RECV);
                        appendMessage(ids[i],"It cannot satisfy " + support,RECV);
                        // Update counters for those cases where we don't generate counter-requests
                        String negTest = SpherePrefs.getProperty("NegotiationTesting");
                        if(negTest != null && negTest.equals("on"))
                        {
                            subtreeDepthMap.put("R:"+ids[i],1);
                            numPolTreeNodesExamined++;
                        }
                        continue;
                    }
                    
					if(!privacyReq())
					{	// Send policy
						reply.setType(NegotiationMessageType.POLICY);
						st = pEngine.computePolicies(localPolicy, reqStr);
						// Convert 'st' to something ready to put in message and send
					}
					else
					{	// Send counter request
						reply.setType(NegotiationMessageType.REQUEST);
						String pre = "";
						if((pre = possession(rqent[i])) != null)
						{
							String poss = "possess("+pre+")";
                            if(!support.equals(""))
                                poss = poss + "," + support;
							QueryResult preq = pEngine.queryResult("",poss);
							if(preq.count < 0)
                            {
								setReqStatus(ids[i],"false",RECV);
                                //appendMessage(ids[i],"It cannot satisfy " + getStoredRequest(ids[i],RECV),RECV);
                            }
                            //else if(preq.count == 0)
							else
								st = generateRequests(reqStr, ht, supq, reply.getDst(), ids[i]);
								//st = pEngine.unsatisfiedPolicies(localPolicy, reqStr, ht);
						}
						else if((pre = action(rqent[i])) != null)
						{
					        String negTest = SpherePrefs.getProperty("NegotiationTesting");
					        boolean genr = true;
					        if(negTest != null && negTest.equals("on"))
					        {
					            String pact = format("action(" + pre + ")",req.getSrc());
	                            if(!support.equals(""))
	                                pact = pact + "," + support;
	                            QueryResult areq = pEngine.queryResult("",pact);
	                            if(areq.count < 0)
	                            {
	                                setReqStatus(ids[i],"false",RECV);
	                                genr = false;
	                            }
					        }
					        if(genr)
					        {
    							int occ = reqStr.indexOf(",action");
    							String obey = "true";
    							String sobey = "true";
    							if(occ > 0)
    							{
    							//String obey = reqStr.substring(0, occ);
                                obey = reqStr.substring(0, occ);
    							//String sobey = pEngine.unify(obey, ht, null);
                                sobey = pEngine.unify(obey, ht, null);
    							}
    							QueryResult oreq = pEngine.queryResult("", sobey);
    							if(oreq.count < 0)
    								st = generateRequests(obey, ht, supq, reply.getDst(), ids[i]);
    							else
    							{
    								String act = reqStr.substring(occ+1);
    								st = generateRequests(act, ht, supq, reply.getDst(), ids[i]);
    							}
					        }
						}
                        else if(queryPred(rqent[i]))
                        {
                            QueryResult qrp = pEngine.queryResult("",rqent[i]);
                            if(qrp.count < 0)
                                setReqStatus(ids[i],"false",RECV);
                            else
                            {
                                int occ = reqStr.indexOf(",accessInfo");
                                String accInfo = reqStr.substring(occ+1);
                                st = generateRequests(accInfo, ht, supq, reply.getDst(), ids[i]);
                            }
                        }
						else
							st = generateRequests(reqStr, ht, supq, reply.getDst(), ids[i]);
					}
					if(st.size() == 0)
                    {
                        Vector pols = (Vector) policyRequest.get(Integer.toString(ids[i]));
                        if(pols == null || pols.isEmpty())
                        {
                            // We can also try to check for alternative offers here, as we do in
                            // processPolicy(....), but we'll punt on that for now.
                            policyRequest.remove(Integer.toString(ids[i]));

                            /* OLD IDEA: Plug in our compromise model here.
                             * This is where potential heuristics come into play.
                             * Check to see if this particular policy can be compromised on,
                             * and if so, what is the extent of the compromise.
                             * 
                             * NEW IDEA: Mark unsatisfiable policies as "false" here.
                             * We will check for heuristics or compromises in clearOffersToMessage(...)
                             */
                            st = checkForCompromise(reqStr, ht, supq, reply.getDst(), ids[i]);
                            if(st.size() == 0)
                            {
                                setReqStatus(ids[i],"false",RECV);
                                String s = getStoredRequest(ids[i],RECV);
                                String s1 = null;
                                if((s1 = policy(s)) != null)
                                    s = s1;
                                appendMessage(ids[i],"It cannot satisfy " + s,RECV);
                            }
                            else
                            {
                                assert(st.size() == 1);
                                String counterOffer = st.elementAt(0).toString();
                                setReqStatus(ids[i],counterOffer,RECV);
                            }
                            
                            /*setReqStatus(ids[i],"false",RECV);
                            String s = getStoredRequest(ids[i],RECV);
                            String s1 = null;
                            if((s1 = policy(s)) != null)
                                s = s1;
                            appendMessage(ids[i],"It cannot satisfy " + s,RECV);*/
                        }
                        continue;
                    }
					for(int j=0;j<st.size();j++)
					{
                        // Extract support string and put it as extra; change rmade to be the first token
						String rmade = (st.elementAt(j)).toString();
                        StringTokenizer rst = new StringTokenizer(rmade,Constants.DELIM);
                        String reqmade = rst.nextToken();
						int rnum = uniqueReqID(reqmade);
                        reply.addEntry(reqmade, rnum);
                        reply.addEntryRef(ids[i],rnum);
                        if(queryPred(reqmade))
                            reply.setOption("q", rnum);
                        else
                            reply.setOption("r", rnum);
                        while(rst.hasMoreTokens())
                        {
                            Object osup = getSupportObject(rst.nextToken());
                            if(osup != null)
                                reply.attachExtra(rnum, osup);
                            // Try alternatives here in the 'else' part
                            //reply.attachExtra(rnum, rst.nextToken());
                        }
            			// Since we are sending this request, we don't need to store object associations
						queueRequest(rmade,rnum,ids[i],MADE);
						setReqStatus(rnum,"",MADE);
					}
				}
			}
			else
			{   // Update counters for those cases where we don't generate counter-requests
			    String negTest = SpherePrefs.getProperty("NegotiationTesting");
	            if(negTest != null && negTest.equals("on"))
	            {
                    subtreeDepthMap.put("R:"+ids[i],1);
	                numPolTreeNodesExamined++;
	            }
			}
			// Can always queue these up since there is going to be at least one unsatisfiable request
            if(res.count == 0)
				setReqStatus(ids[i],"true",RECV);
			if(res.count > 0)
				setReqStatus(ids[i],res.result,RECV);
		}
		if(reply.numberOfEntries() == 0)
		{
            if(!policyRequest.isEmpty())
            {
                reply.setType(NegotiationMessageType.POLICY);
                Enumeration keys = policyRequest.keys();
                while(keys.hasMoreElements())
                {
                    Object key = keys.nextElement();
                    //Vector pols = (Vector) policyRequest.remove(Integer.toString(ids[i]));
                    Vector pols = (Vector) policyRequest.remove(key);
                    int keyval = Integer.parseInt(key.toString());
                    if(pols == null || pols.size() == 0)
                    {
                        setReqStatus(keyval,"false",RECV);
                        String s = getStoredRequest(keyval,RECV);
                        String s1 = null;
                        if((s1 = policy(s)) != null)
                            s = s1;
                        appendMessage(keyval,"It cannot satisfy " + s,RECV);
                    }
                    else
                    {
                        for(int j=0;j<pols.size();j++)
                        {
                            // Extract support string and put it as extra; change rmade to be the first token
                            String pmade = (pols.elementAt(j)).toString();
                            StringTokenizer pst = new StringTokenizer(pmade,Constants.DELIM);
                            String polmade = pst.nextToken();
                            int pnum = uniqueReqID(polmade);
                            reply.addEntry(polmade, pnum);
                            reply.addEntryRef(keyval,pnum);
                            reply.setOption("p", pnum);
                            String pqueued = "policy(" + polmade + ")";
                            while(pst.hasMoreTokens())
                            {
                                String pnt = pst.nextToken();
                                pqueued = pqueued + Constants.DELIM + pnt;
                                Object osup = getSupportObject(pnt);
                                if(osup != null)
                                    reply.attachExtra(pnum, osup);
                                // Try alternatives here in the 'else' part
                                //reply.attachExtra(rnum, rst.nextToken());
                            }
                            // Since we are sending this request, we don't need to store object associations
                            queueRequest(pqueued,pnum,keyval,MADE);
                            setReqStatus(pnum,"",MADE);
                        }
                    }
                }
                if(reply.numberOfEntries() == 0)
                {
                    reply.setType(NegotiationMessageType.OFFER);
                    reply = clearOffersToMessage(reply);
                }
            }
            else
            {
                reply.setType(NegotiationMessageType.OFFER);
                reply = clearOffersToMessage(reply);
            }
		}
		return reply;
	}

    public NegotiationMessage handleExtra(NegotiationMessage nm, int id, String req, String ext)
    {
        String negTest = SpherePrefs.getProperty("NegotiationTesting");
        if(negTest != null && negTest.equals("on"))
            return nm;
        
        // Commit changes to database
        if(ext == null)
        {
            if(policy(req) != null)
            {
                Compound creq = (Compound) Util.textToTerm(policy(req));
                if(creq.name().equals("sound") && creq.arg(1).toString().equals("prohibit"))
                    pEngine.queryResult("", "action(prohibit,sound)");
            }
            return nm;
        }
        
        String pred = pEngine.getPredName(ext);
        String preq = new String(req);
        
        // If we are handing out something, assert the negotiator's possession of the object
        if(possession(req) != null)
        {
            Object obp = nm.getOption(id);
            if(obp instanceof Hashtable[])
            {
                Hashtable hopt = ((Hashtable[]) obp)[0];
                String ureq = pEngine.unify(req,hopt,null);
                preq = new String(ureq);
                Hashtable ht = new Hashtable();
                ht.put(Constants.SPHEREVAR, nm.getDst());
                ureq = format(ureq,Constants.SPHEREVAR);
                ureq = pEngine.unify(ureq,ht,null);
                pEngine.addStatement(ureq);
                ext = pEngine.unify(ext,hopt,null);
            }
        }
        if(pred.equals("certificate"))
        {
            Certificate c = Helper.getCert(pEngine.getArgument(ext,1));

            // Just select one option because we are sending only one object
            // If the name means anything, the Helper method should appropriately deal with it
            Object opt = nm.getOption(id);
            if(opt instanceof Hashtable[])
            {
                Hashtable hopt[] = new Hashtable[1];
                hopt[0] = (Hashtable)(((Hashtable[])opt)[0]).clone();
                nm.setOption(hopt,id);
            }
            nm = Helper.attachCertToMessage(nm,id,c);
        }
        else if(pred.equals("locationVoucher"))
        {
            String pobject = pEngine.getArgument(preq,1);
            String eobject = pEngine.getArgument(ext,1);
            if(!pobject.equals(eobject) || Util.textToTerm(eobject).isVariable())
                return nm;
            // Just select one option because we are sending only one object
            // If the name means anything, the Helper method should appropriately deal with it
            Object opt = nm.getOption(id);
            if(opt instanceof Hashtable[])
            {
                Hashtable hopt[] = new Hashtable[1];
                hopt[0] = (Hashtable)(((Hashtable[])opt)[0]).clone();
                nm.setOption(hopt,id);
            }
            
            //Term tv = Util.textToTerm(ext);
            Term tv = pEngine.convertStringToTerm(ext);
            /* Either generate voucher, or see if my store has existing voucher (based on name).
             * If I already have a name (a Prolog constant), then policy has already figured out that I have a voucher
             * of that name which corresponds to the voucher name, vouchee name, and duration.
             * Arity=1: Only <name> of the voucher (request for creation)
             * Arity=2: <name> <voucher-name> || <name> <duration> (request for creation) || <name> <vouchee-name>
             * Arity=3: <name> <voucher-name> <duration> || <name> <voucher-name> <vouchee-name> || <name> <vouchee-name>
             *          <duration>
             * Arity=4: <name> <voucher-name> <vouchee-name> <duration>
             */
            if(tv.arity() == 1)
            {   // <name>
                QueryResult qr = pEngine.queryResult("","localSphereID(S)");
                String src = removeApostrophes((qr.result[0].get("S")).toString());
                String dst = removeApostrophes(nm.getDst());
                qr = pEngine.queryResult("","location(L)");
                String loc = "";
                if(qr.count < 0)
                    loc = "unknown";
                else
                    loc = (qr.result[0].get("L")).toString();
                loc = removeApostrophes(loc);

                long time = -1;
                QueryResult qdur = pEngine.queryResult("","locationVoucherDuration(LV)");
                if(qdur.count > 0)
                    time = Long.parseLong(qdur.result[0].get("LV").toString());
                nm = Helper.attachVoucher(nm,id,src,dst,loc,VoucherOptions.LOCATION,time);
            }
            if(tv.arity() == 2)
            {
                String vname = pEngine.getArgument(ext,1);
                String arg2 = pEngine.getArgument(ext,2);
                long larg2 = 0;
                try{
                    larg2 = Long.parseLong(arg2);
                } catch(NumberFormatException nfe) {larg2 = -1;}
                if(larg2 >= 0)
                {   // <name> <duration>
                    QueryResult qr = pEngine.queryResult("","localSphereID(S)");
                    String src = removeApostrophes((qr.result[0].get("S")).toString());
                    String dst = removeApostrophes(nm.getDst());
                    qr = pEngine.queryResult("","location(L)");
                    String loc = "";
                    if(qr.count < 0)
                        loc = "unknown";
                    else
                        loc = (qr.result[0].get("L")).toString();
                    loc = removeApostrophes(loc);

                    nm = Helper.attachVoucher(nm,id,src,dst,loc,VoucherOptions.LOCATION,larg2);
                }
                else
                {   // <name> <voucher-name> || <name> <vouchee-name> (<name> determined by PolicyEngine query)
                    Voucher v = VoucherManager.retreiveVoucher(removeApostrophes(vname));
                    if(v != null)
                    {
                        LocationVoucher lv = (LocationVoucher) v;
                        nm.attachExtra(id,lv.getData());
                    }
                    else
                    {
                        nm.setOption("",id);
                        nm.setEntry("false",id);
                        nm.attachExtra(id,"It cannot send valid " + pred);
                    }
                }
            }
            if(tv.arity() == 3 || tv.arity() == 4)
            {   // 3:<name> <voucher-name> <duration> || <name> <voucher-name> <vouchee-name> || <name> <vouchee-name> <duration>
                // 4:<name> <voucher-name> <vouchee-name> <duration>
                // (<name> determined by PolicyEngine query)
                String vname = pEngine.getArgument(ext,1);
                Voucher v = VoucherManager.retreiveVoucher(removeApostrophes(vname));
                if(v != null)
                {
                    LocationVoucher lv = (LocationVoucher) v;
                    nm.attachExtra(id,lv.getData());
                }
                else
                {
                    nm.setOption("",id);
                    nm.setEntry("false",id);
                    nm.attachExtra(id,"It cannot send valid " + pred);
                }
            }
        }
        else if(pred.equals("socialVoucher"))
        {
            String pobject = pEngine.getArgument(preq,1);
            String eobject = pEngine.getArgument(ext,1);
            if(!pobject.equals(eobject) || Util.textToTerm(eobject).isVariable())
                return nm;
            // Just select one option because we are sending only one object
            // If the name means anything, the Helper method should appropriately deal with it
            Object opt = nm.getOption(id);
            if(opt instanceof Hashtable[])
            {
                Hashtable hopt[] = new Hashtable[1];
                hopt[0] = (Hashtable)(((Hashtable[])opt)[0]).clone();
                nm.setOption(hopt,id);
            }
            //Term tv = Util.textToTerm(ext);
            Term tv = pEngine.convertStringToTerm(ext);
            if(tv.arity() == 2)
            {   // <name> <group-name>
                QueryResult qr = pEngine.queryResult("","localSphereID(S)");
                String src = removeApostrophes((qr.result[0].get("S")).toString());
                String dst = removeApostrophes(nm.getDst());
                String gname = pEngine.getArgument(ext,2);
                gname = removeApostrophes(gname);
                long time = -1;
                QueryResult qdur = pEngine.queryResult("","socialVoucherDuration(SV)");
                if(qdur.count > 0)
                    time = Long.parseLong(qdur.result[0].get("SV").toString());
                nm = Helper.attachVoucher(nm,id,src,dst,gname,VoucherOptions.SOCIAL,time);
            }
            if(tv.arity() == 3)
            {
                String vname = pEngine.getArgument(ext,1);
                String gname = pEngine.getArgument(ext,2);
                gname = removeApostrophes(gname);
                String arg2 = pEngine.getArgument(ext,3);
                long larg2 = 0;
                try{
                    larg2 = Long.parseLong(arg2);
                } catch(NumberFormatException nfe) {larg2 = -1;}
                if(larg2 >= 0)
                {   // <name> <group-name> <duration>
                    QueryResult qr = pEngine.queryResult("","localSphereID(S)");
                    String src = removeApostrophes((qr.result[0].get("S")).toString());
                    String dst = removeApostrophes(nm.getDst());
                    nm = Helper.attachVoucher(nm,id,src,dst,gname,VoucherOptions.SOCIAL,larg2);
                }
                else
                {   // <name> <group-name <voucher-name> || <name> <group-name> <vouchee-name>
                    // (<name> determined by PolicyEngine query)
                    Voucher v = VoucherManager.retreiveVoucher(removeApostrophes(vname));
                    if(v != null)
                    {
                        SocialVoucher sv = (SocialVoucher) v;
                        nm.attachExtra(id,sv.getData());
                    }
                    else
                    {
                        nm.setOption("",id);
                        nm.setEntry("false",id);
                        nm.attachExtra(id,"It cannot send valid " + pred);
                    }
                }
            }
            if(tv.arity() == 4 || tv.arity() == 5)
            {   // 4: <name> <group-name> <voucher-name> <duration> || <name> <group-name> <voucher-name> <vouchee-name> ||
                //    <name> <group-name> <vouchee-name> <duration>
                // 5:<name> <group-name> <voucher-name> <vouchee-name> <duration>
                // (<name> determined by PolicyEngine query)
                String vname = pEngine.getArgument(ext,1);
                Voucher v = VoucherManager.retreiveVoucher(removeApostrophes(vname));
                if(v != null)
                {
                    SocialVoucher sv = (SocialVoucher) v;
                    nm.attachExtra(id,sv.getData());
                }
                else
                {
                    nm.setOption("",id);
                    nm.setEntry("false",id);
                    nm.attachExtra(id,"It cannot send valid " + pred);
                }
            }
        }
        else if(pred.equals("file"))
        {
            if(action(req) != null)     // Currently just a placeholder; we may have to add code here later
                return nm;
            Object opt = nm.getOption(id);
            if(opt instanceof Hashtable[])
            {
                Hashtable hopt[] = new Hashtable[1];
                hopt[0] = (Hashtable)(((Hashtable[])opt)[0]).clone();
                nm.setOption(hopt,id);
            }
            String filename = removeApostrophes(pEngine.getArgument(ext, 1));
            String path = removeApostrophes(pEngine.getArgument(ext, 2));
            String param = "";
            if(path == null || path.equals(""))
            	param = filename;
            else
            	param = path + "/" + filename;
            boolean ret = true;
            if(path.startsWith("http:") || path.startsWith("ftp:"))
            	ret = Helper.attachFileToMessage(nm, id, param, true);
            else
            	ret = Helper.attachFileToMessage(nm, id, param, false);
            if(!ret)
            {
                nm.setOption("",id);
                nm.setEntry("false",id);
                nm.attachExtra(id,"It cannot send valid " + pred);
            }
        }
        else if(pred.equals("mediaFile"))
        {
            String uext = ext;
            Object opt = nm.getOption(id);
            if(opt instanceof Hashtable[])
            {
                Hashtable hopt[] = new Hashtable[1];
                hopt[0] = (Hashtable)(((Hashtable[])opt)[0]).clone();
                uext = pEngine.unify(ext,hopt[0],null);
            }
            String filename = removeApostrophes(pEngine.getArgument(uext, 1));
            QueryResult pq = pEngine.queryResult("","file('" + filename + "',D)");
            if(pq.count > 0)
            {
                String path = removeApostrophes(pq.result[0].get("D").toString());
                nm = handleExtra(nm, id, req, "file('" + filename + "','" + path + "')");
            }
        }
        else if(pred.equals("publicKey"))
        {
            String keyfilename = removeApostrophes(pEngine.getArgument(ext, 2));
            nm = handleExtra(nm, id, req, "file('" + keyfilename + "','.')");
        }
        else if(pred.equals("voucherKey"))
        {
            String keyname = removeApostrophes(pEngine.getArgument(ext, 2));
            String vpkQuery = "publicKey('" + keyname + "',Filename,Dir),file(Filename,Dir)";
            QueryResult kq = pEngine.queryResult("",vpkQuery);
            if(kq.count > 0)
            {
                String keyfilename = removeApostrophes(kq.result[0].get("Filename").toString());
                String path = removeApostrophes(kq.result[0].get("Dir").toString());
                nm = handleExtra(nm, id, req, "file('" + keyfilename + "','" + path + "')");
            }
        }
        else if(pred.equals("printerCommand"))
        {
            String printcommandname = removeApostrophes(pEngine.getArgument(ext, 2));
            nm = handleExtra(nm, id, req, "file('" + printcommandname + "','.')");
        }
        return nm;
    }
    	
    // Update status of requests received only with "true" or variable bindings. Any rejects ("false") will be declared in
    // the 'processOffer' method.
	void updateReqsRecv()
	{
		/* Maybe we need to associate request made with a request received
		 * so that we can make quick decisions rather than run elaborate queries again.
		 * First try the elaborate option and see if it works for all cases.
	     * Maybe we'll have to use the associative option because we can't assert
	     * negative facts in Prolog.
	     * For now, we're just updating the database (done by the calling function)
         * and running the query again to test.
	     */
		NegotiationMessage stub = createMessageReverse(NegotiationMessageType.REQUEST);
        NegotiationMessage stubp = createMessageReverse(NegotiationMessageType.POLICY);
	    QueryResult qr;
		Enumeration keys = requestsRecv.keys();
		for(int i=0;i<requestsRecv.size();i++)
		{
			String ind = (keys.nextElement()).toString();
		    int index = java.lang.Integer.parseInt(ind);
		    String req = getStoredRequest(index,RECV);
			Object st = getReqStatus(java.lang.Integer.parseInt(ind),RECV);
			if(st.getClass() == (new String("")).getClass() && st.equals(""))
			{
                StringTokenizer rst = new StringTokenizer(req,Constants.DELIM);
                String reqrecv = rst.nextToken();
                String polrecv = null;
                String query = "";
                if((polrecv = policy(reqrecv)) != null)
                {
                    stubp.flush();
                    stubp.addEntry(polrecv,index);
                    while(rst.hasMoreTokens())
                        stubp.attachExtra(index, rst.nextToken());
                    query = generateLocalQuery(stubp,0);
                }
                else
                {
                    stub.flush();
                    stub.addEntry(reqrecv,index);
                    if(queryPred(reqrecv))
                        stub.setOption("q", index);
                    else
                        stub.setOption("r",index);
                    while(rst.hasMoreTokens())
                    	// We have already extracted any objects sent with this request and registered them in the policy database
                    	// Therefore, 'checkSupportObject' from 'generateLocalQuery' should typically succeed
                        stub.attachExtra(index, rst.nextToken());
        		    query = generateLocalQuery(stub,0);
                }
			    qr = pEngine.queryResult("",query);
                //System.out.println("UPDATE REQRECV: " + query + " ; " + qr.count + ": " + qr);
                
                /* POINT to think about:
                 * What happens if state changes by the time I receive a positive offer to my counter-request,
                 * so that the request made by the negotiator cannot be satisfied now even though he satisfied
                 * my request. i.e. if the reply was 'true', theoretically my query here should also yield true
                 * unless the state of my database has changed in the meantine.
                 * FOR now, let us consider that the state of the database does not change during a negotiation
                 * protocol due to extraneous factors apart from a negotiation message.
                 * If it does change, we need to re-evaluate the previous request to see if anything else can be
                 * done, else declare 'false'.
                 */
			    if(qr.count == 0)
					setReqStatus(index,"true",RECV);
			    if(qr.count > 0)
					setReqStatus(index,qr.result,RECV);
			}
		}
		return;
	}

    boolean verifyOfferIntegrity(int id, String request, Object offoption, Vector offextras)
    {
        NegotiationMessage rev = createMessage(NegotiationMessageType.OFFER);
        boolean altOff = false;
        if(request.equals(""))
        {   // ALTERNATIVE OFFER
            altOff = true;
            Vector list = (Vector) offextras.elementAt(0);
            int siz = list.size();
            request = offoption.toString();
            for(int i=0;i<siz;i++)
                request = request + Constants.DELIM + list.elementAt(i);
        }
        StringTokenizer reqst = new StringTokenizer(request,Constants.DELIM);
        // Match extras
        String req = reqst.nextToken();
        Vector exstr = new Vector(0,1);
        rev.setOption(offoption,id);    // Need to set this because handleExtras() makes use of it
        while(reqst.hasMoreTokens())
        {
            String ext = reqst.nextToken();
            exstr.addElement(ext);
            if(offoption instanceof Hashtable[])
            {
                Hashtable unif = ((Hashtable[])offoption)[0];
                ext = pEngine.unify(ext,unif,null);
            }
            rev = handleExtra(rev,id,req,ext);
        }
        if(altOff)
        {
            Vector v = new Vector(2,0);
            Vector v1 = (Vector) offextras.elementAt(0);
            Vector v2 = rev.extras(id);
            v.addElement(v1);
            v.addElement(v2);
            rev.setExtra(id,v);
        }
        Vector ext = rev.extras(id);
        if(ext.size() != offextras.size())
            return false;
        for(int i=0;i<ext.size();i++)
        {
            Object nextext = ext.elementAt(i);
            Object nextoffext = offextras.elementAt(i);
            if(nextext instanceof byte[] && nextoffext instanceof byte[])
            {
                boolean found = false;
                for(int j=0;j<exstr.size();j++)
                {
                    String nex = exstr.elementAt(j).toString();
                    String pnex = pEngine.getPredName(nex);
                    if(pnex.equals("voucher"))
                    {
                        Voucher v1 = new Voucher((byte[])nextext);
                        Voucher v2 = new Voucher((byte[])nextoffext);
                        if(!v1.equals(v2))
                            return false;
                        found = true;
                        break;
                    }
                    else if(pnex.equals("locationVoucher"))
                    {
                        LocationVoucher v1 = new LocationVoucher((byte[])nextext);
                        LocationVoucher v2 = new LocationVoucher((byte[])nextoffext);
                        if(!v1.equals(v2))
                            return false;
                        found = true;
                        break;
                    }
                    else if(pnex.equals("socialVoucher"))
                    {
                        SocialVoucher v1 = new SocialVoucher((byte[])nextext);
                        SocialVoucher v2 = new SocialVoucher((byte[])nextoffext);
                        if(!v1.equals(v2))
                            return false;
                        found = true;
                        break;
                    }
                }
                if(!found)
                {
                    byte[] b1 = (byte[]) nextext;
                    byte[] b2 = (byte[]) nextoffext;
                    if(b1.length != b2.length)
                        return false;
                    for(int k=0;k<b1.length;k++)
                    {
                        if(b1[k] != b2[k])
                            return false;
                    }
                }
            }
            else if(nextext instanceof Vector && nextoffext instanceof Vector)
            {
                Vector vn1 = (Vector) nextext;
                Vector vn2 = (Vector) nextoffext;
                if(vn1.size() != vn2.size())
                    return false;
                int siz = vn1.size();
                for(int j=0;j<siz;j++)
                {
                    if(!(vn1.elementAt(j).equals(vn2.elementAt(j))))
                        return false;
                }
            }
            else if(!(nextext.equals(nextoffext)))
                return false;
        }
        return true;
    }
    
    void computeAlternativeOffer(String request, int id, int ref)
    {
        queueRequest(request,id,ref,RECV);
        setReqStatus(id,"",RECV);
        Object storedOfferOptions = alternativeOffers.get(id);
        if(storedOfferOptions != null)
        {
            if(storedOfferOptions instanceof Hashtable[])
            {
                Hashtable[] storedOfferHash = (Hashtable[]) storedOfferOptions;
                if(storedOfferHash.length > 0)
                {
                    setReqStatus(id,storedOfferOptions,RECV);
                    return;
                }
            }
            else if(storedOfferOptions instanceof Vector)
            {
                Vector altOff = (Vector) storedOfferOptions;
                if(altOff.size() > 0)
                {
                    String offStr = ((Vector) altOff).remove(0).toString();
                    setReqStatus(id,offStr,RECV);
                    if(altOff.size() == 0)
                        alternativeOffers.remove(id);
                    else
                        alternativeOffers.put(id,altOff);
                    return;
                }
                else
                    alternativeOffers.remove(id);
            }
        }
        setReqStatus(id,"false",RECV);
    }
    
    private Vector hashList(Hashtable h, int id)
    {
        Enumeration refs = h.keys();
        Vector rlist = new Vector(0,1);
        while(refs.hasMoreElements())
        {
            Object okey = refs.nextElement();
            int nkey = Integer.parseInt(okey.toString());
            int nval = Integer.parseInt(h.get(okey).toString());
            if(nval == id)
                rlist.addElement(nkey);
        }
        return rlist;
    }
    
    public NegotiationMessage processOffer(NegotiationMessage off)
	{
        /* Special case: If the offer has subtype REJECT. We don't need to handle the subtype ACCEPT for now,
         * because the absence of a REJECT implicitly implies an acceptance. Eventually, if my original
         * request was rejected, it was probably because conditions at the other end changed, not because
         * the offer I sent was invalid.
         */
        if(off.getSubType() == NegotiationMessageType.REJECT)
        {
            String offEnt[] = off.entries();
            int offID[] = off.entryIDs();
            for(int i=0;i<off.numberOfEntries();i++)
            {
                int id = offID[i];
                int ref = off.getEntryRef(id);
                String offer = offEnt[i];
                Vector offext = off.extras(id);
                Object offopt = off.getOption(id);
                String request = backupReqRecv.get(Integer.toString(id)).toString();
                // Examine offer I sent to see if I sent the correct stuff
                // If yes, there is no point is resending it.
                // So figure out an alternative offer
                // If there doesn't exist an alternative offer, send a "false" offer
                
                boolean vint;
                if(offer.equals("") && offext.size() == 2 && offext.elementAt(0) instanceof Vector)
                    vint = verifyOfferIntegrity(id, "",offopt,offext);
                else
                    vint = verifyOfferIntegrity(id, request,offopt,offext);
                if(vint)
                    computeAlternativeOffer(request,id,ref);
                else
                {
                    // Add offer back to request queue
                    queueRequest(request,id,ref,RECV);
                    setReqStatus(id,offopt,RECV);
                }
                //if(getReqStatus(id,RECV).equals(""))
                //    setReqStatus(id,"false",RECV);
            }
            NegotiationMessage reply = createMessage(NegotiationMessageType.OFFER);
            reply = clearOffersToMessage(reply);
            return reply;
        }
        
        NegotiationMessage mreq;
        if(pendingRequestsMessage == null)
            mreq = createMessage(NegotiationMessageType.REQUEST);
        else
            mreq = (NegotiationMessage) pendingRequestsMessage.clone();
        // Create a POLICY message and fill in while looping over OFFER message entries
        NegotiationMessage npol;
        if(pendingPoliciesMessage == null)
            npol = createMessage(NegotiationMessageType.POLICY);
        else
            npol = (NegotiationMessage) pendingPoliciesMessage.clone();
        
		/* First process to see which requests for which offers have been received.
		 * Then remove those requests and try to satisfy the remaining requests received,
		 * or send a terminate message.
		 */
		String offEnt[] = off.entries();
		int offID[] = off.entryIDs();
        Vector satisfiedReqRecv = new Vector(0,1);
        Vector rejectedOffer = new Vector(0,1);
        int offn = off.numberOfEntries();
        boolean checkAgain[] = new boolean[offn];
        for(int i=0;i<offn;i++)
            checkAgain[i] = false;
        for(int iterations=0;iterations<2;iterations++) {
		for(int i=0;i<offn;i++)
		{
		    if(iterations == 1 && !checkAgain[i])
		        continue;
		    
			int id = offID[i];
			String offer = offEnt[i];
            String stelem = getStoredRequest(id,MADE);
            Vector offext = off.extras(id);
            boolean gratuitous = false;
            if(stelem == null || stelem.equals(""))
            {
                //if(id >= 0) // This is a request that has already been removed from my list but was not
                            // removed from the other side's list.
                    //continue;
                // A gratuitous offer
                gratuitous = true;
                if(offext.isEmpty())
                    continue;
                Object oreq = offext.remove(0);
                if(!(oreq.getClass() == (new String("")).getClass()))
                    continue;
                stelem = oreq.toString();
            }
			String requested = new String(stelem);
            StringTokenizer reqst = new StringTokenizer(requested,Constants.DELIM);
            String request = reqst.nextToken();
            Vector rex = new Vector(0,1);
            while(reqst.hasMoreTokens())
            {
                String roff = reqst.nextToken();
                rex.addElement(roff);
            }

            //String reqm = (String) requestsMade.remove(java.lang.Integer.toString(id));
            String reqm = (String) requestsMade.get(java.lang.Integer.toString(id));
            if(id < 0)
                reqm = requested;
            StringTokenizer reqmST = new StringTokenizer(reqm,Constants.DELIM);
            String reqSt = "(" + reqmST.nextToken();
            String supportStr = "";
            int refRecv = -1;
            String refReqRecv = "";
            if(id >= 0)
            {
                refRecv = java.lang.Integer.parseInt((assocMadeRecv.get(java.lang.Integer.toString(id))).toString());
                refReqRecv = getStoredRequest(refRecv,RECV);
                if(refReqRecv == null || refReqRecv.trim().equals(""))
                    refReqRecv = "";
                else
                {
                    refReqRecv = makeQuery(refReqRecv);
                    Vector rrrToks = pEngine.getTokens(Util.textToTerm(refReqRecv));
                    if(rrrToks.size() > 0)
                        refReqRecv = rrrToks.elementAt(0).toString();
                }
            }
            Vector supportToks = new Vector(0,1);
            while(reqmST.hasMoreTokens())
            {
                String nextTok = reqmST.nextToken();
                reqSt = reqSt + "," + nextTok;
                if(!(offer.equals("false") || offer.equals("true")))
                {
                    supportToks.addElement(nextTok);
                    continue;
                }
                if(offer.equals("false")) continue; // May be a HACK; don't add temporary relationships unless we need to,
                                                    // else future negotiations may be left with an incorrect state
                                                    // because of the addition of this temporary predicate.
                QueryResult ntq = pEngine.queryResult("",nextTok);
                if(ntq.count < 0)
                {
                    if(!refReqRecv.equals(""))
                        pEngine.addTemporaryPredicate(off.getSrc(),refReqRecv,nextTok);
                    if(supportStr.equals(""))
                        supportStr = "(" + nextTok + ")";
                    else
                        supportStr = supportStr + ",(" + nextTok + ")";
                }
            }
            reqSt = reqSt + ")";

            String originalOffer = new String(offer);
            /* For each request support predicate, check if a satisfying proof exists in 'offext'.
             * It is not necessary that every request support predicate must have a corresponding
             * proof object in the offer; some might just be predicates meant to interpret or provide
             * proper context to the things that are being negotiated. In the latter cases, 'checkProof'
             * should return 'true'.
             */
            /* Make 2 passes. One pass is to check the objects received against well-known predicates
             * that will record suitable information in the database. The second pass will then check
             * to see if the remaining predicates (which are created ad hoc) are satisfied.
             */
            if(!(offer.equals("false")))
            {
                Object option = off.getOption(id);
                // If this is an alternative offer, reformat the entry contents
                Vector oextra = offext;
                String preq = request;
                if(offer.equals("") && (option instanceof String))
                {
                    preq = new String(option.toString());
                    option = null;
                    rex = (Vector) offext.elementAt(0);
                    oextra = (Vector) offext.elementAt(1);
                }
                
                boolean supportFlag = true;
                // FIRST PASS
                Vector forSecondPass = new Vector(0,1);
                for(int j=0;j<rex.size();j++)
                {
                    //boolean cp = checkProof(request,rex.elementAt(j).toString(),offext,off.getOption(id));
                    boolean cp = checkProof(refReqRecv,preq,rex.elementAt(j).toString(),oextra,option);
                    //if(!checkProof(request,rex.elementAt(j).toString(),offext,off.getOption(id)))
                    if(!cp && proofFirstPassFailed)
                    {
                        supportFlag = false;
                        break;
                    }
                    if(!cp && !proofFirstPassFailed)
                        forSecondPass.addElement(j);
                }
                if(supportFlag)
                {   // SECOND PASS
                    for(int j=0;j<forSecondPass.size();j++)
                    {
                        int index = (Integer) forSecondPass.elementAt(j);
                        boolean cp = checkProof(refReqRecv,preq,rex.elementAt(index).toString(),oextra,option);
                        //boolean cp = checkProof(request,rex.elementAt(index).toString(),offext,off.getOption(id));
                        if(!cp)
                        {
                            supportFlag = false;
                            break;
                        }
                    }
                }
                if(!supportFlag)
                    offer = "false";
                if(offer.equals("false") && i<offn-1)
                {
                    checkAgain[i] = true;
                    continue;
                }
            }
            
            String origReqMade = getStoredRequest(id,MADE);
            // Check to see if the offer is invalid for some reason, and record it
            if(!(originalOffer.equals("false")) && offer.equals("false") && !gratuitous)
            {
                rejectedOffer.addElement(id);
                continue;
            }
            else if(offer.equals("true"))
                requestsMade.remove(java.lang.Integer.toString(id));
            
            // Save info about the fact that we have received a valid offer
            if(!offer.equals("false"))
            {
                //Testing purposes
                String negTest = SpherePrefs.getProperty("NegotiationTesting");
                if(negTest != null && negTest.equals("on"))
                {
                    Object orefersToReqRecv = assocMadeRecv.get(Integer.toString(id));
                    if(orefersToReqRecv != null)
                    {
                        int refersToReqRecv = Integer.parseInt(orefersToReqRecv.toString());
                        if(refersToReqRecv >= Constants.startUniqueRequestIDCount) numIntReqSat++;
                    }
                }
                
                if(origReqMade != null && !origReqMade.equals(""))
                {
                    String src = off.getSrc();
                    Object oroffs = receivedOffers.get(src);
                    Vector roffs;
                    if(oroffs == null)
                        roffs = new Vector(0,1);
                    else
                        roffs = (Vector) oroffs;
                    int ref = -1;
                    if(id >= 0)
                        ref = Integer.parseInt((assocMadeRecv.get(Integer.toString(id))).toString());
                    String assocRecv = getStoredRequest(ref,RECV);
                    Vector v = new Vector(2,0);
                    v.addElement(origReqMade);
                    v.addElement(assocRecv);
                    roffs.addElement(v);
                    receivedOffers.put(src,roffs);
                }
            }
            
            Vector rlist = hashList(assocRecvMade,id);
            for(int refi=0;refi<rlist.size();refi++)
            {
                backupReqRecv.remove(rlist.elementAt(refi));
                assocRecvMade.remove(rlist.elementAt(refi));
            }
            
			if(offer.equals("true"))
			{
				// Extract info from packet, and proof of compliance.
				String statement = "";
				if((statement = action(request)) != null)
				{
					//statement = "permitted(" + off.getSrc() + ",action(" + statement + "))";
                    //Compound c = (Compound) Util.textToTerm("action(" + statement + ")");
                    Compound c = (Compound) pEngine.convertStringToTerm("action(" + statement + ")");
                    if(c.arity() > 0)
                    {
                        String mode = c.arg(1).toString();
                        if(mode.equals("order"))
                            statement = "action(" + off.getSrc() + "," + statement + ")";
                        if(mode.equals("permission"))
                            statement = "permitted(" + off.getSrc() + ",action(" + statement + "))";
                        if(supportStr.equals(""))
                        {
                            pEngine.addStatement(statement);
                            pEngine.addTemporaryAssertion(off.getSrc(),statement);
                        }
                        else
                        {
                            pEngine.addStatement(statement + ":-" + supportStr);
                            pEngine.addTemporaryAssertion(off.getSrc(),statement + ":-" + supportStr);
                        }
                    }
                    //statement = format("action(" + statement + ")", off.getSrc());
					//pEngine.addStatement(statement);
				}
				else if((statement = possession(request)) != null)
				{
                    // Possessions cannot be revoked after granting (at least easily), so we don't
                    // handle temporary assertions here.
                    if(supportStr.equals(""))
                    {
    					pEngine.addStatement("possess(" + off.getSrc() + "," + statement + ")");
    					pEngine.addStatement("permitted(" + off.getSrc() + "," + statement + ")");
                        //pEngine.addStatement("possess(" + statement + ")");
                    }
                    else
                    {
                        pEngine.addStatement("possess(" + off.getSrc() + "," + statement + ") :- " + supportStr);
                        pEngine.addStatement("permitted(" + off.getSrc() + "," + statement + ") :- " + supportStr);
                    }
				}
                else if((statement = policy(request)) != null)
                {
                    String fst = format(statement,off.getSrc());
                    if(supportStr.equals(""))
                    {
                        pEngine.addStatement(fst);
                        pEngine.addTemporaryAssertion(off.getSrc(),fst);
                    }
                    else
                    {
                        pEngine.addStatement(fst + " :- " + supportStr);
                        pEngine.addTemporaryAssertion(off.getSrc(),fst + " :- " + supportStr);
                    }
                }
				else
				{
					//statement = "permitted(" + off.getSrc() + "," + request + ")";
                    String reqpred = pEngine.getPredName(request);
                    QueryResult stateQuery = pEngine.queryResult("","stateToRequest(State,(" + reqpred + "))");
					if(stateQuery.count > 0)
                        statement = format(stateQuery.result[0].get("State").toString(),off.getSrc());
                    else
                        statement = format(request,off.getSrc());
                    if(supportStr.equals(""))
                    {
                        pEngine.addStatement(statement);
                        pEngine.addTemporaryAssertion(off.getSrc(),statement);
                    }
                    else
                    {
                        pEngine.addStatement(statement + ":-" + supportStr);
                        pEngine.addTemporaryAssertion(off.getSrc(),statement + ":-" + supportStr);
                    }
				}
                pEngine.removeStatement("request((" + reqSt + "),r)");
                pEngine.removeStatement("request((" + reqSt + "),q)");
			}
			else if(offer.equals("false"))
			{
                // First cycle through alternatives data structures and remove possible duplicates
                updateAlternativesUponFalseOffer(reqm);
                
				// Consider an alternate request and replace entry.
			    int assoc = -1;
                if(id >= 0)
                    assoc = java.lang.Integer.parseInt((assocMadeRecv.get(java.lang.Integer.toString(id))).toString());
                //policyRequest.remove(Integer.toString(assoc));
                if(assoc != -1)      // Not a reference to initial requests made
                {
                    Vector altReq = nextAlternativeRequests(assoc);
                    if(altReq == null)
                    {
                        Vector vpol = (Vector) policyRequest.remove(Integer.toString(assoc));
                        if(vpol != null && vpol.size() > 0)
                        {
                            for(int j=0;j<vpol.size();j++)
                            {
                                // Extract support string and put it as extra; change rmade to be the first token
                                String prmade = (vpol.elementAt(j)).toString();
                                StringTokenizer pst = new StringTokenizer(prmade,Constants.DELIM);
                                String polmade = pst.nextToken();
                                int pnum = uniqueReqID(polmade);
                                npol.addEntry(polmade, pnum);
                                npol.addEntryRef(assoc,pnum);
                                npol.setOption("p", pnum);
                                String pqueued = "policy(" + polmade + ")";
                                while(pst.hasMoreTokens())
                                {
                                    String pnt = pst.nextToken();
                                    pqueued = pqueued + Constants.DELIM + pnt;
                                    Object osup = getSupportObject(pnt);
                                    if(osup != null)
                                        npol.attachExtra(pnum, osup);
                                    // Try alternatives here in the 'else' part
                                    //reply.attachExtra(rnum, rst.nextToken());
                                }
                                // Since we are sending this request, we don't need to store object associations
                                queueRequest(pqueued,pnum,assoc,MADE);
                                setReqStatus(pnum,"",MADE);
                            }
                            requestsMade.remove(java.lang.Integer.toString(id));
                            assocMadeRecv.remove(java.lang.Integer.toString(id));
                            continue;
                        }
                        else
                        {
                            setReqStatus(assoc,"false",RECV);
                            appendMessage(assoc,"I cannot satisfy " + reqm,RECV);
                            requestsMade.remove(java.lang.Integer.toString(id));
                        }
                    }
                    else
                    {
                        // Form a REQUEST message and return it.
                        for(int j=0;j<altReq.size();j++)
                        {
                            // Extract support string and put it as extra; change rmade to be the first token
                            String rmade = (altReq.elementAt(j)).toString();
                            StringTokenizer rst = new StringTokenizer(rmade,Constants.DELIM);
                            String reqmade = rst.nextToken();
                            int rnum = uniqueReqID(reqmade);
                            mreq.addEntry(reqmade, rnum);
                            mreq.addEntryRef(assoc,rnum);
                            if(queryPred(reqmade))
                                mreq.setOption("q", rnum);
                            else
                                mreq.setOption("r", rnum);
                            while(rst.hasMoreTokens())
                            {
                                Object osup = getSupportObject(rst.nextToken());
                                if(osup != null)
                                    mreq.attachExtra(rnum, osup);
                                // Try alternatives here in the 'else' part
                                //mreq.attachExtra(rnum, rst.nextToken());
                            }
                			// Since we are sending this request, we don't need to store object associations
                            queueRequest(rmade,rnum,assoc,MADE);
                            setReqStatus(rnum,"",MADE);
                        }
                        //return mreq;
                        requestsMade.remove(java.lang.Integer.toString(id));
                        assocMadeRecv.remove(java.lang.Integer.toString(id));
                        continue;
                    }
                }
                else    // This was an initial request with no references; Remove it!
                    requestsMade.remove(java.lang.Integer.toString(id));
                if(reqm.equals("member"))
                {
                    if(id >= 0)
                    {
                        Vector ext = (Vector) off.extras(id);
                        if(!ext.isEmpty())
                            failureMessage = ext.elementAt(0).toString();
                    }
                }
			}
			else
			{
			    Object op = off.getOption(id);
			    Hashtable dummy[] = new Hashtable[1];
			    if(op.getClass() == dummy.getClass())
			    {
			        // Add query results to database. For now, just add one statement for each query result.
                    Hashtable qres[] = (Hashtable[])op;
                    String unist;
                    for(int ri=0;ri<qres.length;ri++)
                    {
                        unist = pEngine.unify(request,qres[ri],null);
                        
                        supportStr = "";
                        for(int toki=0;toki<supportToks.size();toki++)
                        {
                            String nextTok = supportToks.elementAt(toki).toString();
                            nextTok = pEngine.unify(nextTok,qres[ri],null);
                            QueryResult ntq = pEngine.queryResult("",nextTok);
                            if(ntq.count < 0)
                            {
                                if(!refReqRecv.equals(""))
                                    pEngine.addTemporaryPredicate(off.getSrc(),refReqRecv,nextTok);
                                if(supportStr.equals(""))
                                    supportStr = "(" + nextTok + ")";
                                else
                                    supportStr = supportStr + ",(" + nextTok + ")";
                            }
                        }
                        
                        //Vector univec = pEngine.getTokens((Compound)Util.textToTerm(unist));
                        Vector univec = pEngine.getTokens((Compound) pEngine.convertStringToTerm(unist));
                        for(int rj=0;rj<univec.size();rj++)
                        {
                            String stmt = (univec.elementAt(rj)).toString();
                            //pEngine.addStatement(format(stmt,off.getSrc()));
                            String statement = null;
                            if((statement = action(stmt)) != null)
                            {
                                //statement = "permitted(" + off.getSrc() + ",action(" + statement + "))";
                                //pEngine.addStatement(statement);
                                //Compound c = (Compound) Util.textToTerm("action(" + statement + ")");
                                Compound c = (Compound) pEngine.convertStringToTerm("action(" + statement + ")");
                                if(c.arity() > 0)
                                {
                                    String mode = c.arg(1).toString();
                                    if(mode.equals("order"))
                                        statement = "action(" + off.getSrc() + "," + statement + ")";
                                    if(mode.equals("permission"))
                                        statement = "permitted(" + off.getSrc() + ",action(" + statement + "))";
                                    if(supportStr.equals(""))
                                    {
                                        pEngine.addStatement(statement);
                                        pEngine.addTemporaryAssertion(off.getSrc(),statement);
                                    }
                                    else
                                    {
                                        pEngine.addStatement(statement + ":-" + supportStr);
                                        pEngine.addTemporaryAssertion(off.getSrc(),statement + ":-" + supportStr);
                                    }
                                }
                                
                            }
                            else if((statement = possession(stmt)) != null)
                            {
                                if(supportStr.equals(""))
                                {
                                    pEngine.addStatement("possess(" + off.getSrc() + "," + statement + ")");
                                    pEngine.addStatement("permitted(" + off.getSrc() + "," + statement + ")");
                                    //pEngine.addStatement("possess(" + statement + ")");
                                }
                                else
                                {
                                    pEngine.addStatement("possess(" + off.getSrc() + "," + statement + ") :- " + supportStr);
                                    pEngine.addStatement("permitted(" + off.getSrc() + "," + statement + ") :- " + supportStr);
                                }
                            }
                            else if((statement = policy(stmt)) != null)
                            {
                                String fst = format(statement,off.getSrc());
                                if(supportStr.equals(""))
                                {
                                    pEngine.addStatement(fst);
                                    pEngine.addTemporaryAssertion(off.getSrc(),fst);
                                }
                                else
                                {
                                    pEngine.addStatement(fst + " :- " + supportStr);
                                    pEngine.addTemporaryAssertion(off.getSrc(),fst + " :- " + supportStr);
                                }
                            }
                            else
                            {
                                // Query: Is the negotiator in a particular "state"?
                                String reqpred = pEngine.getPredName(request);
                                /*statement = format(reqpred,off.getSrc());
                                pEngine.addStatement(statement);*/
                                QueryResult stateQuery = pEngine.queryResult("","stateToRequest(State,(" + reqpred + "))");
                                if(stateQuery.count > 0)
                                    statement = format(stateQuery.result[0].get("State").toString(),off.getSrc());
                                else
                                    statement = format(stmt,off.getSrc());
                                if(supportStr.equals(""))
                                {
                                    pEngine.addStatement(statement);
                                    pEngine.addTemporaryAssertion(off.getSrc(),statement);
                                }
                                else
                                {
                                    pEngine.addStatement(statement + ":-" + supportStr);
                                    pEngine.addTemporaryAssertion(off.getSrc(),statement + ":-" + supportStr);
                                }
                            }
                        }
                        /*for(int rsup=0;rsup<rex.size();rsup++)
                        {
                            String supStr = (String) rex.elementAt(rsup);
                            String unSupStr = pEngine.unify(supStr,qres[ri],null);
                            pEngine.addStatement(unSupStr);
                            addToStore(unSupStr,offext);
                        }*/
                    }
                    pEngine.removeStatement("request((" + reqSt + "),r)");
                    pEngine.removeStatement("request((" + reqSt + "),q)");
                    requestsMade.remove(java.lang.Integer.toString(id));
			    }
			    else if(op.getClass() == (new String()).getClass())
			    {
					// Check if the returned offer is 'ok' compared to the request made,
                    StringTokenizer opst = new StringTokenizer(op.toString(),Constants.DELIM);
                    String rop = opst.nextToken();
                    boolean compromise;
                    Object priorReqRecv = assocMadeRecv.get(java.lang.Integer.toString(id));
                    int pindex = java.lang.Integer.parseInt(priorReqRecv.toString());
                    compromise = applyHeuristic(pindex,id,op.toString());
                    if(compromise)
                    {
                        String src = off.getSrc();
                        Object oroffs = receivedOffers.get(src);
                        Vector roffs;
                        if(oroffs == null)
                            roffs = new Vector(0,1);
                        else
                            roffs = (Vector) oroffs;
                        String assocRecv = getStoredRequest(pindex,RECV);
                        Vector v = new Vector(2,0);
                        v.addElement(op.toString());
                        v.addElement(assocRecv);
                        roffs.addElement(v);
                        receivedOffers.put(src,roffs);
                        if(policy(getStoredRequest(id,MADE)) != null)
                            rop = "policy(" + rop + ")";
                        // Accept the offer, and register changes in the database
                        String statement = "";
                        if((statement = action(rop)) != null)
                        {
                            Compound c = (Compound) pEngine.convertStringToTerm("action(" + statement + ")");
                            if(c.arity() > 0)
                            {
                                String mode = c.arg(1).toString();
                                if(mode.equals("order"))
                                {
                                    statement = "action(" + off.getSrc() + "," + statement + ")";
                                    pEngine.addStatement(statement);
                                }
                                if(mode.equals("permission"))
                                {
                                    statement = "permitted(" + off.getSrc() + ",action(" + statement + "))";
                                    pEngine.addStatement(statement);
                                }
                            }
                        }
                        else if((statement = possession(rop)) != null)
                        {
                            pEngine.addStatement("possess(" + off.getSrc() + "," + statement + ")");
                            pEngine.addStatement("permitted(" + off.getSrc() + "," + statement + ")");
                            //pEngine.addStatement("possess(" + statement + ")");
                        }
                        else if((statement = policy(rop)) != null)
                        {
                            pEngine.addStatement(format(statement,off.getSrc()));
                        }
                        else
                        {
                            //statement = "permitted(" + off.getSrc() + "," + request + ")";
                            String reqpred = pEngine.getPredName(rop);
                            QueryResult stateQuery = pEngine.queryResult("","stateToRequest(State,(" + reqpred + "))");
                            if(stateQuery.count > 0)
                            {
                                statement = format(stateQuery.result[0].get("State").toString(),off.getSrc());
                                pEngine.addStatement(statement);
                            }
                        }
                        pEngine.removeStatement("request((" + reqSt + "),r)");
                        pEngine.removeStatement("request((" + reqSt + "),q)");
                        requestsMade.remove(java.lang.Integer.toString(id));
                    }
                    else
                    {
                        rejectedOffer.addElement(id);
                        String src = off.getSrc();
                        Object oroffs = receivedOffers.get(src);
                        Vector roffs;
                        if(oroffs == null)
                            roffs = new Vector(0,1);
                        else
                            roffs = (Vector) oroffs;
                        int roffsize = roffs.size();
                        if(roffsize > 0)
                            roffs.remove(roffsize-1);
                        receivedOffers.put(src,roffs);
                        continue;
                    }
			    }
			}
            
            // Check for pending unsatisfied policies. Collect them in a POLICY message
            if(id >= 0 && !(offer.equals("false")))
            {
                int origReq = java.lang.Integer.parseInt((assocMadeRecv.get(java.lang.Integer.toString(id))).toString());
                Vector vpol = (Vector) policyRequest.remove(Integer.toString(origReq));
                if(vpol != null && vpol.size() > 0)
                {
                    for(int j=0;j<vpol.size();j++)
                    {
                        // Extract support string and put it as extra; change rmade to be the first token
                        String prmade = (vpol.elementAt(j)).toString();
                        StringTokenizer pst = new StringTokenizer(prmade,Constants.DELIM);
                        String polmade = pst.nextToken();
                        int pnum = uniqueReqID(polmade);
                        npol.addEntry(polmade, pnum);
                        npol.addEntryRef(origReq,pnum);
                        npol.setOption("p", pnum);
                        String pqueued = "policy(" + polmade + ")";
                        while(pst.hasMoreTokens())
                        {
                            String pnt = pst.nextToken();
                            pqueued = pqueued + Constants.DELIM + pnt;
                            Object osup = getSupportObject(pnt);
                            if(osup != null)
                                npol.attachExtra(pnum, osup);
                            // Try alternatives here in the 'else' part
                            //reply.attachExtra(rnum, rst.nextToken());
                        }
                        // Since we are sending this request, we don't need to store object associations
                        queueRequest(pqueued,pnum,origReq,MADE);
                        setReqStatus(pnum,"",MADE);
                    }
                    assocMadeRecv.remove(java.lang.Integer.toString(id));
                    continue;
                }
            }
            else if(id >= 0 && offer.equals("false"))
            {
                int origReq = java.lang.Integer.parseInt((assocMadeRecv.get(java.lang.Integer.toString(id))).toString());
                if(origReq != -1)
                {
                    String origReqStatus = (getReqStatus(origReq,RECV)).toString();
                    if(origReqStatus.equals("false"))
                    {
                        if(npol != null)
                        {
                            policyRequest.remove(Integer.toString(origReq));
                            int pent = npol.numberOfEntries();
                            int clearEntryID[] = new int[pent];
                            int newcount = 0;
                            for(int j=0;j<pent;j++)
                            {
                                int pref = npol.getEntryRef(npol.entryID[j]);
                                if(pref == origReq)
                                    clearEntryID[newcount++] = npol.entryIDs()[j];
                            }
                            for(int j=0;j<newcount;j++)
                                npol.clearEntry(clearEntryID[j]);
                        }
                    }
                }
            }
            
            // Collect received requests with originally "false" offers, and which I cannot send a reject for 
            if(id >= 0 && (originalOffer.equals("false") || !(offer.equals("false"))))
            {
                Object made = assocMadeRecv.remove(java.lang.Integer.toString(id));
                /* Check if more offers remain to be received before we deem a received request satisfied; because
                 * other requests made may refer to this particular request received (whose id = 'made').
                 * At this stage, 'made' cannot have any pending alternatives either; if it had, those would be
                 * detected earlier in the loop, and this code block would not be reached.
                 * Another possibility is that 'made' was satisfied earlier through a combination of unrelated
                 * requests made (not including 'id'), so this reference link is no longer even valid.
                 */
                if(Integer.parseInt(made.toString()) >= 0 && !assocMadeRecv.containsValue(made) &&
                        requestsRecv.containsKey(made))
                    satisfiedReqRecv.addElement(made);
            }
		}
        }
		
        pendingRequestsMessage = mreq;
        pendingPoliciesMessage = npol;

        // Check which requests I have made that I can send an offer reject for
        NegotiationMessage orej = null;
        if(!(rejectedOffer.isEmpty()))
            orej = createMessage(NegotiationMessageType.OFFER,NegotiationMessageType.REJECT);
        for(int rej=0;rej<rejectedOffer.size();rej++)
        {
            int rid = java.lang.Integer.parseInt(rejectedOffer.elementAt(rej).toString());
            orej.addEntry(off.getEntry(rid),rid);
            orej.addEntryRef(Integer.parseInt(assocMadeRecv.get(Integer.toString(rid)).toString()),rid);
            orej.setOption(off.getOption(rid),rid);
            Vector rejext = off.extras(rid);
            for(int rx=0;rx<rejext.size();rx++)
                orej.attachExtra(rid,rejext.elementAt(rx));
        }
        if(orej != null)
            return orej;

        // Return POLICY message if it contains anything
        if(!policyRequest.isEmpty())
        {
            Enumeration keys = policyRequest.keys();
            while(keys.hasMoreElements())
            {
                Object key = keys.nextElement();
                Vector pols = (Vector) policyRequest.remove(key);
                int keyval = Integer.parseInt(key.toString());
                if(!(pols == null || pols.size() == 0))
                {
                    for(int j=0;j<pols.size();j++)
                    {
                        // Extract support string and put it as extra; change rmade to be the first token
                        String pmade = (pols.elementAt(j)).toString();
                        StringTokenizer pst = new StringTokenizer(pmade,Constants.DELIM);
                        String polmade = pst.nextToken();
                        int pnum = uniqueReqID(polmade);
                        npol.addEntry(polmade, pnum);
                        npol.addEntryRef(keyval,pnum);
                        npol.setOption("p", pnum);
                        String pqueued = "policy(" + polmade + ")";
                        while(pst.hasMoreTokens())
                        {
                            String pnt = pst.nextToken();
                            pqueued = pqueued + Constants.DELIM + pnt;
                            Object osup = getSupportObject(pnt);
                            if(osup != null)
                                npol.attachExtra(pnum, osup);
                            // Try alternatives here in the 'else' part
                            //reply.attachExtra(rnum, rst.nextToken());
                        }
                        // Since we are sending this request, we don't need to store object associations
                        queueRequest(pqueued,pnum,keyval,MADE);
                        setReqStatus(pnum,"",MADE);
                    }
                }
            }
        }
        
        // Send REQUEST message if it has any entries
        if(mreq.numberOfEntries() > 0)
        {
            pendingRequestsMessage = null;
            return mreq;
        }
        
        // Send POLICY message if it has any entries
        if(npol.numberOfEntries() > 0)
        {
            pendingPoliciesMessage = null;
            return npol;
        }
        
        /* At this point, there can't be pending requests MADE if there are no pending requests RECEIVED
         * because while servicing requests, we send a counter-request for every unsatisfied request RECEIVED
         * until we are able to make an offer one way or another. Therefore, at this point in the code,
         * the other side must have already sent me offers for my requests MADE, if I don't have pending RECEIVED.
         */
        //if(requestsRecv.size() == 0)
	    if(requestsRecvEmpty())
			return createMessage(NegotiationMessageType.TERMINATE);
		
	    // We still have requests to satisfy. Clear backlog and send offer as reply.
		NegotiationMessage moff = createMessage(NegotiationMessageType.OFFER);
		updateReqsRecv();
        
        for(int i=0;i<satisfiedReqRecv.size();i++)
        {
            Object srrStatus = getReqStatus(java.lang.Integer.parseInt(satisfiedReqRecv.elementAt(i).toString()),RECV);
            assert(srrStatus != null);
            if(srrStatus.equals(""))
                setReqStatus(java.lang.Integer.parseInt(satisfiedReqRecv.elementAt(i).toString()),"false",RECV);
        }
        
        // Check off all requestsRecv that I have no hope of satisfying to "false"
        Enumeration erecv = requestsRecv.keys();
        while(erecv.hasMoreElements())
        {
            Object nrr = erecv.nextElement();
            Object erst = getReqStatus(Integer.parseInt(nrr.toString()),RECV);
            if(erst.equals(""))
            {
                if(!assocMadeRecv.containsValue(nrr))
                {   // The else case will be dealt with below, after 'clearOffersToMessage'
                    if(erst.equals(""))
                        // No alternatives/counter-requests, and I updateReqRecv() failed on this
                        setReqStatus(Integer.parseInt(nrr.toString()),"false",RECV);
                }
            }
        }
        
        moff = clearOffersToMessage(moff);
        if(moff.numberOfEntries() == 0)
        {
            // Check if we have any alternative requests pending. If we do, send them,
            // otherwise set status of all received requests to false and send a negative offer message.
            mreq = createMessage(NegotiationMessageType.REQUEST);
            Enumeration rmid = requestsMade.keys();
            while(rmid.hasMoreElements())
            {
                Object nid = rmid.nextElement();
                String reqm = (String) requestsMade.get(nid);
                int assoc = java.lang.Integer.parseInt((assocMadeRecv.get(nid)).toString());
                if(assoc != -1)      // Not a reference to initial requests made
                {
                    requestsMade.remove(nid);
                    assocMadeRecv.remove(nid);
                    Vector altReq = nextAlternativeRequests(assoc);
                    if(altReq == null)
                    {
                        Vector vpol = (Vector) policyRequest.remove(Integer.toString(assoc));
                        if(vpol != null && vpol.size() > 0)
                        {
                            for(int j=0;j<vpol.size();j++)
                            {
                                // Extract support string and put it as extra; change rmade to be the first token
                                String prmade = (vpol.elementAt(j)).toString();
                                StringTokenizer pst = new StringTokenizer(prmade,Constants.DELIM);
                                String polmade = pst.nextToken();
                                int pnum = uniqueReqID(polmade);
                                npol.addEntry(polmade, pnum);
                                npol.addEntryRef(assoc,pnum);
                                npol.setOption("p", pnum);
                                String pqueued = "policy(" + polmade + ")";
                                while(pst.hasMoreTokens())
                                {
                                    String pnt = pst.nextToken();
                                    pqueued = pqueued + Constants.DELIM + pnt;
                                    Object osup = getSupportObject(pnt);
                                    if(osup != null)
                                        npol.attachExtra(pnum, osup);
                                    // Try alternatives here in the 'else' part
                                    //reply.attachExtra(rnum, rst.nextToken());
                                }
                                // Since we are sending this request, we don't need to store object associations
                                queueRequest(pqueued,pnum,assoc,MADE);
                                setReqStatus(pnum,"",MADE);
                            }
                            continue;
                        }
                        else
                        {
                            setReqStatus(assoc,"false",RECV);
                            appendMessage(assoc,"I cannot satisfy " + reqm,RECV);
                        }
                    }
                    else
                    {
                        for(int j=0;j<altReq.size();j++)
                        {
                            // Extract support string and put it as extra; change rmade to be the first token
                            String rmade = (altReq.elementAt(j)).toString();
                            StringTokenizer rst = new StringTokenizer(rmade,Constants.DELIM);
                            String reqmade = rst.nextToken();
                            int rnum = uniqueReqID(reqmade);
                            mreq.addEntry(reqmade, rnum);
                            mreq.addEntryRef(assoc,rnum);
                            if(queryPred(reqmade))
                                mreq.setOption("q", rnum);
                            else
                                mreq.setOption("r", rnum);
                            while(rst.hasMoreTokens())
                            {
                                Object osup = getSupportObject(rst.nextToken());
                                if(osup != null)
                                    mreq.attachExtra(rnum, osup);
                                // Try alternatives here in the 'else' part
                                //mreq.attachExtra(rnum, rst.nextToken());
                            }
                			// Since we are sending this request, we don't need to store object associations
                            queueRequest(rmade,rnum,assoc,MADE);
                            setReqStatus(rnum,"",MADE);
                        }
                    }
                }
                if(reqm.equals("member"))
                {
                    Vector ext = (Vector) off.extras(Integer.parseInt(nid.toString()));
                    if(!ext.isEmpty())
                        failureMessage = ext.elementAt(0).toString();
                }
            }
            if(mreq.numberOfEntries() > 0)
                return mreq;
            else
            {
                if(npol.numberOfEntries() > 0)
                {
                    // Return POLICY message if it contains anything
                    if(npol.numberOfEntries() > 0)
                    {
                        pendingPoliciesMessage = null;
                        return npol;
                    }
                    else
                        pendingPoliciesMessage = npol;
                }
                else
                {
                    moff = clearOffersToMessage(moff);
                    if(moff.numberOfEntries() == 0)
                    {
                        Enumeration rrid = requestsRecv.keys();
                        while(rrid.hasMoreElements())
                            setReqStatus(Integer.parseInt(rrid.nextElement().toString()),"false",RECV);
                        moff = clearOffersToMessage(moff);
                        if(moff.numberOfEntries() == 0)
                            return createMessage(NegotiationMessageType.TERMINATE);
                    }
                }
            }
        }
        return moff;
	}
	
    // For request support predicate, check if a satisfying Object exists in 'plist'
	private boolean checkProof(String refReqRecv, String mainreq, String req, Vector plist, Object recvOpt)
    {
        proofFirstPassFailed = true;
        String negTest = SpherePrefs.getProperty("NegotiationTesting");
        if(negTest != null && negTest.equals("on"))
        {
            proofFirstPassFailed = false;
            return true;
        }
        String preq = new String(mainreq);
        if(possession(mainreq) != null)
        {
            if(recvOpt instanceof Hashtable[])
            {
                Hashtable hopt = ((Hashtable[]) recvOpt)[0];
                String ureq = pEngine.unify(mainreq,hopt,null);
                preq = new String(ureq);
                req = pEngine.unify(req,hopt,null);
            }
        }
        String stmt = "";
        String pred = pEngine.getPredName(req);
        if(pred.equals("certificate"))
        {
            String cname = pEngine.getArgument(req,1);
            // HACK-HACK-HACK (just for testing). Commented out in the general case.
            /*if(cname.equals("boelter"))
                return true;*/
            // END of HACK
            for(int i=0;i<plist.size();i++)
            {
                Object pel = plist.elementAt(i);
                if(pel instanceof Certificate)
                {
                    Certificate c = (Certificate) pel;
                    boolean ret = Helper.validCertificate(c);
                    if(ret)
                        return true;
                }
            }
        }
        else if(pred.equals("locationVoucher"))
        {
            proofFirstPassFailed = false;
            String pobject = pEngine.getArgument(preq,1);
            String eobject = pEngine.getArgument(req,1);
            if(!pobject.equals(eobject) || Util.textToTerm(eobject).isVariable())
                return true;
            //Term tv = Util.textToTerm(req);
            Term tv = pEngine.convertStringToTerm(req);
            int art = tv.arity();
            for(int i=0;i<plist.size();i++)
            {
                Object pel = plist.elementAt(i);
                if(pel instanceof byte[])
                {
                    LocationVoucher lv = new LocationVoucher((byte[])pel, true);
                    QueryResult qr = pEngine.queryResult("","negotiator('" + negThreadName + "',P)");
                    String negID = removeApostrophes(qr.result[0].get("P").toString());
                    if(art == 1)
                    {   // <name>
                        qr = pEngine.queryResult("","localSphereID(P)");
                        String locID = removeApostrophes(qr.result[0].get("P").toString());
                        byte[] lvbytes = new byte[((byte[])pel).length];
                        for(int j=0;j<((byte[])pel).length;j++)
                            lvbytes[j] = ((byte[])pel)[j];
                        LocationVoucher lv1 = new LocationVoucher(lvbytes,true);
                        boolean ret = VoucherManager.validVoucher(lv1,locID,negID);
                        if(ret)
                        {
                            String opq = new String(lv1.getSubField(VoucherOptions.CERTIFICATE));
                            if(Debug.on)
                                Debug.println(ModuleName,Debug.EXTRAINFO,"Received certification '" + opq + "'");
                            /*String arg = "lv";
                            if(pEngine.getPredName(opq).equals("locationSphere"))
                                arg = pEngine.getArgument(opq,1);*/
                            String vname = pEngine.getArgument(req,1);
                            if(pEngine.containsVariables(vname))
                            {
                                Hashtable qres[] = (Hashtable[])recvOpt;
                                // Assume that only one variable binding exists or is useful.
                                String unist = pEngine.unify(req,qres[0],null);
                                vname = pEngine.getArgument(unist,1);
                            }
                            recordCredentials(vname,lv);
                            VoucherManager.storeVoucher(removeApostrophes(vname),lv,true);
                            return true;
                        }
                    }
                    else if(art == 2)
                    {
                        String verID = removeApostrophes(pEngine.getArgument(req,2));
                        String lver = new String(lv.getVoucherID());
                        String lvee = new String(lv.getVoucheeID());
                        boolean ret = false;
                        if(lvee.equals(negID))              // <name> <voucher-name>
                            ret = VoucherManager.validVoucher(lv,negID,verID);
                        else if(lver.equals(negID))         // <name> <vouchee-name>
                            ret = VoucherManager.validVoucher(lv,verID,negID);
                        if(ret)
                        {
                            String vname = pEngine.getArgument(req,1);
                            if(pEngine.containsVariables(vname))
                            {
                                Hashtable qres[] = (Hashtable[])recvOpt;
                                // Assume that only one variable binding exists or is useful.
                                String unist = pEngine.unify(req,qres[0],null);
                                vname = pEngine.getArgument(unist,1);
                            }
                            recordCredentials(vname,lv);
                        }
                        else
                        {
                            long dur = 0;
                            try{
                                dur = Long.parseLong(verID);
                            } catch(NumberFormatException nfe) {return false;}
                            // <name> <duration>
                            qr = pEngine.queryResult("","localSphereID(P)");
                            String locID = removeApostrophes(qr.result[0].get("P").toString());
                            byte[] lvbytes = new byte[((byte[])pel).length];
                            for(int j=0;j<((byte[])pel).length;j++)
                                lvbytes[j] = ((byte[])pel)[j];
                            LocationVoucher lv1 = new LocationVoucher(lvbytes,true);
                            ret = VoucherManager.validVoucher(lv1,locID,negID);
                            long vdur = lv1.getEndDateAndTimeAsLong() - lv1.getStartDateAndTimeAsLong();
                            if(vdur < dur)
                                return false;
                            if(ret)
                            {
                                String opq = new String(lv1.getSubField(VoucherOptions.CERTIFICATE));
                                if(Debug.on)
                                    Debug.println(ModuleName,Debug.EXTRAINFO,"Received certification '" + opq + "'");
                                String vname = pEngine.getArgument(req,1);
                                if(pEngine.containsVariables(vname))
                                {
                                    Hashtable qres[] = (Hashtable[])recvOpt;
                                    // Assume that only one variable binding exists or is useful.
                                    String unist = pEngine.unify(req,qres[0],null);
                                    vname = pEngine.getArgument(unist,1);
                                }
                                recordCredentials(vname,lv);
                                VoucherManager.storeVoucher(removeApostrophes(vname),lv,true);
                                return true;
                            }
                        }
                        return ret;
                    }
                    else if(art == 3)
                    {
                        String third = pEngine.getArgument(req,3);
                        boolean ret = false;
                        long dur = 0;
                        try{
                            dur = Long.parseLong(third);
                        } catch(NumberFormatException nfe)
                        {   // <name> <voucher-name> <vouchee-name>
                            ret = VoucherManager.validVoucher(lv,removeApostrophes(third),
                                    removeApostrophes(pEngine.getArgument(req,2)));
                            if(ret)
                            {
                                String vname = pEngine.getArgument(req,1);
                                if(pEngine.containsVariables(vname))
                                {
                                    Hashtable qres[] = (Hashtable[])recvOpt;
                                    // Assume that only one variable binding exists or is useful.
                                    String unist = pEngine.unify(req,qres[0],null);
                                    vname = pEngine.getArgument(unist,1);
                                }
                                recordCredentials(vname,lv);
                            }
                            return ret;
                        }
                        String verID = removeApostrophes(pEngine.getArgument(req,2));
                        String lver = new String(lv.getVoucherID());
                        String lvee = new String(lv.getVoucheeID());
                        if(lvee.equals(negID))              // <name> <voucher-name> <duration>
                            ret = VoucherManager.validVoucher(lv,negID,verID);
                        else if(lver.equals(negID))         // <name> <vouchee-name> <duration>
                            ret = VoucherManager.validVoucher(lv,verID,negID);
                        long vdur = lv.getEndDateAndTimeAsLong() - lv.getStartDateAndTimeAsLong();
                        if(vdur < dur)
                            return false;
                        if(ret)
                        {
                            String vname = pEngine.getArgument(req,1);
                            if(pEngine.containsVariables(vname))
                            {
                                Hashtable qres[] = (Hashtable[])recvOpt;
                                // Assume that only one variable binding exists or is useful.
                                String unist = pEngine.unify(req,qres[0],null);
                                vname = pEngine.getArgument(unist,1);
                            }
                            recordCredentials(vname,lv);
                        }
                        return ret;
                    }
                    else if(art == 4)
                    {   // <name> <voucher-name> <vouchee-name> <duration>
                        String verID = removeApostrophes(pEngine.getArgument(req,2));
                        String veeID = removeApostrophes(pEngine.getArgument(req,3));
                        boolean ret = VoucherManager.validVoucher(lv,veeID,verID);
                        long vdur = lv.getEndDateAndTimeAsLong() - lv.getStartDateAndTimeAsLong();
                        long dur = Long.parseLong(pEngine.getArgument(req,4));
                        if(vdur < dur)
                            return false;
                        if(ret)
                        {
                            String vname = pEngine.getArgument(req,1);
                            if(pEngine.containsVariables(vname))
                            {
                                Hashtable qres[] = (Hashtable[])recvOpt;
                                // Assume that only one variable binding exists or is useful.
                                String unist = pEngine.unify(req,qres[0],null);
                                vname = pEngine.getArgument(unist,1);
                            }
                            recordCredentials(vname,lv);
                        }
                        return ret;
                    }
                }
            }
        }
        else if(pred.equals("socialVoucher"))
        {
            proofFirstPassFailed = false;
            String pobject = pEngine.getArgument(preq,1);
            String eobject = pEngine.getArgument(req,1);
            if(!pobject.equals(eobject) || Util.textToTerm(eobject).isVariable())
                return true;
            //Term tv = Util.textToTerm(req);
            Term tv = pEngine.convertStringToTerm(req);
            int art = tv.arity();
            for(int i=0;i<plist.size();i++)
            {
                Object pel = plist.elementAt(i);
                if(pel instanceof byte[])
                {
                    SocialVoucher sv = new SocialVoucher((byte[])pel, true);
                    QueryResult qr = pEngine.queryResult("","negotiator('" + negThreadName + "',P)");
                    String negID = removeApostrophes(qr.result[0].get("P").toString());
                    if(art == 2)
                    {   // <name>
                        qr = pEngine.queryResult("","localSphereID(P)");
                        String locID = removeApostrophes(qr.result[0].get("P").toString());
                        byte[] svbytes = new byte[((byte[])pel).length];
                        for(int j=0;j<((byte[])pel).length;j++)
                            svbytes[j] = ((byte[])pel)[j];
                        SocialVoucher sv1 = new SocialVoucher(svbytes,true);
                        boolean ret = VoucherManager.validVoucher(sv1,locID,negID);
                        if(ret)
                        {
                            String opq = new String(sv1.getSubField(VoucherOptions.CERTIFICATE));
                            if((pEngine.getPredName(opq)).equals("socialSphere"))
                                if(!((pEngine.getArgument(opq,1)).equals(pEngine.getArgument(req,2))))
                                    return false;
                            if(Debug.on)
                                Debug.println(ModuleName,Debug.EXTRAINFO,"Received certification '" + opq + "'");
                            String vname = pEngine.getArgument(req,1);
                            if(pEngine.containsVariables(vname))
                            {
                                Hashtable qres[] = (Hashtable[])recvOpt;
                                // Assume that only one variable binding exists or is useful.
                                String unist = pEngine.unify(req,qres[0],null);
                                vname = pEngine.getArgument(unist,1);
                            }
                            recordCredentials(vname,sv);
                            VoucherManager.storeVoucher(removeApostrophes(vname),sv,true);
                            return true;
                        }
                    }
                    if(art == 3)
                    {
                        String verID = removeApostrophes(pEngine.getArgument(req,3));
                        String lver = new String(sv.getVoucherID());
                        String lvee = new String(sv.getVoucheeID());
                        boolean ret = false;
                        if(lvee.equals(negID))              // <name> <group-name> <voucher-name>
                            ret = VoucherManager.validVoucher(sv,negID,verID);
                        else if(lver.equals(negID))         // <name> <group-name> <vouchee-name>
                            ret = VoucherManager.validVoucher(sv,verID,negID);
                        String opq = new String(sv.getSubField(VoucherOptions.CERTIFICATE));
                        if((pEngine.getPredName(opq)).equals("socialSphere"))
                            if(!((pEngine.getArgument(opq,1)).equals(pEngine.getArgument(req,2))))
                                return false;
                        if(ret)
                        {
                            String vname = pEngine.getArgument(req,1);
                            if(pEngine.containsVariables(vname))
                            {
                                Hashtable qres[] = (Hashtable[])recvOpt;
                                // Assume that only one variable binding exists or is useful.
                                String unist = pEngine.unify(req,qres[0],null);
                                vname = pEngine.getArgument(unist,1);
                            }
                            recordCredentials(vname,sv);
                            /*String socSphName = pEngine.queryResult("","socialSphere(S)").result[0].get("S").toString();
                            pEngine.addStatement("socialVoucher('" + vname + "','" + socSphName + "')");*/
                        }
                        else
                        {
                            long dur = 0;
                            try{
                                dur = Long.parseLong(verID);
                            } catch(NumberFormatException nfe) {return false;}
                            // <name> <group> <duration>
                            qr = pEngine.queryResult("","localSphereID(P)");
                            String locID = removeApostrophes(qr.result[0].get("P").toString());
                            byte[] svbytes = new byte[((byte[])pel).length];
                            for(int j=0;j<((byte[])pel).length;j++)
                                svbytes[j] = ((byte[])pel)[j];
                            SocialVoucher sv1 = new SocialVoucher(svbytes,true);
                            ret = VoucherManager.validVoucher(sv1,locID,negID);
                            long vdur = sv1.getEndDateAndTimeAsLong() - sv1.getStartDateAndTimeAsLong();
                            if(vdur < dur)
                                return false;
                            if(ret)
                            {
                                opq = new String(sv1.getSubField(VoucherOptions.CERTIFICATE));
                                if((pEngine.getPredName(opq)).equals("socialSphere"))
                                    if(!((pEngine.getArgument(opq,1)).equals(pEngine.getArgument(req,2))))
                                        return false;
                                if(Debug.on)
                                    Debug.println(ModuleName,Debug.EXTRAINFO,"Received certification '" + opq + "'");
                                String vname = pEngine.getArgument(req,1);
                                if(pEngine.containsVariables(vname))
                                {
                                    Hashtable qres[] = (Hashtable[])recvOpt;
                                    // Assume that only one variable binding exists or is useful.
                                    String unist = pEngine.unify(req,qres[0],null);
                                    vname = pEngine.getArgument(unist,1);
                                }
                                recordCredentials(vname,sv);
                                VoucherManager.storeVoucher(removeApostrophes(vname),sv,true);
                                return true;
                            }
                        }
                        return ret;
                    }
                    else if(art == 4)
                    {
                        String third = pEngine.getArgument(req,4);
                        boolean ret = false;
                        long dur = 0;
                        try{
                            dur = Long.parseLong(third);
                        } catch(NumberFormatException nfe)
                        {   // <name> <group-name> <voucher-name> <vouchee-name>
                            String opq = new String(sv.getSubField(VoucherOptions.CERTIFICATE));
                            if((pEngine.getPredName(opq)).equals("socialSphere"))
                                if(!((pEngine.getArgument(opq,1)).equals(pEngine.getArgument(req,2))))
                                    return false;
                            ret = VoucherManager.validVoucher(sv,removeApostrophes(third),
                                    removeApostrophes(pEngine.getArgument(req,3)));
                            if(ret)
                            {
                                String vname = pEngine.getArgument(req,1);
                                if(pEngine.containsVariables(vname))
                                {
                                    Hashtable qres[] = (Hashtable[])recvOpt;
                                    // Assume that only one variable binding exists or is useful.
                                    String unist = pEngine.unify(req,qres[0],null);
                                    vname = pEngine.getArgument(unist,1);
                                }
                                recordCredentials(vname,sv);
                            }
                            return ret;
                        }
                        String verID = removeApostrophes(pEngine.getArgument(req,3));
                        String lver = new String(sv.getVoucherID());
                        String lvee = new String(sv.getVoucheeID());
                        if(lvee.equals(negID))              // <name> <group-name> <voucher-name> <duration>
                            ret = VoucherManager.validVoucher(sv,negID,verID);
                        else if(lver.equals(negID))         // <name> <group-name> <vouchee-name> <duration>
                            ret = VoucherManager.validVoucher(sv,verID,negID);
                        long vdur = sv.getEndDateAndTimeAsLong() - sv.getStartDateAndTimeAsLong();
                        if(vdur < dur)
                            return false;
                        if(ret)
                        {
                            String vname = pEngine.getArgument(req,1);
                            if(pEngine.containsVariables(vname))
                            {
                                Hashtable qres[] = (Hashtable[])recvOpt;
                                // Assume that only one variable binding exists or is useful.
                                String unist = pEngine.unify(req,qres[0],null);
                                vname = pEngine.getArgument(unist,1);
                            }
                            recordCredentials(vname,sv);
                        }
                        return ret;
                    }
                    else if(art == 5)
                    {   // <name> <group-name> <voucher-name> <vouchee-name> <duration>
                        String verID = removeApostrophes(pEngine.getArgument(req,3));
                        String veeID = removeApostrophes(pEngine.getArgument(req,4));
                        boolean ret = VoucherManager.validVoucher(sv,veeID,verID);
                        long vdur = sv.getEndDateAndTimeAsLong() - sv.getStartDateAndTimeAsLong();
                        long dur = Long.parseLong(pEngine.getArgument(req,5));
                        if(vdur < dur)
                            return false;
                        String opq = new String(sv.getSubField(VoucherOptions.CERTIFICATE));
                        if((pEngine.getPredName(opq)).equals("socialSphere"))
                            if(!((pEngine.getArgument(opq,1)).equals(pEngine.getArgument(req,2))))
                                return false;
                        if(ret)
                        {
                            String vname = pEngine.getArgument(req,1);
                            if(pEngine.containsVariables(vname))
                            {
                                Hashtable qres[] = (Hashtable[])recvOpt;
                                // Assume that only one variable binding exists or is useful.
                                String unist = pEngine.unify(req,qres[0],null);
                                vname = pEngine.getArgument(unist,1);
                            }
                            recordCredentials(vname,sv);
                        }
                        return ret;
                    }
                }
            }
        }
        else if(pred.equals("file"))
        {
            if(action(mainreq) != null)
                return true;
            String filename = pEngine.getArgument(req, 1);
            if(pEngine.containsVariables(filename))
            {
                Hashtable qres[] = (Hashtable[])recvOpt;
                // Assume that only one variable binding exists or is useful.
                String unist = pEngine.unify(req,qres[0],null);
                filename = pEngine.getArgument(unist,1);
            }
            filename = removeApostrophes(filename);
            for(int i=0;i<plist.size();i++)
            {
                Object pel = plist.elementAt(i);
                if(pel instanceof byte[])
                {
                    byte[] fbytes = (byte[]) pel;
                    try{
			        	FileOutputStream fos = new FileOutputStream(filename);
			        	DataOutputStream dos = new DataOutputStream(fos);
			        	dos.write(fbytes);
			        	dos.close();
			        	fos.close();
                    } catch(IOException ioe) {
                    	ioe.printStackTrace();
                    }
                }
            }
            pEngine.addStatement("file('" + filename + "','')");
            pEngine.addStatement("possess('" + filename + "')");
            if(Debug.on)
                Debug.println(ModuleName,Debug.MOREINFO, "Stored offered file '" + filename + "'");
        }
        else if(pred.equals("publicKey"))
        {
            String keyname = pEngine.getArgument(req, 1);
            if(pEngine.containsVariables(keyname))
            {
                Hashtable qres[] = (Hashtable[])recvOpt;
                // Assume that only one variable binding exists or is useful.
                String unist = pEngine.unify(req,qres[0],null);
                keyname = pEngine.getArgument(unist,1);
            }
            //keyname = removeApostrophes(keyname);
            String filename = pEngine.getArgument(req, 2);
            if(pEngine.containsVariables(filename))
            {
                Hashtable qres[] = (Hashtable[])recvOpt;
                // Assume that only one variable binding exists or is useful.
                String unist = pEngine.unify(req,qres[0],null);
                filename = pEngine.getArgument(unist,2);
            }
            filename = removeApostrophes(filename);
            QueryResult qr = pEngine.queryResult("","negotiator('" + negThreadName + "',P)");
            String negID = removeApostrophes(qr.result[0].get("P").toString());
            filename = negID + ":" + removeApostrophes(keyname);
            if(!(new File("keys/" + filename)).exists())
            {
                for(int i=0;i<plist.size();i++)
                {
                    Object pel = plist.elementAt(i);
                    if(pel instanceof byte[])
                        VoucherManager.savePublicKey(negID, filename, (byte[]) pel);
                }
                pEngine.addStatement("publicKey(" + keyname + ",'" + filename + "','keys/')");
                pEngine.addStatement("file('" + filename + "','keys/')");
                if(Debug.on)
                    Debug.println(ModuleName,Debug.MOREINFO, "Saved public key " + keyname);
            }
            return true;
        }
        else if(pred.equals("voucherKey"))
        {
            String vouchername = pEngine.getArgument(req, 1);
            String keyname = pEngine.getArgument(req, 2);
            if(pEngine.containsVariables(keyname))
            {
                Hashtable qres[] = (Hashtable[])recvOpt;
                // Assume that only one variable binding exists or is useful.
                String unist = pEngine.unify(req,qres[0],null);
                keyname = pEngine.getArgument(unist,2);
            }
            //keyname = removeApostrophes(keyname);
            QueryResult qr = pEngine.queryResult("","negotiator('" + negThreadName + "',P)");
            String negID = removeApostrophes(qr.result[0].get("P").toString());
            String filename = negID + ":" + removeApostrophes(keyname);
            for(int i=0;i<plist.size();i++)
            {
                Object pel = plist.elementAt(i);
                if(pel instanceof byte[])
                    VoucherManager.savePublicKey(negID, filename, (byte[]) pel);
            }
            String antecedent = "voucherKey(" + vouchername + "," + keyname + ")";
            String consequent = "voucher(" + vouchername + ",A,'" + negID + "')";
            pEngine.addStatement(antecedent + " :- " + consequent);
            pEngine.addTemporaryPredicate("'"+negID+"'",antecedent,consequent);
            pEngine.addTemporaryPredicate("'"+negID+"'","verifiable('" + negID + "'," + vouchername + ")",consequent);
            pEngine.addTemporaryPredicate("'"+negID+"'","verifiable(" + vouchername + ")",consequent);
            if(!refReqRecv.equals(""))
                pEngine.addTemporaryPredicate("'"+negID+"'",refReqRecv,consequent);
            pEngine.addStatement("publicKey(" + keyname + ",'" + filename + "','keys/')");
            pEngine.addStatement("file('" + filename + "','keys/')");
            if(Debug.on)
                Debug.println(ModuleName,Debug.MOREINFO, "Saved public key " + keyname);
            return true;
        }
        else if(pred.equals("printerCommand"))
        {
            proofFirstPassFailed = false;
            String printername = removeApostrophes(pEngine.getArgument(req, 1));
            String printfilename = removeApostrophes(pEngine.getArgument(req, 2));
            checkProof(refReqRecv,mainreq,"file('" + printfilename + "','.')",plist,recvOpt);
            File f = new File(printfilename);
            f.setExecutable(true,true);
            String fullPath = f.getAbsolutePath();
            pEngine.addStatement("printerCommand('" + printername + "','" + fullPath + "')");
            if(Debug.on)
                Debug.println(ModuleName,Debug.MOREINFO, "Registered print command " + printfilename);
            return true;
        }
        else if(pred.equals("location"))
            return true;
        else if((stmt = action(mainreq)) != null)
        {
            //Compound c = (Compound) Util.textToTerm("action(" + stmt + ")");
            Compound c = (Compound) pEngine.convertStringToTerm("action(" + stmt + ")");
            if(c.arity() > 0)
            {
                String mode = c.arg(1).toString();
                if(mode.equals("order"))
                    return true;
            }
            return true;
        }
        else if((stmt = possession(mainreq)) != null)
        {
            String rec = req;
            if(pEngine.containsVariables(rec) && recvOpt != null)
            {
                Hashtable qres[] = (Hashtable[])recvOpt;
                // Assume that only one variable binding exists or is useful.
                if(qres.length > 0)
                    rec = pEngine.unify(req,qres[0],null);
            }
            pEngine.addStatement(rec);
            return true;
        }
        else
        {
            proofFirstPassFailed = false;
            String arg = pEngine.getArgument(req, 1);
            String unist = req;
            if(pEngine.containsVariables(arg) && recvOpt != null)
            {
                Hashtable qres[] = (Hashtable[])recvOpt;
                // Assume that only one variable binding exists or is useful.
                if(qres.length > 0)
                    unist = pEngine.unify(req,qres[0],null);
            }
            else
                // No need for any proof, so vacuously true
                return true;
            QueryResult test = pEngine.queryResult("",unist);
            if(test.count < 0)
                return false;
            else
                return true;
        }
        
        /* We can also deal with predicates that contain multiple arguments.
         * We must then scan the list for the presence of multiple objects and check the proof through a Helper method.
         */
        
        return false;
    }

    private Object getSupportObject(String desc)
    {
        String negTest = SpherePrefs.getProperty("NegotiationTesting");
        if(negTest != null && negTest.equals("on"))
            return desc;
        String pred = pEngine.getPredName(desc);
        if(pred.equals("text") || pred.equals("file"))
        {
            String filename = pEngine.getArgument(desc, 1);
            //String path = pEngine.getArgument(desc, 2);
            String path = "";
            try{
                path = pEngine.getArgument(desc, 2);
            } catch(ArrayIndexOutOfBoundsException abe) {path = "";}
            if(pEngine.containsVariables(filename) || pEngine.containsVariables(path))
                return desc;
            filename = removeApostrophes(filename);
            path = removeApostrophes(path);
            String param = "";
            if(path == null || path.equals(""))
                param = filename;
            else
                param = path + "/" + filename;
            if(path.startsWith("http:") || path.startsWith("ftp:"))
                return desc;
            else
            {
                try{
                    FileInputStream fis = new FileInputStream(param);
                    DataInputStream dis = new DataInputStream(fis);
                    byte[] fbytes = new byte[dis.available()];
                    dis.readFully(fbytes);
                    dis.close();
                    fis.close();
                    Vector v = new Vector(2,0);
                    v.addElement(desc);
                    v.addElement(fbytes);
                    return v;
                } catch(FileNotFoundException fnfe) {
                    if(Debug.on)
                        Debug.println(ModuleName, Debug.MOREINFO, "Cannot attach missing file '" + param + "' to the negotiation message");
                    return null;
                } catch(IOException ioe) {
                    ioe.printStackTrace();
                    return null;
                }
            }
        }
        else if(pred.equals("mediaFile"))
        {
            String filename = removeApostrophes(pEngine.getArgument(desc, 1));
            QueryResult pq = pEngine.queryResult("","file('" + filename + "',D)");
            if(pq.count > 0)
            {
                String path = removeApostrophes(pq.result[0].get("D").toString());
                return getSupportObject("file('" + filename + "','" + path + "')");
            }
            else
                return null;
        }
        return desc;
    }
    
    private String checkSupportObject(String desc, Object obj)
    {
        String negTest = SpherePrefs.getProperty("NegotiationTesting");
        if(negTest != null && negTest.equals("on"))
            return "true";
        String pred = pEngine.getPredName(desc);
        if(pred.equals("text") || pred.equals("file"))
        {
            if(obj instanceof byte[])
            {
                String filename = removeApostrophes(pEngine.getArgument(desc,1));
                QueryResult qr = pEngine.queryResult("", "file('" + filename + "',D)");
                if(qr.count > 0)
                    return new String("file('" + filename + "'," + qr.result[0].get("D") + ")");
                try{
                FileOutputStream fos = new FileOutputStream(filename);
                DataOutputStream dos = new DataOutputStream(fos);
                dos.write((byte[]) obj);
                dos.close();
                fos.close();
                File f = new File(filename);
                f.setExecutable(true,true);
                } catch(FileNotFoundException fnfe) {
                    fnfe.printStackTrace();
                } catch(IOException ioe) {
                    ioe.printStackTrace();
                }
                pEngine.addStatement("file('" + filename + "','.')");
                return new String("file('" + filename + "','.')");
            }
            return null;
                
        }
        else if(pred.equals("mediaFile"))
        {
            String pstr = "file('" + removeApostrophes(pEngine.getArgument(desc,1)) + "','')";
            if(checkSupportObject(pstr,obj) != null)
            {
                pEngine.addStatement("mediaFile('" + removeApostrophes(pEngine.getArgument(desc,1)) + "')");
                return new String("mediaFile('" + removeApostrophes(pEngine.getArgument(desc,1)) + "')");
            }
            else
                return null;
        }
        return null;
    }
    
    /* This method prunes out those alternatives that contain a REQUEST/POLICY that
     * has already been denied, so that the same REQUEST/POLICY may not be repeated
     * at a later stage.
     */
    private void updateAlternativesUponFalseOffer(String reqm)
    {
        StringTokenizer reqst = new StringTokenizer(reqm,Constants.DELIM);
        String request = reqst.nextToken();
        String pol = "";
        if((pol = policy(request)) != null)
        {
            while(reqst.hasMoreTokens())
                pol = pol + Constants.DELIM + reqst.nextToken();
            Enumeration ps = alternativePolicies.keys();
            Hashtable newAP = new Hashtable();
            while(ps.hasMoreElements())
            {
                Object key = ps.nextElement();
                Vector pv = (Vector) alternativePolicies.get(key);
                int psize = pv.size();
                Vector newpv = new Vector(0,1);
                for(int i=0;i<psize;i++)
                {
                    boolean flag = false;
                    Vector reqv = (Vector) pv.elementAt(i);
                    for(int j=0;j<reqv.size();j++)
                    {
                        String rstr = reqv.elementAt(j).toString();
                        String s1 = pEngine.convertToCNF(rstr);
                        String s2 = pEngine.convertToCNF(pol);
                        if(pEngine.identicalTerms(s1,s2,null) != null)
                        {
                            flag = true;
                            break;
                        }
                    }
                    if(!flag)
                        newpv.addElement(reqv);
                }
                if(newpv.size() > 0)
                    newAP.put(key,pv);
                else
                    alternativeRequests.remove(key);
            }
            alternativePolicies = newAP;
        }
        else
        {
            Enumeration rs = alternativeRequests.keys();
            Hashtable newAR = new Hashtable();
            while(rs.hasMoreElements())
            {
                Object key = rs.nextElement();
                Vector rv = (Vector) alternativeRequests.get(key);
                int rsize = rv.size();
                Vector newrv = new Vector(0,1);
                for(int i=0;i<rsize;i++)
                {
                    boolean flag = false;
                    Vector reqv = (Vector) rv.elementAt(i);
                    for(int j=0;j<reqv.size();j++)
                    {
                        String rstr = reqv.elementAt(j).toString();
                        String s1 = pEngine.convertToCNF(rstr);
                        String s2 = pEngine.convertToCNF(reqm);
                        if(pEngine.identicalTerms(s1,s2,null) != null)
                        {
                            flag = true;
                            break;
                        }
                    }
                    if(!flag)
                        newrv.addElement(reqv);
                }
                if(newrv.size() > 0)
                    newAR.put(key,newrv);
                else
                    alternativePolicies.remove(key);
            }
            alternativeRequests = newAR;
        }
    }
    
    private Vector nextAlternativeRequests(int ref)
    {
        Object alt = alternativeRequests.get(Integer.toString(ref));
        if(alt == null)
            return null;
        Vector valt = (Vector)alt;
        Vector ret = null;
        if(valt.size() > 0)
        {
            ret = (Vector)(valt.remove(0));
            if(ret.size() == 0)
                ret = null;
            else
            {
                //Testing purposes
                String negTest = SpherePrefs.getProperty("NegotiationTesting");
                if(negTest != null && negTest.equals("on"))
                {
                    numAltsExmd++;
                    if(numAltsMap.containsKey(ref))
                    {
                        int num = numAltsMap.get(ref);
                        numAltsMap.put(ref,num+1);
                    }
                }
            }
            alternativeRequests.put(Integer.toString(ref),valt);
            Vector pols = (Vector) alternativePolicies.get(Integer.toString(ref));
            assert(pols != null && pols.size() > 0);    // Sets of policies (alternatives)
            // Size cannot be zero because there must be a policy set corresponding to the
            // alternative request set I have extracted ('ret'), even though it may be the empty set.
            policyRequest.put(Integer.toString(ref),pols.remove(0));
            alternativePolicies.put(Integer.toString(ref),pols);
        }
        if(valt.size() == 0)
        {
            alternativeRequests.remove(Integer.toString(ref));
            alternativePolicies.remove(Integer.toString(ref));
        }
        return ret;
    }

    /* Figure out whether or not we can satisfy, or abide by, each policy rule received.
     * If we can, we send back an accept, else we figure out what we need from the other,
     * either as a request or as the satisfaction of some policy.
     */
    public NegotiationMessage processPolicy(NegotiationMessage pol)
	{
        NegotiationMessage reply = createMessage(NegotiationMessageType.OFFER);

        QueryResult res;
        int[] ids = pol.entryIDs();
        String polent[] = pol.entries();
        Hashtable ht = new Hashtable();
        ht.put(Constants.SPHEREVAR, reply.getDst());
        for(int i=0;i<pol.numberOfEntries();i++)
        {
            String pols = polent[i];
            int polr = ids[i];
            String pqueued = "policy(" + pols + ")";
            Vector polex = pol.extras(ids[i]);
            for(int j=0;j<polex.size();j++)
            {
                Object re = polex.elementAt(j);
                if(re instanceof String)
                    pqueued = pqueued + Constants.DELIM + re.toString();
                else if(re instanceof Vector)
                    pqueued = pqueued + Constants.DELIM + ((Vector) re).elementAt(0);
            }
            queueRequest(pqueued,polr,pol.getEntryRef(polr),RECV);
            setReqStatus(polr,"",RECV);
            String pquery = generateLocalQuery(pol,i);
            res = pEngine.queryResult("",pquery);
            //System.out.println("Controller: Process policy query = " + pquery + " ; " + res.count);
            if(res.count == -1)
            {
                // Differentiate between policy rule that dictates choices, and those that dictate obligations on my part.
                String reqStr = makeQuery(polent[i]);
                Vector st = new Vector(0,1);
                
                /* First check if we know enough about this request and can satisfy it before trying to satisfy it.
                 * Use extras from the received message to make this judgement.
                 */
                Vector rex = pol.extras(ids[i]);
                String support = "";
                for(int j=0;j<rex.size();j++)
                {
                    Object re = rex.elementAt(j);
                    if(re instanceof String)
                    {
                        if(support.equals(""))
                            support = re.toString();
                        else
                            support = support + "," + re.toString();
                    }
                    if(re instanceof Vector)
                    {
                        String desc = ((Vector) re).elementAt(0).toString();
                        Object obj = ((Vector) re).elementAt(1);
                        if((desc = checkSupportObject(desc,obj)) == null)
                        {
                            setReqStatus(ids[i],"false",RECV);
                            appendMessage(ids[i],"It cannot satisfy " + desc,RECV);
                            continue;
                        }
                        else
                        {
                            if(support.equals(""))
                                support = desc;
                            else
                                support = support + "," + desc;
                        }
                    }
                }
                QueryResult supq = pEngine.queryResult("",support);
                if(supq.count < 0)
                {
                    setReqStatus(ids[i],"false",RECV);
                    appendMessage(ids[i],"It cannot satisfy " + support,RECV);
                    continue;
                }
                
                if(!privacyReq())
                {   // Send policy
                    reply.setType(NegotiationMessageType.POLICY);
                    st = pEngine.computePolicies(localPolicy, reqStr);
                    // Convert 'st' to something ready to put in message and send
                }
                else
                {   // Send counter request
                    reply.setType(NegotiationMessageType.REQUEST);
                    String pre = "";
                    if((pre = possession(polent[i])) != null)
                    {
                        String poss = "possess("+pre+")";
                        if(!support.equals(""))
                            poss = poss + "," + support;
                        QueryResult preq = pEngine.queryResult("",poss);
                        if(preq.count < 0)
                        {
                            setReqStatus(ids[i],"false",RECV);
                            //appendMessage(ids[i],"It cannot satisfy " + getStoredRequest(ids[i],RECV),RECV);
                        }
                        //else if(preq.count == 0)
                        else
                            st = generateRequests(reqStr, ht, supq, reply.getDst(), ids[i]);
                            //st = pEngine.unsatisfiedPolicies(localPolicy, reqStr, ht);
                    }
                    else if(action(polent[i]) != null)
                    {
                        int occ = reqStr.indexOf(",action");
                        String obey = reqStr.substring(0, occ);
                        String sobey = pEngine.unify(obey, ht, null);
                        QueryResult oreq = pEngine.queryResult("", sobey);
                        if(oreq.count < 0)
                            st = generateRequests(obey, ht, supq, reply.getDst(), ids[i]);
                        else
                        {
                            String act = reqStr.substring(occ+1);
                            st = generateRequests(act, ht, supq, reply.getDst(), ids[i]);
                        }
                    }
                    else if(queryPred(polent[i]))
                    {
                        QueryResult qrp = pEngine.queryResult("",polent[i]);
                        if(qrp.count < 0)
                            setReqStatus(ids[i],"false",RECV);
                        else
                        {
                            int occ = reqStr.indexOf(",accessInfo");
                            String accInfo = reqStr.substring(occ+1);
                            st = generateRequests(accInfo, ht, supq, reply.getDst(), ids[i]);
                        }
                    }
                    else
                        st = generateRequests(reqStr, ht, supq, reply.getDst(), ids[i]);
                }
                if(st.size() == 0)
                {
                    Vector polrs = (Vector) policyRequest.get(Integer.toString(ids[i]));
                    if(polrs == null || polrs.size() == 0)
                    {
                        policyRequest.remove(Integer.toString(ids[i]));
                        /* OLD IDEA: Plug in our compromise model here.
                         * This is where potential heuristics come into play.
                         * Check to see if this particular policy can be compromised on,
                         * and if so, what is the extent of the compromise.
                         * 
                         * NEW IDEA: Mark unsatisfiable policies as "false" here.
                         * We will check for heuristics or compromises in clearOffersToMessage(...)
                         */
                        st = checkForCompromise(reqStr, ht, supq, reply.getDst(), ids[i]);
                        if(st.size() == 0)
                        {
                            setReqStatus(polr,"false",RECV);
                            String s = getStoredRequest(polr,RECV);
                            String s1 = null;
                            if((s1 = policy(s)) != null)
                                s = s1;
                            appendMessage(polr,"It cannot satisfy " + s,RECV);
                        }
                        else
                        {
                            assert(st.size() == 1);
                            String counterOffer = st.elementAt(0).toString();
                            setReqStatus(polr,counterOffer,RECV);
                        }
                    }
                    continue;
                }
                for(int j=0;j<st.size();j++)
                {
                    // Extract support string and put it as extra; change rmade to be the first token
                    String rmade = (st.elementAt(j)).toString();
                    StringTokenizer rst = new StringTokenizer(rmade,Constants.DELIM);
                    String reqmade = rst.nextToken();
                    int rnum = uniqueReqID(reqmade);
                    reply.addEntry(reqmade, rnum);
                    reply.addEntryRef(ids[i],rnum);
                    if(queryPred(reqmade))
                        reply.setOption("q", rnum);
                    else
                        reply.setOption("r", rnum);
                    while(rst.hasMoreTokens())
                    {
                        Object osup = getSupportObject(rst.nextToken());
                        if(osup != null)
                            reply.attachExtra(rnum, osup);
                        // Try alternatives here in the 'else' part
                        //reply.attachExtra(rnum, rst.nextToken());
                    }
                    // Since we are sending this request, we don't need to store object associations
                    queueRequest(rmade,rnum,ids[i],MADE);
                    setReqStatus(rnum,"",MADE);
                }
            }
            else
            {
                // At least one policy is satisfiable. Therefore, we can queue this up.
                setReqStatus(polr,"true",RECV);
            }
        }
        
        if(reply.numberOfEntries() == 0)
        {
            if(!policyRequest.isEmpty())
            {
                reply.setType(NegotiationMessageType.POLICY);
                Enumeration keys = policyRequest.keys();
                while(keys.hasMoreElements())
                {
                    Object key = keys.nextElement();
                    int keyval = Integer.parseInt(key.toString());
                    Vector polrs = (Vector) policyRequest.remove(key);
                    for(int j=0;j<polrs.size();j++)
                    {
                        // Extract support string and put it as extra; change rmade to be the first token
                        String pmade = (polrs.elementAt(j)).toString();
                        StringTokenizer prst = new StringTokenizer(pmade,Constants.DELIM);
                        String polrmade = prst.nextToken();
                        int pnum = uniqueReqID(polrmade);
                        reply.addEntry(polrmade, pnum);
                        reply.addEntryRef(keyval,pnum);
                        reply.setOption("p", pnum);
                        String prqueued = "policy(" + polrmade + ")";
                        while(prst.hasMoreTokens())
                        {
                            String pnt = prst.nextToken();
                            prqueued = prqueued + Constants.DELIM + pnt;
                            Object osup = getSupportObject(pnt);
                            if(osup != null)
                                reply.attachExtra(pnum, osup);
                            // Try alternatives here in the 'else' part
                            //reply.attachExtra(rnum, rst.nextToken());
                        }
                        // Since we are sending this request, we don't need to store object associations
                        queueRequest(prqueued,pnum,keyval,MADE);
                        setReqStatus(pnum,"",MADE);
                    }
                }
            }
            else
            {
                reply.setType(NegotiationMessageType.OFFER);
                reply = clearOffersToMessage(reply);
            }
        }
        
		return reply;
	}

    public boolean isRelation(String dst)   // parameter String already has quotation marks surrounding it
    {   /* Add 'relation(X) :- 
         *                  parentSphere(X) | childSphere(X) |
         *                  relation(X,Y), parentSphere(Y) |
         *                  relation(X,Y), childSphere(Y).'
         *                  to the database
         */
        if(dst == null || dst.equals(""))
        {
            dst = "''";
            if(Debug.on)
                Debug.println(ModuleName, Debug.WARNING,
                        "isRelation(String) received blank destination parameter");
        }
        QueryResult rel = pEngine.queryResult("","relation(" + dst + ")");
        if(rel.count < 0)
            return false;
        else
            return true;
    }
    
    public void updateRelationship(String dst, int relType, int status)
    {
        /* Variable 'status' =
         * 0: if we want to update or add a relationship
         * 1: if we want to remove a relationship
         */
        
        if(dst == null || dst.equals(""))
        {
            dst = "''";
            if(Debug.on)
                Debug.println(ModuleName, Debug.WARNING, "updateRelationShip(String,int,int)" +
                        "received blank destination parameter");
        }
        if(status == 0)
        {
            if(relType == MemberEvent.CHILD) {
				if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Adding child sphere: " + dst);
                pEngine.addStatement("childSphere(" + dst + ")");
            }
            if(relType == MemberEvent.PARENT) {
				if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Adding parent sphere: " + dst);
                pEngine.addStatement("parentSphere(" + dst + ")");
            }
            pEngine.removeStatement("candidateSphere(" + dst + ")");
            pEngine.removeStatement("candidateInSphere(" + dst + ")");
            pEngine.removeStatement("negotiator('" + negThreadName + "'," + dst + ")");
        }
        if(status == 1)
        {
			if(Debug.on)
                Debug.println(ModuleName, Debug.INFO, "Removing child sphere: " + dst);
            pEngine.removeStatement("childSphere(" + dst + ")");
			if(Debug.on)
                Debug.println(ModuleName, Debug.INFO, "Removing parent sphere: " + dst);
            pEngine.removeStatement("parentSphere(" + dst + ")");
			if(Debug.on)
                Debug.println(ModuleName, Debug.INFO, "Removing negotiator: " + dst +
                        "with thread ID: " + negThreadName);
            pEngine.removeStatement("negotiator('" + negThreadName + "'," + dst + ")");
            invalidateNegotiationResult(dst);
        }
    }

    public void updateLocation(String[] loc)
    {
        pEngine.replaceStatement("location('" + loc[0] + "')");
        pEngine.replaceStatement("networkEssid('" + loc[1] + "')");
    }

    void assertCandidacyIn(String dest)
    {
        pEngine.addStatement("candidateInSphere(" + dest + ")");
    }
    
    boolean applyHeuristic(int reqRecv, int reqMade, String altOffer)
    {
        String rRecv = getStoredRequest(reqRecv,RECV);
        String rMade = getStoredRequest(reqMade,MADE);
        if(altOffer == null)
        {
            // Check if we can compromise and satisfy a request that might violate policy
        }
        else
        {
            // Check if accepting an offer different from the one expected is ok even if it
            // results in a policy violation
            StringTokenizer st = new StringTokenizer(altOffer,Constants.DELIM);
            String ast = "";
            while(st.hasMoreTokens())
            {
                String offst = st.nextToken();
                if(ast.equals(""))
                    ast = "(" + offst + ")";
                else
                    ast = ast + ",(" + offst + ")";
            }
            String qst = "";
            st = new StringTokenizer(rMade,Constants.DELIM);
            while(st.hasMoreTokens())
            {
                String offst = st.nextToken();
                if(qst.equals(""))
                    qst = "(" + policy(offst) + ")";
                else
                    qst = qst + ",(" + offst + ")";
            }
            String query = "acceptable((" + qst + "),(" + ast + "))";
            QueryResult qr = pEngine.queryResult("",query);
            if(qr.count >= 0)
                return true;
        }
        return false;
    }
    
    void invalidateNegotiationResult(String sid)
    {
        /* Which predicates must be invalidated?
         * We can focus only on the 'member' predicate without loss of generalization.
         * These are the predicates that were asserted in order to make 'member(sid)' return true.
         * Also the temporary predicates that were added to make these asserted predicates valid.
         */
        String key = "member_1";
        Object opreds = pEngine.temporaryPredicates.get(key);
        if(opreds != null)
        {
            Vector tpreds = (Vector) opreds;
            int count = 0;
            while(true)
            {
                if(count >= tpreds.size())
                    break;
                Vector tpair = (Vector) tpreds.elementAt(count);
                String tsid = tpair.elementAt(0).toString();
                if(tsid.equals(sid))
                    tpreds.remove(count);
                else
                    count++;
            }
        }
        pEngine.removeTemporaryAssertions(sid);
    }
    
    Vector needToRenegotiate(String sid)
    {
        QueryResult res = pEngine.queryResult(localPolicy,"localSphereID(S)");
        String loc = "";
        if(res.count == 1)
            loc = (res.result[0].get("S")).toString();
        res = pEngine.queryResult("","negotiator('" + negThreadName + "',P)");
        
        Object ogoffers = grantedOffers.get(sid);
        if(ogoffers == null)
            return new Vector(0,1);
        QueryResult qr = pEngine.queryResult("","childSphere(X)");
        if(qr.count <= 1)
            return new Vector(0,1);
        Vector retval = new Vector(0,1);
        Vector latestGrantedOffers = (Vector) ogoffers;
        Enumeration e = grantedOffers.keys();
        Vector offersToRemove = new Vector(0,1);
        while(e.hasMoreElements())
        {
            String eid = e.nextElement().toString();
            if(!eid.equals(sid))
            {
                Object oo = grantedOffers.get(eid);
                if(oo == null)
                    continue;
                NegotiationMessage stub =
                    new NegotiationMessage(eid, loc, NegotiationMessageType.REQUEST);
                stub.sidType = Constants.SPHERE;
                stub.didType = Constants.SPHERE;
                NegotiationMessage stubp =
                    new NegotiationMessage(eid, loc, NegotiationMessageType.REQUEST);
                stubp.sidType = Constants.SPHERE;
                stubp.didType = Constants.SPHERE;
                Vector oldGrantedOffers = (Vector) oo;
                int size = oldGrantedOffers.size();
                Vector list = new Vector(0,1);
                for(int i=0;i<size;i++)
                {
                    String ooffer = oldGrantedOffers.elementAt(i).toString();
                    if(latestGrantedOffers.contains(ooffer))
                    {
                        QueryResult ofqr;
                        int index = 0;
                        StringTokenizer rst = new StringTokenizer(ooffer,Constants.DELIM);
                        String reqrecv = rst.nextToken();
                        String polrecv = null;
                        String query = "";
                        if((polrecv = policy(reqrecv)) != null)
                        {
                            stubp.flush();
                            stubp.addEntry(polrecv,index);
                            while(rst.hasMoreTokens())
                                stubp.attachExtra(index, rst.nextToken());
                            query = generateLocalQuery(stubp,0);
                        }
                        else
                        {
                            stub.flush();
                            stub.addEntry(reqrecv,index);
                            if(queryPred(reqrecv))
                                stub.setOption("q", index);
                            else
                                stub.setOption("r",index);
                            while(rst.hasMoreTokens())
                                stub.attachExtra(index, rst.nextToken());
                            query = generateLocalQuery(stub,0);
                        }
                        ofqr = pEngine.queryResult("",query);
                        if(ofqr.count < 0)
                        {
                            list.addElement(ooffer);
                            // REMOVE this from grantedOffers because it is going to be renegotiated
                            //latestGrantedOffers.remove(ooffer);
                            if(!offersToRemove.contains(ooffer))
                                offersToRemove.add(ooffer);
                        }
                    }
                }
                if(!list.isEmpty())
                {
                    list.insertElementAt(eid,0);
                    retval.addElement(list);
                }
            }
        }
        latestGrantedOffers.removeAll(offersToRemove);
        if(retval.isEmpty())
            return new Vector(0,1);
        grantedOffers.put(sid,latestGrantedOffers);
        return retval;
    }

    public NegotiationMessage fillRenegRequest(NegotiationMessage nmesg, Vector v)
    {
        int vs = v.size();
        //nmesg.entry = new String[vs];
        for(int j=0;j<vs;j++)
        {
            String elem = v.elementAt(j).toString();
            // We generate unique IDs with a certain probability below.
            // Ideally, we should have a mechanism whereby this can be filled with a blank and left
            // to the recipient to fill out
            int id = uniqueRenegReqID(elem);
            StringTokenizer rst = new StringTokenizer(elem, Constants.DELIM);
            String rname = rst.nextToken();
            nmesg.addEntry(rname,id);
            nmesg.addEntryRef(-1,id);
            while(rst.hasMoreTokens())
            {
                Object osup = getSupportObject(rst.nextToken());
                if(osup != null)
                    nmesg.attachExtra(id, osup);
                // Try alternatives here in the 'else' part
                //init.attachExtra(id,(rst.elementAt(j)).toString());
            }
            nmesg.setOption("r", id);
        }
        return nmesg;
    }

    public boolean negotiationForMembership(String req)
    {
        if(req== null || req.equals(""))
            return negForMember;
        if(req.trim().startsWith("member"))
        {
            negForMember = true;
            return true;
        }
        else
        {
            negForMember = false;
            return false;
        }
    }

    public boolean isSphere(String s)
    {
        Term t = Util.textToTerm(s);
        if(!t.isAtom())
            return false;
        QueryResult qr = pEngine.queryResult("","sphere(" + s + ")");
        if(qr.count < 0)
            return false;
        else
            return true;
    }
}
