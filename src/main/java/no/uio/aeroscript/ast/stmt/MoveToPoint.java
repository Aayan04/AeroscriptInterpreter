package no.uio.aeroscript.ast.stmt;

import no.uio.aeroscript.ast.expr.Expression;
import no.uio.aeroscript.type.Point;
import no.uio.aeroscript.type.Memory;

import java.util.HashMap;
import java.util.Map;
import java.util.Stack;

public class MoveToPoint extends Statement {
    private final Expression x;
    private final Expression y;
    private final Expression duration; // kan være null
    private final Expression speed;    // kan være null

    public MoveToPoint(Expression x, Expression y, Expression duration, Expression speed) {
        this.x = x; this.y = y; this.duration = duration; this.speed = speed;
    }
    
    // Getters for type checking
    public Expression getX() { return x; }
    public Expression getY() { return y; }
    public Expression getDuration() { return duration; }
    public Expression getSpeed() { return speed; }

    @Override
    public void execute(HashMap<Memory, Object> heap, Stack<Statement> stack) {
        Map<String, Object> v = vars(heap);

        float targetX = ((Number) x.evaluate()).floatValue();
        float targetY = ((Number) y.evaluate()).floatValue();
        Point cur = getPos(v);

        float dx = targetX - cur.getX();
        float dy = targetY - cur.getY();
        float dist = hypot(dx, dy);

        System.out.println("Moving to point (" + targetX + ", " + targetY + ")");
        Point np = new Point(targetX, targetY);
        setPos(v, np);
        addDistance(v, dist);

        float timeCost = (duration != null) ? ((Number) duration.evaluate()).floatValue() * BatteryModel.TIME_COST : 0f;
        float speedCost = (speed != null) ? ((Number) speed.evaluate()).floatValue() * BatteryModel.SPEED_COST : 0f;
        float totalCost = (dist * BatteryModel.MOVE_TO_PER_M) + timeCost + speedCost;
        
        BatteryModel.consumeOrFail(v, totalCost);
    }

    @Override
    public Statement copy() {
        return new MoveToPoint(x, y, duration, speed);
    }
}
