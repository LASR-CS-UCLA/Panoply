package panoply.apps;

import java.util.*;
import panoply.utils.debug.*;

public class TimestampInterface extends Interface {

   protected Date rawTime = new Date();
   protected Calendar time = new GregorianCalendar();

   private StringBuffer sb = new StringBuffer();

   /** Timestamp interval in seconds. */
   protected static long INTERVAL = 3600; 
      //SphereApp.getIntProperty("TimestampInterface.Interval", 3600);

   protected static String days[] = new String[8];
   protected static String months[] = new String[13];

   static {
      days[Calendar.MONDAY]    = "Mon";
      days[Calendar.TUESDAY]   = "Tue";
      days[Calendar.WEDNESDAY] = "Wed";
      days[Calendar.THURSDAY]  = "Thu";
      days[Calendar.FRIDAY]    = "Fri";
      days[Calendar.SATURDAY]  = "Sat";
      days[Calendar.SUNDAY]    = "Sun";

      months[Calendar.JANUARY]   = "Jan";
      months[Calendar.FEBRUARY]  = "Feb";
      months[Calendar.MARCH]     = "Mar";
      months[Calendar.APRIL]     = "Apr";
      months[Calendar.MAY]       = "May";
      months[Calendar.JUNE]      = "Jun";
      months[Calendar.JULY]      = "Jul";
      months[Calendar.AUGUST]    = "Aug";
      months[Calendar.SEPTEMBER] = "Sep";
      months[Calendar.OCTOBER]   = "Oct";
      months[Calendar.NOVEMBER]  = "Nov";
      months[Calendar.DECEMBER]  = "Dec";
   }

   protected Interface runInterface() {
      super.runInterface();
      runTimer();
      return this;
   }

   protected String twoDigits(int n) {
      if (n < 10) {
         return ("0" + n);
      } else {
         return ("" + n);
      }
   }

   protected String getTimeString() {
      rawTime.setTime(System.currentTimeMillis());
      time.setTime(rawTime);

      sb.setLength(0);

      sb.append(days[time.get(Calendar.DAY_OF_WEEK)]);
      sb.append(' ');
      sb.append(months[time.get(Calendar.MONTH)]);
      sb.append(' ');
      sb.append(time.get(Calendar.DAY_OF_MONTH));
      sb.append(' ');
      sb.append(twoDigits(time.get(Calendar.HOUR_OF_DAY)));
      sb.append(':');
      sb.append(twoDigits(time.get(Calendar.MINUTE)));
      sb.append(':');
      sb.append(twoDigits(time.get(Calendar.SECOND)));
      sb.append(' ');
      sb.append(time.get(Calendar.YEAR));

      return sb.toString();
   }

   protected void runTimer() {
      long msecInterval = INTERVAL * 1000;
      Thread myThread = Thread.currentThread();

      while (true) {
         Debug.println("======= " + getTimeString() + " =======");

         try {
            Thread.sleep(msecInterval);
         } catch (InterruptedException ignore) { 
            Debug.println(Debug.WARNING, 
                          "Warning: TimestampInterface Interrupted");
         }
      }
   }
}
