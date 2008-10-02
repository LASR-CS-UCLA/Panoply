package panoply.utils;

import java.awt.Color;

public class ColorUtils {
    public static String getHTMLString(Color color) {
        int red = color.getRed();
        String redstr = Integer.toHexString(red);
        if(redstr.length()<2) redstr = "0"+redstr;
        int green = color.getGreen();
        String greenstr = Integer.toHexString(green);
        if(greenstr.length()<2) greenstr = "0"+greenstr;
        int blue = color.getBlue();
        String bluestr = Integer.toHexString(blue);
        if(bluestr.length()<2) bluestr = "0"+bluestr;
        
        return new String("#" + redstr + greenstr + bluestr);
    }
}
