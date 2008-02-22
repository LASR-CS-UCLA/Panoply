
package panoply.sphere;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetAddress;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.*;
import panoply.network.Network;
import panoply.utils.NetworkMessage;
import panoply.utils.debug.Debug;

import analyzer.*;
import panoply.apps.analyzer.*;
//Look at our membership information
//Look at our current relations
//Figure out if we need to be looking for our groups
import panoply.apps.analyzer.log.PanoplyLogger;

/**
 * Initially, look through our memberships and create a virtual parent
 * SphereHandle for each membership. These SphereHandles represent our long term
 * memberships. When we are connected to the leader of the Sphere, the
 * SphereHandle should be a socket to that leader. Otherwise, it points at: a)
 * nothing -- we are a local/broadcast leader and cannot connect to the SL, or
 * are not connected to any other member b) the broadcast leader of our
 * broadcast zone instance *c) the local leader of our locality instance
 * 
 * Select a sphere membership. If we don't currently have a connection to either
 * the sphere leader or another member of the sphere, we are in a DISCOVERY mode
 * for that sphere.
 * 
 * DISCOVERY phase: listen for beacons, send beacons on our broadcast/multicast
 * channels If we discover another peer, if we do not already have a connection
 * to them (check with RelationManager), we want to establish a connection. Both
 * participants may simultaneously attempt to establish a connection, so we'll
 * initially have the participant with the higher IP address (w/lexicographic
 * ordering) initiate (simple bully algorithm), or if the local sphere hearing
 * the beacon is not advertising, they shall initiate a join.
 * 
 * Once we have found other spheres in our broadcast zone, we need to select a
 * leader, and stop advertising (or reduce the frequency, reduce the number of
 * nodes broadcasting, etc.) Each sphere in the broadcast zone needs to keep
 * track of some number of active relations in the broadcast zone; these can be
 * used later if the node moves to reestablish a connection with this portion of
 * the sphere.
 * 
 * As we grow the set of discovered spheres in the broadcast zone, we want to
 * shrink the set of maintained connections of any one sphere.
 * 
 * Ideally, in the local area, we maintain a connection only to our broadcast
 * sphere leader--unless there's a lot of instability, or security/robustness
 * needs require multiple connections.
 * 
 * 
 * How do we know if a sphere is in our broadcast zone? -IP address is in our
 * subnet -Possibly via nonces included in our advertisement beacon. -we heard
 * their advertisement beacon.
 * 
 * If we have two or more connections to spheres in a common relationship, and
 * both are in our broadcast zone, we can optimize these connections.
 * 
 * Ideally we want to pick the most stable and most trustworthy member to be the
 * local zone leader. Stability is important as we want to minimize thrashing if
 * the leader frequently changes; trust is important as we expect the leader to
 * route our messages properly.
 * 
 * Current election scheme: when we discover that we have multiple broadcast
 * connections, we nominate ourselves leader and indicate the current time minus
 * our our last address rebind time (how long we've had the current external
 * address.) If the receiving sphere knows of a node that's been bound longer,
 * it rejects the nomination and responds back with a proposal nominating that
 * node. Otherwise, it accepts our nomination silently.
 * 
 * This technique is flawed in that anyone can take control by broadcasting a a
 * very distant rebind time.
 * 
 * How can we address this? Everyone commits to their own rebind time, and a
 * threshold that states the value range that is acceptable (need a session
 * nonce to prevent duplication/clone army attacks), the electing group commits
 * to a set of thresholds, then the group reveals the thresholds and selects the
 * median value rebind time, then applies that to the previously committed
 * rebind times and picks a leader.
 * 
 * 
 * Restructuring connections based on election results: After some time
 * threshold has been passed and there have been no new election messages, we
 * check to see if we're connect to the zone leader. If not, we try to establish
 * that connection. If we are, we see if we have any broadcast relations that
 * are not necessary. That is, we want to identify the set of relatives that
 * - only participate in common memberships with elected leaders
 * - are in the local broadcast zone
 * - and are not the leader
 * - are not interesting for some other reason? (maintained connection, etc.) 
 *		-maintained connections
 * 		
 * 
 *  -- If we are not the local broadcast leader, discontinue advertisement
 * beacons. Note: If we're in ad hoc mode, we may be ordered back into
 * advertising mode later...
 * 
 * Store the IP address of the broadcast leader.
 * 
 * 
 * 
 * 
 * Picking a locality leader
 * 
 * 
 * If we detect a contact who participates in one of our SphereMemberships, we
 * should forward them to either the broadcast leader (if they are in our
 * broadcast zone), or to the locality leader.
 * 
 * If we have a connection and there has been an election, we are either in the
 * role of a FOLLOWER or a LEADER for that relationship.
 * 
 * 
 * DISCOVERY FOLLOWER LEADER ELECTION
 */

