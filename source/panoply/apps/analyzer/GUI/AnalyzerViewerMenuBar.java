package panoply.apps.analyzer.GUI;

import java.awt.Cursor;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.beans.PropertyVetoException;
import java.util.HashMap;
import java.util.Vector;

import javax.swing.JInternalFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;

import analyzer.protocoldef.UICommand;

public class AnalyzerViewerMenuBar extends JMenuBar{
	/**
	 * 
	 */
	private static final long serialVersionUID = -6369822090290704995L;
	AnalyzerViewer parentDialog;
	MenuBarActionListener menubaractionlistener;
	JMenu fileMenu;
	JMenuItem importLogFileMenuItem;
	JMenuItem loadProtocolMenuItem;
	JMenuItem switchToArgoMenuItem;
	
	JMenu preProcesingMenu;
	JMenuItem traceAllMenuItem;
	
	JMenu viewMenu;
	JMenuItem viewAllTransitionMI;
	
	JMenu windowMenu;
	HashMap<JMenuItem, JInternalFrame> internalFrameForMenuItem;
	HashMap<JInternalFrame, JMenuItem> menuItemForInternalFrame;

	
	public AnalyzerViewerMenuBar(AnalyzerViewer parent){
		parentDialog = parent;
		
		menubaractionlistener = new MenuBarActionListener();
		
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
		
		// third menu
		viewMenu = new JMenu("View");
		add(viewMenu);
		
		viewAllTransitionMI = new JMenuItem("View All P-Event", KeyEvent.VK_F5);
		viewAllTransitionMI.getAccessibleContext().setAccessibleDescription(
		        "View all protocol events");
		viewAllTransitionMI.addActionListener(menubaractionlistener);
		viewMenu.add(viewAllTransitionMI);
		
		
		// forth menu
		windowMenu = new JMenu("Window");
		windowMenu.setMnemonic(KeyEvent.VK_W);
		add(windowMenu);
		internalFrameForMenuItem = new HashMap<JMenuItem, JInternalFrame>();
		menuItemForInternalFrame = new HashMap<JInternalFrame, JMenuItem>();
	}
	
	public void enableTraceAllMenuItem(boolean flag){
		traceAllMenuItem.setEnabled(flag);
	}
	
	public void resetWindowMenu(){
		windowMenu.removeAll();
		internalFrameForMenuItem.clear();
		menuItemForInternalFrame.clear();
	}
	
	public void addInternalFrame(JInternalFrame frame){
		JMenuItem menuitem = new JMenuItem(frame.getTitle());
		menuitem.addActionListener(menubaractionlistener);
		windowMenu.add(menuitem);
		internalFrameForMenuItem.put(menuitem, frame);
		menuItemForInternalFrame.put(frame, menuitem);
	}
	
	public void removeInternalFrame(JInternalFrame frame){
		JMenuItem menuitem = menuItemForInternalFrame.get(frame);
		if (menuitem!=null){
			windowMenu.remove(menuitem);
			internalFrameForMenuItem.remove(menuitem);
			menuItemForInternalFrame.remove(menuitem);
		}
	}
	
	public class MenuBarActionListener implements ActionListener{

		/* (non-Javadoc)
		 * @see java.awt.event.ActionListener#actionPerformed(java.awt.event.ActionEvent)
		 */
		public void actionPerformed(ActionEvent e) {
			// set busy cursor
			Cursor oldCursor = parentDialog.getCursor();				
			parentDialog.setCursor(new Cursor(Cursor.WAIT_CURSOR));
			
			if (e.getSource()==importLogFileMenuItem){
				parentDialog.importLog();
			} else if (e.getSource()==loadProtocolMenuItem){
				parentDialog.loadSpecFile();				
			} else if (e.getSource()==switchToArgoMenuItem){
				UICommand uicmd = new UICommand(UICommand.APP_TO_FRONT, null);
				parentDialog.sendCommandToArgo(uicmd);				
			} else if (e.getSource()==traceAllMenuItem){	
				parentDialog.traceAllEvent();
				enableTraceAllMenuItem(false);
			} else if (e.getSource()==viewAllTransitionMI){
				parentDialog.displayAllTransitions();
			} else {				
				JInternalFrame internalframe = internalFrameForMenuItem.get(e.getSource());
				if (internalframe!=null){
					internalframe.moveToFront();
					try {
						internalframe.setSelected(true);
					} catch (PropertyVetoException e1) {
						// TODO Auto-generated catch block
						e1.printStackTrace();
					}
				}
			}
			// normal cursor
			parentDialog.setCursor(oldCursor);			
		}
	}
}
