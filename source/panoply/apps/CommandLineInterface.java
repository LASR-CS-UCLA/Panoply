/*
 * Copyright (c) 2001 The Regents of the University of California.
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 * 1. Redistributions of source code must retain the above copyright
 *    notice, this list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright
 *    notice, this list of conditions and the following disclaimer in the
 *    documentation and/or other materials provided with the distribution.
 * 3. All advertising materials mentioning features or use of this software
 *    must display the following acknowledgement:
 *      This product includes software developed by the University of
 *      California, Los Angeles and its contributors.
 * 4. Neither the name of the University nor the names of its contributors
 *    may be used to endorse or promote products derived from this software
 *    without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE REGENTS AND CONTRIBUTORS ``AS IS'' AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED.  IN NO EVENT SHALL THE REGENTS OR CONTRIBUTORS BE LIABLE
 * FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
 * DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS
 * OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION)
 * HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT
 * LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY
 * OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF
 * SUCH DAMAGE.
 */

package panoply.iface;

import java.io.*;
import java.util.*;

import panoply.client.*;
import panoply.discovery.*;

public class CommandLineInterface extends Interface implements EventListener {
   protected BufferedReader in;
   protected PrintStream out;

  public CommandLineInterface() {
      this(System.in, System.out);
   }

   public CommandLineInterface(InputStream in, PrintStream out) {
      this.in = new BufferedReader(new InputStreamReader(in));
      this.out = out;
      System.out.println("CLI initialized."); 
  }

   private void setupThread(Thread myThread) {
      myThread.setPriority(Thread.MIN_PRIORITY);
      PanoplyClient.dc.addDiscoveryListener(this);
      Thread discoveryThread = new Thread(PanoplyClient.dc);
      discoveryThread.start();
   }

    
    protected Interface runInterface() {
      setupThread(Thread.currentThread());
      try {
	  while(true) {
	      out.print("Panoply-Client> ");
	      out.flush();
	      String s = in.readLine();
	      if (s.equals("shutdown")) System.exit(0);
	      
	      else if (s.equals("threads")) {
		  
		  Thread[] tarray = new Thread[100];
		  int numThreads = Thread.enumerate(tarray);
		 
		  for (int i=0; i<numThreads; i++) {
		      out.println(">>>>> " + tarray[i].toString());
		  }
	      }
	 } 
	  
      } catch(Exception e){e.printStackTrace();}		
    return this; 
    }
    public void handleDiscoveryEvent(DiscoveryMessage dm)
        {
                try {
                        Vector allSeenSpheres = dm.get();
                        //
                        // Update local info about what networks are available
                        // currently.
                        //
                        for (int i = 0; i < allSeenSpheres.size(); i++) {
                            out.println("PanoplyClient available network: " +                                                                                
                                               allSeenSpheres.elementAt(i));
                        }
                        //
                        // Set which networks we are connected to... probably get this
                        // from some local information somewhere
                        //
                        Vector v = new Vector();
                        v.add("panapoly:MYUUIDGOESHERE"); // fake connection
                        dm.set(v);
                }
                catch (Exception e) {
                        e.printStackTrace();
                }
        }


}
