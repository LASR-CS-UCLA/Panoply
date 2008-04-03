package panoply.policy;

import java.io.*;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.*;


import jpl.*;

import panoply.security.*;

class thr extends Thread
{
    public thr()
    {
        super();
        start();
    }
    
    public void run()
    {
        /*try{
        String type = KeyStore.getDefaultType();
        System.out.println("TYPE: " + type);
        KeyStore ks = KeyStore.getInstance(type);
        char password[] = {'p','a','n','o','p','l','y'};
        FileInputStream fis = new FileInputStream("../../../PanoplyKeyStore");
        ks.load(null,password);
        fis.close();
        CertCreator cc = new CertCreator(ks, "clientsphere", password);
        Enumeration e = ks.aliases();
        while(e.hasMoreElements())
        {
            X509Certificate cert = (X509Certificate) (ks.getCertificateChain((e.nextElement()).toString()))[0];
            System.out.println("Certificate alias: " + cert);
            System.out.println("After : Before :: "+ cert.getNotAfter() + " : " + cert.getNotBefore());
        }
        }catch(Exception e) {e.printStackTrace();}*/
        Query q = new Query("consult('database/PolicyTest.pl')");
        System.out.println("Consultation resulted in: " + q.hasSolution());
    }
}

class PolicyTest
{
	public static void main(String args[])
    throws Exception
	{
        Hashtable[] vars = (new Query("term_variables(voucher(A,B,tom,mom(S)),List)")).allSolutions();
        for(int i=0;i<vars.length;i++)
            System.out.println(vars[i]);
		PolicyEngine peng = new PolicyEngine("sph");
		JPL.setDTMMode(false);
        
		// Test QueryResult unions
		Hashtable[] h1 = new Hashtable[3];
		h1[0] = new Hashtable();
		h1[0].put("A", "a");
        h1[0].put("B", "b");
        h1[0].put("C", "c");
        h1[1] = new Hashtable();
        h1[1].put("A", "a");
        h1[1].put("B", "d");
        h1[1].put("C", "e");
        h1[2] = new Hashtable();
        h1[2].put("A", "a");
        h1[2].put("B", "x");
        h1[2].put("C", "y");
        Hashtable[] h2 = new Hashtable[3];
        h2[0] = new Hashtable();
        h2[0].put("A", "a");
        h2[0].put("D", "b");
        h2[0].put("E", "c");
        h2[1] = new Hashtable();
        h2[1].put("A", "a");
        h2[1].put("D", "d");
        h2[1].put("E", "e");
        h2[2] = new Hashtable();
        h2[2].put("A", "G");
        h2[2].put("D", "x");
        h2[2].put("E", "y");
        h1 = new Hashtable[1];
        h2 = new Hashtable[1];
        h1[0] = new Hashtable();
        //h1[0].put("A", "a");
        h2[0] = new Hashtable();
        h2[0].put("A", "b");
        QueryResult qh1 = new QueryResult(h1,1);
        QueryResult qh2 = new QueryResult(h2,1);
        QueryResult qh12 = qh1.union(qh2);
        System.out.println("UNION\n-------\n" + qh12.count + "\n" + qh12);
        System.exit(0);
		// End Test unions
		
		String comps1 = "possess(D),pom(H),tom(D),gom(S)";
		comps1 = comps1 + "," + comps1 + "," + comps1 + "," + comps1;
        String comps2 = "possess(A),pom(H),tom(A),gom(X)";
        comps2 = comps2 + "," + comps2 + "," + comps2 + "," + comps2;
        System.out.println("IDENTICAL: " + (peng.identicalTerms(comps1,comps2,null) != null));
        long start = System.currentTimeMillis();
        int iter = 10;
        for(int i=0;i<iter;i++)
            peng.identicalTerms(comps1,comps2,null);
        System.out.println("Time for " + iter + " comparisons = " + (System.currentTimeMillis() - start));
		
        System.out.println(("A").compareTo("a"));
        System.out.println(("d").compareTo("a"));
        System.out.println(("x(tom)").compareTo("x(toMm)"));
        
        //Test Hashtable matching and pruning
        Hashtable[] harr = new Hashtable[4];
        harr[0] = new Hashtable();
        harr[0].put("A","a(Y)");
        harr[0].put("B","b");
        harr[0].put("C","c");
        harr[0].put("D","d");
        harr[1] = new Hashtable();
        harr[1].put("A","S");
        harr[1].put("B","W");
        harr[1].put("C","W");
        harr[1].put("D","_5");
        harr[2] = new Hashtable();
        harr[2].put("A","a(tom)");
        harr[2].put("B","b");
        harr[2].put("C","c(X)");
        harr[2].put("D","d");
        harr[3] = new Hashtable();
        harr[3].put("A","_12");
        harr[3].put("B","_45");
        harr[3].put("C","_45");
        harr[3].put("D","_207668");
        harr = peng.sortAndPrune(harr);
        for(int i=0;i<harr.length;i++)
            System.out.println("Hash " + i + ": " + harr[i]);
        
		Hashtable uni = new Hashtable();
		uni.put("X","cat");
		uni.put("Z","Y");
		String query = "func(Y,crab(Z,tooth),print(X))";
		System.out.println("QVal: "+peng.unify(query,uni,null));
		//Query q = new Query("consult('database/server_policy.pl')");
		
		/*QueryResult q1 = peng.queryResult("database/server_policy.pl","listing(validCertificate)");
		System.out.println(q1);
		System.out.println(peng.addStatement("validCertificate(google)"));
		QueryResult q2 = peng.queryResult("","listing(validCertificate)");
		System.out.println(q2);
		Hashtable q[] = new Hashtable[5];
		Object o1 = q.getClass();
		Object o2 = (q2.result).getClass();
		System.out.println(o1);
		System.out.println(o2);
		if(o1 == o2)
		    System.out.println("Equal");*/
		
		// Testing the recursive request generating function in the PolicyEngine class (getValidOptionsRecursively)
        //String cstring = "','(bum(A),','(dum(F),gum(G)))";
        String cstring = "','(bum(A),','(dum(F),','(bum(tom),fum(Mum)),gum(G)))";
        Compound com = (Compound)(Util.textToTerm(cstring));
        System.out.println("Compound INFO: " + com.name() + " ; " + com.arity());
        peng.setKB("database/client_policy.pl");
        Vector tok = peng.getTokens(com);
        System.out.println("-----------------");
        for(int i=0;i<tok.size();i++)
            System.out.println(tok.elementAt(i));
        System.out.println("-----------------");
		Hashtable unifier = new Hashtable();
		unifier.put("S","tool");
		String head = "mem(S)";
        System.out.println(peng.replaceVar("bum(_2,_3)","S","_2"));
        String clause1 = "access(X, VAR) :- door(VAR),type(VAR, VAR1),brand(VAR, VAR2),member(X),printer(VAR0303)";
        String clause2 = "access(X, VAR) :- door(VAR),type(VAR, VAR1),brand(VAR, VAR2),member(X),printer(VAR0718)";
        Hashtable idt = peng.identicalTerms(clause1,clause2,null);
        if(idt == null)
            System.out.println("ACCESS NOT IDENTICAL");
        else
            System.out.println("ACCESS IDENTICAL");
        Compound ce1 = (Compound) Util.textToTerm("access(A, BK)");
        Compound ce2 = (Compound) Util.textToTerm("access(A,B)");
        if(peng.identicalTerms("access(A, BK)","access(A,B)",null) != null)
            System.out.println("Compounds equal");
        else
            System.out.println("Compounds not equal");
        clause1 = "pred1(A),tom(t),gom(F)";
        clause2 = "gom(C),pred1(D),tom(t)";
        idt = peng.dominatesTerm(clause1,clause2,null);
        if(idt == null)
            System.out.println("ORDER NOT IDENTICAL");
        else
            System.out.println("ORDER IDENTICAL");
        Vector requests = peng.getRequestsAndPoliciesRecursively("database/PolicyTest.pl", head, unifier, null, null, null);
        //Vector requests = peng.getValidOptionsRecursively("database/PolicyTest.pl", head, unifier, null, null, null);
		//Vector requests = peng.getValidOptionsRecursively("database/PolicyTest.pl", head, unifier, null, null, null, null, false);
        //Vector requests = peng.getRelevantPoliciesRecursively("database/PolicyTest.pl", head, unifier, null, null, null, null);
		//Vector requests = peng.getValidOptions("database/PolicyTest.pl", head, unifier);
		System.out.println("REQ: "+requests.size());
		Vector v = new Vector(0,1);
		for(int j=0;j<requests.size();j++)
		{
		    System.out.print("Option "+j+": ");
		    v = (Vector)(requests.elementAt(j));
		    for(int i=0;i<v.size();i++)
		        System.out.print((v.elementAt(i)).toString() + " ; ");
		    System.out.println("");
		}
        // Testing matching var bindings
        Vector bset = new Vector(0,1);
        Hashtable[] h = new Hashtable[2];
        h[0] = new Hashtable();
        h[0].put("A","tom");
        h[0].put("B","rom");
        h[0].put("C","chom");
        h[1] = new Hashtable();
        h[1].put("A","tom");
        h[1].put("B","tom");
        h[1].put("C","dom");
        bset.addElement(h.clone());
        h = new Hashtable[1];
        h[0] = new Hashtable();
        h[0].put("B","tom");
        h[0].put("C","dom");
        h[0].put("D","chom");
        bset.addElement(h.clone());
        h = new Hashtable[2];
        h[0] = new Hashtable();
        h[0].put("X","cat");
        h[0].put("Y","mat");
        h[1] = new Hashtable();
        h[1].put("X","fat");
        h[1].put("Y","lat");
        bset.addElement(h.clone());
        h = new Hashtable[2];
        h[0] = new Hashtable();
        h[0].put("X","cat");
        h[0].put("C","dom");
        h[1] = new Hashtable();
        h[1].put("X","fat");
        h[1].put("C","chom");
        bset.addElement(h.clone());
        Hashtable matches[] = peng.matchingVarBindings(bset);
        System.out.println("No. of solutions: " + matches.length);
        for(int ms=0;ms<matches.length;ms++)
        {
            System.out.println("Hashtable " + ms + ": " + matches[ms]);
        }
        
        System.exit(0);
        System.out.print("Testing white space removal:  ");
		System.out.println(peng.removeWhiteSpaces(" bund (S, mor )"));
        
        // Creating and verifying certificates
        //thr t = new thr();
        String type = KeyStore.getDefaultType();
        System.out.println("TYPE: " + type);
        KeyStore ks = KeyStore.getInstance(type);
        char password[] = {'p','a','n','o','p','l','y'};
        FileInputStream fis = new FileInputStream("../../../PanoplyKeyStore");
        ks.load(fis,password);
        fis.close();
        //CertCreator cc = new CertCreator(ks, "clientsphere", password);
        //CertCreator cc1 = new CertCreator(ks, "pompomsphere", password);
        {
            /*Security.addProvider(new BouncyCastleProvider());
            KeyPairGenerator kpg = null;
            try {
             kpg = KeyPairGenerator.getInstance("RSA");
            } catch (NoSuchAlgorithmException nsae) {nsae.printStackTrace();}
            SecureRandom sr = new SecureRandom();
            sr.nextInt();
            kpg.initialize(2048,sr);
            KeyPair kp = kpg.genKeyPair();
            System.out.println(kp);
            PrivateKey privKey = kp.getPrivate();
            PublicKey pubKey = kp.getPublic();
            
            Certificate[] chain = new Certificate[1];
            
            try {
            chain[0] = CertCreator.createMasterCert(pubKey, privKey);
            } catch(Exception ee) {ee.printStackTrace();}

            try {
             ks.setKeyEntry("clientsphere", privKey, password, chain);
            } catch (KeyStoreException kse) {kse.printStackTrace();
            }*/
            Enumeration e = ks.aliases();
            while(e.hasMoreElements())
            {
                String ali = (e.nextElement()).toString();
                NegotiationMessage nm = new NegotiationMessage(NegotiationMessageType.OFFER);
                System.out.println("Created message: " + nm);
                nm.attachExtra(1,(X509Certificate) (ks.getCertificateChain(ali))[0]);
                System.out.println("Updated message: " + nm);
                System.out.println("Hashtable extra: " + nm.extra);
                Vector nmv = (Vector) nm.extra.get("1");
                for(int vi=0;vi<nmv.size();vi++)
                {
                    System.out.println("Vector element : " + vi);
                    System.out.println("Cert in message: " + (Certificate)nmv.elementAt(vi));
                }
                /*System.out.println("Certificate alias: " + ali);
                X509Certificate cert = (X509Certificate) (ks.getCertificateChain(ali))[0];
                System.out.println("Certificate: " + cert);
                System.out.println("Certificate Subject Principal: " + cert.getSubjectX500Principal().toString());
                //System.out.println("Certificate Subject Principal: " + cert.getSubjectX500Principal().getName("CANONICAL"));
                System.out.println("After : Before :: "+ cert.getNotAfter() + " : " + cert.getNotBefore());*/
            }
        }
        System.out.println("Dominates: " + peng.dominatesTerm("voucher(A,func(B))","voucher(C,D)"));
        peng.addStatement("voucher(cat,rat)");
        (new Query("listing(voucher)")).oneSolution();
        peng.addStatement("voucher(bat,fat)");
        (new Query("listing(voucher)")).oneSolution();
        peng.addStatement("voucher(C,rat)");
        if(peng.present("voucher(A,B)"))
            System.out.println("PRESENT");
        else
            System.out.println("ABSENT");
        if(peng.present("voucher(A,rat)"))
            System.out.println("PRESENT");
        else
            System.out.println("ABSENT");
        if(peng.present("voucher(B,fat)"))
            System.out.println("PRESENT");
        else
            System.out.println("ABSENT");
        System.out.println("ADDED");
        (new Query("listing(voucher)")).oneSolution();
        (new Query("compile_predicates([voucher/2])")).oneSolution();
        peng.removeStatement("voucher(bat,fat)");
        System.out.println("REMOVED");
        (new Query("listing(voucher)")).oneSolution();
        
        peng.addStatement("vouch(C) :- mom(pat),dom(C)");
        peng.addStatement("vouch(C) :- dom(C)");
        peng.addStatement("vouch(C) :- frog(C),dom(G)");
        (new Query("listing(vouch)")).oneSolution();
        Compound c = (Compound) Util.textToTerm("(tom(cat),bom(bat))");
        System.out.println(c.name());
        System.out.println(peng.getPredName("(tom(cat),bom(bat))"));
        Compound c1 = (Compound) Util.textToTerm("vouch(A,A)");
        Compound c2 = (Compound) Util.textToTerm("vouch(B,B)");
        System.out.println("IDENTICAL: " + c1.equals(c2));
        if(peng.identicalTerms("vouch(A,rat(CUM)),s(CUM)","vouch(B,rat(BUM)),s(BUM)",null) == null)
            System.out.println("IDENTICAL: " + false);
        else
            System.out.println("IDENTICAL: " + true);
        if(peng.dominatesTerm("vouch(A,B),soc(B)","vouch(B,cat),soc(cat)",null) == null)
            System.out.println("DOMINATES: " + false);
        else
            System.out.println("DOMINATES: " + true);
        peng.addStatement("vouch(A) :- tom(A,B),soc(B)");
        Hashtable unif = new Hashtable();
        unif.put("A","rat");
        Vector cs = new Vector(0,1);
        cs.addElement("soc(pot)");
        //peng.addStatement("tom(cat,fat)");
        cs.addElement("tom(A,pot)");
        System.out.println("SIMULATING QUERY");
        System.out.println(peng.simulateQuery("vouch(rat)",unif,cs));
        c = (Compound) Util.textToTerm("(tom(cat),mop(X),crat(P,fat))");
        System.out.println("CNAME: " + c.name());
        for(int i=0;i<c.arity();i++)
            System.out.println(i + ": " + c.arg(i+1));
        System.exit(0);
        
        /*PanoplyX509KeyManager pkm = new PanoplyX509KeyManager(ks, password);
        X509Certificate[] x5c = pkm.getCertificateChain("localsphere");
        String[] als = pkm.getServerAliases("RSA",null);
        /*for(int i=0;i<als.length;i++)
            System.out.println("Alias " + i + ": " + als[i]);
        for(int i=0;i<x5c.length;i++)
            System.out.println("New Certificate Subject Principal: " + x5c[i].getSubjectX500Principal().toString());*/
        thr t = new thr();
        while(t.isAlive());
        thr t1 = new thr();
        Hashtable unf = new Hashtable();
        unf.put("S","dummySphere");
        System.out.println("Second Order request processing\n--------------------------------");
        requests = peng.getValidOptionsRecursively_old2("","member(S)",unf, null, null, null, null, false);
        for(int j=0;j<requests.size();j++)
        {
            System.out.print("Option "+j+": ");
            v = (Vector)(requests.elementAt(j));
            for(int i=0;i<v.size();i++)
                System.out.print((v.elementAt(i)).toString() + " ; ");
            System.out.println("");
        }
        unf.remove("S");
        unf.put("Y","ucla");
        System.out.println("Unified: " + peng.unify("possess(s,certificate(Y))",unf,null));
        
        // Checking event-action update policies
        (new Query("consult('database/door.pl')")).oneSolution();
        (new Query("assert(openD(door3564))")).oneSolution();
        //peng.addStatement("openD(door3564)");
        System.out.println("Asserted");
        //(new Query("update")).allSolutions();
        Query upd = new Query("clause(update,Body)");
        Hashtable updh[] = upd.allSolutions();
        for(int i=0;i<updh.length;i++)
        {
            String ups = updh[i].get("Body").toString();
            System.out.println(ups);
            /*if(s.contains("openDuration"))
            {
                System.out.println("RUNNING: " + s);
                (new Query(s)).oneSolution();
            }
            else*/
            (new Query(ups)).oneSolution();
            //Query upsd = new Query("write('Opening the Door')");
            //upsd.oneSolution();
            //Query upsd = new Query("listing(door)");
            //upsd.oneSolution();
        }
	}
}
