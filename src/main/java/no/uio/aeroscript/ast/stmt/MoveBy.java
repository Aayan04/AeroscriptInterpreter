package no.uio.aeroscript.ast.stmt;

import no.uio.aeroscript.ast.expr.Expression;
import no.uio.aeroscript.type.Point;
import no.uio.aeroscript.type.Memory;

import java.util.HashMap;
import java.util.Map;
import java.util.Stack;

public class MoveBy extends Statement {
    private final Expression delta;
    private final Expression duration;      // valgfri
    private final Expression speed;         // valgfri

    public MoveBy(Expression delta, Expression duration, Expression speed) {
        this.delta = delta; this.duration = duration; this.speed = speed;
    }
    
    // Getters for type checking
    public Expression getDelta() { return delta; }
    public Expression getDuration() { return duration; }
    public Expression getSpeed() { return speed; }

    @Override
    public void execute(HashMap<Memory, Object> heap, Stack<Statement> stack) {
        Map<String, Object> v = vars(heap);
        float d = ((Number) delta.evaluate()).floatValue();
        Point cur = getPos(v);

        System.out.println("Moving by " + d + " meters");

        Point np = new Point(cur.getX() + d, cur.getY());
        setPos(v, np);
        addDistance(v, Math.abs(d));

        float timeCost = (duration != null) ? ((Number) duration.evaluate()).floatValue() * BatteryModel.TIME_COST : 0f;
        float speedCost = (speed != null) ? ((Number) speed.evaluate()).floatValue() * BatteryModel.SPEED_COST : 0f;
        float totalCost = (Math.abs(d) * BatteryModel.MOVE_BY_PER_M) + timeCost + speedCost;
        
        BatteryModel.consumeOrFail(v, totalCost);
    }

    @Override
    public Statement copy() {
        return new MoveBy(delta, duration, speed);
    }
}
