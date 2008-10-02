member(X) :-
	candidateSphere(X),
	teamMember(X),
	numChildren(N),
	maxChildren(M),
	N<M.
%	N<M,
%	location(X,L),permissibleLocation(L).

permissibleLocation(boelter3564).
permissibleLocation(royce_hall).
permissibleLocation(janss_steps).

maxChildren(4).

teamMember(X) :-
	sphere(X),
	playerName(Y),
	jpl_call('panoply.policy.Helper','sphereName',[X],Y).

playerName('yeager_laptop').
playerName('nsphere').
playerName('renata').
playerName('william').
playerName('amanda').
playerName('rowan').
playerName('oqo').
playerName('namsphere').
playerName('Gagarin').

possess(lv).
locationVoucher(lv).

access(S,V) :-
	candidateSphere(S),
	teamMember(S),
	locationVoucher(V).

next(X,Y) :-
	nextPred(X,Y).
next(X,Y) :-
	nextPred(Y,X).
nextPred('LASR','BoelterGarden').
nextPred('LASR','Kleinrock').
nextPred('BoelterGarden','Kleinrock').
nextPred('BoelterGarden','BombShelter').
nextPred('BombShelter','InvertedFountain').
nextPred('InvertedFountain','Powell').
nextPred('Royce','Powell').
nextPred('Janss','Powell').
nextPred('Janss','Royce').

numLocationsVisited(S,N) :-
	atom_concat('visited(\'',S,A),
	atom_concat(A,'\',L)',P),
	jpl_call('panoply.policy.PolicyEngine','countFacts',[P],N).
%	jpl_call('panoply.policy.Helper','countFacts',[P],N).

update :-
	((remoteApp(S),location(S,'LASR'),numLocationsVisited(S,N),N<4,not(visited(S,'InvertedFountain')),nextPred('LASR',Loc),atom_concat('Head off immediately to ',Loc,Hint)) ->
	jpl_call('panoply.policy.Helper','execAction',['Hint',S,Hint],true)).
%	(nextPred('LASR',Loc),atom_concat('Head off immediately to ',Loc,Hint),jpl_call('panoply.policy.Helper','execAction',['Hint',S,'Going to Powell may not be a bad idea'],true))).

update :-
	((remoteApp(S),location(S,'InvertedFountain')) ->
	jpl_call('panoply.policy.Helper','execAction',['Alert',S,'Amanda'],true)).

update :-
	((remoteApp(S),location(S,'BoelterGarden')) ->
	jpl_call('panoply.policy.Helper','execAction',['Hint',S,'Stroll by the Inverted Fountain'],true)).

update :-
	((remoteApp(S),location(S,'Janss'),not(visited(S,'Royce'))) ->
	jpl_call('panoply.policy.Helper','execAction',['Hint',S,'Check out the concert playing at Royce Hall'],true)).

%condition(So,T,ST,UT). 
condition(So,T,ST,UT) :-
	not(T='STATE'),
	not(ST='REQUEST').

update :-
	(negotiator(Thr,So),not(negotiating(So))) -> assert(negotiating(So)).
update :-
	(not(negotiator(Thr,So)),negotiating(So)) -> retract(negotiating(So)).
update :-
	not(negotiating(So)) ->
	(location(So,L) -> retract(location(So,L))).

obey(So,pass) :- location(So,boelter3564).
obey(So,pass) :- location(So,'BombShelter').
obey(So,pass) :- location(So,'InvertedFountain'),closedPort(So,111).
%obey(So,pass) :- numLocationsVisited(So,0).
%obey(So,pass) :- numLocationsVisited(So,N),N>0,location(So,L),L='boelter3564'.
%obey(So,pass) :- numLocationsVisited(So,N),N>0,location(So,L),L='BombShelter'.
condition(So,T,ST,UT) :-
	T='STATE',
	ST='REQUEST',
	obey(So,pass).
