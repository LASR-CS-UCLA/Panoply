
:- dynamic next/2.

next(A, B) :-
	nextPred(A, B).
next(B, A) :-
	nextPred(A, B).

:- dynamic certificate/1.

certificate(clientsphere).

:- dynamic condition/4.

condition(_, A, B, _) :-
	not(A='STATE'),
	not(B='REQUEST').
condition(C, A, B, _) :-
	A='STATE',
	B='REQUEST',
	(   player(C, _)
	->  obey(C, pass)
	).
condition(C, A, B, _) :-
	A='STATE',
	B='REQUEST',
	not(player(C, _)).
condition(_, A, _, _) :-
	not(A='STATE').
condition(_, A, B, _) :-
	A='STATE',
	not(B='REQUEST').

:- dynamic offer/2.


:- dynamic remoteApp/1.

remoteApp('LocativeMedia0.8527841437650673:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000').

:- dynamic request/1.



atom_to_num(A, B) :-
	atom_chars(A, C),
	number_chars(B, C).


kthToken(A, C, D) :-
	jpl_new('java.util.StringTokenizer', [A, ' '], B),
	kthTokenStrTok(B, C, D),
	term_to_atom(C, _).


requestable(possess).
requestable(action).
requestable(memberIn).
requestable(location).
requestable(A) :-
	stateToRequest(A, B),
	requestable(B).

:- dynamic location/2.



action(run, A) :-
	shell(A, 0).
action(play, A) :-
	atom_concat('mplayer ', A, B),
	shell(B, 0).
action(prohibit, sound) :-
	shell('amixer set Master mute', 0).
action(permit, sound) :-
	shell('amixer set Master 100% unmute', 0).
action(play, sound) :-
	shell('amixer set Master 100% unmute', 0).


sphereName(A, B) :-
	jpl_call('panoply.policy.Helper', sphereName, [A], B).


numChildren(A) :-
	jpl_call('panoply.policy.PolicyEngine', countFacts, ['childSphere(C)'], A).

:- dynamic nextPred/2.

nextPred('LASR', 'BoelterGarden').
nextPred('LASR', 'Kleinrock').
nextPred('BoelterGarden', 'Kleinrock').
nextPred('BoelterGarden', 'BombShelter').
nextPred('BombShelter', 'InvertedFountain').
nextPred('InvertedFountain', 'Powell').
nextPred('Royce', 'Powell').
nextPred('Janss', 'Powell').
nextPred('Janss', 'Royce').

:- dynamic action/1.


:- dynamic requestable/2.



socialVoucher(A) :-
	socialVoucher(A, _).

:- dynamic running/1.


:- dynamic action/4.

action('nsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000', order, changeCharacter, 'Amanda').


global(locationVoucher).
global(socialVoucher).
global(voucher).
global(location).
global(printer).
global(file).
global(mediaFile).
global(A) :-
	file(A, B),
	not(publicKey(_, A, B)).
global(A) :-
	sphere(A).


readFile(A, '') :-
	at_end_of_stream(A).
readFile(A, D) :-
	not(at_end_of_stream(A)),
	get_char(A, B),
	readFile(A, C),
	atom_concat(B, C, D).

:- dynamic object/1.


:- dynamic teamMember/1.

teamMember(A) :-
	sphere(A),
	playerName(B),
	jpl_call('panoply.policy.Helper', sphereName, [A], B).

:- dynamic possess/1.

possess(lv).
possess(clientsphere).
possess('PanoplyKeyStore').
possess('PublicKey:PanoplyKeyStore').

:- dynamic file/2.

file('PanoplyKeyStore', '.').

:- dynamic request/2.



send_event(A, C, F) :-
	string_concat(A, :, B),
	string_concat(B, C, D),
	string_concat(D, :, E),
	string_concat(E, F, G),
	string_to_atom(G, H),
	jpl_call('panoply.policy.Helper', execAction, ['Event', H, '-1'], @true).


voucher(A, B, C, D) :-
	locationVoucher(A, B, C, D).
voucher(A, B, C, D) :-
	socialVoucher(A, B, C, D).

:- dynamic networkApp/1.



statePred(member).

:- dynamic sphereState/2.


:- dynamic player/2.

player('nsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000', 'William').


numParents(A) :-
	jpl_call('panoply.policy.PolicyEngine', countFacts, ['parentSphere(C)'], A).


