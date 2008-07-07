package panoply.utils;

import java.util.TimerTask;

public class WakeUpTimer extends TimerTask {

	WakeableTask task;
	
	public WakeUpTimer(WakeableTask task) {
		this.task = task;
	}
	
	@Override
	public void run() {
		task.waken();
	}
	
	public WakeableTask getWakeableTask(){
		return task;
	}
	
	
}

