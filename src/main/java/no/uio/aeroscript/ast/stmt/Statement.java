package no.uio.aeroscript.ast.stmt;

import no.uio.aeroscript.type.Memory;
import no.uio.aeroscript.type.Point;

import java.util.HashMap;
import java.util.Map;
import java.util.Stack;

public abstract class Statement {
    public abstract void execute(HashMap<Memory, Object> heap, Stack<Statement> stack);
    public abstract Statement copy();

    // ---------- Felles hjelpere for alle statements ----------

    @SuppressWarnings("unchecked")
    protected Map<String, Object> vars(HashMap<Memory, Object> heap) {
        return (Map<String, Object>) heap.get(Memory.VARIABLES);
    }

    protected float getBattery(Map<String, Object> v) {
        return ((Number) v.getOrDefault("battery level", 0f)).floatValue();
    }

    protected void setBattery(Map<String, Object> v, float level) {
        v.put("battery level", level);
    }

    protected Point getPos(Map<String, Object> v) {
        return (Point) v.get("current position");
    }

    protected void setPos(Map<String, Object> v, Point p) {
        v.put("current position", p);
    }

    protected float getAlt(Map<String, Object> v) {
        return ((Number) v.getOrDefault("altitude", 0)).floatValue();
    }

    protected void setAlt(Map<String, Object> v, float a) {
        v.put("altitude", a);
    }

    protected void addDistance(Map<String, Object> v, float d) {
        float old = ((Number) v.getOrDefault("distance travelled", 0f)).floatValue();
        v.put("distance travelled", old + d);
    }

    protected float hypot(float dx, float dy) {
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    // Batterimodell basert på Tabell 1 fra handout
    protected static final class BatteryModel {
        // Fra Tabell 1: acMove (to point): (distance * 0.7) + (time * 0.1) + (speed * 1)
        static final float MOVE_TO_PER_M    = 0.7f;
        
        // Fra Tabell 1: acMove (by n): (distance * 0.5) + (time * 0.1) + (speed * 1)
        static final float MOVE_BY_PER_M     = 0.5f;

        // Fra Tabell 1: acTurn: (angle * 0.3) + (time * 0.1) + (speed * 1)
        static final float TURN_PER_DEG     = 0.3f;

        // Fra Tabell 1: acAscend: (distance * 0.6) + (time * 0.1) + (speed * 1)
        static final float ASCEND_PER_M     = 0.6f;
        
        // Fra Tabell 1: acDescend: (altitude * 0.2) + (time * 0.1) + (speed * 1)
        static final float DESCEND_PER_M    = 0.2f;
        
        // Time og speed kostnader (fra Tabell 1)
        static final float TIME_COST       = 0.1f;
        static final float SPEED_COST       = 1.0f;

        static void consumeOrFail(Map<String, Object> v, float amount) {
            float next = ((Number) v.getOrDefault("battery level", 0f)).floatValue() - amount;
            if (next <= 0f) {
                // I stedet for å «krasje», trigges lavt-batteri-hendelse
                v.put("battery level", 0f);
                v.put("battery low", true);
                v.put("battery low event", true);
                return;
            }
            v.put("battery level", next);
            // Sett "battery low"-flagg når under 20 %
            if (next < 20f) {
                v.put("battery low", true);
                v.put("battery low event", true); // Utløser hendelse i systemet
            }
        }
    }
}