negative(A, C) :-
	functor(A, B, _),
	string_concat(not_, B, C).


voucher(A, B, C, D, E) :-
	locationVoucher(A, B, C, D, E).
voucher(A, B, C, D, E) :-
	socialVoucher(A, B, C, D, E).

:- dynamic maxChildren/1.

maxChildren(4).

:- dynamic sphere/1.

sphere('InteractiveMedia:021060e64b4a8dec:-771d6baa:106b928bdf1:-8000').
sphere('nsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000').


kthTokenStrTok(A, B, 0) :-
	jpl_call(A, hasMoreTokens, [], @true),
	jpl_call(A, nextToken, [], B).
kthTokenStrTok(B, C, A) :-
	A>0,
	jpl_call(B, hasMoreTokens, [], @true),
	jpl_call(B, nextToken, [], _),
	D is A-1,
	kthTokenStrTok(B, C, D).

:- dynamic numLocationsVisited/2.

numLocationsVisited(A, D) :-
	atom_concat('visited(\'', A, B),
	atom_concat(B, '\',L)', C),
	jpl_call('panoply.policy.PolicyEngine', countFacts, [C], D).

:- dynamic ipAddress/2.

ipAddress('nsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000', '192.168.0.11').

:- dynamic certificateIssuer/2.

certificateIssuer(clientsphere, 'EMAILADDRESS=help@panoply.name, CN=LASRv2, OU=Boelter 3564, O=Boelter Hall, C=US').


stateToRequest(memberIn, member).


relation(A) :-
	childSphere(A).
relation(A) :-
	parentSphere(A).

:- dynamic doorOpen/1.



eventUserType(A, B) :-
	jpl_call(A, getUserType, [], B).

:- dynamic localSphereID/1.

localSphereID('InteractiveMedia:021060e64b4a8dec:-771d6baa:106b928bdf1:-8000').


socialVoucher(A, B, C, D) :-
	socialVoucher(A, B, C, _, D),
	number(D).
socialVoucher(A, B, C, D) :-
	socialVoucher(A, B, C, D, E),
	not(number(D)),
	number(E).
socialVoucher(A, B, D, C) :-
	socialVoucher(A, B, C, D, E),
	not(number(C)),
	number(E).

:- dynamic permissibleLocation/1.

permissibleLocation(boelter3564).
permissibleLocation(royce_hall).
permissibleLocation(janss_steps).

:- dynamic candidateSphere/1.


:- dynamic obey/2.

obey(A, pass) :-
	location(A, boelter3564).
obey(A, pass) :-
	location(A, 'BombShelter').
obey(A, pass) :-
	player(A, 'William'),
	location(A, 'InvertedFountain'),
	action(A, order, changeCharacter, 'Amanda').

:- dynamic voucherKey/2.

voucherKey(A, 'PublicKey:PanoplyKeyStore') :-
	voucher(A, _, 'InteractiveMedia:021060e64b4a8dec:-771d6baa:106b928bdf1:-8000').


locationVoucher(A, B, C) :-
	locationVoucher(A, B, _, C),
	number(C).
locationVoucher(A, B, C) :-
	locationVoucher(A, B, C, D),
	not(number(C)),
	number(D).
locationVoucher(A, C, B) :-
	locationVoucher(A, B, C, D),
	not(number(B)),
	number(D).


voucher(A, B) :-
	locationVoucher(A, B).
voucher(A, B) :-
	socialVoucher(A, B).

:- dynamic publicKey/3.

publicKey('PublicKey:PanoplyKeyStore', 'PanoplyKeyStore', '.').

:- dynamic playerName/1.

playerName(yeager_laptop).
playerName(nsphere).
playerName(renata).
playerName(william).
playerName(amanda).
playerName(rowan).
playerName(oqo).
playerName(namsphere).
playerName('Gagarin').

:- dynamic access/2.

access(A, B) :-
	candidateSphere(A),
	teamMember(A),
	locationVoucher(B).

:- dynamic access/1.



eventSource(A, C) :-
	jpl_call(A, getSourceSphere, [], B),
	jpl_call(B, toString, [], C).

:- dynamic candidateInSphere/1.


:- dynamic visited/2.

visited('LocativeMedia0.8527841437650673:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000', 'InvertedFountain').
visited('LocativeMedia0.8527841437650673:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000', 'BombShelter').


voucher(A, B, C) :-
	locationVoucher(A, B, C).
