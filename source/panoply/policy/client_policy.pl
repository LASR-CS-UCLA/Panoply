member(scott).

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

delegationPriv(rama).

child(X) :-
	member(X).

sphere(ksphere).
sphere(jsphere).
sphere(rsphere).
sphere(nsphere).
localSphereID(nsphere).
negotiator(rsphere).