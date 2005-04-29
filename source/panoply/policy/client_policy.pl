member(scott).

member(X) :-
	candidate(X),
	possess(X,Y),
	validCertificate(Y).

candidate(nil).

validCertificate(ucla).
validCertificate(boelter).
validCertificate(X) :-
	Y=delegator(X),
	validSign(Y,X),
	validAuthority(Y).

possess(ucla).
possess(acm).

access(S,C) :-
	sphere(S),
	validCertificate(C),
	trusted(S).

trusted(rsphere).

validSign(delegator(ucla),ucla).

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