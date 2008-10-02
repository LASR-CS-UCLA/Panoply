%init:-
%	consult('initialize.pl').

member(X).
member(X) :-
	candidateSphere(X),
	teamMember(X),
	numChildren(N),
	maxChildren(M),
	N<M.

maxChildren(1).

teamMember(X) :-
	sphere(X),
	playerName(Y),
	jpl_call('panoply.policy.Helper','sphereName',[X],Y).

playerName(rsphere).

location(boelter3564).

access(S,L) :-
	locationVoucher(L,S),
	sphere(S).
%access(S,U) :-
%	socialVoucher(U,G),
%	sphere(S).
access(S,U) :-
	socialVoucher(U,G,G),
	sphere(G),sphereName(G,rsphere),
	possess(S,V),socialVoucher(V,'tsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000','tsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000').
access(S,U) :-
	publicKey(U,F,D),
	sphere(S).

% TEST for CPR
%possess(sv).
%socialVoucher(sv,G,G) :- negotiator(Thr,G).
% TEST FOR CPR -- END
possess('member_of_lasr').
socialVoucher('member_of_lasr',lasr).
socialVoucher('member_of_lasr',S) :- localSphereID(S).
%socialVoucher('rsphere:11d1def534ea1be0:-15ca2ca4:104444f1577:-8000','rsphere:11d1def534ea1be0:-15ca2ca4:104444f1577:-8000','rsphere:11d1def534ea1be0:-15ca2ca4:104444f1577:-8000','nsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000').
accessInfo(X,location(Y)).

possess(hp710).
printer(hp710).
file(printCommand,'.').
printerCommand(hp710,printCommand).
%printerCommand(hp710,'/usr/bin/lpr -P ficus -o Duplex=DuplexNoTumble').
%possess(hp460).
printer(hp460).
access(S,P) :-
	printer(P).

global(S) :-
	sphere(S).

appAction(display).
action(A,T) :-
	appAction(A),
	text(T),
	jpl_call('panoply.policy.Helper','execAction',[A,T],true).

action(closePort,Po) :-
	atom_concat('iptables -A INPUT -j DROP -p tcp --dport ',Po,C1),
	atom_concat(C1,' -i lo',C),
	shell(C,0).

less(0,1199).
less(1751,65536).
sound(play,1200,1720).
sound(prohibit,X,Y) :- (sound(play,A,B), ((nonvar(X),nonvar(Y)) ->
                        ((X<A,Y<A);(X>B,Y>B)))).
%sound(prohibit,X,Y) :- (sound(play,A,B),((X<A,Y<A);(X>B,Y>B))).
sound(prohibit,0,1199).
sound(prohibit,1721,65536).
%sound(S,prohibit,X,Y) :- sound(prohibit,X,Y),obey(S,sound).
sound(S,prohibit,X,Y) :- sound(prohibit,X,Y),obey(S,sound),afternoon(X),evening(Y).

global(afternoon).
global(evening).
afternoon(X) :- integer(X).
evening(X) :- integer(X).

obey(S,display).
obey(S,sound).
obey(S,runApp).
obey(S,closePort,Port) :- obey(S,closePort).
obey(S,closePort).
%obey(S,closePort) :-
%%	action(S,order,closePort,631).
%	closedPort(S,631).

ipAddress(G,localhost) :- localSphereID(G).
ipAddress(G,localhost) :- negotiator(Thr,G).

%closedPort(S,Po) :-
%        atom_concat('nmap -sS localhost -p ',Po,C1),
%        atom_concat(C1,' | grep ',C2),
%        atom_concat(C2,Po,C3),
%        atom_concat(C3,'/tcp | cut -f 2 -d \' \'',C),
%        action(run,C,'open'),
%        action(S,order,closePort,Po).

%closedPort(S,Po) :-
%        atom_concat('nmap -sS localhost -p ',Po,C1),
%        atom_concat(C1,' | grep ',C2),
%        atom_concat(C2,Po,C3),
%        atom_concat(C3,'/tcp | cut -f 2 -d \' \'',C),
%        (action(run,C,'filtered') ;
%         action(run,C,'closed')).

allocatableFreeDiskSpace(FS) :-
	freeDiskSpace(FDS),
	allocatedDiskSpace(ADS),
	FS is FDS-ADS.

sumList(L,0) :-
	length(L,0).
sumList(L,S) :-
	length(L,1),L=[S|L1].
sumList(L,S) :-
	length(L,K),K>1,
	L=[F|L1],
	sumList(L1,S2),S is F+S2.

