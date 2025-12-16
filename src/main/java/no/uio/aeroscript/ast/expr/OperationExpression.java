package no.uio.aeroscript.ast.expr;

import no.uio.aeroscript.type.Point;

import java.util.concurrent.ThreadLocalRandom;

public class OperationExpression extends Expression {
    private final String operation;
    private final Expression left;
    private final Expression right;

    public OperationExpression(String operation, Expression left, Expression right) {
        this.operation = operation;
        this.left = left;
        this.right = right;
    }
    
    // Getters for type checking
    public String getOperation() { return operation; }
    public Expression getLeft() { return left; }
    public Expression getRight() { return right; }

    @Override
    public void print() {
        System.out.print("OperationNode(");
        left.print();
        System.out.print(" " + operation + " ");
        right.print();
        System.out.print(")\n");
    }

    @Override
    public Object evaluate() {
        // Hent (eventuelle) tallverdier
        Object lVal = left != null ? left.evaluate() : null;
        Object rVal = right != null ? right.evaluate() : null;

        switch (operation) {
            case "PLUS": {
                if (lVal instanceof Float lf && rVal instanceof Float rf) return lf + rf;
                throw new IllegalArgumentException("PLUS expects two numbers");
            }
            case "MINUS": {
                if (lVal instanceof Float lf && rVal instanceof Float rf) return lf - rf;
                throw new IllegalArgumentException("MINUS expects two numbers");
            }
            case "TIMES": {
                if (lVal instanceof Float lf && rVal instanceof Float rf) return lf * rf;
                throw new IllegalArgumentException("TIMES expects two numbers");
            }
            case "NEG": {
                if (lVal instanceof Float lf) return -lf; // høyre ignoreres
                throw new IllegalArgumentException("NEG expects one number (left)");
            }
            case "RANDOM": {
                if (lVal instanceof Float a && rVal instanceof Float b) {
                    float lo = Math.min(a, b);
                    float hi = Math.max(a, b);
                    // uniformt i [lo, hi]
                    return (float) (lo + (hi - lo) * ThreadLocalRandom.current().nextDouble());
                }
                throw new IllegalArgumentException("RANDOM expects two numbers");
            }
            case "POINT": {
                if (lVal instanceof Float x && rVal instanceof Float y) {
                    return new Point(x, y);
                }
                throw new IllegalArgumentException("POINT expects two numbers");
            }
            default:
                throw new IllegalArgumentException("Invalid operation: " + operation);
        }
    }
}
