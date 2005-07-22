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
	AppSphereHandle.java \
	JoinPolicy.java \
	SphereID.java \
	CommunityProbe.java \
	PreferredJoinPolicy.java \
	SphereInterface.java \
	InternalSphereInterface.java \
	RelationManager.java \
	Sphere.java \
	ISISession.java \
	SphereAppInterface.java \
	SphereManager.java \
	ISISocketListener.java \
	SphereHandle.java

default: classes

classes: $(CLASSES:.java=.class)

clean:
	$(RM) *.class
