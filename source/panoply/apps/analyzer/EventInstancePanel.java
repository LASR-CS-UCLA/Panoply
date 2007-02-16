package panoply.apps.analyzer;

import javax.swing.*;
import javax.swing.event.*;
import javax.swing.tree.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import java.awt.*;
import java.util.*;
import analyzer.*;
import analyzer.event.*;
import analyzer.utils.ToStringWrapper;


/**
 * @author Nam Nguyen
 * 
 * Display events by log files
 *
 */
public class EventInstancePanel  extends JPanel{

	/**
	 * 
	 */
	private static final long serialVersionUID = 6081317478015322106L;
	public static final String EMPTY_EVENT_TYPE_ROOT_NODE = "0 event";
	long totalEventNumber = 0;
	JTree eventTypeTree = null;
}