public class MembershipManager extends EventReceiver implements Runnable{
	Vector<SphereMembership> memberships; //our known membership info
	SphereManager sm = null;
	RelationManager rm = null;
	PriorityBlockingQueue<Event> eventQueue;
	boolean killed = false;
	static Thread mmthread = null;
	
	static long ELECTIONTHRESHOLD = 3000;
	static long RELATIONTIMEOUT = 10000;
	
	//EventQueue
	
	public MembershipManager(SphereManager sm, RelationManager rm) {
		mmthread = new Thread(this,"MembershipManager");
		mmthread.start();
		this.sm = sm;
		super.setOutgoingEventHandler(sm);
		this.rm = rm;
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				this,		// createdObject
				sm, 		// creatorObject
				sm		// unknown conditionEvent
				);
	}
	
	public void run() {
		while(sm == null || rm == null) try {
			Thread.sleep(500);
		} catch (InterruptedException ie) {ie.printStackTrace();}
		
		//initialize membership information
		initMemberships();
		eventQueue = new PriorityBlockingQueue<Event>();
		
		assert(sm!=null);
		sendMyEvent(new RegistryEvent(this));
		
		int membersize = 0;
		Event evt;
		SphereMembership smember;
		Vector result = new Vector();
		while(!killed) {
			evt = eventQueue.poll();
			if(evt == null) {
				result.clear(); //empty out the vector in case we need it
				
				//MEMBERSHIP MAINTENANCE
				synchronized(memberships) {
					membersize = memberships.size();
				}
				for(int j = 0; j<membersize; j++) {
					SphereMembership membership = memberships.elementAt(j);
					//transition from INITIAL --> DISCOVERY (if discovery is on)
					
					
					if(membership.state == SphereMembership.INITIAL &&
								 	       membership.discover) {
						membership.state = SphereMembership.DISCOVERY;
						runDiscovery(membership);
					} else if((membership.state == SphereMembership.DISCOVERY || membership.state == SphereMembership.LEADER) &&
							membership.hasNewContacts) {
						
						String ouraddr = sm.netif.ourip.toString(); 
						//we've got new contacts
						synchronized(membership) {
							for(InetAddress contact : membership.newcontacts) {
								//if we're discovering AND
								//if we're not advertising, or our IP is greater, 
								//contact the discovered entity
								if(membership.state == SphereMembership.LEADER || (membership.discover && 
										(!membership.advertising || ouraddr.compareTo(contact.toString())>0))) {
									
									if(Debug.on) Debug.println(
											"MembershipManager",Debug.INFO,
											"Contacting discovered contact " + contact.getHostAddress());
									//TODO: port isn't guaranteed to be 1066, needs to be included in beacon
									sendMyEvent(new JoinEvent(new Network(contact.getHostAddress()+":1066")));
								
									membership.hasNewContacts = false;
								}
							}
							membership.ageNewContacts();
						}
					}
					
					synchronized(membership) {
						if(membership.state == SphereMembership.DISCOVERY && 
					       membership.members.size()>1 &&
					       sm.netif.hasMultipleBcastContacts(membership.members,result)) {
							//Okay, we know of two or more members in the subnet
							//DISCOVERY ----> ELECTION
							if(Debug.on) System.out.println("Initiating election");
							membership.state = SphereMembership.ELECTION;
							if(!membership.hasZoneLeader) {
								//push our stability metric, or the best metric
								//we are aware of to our peers
								long lastRebindTime = 0;
								Object val = (String) sm.ss.get("RebindTime");
								if(val!=null) {
									lastRebindTime = System.currentTimeMillis() - Long.parseLong((String) val);
									SphereHandle me = new SphereHandle();
									me.setSphereid(sm.sid);
	 								me.setExternal(sm.esi.getEsinet());
									if(Debug.on) System.out.println("Proposing myself as new zone leader");
									synchronized(membership.members) {
										for(int m = 0;m<membership.members.size();m++) {
											SphereHandle memberhandle = membership.members.elementAt(m);
											if(sm.netif.isInSubnet(memberhandle.external.getGateway())) {
												MembershipManagementEvent memManEvent = new MembershipManagementEvent(me, membership.sphereid, lastRebindTime,MembershipManagementEvent.ZONELEADERPROPOSAL);
												if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
														memManEvent,		// analyzerEventInterface
														this, 				// sender
														memberhandle, 		// receiver
														null				// null conditionEvent
														);
												memberhandle.queueEvent(memManEvent);
											}
										}
									}
									//System.out.println("Last rebind time: " + lastRebindTime);
									//membership.state = SphereMembership.ELECTION;
							
									membership.hasZoneLeader = true;
									membership.zoneLeader = me;
									membership.isZoneLeader = true;
									membership.bindTime = lastRebindTime;
									membership.bindTimeRef = System.currentTimeMillis();
							
								}
							} else if(membership.hasZoneLeader) {
								
							}
													
						}
						if(membership.state == SphereMembership.ELECTION && System.currentTimeMillis() > (membership.bindTimeRef+ELECTIONTHRESHOLD)) {
							
							if(membership.zoneLeader.sphereid == sm.sid) { 
								membership.state = SphereMembership.LEADER;
								Debug.println("MembershipManager",Debug.INFO,"We are a leader for membership " + membership.sphereid.readablename);
							}
							else {
								membership.state = SphereMembership.FOLLOWER;
								
								Debug.println("MembershipManager",Debug.INFO,"We are a follower for membership " + membership.sphereid.readablename);
								//Make sure we're connected to the new leader 
								System.out.println(membership.zoneLeader.getExternal());
								if(rm.hasActiveHandle(membership.zoneLeader.getExternal())) {
										Debug.println("MembershipManager",Debug.INFO,"We are connected to leader " + membership.zoneLeader.sphereid.readablename);
										synchronized(membership.members) {
											for(int m=0;m<membership.members.size();m++)
												if(!membership.members.elementAt(m).equals(membership.zoneLeader))
													membership.members.elementAt(m).decrementValue();
												}	
									}
								else  {
									Debug.println("MembershipManager",Debug.INFO,"We are not connected to leader " + membership.zoneLeader.sphereid.readablename);
									//queue a JoinEvent for the leader
									System.out.println("Trying to join " + membership.zoneLeader.getExternal().gwString());
									sendMyEvent(new JoinEvent(membership.zoneLeader.getExternal()));
									//start a timer
									
									
								}
							}
						continue; //continue membership management
						} //end of election timeout
						
						
						//Follower duties
						if(membership.state == SphereMembership.FOLLOWER) {
							//if we're connected to our zone leader
							SphereHandle lhandle = rm.findExactHandle(membership.zoneLeader.sphereid);
							SphereHandle thandle = null;
							//PRUNE ZERO WEIGHT CONNECTIONS
							if(lhandle!=null) { //we are connected
								membership.updateRelationTime();
								membership.disconnectMembersBelowThreshold(1);
							} else { //not connected
								long membershiptime = membership.getRelationTime();
								long currtime = System.currentTimeMillis();
								if(membershiptime!=0 && ((currtime-membershiptime) > RELATIONTIMEOUT)) {
									if(membership.discover) { 
										if(Debug.on) Debug.println("MembershipManager",Debug.INFO,"Follower has no connections, going back to discovery mode");
										membership.state = SphereMembership.DISCOVERY;
										membership.resetZoneLeader();
									}
								}
								
							}
							
						}
						
						//Leader duties
						if(membership.state == SphereMembership.LEADER) {
							if(membership.members.size()!=0) {
								membership.updateRelationTime();
							} else {
								long membershiptime = membership.getRelationTime();
								long currtime = System.currentTimeMillis();
								if(membershiptime!=0 && ((currtime-membershiptime) > RELATIONTIMEOUT)) {
									if(membership.discover) {
										if(Debug.on) Debug.println("MembershipManager",Debug.INFO,"Leader has no connections, going back to discovery mode");
										membership.state = SphereMembership.DISCOVERY;
										membership.resetZoneLeader();
										
									}
								}
							}
								
							
						}
						
						
						
						
					}//end of synchronized (membership)
				}
				try { Thread.sleep(500); } catch (InterruptedException ie) { continue;}
			} else { //handle incoming events
				if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(evt, this);
				if(evt.getTypeVal() == EventType.SPHEREMANAGEMENT && evt instanceof MembershipManagementEvent) {
					
					MembershipManagementEvent mme = (MembershipManagementEvent) evt;
					if(mme.getManagementType() == MembershipManagementEvent.ZONELEADERPROPOSAL) {
						System.out.println("Sphere " +evt.eventproducer.readablename + " suggests that " + mme.getLeader().sphereid.readablename + " should be leader for " +
								mme.getMembershipID().readablename + " with bind time of " + mme.getLeaderBindTime());
						
						SphereMembership membership = getMembership(mme.getMembershipID());
						synchronized(membership) {
							if(membership.state == SphereMembership.DISCOVERY) membership.state = SphereMembership.ELECTION;	
							
							if(membership.hasZoneLeader) {
								long lastRebindTime = membership.bindTime + (System.currentTimeMillis() - membership.bindTimeRef);
								if((mme.getLeaderBindTime() > lastRebindTime) && !mme.getLeader().equals(membership.zoneLeader) && 
										sm.netif.isInSubnet(mme.getLeader().external.getGateway())) {
		
									//Check if the suggested leader is indeed in our subnet
									membership.zoneLeader = mme.getLeader();
									membership.bindTime = mme.getLeaderBindTime();
									membership.bindTimeRef = System.currentTimeMillis();
									membership.hasZoneLeader = true;
									
									System.out.println("Accepting new leader, relaying: " + membership.zoneLeader.sphereid.readablename);
									SphereHandle member = getMember(membership,evt.eventproducer);
									synchronized(membership) {
										for(int m = 0;m<membership.members.size();m++) {
											SphereHandle memberhandle = membership.members.elementAt(m);	
											if(memberhandle.equals(member)) continue;
											if(sm.netif.isInSubnet(memberhandle.external.getGateway())){
												MembershipManagementEvent memManEvent = new MembershipManagementEvent(membership.zoneLeader,membership.sphereid, membership.bindTime,MembershipManagementEvent.ZONELEADERPROPOSAL);
												if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
														memManEvent,		// analyzerEventInterface
														this, 				// sender
														memberhandle, 		// receiver
														null				// null conditionEvent
														);
												memberhandle.queueEvent(memManEvent);
											}
										}
									}
								} else if(!mme.getLeader().equals(membership.zoneLeader)) { //our leader is better
										System.out.println("Rejecting leadership suggestion, our leader " + "("+membership.zoneLeader.sphereid.readablename+") is better");
										SphereHandle member = getMember(membership,evt.eventproducer);
										//TODO: figure out why member might be null
										assert(member!=null);
										MembershipManagementEvent memManEvent = new MembershipManagementEvent(membership.zoneLeader,membership.sphereid, lastRebindTime,MembershipManagementEvent.ZONELEADERPROPOSAL);
										if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
												memManEvent,		// analyzerEventInterface
												this, 				// sender
												member, 			// receiver
												null				// null conditionEvent
												); 
										member.queueEvent(memManEvent);
								}
							} 
							
							else { //we don't have a zone leader
								long lastRebindTime = 0;
								Object val = (String) sm.ss.get("RebindTime");
								if(val!=null) {
									lastRebindTime = System.currentTimeMillis() - Long.parseLong((String) val);
									membership.hasZoneLeader = true;
									SphereHandle me = new SphereHandle();
									me.setSphereid(sm.sid);
									me.setExternal(sm.esi.getEsinet());
									membership.zoneLeader = me;
									membership.isZoneLeader = true;
									membership.bindTime = lastRebindTime;
									membership.bindTimeRef = System.currentTimeMillis();
									if((mme.getLeaderBindTime() >= (lastRebindTime)) && !mme.getLeader().equals(membership.zoneLeader)) {
										membership.zoneLeader = mme.getLeader();
										membership.bindTime = mme.getLeaderBindTime();
										membership.bindTimeRef = System.currentTimeMillis();
										membership.hasZoneLeader = true;
										System.out.println("Accepting proposal, relaying new leader: " + membership.zoneLeader.sphereid.readablename);
										SphereHandle member = getMember(membership,evt.eventproducer);
										synchronized(membership.members) {
											for(int m = 0;m<membership.members.size();m++) {
													if(membership.members.equals(member)) continue;
													MembershipManagementEvent memManEvent = new MembershipManagementEvent(membership.zoneLeader,membership.sphereid, membership.bindTime,MembershipManagementEvent.ZONELEADERPROPOSAL); 
													if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
															memManEvent,						// analyzerEventInterface
															this, 								// sender
															membership.members.elementAt(m),	// receiver
															null								// null conditionEvent
															); 
													membership.members.elementAt(m).queueEvent(memManEvent);
												}
										}
									} else if(!mme.getLeader().equals(membership.zoneLeader)) { //our leader is better
										System.out.println("Rejecting leadership suggestion, our leader is better");
										synchronized(membership.members) {
											for(int m = 0;m<membership.members.size();m++) {
												MembershipManagementEvent memManEvent = new MembershipManagementEvent(membership.zoneLeader,membership.sphereid, membership.bindTime,MembershipManagementEvent.ZONELEADERPROPOSAL); 
												if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
														memManEvent,						// analyzerEventInterface
														this, 								// sender
														membership.members.elementAt(m),	// receiver
														null								// null conditionEvent
														); 
												membership.members.elementAt(m).queueEvent(memManEvent);
											}
										}
								}
								
								}
							} //Zone Leader proposal
						}
					}
					
					
					//DOORMAN failure indicates a JoinEvent failed, either due 
					//to a socket exception, or negotiation failure
					//TODO: if negotiation failed, we need to to mark the event
					//and not retry until we can satisfy the negotiation...
					
				} else if(evt.getTypeVal() == EventType.DOORMAN && evt.getSubTypeVal() == EventSubType.FAILURE) {
					//a member has left, update appropriate contact sets
					Network extNet = ((JoinEvent) evt).getNetwork();
					SphereHandle sh = new SphereHandle(extNet);
					//TODO : what if sh.getExternal().... is null? check..
					//System.out.println("MM:" + sh);
					//System.out.println("MM:" + sh.getExternal());
					//System.out.println("MM:" + sh.getExternal().getGateway());
					if(extNet==null) {
						Debug.println("MembershipManager",Debug.WARNING," Network "+
								"is null");
						continue;
					}
					
					if(Debug.on) Debug.println("MembershipManager",Debug.INFO,"Unregistering IP " + extNet.getGateway().getHostAddress());
					assert(memberships!=null);
							
			
					for(SphereMembership membership : memberships) {
						membership.removeContact(sh);
						//rm.removeMember(membership,sh); 
					}
					
				} else if(evt.getTypeVal() == EventType.MEMBERSHIP) {
					if(evt.getSubTypeVal() == EventSubType.DISCOVERY) {
						//we found something
						NetworkMessage dp = (NetworkMessage) evt.getAttachment();
						if(sm.netif.isMyAddress(dp.getAddress())) {
							if(Debug.on) Debug.print("MembershipManager", Debug.INFO, "Heard my own beacon, dropping...");
							continue;
						}
						
						//is it in one of our relations?
						smember = getMembership(dp.getMsg());
						if(smember!=null) {
							//looks like it is...
							if(Debug.on) Debug.print("MembershipManager", Debug.INFO, "Discovered a sphere (" + smember.sphereid.readablename + ") at " + dp.getAddress());
							//now what? we can add it to the membership structure
							//and flag that there is a new known member
	
							smember.addContact(dp.getAddress(),((DiscoveryEvent) evt).getFlags());
							
							
						} else { // it's not one of our relatives
							if(Debug.on) Debug.print("MembershipManager", Debug.INFO, "Discovered a foreign sphere (" +dp.getMsg() + ") at " + dp.getAddress());
						}
						continue;
					} else if(evt.getSubTypeVal() == EventSubType.SET) { 
						//Create a new membership
						Object attach = evt.getAttachment();
						if(attach!=null) {
							memberships.add(SphereMembership.createMembership((String) attach));
							updateMemberships();
						}
					}else if(evt.getSubTypeVal() == EventSubType.UNREGISTER || evt.getSubTypeVal() == EventSubType.FAILURE) {
						//a member has left, update appropriate contact sets
						SphereHandle sh = (SphereHandle) evt.getAttachment();
						if(Debug.on) Debug.println("MembershipManager",Debug.INFO,"Unregistering IP " + sh.getExternal().getGateway().getHostAddress());
						assert(memberships!=null);
						if(sh==null) {
							Debug.println("MembershipManager",Debug.WARNING," SphereHandle "+
									"is null");
							continue;
						}
							if(sh.getExternal() ==null) {
							Debug.println("MembershipManager",Debug.WARNING," SphereHandle"+
									sh.toString()+ " does not have an external network");
							continue;
						}
								
				
						for(SphereMembership membership : memberships) {
							membership.removeContact(sh);
							rm.removeMember(membership,sh);
						}
					} else if (evt.getSubTypeVal() == EventSubType.REGISTER) {
						
						SphereHandle sh = (SphereHandle) evt.getAttachment();
						
						if(Debug.on) Debug.println("MembershipManager", Debug.WARNING,
								"Got member registration event regarding " + sh.getSphereid().readablename); 
						//we've connected with another sphere, see if they're 
						//related by some membership
	
						//possibilities
						//they are related
							
							//they are within our broadcast zone
							
							//they are not within our broadcast zone, but are "local"
						
							//they are not "local"
						
						//they are not related
	
						
						
						
						
						if(sh.sphereid == null) { 
							if(Debug.on) Debug.println("MembershipManager", Debug.WARNING,
									"Received SphereHandle does not have a sphereID");
							continue;
						}
						
						boolean added = false;
						
						if(!sm.netif.isInSubnet(sh.external.getGateway())) sh.incrementValue();
						
						for(int i = 0;i<sh.sphereid.memberships.length;i++) {
							
							//See if we know anything about the advertised 
							//memberships
							
							smember = getMembership(sh.sphereid.memberships[i]);
	
							//if we do...
							if(smember!=null) {
								
								//only add COMM handles if they actually are in our 
								//COMM contacts
								if(smember.iscomm && !sm.netif.isInSubnet(sh.external.getGateway())) {
									
									if(Debug.on) Debug.println("MembershipManager",Debug.INFO,
											"Not adding non-local member (" + sh.external.getGateway() + ") to COMM");
									continue;
								}
								
								
								/*
								if(Debug.on) Debug.println("MembershipManager",Debug.INFO, 
										"Adding " + sh.toString() + " to " + smember.toString()); 
									*/	
								//Add the membership to the SphereHandle
								sh.addMembership(smember);
								
								//if we are either the leader, or in discovery
								//increase the value of this connection
								if(	   smember.state == SphereMembership.DISCOVERY 
									|| smember.state == SphereMembership.LEADER) 
									sh.incrementValue();
								
								//Ongoing election
								else if(smember.state == SphereMembership.ELECTION) {
									sh.incrementValue();
								}
								
								else if(smember.state == SphereMembership.FOLLOWER) {
										if(smember.zoneLeader.sphereid.equals(sh.sphereid)) { 
											sh.incrementValue();
											synchronized(smember) {
												synchronized(smember.members) {
												//our leader has arrived, decrement follower value
												for(int m = 0;m<smember.members.size();m++)
													smember.members.elementAt(m).decrementValue();
										}
											}
									} //incoming is the leader
										else {
											//TODO: respond back with leader info
											//Since we'll disconnect this guy shortly
											//as it likely has zero weight
										}
								} //end of follower
								
								//add handle to membership structure
								added = true;
								smember.addMember(sh,0);
								rm.addMember(smember,sh);
								if(Debug.on) Debug.println("MembershipManager",
											  Debug.DETAIL,"Added " + sh.sphereid.readablename +
											  " to " + smember.sphereid.readablename);
								
							}
						}
											
						
						if(added) rm.addSibling(sh);
						
					}
					else continue;
				}
			}
		}
	}
	/** printMemberships
	 * print the current membership set.
	 */
	
	public void printMemberships() {
		for(SphereMembership sm : memberships) {
			System.out.println(sm.sphereid.readablename + " (" + sm.members.size() + ")");
			}
	}
	
	public void printMembership(String membership) {
		boolean isleader = false;
		for(SphereMembership sm : memberships) {
			if(membership.equals(sm.sphereid.readablename)) {
				synchronized(sm.members) {
					for(int i = 0; i<sm.members.size();i++) {
						if(sm.hasZoneLeader && sm.zoneLeader.sphereid.equals(sm.members.elementAt(i).sphereid)) isleader = true;
						System.out.println(sm.members.elementAt(i).sphereid.readablename + " ("+sm.members.elementAt(i).getExternal().getGateway().getHostAddress()+")" + (isleader ? "*" : ""));		
						if(isleader) isleader=false;
						}
				}
				
			}
		}
	}
	/** getMembership 
	 * Look at an incoming membership ID in a beacon, determine if it 
	 * potentially corresponds to one of our known memberships.
	 * 
	 * If it does, return the pertinent membership.
	 * 
	 * Otherwise, return null.
	 * 
	 * 
	 * 
	 * @param membershipID
	 * @return
	 */
	
	SphereMembership getMembership(String membershipID) {
		for(SphereMembership sm : memberships) {
			if(sm.sphereid.readablename.startsWith(membershipID)) {
					return sm;
			}
		}
		
		return null;
	}
	
	/** getMembership 
	 * Look at an incoming membership ID in a beacon, determine if it 
	 * potentially corresponds to one of our known memberships.
	 * 
	 * If it does, return the pertinent membership.
	 * 
	 * Otherwise, return null.
	 * 
	 * 
	 * 
	 * @param membershipID
	 * @return
	 */
	
	SphereMembership getMembership(SphereID membershipID) {
		for(SphereMembership sm : memberships) {
			if(sm.sphereid.readablename.equals(membershipID.readablename)) {
					return sm;
			}
		}
		
		return null;
	}
	
	
	SphereHandle getMember(SphereMembership membership, SphereID memberID) {
		SphereHandle handle = null;
		for(int i = 0;i<membership.members.size();i++) {
			handle = membership.members.elementAt(i);
			if(handle.sphereid.equals(memberID)) return handle;
		}
		return null;
	}
	/** isSibling
	 * 
	 *
	 */
	public boolean isSibling(SphereHandle sh) {
		if(sh.sphereid == null) { 
			if(Debug.on) Debug.println("MembershipManager", Debug.WARNING,
					"Received SphereHandle does not have a sphereID");
			return false;
		}
		
		for(int i = 0;i<sh.sphereid.memberships.length;i++) {
			//Look up the membership info
			SphereMembership smember = getMembership(sh.sphereid.memberships[i]);
			if(smember!=null)  
				return true;
			}	
		return false;
	}
	
	void initMemberships() {
		Vector<SphereMembership> mships = new Vector();
		FileInputStream fis;
		
		try {
			fis = new FileInputStream("PanoplyMemberships");
			ObjectInputStream ois = new ObjectInputStream(fis);
			mships = (Vector) ois.readObject();
		} catch(FileNotFoundException fnfe) {
			if(Debug.on) Debug.print("MembershipManager",Debug.INFO,
					"PanoplyMemberships not found");
		} catch (ClassNotFoundException cnfe) {
			if(Debug.on) Debug.print("MembershipManager",Debug.INFO,
					"SphereMemberships could not be parsed");
		}
		catch (IOException ie) {
			//ie.printStackTrace();
			if(Debug.on) Debug.println("MembershipManager",Debug.WARNING,
					"Error reading PanoplyMemberships -- recreating");
			File pm = new File("PanoplyMemberships");
			if(pm.exists()) {
				int i = 0;
				File nm = new File("PanoplyMemberships."+i);
				while(nm.exists()) {
					nm = new File("PanoplyMemberships."+ (++i));
				}
				pm.renameTo(nm);
				if(Debug.on) Debug.println("MembershipManager",Debug.WARNING,
				"Old Memberships file saved as " + nm.getName());
			}
		} 
		
		memberships = mships;
		if(mships.isEmpty() && !SpherePrefs.getBooleanProperty("NoComm",false)) {
			mships.add(SphereMembership.createCommMembership());
			updateMemberships();
		} else {
			for(int i = 0 ; i<memberships.size();i++)
				memberships.elementAt(i).init();
		}
		int membersize = memberships.size();
		String []membershiparray = new String[membersize];
		
		//TODO we use readable name here--want to replace with full SphereID?
		for(int i = 0;i < membersize; i++)
			membershiparray[i] = memberships.elementAt(i).sphereid.readablename;
		SphereID.getLocalSID().setMemberships(membershiparray);
		
		//Now we need to go out and create the SphereHandles
		//for our memberships. These will attach to the relatives 
		//in a given membership, as well as the actual leader when possible.
		createVirtualHandles();
	}

	public void addMembership(SphereMembership membership, boolean temporary) {
		synchronized(memberships) {
			memberships.add(membership);
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectAssociated(
					null,		// protocolID
					this,		// sourceObject
					membership, // destObject
					null		// unknown conditionEvent
					);
			updateMemberships();
		}	
	}
	
	
	public void addMembership(SphereMembership membership) {
		addMembership(membership, false);
	}
	
	public void updateMemberships() {
		try { 
			FileOutputStream fos = new FileOutputStream("PanoplyMemberships");
			ObjectOutputStream oos = new ObjectOutputStream(fos);
			oos.writeObject(memberships);
		} catch (IOException ie) {
			ie.printStackTrace();
		}
	}
	
	void createVirtualHandles() {
		for(SphereMembership membership : memberships) {
			if(Debug.on) Debug.println("MembershipManager",Debug.INFO,"Adding handle for " + membership.sphereid);
			SphereHandle sh = new SphereHandle(membership.sphereid);
			//System.out.println("Created new SphereHandle " + sh + " for id " + sh.sphereid);
			rm.addParent(sh);
		}
	}
	
	void runDiscovery(SphereMembership membership) {
		
		//tickle the Doorman with the appropriate event
		//how frequently do we send out discovery packets?
		
		//start listening for broadcast UDP packets if we're not already
		//queue a Discovery event for the DiscoveryManager
	
		DiscoveryControl dcbc = new DiscoveryControl(new EventSubType(EventSubType.START));
		dcbc.setFlags(DiscoveryControl.UDPBC);
		sendMyEvent(dcbc);
		
		//start listening for multicast UDP packets if we're not already
		//queue a Discovery event for the DiscoveryManager
	
		DiscoveryControl dcmc = new DiscoveryControl(new EventSubType(EventSubType.START));
		dcmc.setFlags(DiscoveryControl.UDPMC);
		sendMyEvent(dcmc);

		
		//start sending out our group identifier for this membership
		//queue an Advertisement event for the AdvertisementManager
		//to send a message to the UDP broadcast beacon module
		AdvertisingControl ac = new AdvertisingControl(new EventSubType(EventSubType.START));
		ac.setFlags(AdvertisingControl.UDPBC);
		ac.setGid(membership.sphereid.getReadablename());
		ac.setInterval(3500);
		ac.setRepeat(true);
		sendMyEvent(ac);

		//start sending out our group identifier for this membership
		//queue an Advertisement event for the AdvertisementManager
		//to send a message to the multicast beacon module
		
		AdvertisingControl acmc = new AdvertisingControl(new EventSubType(EventSubType.START));
		acmc.setFlags(AdvertisingControl.UDPMC);
		acmc.setGid(membership.sphereid.getReadablename());
		acmc.setInterval(3500);
		acmc.setRepeat(true);
		sendMyEvent(acmc);
		
		membership.advertising = true;
	}
	
	void stopDiscovery(SphereMembership membership) {
		
	}
	
	void runFollower() {
		//start a follower thread that listens for events from the associated
		//leader
	}
	
	void runLeader() {
		//we're running the show, so we need to figure out what we know, and
		//how to organize our peers
		// local (broadcast) discovery
		// merging through mobility
		// location sphere merging / social sphere merging
		// collect maps from followers
		// broadcasting beacons, stability information
		
		//start a leader thread
	}
	
	void runElection() {
		
	}

	@Override
	public void queueEvent(Event evt) {

		logEventQueued(evt);		// logging trace for analyzer
		eventQueue.add(evt);
		
		if(mmthread!=null) mmthread.interrupt();
	}

	@Override
	public int[] getEventInterest() {
			return new int[] { EventType.MEMBERSHIP, EventType.DOORMAN, EventType.SPHEREMANAGEMENT};
	}

	@Override
	public String[] getUserInterest() {
		// TODO Auto-generated method stub
		return null;
	}

}
