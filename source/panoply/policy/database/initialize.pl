negative(Pred,N) :- functor(Pred,F,A),string_concat('not_',F,N).

numChildren(N) :-
	jpl_call('panoply.policy.PolicyEngine','countFacts',['childSphere(C)'],N).
%	jpl_call('panoply.policy.Helper','countFacts',['childSphere(C)'],N).

numParents(N) :-
	jpl_call('panoply.policy.PolicyEngine','countFacts',['parentSphere(C)'],N).
%	jpl_call('panoply.policy.Helper','countFacts',['parentSphere(C)'],N).

numRelatives(D,N) :-
	numChildren(C),
	numParents(P),
	N is (C+P).

sphereName(SID,N) :-
	jpl_call('panoply.policy.Helper','sphereName',[SID],N).

relation(R) :-
	childSphere(R).

relation(R) :-
	parentSphere(R).

requestable(possess).
requestable(action).
requestable(memberIn).
%requestable(member).
requestable(location).
requestable(Pred) :-
	stateToRequest(Pred,OtherPred),
	requestable(OtherPred).

stateToRequest(memberIn,member).
statePred(member).

global(locationVoucher).
global(socialVoucher).
global(voucher).
global(location).
global(printer).
global(file).
global(mediaFile).
global(F) :-
	file(F,P),not(publicKey(K,F,P)).
global(S) :-
	sphere(S).
global(S) :-
	number(S).

voucher(V) :- locationVoucher(V).
voucher(V) :- socialVoucher(V).
voucher(V,G) :- locationVoucher(V,G).
voucher(V,G) :- socialVoucher(V,G).
voucher(V,G,Ver) :- locationVoucher(V,G,Ver).
voucher(V,G,Ver) :- socialVoucher(V,G,Ver).
voucher(V,G,Ver,Vee) :- locationVoucher(V,G,Ver,Vee).
voucher(V,G,Ver,Vee) :- socialVoucher(V,G,Ver,Vee).
voucher(V,G,Ver,Vee,Dur) :- locationVoucher(V,G,Ver,Vee,Dur).
voucher(V,G,Ver,Vee,Dur) :- socialVoucher(V,G,Ver,Vee,Dur).

locationVoucher(V) :- locationVoucher(V,C).
locationVoucher(V,C) :- locationVoucher(V,C,C1),not(number(C)).
locationVoucher(V,C,C1) :- locationVoucher(V,C,C2,C1),number(C1).
locationVoucher(V,C,C1) :- locationVoucher(V,C,C1,C2),not(number(C1)),number(C2).
locationVoucher(V,C,C1) :- locationVoucher(V,C1,C,C2),not(number(C1)),number(C2).
locationVoucher(V,Vee) :- localSphereID(Ver),locationVoucher(V,Ver,Vee).

socialVoucher(V) :- socialVoucher(V,G).
socialVoucher(V,G) :- socialVoucher(V,G,C).
socialVoucher(V,G,C) :- socialVoucher(V,G,C,C1),not(number(C)).
socialVoucher(V,G,C,C1) :- socialVoucher(V,G,C,C2,C1),number(C1).
socialVoucher(V,G,C,C1) :- socialVoucher(V,G,C,C1,C2),not(number(C1)),number(C2).
socialVoucher(V,G,C,C1) :- socialVoucher(V,G,C1,C,C2),not(number(C1)),number(C2).
socialVoucher(V,G,Vee) :- localSphereID(Ver),socialVoucher(V,G,Ver,Vee).

locationVoucherDuration(360000).
socialVoucherDuration(259200000).

eventType(E,T) :-
	jpl_call(E,'getTypeVal',[],V),
	jpl_call('panoply.event.EventType','getName',[V],T).

eventSubType(E,ST) :-
	jpl_call(E,'getSubType',[],EST),
	jpl_call(EST,'toString',[],ST).

eventUserType(E,UT) :-
	jpl_call(E,'getUserType',[],UT).

eventSource(E,So) :-
%	jpl_get(E,sourcesphere,SID),
	jpl_call(E,getSourceSphere,[],SID),
	jpl_call(SID,toString,[],So).

readFile(S,'') :-
        at_end_of_stream(S).

readFile(S,R) :-
        not(at_end_of_stream(S)),
        get_char(S,C),
        readFile(S,T),
        atom_concat(C,T,R).

