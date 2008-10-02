package panoply.apps.smartparty;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;



public class SmartPartyUtils {
	static String lock = new String("mylock");

    public static void cacheAudioFile(String targetHost, String filename, boolean first)
    { 
		synchronized(lock) {
        String mediaPath = "";
        Runtime rt = Runtime.getRuntime();
        Process p = null;
        try {
				if(first)
					p = rt.exec(new String[]{"scp","-c","arcfour",filename,targetHost + ":/mnt/"});
				else
					p = rt.exec(new String[]{"scp", "-c", "3des", filename, targetHost + ":/mnt/"});
                p.waitFor();
                InputStream is = p.getInputStream();
                BufferedReader br = new BufferedReader(new InputStreamReader(is));
                while(br.ready())
                    System.out.println(targetHost + ": " + br.readLine());
            } catch (InterruptedException e) {
            
                e.printStackTrace();
            } catch (IOException e) {
            
                e.printStackTrace();
            }
		}
    }
	
	public static void playRemoteAudio(String songTitle, String targetHost) {
		Runtime rt = Runtime.getRuntime();
		Process p = null;
		try {
			p = rt.exec(new String[]{"ssh",targetHost,"madplay", "\"/mnt/" + songTitle+"\""});
				p.waitFor();
				InputStream is = p.getInputStream();
				BufferedReader br = new BufferedReader(new InputStreamReader(is));
				while(br.ready())
					System.out.println(targetHost + ": " + br.readLine());
			} catch (InterruptedException e) {
			
				e.printStackTrace();
			} catch (IOException e) {
			
				e.printStackTrace();
			}
		
		
	}

    public static void playAudioOverNFS(String songTitle, String targetHost) {
        Runtime rt = Runtime.getRuntime();
        Process p = null;
        try {
            p = rt.exec(new String[]{"ssh",targetHost,"madplay", "\"/mnt/orpheus_media/" + songTitle+"\""});
                p.waitFor();
                InputStream is = p.getInputStream();
                BufferedReader br = new BufferedReader(new InputStreamReader(is));
                while(br.ready())
                    System.out.println(targetHost+": " + br.readLine());
            } catch (InterruptedException e) {
            
                e.printStackTrace();
            } catch (IOException e) {
            
                e.printStackTrace();
            }
        
        
    }

	public static void fadeOutAudio(String targetHost) {
		final String host = targetHost; 
		new Thread("FadeOutAudio") {
			public void run() {
				Runtime rt = Runtime.getRuntime();
				Process p;
				try {
				p = rt.exec(new String[]{"ssh",host,"/mnt/fadeOut"});
	                p.waitFor();
	                InputStream is = p.getInputStream();
	                BufferedReader br = new BufferedReader(new InputStreamReader(is));
	                while(br.ready())
	                    System.out.println(host+": " + br.readLine());
	            } catch (Exception e) {
	     			e.printStackTrace();
				}
			}}.start();	
		
	}
	public static void fadeOutAudioNFS(String targetHost) {
		final String host = targetHost; 
		new Thread("FadeOutAudio") {
			public void run() {
				Runtime rt = Runtime.getRuntime();
				
				try {
					Process p =rt.exec("touch media/fade");
					p.waitFor();
				} catch (IOException e) {
					e.printStackTrace();
				} catch (InterruptedException ie) {
					ie.printStackTrace();
				}
			}}.start();	
		
	}
	
	public static void main(String args[]) {
		System.out.println("Starting to play song " + args[0] + " at host " + args[1]);
		cacheAudioFile(args[1],args[0],true);
		playRemoteAudio(args[0],args[1]);
		
	}
	
}
