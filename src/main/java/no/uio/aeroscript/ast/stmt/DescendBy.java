package no.uio.aeroscript.ast.stmt;

import no.uio.aeroscript.ast.expr.Expression;
import no.uio.aeroscript.type.Memory;

import java.util.HashMap;
import java.util.Map;
import java.util.Stack;

public class DescendBy extends Statement {
    private final Expression meters;
    private final Expression duration; // valgfri
    private final Expression speed;    // valgfri

    public DescendBy(Expression meters, Expression duration, Expression speed) {
        this.meters = meters; this.duration = duration; this.speed = speed;
    }
    
    // Getters for type checking
    public Expression getMeters() { return meters; }
    public Expression getDuration() { return duration; }
    public Expression getSpeed() { return speed; }

    @Override
    public void execute(HashMap<Memory, Object> heap, Stack<Statement> stack) {
        Map<String, Object> v = vars(heap);
        float dz = Math.abs(((Number) meters.evaluate()).floatValue());

        System.out.println("Descending by " + dz + " meters");

        float alt = Math.max(0f, getAlt(v) - dz);
        setAlt(v, alt);

        addDistance(v, dz);
        
        float timeCost = (duration != null) ? ((Number) duration.evaluate()).floatValue() * BatteryModel.TIME_COST : 0f;
        float speedCost = (speed != null) ? ((Number) speed.evaluate()).floatValue() * BatteryModel.SPEED_COST : 0f;
        float totalCost = (dz * BatteryModel.DESCEND_PER_M) + timeCost + speedCost;
        
        BatteryModel.consumeOrFail(v, totalCost);
    }

    @Override
    public Statement copy() {
        return new DescendBy(meters, duration, speed);
    }
}
