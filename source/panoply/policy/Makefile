CC = gcc
CCOPT = 
JC = javac
JCFLAGS =
JNI = javah
JNFLAGS = -jni
.SUFFIXES: .java .class
.java.class:
	$(JC) $(JCFLAGS) $*.java

CLASSES = \
	NegotiationMessage.java \
	PolicyManager.java

default: classes

classes: $(CLASSES:.java=.class)

clean:
	$(RM) *.class