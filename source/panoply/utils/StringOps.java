/*
 * Copyright (c) 2001 The Regents of the University of California.
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 * 1. Redistributions of source code must retain the above copyright
 *    notice, this list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright
 *    notice, this list of conditions and the following disclaimer in the
 *    documentation and/or other materials provided with the distribution.
 * 3. All advertising materials mentioning features or use of this software
 *    must display the following acknowledgement:
 *      This product includes software developed by the University of
 *      California, Los Angeles and its contributors.
 * 4. Neither the name of the University nor the names of its contributors
 *    may be used to endorse or promote products derived from this software
 *    without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE REGENTS AND CONTRIBUTORS ``AS IS'' AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED.  IN NO EVENT SHALL THE REGENTS OR CONTRIBUTORS BE LIABLE
 * FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
 * DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS
 * OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION)
 * HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT
 * LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY
 * OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF
 * SUCH DAMAGE.
 */

package panoply.utils;

import java.util.StringTokenizer;
import java.util.Vector;
import panoply.event.JoinEvent;
import panoply.network.Network;
import panoply.utils.debug.Debug;

/**
 * The StringOps class provides some basic routines for string manipulation
 * that are not provided by the String class.
 *
 * @author Mark Yarvis (yarvis@fmg.cs.ucla.edu)
 * @version $Revision: 1.5 $
 */

public abstract class StringOps {

   /**
    * Break a string into whitespace delimited tokens.
    * @param s The string to tokenize.
    * @return An array of strings that are the tokens from the input string. 
    */ 
   public static String[] tokenizeString(String s) { 
      if (s == null) {
         return null;
      }

      StringTokenizer st = new StringTokenizer(s," \t\n\r", false);
      String[] tokens = new String[st.countTokens()];
      int i = 0;
 
      while (st.hasMoreTokens()) {
         tokens[i++] = st.nextToken();
      }
      
      return tokens;
   }

   public static String [] parseSerialArray(String serArray) {
	   Vector<String> items = new Vector<String>();
	   StringTokenizer st = new StringTokenizer(serArray, ",");
		while (st.hasMoreTokens()) {
			items.add(st.nextToken());
		}
		String retArray[] = new String[items.size()];
		for(int i = 0;i<retArray.length;i++)
			retArray[i] = items.elementAt(i);
		return retArray;
   }
   /**
    * Perform substring substitutions in a string.
    * @param src The string to operation on.
    * @param olds The substring to be replaced.
    * @param news The substring to replace oldSubStr with.
    * @return A new String object with all instances of olds replaced
    * by news.
    */   
   public static String replace(String src, String olds, String news) {
       if(src == null || olds == null || news == null)
           return null;
       if(olds.equals(""))
           return src;
       // 'news' can be empty but not not 'olds'
       int olen = olds.length();
       int nlen = news.length();
       String csub,pre,post;
       for(int i=0;i<src.length();i++)
       {
           if(i+olen > src.length())
               break;
           csub = src.substring(i,i+olen);
           if(csub.equals(olds))
           {
               pre = src.substring(0,i);
               post = src.substring(i+olen, src.length());
               src = pre + news + post;
               i = i + nlen;
           }
       }
       return src;
   }

}