action(pass,event,EID) :-
	jpl_call('panoply.policy.EventPolicyMediator','currentEvent',[EID],E),
%action(pass,event) :-
%	jpl_call('panoply.policy.EventPolicyMediator','currentEvent',[],E),
	eventType(E,T),
	eventSubType(E,ST),
	eventUserType(E,UT),
	eventSource(E,So),
	condition(So,T,ST,UT).

action(run,Prog) :-
	shell(Prog,0).

action(run,Prog) :-
	file(Prog,Dir),
	atom_concat(Dir,'/',COM1),
	atom_concat(COM1,Prog,COM),
	shell(COM,0).

action(run,Prog,Result) :-
	jpl_call('panoply.policy.Helper','generateTemporaryFileName',[],TF),
	atom_concat(Prog,' 1> ',C1),
	atom_concat(C1,TF,C),
	shell(C),
	open(TF,read,Stream),
	(readFile(Stream,Result1) ->
		(close(Stream),
		delete_file(TF))),
	string_length(Result1,L),
	((L>0 -> 
		(L1 is L-1,
		sub_string(Result1,0,L1,1,Result))) ;
	 (L==0 -> 
		(Result=''))).

action(run,Prog,Result) :-
	file(Prog,Dir),
	atom_concat(Dir,'/',Prog1),
	atom_concat(Prog1,Prog,Prog2),
	jpl_call('panoply.policy.Helper','generateTemporaryFileName',[],TF),
	atom_concat(Prog2,' 1> ',C1),
	atom_concat(C1,TF,C),
	shell(C),
	open(TF,read,Stream),
	(readFile(Stream,Result1) ->
		(close(Stream),
		delete_file(TF))),
	string_length(Result1,L),
	((L>0 -> 
		(L1 is L-1,
		sub_string(Result1,0,L1,1,Result))) ;
	 (L==0 -> 
		(Result=''))).

action(play,File) :-
	atom_concat('mplayer ',File,C),
	shell(C,0).

action(prohibit,sound) :- true.
%	shell('amixer set Master mute',0).

action(permit,sound) :-
	shell('amixer set Master 100% unmute',0).

action(play,sound) :-
	shell('amixer set Master 100% unmute',0).

closedPort(S,Po) :-
	(negotiator(Thr,G);childSphere(G)),
	ipAddress(G,IP),
%	atom_concat('nmap -sS localhost -p ',Po,C1),
	atom_concat('nmap -sS ',IP,C0),
	atom_concat(C0,' -p ',CP),
	atom_concat(CP,Po,C1),
	atom_concat(C1,' | grep ',C2),
	atom_concat(C2,Po,C3),
%	atom_concat(C3,'/tcp | cut -f 2 -d \' \'',C),
%	action(run,C,'open'),
	atom_concat(C3,'/tcp',C),
	action(run,C,Result),
	string_to_atom(Result,Res),
	kthToken(Res,'open',1),
	action(S,order,closePort,Po).

closedPort(S,Po) :-
	(negotiator(Thr,G);childSphere(G)),
	ipAddress(G,IP),
%	atom_concat('nmap -sS localhost -p ',Po,C1),
	atom_concat('nmap -sS ',IP,C0),
	atom_concat(C0,' -p ',CP),
	atom_concat(CP,Po,C1),
	atom_concat(C1,' | grep ',C2),
	atom_concat(C2,Po,C3),
%	atom_concat(C3,'/tcp | cut -f 2 -d \' \'',C),
	atom_concat(C3,'/tcp',C),
	action(run,C,Result),
	string_to_atom(Result,Res),
	(kthToken(Res,'filtered',1) ;
	 kthToken(Res,'closed',1)).
%	(action(run,C,'filtered') ;
%	 action(run,C,'closed')).

kthToken(Str,Tok,K) :-
	jpl_new('java.util.StringTokenizer',[Str,' \t'],ST),
	kthTokenStrTok(ST,Tok,K),
	term_to_atom(Tok,Token).

kthTokenStrTok(ST,Tok,0) :-
	jpl_call(ST,'hasMoreTokens',[],@true),
	jpl_call(ST,'nextToken',[],Tok).

kthTokenStrTok(ST,Tok,K) :-
	K > 0,
	jpl_call(ST,'hasMoreTokens',[],@true),
	jpl_call(ST,'nextToken',[],NextTok),
	K1 is K-1,
	kthTokenStrTok(ST,Tok,K1).
	
