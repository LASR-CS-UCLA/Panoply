package panoply.maps;

import java.util.Iterator;
import java.util.Vector;

import java.io.Serializable;

import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.network.Network;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;

public class CommunityMap  extends DefaultStatelessAnalyzerObject implements Serializable {
    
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
        if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
    }
    
    public CommunityMap(Vector referencePoints, Network community) {
        this.referencePoints = referencePoints;
        this.community = community;
        if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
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
    
    
    /*
     * Return value:
     * -2 if they do not overlap (null intersection)
     * -1 if othercommunity is a subset 
     * 0 if they are equivalent 
     * 1 if othercommunity is a superset
     * 2 if they partially overlap (non-null intersection, non-subset, non-superset)
     */
    public int overlap(CommunityMap othercommunity) {
        long othersize = othercommunity.getCommunitySize();
        long oursize = getCommunitySize();
        if(othersize > oursize) { //we're smaller
            Iterator refpts = referencePoints.iterator();
            
        } else if(oursize>othersize) { //other is smaller
            
        }  else if(oursize == othersize) { //we are same size
            
        }
        
        return 0; //THIS IS NOT THE RETURN VALUE -- FIX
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

    public boolean equals(Object o) {
        
        CommunityMap other = (CommunityMap) o;
        if(other.community.equals(community)) return true;
        else return false;
    }
    
    
}

