package panoply.apps.smartparty;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;

public class SmartPartyUtils {


    public static void cacheAudioFile(String targetHost, String filename)
    {
        String mediaPath = "";
        Runtime rt = Runtime.getRuntime();
        Process p = null;
        try {
                p = rt.exec("scp " + filename + " root@" + targetHost + ":/mnt/");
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
	
	public static void playRemoteAudio(String songTitle, String targetHost) {
		Runtime rt = Runtime.getRuntime();
		Process p = null;
		try {
			p = rt.exec("ssh " + targetHost + " madplay " + songTitle);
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

	public static void main(String args[]) {
		System.out.println("Starting to play song " + args[0] + " at host " + args[1]);
		playRemoteAudio(args[0],args[1]);
		System.out.println("Done playing song 1");
		playRemoteAudio(args[0],args[1]);
		System.out.println("Done playing song 2");
		
	}
	
}
