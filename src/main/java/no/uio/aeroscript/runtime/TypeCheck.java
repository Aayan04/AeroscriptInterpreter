package no.uio.aeroscript.runtime;

import no.uio.aeroscript.ast.expr.*;
import no.uio.aeroscript.ast.stmt.*;
import no.uio.aeroscript.error.TypeError;
import no.uio.aeroscript.type.Type;

import java.util.ArrayList;


public class TypeCheck {
    
    public static void typeCheck(ArrayList<Execution> executions) {
        for (Execution exec : executions) {
            typeCheckExecution(exec);
        }
    }
    
    private static void typeCheckExecution(Execution exec) {
        for (Statement stmt : exec.getStatements()) {
            typeCheckStatement(stmt);
        }
    }
    
    private static void typeCheckStatement(Statement stmt) {
        if (stmt instanceof ReturnToBase) {
            return;
        }
        
        if (stmt instanceof DescendToGround) {
            return;
        }
        
        if (stmt instanceof MoveToPoint moveToPoint) {
            Type xType = typeCheckExpression(moveToPoint.getX());
            Type yType = typeCheckExpression(moveToPoint.getY());
            
            if (xType != Type.NUM) {
                throw new TypeError("Move to point: x-koordinat må være NUM, fikk " + xType);
            }
            if (yType != Type.NUM) {
                throw new TypeError("Move to point: y-koordinat må være NUM, fikk " + yType);
            }
            
            Expression duration = moveToPoint.getDuration();
            Expression speed = moveToPoint.getSpeed();
            if (duration != null) {
                Type durationType = typeCheckExpression(duration);
                if (durationType != Type.NUM) {
                    throw new TypeError("Move to point: varighet må være NUM, fikk " + durationType);
                }
            }
            if (speed != null) {
                Type speedType = typeCheckExpression(speed);
                if (speedType != Type.NUM) {
                    throw new TypeError("Move to point: hastighet må være NUM, fikk " + speedType);
                }
            }
            return;
        }
        
        if (stmt instanceof MoveBy moveBy) {
            Type deltaType = typeCheckExpression(moveBy.getDelta());
            if (deltaType != Type.NUM) {
                throw new TypeError("Move by: avstand må være NUM, fikk " + deltaType);
            }
            
            Expression duration = moveBy.getDuration();
            Expression speed = moveBy.getSpeed();
            if (duration != null) {
                Type durationType = typeCheckExpression(duration);
                if (durationType != Type.NUM) {
                    throw new TypeError("Move by: varighet må være NUM, fikk " + durationType);
                }
            }
            if (speed != null) {
                Type speedType = typeCheckExpression(speed);
                if (speedType != Type.NUM) {
                    throw new TypeError("Move by: hastighet må være NUM, fikk " + speedType);
                }
            }
            return;
        }
        
        if (stmt instanceof Turn turn) {
            Type angleType = typeCheckExpression(turn.getAngle());
            if (angleType != Type.NUM) {
                throw new TypeError("Turn: vinkel må være NUM, fikk " + angleType);
            }
            
            Expression speed = turn.getSpeed();
            if (speed != null) {
                Type speedType = typeCheckExpression(speed);
                if (speedType != Type.NUM) {
                    throw new TypeError("Turn: hastighet må være NUM, fikk " + speedType);
                }
            }
            return;
        }
        
        if (stmt instanceof AscendBy ascendBy) {
            Type metersType = typeCheckExpression(ascendBy.getMeters());
            if (metersType != Type.NUM) {
                throw new TypeError("Ascend by: avstand må være NUM, fikk " + metersType);
            }
            
            Expression duration = ascendBy.getDuration();
            Expression speed = ascendBy.getSpeed();
            if (duration != null) {
                Type durationType = typeCheckExpression(duration);
                if (durationType != Type.NUM) {
                    throw new TypeError("Ascend by: varighet må være NUM, fikk " + durationType);
                }
            }
            if (speed != null) {
                Type speedType = typeCheckExpression(speed);
                if (speedType != Type.NUM) {
                    throw new TypeError("Ascend by: hastighet må være NUM, fikk " + speedType);
                }
            }
            return;
        }
        
        if (stmt instanceof DescendBy descendBy) {
            Type metersType = typeCheckExpression(descendBy.getMeters());
            if (metersType != Type.NUM) {
                throw new TypeError("Descend by: avstand må være NUM, fikk " + metersType);
            }
            
            Expression duration = descendBy.getDuration();
            Expression speed = descendBy.getSpeed();
            if (duration != null) {
                Type durationType = typeCheckExpression(duration);
                if (durationType != Type.NUM) {
                    throw new TypeError("Descend by: varighet må være NUM, fikk " + durationType);
                }
            }
            if (speed != null) {
                Type speedType = typeCheckExpression(speed);
                if (speedType != Type.NUM) {
                    throw new TypeError("Descend by: hastighet må være NUM, fikk " + speedType);
                }
            }
            return;
        }
    }
    
