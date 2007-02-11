package panoply.apps;

import java.applet.Applet;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.MediaTracker;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.awt.image.ImageObserver;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.event.MouseInputListener;

import java.awt.Canvas;

import panoply.event.Event;
import panoply.event.EventSubType;
import panoply.event.LocationEvent;
import panoply.sphere.SphereApp;
import panoply.sphere.SpherePrefs;

public class LocationDebugger  extends SphereApp implements Runnable {
	JPanel mainpanel;
	JFrame frame;
	Container contentpane;
	Toolkit toolkit;
	Image uclaimage;
	Graphics imagegraphics;
	DisplayCanvas canvas;
	Float xscale, yscale;
	boolean gotdim = false;
	
	
	public LocationDebugger(String args[]) {
		super();
		initialize(this);
        setAppName("LocationDebugger");
		xscale = new Float(1.0);
		yscale = new Float(1.0);
		JFrame.setDefaultLookAndFeelDecorated(true);
		frame = new JFrame("LocationDebugger");
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		contentpane = frame.getContentPane();
		canvas = new DisplayCanvas(xscale, yscale);
		canvas.display = true;
		
		contentpane.add(canvas);
		
		frame.pack();
		frame.setResizable(true);
		frame.setVisible(true);
		canvas.addMouseListener(new MouseInputListener() {
			int coords[] = new int[] { 471, 487, 492, 499, 486, 524, 492, 533, 496, 491, 508, 501, 667, 373, 694, 395, 470, 201, 515, 208, 550, 506, 570, 525, 542, 174, 601, 185, 547, 233, 594, 288 };
			String locs[] = new String[] { "LASR", "Kleinrock", "BoelterGarden",
										"InvertedFountain","Janss", 
										"BombShelter","Royce","Powell"};
			String nets[] = new String[] { "panoply", "UCLAWLAN", "UCLAWLAN",
											"UCLAWLAN", "UCLAWLAN", "UCLAWLAN",
											"UCLAWLAN", "UCLAWLAN"};
			
			public void mouseClicked(MouseEvent me) {
				xscale = canvas.getXscale();
				yscale = canvas.getYscale();
				
				boolean foundLocation = false;
				for(int i = 0; i<coords.length;i+=4) {
					if(me.getX() >= coords[i]*xscale && me.getX() <= coords[i+2]*xscale)
						if(me.getY() >= coords[i+1]*yscale && me.getY() <= coords[i+3]*yscale) {
							
					        sendMyEventAndFlush (new LocationEvent(EventSubType.UPDATE,new String[] {locs[i/4], nets[i/4],null,null}));
					        foundLocation = true;
                        }
				}
                if(!foundLocation)
                    sendMyEventAndFlush (new LocationEvent(EventSubType.UPDATE,new String[] {"TheVoid", "foo",null,null}));
			}

			public void mousePressed(MouseEvent e) {
				// TODO Auto-generated method stub
				
			}

			public void mouseReleased(MouseEvent e) {
				// TODO Auto-generated method stub
				
			}

			public void mouseEntered(MouseEvent e) {
				// TODO Auto-generated method stub
				
			}

			public void mouseExited(MouseEvent e) {
				// TODO Auto-generated method stub
				
			}

			public void mouseDragged(MouseEvent e) {
				// TODO Auto-generated method stub
				
			}

			public void mouseMoved(MouseEvent e) {
				// TODO Auto-generated method stub
				
			}
		
		
		});
	}

	public void run() {
	}

	/**
	 * @param args
	 */
	public static void main(String[] args) {
		// TODO Auto-generated method stub
		LocationDebugger ld = new LocationDebugger(args);
		Thread t = new Thread(ld);
		t.start();
	}

	//@Override
	public void queueEvent(Event evt) {
		// TODO Auto-generated method stub

	}
	

}


