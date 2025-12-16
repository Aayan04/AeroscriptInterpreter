package no.uio.aeroscript.ast.stmt;

import no.uio.aeroscript.ast.expr.Expression;
import no.uio.aeroscript.type.Memory;

import java.util.HashMap;
import java.util.Map;
import java.util.Stack;

public class Turn extends Statement {
    private final String dir;
    private final Expression angle;
    private final Expression speed; // valgfri

    public Turn(String dir, Expression angle, Expression speed) {
        this.dir = dir; this.angle = angle; this.speed = speed;
    }
    
    // Getters for type checking
    public Expression getAngle() { return angle; }
    public Expression getSpeed() { return speed; }

    @Override
    public void execute(HashMap<Memory, Object> heap, Stack<Statement> stack) {
        Map<String, Object> v = vars(heap);
        float a = Math.abs(((Number) angle.evaluate()).floatValue());

        String direction = dir.isEmpty() ? "" : " " + dir;
        System.out.println("Turning" + direction + " by " + a + " degrees");

        float timeCost = 0f;
        float speedCost = (speed != null) ? ((Number) speed.evaluate()).floatValue() * BatteryModel.SPEED_COST : 0f;
        float totalCost = (a * BatteryModel.TURN_PER_DEG) + timeCost + speedCost;
        
        BatteryModel.consumeOrFail(v, totalCost);
    }

    @Override
    public Statement copy() {
        return new Turn(dir, angle, speed);
    }
}
