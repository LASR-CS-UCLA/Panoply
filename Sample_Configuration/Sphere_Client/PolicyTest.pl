:- dynamic(eum/1).
bum(cool,rod).
%bum(tool,grod).
mum(dummy).

cum(prod).
%cum(grod).
cum(mool).
cum(X) :-
		clum(X),mum(Y).
clum(grod).

dum(fool).

eum(mool).
%eum(prod).

mem(S) :-
		bum(S,T),
		cum(T).
		
mem(S) :-
		dum(S),
		eum(T).

bum(S,T) :-
		eum(T),
		fum(S,T).

bum(S,T) :-
		clum(T),
		fum(S,T).

fum(fool,bod).
		
negotiator(tool).
negotiator(sph,tool).
certificate(boelter).

member(X) :-
		possess(X,certificate(Y)).

requestable(possess).
requestable(cum).
%requestable(dum).
requestable(fum).
%requestable(bum).
%global(clum).
global(cum).
global(bum).
global(eum).
global(grod).
%global(X):-eum(X).