voucher(A, B, C) :-
	socialVoucher(A, B, C).


initialize :-
	(   not(predicate_property(request(A), number_of_clauses(_)))
	->  not(predicate_property(request(A), (dynamic)))
	->  dynamic request/1
	).
initialize :-
	(   not(predicate_property(request(A, B), number_of_clauses(_)))
	->  not(predicate_property(request(A, B), (dynamic)))
	->  dynamic request/2
	).
initialize :-
	(   not(predicate_property(offer(A), number_of_clauses(_)))
	->  not(predicate_property(offer(A), (dynamic)))
	->  dynamic offer/1
	).
initialize :-
	(   not(predicate_property(offer(A, B), number_of_clauses(_)))
	->  not(predicate_property(offer(A, B), (dynamic)))
	->  dynamic offer/2
	).
initialize :-
	(   not(predicate_property(requestable(A), number_of_clauses(_)))
	->  not(predicate_property(requestable(A), (dynamic)))
	->  dynamic requestable/1
	).
initialize :-
	(   not(predicate_property(requestable(A, B), number_of_clauses(_)))
	->  not(predicate_property(requestable(A, B), (dynamic)))
	->  dynamic requestable/2
	).
initialize :-
	(   not(predicate_property(possess(A), number_of_clauses(_)))
	->  not(predicate_property(possess(A), (dynamic)))
	->  dynamic possess/1
	).
initialize :-
	(   not(predicate_property(possess(A, B), number_of_clauses(_)))
	->  not(predicate_property(possess(A, B), (dynamic)))
	->  dynamic possess/2
	).
initialize :-
	(   not(predicate_property(obey(A, B), number_of_clauses(_)))
	->  not(predicate_property(obey(A, B), (dynamic)))
	->  dynamic obey/2
	).
initialize :-
	(   not(predicate_property(action(A), number_of_clauses(_)))
	->  not(predicate_property(action(A), (dynamic)))
	->  dynamic action/1
	).
initialize :-
	(   not(predicate_property(action(A, B), number_of_clauses(_)))
	->  not(predicate_property(action(A, B), (dynamic)))
	->  dynamic action/2
	).
initialize :-
	(   not(predicate_property(action(A, B, C), number_of_clauses(_)))
	->  not(predicate_property(action(A, B, C), (dynamic)))
	->  dynamic action/3
	).
initialize :-
	(   not(predicate_property(action(A, B, C, D), number_of_clauses(_)))
	->  not(predicate_property(action(A, B, C, D), (dynamic)))
	->  dynamic action/4
	).
initialize :-
	(   not(predicate_property(sphere(A), number_of_clauses(_)))
	->  not(predicate_property(sphere(A), (dynamic)))
	->  dynamic sphere/1
	).
initialize :-
	(   not(predicate_property(localSphereID(A), number_of_clauses(_)))
	->  not(predicate_property(localSphereID(A), (dynamic)))
	->  dynamic localSphereID/1
	).
initialize :-
	(   not(predicate_property(negotiator(A), number_of_clauses(_)))
	->  not(predicate_property(negotiator(A), (dynamic)))
	->  dynamic negotiator/1
	).
initialize :-
	(   not(predicate_property(negotiator(A, B), number_of_clauses(_)))
	->  not(predicate_property(negotiator(A, B), (dynamic)))
	->  dynamic negotiator/2
	).
initialize :-
	(   not(predicate_property(member(A), number_of_clauses(_)))
	->  not(predicate_property(member(A), (dynamic)))
	->  dynamic member/1
	).
initialize :-
	(   not(predicate_property(candidateSphere(A), number_of_clauses(_)))
	->  not(predicate_property(candidateSphere(A), (dynamic)))
	->  dynamic candidateSphere/1
	).
initialize :-
	(   not(predicate_property(candidateInSphere(A), number_of_clauses(_)))
	->  not(predicate_property(candidateInSphere(A), (dynamic)))
	->  dynamic candidateInSphere/1
	).
initialize :-
	(   not(predicate_property(parentSphere(A), number_of_clauses(_)))
	->  not(predicate_property(parentSphere(A), (dynamic)))
	->  dynamic parentSphere/1
	).
initialize :-
	(   not(predicate_property(childSphere(A), number_of_clauses(_)))
	->  not(predicate_property(childSphere(A), (dynamic)))
	->  dynamic childSphere/1
	).
