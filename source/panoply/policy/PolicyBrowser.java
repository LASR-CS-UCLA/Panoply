/**
 * 
 */
package panoply.policy;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.IOException;
import java.util.Hashtable;
import java.util.Vector;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.event.ChangeEvent;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;

import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.PolicyEvent;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereID;
import panoply.sphere.SpherePrefs;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;

/**
 * @author vrama
 *
 */
public class PolicyBrowser extends SphereApp implements Runnable {

    JFrame frame = new JFrame("Policy Browser");
    JFrame jpm = new JFrame("Save");
    JTable policies;
    DefaultTableModel dtm = new DefaultTableModel() {
        public boolean isCellEditable(int row, int column)
        {
            PolicyTableCellRenderer ptcr = (PolicyTableCellRenderer) policies.getCellRenderer(row,column);
            Component cell = ptcr.getTableCellRendererComponent(policies,policies.getValueAt(row,column),
                    false,false,row,column);
            if(cell.getBackground().equals(Color.LIGHT_GRAY))
                return false;
            else
                return true;
        }
    };
    boolean append = false;
    Vector currPolList = new Vector(0,1);
    Vector origPolList = new Vector(0,1);
    PolicyBrowser ref = this;
    static Hashtable modifiableMap = new Hashtable();

    class PolicyTableCellRenderer extends DefaultTableCellRenderer 
    {
        public PolicyTableCellRenderer()
        {
            super();
        }
        
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) 
        {
            Component cell = super.getTableCellRendererComponent(table,value,isSelected,hasFocus,row,column);
            String pol = value.toString();
            if(column == 0)
                pol = pol + " :- " + table.getValueAt(row,2);
            else if(column == 1)
                pol = table.getValueAt(row,0) + " :- " + table.getValueAt(row,2);
            else if(column == 2)
                pol = table.getValueAt(row,0) + " :- " + pol;
            if(table.getValueAt(row,1).equals("") && table.getValueAt(row,1).equals(""))
                pol = table.getValueAt(row,0).toString();
            Object mmap = PolicyBrowser.modifiableMap.get(pol);
            boolean cond = false;
            if(mmap != null)
                cond = (Boolean) mmap;
            if(cond)
                cell.setBackground(Color.LIGHT_GRAY);
            else
            {
                if(isSelected)
                {
                    super.setForeground(table.getSelectionForeground());
                    super.setBackground(table.getSelectionBackground());
                }
                else
                    cell.setBackground(Color.WHITE);
            }
            return cell;
        }
    }
    
    public PolicyBrowser() {
        super();
        init();
        setupUI();

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
    }

    public PolicyBrowser(Vector plist) {
        super();
        init();
        setupUI();
        updateConsole(plist);
        origPolList = (Vector) ((Vector) plist.elementAt(0)).clone();
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
    }

    /**
     * @param args
     */
    public PolicyBrowser(String[] args) {
        super();
        init();
        setupUI();
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
    }

    private void init()
    {
        setAppName(getAppName());
        initialize(this);
        // register for policy events
        Event evt = new Event();
        evt.eventproducer = new SphereID(getAppName());
        evt.setType(EventType.EVENT);
        evt.setSubType(EventSubType.REGISTER);
        evt.setAttachment(EventMatcher.createEventMatcher(new int[] {EventType.POLICY}, null));
        sendMyEvent (evt);
    }
    
    private void setupUI()
    {
        JFrame.setDefaultLookAndFeelDecorated(true);
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowListener() {
            public void windowClosing(WindowEvent e)
            {
                jpm.addWindowListener(new WindowListener() {
                    public void windowOpened(WindowEvent e) {}
                    public void windowClosing(WindowEvent e) {}
                    public void windowClosed(WindowEvent e) {
                        frame.setVisible(false);                // Equivalent to "Cancel"
                        announceClosing();
                        shutdownSphere();
                    }
                    public void windowIconified(WindowEvent e) {}
                    public void windowDeiconified(WindowEvent e) {}
                    public void windowActivated(WindowEvent e) {}
                    public void windowDeactivated(WindowEvent e) {}
                });
                JLabel jl = new JLabel("Save changes to database ?"); 
                JButton ok = new JButton("OK");
                ok.addMouseListener(new MouseAdapter() {
                   public void mouseClicked(MouseEvent me)
                   {
                       commitChanges();                         // Equivalent to "Update"
                       jpm.setVisible(false);
                       frame.setVisible(false);
                       announceClosing();
                       shutdownSphere();
                   }
                });
                JButton cancel = new JButton("Cancel");
                cancel.addMouseListener(new MouseAdapter() {
                    public void mouseClicked(MouseEvent me)
                    {
                        jpm.setVisible(false);
                        frame.setVisible(false);
                        announceClosing();
                        shutdownSphere();
                    }
                 });
                jpm.setLayout(new BorderLayout());
                JPanel top = new JPanel();
                top.add(jl);
                jpm.add(top,BorderLayout.CENTER);
                JPanel bot = new JPanel();
                bot.add(ok);
                bot.add(cancel);
                jpm.add(bot,BorderLayout.PAGE_END);
                jpm.pack();
                int posX = (frame.getHeight() - 100)/2 + frame.getX();
                int posY = (frame.getWidth() - 200)/2 + frame.getY();
                jpm.setBounds(posX, posY, 200, 100);
                jpm.setVisible(true);
            }
            public void windowClosed(WindowEvent e) {}
            public void windowIconified(WindowEvent e) {}
            public void windowDeiconified(WindowEvent e) {}
            public void windowOpened(WindowEvent e) {}
            public void windowActivated(WindowEvent e) {}
            public void windowDeactivated(WindowEvent e) {}
        });
        
        JPanel list = new JPanel();
        list.setLayout(new BorderLayout());
        list.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        list.setOpaque(true);
        list.setPreferredSize(new Dimension(700,400));
        //list.setSize(new Dimension(700,400));
        dtm.addColumn("Policy Goal");
        dtm.addColumn("");
        dtm.addColumn("Policy Conditions");
        policies = new JTable(dtm) {
            public void editingStopped(ChangeEvent ce)
            {
                super.editingStopped(ce);
                ref.updateIfs();
            }
            public void editingCanceled(ChangeEvent ce)
            {
                super.editingCanceled(ce);
                ref.updateIfs();
            }
        };
        PolicyTableCellRenderer renderer = new PolicyTableCellRenderer();
        try{
            policies.setDefaultRenderer(Class.forName("java.lang.Object"), renderer);
        } catch(ClassNotFoundException cnfe) {cnfe.printStackTrace();}
        policies.getColumn("Policy Goal").setMinWidth(0);
        policies.getColumn("").setMaxWidth(0);
        policies.getColumn("Policy Conditions").setMinWidth(0);
        //policies.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        policies.setColumnSelectionAllowed(true);
        policies.setRowSelectionAllowed(true);
        JScrollPane jsp = new JScrollPane(policies,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        list.add(jsp);
        
        JPanel action = new JPanel(true);
        //action.setPreferredSize(new Dimension(700,80));
        JButton refresh = new JButton("Refresh");
        refresh.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me) {
                sendMyEvent (new PolicyEvent(new EventSubType(EventSubType.REQUEST)));
            }
        });
        JButton update = new JButton("Update");
        update.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                commitChanges();
            }
        });
        JButton sexit = new JButton("Save and exit");
        sexit.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                commitChanges();
                frame.setVisible(false);
                announceClosing();
                shutdownSphere();
            }
        });
        JButton exit = new JButton("Exit without saving");
        exit.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                frame.setVisible(false);
                announceClosing();
                shutdownSphere();
            }
        });

        JButton add = new JButton("Add");
        add.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                Object[] row = {"","",""};
                dtm.addRow(row);
                policies.requestFocus();
                policies.changeSelection(dtm.getRowCount()-1,0,false,false);
                policies.editCellAt(dtm.getRowCount()-1,0);
            }
        });
        JButton remove = new JButton("Remove");
        remove.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                int[] row = policies.getSelectedRows();
                int[] col = policies.getSelectedColumns();
                for(int i=0;i<row.length;i++)
                    for(int j=0;j<col.length;j++)
                    {
                        PolicyTableCellRenderer ptcr = (PolicyTableCellRenderer) policies.getCellRenderer(row[i],col[j]);
                        Component cell = null;
                        boolean cellcond = false;
                        if(ptcr != null)
                        {
                            cell = ptcr.getTableCellRendererComponent(policies,policies.getValueAt(row[i],col[j]).toString(),
                                false,false,row[i],col[j]);
                            cellcond = cell.getBackground().equals(Color.LIGHT_GRAY);
                        }
                        if(!cellcond)
                            policies.setValueAt("",row[i],col[j]);
                    }
                int rcount = 0;
                while(rcount<dtm.getRowCount())
                {
                    PolicyTableCellRenderer ptcr = (PolicyTableCellRenderer) policies.getCellRenderer(rcount,0);
                    Component cell = null;
                    boolean cellcond = false;
                    if(ptcr != null)
                    {
                        cell = ptcr.getTableCellRendererComponent(policies,policies.getValueAt(rcount,0).toString(),
                            false,false,rcount,0);
                        cellcond = cell.getBackground().equals(Color.LIGHT_GRAY);
                    }
                    if(policies.getValueAt(rcount,0).equals("") && !cellcond)
                        dtm.removeRow(rcount);
                    else
                    {
                        if(policies.getValueAt(rcount,2).equals("") && !policies.getValueAt(rcount,1).equals(""))
                            policies.setValueAt("",rcount,1);
                        rcount++;
                    }
                }
            }
        });
        JButton load = new JButton("Add File");
        load.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                String def = SpherePrefs.getProperty("DefaultPolicyDatabase");
                JFileChooser jfc = new JFileChooser(def);
                int jret = jfc.showOpenDialog(frame);
                if(jret == JFileChooser.APPROVE_OPTION)
                {
                    String selFile = jfc.getSelectedFile().getAbsolutePath();
                    PolicyEvent pevt = new PolicyEvent(new EventSubType(EventSubType.REQUEST));
                    pevt.setAttachment(selFile);
                    sendMyEvent (pevt);
                    append = true;
                }
            }
        });
        JButton removeall = new JButton("Remove All");
        removeall.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                int rcount = dtm.getRowCount();
                for(int i=0;i<rcount;i++)
                    dtm.removeRow(0);
            }
        });
        JButton replace = new JButton("Replace All");
        replace.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                String def = SpherePrefs.getProperty("DefaultPolicyDatabase");
                JFileChooser jfc = new JFileChooser(def);
                int jret = jfc.showOpenDialog(frame);
                if(jret == JFileChooser.APPROVE_OPTION)
                {
                    String selFile = jfc.getSelectedFile().getAbsolutePath();
                    PolicyEvent pevt = new PolicyEvent(new EventSubType(EventSubType.REQUEST));
                    pevt.setAttachment(selFile);
                    sendMyEvent (pevt);
                }
            }
        });
        JButton reset = new JButton("Default");
        reset.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent me)
            {
                updateConsole(origPolList);
            }
        });

        action.add(refresh);
        action.add(update);
        action.add(sexit);
        action.add(exit);
        
        JPanel change = new JPanel();
        change.setLayout(new GridLayout(6,1));
        change.add(add);
        change.add(remove);
        change.add(load);
        change.add(removeall);
        change.add(replace);
        change.add(reset);
        
        frame.setPreferredSize(new Dimension(700,480));
        //frame.setSize(new Dimension(700,480));
        frame.setLayout(new BorderLayout());
        frame.add(list, BorderLayout.CENTER);
        frame.add(action, BorderLayout.PAGE_END);
        frame.add(change, BorderLayout.LINE_END);
        frame.pack();
        frame.setVisible(true);
    }

    public void queueEvent(Event evt)
    {
		logEventQueued(evt);		// logging trace for analyzer
        if(evt instanceof PolicyEvent)
            if(evt.getSubTypeVal() == EventSubType.RESPONSE)
            {
                Object atch = evt.getAttachment();
                if(atch instanceof Vector)
                {
                    Vector plist = (Vector) atch;
                    updateConsole(plist);
                }
            }
    }

    private void commitChanges()
    {
        for(int i=0;i<dtm.getRowCount();i++)
        {
            String s0 = policies.getValueAt(i,0).toString();
            String s2 = policies.getValueAt(i,2).toString();
            if((s0 == null || s0.equals("")) && (s2 == null || s2.equals("")))
            {
                dtm.removeRow(i);
                continue;
            }
        }
        
        Vector newList = new Vector(0,1);
        Vector addList = new Vector(0,1);
        Vector removedPolList = new Vector(0,1);
        for(int i=0;i<policies.getRowCount();i++)
        {
            boolean flag = false;
            String head = (policies.getValueAt(i,0)).toString();
            if(head == null || head.equals(""))
                continue;
            Object obody = policies.getValueAt(i,2);
            String body = "";
            String pol = head;
            if(obody != null && !obody.toString().equals(""))
            {
                body = obody.toString();
                Vector v = new Vector(2,0);
                v.addElement(head);
                v.addElement(body);
                if(currPolList.contains(v))
                    flag = true;
                newList.addElement(v);
                pol = pol + " :- " + body;
            }
            else
            {
                if(currPolList.contains(head))
                    flag = true;
                newList.addElement(head);
            }
            if(!flag)
                addList.addElement(pol);
        }
        for(int i=0;i<currPolList.size();i++)
        {
            Object elem = currPolList.elementAt(i);
            if(!newList.contains(elem))
            {
                if(elem instanceof String)
                    removedPolList.addElement(elem.toString());
                if(elem instanceof Vector)
                {
                    Vector v = (Vector) elem;
                    removedPolList.addElement(v.elementAt(0).toString() + " :- " + v.elementAt(1).toString());
                }
            }
        }
        Vector updateList = new Vector(2,0);
        updateList.addElement(addList);
        updateList.addElement(removedPolList);
        
        if(addList.size() > 0 || removedPolList.size() > 0)
        {
            PolicyEvent pupd = new PolicyEvent(new EventSubType(EventSubType.UPDATE));
            pupd.setAttachment(updateList);
            sendMyEvent (pupd);
        }
        removedPolList = new Vector(0,1);
        currPolList = (Vector) newList.clone();
    }
    
    private void updateConsole(Vector pplist)
    {
        Vector plist = (Vector) pplist.elementAt(0);
        Vector mlist = (Vector) pplist.elementAt(1);
        currPolList = (Vector) plist.clone();
        int psize = plist.size();
        for(int i=0;i<psize;i++)
        {
            Object op = plist.elementAt(i);
            String opname = "";
            if(op instanceof String)
                opname = op.toString();
            else if(op instanceof Vector)
            {
                Vector vop = (Vector) op;
                opname = vop.elementAt(0) + " :- " + vop.elementAt(1);
            }
            modifiableMap.put(opname, mlist.elementAt(i));
        }
        int start;
        if(append)
        {
            start = dtm.getRowCount();
            dtm.setRowCount(dtm.getRowCount() + plist.size());
            append = false;
        }
        else
        {
            start = 0;
            dtm.setRowCount(plist.size());
        }
        for(int i=start;i<psize+start;i++)
        {
            dtm.setValueAt("",i,0);
            dtm.setValueAt("",i,1);
            dtm.setValueAt("",i,2);
            Object o = plist.elementAt(i-start);
            if(o instanceof String)
                policies.setValueAt(o,i,0);
            if(o instanceof Vector)
            {
                Vector v = (Vector) o;
                if(v.elementAt(0) instanceof String)
                    policies.setValueAt(v.elementAt(0),i,0);
                policies.setValueAt("<html><b><i>if</i></b></html>",i,1);
                if(v.elementAt(1) instanceof String)
                    policies.setValueAt(v.elementAt(1),i,2);
            }
        }
    }
    
    private void updateIfs()
    {
        for(int i=0;i<dtm.getRowCount();i++)
        {
            String s2 = policies.getValueAt(i,2).toString();
            if(!(s2 == null || s2.equals("")))
                policies.setValueAt("<html><b><i>if</i></b></html>",i,1);
            else
                policies.setValueAt("",i,1);
        }
    }

    private void announceClosing()
    {
        PolicyEvent pe = new PolicyEvent(new EventSubType(EventSubType.STOP));
        sendMyEvent (pe);
    }
    
    public String getAppName() {
        return "PolicyBrowser";
    }
    
    public void run()
    {
    }
}
