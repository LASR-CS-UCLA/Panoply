sumList(L,S) :-
	length(L,1),L=[S|L1].

sumList(L,S) :-
	length(L,K),K>1,
	L=[F|L1],
	sumList(L1,S2),S is F+S2.
