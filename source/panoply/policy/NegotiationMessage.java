import java.lang.*;
import java.io.*;
import java.io.*;

class NegotationMessage
{
	// Identity of sender
	String sourceID;
	
	// Message content
	byte[] mData;

	// Size of message content
	int mLen;

	public NegotiationMessage()
	{
		mLen = 0;
	}
	
	public NegotiationMessage(String message)
	{
		mLen = message.length();
		mData = new byte[mLen];
		mData = message.getBytes();
	}
	
	public NegotiationMessage(byte[] buf, int len)
	{
		mLen = len;
		mData = new byte[mLen];
		for(int i=0;i<len;i++)
			mData[i] = buf[i];
	}
}

class RequestMessage extends NegotiationMessage
{
	int numRequests;
	
	public RequestMessage()
	{
		super();
	}
}

class OfferMessage extends NegotiationMessage
{
	public RequestMessage()
	{
		super();
	}
}

class PolicyMessage extends NegotiationMessage
{
	public RequestMessage()
	{
		super();
	}
}

class ObligationMessage extends NegotiationMessage
{
	public RequestMessage()
	{
		super();
	}
}
