package panoply.apps.analyzer.GUI;

import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.awt.event.*;

/**
/**
 * @author Nam Nguyen
 *
 */
public class EventTracePanel extends EventTreePanel{

	/**
	 * 
	 */
	private static final long serialVersionUID = 8230620227442003357L;

	public EventTracePanel(AnalyzerViewer parentdialog) {
		super(parentdialog);
		/*
		setLayout(new FlowLayout(FlowLayout.LEFT, 0, 0));
		setOpaque(false);
		JLabel label = new JLabel("ljlj");
		add(label);
        //add more space between the label and the button
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 5));
        */
        //add more space to the top of the component
        // setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
	}    
}
