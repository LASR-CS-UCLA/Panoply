ints(K,Max,Min) :-
	Max>Min -> (K=Max).
ints(K,Max,Min) :-
	Max>Min -> (Max1 is Max-1,ints(K,Max1,Min)).
ints(K,Max,Min) :-
	Max=Min -> (K=Max).
ints(K,Max,Min) :-
	Max<Min -> (K=Max).
