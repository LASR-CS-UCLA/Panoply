package panoply.utils;

import analyzer.object.DefaultStatelessAnalyzerObject;

public abstract class WakeableTask extends DefaultStatelessAnalyzerObject{
	public abstract void waken();
}
