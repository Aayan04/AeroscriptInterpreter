package no.uio.aeroscript.ast.stmt;

import no.uio.aeroscript.type.Memory;

import java.util.HashMap;
import java.util.Map;
import java.util.Stack;

public class DescendToGround extends Statement {
    @Override
    public void execute(HashMap<Memory, Object> heap, Stack<Statement> stack) {
        Map<String, Object> v = vars(heap);
        float dz = getAlt(v);
        
        System.out.println("Descending to ground (" + dz + " meters)");
        
        setAlt(v, 0f);
        addDistance(v, dz);
        
        float timeCost = 0f;
        float speedCost = 0f;
        float totalCost = (dz * BatteryModel.DESCEND_PER_M) + timeCost + speedCost;
        
        BatteryModel.consumeOrFail(v, totalCost);
    }

    @Override
    public Statement copy() {
        return new DescendToGround();
    }
}