class WindowEventHandler extends WindowAdapter {
	JFrame frame;
	public WindowEventHandler(JFrame frame) {
		super();
		this.frame = frame;	
	}
  public void windowClosing(WindowEvent e) {
    System.exit(0);
  }
  public void windowStateChanged(WindowEvent e) {
	  
  }
  public void windowActivated(WindowEvent e) {
	  
	  frame.repaint();
  }
  public void windowDeactivated(WindowEvent e) {
	  
	  
  }

  
}

class DisplayCanvas extends Canvas {
	  boolean display = true;

	  boolean clear = false;

	  boolean buffered = true;
	  int coords[] = new int[] { 471, 487, 492, 499, 486, 524, 492, 533, 496, 491, 508, 501, 667, 373, 694, 395, 470, 201, 515, 208, 550, 506, 570, 525, 542, 174, 601, 185, 547, 233, 594, 288 };
	  Float xscale, yscale = null;
	  Image displayImage; 
	  DisplayCanvas(Float xscale, Float yscale) {
		this.xscale = xscale;
		this.yscale = yscale;
	    displayImage = Toolkit.getDefaultToolkit().getImage(SpherePrefs.getProperty("HomeDirectory")+"/resources/uclacentralmap.gif");
		//displayImage = Toolkit.getDefaultToolkit().getImage("resources/uclacentralmap.gif");

	    MediaTracker mt = new MediaTracker(this);
	    mt.addImage(displayImage, 1);
	    try {
	      mt.waitForAll();
	    } catch (Exception e) {
	      System.out.println("Exception while loading.");
	    }

	    if (displayImage.getWidth(this) == -1) {
	      System.out.println("No *.jpg file");
	      System.exit(0);
	    }
	    setBackground(Color.white);
	    setSize(displayImage.getWidth(this), displayImage.getHeight(this));
		//setMinimumSize(new Dimension(0,0));
	  }
	  
	  Float getXscale() {
		  return xscale; 
	  }
	  
	  Float getYscale() {
		  return yscale; 
	  }
	  
	  
	  
	  public void paint(Graphics g) {
		Graphics2D g2D = (Graphics2D) g;
		//Graphics g2D = g;
	    if (display) {
	      if (buffered) {
	        BufferedImage bi = (BufferedImage) createImage(getWidth(),
	            getHeight());
			
			xscale = ((float) getWidth())/displayImage.getWidth(this);
			yscale = ((float) getHeight())/displayImage.getHeight(this);
			
	        // Draw into the memory buffer.
	        bi.createGraphics().drawImage(displayImage, 0, 0, getWidth(), getHeight(), this);
	        
			Graphics2D big2D = (Graphics2D) bi.createGraphics();
			//Graphics big2D = bi.createGraphics();
			for(int i = 0;i<coords.length;i+=4) {
				
				Composite orig = big2D.getComposite();
				Rectangle newRect = 
				new Rectangle((int) (coords[i]*xscale), (int) (coords[i+1]*yscale), (int) ((coords[i+2] - coords[i])*xscale), (int) ((coords[i+3]-coords[i+1])*yscale));
				big2D.setComposite(makeComposite((float) 0.7));
				big2D.setPaint(Color.RED);
				big2D.fill(newRect);				
			}
			
			
	        // Draw the buffered Image on to the screen
	        g2D.drawImage(bi, 0, 0, this);
	      }
	      // This block of code draws the texture directly onto the screen.
	      else if (!buffered) {
	        for (int i = 0; i < getWidth(); i = i + displayImage.getWidth(this)) {
	          for (int j = 0; j < getHeight(); j = j + displayImage.getHeight(this)) {
	            g2D.drawImage(displayImage, i, j, this);
	          }
	        }
	      }
	    }else if (clear) {
	      g2D.setColor(Color.white);
	      g2D.clearRect(0, 0, getWidth(), getHeight());
	      clear = false;
	    }
	  }
		 private AlphaComposite makeComposite(float alpha) {
			    int type = AlphaComposite.SRC_OVER;
			    return(AlphaComposite.getInstance(type, alpha));
			  }
	  
	}