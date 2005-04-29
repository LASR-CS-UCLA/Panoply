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
	QueryResult.java \
	PolicyEngine.java \
	NegotiationMessage.java \
	Controller.java \
	PolicyManager.java

default: classes

classes: $(CLASSES:.java=.class)

clean:
	$(RM) *.class