allocatedDiskSpace(FS) :-
	findall(D,
		(sphere(S),
		 possess(S,diskSpace,D)
		),
	      LS),
	sumList(LS,FS).

freeDiskSpace(FS) :-
	action(run,'df /dev/hda3 | grep hda3',Result),
	string_to_atom(Result,Res),
	kthToken(Res,T,3),
	atom_to_num(T,FS).

possess(diskSpace,S) :-
	freeDiskSpace(F),
	allocatedDiskSpace(A),
	(S is F-A ; S =< F-A).
access(S,diskSpace,X) :-
	possess(diskSpace,D),
	X =< D.

global(networkApp).
action(S,permission,T,A) :- permitted(S,action(permission,T,A)).
executable(A) :-
	file(A,D),
	atom_concat(D,'/',C),
	atom_concat(C,A,C1),
	atom_concat('file ',C1,C2),
	atom_concat(C2,' | grep executable 1>/dev/null',COM),
	action(run,COM).
obey(S,run,A,B) :- obey(S,run),file(A,D),executable(A),possess(S,V),socialVoucher(V,'tsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000','tsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000'),action(S,permission,runApp,App),networkApp(App,Params).
obey(S,run,A,B) :- obey(S,run),file(A,D),not(executable(A)).
obey(S,run,A,B) :- obey(S,run),not(file(A,D)).
obey(S,run,A) :- obey(S,run).
obey(S,run).
%obey(S,run) :-
%	action(S,order,play,T),mediaFile(T),T='song.mp3'.
global(mediaFile).
global(M) :-
	mediaFile(M).
mediaFile('song.mp3').

mediaFile(F) :-
	file(F,P).
file('song.mp3','MediaDir').

%Local Requests----------
maxDiskSpaceNeeded(16000).
minDiskSpaceNeeded(6000).
diskSpaceDecrement(2000).
ints(K,Max,Min) :-
        Max>Min -> (K=Max).
ints(K,Max,Min) :-
	diskSpaceDecrement(Dec),
        Max>Min -> (Max1 is Max-Dec,ints(K,Max1,Min)).
ints(K,Max,Min) :-
        Max=Min -> (K=Max).
ints(K,Max,Min) :-
        Max<Min -> (K=Max).
%needForResources(S) :-
%	possess(S,diskSpace,D,Path),
%	maxDiskSpaceNeeded(MAX),
%	minDiskSpaceNeeded(MIN),
%	diskSpaceDecrement(DEC),
%	ints(D,MAX,MIN).

%needForResources(S) :-
%	possess(S,diskSpace,16400).
%needForResources(S) :-
%	possess(S,diskSpace,15400).
%needForResources(S) :-
%	possess(S,diskSpace,12000).
%needForResources(S) :-
%	possess(S,diskSpace,8000).
%needForResources(S) :-
%	possess(S,diskSpace,6000).

preferable(P1,P2) :-
	P1=possess(S,diskSpace,D1,Path),
	P2=possess(S,diskSpace,D2,Path),
	D1 < D2.
preferable(P1,P2) :-
	P1=possess(diskSpace,D1,Path),
	P2=possess(diskSpace,D2,Path),
	D1 >= D2.
%Local Requests Done-----

update:-
	(candidateInSphere(S) ->
	(not(request(member,r)) -> assert(request(member,r)))).

%update:-
%	(candidateInSphere(S) ->
%	(not(request((possess(P),printer(P)),r)) -> assert(request((possess(P),printer(P)),r)))).

%update:-
%	(candidateInSphere(S) ->
%	(not(request((possess(D),display(D),ipAddress(D,A)),r)) -> assert(request((possess(D),display(D),ipAddress(D,A)),r)))).

%update:-
%	((negotiator(Th,S),publicKey('PublicKey:PanoplyKeyStore','PanoplyKeyStore','.'),not(possess(S,'PublicKey:PanoplyKeyStore'))) ->
%	(not(offer((possess(K),publicKey(K,F,D),voucherKey(V,K)),(K='PublicKey:PanoplyKeyStore',F='PanoplyKeyStore',D='.'))) ->
%	(assert(offer((possess(K),publicKey(K,F,D),voucherKey(V,K)),(K='PublicKey:PanoplyKeyStore',F='PanoplyKeyStore',D='.')))))).

update:-
	(candidateInSphere(S) ->
	(not(localRequest(needForResources,r))
	  -> assert(localRequest(needForResources,r)))).

