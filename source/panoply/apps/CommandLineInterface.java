package panoply.apps;

import java.io.*;

public class CommandLineInterface extends Interface {
   protected BufferedReader in;
   protected PrintStream out;

  public CommandLineInterface() {
      this(System.in, System.out);
   }

   public CommandLineInterface(InputStream in, PrintStream out) {
      this.in = new BufferedReader(new InputStreamReader(in));
      this.out = out;
  }

   private void setupThread(Thread myThread) {
      myThread.setPriority(Thread.MIN_PRIORITY);
      //PanoplyClient.dc.addDiscoveryListener(this);
      //Thread discoveryThread = new Thread(PanoplyClient.dc);
      //discoveryThread.start();
   }

    
    protected Interface runInterface() {
      setupThread(Thread.currentThread());
      try {
	  while(true) {
	      out.print("Sphere Client> ");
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
	      
	      else if(s.startsWith("connect")) {
	          String sphereaddr = s.replaceAll("connect","");

	      }
	  }
	  
      } catch(Exception e){e.printStackTrace();}		
    return this; 
    }

    
}
