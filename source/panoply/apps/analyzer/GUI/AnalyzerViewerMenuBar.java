package panoply.apps.analyzer.GUI;

import java.awt.Cursor;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;

import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;

public class AnalyzerViewerMenuBar extends JMenuBar{
	/**
	 * 
	 */
	private static final long serialVersionUID = -6369822090290704995L;
	AnalyzerViewer parentDialog;
	
	JMenu fileMenu;
	JMenuItem importLogFileMenuItem;
	JMenuItem loadProtocolMenuItem;
	JMenuItem switchToArgoMenuItem;
	
	JMenu preProcesingMenu;
	JMenuItem traceAllMenuItem;
	
	public AnalyzerViewerMenuBar(AnalyzerViewer parent){
		parentDialog = parent;
		
		MenuBarActionListener menubaractionlistener = new MenuBarActionListener();
		
		// Build the first menu.
		fileMenu = new JMenu("File");
		fileMenu.setMnemonic(KeyEvent.VK_F);
		fileMenu.getAccessibleContext().setAccessibleDescription(
		        "Import log file and protocol definition files");
		add(fileMenu);
		
		importLogFileMenuItem = new JMenuItem("Import Log", KeyEvent.VK_F3);
		importLogFileMenuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F3, 0));
		importLogFileMenuItem.getAccessibleContext().setAccessibleDescription(
		        "Importing the event execution history");
		importLogFileMenuItem.addActionListener(menubaractionlistener);
		fileMenu.add(importLogFileMenuItem);
		
		loadProtocolMenuItem = new JMenuItem("Load Protocol", KeyEvent.VK_F4);
		loadProtocolMenuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F4, 0));
		loadProtocolMenuItem.getAccessibleContext().setAccessibleDescription(
		        "Load the protocol definition file");
		loadProtocolMenuItem.addActionListener(menubaractionlistener);
		fileMenu.add(loadProtocolMenuItem);
		
		switchToArgoMenuItem = new JMenuItem("Switch to Argo", KeyEvent.VK_F10);
		switchToArgoMenuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F10, 0));
		switchToArgoMenuItem.getAccessibleContext().setAccessibleDescription(
		        "Switch to Argo Application");
		switchToArgoMenuItem.addActionListener(menubaractionlistener);
		fileMenu.add(switchToArgoMenuItem);
		
		// build the second menu
		preProcesingMenu = new JMenu("Pre-Processing");
		preProcesingMenu.setMnemonic(KeyEvent.VK_P);
		preProcesingMenu.getAccessibleContext().setAccessibleDescription(
        		"Pre-procesing the data");
		add(preProcesingMenu);
		
		traceAllMenuItem = new JMenuItem("Trace All", KeyEvent.VK_F5);
		traceAllMenuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0));
		traceAllMenuItem.getAccessibleContext().setAccessibleDescription(
		        "Traceback all events and setup the causual links");
		traceAllMenuItem.addActionListener(menubaractionlistener);
		preProcesingMenu.add(traceAllMenuItem);
	}
	
	public void enableTraceAllMenuItem(boolean flag){
		traceAllMenuItem.setEnabled(flag);
	}
	
	public class MenuBarActionListener implements ActionListener{

		/* (non-Javadoc)
		 * @see java.awt.event.ActionListener#actionPerformed(java.awt.event.ActionEvent)
		 */
		public void actionPerformed(ActionEvent e) {
			// set busy cursor
			Cursor oldCursor = getCursor();				
			setCursor(new Cursor(Cursor.WAIT_CURSOR));
			
			if (e.getSource()==importLogFileMenuItem){
				parentDialog.importLog();
			} else if (e.getSource()==loadProtocolMenuItem){
				parentDialog.loadSpecFile();				
			} else if (e.getSource()==switchToArgoMenuItem){
				parentDialog.commandToArgoAppToFront();				
			} else if (e.getSource()==traceAllMenuItem){	
				parentDialog.traceAllEvent();
				enableTraceAllMenuItem(false);				
			}
			
			// normal cursor
			setCursor(oldCursor);			
		}
	}
}
