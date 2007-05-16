
#
# Makefile for the src directory
#

CC = gcc -fPIC 
SOURCES = $(wildcard *.c)
OBJS = $(subst .c,.o,$(SOURCES))
TARGETS = libwificontroller.so libifcontroller.so

#INCLUDES =  -I $(JAVA_HOME)/include -I $(JAVA_HOME)/include/linux -I /usr/src/redhat/BUILD/kernel-2.6.17/linux-2.6.17.i686-panoply/include/linux/

INCLUDES =  -I /usr/src/linux/include/ -I /usr/src/redhat/BUILD/kernel-2.6.17/linux-2.6.17.i686-panoply/include -I $(JAVA_HOME)/include -I $(JAVA_HOME)/include/linux 

LIBS = -L/usr/local/lib -lpcap  -lpthread 
CCOPT=  -O2  -Wall #-ggdb -g3 # -DDEBUG #-Weffc++
CFLAGS = $(CCOPT) $(GLIBCFIX) $(INCLUDES) -include /usr/include/errno.h
LDFLAGS =
VERSION = 0.0000001


all:: $(TARGETS)

install: $(TARGETS)
	cp libwificontroller.so $(JAVA_HOME)/jre/lib/i386
	cp libifcontroller.so $(JAVA_HOME)/jre/lib/i386

libwificontroller.so : wificontroller.o
	$(CC) -shared -o $@ $<

libifcontroller.so : ifcontroller.o
	$(CC) -shared -o $@ $< 

wificontroller.o: panoply_network_WiFiController.c
	$(CC) $(CFLAGS) -c -o $@ $< 

ifcontroller.o: panoply_network_IfController.c
	$(CC) $(CFLAGS) -c -o $@ $< 

depend:
	touch .depend
	makedepend -f.depend -m -Y -- $(SOURCES)
#-I/usr/lib/gcc-lib/i686-pc-linux-gnu/3.2.3/include/g++-v3/ -- $(SOURCES)

clean:
	rm -f *.o
	rm -f *~
	rm -f Makefile.bak
	rm -f *.so 

.cc.o:
	$(CC) -c $(CFLAGS) $(INCLUDES) $<


-include .depend
