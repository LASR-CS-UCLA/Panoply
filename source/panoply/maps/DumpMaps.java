package panoply.maps;

import java.util.Iterator;
import panoply.event.Event;
import panoply.network.Network;

import panoply.sphere.SpherePrefs;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;

public class DumpMaps extends SpherePrefs {

    public DumpMaps(String args[]) {
        super(args);
        if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
    }
    
    public static void main(String args[]) {
        DumpMaps dm = new DumpMaps(args);
        CommunityMapContainer cmc = CommunityMapContainer.load();
        Iterator maps = cmc.maps.iterator();
        cmc.calcNeighborhoodNsquared();
        System.out.println("Total Community Entries: " + cmc.maps.size());
        while(maps.hasNext()) {
            CommunityMap map = (CommunityMap) maps.next();
            System.out.println("Map: " + map.community.getNetworkDesc());
            System.out.println("Gateway: " + map.community.getGateway()+":"+map.community.getPort());
            System.out.println("Preferred network: " + map.community.networkName());
            System.out.println("Reference Points:");
            Iterator refpts = map.referencePoints.iterator();
            while(refpts.hasNext()) {
                Network refpt = (Network) refpts.next();
                System.out.println("     " + refpt);
            }
            System.out.println("Neighborhood:");
            Iterator hood = map.neighbors.iterator();
            while(hood.hasNext()) {
                CommunityMap comm = (CommunityMap) hood.next();
                System.out.println("     " + comm.community.getNetworkDesc());
            }
  
            
        }
        
    }

  
}