atom_to_num(A,N) :-
	atom_chars(A,C),
	number_chars(N,C).

send_event(EventType,EventSubType,UserType) :-
	string_concat(EventType,':',S1),
	string_concat(S1,EventSubType,S2),
	string_concat(S2,':',S3),
	string_concat(S3,UserType,S),
	string_to_atom(S,E),
	jpl_call('panoply.policy.Helper','execAction',['Event',E,'-1'],true).

send_event(EventType,EventSubType,UserType,Time) :-
	string_concat(EventType,':',S1),
	string_concat(S1,EventSubType,S2),
	string_concat(S2,':',S3),
	string_concat(S3,UserType,S),
	string_to_atom(S,E),
	jpl_call('panoply.policy.Helper','execAction',['Event',E,Time],true).
%	alarm(Time,jpl_call('panoply.policy.Helper','execAction',['Event',E,'-1'],true),Id).

initialize :-
	not(predicate_property(request(V1),number_of_clauses(N))) ->
		(not(predicate_property(request(V1),dynamic)) ->
			dynamic(request/1)).

initialize :-
	not(predicate_property(request(V1,V2),number_of_clauses(N))) ->
		(not(predicate_property(request(V1,V2),dynamic)) ->
			dynamic(request/2)).

initialize :-
	not(predicate_property(offer(V1),number_of_clauses(N))) ->
		(not(predicate_property(offer(V1),dynamic)) ->
			dynamic(offer/1)).

initialize :-
	not(predicate_property(offer(V1,V2),number_of_clauses(N))) ->
		(not(predicate_property(offer(V1,V2),dynamic)) ->
			dynamic(offer/2)).

initialize :-
	not(predicate_property(requestable(V1),number_of_clauses(N))) ->
		(not(predicate_property(requestable(V1),dynamic)) ->
			dynamic(requestable/1)).

initialize :-
	not(predicate_property(requestable(V1,V2),number_of_clauses(N))) ->
		(not(predicate_property(requestable(V1,V2),dynamic)) ->
			dynamic(requestable/2)).

initialize :-
	not(predicate_property(possess(V1),number_of_clauses(N))) ->
		(not(predicate_property(possess(V1),dynamic)) ->
			dynamic(possess/1)).

initialize :-
	not(predicate_property(possess(V1,V2),number_of_clauses(N))) ->
		(not(predicate_property(possess(V1,V2),dynamic)) ->
			dynamic(possess/2)).

initialize :-
	not(predicate_property(obey(V1,V2),number_of_clauses(N))) ->
		(not(predicate_property(obey(V1,V2),dynamic)) ->
			dynamic(obey/2)).

initialize :-
	not(predicate_property(action(V1),number_of_clauses(N))) ->
		(not(predicate_property(action(V1),dynamic)) ->
			dynamic(action/1)).

initialize :-
	not(predicate_property(action(V1,V2),number_of_clauses(N))) ->
		(not(predicate_property(action(V1,V2),dynamic)) ->
			dynamic(action/2)).

initialize :-
	not(predicate_property(action(V1,V2,V3),number_of_clauses(N))) ->
		(not(predicate_property(action(V1,V2,V3),dynamic)) ->
			dynamic(action/3)).

initialize :-
	not(predicate_property(action(V1,V2,V3,V4),number_of_clauses(N))) ->
		(not(predicate_property(action(V1,V2,V3,V4),dynamic)) ->
			dynamic(action/4)).

initialize :-
	not(predicate_property(sphere(V1),number_of_clauses(N))) ->
		(not(predicate_property(sphere(V1),dynamic)) ->
			dynamic(sphere/1)).

initialize :-
	not(predicate_property(localSphereID(V1),number_of_clauses(N))) ->
		(not(predicate_property(localSphereID(V1),dynamic)) ->
			dynamic(localSphereID/1)).

initialize :-
	not(predicate_property(negotiator(V1),number_of_clauses(N))) ->
		(not(predicate_property(negotiator(V1),dynamic)) ->
			dynamic(negotiator/1)).

initialize :-
	not(predicate_property(negotiator(V1,V2),number_of_clauses(N))) ->
		(not(predicate_property(negotiator(V1,V2),dynamic)) ->
			dynamic(negotiator/2)).

initialize :-
	not(predicate_property(member(V1),number_of_clauses(N))) ->
		(not(predicate_property(member(V1),dynamic)) ->
			dynamic(member/1)).

