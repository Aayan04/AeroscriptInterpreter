grammar AeroScript;

@header {
package no.uio.aeroscript.antlr;
}

// lexer
WS           : [ \t\r\n\u000C]+ -> channel(HIDDEN);
COMMENT      : '/*' .*? '*/' -> channel(HIDDEN) ;
LINE_COMMENT : '//' ~[\r\n]* -> channel(HIDDEN) ;

ARROW   : '->';
LCURL   : '{';
RCURL   : '}';
LSQUARE : '[';
RSQUARE : ']';
LPAREN  : '(';
RPAREN  : ')';

NEG     : '--';
SEMI    : ';';
COMMA   : ',';
GREATER : '>';

PLUS    : '+';
MINUS   : '-';
TIMES   : '*';

RANDOM    : 'random';
POINT     : 'point';
RETURN    : 'return';
TO        : 'to';
BASE      : 'base';
MOVE      : 'move';
BY        : 'by';
FOR       : 'for';
SECONDS   : 'seconds';
AT        : 'at';
SPEED     : 'speed';
TURN      : 'turn';
LEFT      : 'left';
RIGHT     : 'right';
ASCEND    : 'ascend';
DESCEND   : 'descend';
GROUND    : 'ground';
IMPLEMENT : 'implement';

// New keywords for Oblig 3
ON        : 'on';
OBSTACLE  : 'obstacle';
LOW       : 'low';
BATTERY   : 'battery';
MESSAGE   : 'message';

ID     : [a-zA-Z_]+;
NUMBER : [0-9]+('.'[0-9]+)?;

//parser

program
  : execution+                            #ProgramMany
  ;

execution
  : ARROW? name=ID modeBlock (ARROW nextName=ID)?              #Exec
  ;

modeBlock
  : LCURL statement* RCURL                #ModeBlk
  ;

statement
  : action                                 #Stmt
  | reaction                               #ReactionStmt
  | execution                              #ExecutionStmt
  ;

reaction
  : ON event ARROW target=ID              #ReactionRule
  ;

event
  : OBSTACLE                              #ObstacleEvent
  | LOW BATTERY                           #LowBatteryEvent
  | MESSAGE LSQUARE id=ID RSQUARE         #MessageEvent
  ;

/* --- Actions med labels --- */
action
  : RETURN TO BASE                                        #ActReturnBase
  | MOVE TO POINT p=point tail=optTimeOrSpeed?            #ActMoveToPoint
  | MOVE BY dist=expression tail=optTimeOrSpeed?          #ActMoveBy
  | TURN dir=(LEFT|RIGHT)? BY angle=expression sp=optSpeed? #ActTurn
  | ASCEND BY dist=expression tail=optTimeOrSpeed?        #ActAscend
  | DESCEND BY dist=expression tail=optTimeOrSpeed?       #ActDescend
  | DESCEND TO GROUND                                     #ActDescendGround
  ;

/* Felles opsjon: enten varighet ELLER fart */
optTimeOrSpeed
  : FOR t=expression SECONDS                              #TailTime
  | AT SPEED s=expression                                 #TailSpeed
  ;

/* Kun fart (for TURN) */
optSpeed
  : AT SPEED s=expression                                 #OnlySpeed
  ;

/* Uttrykk – samme etiketter som før */
expression
  : NEG expression                               #NegExp
  | left=expression TIMES  right=expression      #TimesExp
  | left=expression PLUS   right=expression      #PlusExp
  | left=expression MINUS  right=expression      #MinusExp
  | NUMBER                                        #NumExp
  | RANDOM range                                  #RangeExp
  | POINT point                                   #PointExp
  | LPAREN expression RPAREN                      #ParentExp
  ;

point
  : LPAREN left=expression COMMA right=expression RPAREN
  ;

range
  : LSQUARE left=expression COMMA right=expression RSQUARE
  ;
