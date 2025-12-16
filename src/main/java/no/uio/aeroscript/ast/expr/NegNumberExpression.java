package no.uio.aeroscript.ast.expr;

public class NegNumberExpression extends Expression {
    // Negativ tall-node for å håndtere negasjon
    private final Expression val;
    public NegNumberExpression(Expression val) { this.val = val;}
    
    // Getter for type checking
    public Expression getVal() { return val; }

    @Override
    public void print(){
        System.out.print("NegNumberNode(");
        val.print();
        System.out.print(")\n");
    }

    @Override
    public Float evaluate(){
        Object tmp = this.val.evaluate();
        if (tmp instanceof Float val) {
            return - val ;
        } else {
            throw new IllegalArgumentException("Wanted a Number, got a Node " + tmp);
        }
    }
}
