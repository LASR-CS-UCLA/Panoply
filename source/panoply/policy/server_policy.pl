member(kevin).
member(jaideep).

member(X) :-
	candidate(X),
	possess(X,Y),
	validCertificate(Y).

validCertificate(ucla).
validCertificate(boelter).
validCertificate(X) :-
	Y=delegator(X),
	validSign(Y,X),
	validAuthority(Y).

validAuthority(Y) :-
	member(Y),
	delegationPriv(Y).

delegationPriv(kevin).

child(X) :-
	member(X).

printer(hp4150).

sphere(ksphere).
sphere(jsphere).
sphere(nsphere).
sphere(rsphere).
localSphereID(rsphere).
negotiator(nsphere).
