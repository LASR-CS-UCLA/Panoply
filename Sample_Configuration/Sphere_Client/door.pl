% Door open trigger

condition(So,T,ST,UT) :-
	not(T='APPLICATION').

condition(So,T,ST,UT) :-
	T='APPLICATION',
	not(UT='DoorControl').

door(door3564).

numRelatives(door3564,1).

% Policy that triggers event for opening of a door
update :-
	(((numRelatives(X,N), door(X), closeD(X)), doorOpen(X), N>0) -> 
	(retract(doorOpen(X)),retract(closeD(X)))).

update :-
	(((numRelatives(X,N), door(X), closeD(X)), doorOpen(X), N is 0) -> 
	(retract(closeD(X)),retract(doorOpen(X)))).

update :-
	((closeD(X),not(doorOpen(X))) ->
	retract(closeD(X))).

update :-
	((openD(X),doorOpen(X)) ->
	retract(openD(X))).

% Policy for checking if door can be opened
permitted(open,D) :-
	door(D),
	doorOpen(D).

permitted(open,D) :-
	door(D),
	not(doorOpen(D)),
	numRelatives(D,N),
	N>0.

permitted(close,D) :-
	door(D),
	not(doorOpen(D)).

permitted(close,D) :-
	true.

condition(So,T,ST,UT) :-
	UT='DoorControl',
	T='APPLICATION',
	ST='START',
	door(D),
	doorOpen(D).

condition(So,T,ST,UT) :-
	UT='DoorControl',
	T='APPLICATION',
	ST='START',
	door(D),
	not(doorOpen(D)),
	numRelatives(D,N),
	N>=0.

condition(So,T,ST,UT) :-
	UT='DoorControl',
	T='APPLICATION',
	ST='STOP',
	door(D),
	doorOpen(D).
%	openDuration(D,N),
%	maxOpenDuration(D,NM),
%	N>=NM.

% Policy governing duration of door opening
maxOpenDuration(door3564,'5').
openDuration(D,T) :-
	maxOpenDuration(D,T).

% Policy that triggers event for closing of the door
update :-
	((openDuration(X,T),
	door(X),
	openD(X),
	not(doorOpen(X))) -> 
	(assert(doorOpen(X)),
	retract(openD(X)),
	send_event('APPLICATION','STOP','DoorControl',T))).