initialize :-
	(   not(predicate_property(relation(A), number_of_clauses(_)))
	->  not(predicate_property(relation(A), (dynamic)))
	->  dynamic relation/1
	).
initialize :-
	(   not(predicate_property(relation(A, B), number_of_clauses(_)))
	->  not(predicate_property(relation(A, B), (dynamic)))
	->  dynamic relation/2
	).
initialize :-
	(   not(predicate_property(object(A), number_of_clauses(_)))
	->  not(predicate_property(object(A), (dynamic)))
	->  dynamic object/1
	).
initialize :-
	(   not(predicate_property(access(A), number_of_clauses(_)))
	->  not(predicate_property(access(A), (dynamic)))
	->  dynamic access/1
	).
initialize :-
	(   not(predicate_property(access(A, B), number_of_clauses(_)))
	->  not(predicate_property(access(A, B), (dynamic)))
	->  dynamic access/2
	).
initialize :-
	(   not(predicate_property(certificate(A), number_of_clauses(_)))
	->  not(predicate_property(certificate(A), (dynamic)))
	->  dynamic certificate/1
	).
initialize :-
	(   not(predicate_property(voucher(A), number_of_clauses(_)))
	->  not(predicate_property(voucher(A), (dynamic)))
	->  dynamic voucher/1
	).
initialize :-
	(   not(predicate_property(locationVoucher(A), number_of_clauses(_)))
	->  not(predicate_property(locationVoucher(A), (dynamic)))
	->  dynamic locationVoucher/1
	).
initialize :-
	(   not(predicate_property(locationVoucher(A, B), number_of_clauses(_)))
	->  not(predicate_property(locationVoucher(A, B), (dynamic)))
	->  dynamic locationVoucher/2
	).
initialize :-
	(   not(predicate_property(voucher(A, B), number_of_clauses(_)))
	->  not(predicate_property(voucher(A, B), (dynamic)))
	->  dynamic voucher/2
	).
initialize :-
	(   not(predicate_property(voucher(A, B, C), number_of_clauses(_)))
	->  not(predicate_property(voucher(A, B, C), (dynamic)))
	->  dynamic voucher/3
	).
initialize :-
	(   not(predicate_property(sphereState(A, B), number_of_clauses(_)))
	->  not(predicate_property(sphereState(A, B), (dynamic)))
	->  dynamic sphereState/2
	).
initialize :-
	(   not(predicate_property(file(A, B), number_of_clauses(_)))
	->  not(predicate_property(file(A, B), (dynamic)))
	->  dynamic file/2
	).
initialize :-
	(   not(predicate_property(location(A), number_of_clauses(_)))
	->  not(predicate_property(location(A), (dynamic)))
	->  dynamic location/1
	).
initialize :-
	(   not(predicate_property(location(A, B), number_of_clauses(_)))
	->  not(predicate_property(location(A, B), (dynamic)))
	->  dynamic location/2
	).
initialize :-
	(   not(predicate_property(doorOpen(A), number_of_clauses(_)))
	->  not(predicate_property(doorOpen(A), (dynamic)))
	->  dynamic doorOpen/1
	).
initialize :-
	(   not(predicate_property(networkApp(A), number_of_clauses(_)))
	->  not(predicate_property(networkApp(A), (dynamic)))
	->  dynamic networkApp/1
	).
initialize :-
	(   not(predicate_property(running(A), number_of_clauses(_)))
	->  not(predicate_property(running(A), (dynamic)))
	->  dynamic running/1
	).

:- dynamic locationVoucher/1.

locationVoucher(A) :-
	locationVoucher(A, _).
locationVoucher(lv).


closedPort(L, E) :-
	(   negotiator(_, A)
	;   childSphere(A)
	),
	ipAddress(A, B),
	atom_concat('nmap -sS ', B, C),
	atom_concat(C, ' -p ', D),
	atom_concat(D, E, F),
	atom_concat(F, ' | grep ', G),
	atom_concat(G, E, H),
	atom_concat(H, '/tcp', I),
	action(run, I, J),
	string_to_atom(J, K),
	kthToken(K, open, 1),
	action(L, order, closePort, E).
