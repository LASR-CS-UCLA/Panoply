%% There are entities which have access to resources.
%% Access can be explicitly specified by mapping entity to resource, or by specifying access control rules based on role names.

access(rama, tV).
access(rama, radio).
access(jaideep, tV).

possess(rama, uCLA).
possess(rama, cSD).
possess(jaideep, uCLA).
possess(jaideep, cSD).

delegator(jaideep,rama).

access(X,Y) :-
	possess(X,delegation),delegator(Y,X).
