package panoply.apps.analyzer.GUI;

import javax.swing.*;
import javax.swing.event.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.*;

import analyzer.event.*;
import analyzer.utils.ToStringWrapper;
import panoply.apps.analyzer.*;
import analyzer.log.*;

/**
 * @author Nam Nguyen
 * 
 * Panel to diplay tree of events
 *
 */
public class EventTreePanel extends JPanel implements ActionListener{
	public static final String EMPTY_EVENT_ROOT_NODE = "0 event";
	JTree eventTree = null;
	AnalyzerViewer parentDialog = null;		// back pointer to the parent dialog

	public EventTreePanel(AnalyzerViewer parentdialog) {         
		super(new FlowLayout(FlowLayout.RIGHT, 0, 0)); 
		JButton button = new TabButton();
        add(button);
        
        
		// super(new GridLayout(1, 1));
		parentDialog = parentdialog;
		
		eventTree = new JTree(new DefaultTreeModel(
				new DefaultMutableTreeNode(EMPTY_EVENT_ROOT_NODE)));
		JScrollPane eventTreeScrollPane = new JScrollPane(eventTree,
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		eventTreeScrollPane.setSize(parentDialog.getStatTabbedPane().getWidth()-40, parentDialog.getStatTabbedPane().getHeight()-40);
		add(eventTreeScrollPane);
		eventTree.addTreeSelectionListener(new EventTreeSelectionListener());
	}
	
	void eventTreeSelectionChanged(TreePath treepath){
		DefaultMutableTreeNode node = (DefaultMutableTreeNode) treepath.getLastPathComponent();
		if (node==null) return;
		if (node.isLeaf()) {
			ToStringWrapper wrapper = (ToStringWrapper) node.getUserObject();
			if (wrapper==null) return;
			AnalyzerEvent anaevent = (AnalyzerEvent) wrapper.getActualObject();
			if (anaevent == null) return;
			if (parentDialog!=null) {
				parentDialog.printStatus("["+anaevent.getEventLongTitle()+"] ");
				parentDialog.printlnStatus(anaevent.toLogString());
			}
			parentDialog.printlnStatus();					
		}
	}
	
	public void actionPerformed(ActionEvent e) {
		if ((eventTree==null) || (eventTree.getSelectionPath()==null)) return;
		DefaultMutableTreeNode node = (DefaultMutableTreeNode) eventTree.getSelectionPath().getLastPathComponent();
		if (node==null) return;
		if (node.isLeaf()) {
			ToStringWrapper wrapper = (ToStringWrapper) node.getUserObject();
			if (wrapper==null) return;
			PanoplyAnalyzerEvent anaevent = (PanoplyAnalyzerEvent) wrapper.getActualObject();
			if (anaevent == null) return;
			if (AnalyzerViewer.TRACE_EVENT_CMD.equals(e.getActionCommand())) {
				parentDialog.traceEvent(anaevent);
			}					
		}
	}
	
	public class EventTreeSelectionListener implements TreeSelectionListener{
		public void valueChanged(TreeSelectionEvent e){
			if (e.getSource() == eventTree) {
				eventTreeSelectionChanged(e.getPath());
			}
		}	// void valueChanged
	}  // public class
	

	
	private class TabButton extends JButton implements ActionListener {
        public TabButton() {
            int size = 17;
            setPreferredSize(new Dimension(size, size));
            setToolTipText("close this tab");
            //Make the button looks the same for all Laf's
            setUI(new BasicButtonUI());
            //Make it transparent
            setContentAreaFilled(false);
            //No need to be focusable
            setFocusable(false);
            setBorder(BorderFactory.createEtchedBorder());
            setBorderPainted(false);
            //Making nice rollover effect
            //we use the same listener for all buttons
            addMouseListener(buttonMouseListener);
            setRolloverEnabled(true);
            //Close the proper tab by clicking the button
            addActionListener(this);            
        }

        public void actionPerformed(ActionEvent e) {
            int i = parentDialog.getStatTabbedPane().indexOfComponent(EventTreePanel.this);
            if (i != -1) {
            	parentDialog.getStatTabbedPane().remove(i);
            }
        }

        //we don't want to update UI for this button
        public void updateUI() {
        }

        //paint the cross
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            //shift the image for pressed buttons
            if (getModel().isPressed()) {
                g2.translate(1, 1);
            } 
            g2.setStroke(new BasicStroke(2));
            g2.setColor(Color.BLACK);
            if (getModel().isRollover()) {
                g2.setColor(Color.MAGENTA);
            }            
            int delta = 6;
            g2.drawLine(delta, delta, getWidth() - delta - 1, getHeight() - delta - 1);
            g2.drawLine(getWidth() - delta - 1, delta, delta, getHeight() - delta - 1);
            g2.dispose();
        }
    }

    private final static MouseListener buttonMouseListener = new MouseAdapter() {
        public void mouseEntered(MouseEvent e) {
            Component component = e.getComponent();
            if (component instanceof AbstractButton) {
                AbstractButton button = (AbstractButton) component;
                button.setBorderPainted(true);
            }
        }

        public void mouseExited(MouseEvent e) {
            Component component = e.getComponent();
            if (component instanceof AbstractButton) {
                AbstractButton button = (AbstractButton) component;
                button.setBorderPainted(false);
            }
        }
    };
}
