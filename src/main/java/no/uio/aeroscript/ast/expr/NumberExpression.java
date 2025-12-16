package no.uio.aeroscript.ast.expr;

public class NumberExpression extends Expression {
    // Enkel tall-node for å håndtere tallverdier
    private final Float number;
    public NumberExpression(Float number){ this.number = number;}

    public void print(){
        System.out.print("NumberNode(" + number.toString() + ")\n");
    }

    @Override
    public Float evaluate(){
        return this.number;
    }
}

