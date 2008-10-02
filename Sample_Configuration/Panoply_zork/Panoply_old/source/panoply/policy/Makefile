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
	IDType.java \
	NegotiationMessageType.java \
	PolicyManagerState.java \
	QueryResult.java \
	PolicyEngine.java \
	NegotiationMessage.java \
	Controller.java \
	Negotiation_old.java \
	PolicyManager_old.java \
	sphereManager.java

default: classes

classes: $(CLASSES:.java=.class)

clean:
	$(RM) *.class
