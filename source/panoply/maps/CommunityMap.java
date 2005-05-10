package panoply.maps;

import java.util.Iterator;
import java.util.Vector;
import panoply.network.Network;
import java.io.Serializable;

public class CommunityMap implements Serializable {
    
    Vector referencePoints = null;
    Network community = null;
    Vector neighbors = null;
    float avgreading = 0;
    float readings = 0;
    public CommunityMap() {
        referencePoints = new Vector();
        neighbors = new Vector();
    }
    
    public CommunityMap(Vector referencePoints, Network community) {
        this.referencePoints = referencePoints;
        this.community = community;
    }
    
    public void setReferencePoints(Network networks[]) {
        for(int i = 0; i < networks.length; i++)
            referencePoints.add(networks[i]);
        avgreading = ((avgreading*readings)+networks.length)/++readings;
    }
    
    public void setCommunityNetwork(Network community) {
        this.community = community;
        
    }
    public Network getCommunityNetwork() {
        return community;
    }
    
    public long communityRawScore(Network []networks) {
        long score = 0;
        //System.out.println(referencePoints);
        //for(int i = 0; i < networks.length; i++)
        //System.out.println(networks[i]);
        for(int i = 0; i < networks.length; i++)
            if(referencePoints.contains(networks[i]))
                score++;
        return score;
    }
    
    
    
    public long getCommunitySize() {
        return referencePoints.size();
    }
    
    public void coalesce() {
            Vector w = new Vector();      // make an empty Vector
            Iterator i = referencePoints.iterator();    // we iterate over elements of v
            while (i.hasNext())
                {
                    Object y = i.next();
                    if(!w.contains(y)) {
                            w.add(y);     // add it!
                        }
                }
           referencePoints = w;
        }
}

