// $Id: DHCPOptions.java,v 1.1 2006/04/10 05:00:59 kfe Exp $

package edu.bucknell.net.jdhcp;

import java.util.*;

/**
 * This class represents a linked list of options for a DHCP message.
 * Its purpose is to ease option handling such as add, remove, or change.
 * @author Jason Goldschmidt 
 * @version 1.1.1 9/06/1999
 */
public class DHCPOptions {

    public static final int MAX_OPTION_BUFFER_SIZE = 100;

    /**
     *This inner class represent an entry in the Option Table
     */

    class DHCPOptionsEntry extends Object {
        protected byte code;
        protected byte length;
        protected byte content[];

        
        public DHCPOptionsEntry(byte entryCode, byte entryLength,
				byte entryContent[]) {
	    code = entryCode;
	    length = entryLength;
	    content = entryContent;
        }
    }

    private Hashtable optionsTable = null;

    public DHCPOptions () {
        optionsTable = new Hashtable();
    }


    /**
     * Removes option with specified bytecode
     * @param entryCode The code of option to be removed
     */

    public void removeOption(byte entryCode) {
	optionsTable.remove(new Byte(entryCode));
    }


    /*
     * Returns true if option code is set in list; false otherwise
     * @param entryCode The node's option code
     * @return true if option is set, otherwise false
     */
    public boolean contains(byte entryCode) {
	return optionsTable.containsKey(new Byte(entryCode));
    }

    /**
     * Determines if list is empty
     * @return true if there are no options set, otherwise false
     */
    public boolean isEmpty() {
	return optionsTable.isEmpty();
    }

    /**
     * Fetches value of option by its option code
     * @param entryCode The node's option code
     * @return byte array containing the value of option entryCode.
     *         null is returned if option is not set.
     */
    public byte[] getOption(byte entryCode) {
	if (this.contains(entryCode)) {
	    DHCPOptionsEntry ent = 
		(DHCPOptionsEntry) optionsTable.get(new Byte(entryCode));
	    return ent.content;
	} else {
	    return null;
	}
    }

    /**
     * Changes an existing option to new value
     * @param entryCode The node's option code
     * @param value[] Content of node option
     */
    public void setOption (byte entryCode, byte value[]) {
	DHCPOptionsEntry opt = 
	    new DHCPOptionsEntry(entryCode, (byte) value.length, value);
	optionsTable.put(new Byte(entryCode), opt);
	}

    /**
     * Returns the option value of a specified option code in a byte array
     * @param length Length of option content
     * @param position Location in array of option node
     * @param options[] The byte array of options
     * @return byte array containing the value for the option
     */
    private byte[] getArrayOption(int length, int position, byte options[]) {
	byte value[] = new byte[length];
	int leng = length;
	if(length > 255)
	{
		int len = 255;
		leng = leng - len;
		int count = 0;
		while(true)
		{
			for (int i = count; i < len; i++)
	    		value[i] = options[position + i];
			count = count + len;
			position = position + len + 2;
			if(leng <= 0)
				break;
			if(leng > 255)
				len = 255;
			else
				len = leng;
			leng = leng - len;
		}
	}
	else
	{
		for (int i = 0; i < length; i++)
	    		value[i] = options[position + i];
	}
	return value;
    }


    /**
     * Converts an options byte array to a linked list
     * @param optionsArray[] The byte array representation of the options list
     */
    public void internalize(byte [] optionsArray) {

    	/* Assume options valid and correct */
	int pos = 4;		// ignore vendor magic cookie
	byte code, length;
    	byte value[];

	    while (optionsArray[pos] != (byte) 255) { // until end option
	    code = optionsArray[pos++];
	    length = optionsArray[pos++];
	    int len = length < 0 ? 256 + length : length;
	    int tpos = 0;
	    if(len == 255)
	    {
			int total_len = 255;
			tpos = pos;
			while(true)
			{
				byte opcode = optionsArray[tpos + len];
				if(code != opcode)
					break;
				byte b = optionsArray[tpos + len + 1];
				tpos = tpos + len + 2;
				len = b < 0 ? 256 + b : b;
				total_len = total_len + len;
			}
			tpos = tpos + len;
			len = total_len;
	    }
	    value = getArrayOption(len, pos, optionsArray);
	    setOption(code, value);
	    if(tpos == 0)
			pos += len;	// increment position pointer
	    else
			pos = tpos;
	  }
    }


    /**
     * Converts a linked options list to a byte array
     * @return array representation of optionsTable
     */
    // todo provide overflow return
    public byte[] externalize() {
        byte[] options = new byte[MAX_OPTION_BUFFER_SIZE];

	options[0] = (byte) 99;    // insert vendor magic cookie
	options[1] = (byte) 130;
	options[2] = (byte) 83;
	options[3] = (byte) 99;

        int position = 4;
        for(Enumeration e = optionsTable.elements(); e.hasMoreElements(); ) {
            DHCPOptionsEntry entry = (DHCPOptionsEntry) e.nextElement();
	    options[position++] = entry.code;
            options[position++] = entry.length;
            int entlength =  entry.length < 0 ? 256 + entry.length : entry.length;
	    for(int i = 0; i < entlength; ++i) {
                options[position++] = entry.content[i];
            }
        }
        options[position] = (byte) 255;  // insert end option
        return options;
    }


    /**
     *	Prints the options linked list: For testing only.
     */
    public void printList() {
    	System.out.println(optionsTable.toString());
    }
}









