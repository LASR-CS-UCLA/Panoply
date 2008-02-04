package panoply.maps;

import java.io.*;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.Vector;

import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.network.Network;
import panoply.sphere.SpherePrefs;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;

public class CommunityMapContainer extends DefaultStatelessAnalyzerObject implements Serializable {
    /**
     * 
     */
    private static final long serialVersionUID = -8723955250174298153L;
    Vector maps;
    
    public CommunityMapContainer() {
        maps = new Vector(20);
        if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
    }
    public static CommunityMapContainer load() {
        String filename = SpherePrefs.getProperty("CommunityMapFile","CommunityMaps");
        CommunityMapContainer maps = readFromFile(filename);
        if(maps == null) return new CommunityMapContainer();
        else return maps;
    }
    
    public void addCommunity(CommunityMap map) {
        String filename = SpherePrefs.getProperty("CommunityMapFile","CommunityMaps");
        
        if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
        		PanoplyAnalyzerEventTypes.PANOPLY_COMMUNITY_MAP_ADD,	// eventtype
        		this, 													// sender
        		maps, 													// receiver
        		null													// unknown causer
        		);
        
        maps.add(map);
        if(filename != null) writeToFile(filename);
    }
    
    public void removeCommunity(CommunityMap map) {
        String filename = SpherePrefs.getProperty("CommunityMapFile","CommunityMaps");
        
        if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
        		PanoplyAnalyzerEventTypes.PANOPLY_COMMUNITY_MAP_REMOVE,	// eventtype
        		this, 													// sender
        		maps, 													// receiver
        		null													// unknown causer
        		);
        
        if(maps.remove(map)) System.out.println("Removed specified map.");
        else System.out.println("Specified map not found.");
        if(filename != null) writeToFile(filename);
    }
   
    
    public void calcNeighborhoodNsquared() {
        Iterator mapiterator = maps.iterator();
        while(mapiterator.hasNext()) {
            CommunityMap map = (CommunityMap) mapiterator.next();
                for(int i = 0; i<maps.size();i++) {
                CommunityMap comparemap = (CommunityMap) maps.elementAt(i);
                if(comparemap.equals(map)) continue;
                //System.out.println("CommunityMapContainer: comparing " + map.community + " to " + comparemap.community);
                if(map.isNeighbor(comparemap)) map.setNeighbor(comparemap);
            }
        }
    }
    
    public CommunityMap findBestCommunity(Network nets[]) {
        CommunityMap community = null;
        CommunityMap map = null;
        float score = 0;
        float tempscore = 0;
        Enumeration mapenum = maps.elements();
        Vector hits = new Vector();
        while(mapenum.hasMoreElements()) {
            map = (CommunityMap) mapenum.nextElement();
            //if(Debug.on) Debug.println("Matches: " +map.getCommunityNetwork().getNetworkDesc() + " with score of "+ map.communityRawScore(nets) +" in " + map.getCommunitySize());
            tempscore = (((float) map.communityRawScore(nets))/map.getCommunitySize());
            if(tempscore > 0) hits.add(map);
            if(tempscore > score) {
                score = tempscore;
                community = map;
            }
                
        }
        
        if(hits.size()>1) { //we got multiple potential hits
            
        }
        
        return community;
    }
    
    
    
    
    public static CommunityMapContainer readFromFile(String filename) {
        CommunityMapContainer mapcontainer = null;
        FileInputStream fis = null;
        ObjectInputStream ois = null;
        try {
            fis = new FileInputStream(filename);
        } catch (FileNotFoundException fnfe) { return null; }
         try {
             ois = new ObjectInputStream(fis);
         } catch (IOException ie) {ie.printStackTrace();}
            try {
                mapcontainer = (CommunityMapContainer) ois.readObject();
            } catch (IOException e) {
                e.printStackTrace();
                return null;
            } catch (ClassNotFoundException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
            return mapcontainer;
    }

    public void writeToFile(String filename) {
        FileOutputStream fos = null;
        ObjectOutputStream oos = null;
        try {
            fos = new FileOutputStream(filename);
        } catch (FileNotFoundException fnfe) {fnfe.printStackTrace(); }
         try {
             oos = new ObjectOutputStream(fos);
         } catch (IOException ie) {ie.printStackTrace();}
            try {
                oos.writeObject(this);
            } catch (IOException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
           
            }
    }
    
    public static void main(String args[]) {
        String filename = args[0];
        CommunityMapContainer cmc = readFromFile(filename);
        
        if(args[1].equals("remove")) {
            Network remove = new Network(args[2]);
            remove.setNetworkDesc(args[3]);
            remove.setNetworkName(args[4]);
            cmc.removeCommunity(new CommunityMap(null,remove));
            cmc.writeToFile(filename);
        } 
    }

}
