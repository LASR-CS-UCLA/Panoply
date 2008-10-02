maxDiskSpaceNeeded(16000).
minDiskSpaceNeeded(6000).
diskSpaceDecrement(1000).
ints(K,Max,Min) :-
        Max>Min -> (K=Max).
ints(K,Max,Min) :-
        diskSpaceDecrement(Dec),
        Max>Min -> (Max1 is Max-Dec,ints(K,Max1,Min)).
ints(K,Max,Min) :-
        Max=Min -> (K=Max).
ints(K,Max,Min) :-
        Max<Min -> (K=Max).
