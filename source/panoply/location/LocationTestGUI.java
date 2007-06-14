/**
 * 
 */
package panoply.location;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.StringTokenizer;
import java.util.Vector;

import javax.swing.JFrame;

/**
 * @author vrama
 *
 */
public class LocationTestGUI extends JFrame
{
    Color clist[] = {Color.LIGHT_GRAY, Color.BLUE, Color.RED, Color.GREEN, Color.ORANGE, Color.MAGENTA,
            Color.CYAN, Color.BLACK, Color.PINK, Color.YELLOW, Color.GRAY};
    Hashtable<String,Color> cassgn = new Hashtable<String,Color>();
    String[][] map = new String[12][9];
    Hashtable<String,int[]> boundingBox = new Hashtable<String,int[]>();
    int chunkiness;
    int fuzziness;

    public LocationTestGUI(String name)
    {
        super(name);
    }
    
    public void paint(Graphics g)
    {
        g = getGraphics();
        int xtl = getX();
        int ytl = getY();
        g.clearRect(xtl,ytl,800,850);
        //g.clearRect(xtl+580,ytl+580,170,80);
        //g.clearRect(xtl+400,ytl+680,500,60);
        /*Enumeration e = boundingBox.keys();
        g.setColor(Color.BLACK);
        while(e.hasMoreElements())
        {
            Object oloc = e.nextElement();
            int[] b = (int[])boundingBox.get(oloc);
            String loc = oloc.toString();
            System.out.println("BBOX: " + loc + " ; (" + b[0] + "," + b[1] + "," + b[2] + "," + b[3] + ")");
            g.drawRect(xtl+700-60*b[2],ytl+60*b[1],60*(b[2]-b[0]+1),60*(b[3]-b[1]+1));
        }*/
        Vector relevantLocations = new Vector(0,1);
        for(int x=0;x<12;x++)
        {
            int ymax = 9;
            if(x < 9)
                ymax = 8;
            for(int y=0;y<ymax;y++)
            {
                Object color;
                if(map[x][y] == null)
                {
                    color = Color.BLACK;
                    if(!relevantLocations.contains("TheVoid"))
                        relevantLocations.addElement("TheVoid");
                }
                else
                {
                    color = cassgn.get(map[x][y]);
                    if(!relevantLocations.contains(map[x][y]))
                        relevantLocations.addElement(map[x][y]);
                }
                if(color == null)
                    g.setColor(Color.BLACK);
                else
                    g.setColor((Color)color);
                //g.fillArc(xtl+730-60*x,ytl+30+60*y,10,10,0,360);
                g.fillRect(xtl+700-60*x,ytl+60*y,60,60);
            }
        }
        g.setColor(Color.BLACK);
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
        g.setFont(new Font("SansSerif",Font.BOLD,14));
        g.drawString("Chunkiness = " + chunkiness,xtl+600,ytl+590);
        g.drawString("Fuzziness = " + fuzziness,xtl+600,ytl+620);
        g.drawRect(xtl+560,ytl+560,200,100);
        Enumeration colors = cassgn.keys();
        int count = 0;
        while(colors.hasMoreElements())
        {
            String id = colors.nextElement().toString();
            if(!relevantLocations.contains(id))
                continue;
            Color col = cassgn.get(id);
            g.setColor(col);
            g.fillRect(xtl+400+count,ytl+680,80,60);
            g.setColor(Color.BLACK);
            g.drawString(id,xtl+415+count,ytl+716);
            count = count + 85;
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
                    if(min > j)
                        min = j;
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
                    if(max < j)
                        max = j;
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
    
    public static String[][] getMapFromFile(String[] locs, String[][] map, String filename)
    throws IOException
    {
        FileReader fr = new FileReader(filename);
        BufferedReader br = new BufferedReader(fr);
        while(true)
        {
            String record = br.readLine();
            if(record == null)
                break;
            record = record.trim();
            StringTokenizer st = new StringTokenizer(record," ");
            int x = Integer.parseInt(st.nextToken());
            int y = Integer.parseInt(st.nextToken());
            String trueLoc = st.nextToken();
            String inferredLoc = st.nextToken();
            for(int i=0;i<locs.length;i++)
            {
                if(inferredLoc.endsWith(locs[i]))
                {
                    map[x][y] = locs[i];
                    break;
                }
            }
        }
        return map;
    }
    
    public static File[] sortFiles(File[] f)
    {
        File newl[] = new File[f.length];
        int count = 0;
        for(int i=0;i<f.length;i++)
        {
            String nextFile = f[i].getName();
            if(!(nextFile.startsWith("c")))
                continue;
            newl[count] = f[i];
            count++;
        }
        f = new File[count];
        for(int i=0;i<count;i++)
            f[i] = newl[i];
        int len = f.length;
        for(int i=0;i<len;i++)
        {
            for(int j=0;j<len-i-1;j++)
            {
                String jname = f[j].getName();
                StringTokenizer stj = new StringTokenizer(jname,"cf");
                int jchu = Integer.parseInt(stj.nextToken().trim());
                int jfuz = Integer.parseInt(stj.nextToken().trim());
                String iname = f[j+1].getName();
                StringTokenizer st = new StringTokenizer(iname,"cf");
                int ichu = Integer.parseInt(st.nextToken().trim());
                int ifuz = Integer.parseInt(st.nextToken().trim());
                if(ichu == jchu)
                {
                    if(ifuz < jfuz)
                    {
                        File temp = f[j];
                        f[j] = f[j+1];
                        f[j+1] = temp;
                    }
                }
                else if(ichu < jchu)
                {
                    File temp = f[j];
                    f[j] = f[j+1];
                    f[j+1] = temp;
                }
            }
        }
        return f;
    }
    
    /**
     * @param args
     */
    public static void main(String[] args)
    {
        LocationTestGUI ltg = new LocationTestGUI("Boelter3564");
        ltg.setSize(800,850);
        ltg.setVisible(true);
        String[] locs = {"TheVoid","LASR_A","LASR_B","LASR_C","LASR_D","LASR_E","LASR_F",
                "LASR_L","LASR_M"};
        String[][] locMap = new String[12][9];
        File mapDir = new File("localization_tests/");
        if(!(mapDir.isDirectory()))
            return;
        File[] mapFiles = mapDir.listFiles();
        mapFiles = sortFiles(mapFiles);
        for(int i=0;i<mapFiles.length;i++)
        {
            String nextFile = mapFiles[i].getName();
            if(!(nextFile.startsWith("c")))
                continue;
            StringTokenizer st = new StringTokenizer(nextFile,"cf");
            int chunkiness = Integer.parseInt(st.nextToken().trim());
            int fuzziness = Integer.parseInt(st.nextToken().trim());
            System.out.println("Localizing: " + chunkiness + "," + fuzziness);
            try{
                locMap = getMapFromFile(locs,locMap,"localization_tests/" + nextFile);
            } catch(IOException ioe) {ioe.printStackTrace();}
            ltg.chunkiness = chunkiness;
            ltg.fuzziness = fuzziness;
            ltg.localize(locs,locMap);
            try{
                Thread.sleep(1000);
            } catch(InterruptedException ie) {ie.printStackTrace();}
        }
        ltg.setBackground(Color.WHITE);
    }

}