    private static Type typeCheckExpression(Expression expr) {
        if (expr instanceof NumberExpression) {
            return Type.NUM;
        }
        
        if (expr instanceof PointExpression pointExpr) {
            Type leftType = typeCheckExpression(pointExpr.getLeft());
            Type rightType = typeCheckExpression(pointExpr.getRight());
            
            if (leftType != Type.NUM) {
                throw new TypeError("Point: x-koordinat må være NUM, fikk " + leftType);
            }
            if (rightType != Type.NUM) {
                throw new TypeError("Point: y-koordinat må være NUM, fikk " + rightType);
            }
            return Type.POINT;
        }
        
        if (expr instanceof RangeExpression rangeExpr) {
            Type leftType = typeCheckExpression(rangeExpr.getLeft());
            Type rightType = typeCheckExpression(rangeExpr.getRight());
            
            if (leftType != Type.NUM) {
                throw new TypeError("Random range: start må være NUM, fikk " + leftType);
            }
            if (rightType != Type.NUM) {
                throw new TypeError("Random range: slutt må være NUM, fikk " + rightType);
            }
            return Type.NUM;
        }
        
        if (expr instanceof NegNumberExpression negExpr) {
            Type subType = typeCheckExpression(negExpr.getVal());
            if (subType == Type.RANGE) {
                throw new TypeError("Unary negation: kan ikke negere RANGE type");
            }
            return subType;
        }
        
        if (expr instanceof OperationExpression opExpr) {
            return typeCheckBinaryOp(opExpr);
        }
        
        throw new TypeError("Ukjent uttrykkstype: " + expr.getClass().getName());
    }
    
    private static Type typeCheckBinaryOp(OperationExpression opExpr) {
        String operation = opExpr.getOperation();
        Expression left = opExpr.getLeft();
        Expression right = opExpr.getRight();
        
        Type leftType = typeCheckExpression(left);
        Type rightType = typeCheckExpression(right);
        
        switch (operation) {
            case "PLUS":
                if (leftType == Type.NUM && rightType == Type.NUM) {
                    return Type.NUM;
                }
                if (leftType == Type.POINT && rightType == Type.POINT) {
                    return Type.POINT;
                }
                throw new TypeError("PLUS: ugyldige operandtyper. Forventet (NUM, NUM) eller (POINT, POINT), fikk (" + 
                                   leftType + ", " + rightType + ")");
                
            case "MINUS":
                if (leftType == Type.NUM && rightType == Type.NUM) {
                    return Type.NUM;
                }
                if (leftType == Type.POINT && rightType == Type.POINT) {
                    return Type.POINT;
                }
                throw new TypeError("MINUS: ugyldige operandtyper. Forventet (NUM, NUM) eller (POINT, POINT), fikk (" + 
                                   leftType + ", " + rightType + ")");
                
            case "TIMES":
                if (leftType == Type.NUM && rightType == Type.NUM) {
                    return Type.NUM;
                }
                if (leftType == Type.NUM && rightType == Type.POINT) {
                    return Type.POINT;
                }
                if (leftType == Type.POINT && rightType == Type.NUM) {
                    return Type.POINT;
                }
                throw new TypeError("TIMES: ugyldige operandtyper. Forventet (NUM, NUM), (NUM, POINT), eller (POINT, NUM), fikk (" + 
                                   leftType + ", " + rightType + ")");
                
            default:
                throw new TypeError("Ukjent binær operasjon: " + operation);
        }
    }
}

