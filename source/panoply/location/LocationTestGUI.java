/**
 * 
 */
package panoply.location;

import java.awt.Color;
import java.awt.Graphics;
import java.util.Enumeration;
import java.util.Hashtable;

import javax.swing.JFrame;

/**
 * @author vrama
 *
 */
public class LocationTestGUI extends JFrame
{
    Color clist[] = {Color.BLACK, Color.BLUE, Color.RED, Color.GREEN, Color.ORANGE, Color.MAGENTA,
            Color.CYAN, Color.GRAY, Color.PINK, Color.YELLOW};
    Hashtable<String,Color> cassgn = new Hashtable<String,Color>();
    String[][] map;
    Hashtable<String,int[]> boundingBox = new Hashtable<String,int[]>();

    public LocationTestGUI(String name)
    {
        super(name);
    }
    
    public void paint(Graphics g)
    {
        g = getGraphics();
        int xtl = getX();
        int ytl = getY();
        /*g.drawLine(xtl+50,ytl+10,xtl+50,ytl+530);
        g.drawLine(xtl+50,ytl+10,xtl+750,ytl+10);
        g.drawLine(xtl+750,ytl+10,xtl+750,ytl+470);
        g.drawLine(xtl+220,ytl+470,xtl+750,ytl+470);
        g.drawLine(xtl+220,ytl+530,xtl+220,ytl+470);
        g.drawLine(xtl+50,ytl+530,xtl+220,ytl+530);*/
        g.fillRect(xtl+50,ytl+10,5,520);
        g.fillRect(xtl+50,ytl+10,700,5);
        g.fillRect(xtl+750,ytl+10,5,465);
        g.fillRect(xtl+220,ytl+470,530,5);
        g.fillRect(xtl+220,ytl+470,5,65);
        g.fillRect(xtl+50,ytl+530,170,5);
        
        
        g.drawLine(xtl+220,ytl+300,xtl+220,ytl+530);
        g.drawLine(xtl+50,ytl+240,xtl+580,ytl+240);
        g.drawLine(xtl+580,ytl+180,xtl+750,ytl+180);
        g.drawLine(xtl+580,ytl+10,xtl+580,ytl+470);
        g.drawLine(xtl+340,ytl+240,xtl+340,ytl+470);
        g.drawLine(xtl+220,ytl+300,xtl+340,ytl+300);
        g.drawLine(xtl+220,ytl+10,xtl+220,ytl+180);
        g.drawLine(xtl+220,ytl+180,xtl+400,ytl+180);
        g.drawLine(xtl+280,ytl+240,xtl+280,ytl+180);
        g.drawLine(xtl+400,ytl+10,xtl+400,ytl+180);
        Enumeration e = boundingBox.keys();
        /*g.setColor(Color.GRAY);
        while(e.hasMoreElements())
        {
            Object oloc = e.nextElement();
            int[] b = (int[])boundingBox.get(oloc);
            String loc = oloc.toString();
            System.out.println("BBOX: " + loc + " ; (" + b[0] + "," + b[1] + "," + b[2] + "," + b[3] + ")");
            g.fillRect(xtl+760-60*b[0],ytl+60*b[1],60*(b[2]-b[0]+1),60*(b[3]-b[1]+1));
        }*/
        for(int x=0;x<12;x++)
        {
            int ymax = 9;
            if(x < 9)
                ymax = 8;
            for(int y=0;y<ymax;y++)
            {
                g.setColor(cassgn.get(map[x][y]));
                g.fillArc(xtl+730-60*x,ytl+30+60*y,10,10,0,360);
            }
        }
    }
    
    int minX(String str, String[][] res)
    {
        int min = res.length;
        int len = res.length;
        for(int i=0;i<len;i++)
        {
            int rlen = res[i].length;
            for(int j=0;j<rlen;j++)
            {
                if(str.equals(res[i][j]))
                {
                    if(min > i)
                        min = i;
                }
            }
        }
        return min;
    }
    
    int minY(String str, String[][] res)
    {
        int min = res[0].length;
        int len = res.length;
        for(int i=0;i<len;i++)
        {
            int rlen = res[i].length;
            for(int j=0;j<rlen;j++)
            {
                if(str.equals(res[i][j]))
                {
                    if(min > i)
                        min = i;
                }
            }
        }
        return min;
    }
    
    int maxX(String str, String[][] res)
    {
        int max = 0;
        int len = res.length;
        for(int i=0;i<len;i++)
        {
            int rlen = res[i].length;
            for(int j=0;j<rlen;j++)
            {
                if(str.equals(res[i][j]))
                {
                    if(max < i)
                        max = i;
                }
            }
        }
        return max;
    }
    
    int maxY(String str, String[][] res)
    {
        int max = 0;
        int len = res.length;
        for(int i=0;i<len;i++)
        {
            int rlen = res[i].length;
            for(int j=0;j<rlen;j++)
            {
                if(str.equals(res[i][j]))
                {
                    if(max < i)
                        max = i;
                }
            }
        }
        return max;
    }
    
    public void localize(String[] locList, String[][] locResults)
    {
        for(int i=0;i<locList.length;i++)
        {
            if(locList[i].contains("Void") || locList[i].contains("void"))
                cassgn.put(locList[i],clist[0]);
            else
                cassgn.put(locList[i],clist[i+1]);
            int[] box = new int[4];
            box[0] = minX(locList[i],locResults);
            box[1] = minY(locList[i],locResults);
            box[2] = maxX(locList[i],locResults);
            box[3] = maxY(locList[i],locResults);
            boundingBox.put(locList[i],box);
        }
        map = locResults.clone();
        paint(null);
    }
    
    /**
     * @param args
     */
    public static void main(String[] args)
    {
        LocationTestGUI ltg = new LocationTestGUI("Boelter3564");
        ltg.setSize(800,650);
        ltg.setVisible(true);
        //ltg.paint(null);
        String[] locs = {"TheVoid","LASR_A","LASR_B","LASR_C","LASR_D","LASR_E","LASR_F","LASR_L",
                "LASR_M"};
        String[][] locMap = new String[12][9];
        for(int x = 0;x<12;x++)
            for(int y=0;y<9;y++)
            {
                if(x>=0 && x <= 4 && y >= 0 && y <= 4)
                    locMap[x][y] = "LASR_A";
                else if(x>=5 && x <= 8 && y >= 5 && y <= 8)
                    locMap[x][y] = "LASR_D";
                else if(x>=8 && x <= 11 && y >= 0 && y <= 4)
                    locMap[x][y] = "LASR_E";
                else
                    locMap[x][y] = "TheVoid";
            }
        ltg.localize(locs,locMap);
        ltg.setBackground(Color.WHITE);
    }

}
