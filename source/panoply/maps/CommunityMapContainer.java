package panoply.maps;

import java.io.*;
import java.util.Enumeration;
import java.util.Vector;

import panoply.network.Network;

public class CommunityMapContainer implements Serializable {
    Vector maps;
    
    public CommunityMapContainer() {
        maps = new Vector(20);
    }
    
    public void addCommunity(CommunityMap map) {
        maps.add(map);
    }
    
    public CommunityMap findBestCommunity(Network nets[]) {
        CommunityMap community = null;
        CommunityMap map = null;
        float score = 0;
        float tempscore = 0;
        Enumeration mapenum = maps.elements();
        while(mapenum.hasMoreElements()) {
            map = (CommunityMap) mapenum.nextElement();
            System.out.println("Matches: " + map.communityRawScore(nets) +" of " + map.getCommunitySize());
            tempscore = (((float) map.communityRawScore(nets))/map.getCommunitySize());
            if(tempscore > score) {
                score = tempscore;
                community = map;
            }
                
        }
        System.out.println("Score is: " + tempscore);
        return community;
    }
    
    
    public static CommunityMapContainer readFromFile(String filename) {
        CommunityMapContainer mapcontainer = null;
        FileInputStream fis = null;
        ObjectInputStream ois = null;
        try {
            fis = new FileInputStream(filename);
        } catch (FileNotFoundException fnfe) {fnfe.printStackTrace(); }
         try {
             ois = new ObjectInputStream(fis);
         } catch (IOException ie) {ie.printStackTrace();}
            try {
                mapcontainer = (CommunityMapContainer) ois.readObject();
            } catch (IOException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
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