closedPort(_, E) :-
	(   negotiator(_, A)
	;   childSphere(A)
	),
	ipAddress(A, B),
	atom_concat('nmap -sS ', B, C),
	atom_concat(C, ' -p ', D),
	atom_concat(D, E, F),
	atom_concat(F, ' | grep ', G),
	atom_concat(G, E, H),
	atom_concat(H, '/tcp', I),
	action(run, I, J),
	string_to_atom(J, K),
	(   kthToken(K, filtered, 1)
	;   kthToken(K, closed, 1)
	).

:- dynamic location/1.


:- dynamic parentSphere/1.



numRelatives(_, A) :-
	numChildren(B),
	numParents(C),
	A is B+C.


eventType(A, C) :-
	jpl_call(A, getTypeVal, [], B),
	jpl_call('panoply.event.EventType', getName, [B], C).

:- dynamic negotiator/1.



socialVoucherDuration(259200000).


socialVoucher(A, B) :-
	socialVoucher(A, B, _).

:- dynamic negotiating/1.



voucher(A) :-
	locationVoucher(A).
voucher(A) :-
	socialVoucher(A).

:- dynamic negotiator/2.



action(pass, event, A) :-
	jpl_call('panoply.policy.EventPolicyMediator', currentEvent, [A], B),
	eventType(B, D),
	eventSubType(B, E),
	eventUserType(B, F),
	eventSource(B, C),
	condition(C, D, E, F).
action(run, A, I) :-
	jpl_call('panoply.policy.Helper', generateTemporaryFileName, [], C),
	atom_concat(A, ' 1> ', B),
	atom_concat(B, C, D),
	shell(D),
	open(C, read, E),
	(   readFile(E, F)
	->  close(E),
	    delete_file(C)
	),
	string_length(F, G),
	(   G>0
	->  H is G-1,
	    sub_string(F, 0, H, 1, I)
	;   G==0
	->  I=''
	).

:- dynamic childSphere/1.

childSphere('nsphere:11d1def534ea1be0:-2ce02feb:104f3f20470:-8000').

:- dynamic relation/2.



eventSubType(A, C) :-
	jpl_call(A, getSubType, [], B),
	jpl_call(B, toString, [], C).

:- dynamic member/1.

member(A) :-
	candidateSphere(A),
	teamMember(A),
	numChildren(B),
	maxChildren(C),
	B<C.


locationVoucherDuration(360000).

:- dynamic update/0.

update :-
	(   remoteApp(A),
	    location(A, 'LASR'),
	    numLocationsVisited(A, B),
	    B<4,
	    not(visited(A, 'InvertedFountain')),
	    nextPred('LASR', C),
	    atom_concat('Head off immediately to ', C, D)
	->  jpl_call('panoply.policy.Helper', execAction, ['Hint', A, D], true)
	).
update :-
	(   remoteApp(A),
	    location(A, 'InvertedFountain')
	->  jpl_call('panoply.policy.Helper', execAction, ['Alert', A, 'Amanda'], true)
	).
update :-
	(   remoteApp(A),
	    location(A, 'BoelterGarden')
	->  jpl_call('panoply.policy.Helper', execAction, ['Hint', A, 'Stroll by the Inverted Fountain'], true)
	).
update :-
	(   remoteApp(A),
	    location(A, 'Janss'),
	    not(visited(A, 'Royce'))
	->  jpl_call('panoply.policy.Helper', execAction, ['Hint', A, 'Check out the concert playing at Royce Hall'], true)
	).
update :-
	(   negotiator(_, A),
	    not(negotiating(A))
	->  assert(negotiating(A))
	).
update :-
	(   not(negotiator(_, A)),
	    negotiating(A)
	->  retract(negotiating(A))
	).
update :-
	(   not(negotiating(A))
	->  location(A, B)
	->  retract(location(A, B))
	).

:- dynamic possess/2.


:- dynamic offer/1.



send_event(A, C, F, I) :-
	string_concat(A, :, B),
	string_concat(B, C, D),
	string_concat(D, :, E),
	string_concat(E, F, G),
	string_to_atom(G, H),
	jpl_call('panoply.policy.Helper', execAction, ['Event', H, I], true).


socialVoucher(A, B, C) :-
	socialVoucher(A, B, C, _),
	not(number(C)).
socialVoucher(A, B, D) :-
	localSphereID(C),
	socialVoucher(A, B, C, D).


locationVoucher(A, B) :-
	locationVoucher(A, B, _),
	not(number(B)).
locationVoucher(A, C) :-
	localSphereID(B),
	locationVoucher(A, B, C).
