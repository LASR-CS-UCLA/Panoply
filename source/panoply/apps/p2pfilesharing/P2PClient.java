package panoply.apps.p2pfilesharing;


import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.LinkedList;
import java.util.List;
import java.util.StringTokenizer;
import java.util.Timer;
import java.util.Vector;
import java.util.concurrent.LinkedBlockingQueue;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.event.DirectedEvent;
import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.MembershipQueryEvent;
import panoply.event.RegistryEvent;
import panoply.event.scopes.TtlEventScope;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereHandle;
import panoply.sphere.SphereID;
import panoply.sphere.SpherePrefs;
import panoply.utils.WakeUpTimer;
import panoply.utils.WakeableTask;
import panoply.utils.debug.Debug;

import analyzer.*;



public class P2PClient extends SphereApp implements Runnable {
	LinkedBlockingQueue eventQueue;
	
	public static int QUEUESIZE = 1;//keep two songs in the queue
	public static int SUGGESTIONTIMEOUT = 2500; //time to wait for suggestions
	public static int SEARCHTIMEOUT = 2500;
	public static int DELIVERYTIMEOUT = 5000;
	static String moduleName = "p2pclient";
	

	Vector searchResults = new Vector();
    Vector searchResultSources = new Vector();
    Vector searchResultSizes = new Vector();
    Hashtable<String,Integer> mediaPieceCount = new Hashtable<String,Integer>();
	SphereID[] mediaDeliveryNodes;
	
	long time = 0;
    boolean narrowedSearch = false;
	boolean waitingForSearchResults = false;
	boolean searchResultsReady = false;
	boolean waitingForDeliveryResponse = false;
    long mediaDeliveryTimeout = 10;
	boolean deliveryResponseReady = false;
	int ctr = 0;
	static String currentSearchTitle;
	Vector members = new Vector();
	Vector<SphereID> memberIDs = new Vector<SphereID>();
	Timer timer = new Timer("P2PClient Timer",true);
    static Hashtable mediaContentMap = new Hashtable();
    static Hashtable<String,TimeoutEvent> mediaTimeoutMap = new Hashtable<String,TimeoutEvent>();
    static Hashtable<String,Vector> partialDownloads = new Hashtable<String,Vector>();
    
    Hashtable startTimes;
    
    static JFrame mainjf;
    static JFrame jf;
    static boolean init = true;
    JList jl;
    int titleSelection = -1;
    int listSize = 0;
    Vector<String> usertexts = new Vector<String>(0,1);
    Vector<Vector> uservects = new Vector<Vector>(0,1);
	
    public class TimeoutEvent extends Thread {
        String filename = "";
        boolean status = true;
        long time = 0;
		int ctr = 0;
        public TimeoutEvent(String fname, int ctr)
        {
            filename = fname;
			this.ctr = ctr;
        }
        
        public void run()
        {
            System.out.println("TimeoutEvent: Started a timer thread for: " + filename+","+ctr);
            try{
				time = System.currentTimeMillis();
                sleep(mediaDeliveryTimeout*1000);
            }
            catch(InterruptedException ie)
            {
                synchronized(mediaTimeoutMap)
                {
                    if(status)
                    {
                       System.out.println("TimeOutEvent : Media delivery timing out receipt of " + filename+","+ctr);
                        waitingForDeliveryResponse = false;
                        waitingForSearchResults = false;
                        mediaContentMap.remove(filename);
                    }
                    else {
                     System.out.println("TimeOutEvent: Media delivery timer interrupted for " + filename+","+ctr + " after " + (System.currentTimeMillis()-time));
                   // if(mediaTimeoutMap.remove(filename)==null) System.out.println("TimeOutEvent: cannot remove " + filename+","+ctr);
                    }
                }
            }
        }
    }
    
    public P2PClient() {
        super();
        initialize(this);
        setSphereApp(this);
        setAppName(moduleName);
        if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
        eventQueue = new LinkedBlockingQueue();
        loadDownloads();
        EventMatcher ed = EventMatcher.createEventMatcher(new int[] {EventType.MEMBERSHIP}, new String[] {"SharedResource","MediaSearch","MediaDelivery", "MediaControl"});            
        sendMyEvent (new RegistryEvent(ed));
        startTimes = new Hashtable();
        pcl = this;
        new Thread(this,"P2PClient").start();
        if(init)
            initialize();
    }
    
	public P2PClient(int port) {
		super();
        if(port < 0)
            initialize(this);
        else
            initialize(this,port);
		setSphereApp(this);
		setAppName(moduleName);
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
		eventQueue = new LinkedBlockingQueue();
        loadDownloads();
		EventMatcher ed = EventMatcher.createEventMatcher(new int[] {EventType.MEMBERSHIP}, new String[] {"SharedResource","MediaSearch","MediaDelivery", "MediaControl"});            
        sendMyEvent (new RegistryEvent(ed));
        startTimes = new Hashtable();
        pcl = this;
		new Thread(this,"P2PClient").start();
        if(init)
            initialize();
	}
	
