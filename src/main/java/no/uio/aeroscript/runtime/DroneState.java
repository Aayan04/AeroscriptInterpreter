package no.uio.aeroscript.runtime;

import no.uio.aeroscript.type.Point;
import java.util.Map;


public class DroneState {
    private final Map<String, Object> variables;

    public DroneState(Map<String, Object> variables) {
        this.variables = variables;
    }

    public float getBatteryLevel() {
        return ((Number) variables.getOrDefault("battery level", 0.0f)).floatValue();
    }

    public float getAltitude() {
        return ((Number) variables.getOrDefault("altitude", 0.0f)).floatValue();
    }

    public float getDistanceTravelled() {
        return ((Number) variables.getOrDefault("distance travelled", 0.0f)).floatValue();
    }

    public Point getPosition() {
        Object p = variables.get("current position");
        return (p instanceof Point) ? (Point) p : null;
    }

    public boolean isLowBattery() {
        return getBatteryLevel() < 20.0f;
    }

    public void checkBatteryLevel() {
        if (isLowBattery()) {
            // Sett et flagg som kjernesystemet kan sjekke
            variables.put("battery low event", true);
        }
    }
}
