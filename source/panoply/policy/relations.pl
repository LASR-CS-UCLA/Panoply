brother(X,Y) :-
	Z=fatherOf(X),
	Z=fatherOf(Y).

brother(X,Y) :-
	Z=motherOf(X),
	Z=motherOf(Y).

brother(ram, shyam).

X = brotherOf(Y).

reena is motherOf(shyam).
reena is motherOf(jai).

som is fatherOf(ram).
som is fatherOf(kuldip).