%update:-
%	(candidateInSphere(S) ->
%	(((not(possess(S,'song.mp3'))),not(offer((possess(F),file(F,D)),(F='song.mp3',D='MediaDir')))) -> assert(offer((possess(F),file(F,D)),(F='song.mp3',D='MediaDir'))))).
%%update :-
%%        (candidateInSphere(S) ->
%%        (((printer(Q),((Q=hp710);(Q=hp460)),not(possess(S,Q))),not(offer((possess(P),printer(P)),(P=hp710,P=hp460)))) -> assert(offer((possess(P),printer(P)),(P=hp710,P=hp460))))).
%        ((printer(P),P=hp710,not(possess(S,P))),not(offer((possess(P),printer(P)),(P=hp710)))) -> assert(offer((possess(P),printer(P)),(P=hp710)))).
%update:-
%	(candidateInSphere(S) ->
%--	((not((possess(V),voucher(location,V,S))),not(request((possess(V),voucher(location,V)),r))) ->
%--	assert(request((possess(V),voucher(location,V)),r)))).
%	((not((possess(V),locationVoucher(V,S))),not(request((possess(V),locationVoucher(V)),r))) ->
%	assert(request((possess(V),locationVoucher(V)),r)))).

availableDiskSpace(S) :-
	action(run,'du -ks media',SIZE),
	string_to_atom(SIZE,SIZE1),
	kthToken(SIZE1,SIZ,0),
	atom_to_num(SIZ,NS),
	parentSphere(Parent),
	possess(Parent,diskSpace,D),
	S is D-NS.

condition(So,T,ST,UT) :-
	T='APPLICATION',
	UT='MediaDelivery',
	availableDiskSpace(S),S>0.

condition(So,T,ST,UT) :-
	T='APPLICATION',
	ST='SET',
	UT='LMPersona'.

% Door open trigger

condition(So,T,ST,UT) :-
	not(T='APPLICATION').

condition(So,T,ST,UT) :-
	T='APPLICATION',
%	not(UT='DoorControl').
	not(prohibitedSoUT(So,UT)).

prohibitedSoUT(So,'MediaDelivery').
prohibitedSoUT(So,'DoorControl').
prohibitedSoUT(So,'FlowTest').
%obey(So,pass) :- So='rsphere:11d1def534ea1be0:-15ca2ca4:104444f1577:-8000'.
obey(S,pass) :-
	possess(S,V),locationVoucher(V).
condition(So,T,ST,UT) :-
	T='APPLICATION',
	prohibitedSoUT(So,UT),
	obey(So,pass).

door(door3564).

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

%networkApp('panoply.apps.RamaApp',['dummy0','dummy1']).
networkApp('panoply.apps.p2pfilesharing.P2PClient',[]).

runApp(permit,App) :-
	networkApp(App,[]).

runApp(prohibit,App) :-
	not(runApp(permit,App)).

runApp(S,prohibit,App) :-
	networkApp(App,[]),
	obey(S,runApp),
	assert(runApp(prohibit,App)),
	assert(prohibitedSoUT(L,'MediaSearch')).

obey(So,prohibitCommunication) :- candidateInSphere(So).
prohibitCommunicationWith(S,App,SIDS) :-
	SIDS=[SID|RSIDS],
	RSIDS=[],
	prohibitCommunication(S,App,SID).
prohibitCommunicationWith(S,App,SIDS) :-
	SIDS=[SID|RSIDS],
	not(RSIDS=[]),
	prohibitCommunication(S,App,SID),
	prohibitCommunicationWith(S,App,RSIDS).
prohibitCommunication(S,App,SID) :-
	networkApp(App,[]),
	obey(S,prohibitCommunication),
	assert(prohibitedSoUT(SID,'MediaSearch')),
	assert(prohibitedSoUT(SID,'MediaDelivery')).

obey(S,changeCharacter).
action(changeCharacter,CharacterName) :-
	string_concat('LMPersona:',CharacterName,S),
	send_event('APPLICATION','SET',S).

% Trigger start of a sphere application
update :-
	((parentSphere(S),
	networkApp(App,P),
	not(runApp(prohibit,App)),
	not(running(App))
	) ->
	(
	(((is_list(P),length(P,L),L>0) ->
	(jpl_datums_to_array(P,Parr0),
	jpl_datums_to_array([Parr0],Parr),
	jpl_call('panoply.utils.ApplicationLoader','launchApplication',[App,Parr],Res))) ;
	((is_list(P),length(P,L),L=0) ->
	jpl_call('panoply.utils.ApplicationLoader','launchApplication',[App],Res))),
	assert(running(App)))).

%request(possess(diskSpace,10000),r).
