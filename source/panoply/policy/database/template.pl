% GENERAL GUIDELINES:
% -------------------

% Operators allowed in the body of a clause: {AND(,) , IMPLICATION(->) , UNIFICATION(=)};
% Operators not permitted in the body of a clause: {OR(;)};
% This is because we want to pick out every possible combination of  SOP expressions using the 'clause' predicate. Use multiple separate clause definitions instead.

% Statements should be written in such a way as to allow the Prolog engine to terminate ALWAYS when a query is processed.
% Therefore, reflexive, symmetric or transitive rule definitions should be avoided as they could make the Prolog engine recurse or loop infinitely long.
% We use NEGATION is FAILURE, i.e. if it is not asserted, or if it is not provable within the given set of rules, it is 'false'.

% WHEN is a given statement TRUE?
% WHEN is a given statement FALSE?
% Statements could conflict because modifications and additions could state or signify the opposite of earlier specified (default) statements. Therefore certain queries could result in both positive and negative answers.
% The query processor must be programmed in such a way as to return the right answer, and policy modifications should be done in such a way that leaves no ambiguity.
% The policy statements should be specified in such a way and with such operators that their semantics become clear, and we can specify defaults, negations, exceptions, subsets and particulars.

% Use sphere name as first argument always (a convention we choose); the local sphere name is referred to only in 'localSphereID', since any other predicate definition without a sphere name (which would normally need one) automatically defaults to a local reference.

% Predicate indicating what is a valid sphere.
	sphere(SphereName).

% Predicate indicating local sphere name.
% i.e. sphere on which the Prolog engine is running.
	localSphereID(SphereName).

% Predicate indicating what is a valid sphere member.
% We can also define rules in addition to facts.
	member(SphereName).

% Predicate indicating what spheres are currently candidates.
% Could define rules for this if needed.
	candidateSphere(SphereName).

% Predicate indicating sphere with which a negotiation session
% is currently under way.
	negotiator(SphereName).
	negotiator(ThreadName, SphereName).

% Predicates for asserting sphere relationships.
% Parent and child relationships are basic ('direct' links).
% relation/1 defines relation with local sphere.
	parentSphere(ParentSphereName).
	childSphere(ChildSphereName).
	relation(SphereName) :-
		parentSphere(SphereName).
	relation(SphereName) :-
		childSphere(SphereName).
% relation/2 defines relation between any two spheres.
	relation(SphereName, AnotherSphereName).
% We need two separate rules for each recursion (parent, child)
% so that we don't have to define a symmetric rule, which will
% lead to infinite recursive loops.
	relation(SphereName) :-
		parentSphere(OtherSphereName),
		relation(OtherSphereName, SphereName).
	relation(SphereName) :-
		parentSphere(OtherSphereName),
		relation(SphereName, OtherSphereName).
	relation(SphereName) :-
		childSphere(OtherSphereName),
		relation(OtherSphereName, SphereName).
	relation(SphereName) :-
		childSphere(OtherSphereName),
		relation(SphereName, OtherSphereName).

% Predicate asserting that a sphere is allowed to perform an action.
% We can define rules in addition to asserting facts for action/2.
	action(ActionTypeOrName).
	action(SphereName, ActionTypeOrName).

% Predicate indicating what is an object.
% physicalResource and informationResource can be further defined.
	object(ObjectTypeOrName).
	object(ObjectType) :-
		physicalResource(ResourceName).
	object(ObjectType) :-
		informationResource(ResourceName).

% Predicate indicating possessed resource, either by the
% local sphere or by a remote sphere.
	possess(ResourceName).
	possess(SphereName, ResourceName).

% Predicate indicating access to a local object.
% We can define rules in addition to asserting facts for access/2.
	access(ResourceName).
	access(SphereName, ResourceName).

% Lower level predicates about objects.
% Some predicates could be calls to foreign (Java) methods, like 'testValidity' and 'encryption'. 
	certificate(CertName).
	validCertificate(CertName) :-
		certificate(CertName),
		testValidity(Certname).

	voucher(Vouchername).
	locationVoucher(LocationVoucherName).
	
	sphereState(Variable, Value).

	file(FileURL).
	encrypted(PlainText, EncryptedText).

	localEmailID(EmailID).

% Meta-predicates, for higher order reasoning used by the controller
	requestable(ActionOrObjectPredicate).
	requestable(ActionOrObjectPredicate, SphereName).
