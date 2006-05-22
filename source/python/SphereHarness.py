#!/usr/bin/python2.4
import sys
import os
import os.path
import time
import gtk
import gobject
import commands

SphereMonitorDir = "SphereMonitor"
RunningDir = "SpheresRunning"

def waitForNewInstance():
	newDirExists = False
	while not newDirExists:
		dirs = os.listdir(".")	
		if len(dirs) < 1:
			time.sleep(1)
		else:
			newDirExists = True

	return dirs[0]

def launchNewProcess(directory):
	#move the new directory to .running
	os.rename(directory,"../"+RunningDir+"/"+directory)
	pid = os.fork() #we're forking twice to create a daemon
	if pid == 0: #we are the child
		os.setsid() # dissociate the session
		pid = os.fork() #avoid zombies
		if pid == 0: #new child
			print "Launched new child to run Panoply instance"
			os.chdir("../"+RunningDir+"/"+directory)
			os.execl("./startPanoply")
			sys.exit(0)

		else:
			sys.exit(0)
	

def main():
	
	#create monitor directory if it doesn't exist
	monitorStatus =	os.access(SphereMonitorDir,os.F_OK)
	if not monitorStatus:
		print "Creating monitor directory"
		os.mkdir(SphereMonitorDir)


	#create .running directory if it doesn't exist
	runningStatus = os.access(RunningDir,os.F_OK)
	if not runningStatus:
		print "Creating directory for running instances " + RunningDir
		os.mkdir(RunningDir)

	#change to monitor directory
	os.chdir(SphereMonitorDir)	

	

	while 1: 
		newPanoplyDir = waitForNewInstance()
		launchNewProcess(newPanoplyDir)

if __name__ == '__main__':
    main()

