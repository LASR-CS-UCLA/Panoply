package analyzer.gui.internalframe;

import javax.swing.JInternalFrame;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

public class MessageInternalFrame extends JInternalFrame{
	JTextArea messageTextArea;
	public MessageInternalFrame(){
		super("Message",
				true,	// resizable
				false,	// closable
				true,	// maximizable
				true	// iconifiable
				);
		
		messageTextArea = new JTextArea();
		messageTextArea.setEditable(false);
		messageTextArea.setName("Description");
		messageTextArea.setText("");
		messageTextArea.setLineWrap(true);
		messageTextArea.setWrapStyleWord(true);
        JScrollPane areaScrollPane = new JScrollPane(messageTextArea);
        areaScrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        /*
        areaScrollPane.setBounds(infoTabbedPane.getX(),
        		infoTabbedPane.getY() + infoTabbedPane.getHeight()+30, 500, 400);
        areaScrollPane.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                                BorderFactory.createTitledBorder("Status"),
                                BorderFactory.createEmptyBorder(5,5,5,5)),
                areaScrollPane.getBorder()));
			
		*/
        add(areaScrollPane);
        setSize(500,400);
	}
	
	public JTextArea getMessageTextArea(){
		return messageTextArea;
	}
}