initialize :-
	not(predicate_property(candidateSphere(V1),number_of_clauses(N))) ->
		(not(predicate_property(candidateSphere(V1),dynamic)) ->
			dynamic(candidateSphere/1)).

initialize :-
	not(predicate_property(candidateInSphere(V1),number_of_clauses(N))) ->
		(not(predicate_property(candidateInSphere(V1),dynamic)) ->
			dynamic(candidateInSphere/1)).

initialize :-
	not(predicate_property(parentSphere(V1),number_of_clauses(N))) ->
		(not(predicate_property(parentSphere(V1),dynamic)) ->
			dynamic(parentSphere/1)).

initialize :-
	not(predicate_property(childSphere(V1),number_of_clauses(N))) ->
		(not(predicate_property(childSphere(V1),dynamic)) ->
			dynamic(childSphere/1)).

initialize :-
	not(predicate_property(relation(V1),number_of_clauses(N))) ->
		(not(predicate_property(relation(V1),dynamic)) ->
			dynamic(relation/1)).

initialize :-
	not(predicate_property(relation(V1,V2),number_of_clauses(N))) ->
		(not(predicate_property(relation(V1,V2),dynamic)) ->
			dynamic(relation/2)).

initialize :-
	not(predicate_property(object(V1),number_of_clauses(N))) ->
		(not(predicate_property(object(V1),dynamic)) ->
			dynamic(object/1)).

initialize :-
	not(predicate_property(access(V1),number_of_clauses(N))) ->
		(not(predicate_property(access(V1),dynamic)) ->
			dynamic(access/1)).

initialize :-
	not(predicate_property(access(V1,V2),number_of_clauses(N))) ->
		(not(predicate_property(access(V1,V2),dynamic)) ->
			dynamic(access/2)).

initialize :-
	not(predicate_property(certificate(V1),number_of_clauses(N))) ->
		(not(predicate_property(certificate(V1),dynamic)) ->
			dynamic(certificate/1)).

initialize :-
	not(predicate_property(voucher(V1),number_of_clauses(N))) ->
		(not(predicate_property(voucher(V1),dynamic)) ->
			dynamic(voucher/1)).

initialize :-
	not(predicate_property(locationVoucher(V1),number_of_clauses(N))) ->
		(not(predicate_property(locationVoucher(V1),dynamic)) ->
			dynamic(locationVoucher/1)).

initialize :-
	not(predicate_property(locationVoucher(V1,V2),number_of_clauses(N))) ->
		(not(predicate_property(locationVoucher(V1,V2),dynamic)) ->
			dynamic(locationVoucher/2)).

initialize :-
	not(predicate_property(voucher(V1,V2),number_of_clauses(N))) ->
		(not(predicate_property(voucher(V1,V2),dynamic)) ->
			dynamic(voucher/2)).

initialize :-
	not(predicate_property(voucher(T,V1,V2),number_of_clauses(N))) ->
		(not(predicate_property(voucher(T,V1,V2),dynamic)) ->
			dynamic(voucher/3)).

initialize :-
	not(predicate_property(sphereState(V1,V2),number_of_clauses(N))) ->
		(not(predicate_property(sphereState(V1,V2),dynamic)) ->
			dynamic(sphereState/2)).

initialize :-
	not(predicate_property(file(V1,V2),number_of_clauses(N))) ->
		(not(predicate_property(file(V1,V2),dynamic)) ->
			dynamic(file/2)).

initialize :-
	not(predicate_property(location(V1),number_of_clauses(N))) ->
		(not(predicate_property(location(V1),dynamic)) ->
			dynamic(location/1)).

initialize :-
	not(predicate_property(location(V1,V2),number_of_clauses(N))) ->
		(not(predicate_property(location(V1,V2),dynamic)) ->
			dynamic(location/2)).

initialize :-
	not(predicate_property(doorOpen(V1),number_of_clauses(N))) ->
		(not(predicate_property(doorOpen(V1),dynamic)) ->
			dynamic(doorOpen/1)).

initialize :-
	not(predicate_property(networkApp(V1),number_of_clauses(N))) ->
		(not(predicate_property(networkApp(V1),dynamic)) ->
			dynamic(networkApp/1)).

initialize :-
	not(predicate_property(running(V1),number_of_clauses(N))) ->
		(not(predicate_property(running(V1),dynamic)) ->
			dynamic(running/1)).
