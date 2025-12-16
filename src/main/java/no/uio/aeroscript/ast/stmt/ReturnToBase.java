package no.uio.aeroscript.ast.stmt;

import no.uio.aeroscript.type.Point;
import no.uio.aeroscript.type.Memory;

import java.util.HashMap;
import java.util.Map;
import java.util.Stack;

public class ReturnToBase extends Statement {
    @Override
    public void execute(HashMap<Memory, Object> heap, Stack<Statement> stack) {
        Map<String, Object> v = vars(heap);

        System.out.println("Returning to base");

        Point cur = getPos(v);
        float dx = cur.getX();
        float dy = cur.getY();
        float dist = (float) Math.sqrt(dx*dx + dy*dy);

        float dz = getAlt(v);
        setAlt(v, 0f);
        setPos(v, new Point(0f, 0f));
        addDistance(v, dist + dz);

        float timeCost = 0f;
        float speedCost = 0f;
        float totalCost = dz + timeCost + speedCost;
        
        BatteryModel.consumeOrFail(v, totalCost);

        float finalDistance = ((Number) v.get("distance travelled")).floatValue();
        float finalBattery = ((Number) v.get("battery level")).floatValue();
        System.out.printf("Distance travelled: %.2f meters, Battery level: %.1f%%%n", finalDistance, finalBattery);

    }

    @Override
    public Statement copy() {
        return new ReturnToBase();
    }
}