    void initialize()
    {
        // Send out event looking for particular media 'suggestions'
        sendMyEvent(new MembershipQueryEvent());
        try{
            Thread.sleep(1000);
        } catch(InterruptedException ie) {ie.printStackTrace();}
        mainjf = new JFrame("Resource Client");
        mainjf.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        mainjf.setPreferredSize(new Dimension(300,300));
        mainjf.setLayout(new GridLayout(3,1));
        JPanel jp1 = new JPanel();
        JPanel jp2 = new JPanel();
        JPanel jp3 = new JPanel();
        jp1.setLayout(new GridLayout(1,1));
        jp2.setLayout(new GridLayout(1,1));
        jp3.setLayout(new GridLayout(1,3));
        jp1.add(new JLabel("Enter file to obtain"));
        jtf = new JTextField(100);
        jp2.add(jtf);
        JButton jbs = new JButton("Exact Match");
        jbs.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                String filename = jtf.getText();
                requestMediaSearch(new SharedResource(filename,new SphereID(""),0));
            }
        });
        JButton jba = new JButton("Approximate Match");
        jba.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                String filename = jtf.getText();
                SharedResource sr = new SharedResource(filename,new SphereID(""),0);
                sr.setMatchCondition(false);
                requestMediaSearch(sr);
            }
        });
        JButton jbq = new JButton("Quit");
        jbq.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                timer.cancel();
                Event stopevt = new Event(new EventType(EventType.UNDEFINED),
                                            new EventSubType(EventSubType.STOP));
                queueEvent(stopevt);
                mainjf.setVisible(false);
                mainjf.dispose();
            }
        });
        jp3.add(jbs);
        jp3.add(jba);
        jp3.add(jbq);
        mainjf.add(jp1);
        mainjf.add(jp2);
        mainjf.add(jp3);
        mainjf.pack();
        mainjf.setVisible(true);
    }
	
	@Override
	public void queueEvent(Event evt) {
		super.queueEvent(evt);	// logging trace
		synchronized(eventQueue) {
			eventQueue.offer(evt);
			eventQueue.notifyAll();
		}
	}
	
	public void run() {
		//determine if we have any users

		MembershipQueryEvent mqe = new MembershipQueryEvent();
        sendMyEvent(mqe);

		while(true) {
			synchronized(eventQueue) {
				Event evt = (Event) eventQueue.poll();
				if(evt == null) {
					//See what needs handling
					
					if(waitingForSearchResults && searchResultsReady) {
						handleMediaSearchResponse(null);
                        if(narrowedSearch)
                        {
                            waitingForSearchResults = false;
                            searchResultsReady = false;
                            narrowedSearch = false;
                            requestMediaSearch(new SharedResource(currentSearchTitle,new SphereID(""),0));
                        }
						continue;
					}
					
					if(waitingForDeliveryResponse && deliveryResponseReady) {
						handleMediaDeliveryResponse(null);
						continue;
					}
					
					
					try {
						eventQueue.wait(500);
					} catch(InterruptedException ie) {
						//if(Debug.on) Debug.println(moduleName,Debug.INFO,"Woken from wait");
					}
				} else {
					if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(evt, this);
					
					if(evt.getTypeVal() == EventType.MEMBERSHIP) {
						handleMembershipEvent(evt);
					} else if(evt.getTypeVal() == EventType.APPLICATION) {
						//System.out.println("Received APP event " + evt);
						//evt.dumpPath();
						String userType = evt.getUserType();
						assert(userType!=null);
						if(userType.equals(P2PConstants.search)) handleMediaSearchResponse(evt);
					    else if(userType.equals(P2PConstants.delivery)) handleMediaDeliveryResponse(evt);
					    else if (Debug.on)
							Debug.println(moduleName,Debug.WARNING,"Received unhandled event " + evt);
					}
                    else if(evt.getTypeVal() == EventType.UNDEFINED && evt.getSubTypeVal() == 
                        EventSubType.STOP)
                        break;
				}
			}
		}
	}
	
		public void handleMembershipEvent(Event evt) {
			if(evt.getSubTypeVal() == EventSubType.RESPONSE) {	
				SphereHandle [][]relations = (SphereHandle[][]) evt.attachment;
                System.out.println("SPLA: members: " + relations[1].length);
					for(int j = 0; j<relations[1].length; j++) { 
						if(!members.contains(relations[1][j])) {
							members.add(relations[1][j]);
							memberIDs.add(relations[1][j].getSphereid());
							System.out.println("Relation ("+j+"): "+relations[1][j]);
						}
						System.out.println("Members : " + members.size());
						
					}
			} else if(evt.getSubTypeVal() == EventSubType.REGISTER) {
				System.out.println(getLocalSphereID()+ " found a member " + evt.getAttachment());
				members.add(evt.getAttachment());
				memberIDs.add( ((SphereHandle) evt.getAttachment()).getSphereid());
				System.out.println(getLocalSphereID()+ " Members : " + members.size());
			}
			else if (evt.getSubTypeVal() == EventSubType.UNREGISTER) {
				boolean membersWasEmpty = members.size() == 0 ? true : false;
				//System.out.println(getLocalSphereID() + " unregistering " + evt.getAttachment());
				members.remove(evt.getAttachment());
				memberIDs.remove (((SphereHandle) evt.getAttachment()).getSphereid());
				System.out.println(getLocalSphereID() + " Members : " + members.size());
				if(members.size() == 0 && !membersWasEmpty) { //last member left
                    Event mevt = new Event(new EventType(EventType.APPLICATION), new EventSubType(EventSubType.UPDATE));
                    mevt.setUserType("MediaView");
                    Vector atch = new Vector(2,0);
                    atch.addElement(this.getLocalSphereID().getReadablename());
                    atch.addElement(null);
                    mevt.setAttachment(atch);
                    sendMyEvent(mevt, evt);
				}
				if(mediaDeliveryNodes==null) {System.out.println("!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!Media Delivery Nodes are null, can't properly expire member, proactively resetting Delivery Response flag");
				waitingForDeliveryResponse = false;
				}
				if(mediaDeliveryNodes!=null) {
					List al = Arrays.asList(mediaDeliveryNodes);
					
					if(mediaDeliveryNodes!=null && al.contains(((SphereHandle) evt.getAttachment()).getSphereid()) && waitingForDeliveryResponse) {
						System.out.println(getLocalSphereID() + ": media provider left, restting delivery flag");
						//our media provider left, reset delivery response flag
						waitingForDeliveryResponse = false;
						
					}
				}
			}
		}

		public void requestMediaSearch(SharedResource mediaTitle) {
            startTimes.put(mediaTitle.name, System.currentTimeMillis());
			if(!waitingForSearchResults) {
				waitingForSearchResults = true;
				Event msr = new Event();
				msr.setType(EventType.APPLICATION);
				msr.setSubType(EventSubType.REQUEST);
				msr.setUserType(P2PConstants.search);
				
				if(mediaTitle.name==null) {
					waitingForSearchResults = false; 
					return; 
					}
				
				//TODO: we're picking the first song right now out of the suggestions
				currentSearchTitle = new String(mediaTitle.name);
                if(!mediaTitle.exactMatch)
                {
                    Vector v = new Vector(1,0);
                    v.addElement(currentSearchTitle);
                    msr.setAttachment(v);
                }
                else
                    msr.setAttachment(currentSearchTitle);
		        sendMyEvent (msr);
				if(Debug.on) Debug.println(moduleName,Debug.INFO,"Searching for " + mediaTitle);
				
				//create a wakeup task that sets the suggestions ready flag and pings the queue
				WakeUpTimer wt = new WakeUpTimer(new WakeableTask() {
					public void waken() {
						searchResultsReady = true;
						synchronized(eventQueue) {
							eventQueue.notifyAll(); //wake the queue
							}
						}
					});
				//Schedule a timer task to ping us when timer has elapsed
				timer.schedule(wt,SEARCHTIMEOUT);
			}

		}
		
		public synchronized void handleMediaSearchResponse(Event mediaSearchResponse)
        {
			if(mediaSearchResponse == null)
            { //we've been pinged, timer has completed
                if(currentSearchTitle.equals(""))
                {
                    listSize = usertexts.size();
                    jf = new JFrame("Select an Association");
                    jf.setLayout(new BorderLayout());
                    JPanel choice = new JPanel();
                    jl = new JList(usertexts);
                    jl.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
                    choice.add(jl);
                    jf.add(choice,BorderLayout.CENTER);
                    JPanel select = new JPanel();
                    JButton sel = new JButton("Select");
                    sel.addMouseListener(new MouseAdapter() {
                        public void mouseClicked(MouseEvent me)
                        {
                            titleSelection = jl.getSelectedIndex();
                            if(titleSelection < 0)
                                titleSelection = listSize+1;
                            jf.setVisible(false);
                            jf.dispose();
                        }
                    });
                    JButton def = new JButton("Default");
                    def.addMouseListener(new MouseAdapter() {
                        public void mouseClicked(MouseEvent me)
                        {
                            titleSelection = 0;
                            jf.setVisible(false);
                            jf.dispose();
                        }
                    });
                    JButton none = new JButton("None");
                    none.addMouseListener(new MouseAdapter() {
                        public void mouseClicked(MouseEvent me)
                        {
                            titleSelection = listSize+1;
                            jf.setVisible(false);
                            jf.dispose();
                        }
                    });
                    select.add(sel);
                    select.add(def);
                    select.add(none);
                    jf.add(select,BorderLayout.PAGE_END);
                    jf.pack();
                    jf.setVisible(true);
                    while(titleSelection < 0) {
                        try {
                        Thread.sleep(500);
                        } catch (InterruptedException ie) {}
                    }
                    if(titleSelection >= 0 && titleSelection < listSize)
                    {
                        //Vector v = uservects.elementAt(titleSelection);
                        //currentSearchTitle = (new File(v.elementAt(1).toString())).getName();
                        /*int size = (Integer) v.elementAt(2);
                        searchResults.add(SphereID.extractPath(mediaSearchResponse.getPath())); 
                        searchResultSources.add(mediaSearchResponse.sourcesphere);
                        searchResultSizes.add(size);*/
                        currentSearchTitle = usertexts.elementAt(titleSelection);
                        usertexts = new Vector<String>(0,1);
                        narrowedSearch = true;
                    }
                    else
                    {
                        currentSearchTitle = "";
                        narrowedSearch = false;
                        waitingForSearchResults = false;
                        searchResultsReady = false;
                    }
                    titleSelection = -1;
                    return;
                }
				if(searchResults.size()>0)
                {
					/*SphereID[] path = (SphereID[]) searchResults.get(0);
					mediaDeliveryNodes = path;*/
    				waitingForSearchResults = false;
    				searchResultsReady = false;
    				//request media
    				//requestMediaDelivery(currentSearchTitle, path);
                    
                    // CHECK partial downloads map to see how much of the resource has been downloaded
                    File mediaDir = new File("media/");
                    int rsize = (Integer)(searchResultSizes.elementAt(0));
                    if(mediaDir.isDirectory())
                    {
                        File[] downloads = mediaDir.listFiles();
                        int pieceCount = 0;
                        for(int i=0;i<downloads.length;i++)
                        {
                            File down = downloads[i];
                            String dname = down.getName();
                            if(!dname.equals(currentSearchTitle))
                            {
                                if(dname.startsWith(currentSearchTitle))
                                    pieceCount++;
                                continue;
                            }
                            long dsize = down.length();
                            if(dsize == rsize)
                            {
                                System.out.println("Not requesting " + currentSearchTitle +
                                        ". Already in repository");
                                searchResults.clear();
                                searchResultSources.clear();
                                searchResultSizes.clear();
                                waitingForDeliveryResponse = false;
                                mediaPieceCount.remove(currentSearchTitle);
                                partialDownloads.remove(currentSearchTitle);
                                return;
                            }
                            else
                                down.delete();
                        }
                        if(pieceCount > 0)
                        {
                            long fullRem = rsize % pieceCount;
                            long fullPieceLength = (rsize - fullRem)/pieceCount;
                            Vector<Vector> fragments = new Vector<Vector>(0,1);
                            for(int i=0;i<pieceCount;i++)
                            {
                                File fp = new File("media/" + currentSearchTitle + "." + i);
                                long fplen = fp.length();
                                if(i == pieceCount -1)
                                {
                                    if(fplen < (fullRem + fullPieceLength))
                                    {
                                        long diff = fullRem + fullPieceLength - fplen;
                                        long startByte = rsize-diff;
                                        Vector<Long> v = new Vector<Long>(2,0);
                                        v.addElement(new Long(startByte));
                                        v.addElement(new Long(diff));
                                        fragments.addElement(v);
                                    }
                                }
                                else
                                {
                                    if(fplen < fullPieceLength)
                                    {
                                        long diff = fullPieceLength - fplen;
                                        long startByte = (i+1)*fullPieceLength - diff;
                                        Vector<Long> v = new Vector<Long>(2,0);
                                        v.addElement(new Long(startByte));
                                        v.addElement(new Long(diff));
                                        fragments.addElement(v);
                                    }
                                }
                            }
                            requestFagmentedMediaDelivery(currentSearchTitle, searchResults, fragments);
                            return;
                        }
                    }
                    
                    System.out.println("Requesting media delivery of " + currentSearchTitle);
                    Vector siz = new Vector(2,0);
                    siz.addElement(searchResults.size());
                    siz.addElement(rsize);
                    partialDownloads.put(currentSearchTitle, siz);
                    try{
                        updateDownloads();
                    } catch(IOException ioe) {ioe.printStackTrace();}
                    requestMediaDelivery(currentSearchTitle, searchResults, rsize);
				}
                else
                {
					searchResultsReady = false;
					waitingForSearchResults = false;
				}
			}
            else
            { //add the suggestions
				//we don't handle REQUESTs
                System.out.println("Search response from: " + mediaSearchResponse.eventproducer);
				if(mediaSearchResponse.getSubTypeVal() !=EventSubType.RESPONSE) return;
                Object atch = mediaSearchResponse.getAttachment();
                if(atch instanceof String)
                {
                    if(mediaSearchResponse.attachment.equals(currentSearchTitle))
                    {
                        mediaSearchResponse.resetVisit();
                        searchResults.add(SphereID.extractPath(mediaSearchResponse.getPath())); 
                        //searchResults.add(mediaSearchResponse.sourcesphere); 
                    }
                }
                else if(atch instanceof Vector)
                {
                    Vector vatch = ((Vector) atch);
                    if(vatch.elementAt(0) instanceof Vector)
                    {
                        int numMatches = vatch.size();
                        currentSearchTitle = "";
                        for(int i=0;i<numMatches;i++)
                        {
                            Vector v = (Vector) vatch.elementAt(i);
                            String title = v.elementAt(0).toString();
                            if(!usertexts.contains(title))
                                usertexts.addElement(title);
                        }
                        mediaSearchResponse.resetVisit();
                    }
                    else
                    {
                        String title = vatch.elementAt(0).toString();
                        int size = (Integer) vatch.elementAt(1);
                        System.out.println("Size of " + title + " is " + size);
                        if(title.equals(currentSearchTitle)) {
                            mediaSearchResponse.resetVisit();
                            searchResults.add(SphereID.extractPath(mediaSearchResponse.getPath())); 
                            //searchResults.add(mediaSearchResponse.sourcesphere); 
                            searchResultSources.add(mediaSearchResponse.sourcesphere);
                            searchResultSizes.add(size);
                        }
                    }
                }
			}
		}
		
        //public void requestMediaDelivery(String mediaTitle, SphereID[] mediaSource) {
		public void requestMediaDelivery(String mediaTitle, Vector mediaSources, int size)
        {
			if(!waitingForDeliveryResponse)
            {
				waitingForDeliveryResponse = true;
				Event msr = new Event();
				msr.setType(EventType.APPLICATION);
				msr.setSubType(EventSubType.REQUEST);
				msr.setUserType(P2PConstants.delivery);
				msr.setScope(new TtlEventScope(1));
                int numSources = mediaSources.size();
                int rem = size % numSources;
                int incr = (size-rem)/numSources;
                for(int i=0;i<numSources;i++)
                {
                    SphereID[] mediaSource = (SphereID[]) mediaSources.get(i);
                    SharedResource sr = new SharedResource(mediaTitle,null,0);
                    sr.byteOffset = i*incr;
                    sr.length = incr;
                    if(i==numSources-1)
                        sr.length = incr + rem;
                    msr.setAttachment(sr);
                    //msr.setAttachment(mediaTitle);
    				DirectedEvent de = new DirectedEvent(msr,mediaSource);
    		        sendMyEvent (de);
                }
				if(Debug.on)
                    Debug.println(moduleName,Debug.INFO,getLocalSphereID() + " requesting" + mediaTitle);
			}
		}
		
        public void requestFagmentedMediaDelivery(String mediaTitle, Vector mediaSources, Vector sizes)
        {
            if(!waitingForDeliveryResponse)
            {
                waitingForDeliveryResponse = true;
                Event msr = new Event();
                msr.setType(EventType.APPLICATION);
                msr.setSubType(EventSubType.REQUEST);
                msr.setUserType(P2PConstants.delivery);
                msr.setScope(new TtlEventScope(1));
                int numSources = mediaSources.size();
                int numFragments = sizes.size();
                int numMessages = numFragments/numSources;
                SharedResource sr = new SharedResource(mediaTitle,null,0);
                for(int i=0;i<numSources;i++)
                {
                    SphereID[] mediaSource = (SphereID[]) mediaSources.get(i);
                    int jmax = numMessages;
                    if(i == numSources-1)
                        jmax = jmax + numFragments % numSources;
                    for(int j=0;j<jmax;j++)
                    {
                        Vector v = (Vector) sizes.elementAt(j + i*numMessages);
                        sr.byteOffset = Long.parseLong(v.elementAt(0).toString());
                        sr.length = Long.parseLong(v.elementAt(1).toString());
                        System.out.println("Offset = " + sr.byteOffset);
                        System.out.println("Length = " + sr.length);
                        msr.setAttachment(sr);
                        DirectedEvent de = new DirectedEvent(msr,mediaSource);
                        sendMyEvent (de);
                    }
                }
                if(Debug.on)
                    Debug.println(moduleName,Debug.INFO,getLocalSphereID() + " requesting" + mediaTitle);
            }
        }
        
        long getPartialFileOffset(String filename, SphereID sid, long offset)
        {
            File mdir = new File("media/");
            if(!mdir.exists() || !mdir.isDirectory())
                return searchResultSources.indexOf(sid);
            File[] flist = mdir.listFiles();
            for(int i=0;i<flist.length;i++)
            {
                File f = flist[i];
                String name = f.getName();
                StringTokenizer st = new StringTokenizer(name,".");
                String nt = "";
                while(st.hasMoreTokens())
                    nt = st.nextToken();
                long offext = 0;
                try{
                    offext = Long.parseLong(nt);
                } catch(NumberFormatException nfe) {
                    return searchResultSources.indexOf(sid);
                }
                if(name.startsWith(filename))
                {
                    long flen = f.length();
                    if(offset == flen)
                        return offext;
                }
            }
            return searchResultSources.indexOf(sid);
        }
        
		public synchronized void handleMediaDeliveryResponse(Event mediaDeliveryResponse) {
            try {
            if(mediaDeliveryResponse.getSubTypeVal() == EventSubType.START) {
				
				//ctr = 0;
                
				Object atch = mediaDeliveryResponse.getAttachment();
                if(atch instanceof Vector)
                {
                    Vector v = (Vector) atch;
                    String filename = v.elementAt(0).toString();
                    long offsetByte = Long.parseLong(v.elementAt(2).toString());
                    long offset = getPartialFileOffset(filename,mediaDeliveryResponse.sourcesphere,offsetByte);
                    //long offset = searchResultSources.indexOf(mediaDeliveryResponse.sourcesphere);
                    filename = filename + "." + offset;
                    Object oldinfo = mediaContentMap.get(filename);
                    if(oldinfo != null)
                    {
                        Vector oldv = (Vector) oldinfo;
                        ((DataOutputStream) oldv.elementAt(2)).close();
                        ((FileOutputStream) oldv.elementAt(1)).close();
                        (new File("media/" + filename)).delete();
                        mediaContentMap.remove(filename);
                    }
					System.out.println(getLocalSphereID() + ": starting media receipt of " + filename);
					int numEvents = Integer.parseInt(v.elementAt(1).toString());
                    Vector vv = new Vector(5,0);
                    vv.addElement(numEvents);
                    File f= new File("media/");
                    if(!(f.exists()))
                        f.mkdir();
                    FileOutputStream fos = new FileOutputStream("media/" + filename,true);
                    DataOutputStream oos = new DataOutputStream(fos);
                    vv.addElement(fos);
                    vv.addElement(oos);
                    vv.addElement(-1);  // Sequence number of last chunk received (initialization)
                    vv.addElement(null);
                    mediaContentMap.put(filename,vv);
                    TimeoutEvent te = new TimeoutEvent(filename,numEvents);
                    mediaTimeoutMap.put(filename, te);
                    te.start();
                }
            }
            else if(mediaDeliveryResponse.getSubTypeVal() == EventSubType.RESPONSE)
            {
				Object atch = mediaDeliveryResponse.getAttachment();
                if(atch == null)
                {
                    // Change state back to 'search'
                    // The sphere that sent this response was not able to send any media content
                }
                else
                {
					//System.out.println("Delivery attachment is not null");
                    if(atch instanceof Vector)
                    {
    						//System.out.println("Extracting file from vector");
                            Vector v = (Vector) atch;
                            String filename = v.elementAt(0).toString();
                            String baseFilename = new String(filename);
                            int offset = searchResultSources.indexOf(mediaDeliveryResponse.sourcesphere);
                            filename = filename + "." + offset;
                            synchronized(mediaTimeoutMap)
                            {
                                if(mediaTimeoutMap.containsKey(filename))
                                {
    								System.out.println(getLocalSphereID() + ": Found timer event for " + filename);
                                    TimeoutEvent te = (TimeoutEvent) mediaTimeoutMap.get(filename);
									System.out.println("TimerEvent: count is " + te.ctr);
                                    te.status = false;
                                    if(!te.interrupted())
                                        te.interrupt();
                                }
                                else {
    								System.out.println(getLocalSphereID() + ": Returning, no TimeoutEvent in map for" + filename + ", count is at " + ctr);
    								for(String foo : mediaTimeoutMap.keySet())
    									System.out.println("mediaTimoutMap contains " + foo);
    								return;
                                }
                            }
                            int seqnum = Integer.parseInt(v.elementAt(1).toString());
                            //System.out.println("Received " + seqnum);
							byte[] media = (byte[]) v.elementAt(2);
                            Vector info = (Vector) mediaContentMap.get(filename);
                            int numEventsLeft = Integer.parseInt(info.elementAt(0).toString());
                            //System.out.println("Got event piece " + numEventsLeft);
    						numEventsLeft--;
                            //System.out.println("Trying to write file of length " + newData.length);
                            DataOutputStream oos = (DataOutputStream) info.elementAt(2);
                            int lastseqnumreceived = Integer.parseInt(info.elementAt(3).toString());
                            if(lastseqnumreceived == seqnum - 1)
                            {
                                oos.write(media);
								
                                Object queue = info.elementAt(4);
                                if(queue != null)
                                {
                                    Vector chunks = new Vector(0,1);
                                    chunks = (Vector) queue;
                                    int nextexpected = seqnum + 1;
                                    while(true)
                                    {
                                        if(chunks.isEmpty())
                                            break;
                                        Vector currchunk = (Vector) chunks.elementAt(0);
                                        int currseq = Integer.parseInt(currchunk.elementAt(0).toString());
                                        if(currseq == nextexpected)
                                        {
                                            oos.write((byte[])currchunk.elementAt(1));
                                            chunks.removeElementAt(0);
                                            nextexpected++;
                                        }
                                        else
                                            break;
                                    }
                                    info.setElementAt(nextexpected-1,3);
                                    if(chunks.isEmpty())
                                        info.setElementAt(null,4);
                                    else
                                        info.setElementAt(chunks,4);
                                }
                                else
                                    info.setElementAt(seqnum,3);
                            }
                            else
                            {
                                Object queue = info.elementAt(4);
                                Vector chunks = new Vector(0,1);
                                if(queue != null)
                                    chunks = (Vector) queue;
                                int targetindex = 0;
                                int i=0;
                                while(true)
                                {
                                    if(i==chunks.size()) break;
									Vector curr = (Vector) chunks.elementAt(i);
                                    int currseq = Integer.parseInt(curr.elementAt(0).toString());
                                    if(seqnum < currseq)
                                    {
                                        targetindex = i;
                                        break;
                                    }
                                    if(i == chunks.size() -1)
                                    {
                                        targetindex = chunks.size();
                                        break;
                                    }
                                    i++;
                                }
                                Vector ins = new Vector(2,0);
                                ins.addElement(seqnum);
                                ins.addElement(media);
                                chunks.insertElementAt(ins,targetindex);
                                info.setElementAt(chunks,4);
                            }
                            if(numEventsLeft == 0)
                            {
								if(Debug.on) Debug.println(moduleName,Debug.INFO,"Seqnum: " + seqnum);
								if(Debug.on) Debug.println(moduleName,Debug.INFO,""+"Vector: "+((Vector) info.elementAt(4)));
                                assert(info.elementAt(4) == null || ((Vector)info.elementAt(4)).isEmpty());
								System.out.println(getLocalSphereID() + ": finished receiving " + filename);
								
                                oos.close();
                                FileOutputStream fos = (FileOutputStream) info.elementAt(1);
                                fos.close();
                                mediaContentMap.remove(filename);
                                Integer currPieceCount = mediaPieceCount.get(baseFilename);
                                if(currPieceCount == null)
                                    currPieceCount = 0;
                                mediaPieceCount.put(baseFilename,currPieceCount+1);
                                
                                int numPieces = currPieceCount + 1;
                                if(numPieces == searchResults.size())
                                {
                                    String basepath = "media/" + baseFilename;
                                    FileOutputStream fullfos = new FileOutputStream(basepath);
                                    DataOutputStream fulloos = new DataOutputStream(fullfos);
                                    for(int mf=0;mf<numPieces;mf++)
                                    {
                                        String mfpath = "media/" + baseFilename + "." + mf;
                                        FileInputStream fis = new FileInputStream(mfpath);
                                        DataInputStream dis = new DataInputStream(fis);
                                        File mfil = new File(mfpath);
                                        int len = (int) mfil.length();
                                        System.out.println("Integrating file: " + mfpath
                                                + "of length " + len);
                                        byte[] fullFile = new byte[len];
                                        dis.read(fullFile);
                                        fulloos.write(fullFile);
                                        dis.close();
                                        fis.close();
                                        mfil.delete();
                                    }
                                    fulloos.close();
                                    fullfos.close();
                                    searchResults.clear();
                                    searchResultSources.clear();
                                    searchResultSizes.clear();
                                    waitingForDeliveryResponse = false;
                                    mediaPieceCount.remove(baseFilename);
                                    partialDownloads.remove(baseFilename);
                                    try{
                                        updateDownloads();
                                    } catch(IOException ioe) {ioe.printStackTrace();}
                                }
                                Object ost = startTimes.get(baseFilename);
                                if(ost != null)
                                {
                                    long startTime = (Long) ost;
                                    System.out.println("\n----------------------------");
                                    System.out.println("TIME taken: " + (double) (System.currentTimeMillis()-startTime)/1000 + " seconds.");
                                    System.out.println("----------------------------");
                                    //(new File("media/" + baseFilename)).delete();
                                }
                            }
                            else
                            {
                                info.setElementAt(numEventsLeft,0);
                                mediaContentMap.put(filename,info);
                                TimeoutEvent tee = new TimeoutEvent(filename,numEventsLeft);
                                mediaTimeoutMap.put(filename, tee);
                                tee.start();
                            }
                    }
                    else if(atch instanceof String)
                    {
                        System.out.println("Delivery attachment is string " + atch);
						// Probably rtsp
                    }
                }
            }
            } catch(FileNotFoundException fnfe) {
                fnfe.printStackTrace();
            } catch(IOException ioe) {
                ioe.printStackTrace();
            }
		}
		
        private void updateDownloads()
        throws IOException
        {
            FileWriter fw = new FileWriter("media/dmap");
            Enumeration e = partialDownloads.keys();
            String fs = "";
            while(e.hasMoreElements())
            {
                Object key = e.nextElement();
                Vector sizes = partialDownloads.get(key);
                Object n = sizes.elementAt(0);
                Object s = sizes.elementAt(1);
                if(!fs.equals(""))
                    fs = fs + "\n";
                fs = key + ":" + n + ":" + s;
            }
            fw.write(fs);
            fw.close();
        }
        
        private void loadDownloads()
        {
            try{
                FileReader fr = new FileReader("media/dmap");
                BufferedReader br = new BufferedReader(fr);
                partialDownloads.clear();
                while(true)
                {
                    String s = br.readLine();
                    if(s == null)
                        break;
                    s = s.trim();
                    StringTokenizer st = new StringTokenizer(s,":");
                    String name = st.nextToken();
                    String si = st.nextToken();
                    String n = st.nextToken();
                    Vector v = new Vector(2,0);
                    v.addElement(si);
                    v.addElement(n);
                    partialDownloads.put(name,v);
                }
                br.close();
                fr.close();
            } catch(FileNotFoundException fnfe) {
                try{
                    (new File("media/dmap")).createNewFile();
                    } catch(IOException ioe) {ioe.printStackTrace();}
                    return;
                }
            catch(IOException ioe) {ioe.printStackTrace();}
        }
        
        //TODO: Add code here to return the location of the user device sphere
        private String getLocation(SphereID sid)
        {
            return "";
        }

        static JTextField jtf;
        static P2PClient pcl;
        /**
         * @param args
         */
        public static void main(String[] args) throws Exception
        {
            init = false;
            int port = -1;
            if(args.length > 0)
                port = Integer.parseInt(args[0]);
            System.out.println("Contacting sphere listening on port " + port);
            pcl = new P2PClient(port);
            // Send out event looking for particular media 'suggestions'
            pcl.sendMyEvent(new MembershipQueryEvent());
            Thread.sleep(1000);
            JFrame jf = new JFrame("Resource Client");
            jf.setPreferredSize(new Dimension(300,300));
            jf.setLayout(new GridLayout(3,1));
            JPanel jp1 = new JPanel();
            JPanel jp2 = new JPanel();
            JPanel jp3 = new JPanel();
            jp1.setLayout(new GridLayout(1,1));
            jp2.setLayout(new GridLayout(1,1));
            jp3.setLayout(new GridLayout(1,3));
            jp1.add(new JLabel("Enter file to obtain"));
            jtf = new JTextField(100);
            jp2.add(jtf);
            JButton jbs = new JButton("Exact Match");
            jbs.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent me)
                {
                    String filename = jtf.getText();
                    pcl.requestMediaSearch(new SharedResource(filename,new SphereID(""),0));
                }
            });
            JButton jba = new JButton("Approximate Match");
            jba.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent me)
                {
                    String filename = jtf.getText();
                    SharedResource sr = new SharedResource(filename,new SphereID(""),0);
                    sr.setMatchCondition(false);
                    pcl.requestMediaSearch(sr);
                }
            });
            JButton jbq = new JButton("Quit");
            jbq.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent me)
                {
                    System.exit(0);
                }
            });
            jp3.add(jbs);
            jp3.add(jba);
            jp3.add(jbq);
            jf.add(jp1);
            jf.add(jp2);
            jf.add(jp3);
            jf.pack();
            jf.setVisible(true);
            /*while(true)
            {
                System.out.print("GET file: ");
                DataInputStream dis = new DataInputStream(System.in);
                byte[] b = new byte[200];
                int count = 0;
                while(true)
                {
                    byte by = dis.readByte();
                    if(by == (byte)'\n' || by == (byte)'\r')
                        break;
                    b[count++] = by;
                }
                byte[] sb = new byte[count];
                for(int i=0;i<count;i++)
                    sb[i] = b[i];
                if(count == 0)
                    System.exit(0);
                String filename = new String(sb);
                pcl.requestMediaSearch(new SharedResource(filename,new SphereID(""),0));
            }*/
        }
}