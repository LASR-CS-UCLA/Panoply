package panoply.apps.voting;

import java.util.concurrent.PriorityBlockingQueue;
import panoply.event.*;
import panoply.sphere.SphereApp;
import java.util.Hashtable;
import java.io.*;
import java.lang.Integer;

public class VotingApp extends SphereApp implements Runnable, Serializable 
{
	
	PriorityBlockingQueue<Event> eventQueue;
	static VotingApp vot = null;
	Hashtable votes = new Hashtable(); 
	
    public VotingApp()
    {
        super();
        initialize(this);
        setSphereApp(this);
        
        if(this.getLocalSphereID().getReadablename().equals("YousefLeaderSphere"))
        {
        	setAppName("VotingAppLeader");
        	System.out.println("va leader");
        }
        else
        {
        	/*if(this.getLocalSphereID().getReadablename().equals("YousefSphere") ||
        	   this.getLocalSphereID().getReadablename().equals("YousefSphere1"))
        	{*/
        		setAppName("VotingAppVoter");
        		System.out.println("va voter");        	
        	/*}
        	else
        	{
        		setAppName("VotingApp");
        		System.out.println("NOT VOTINGAPPLEADER OR VOTINGAPPVOTER ");
        	}*/
        }
        
        Event evt = new Event();
        evt.setType(EventType.EVENT);
        evt.setSubType(EventSubType.REGISTER);
        
        eventQueue = new PriorityBlockingQueue();
        EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(), getUserInterest());
        evt.attachment = ed;
        sendMyEvent(evt);
        
        System.out.println("Starting from sphere: " + getLocalSphereID().getReadablename());
        
        Thread t;
        
        if(this.getLocalSphereID().getReadablename().equals("YousefLeaderSphere"))
        {
        	t = new Thread(this, "VotingAppLeader");
        }
        else
        {
        	/*if(this.getLocalSphereID().getReadablename().equals("YousefSphere"))
        	{*/
        		t = new Thread(this, "VotingAppVoter");
        	/*}
        	else
        	{
        		if(this.getLocalSphereID().getReadablename().equals("YousefSphere1"))
        		{
        			t = new Thread(this, "VotingAppVoter1");
        		}
        		else
        		t = new Thread(this, "VotingApp");
        	}*/
        }
        
