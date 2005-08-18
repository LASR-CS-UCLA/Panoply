package panoply.maps;

import java.io.*;
import java.util.Enumeration;
import java.util.Vector;

import panoply.network.Network;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.*;

public class CommunityMapContainer implements Serializable {
    Vector maps;
    
    public CommunityMapContainer() {
        maps = new Vector(20);
    }
    public static CommunityMapContainer load() {
        String filename = SpherePrefs.getProperty("CommunityMapFile","CommunityMaps");
        CommunityMapContainer maps = readFromFile(filename);
        if(maps == null) return new CommunityMapContainer();
        else return maps;
    }
    
    public void addCommunity(CommunityMap map) {
        String filename = SpherePrefs.getProperty("CommunityMapFile","CommunityMaps");
        maps.add(map);
        writeToFile(filename);
    }
    
    public CommunityMap findBestCommunity(Network nets[]) {
        CommunityMap community = null;
        CommunityMap map = null;
        float score = 0;
        float tempscore = 0;
        Enumeration mapenum = maps.elements();
        while(mapenum.hasMoreElements()) {
            map = (CommunityMap) mapenum.nextElement();
            //if(Debug.on) Debug.println("Matches: " +map.getCommunityNetwork().getNetworkdesc() + " with score of "+ map.communityRawScore(nets) +" in " + map.getCommunitySize());
            tempscore = (((float) map.communityRawScore(nets))/map.getCommunitySize());
            if(tempscore > score) {
                score = tempscore;
                community = map;
            }
                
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
}
