package panoply.maps;

import java.util.Iterator;
import java.util.Vector;
import panoply.network.Network;
import java.io.Serializable;

public class CommunityMap implements Serializable {
    
    /**
     * 
     */
    private static final long serialVersionUID = 8259826617412228528L;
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
    
    public boolean isNeighbor(CommunityMap othercommunity) {
        Iterator refpts = referencePoints.iterator();
        while(refpts.hasNext()) {
            Network net = (Network) refpts.next();
            if(othercommunity.referencePoints.contains(net))
                return true;
        }
        return false;
    }
    

    public void setNeighbor(CommunityMap othercommunity) {
        neighbors.add(othercommunity);
    }
    
    public long getCommunitySize() {
        return referencePoints.size();
    }
    
    public void coalesce() {
            Vector w = new Vector();
            Iterator i = referencePoints.iterator();    // we iterate over elements of v
            while (i.hasNext()) {
                    Object y = i.next();
                    if(!w.contains(y)) { //looking for unique entries
                            w.add(y);     // if we find one, add it
                        }
                }
           referencePoints = w;
        }
}

