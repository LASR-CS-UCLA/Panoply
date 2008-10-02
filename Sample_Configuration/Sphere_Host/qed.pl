%init :-
%	consult('initialize.pl').

%member(X) :-
%	candidateSphere(X),possess(X,U),socialVoucher(U,G,G),localSphereID(G).

%possess(X,chump) :- negotiator(Y,X).
%member(X) :- sphereName(X,nsphere).
%member(X) :-
%	possess(X,U),socialVoucher(U,G,G),
%	localSphereID(G).
%global(ipAdd).
%member(X) :- possess(X,P),printer(P),ipAdd(P,I).
appProhibitionLimit(5).
%member(X) :-
%	sound(X,prohibit,1700,1800),
%	numChildren(N),appProhibitionLimit(L),N>=L,
%	runApp(X,prohibit,App),
%	networkApp(App,[]),
%	closedPort(X,111).
%member(X) :-
%	numChildren(N),appProhibitionLimit(L),N<L,
%	closedPort(X,111).
%member(X) :-
%	childSphere(X),numChildren(N),appProhibitionLimit(L),N=L,
%	closedPort(X,111).

verifiable(V) :- voucherKey(V,K),possess(K),publicKey(K,F,D).
verifiable(S,V) :- possess(S,K),voucherKey(V,K),publicKey(K,F,D).

action(print) :-
	printerCommand(P,C).

action(print,F) :-
	file(F),
	printer(P),
	printerCommand(P,C),
	atom_concat(C,' < ',C1),
	atom_concat(C1,F,COM),
	action(run,COM).

global(printerCommand).

%member(X) :-
%	possess(X,U),printer(U),action(print).
%member(X) :-
%	possess(X,U),printer(U),not(action(print)),
%	printerCommand(U,C).
%member(X) :-
%	has(X,U),socialVoucher(U,G),
%	negotiator(Thr,G),
%	verifiable(X,U).
%member(X) :-
%	has(X,U),socialVoucher(U,G),
%	negotiator(Thr,G),
%	verifiable(U).
member(X) :-
	candidateSphere(X),teamMember(X),
	numChildren(N),maxChildren(M),N<M,
%%	possess(X,V),locationVoucher(V,S),localSphereID(S),
%	action(X,order,display,T),text(T),
	action(X,order,run,'uname -a | cut -f 3 -d \' \'',JVerInfo),
	JVerInfo='2.6.17.1',
	closedPort(X,25),
	has(X,U),socialVoucher(U,G,G),
	localSphereID(G),
%	negotiator(Thr,G),
%	verifiable(U),
%%	possess(X,U),socialVoucher(U,G,G),localSphereID(G),
%	sound(X,prohibit,1500,1800),
	location(X,L).

%member(X) :-
%	action(X,order,run,'uname -a | cut -f 3 -d \' \'',V),not(V='2.6.17.2').

file(check_os_distro,'.').
checkDistribution(check_os_distro).
file(patch_redhat_oldver,'.').
patchFile(patch_redhat_oldver).
member(X) :-
	action(X,order,run,C,ubuntu),checkVersion(C),file(C,'.').
member(X) :-
	action(X,order,run,C,redhat),checkDistribution(C),file(C,'.'),
	action(X,order,run,'uname -a | cut -f 3 -d \' \' | cut -f 1,2,3 -d \'.\'','2.6.20').
member(X) :-
	action(X,order,run,C,redhat),checkDistribution(C),file(C,'.'),
	action(X,order,run,'uname -a | cut -f 3 -d \' \' | cut -f 1,2,3 -d \'.\'',V),not(V='2.6.20'),
	action(X,order,run,PF,Result),patchFile(PF),file(PF,'.'),Result='SUCCESS'.

location(ucla).
accessInfo(X,location(L)).

%member(X) :-
%	action(X,order,run,'uname -a | cut -f 3 -d \' \'','2.6.17.2').

% TEST for CPR
%member(X) :- location(X,L),action(X,order,run,'uname -a | cut -f 3 -d \' \'','2.6.17.1'),has(X,U),socialVoucher(U,G,G),localSphereID(G).
% TEST FOR CPR -- END

possess(S,P) :- localSphereID(S),possess(P).
global(publicKey).
global(voucherKey).

%ipAddress(G,'131.179.192.156') :- negotiator(Thr,G).
%ipAddress(G,localhost) :- localSphereID(G).
%ipAddress(G,localhost) :- negotiator(Thr,G).

action(closePort,Po) :-
	atom_concat('iptables -A INPUT -j DROP -p tcp --dport ',Po,C1),
	atom_concat(C1,' -i lo',C),
	shell(C,0).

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
	((var(S) -> S is F-A);
	((integer(S);float(S)) -> S =< F-A)).
access(S,diskSpace,X) :-
	possess(diskSpace,D),
	minDiskSpaceGrant(G),
	G =< D,
	X =< G.
%	sound(S,prohibit,1600,1650).

access(S,diskSpace,X) :-
	possess(diskSpace,D),
	maxDiskSpaceGrant(G),
	minDiskSpaceGrant(H),
	G =< D,
	X > H,
	X =< G,
	sound(S,prohibit,1600,1650).

minDiskSpaceGrant(5000).
maxDiskSpaceGrant(10000).

obey('nsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000',pass).
obey('nsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000',closePort).
obey(S,pass) :-
	possess(S,U),partyHostCertification(U),socialVoucher(U,'rsphere:11d1def534ea1be0:-15ca2ca4:104444f1577:-8000','rsphere:11d1def534ea1be0:-15ca2ca4:104444f1577:-8000','nsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000').