        t.start();
    }
    
    public static void main(String args[]) 
    {
    	vot = new VotingApp();
    }
    
    public void queueEvent(Event evt)
    {
    	System.out.println("entering QueueEvent");
        
    	synchronized(eventQueue) 
        {
            eventQueue.offer(evt); 					//Send evt into the queue
            eventQueue.notifyAll(); 				//Wake up threads 
            System.out.println("notified");
        }
    }
       
    public String getRole() 
    {
    	String status = this.getLocalSphereID().getReadablename();
    	System.out.println("Status: " + status);
    	 if(status.equals("YousefLeaderSphere"))
         {
         	return "VotingAppLeader";
         }
    	 else
    	 {
	    	/* if(status.equals("YousefSphere") || status.equals("YousefSphere1"))
	    	 {*/
	    		 return "VotingAppVoter"; 
	    	 /*}
	    	 else
	    	 {//testing
	    		System.out.println("Not YousefLeaderSphere and not YousefSphere");
		    	return null;
	    	 }*/
    	 }
    }
        
    public int [] getEventInterest()
    {
        return new int[] {EventType.APPLICATION, EventType.MEMBERSHIP};
    }

    public String[] getUserInterest()
    {
    	String status = this.getLocalSphereID().getReadablename();
   	 	if(status.equals("YousefLeaderSphere"))
        {//leader is interested in voters only
   	 		System.out.println("Leader *userinterest*");
        	return new String[] {"VotingAppVoter"};
        }
   	 	else
   	 	{//voters are interested in the leader only 
	    	 //if(status.equals("YousefSphere") || status.equals("YousefSphere1"))
	    	 //{
	    		 return new String[] {"VotingAppLeader"}; 
	    	/* }
	    	 else
	    	 {//testing
	    		System.out.println(status + "Not YousefLeaderSphere and not YousefSphere");
		    	return null;
	    	 }*/
   	 	}
    	        
    }
    
 
    protected void sendNewEvent(String UserType, String attachment)
    {//send new event with specified usertype and attachment
        Event newEvent = new Event();
        
        newEvent.setType(EventType.APPLICATION);
        newEvent.setUserType(UserType);
        newEvent.setAttachment(attachment);
        
        sendMyEvent(newEvent);
        System.out.println("sent " + UserType + " Attached with: " + attachment);
    }
    
    public void run() 
    { 
    	System.out.println("starting run method");
    	while(true)
    	{
			Event evnt;
			evnt = eventQueue.poll();
	        if(evnt == null)
	        { //nothing in the queue
	            try 
	            {
	                synchronized(eventQueue) 
	                {
	                    if(eventQueue.peek() == null)
	                    	eventQueue.wait();
	                }
	            } catch (InterruptedException e) {} 
	            continue; 
	        } 
	        
	        else
	        {
	        	if(evnt.getTypeVal() == EventType.MEMBERSHIP)
	        	{
	        		if(evnt.getSubTypeVal() == EventSubType.REGISTER)
	        			break;
	        	}
	        }
    	}
    	
		if(this.getRole().equals("VotingAppLeader"))
		{
			sendNewEvent("VotingAppLeader", "Which song do you want to listen to?");
   		}
		
		if(this.getRole().equals("VotingAppVoter")) 
		{
			sendNewEvent("VotingAppVoter", null);
		}
		
		if(!this.getRole().equals("VotingAppLeader") && !this.getRole().equals("VotingAppVoter"))
		{//testing
			System.out.println("terminating...");
			System.exit(0);
   		}
		
    	while(true)
    	{
    		Event evnt;
            
    		evnt = eventQueue.poll();
    		
    		System.out.println("* * * * * **********POLLED********** * * * * *");
    		
    		try 
    		{
    			System.out.println("about to sleep");
    			Thread.sleep(1000);
    			
			} catch (InterruptedException ie) { } 
    		//}
    	  	System.out.println("woke up from sleep");
    		
            if(evnt == null)
            { //nothing in the queue
                try 
                {
                    synchronized(eventQueue) 
                    {
                        if(eventQueue.peek() == null)
                        {
                        	System.out.println("null event");
                        	eventQueue.wait();
                        	System.out.println("stopped waiting");
                        }
                    }
                } catch (InterruptedException e) {} 
                continue; 
                
            } 
            
            else
            {
               	if(evnt.getTypeVal() == EventType.APPLICATION)
            	{
            		if(this.getRole() != evnt.getUserType())
            		{
		            	if(this.getRole().equals("VotingAppLeader"))
		        		{
		            		for(Event evnt2 = evnt; evnt2 != null; evnt2 = eventQueue.poll())
		            		{//run leader for each voter event
			            		System.out.println("about to run leader...");
			            		run_leader(evnt);
		            		}
		        		}
		        		
		        		if(this.getRole().equals("VotingAppVoter")) 
		        		{
		        			System.out.println("about to run voter...");
		        			run_voter(evnt);        			
		        			
		        		}
            		}
            	}
            }
        
    	}	
    }
    public void run_leader(Event evnt)
    {
    		System.out.println("run leader: checking if submitted event is of type VotingAppVoter");
            if(evnt.getUserType().equals("VotingAppVoter"))
            {
            	System.out.println("Found a Voter");
            	System.out.println("VotingAppVoter's evnt.attachment = " + evnt.attachment);
            	if(evnt.attachment == null)
            	{//if voter's attachment is null then ask them for song preference
            		System.out.println("attachment from voter is null... sending initial ballot event");
            		sendNewEvent("VotingAppLeader", "Which song do you want to listen to?");
            	}
            	else
            	{//else it should be assumed that the voter is responding to some sort of request from the leader
            	 //assumed formatting for various situations:
            		   //song request = "artist, song, genre" 
            		   //        file = "file.abc"
            		System.out.println("Voter's Attachment isn't null...");
            		short com_ct=0;
            		short dec_ct=0;
            		System.out.println("VotingAppVoter's evnt's attachment is: " + evnt.attachment.toString() + " with length " +
            				           evnt.attachment.toString().length());
            		for(int i=0; i<evnt.attachment.toString().length(); i++)
            		{
            			System.out.println("entering dec/com for-loop for the " + i + "th time.");
            			if(evnt.attachment.toString().charAt(i) == ',')
            			{
            				com_ct++;
            				System.out.println("com_ct = " + com_ct);
            			}
            			if(evnt.attachment.toString().charAt(i) == '.')
            			{
            				dec_ct++;
            				System.out.println("dec_ct = " + dec_ct);
            			}
            		}
            		
            		if(com_ct == 2)
            		{//deal with song
            		 //of format "artist, song, genre"	
            		  if(votes.containsKey(evnt.attachment.toString()) == true)
            		  {//if the key is already in the hashtable
            			 System.out.println("votes hastable already has the key: " + evnt.attachment.toString());
            		
            			 String str = votes.get(evnt.attachment.toString()).toString();
            			 System.out.println("String str = " + str);
            			 int strtoint = new Integer(str);
            			 System.out.println("strtoint = " + strtoint);
            			 strtoint++;
            			 
            			 System.out.println("Strtoint++ = " + strtoint);
            			 votes.put(evnt.attachment.toString(), strtoint);
            			 System.out.println("Added 1 to value of " + evnt.attachment.toString() + " to hashtable, new hashtable is: " + votes.toString());
            		  }
            		  else
            		  {//if the key is new to the hashtable
            			  votes.put(evnt.attachment.toString(), 1);
            			  System.out.println("Added " + evnt.attachment.toString() + " to hashtable, new hashtable is: " + votes.toString());
            		  }
            		  
            		}
            		if(com_ct == 0 && dec_ct == 1)
            		{//deal with file artist, song, genre

            	     //of format "file.abc"
            			
            		}
            		
            		if(com_ct !=2 && com_ct != 0)
            		{//invalid input
            			System.out.println("INVALID INPUT FOR SONG TITLE");
            		}
            		System.out.println(evnt.attachment);
            	}
            }
    }
    public void run_voter(Event evnt) 
    {
		System.out.println("run voter: checking if submitted event is of type VotingAppLeader");
        
		if(evnt.getUserType().equals("VotingAppLeader"))
        {
        	System.out.println("Found a Leader");
        	System.out.println("VotingAppLeader's evnt.attachment = " + evnt.attachment);
        	
        	if(evnt.attachment.equals("Which song do you want to listen to?"))
        	{//when leader requests a song preference send a preference in the format:
        	 //artist, song, genre
        		
        		String input = "artist, song, genre";
        		sendNewEvent("VotingAppVoter", input);
            
            	System.out.println("attachment from Leader was which song... sending response ballot");
            	
        	}
        	if(evnt.attachment == null)
        	{
        		sendNewEvent("VotingAppVoter", null);
        	}
        }
    }
}


//BUGS:
//		sometimes both programs will get stuck after polling
//
//		
//
//INCOMPLETE:
//		leader has not yet been implemented to tally the votes and determine a winner,
//		after determining a winner leader should locate who has the file and retrieve it 
//
//		the case for more than one voter has not been implemented entirely
//
//
//