%	possess(S,U),socialVoucher(U,'UCLA_LASR:11d1def534ea1be0:-9e742d2:10b91657dfb:-8000','UCLA_LASR:11d1def534ea1be0:-9e742d2:10b91657dfb:-8000'),partyHostCertification(U).
%	action(S,order,run,'ls').

obey(S,run) :-
	teamMember(S).
obey(S,play).
%obey(S,play) :-
%	teamMember(S).

action(play,F) :-
	atom_concat('mplayer ',F,C),
	shell(C,0).

action(S,permission,runApp,App) :- networkApp(App,Params),closedPort(S,111).
networkApp(App,Params).

%socialVoucher(V,G,Ver).
%socialVoucher(V,G,Ver,Vee).
interestGroup(lasr).

access(S,V) :-
	socialVoucher(V,'tsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000','tsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000').

access(S,V) :-
	candidateSphere(S),
	teamMember(S),
	voucher(location,V).

access(S,V) :-
	candidateSphere(S),
	teamMember(S),
%	location(S,L),
	has(S,U),socialVoucher(U,G),interestGroup(G),
	locationVoucher(V).

access(S,V) :-
	teamMember(S),
	locationVoucher(V).

has(A,B) :- possess(A,B),printer(B).
has(A,B) :- possess(A,B).
dhas(B) :- has(B),voucher(B).
has(B) :- possess(B),printer(B).
has(B) :- possess(B).

canVerifyVoucher(V) :-
	voucherSource(V,S),
	publicKey(S,K),
	possess(K).

canVerifyVoucher(V) :-
	voucherSource(V,S),
	publicKey(S,K),
	possess(S,K).

trustedSphere(S) :- localSphereID(S).

maxChildren(0).

teamMember(X) :-
	sphere(X),
	playerName(Y),
	jpl_call('panoply.policy.Helper','sphereName',[X],Y).

playerName(nsphere).
playerName(tsphere).

possess(V) :- locationVoucher(V).
possess(V) :- voucher(location,V).
possess(V) :- printer(V).
%possess(hp4150).
%printer(hp4150).

accessInfo(S,possess(hp4150)).
accessInfo(S,printer(hp4150)).

text('hint-janss.xml').

canGenerateVoucher(V,S) :- sphere(S).
%locationVoucher(V) :- canGenerateVoucher(V,S),not(printer(V)),not(certificate(V),not(voucher(location,V))).
locationVoucher('voucher_location=LASR').
locationVoucher('voucher_location=Garden').
locationVoucher('voucher_location=LASR',S) :-
	localSphereID(S).
%socialVoucher('group=lasr',lasr).
voucher(location,'member(ACM)').
global(locationVoucher).
global(socialVoucher).
global(voucher).
global(location).
global(printer).
global('UCLA_LASR:11d1def534ea1be0:-9e742d2:10b91657dfb:-8000').
global(S) :-
	sphere(S).
global(S) :-
	printer(S).
global(S) :-
	interestGroup(S).
global(I) :-
	ipAddress(S,I),sphere(S).
global(text).
global(partyHostCertification).
%partyHostCertification(V).
global(sound).
global(runApp).
global(networkApp).

condition(So,T,ST,UT) :-
	not(UT='DoorControl'),
	not(T='APPLICATION').

condition(So,T,ST,UT) :-
	UT='DoorControl',
	T='APPLICATION',
	obey(So,pass).
%	possess(S,U),partyHostCertification(U),socialVoucher(U,'rsphere:11d1def534ea1be0:-15ca2ca4:104444f1577:-8000','rsphere:11d1def534ea1be0:-15ca2ca4:104444f1577:-8000','nsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000').
%	possess(S,U),socialVoucher(U,'UCLA_LASR:11d1def534ea1be0:-9e742d2:10b91657dfb:-8000','UCLA_LASR:11d1def534ea1be0:-9e742d2:10b91657dfb:-8000'),partyHostCertification(U).
%	action(S,order,run,'ls').

%condition(So,T,ST,UT) :-
%	(So='nsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000' ;
%	ST='REQUEST'),
%	not(UT='MediaDelivery'),
%	T='APPLICATION'.

condition(So,T,ST,UT) :-
	ST='REQUEST',
	UT='MediaDelivery',
	T='APPLICATION',
	obey(So,pass).

condition(So,T,ST,UT) :-
	T='APPLICATION',
	not(prohibitedSoUT(So,UT)).

update :-
%	((negotiator(Th,S),childSphere(S)) ->
	((negotiator(Th,S),member(S)) ->
	((locationVoucher(LV),(LV='voucher_location=LASR'),(not(possess(S,LV))),not(offer((possess(V),locationVoucher(V)),nil))) ->
	(assert(offer((possess(V),locationVoucher(V)),nil))))).

update :-
	((negotiator(Th,S),possess(S,P),offer((possess(P),D),B)) ->
	retract(offer((possess(P),D),B))).

%update :-
%	((candidateSphere(S),location(S,L)) ->
%	jpl_call('panoply.policy.Helper','execAction',['Act','Param',''],@true)).

update :-
	((numChildren(N),N>1,childSphere(X),not(prohibitedSoUT(X,'MediaSearch'))) -> assert(prohibitedSoUT(X,'MediaSearch'))).

file('TestPage.ps').
%printerCommand(P,'/usr/bin/lpr -P ficus -o Duplex=DuplexNoTumble').
%printedTestPage(P).
update :-
	((printer(P),possess(P),not(printedTestPage(P))) ->
	(action(print,TestPage),assert(printedTestPage(P)))).
