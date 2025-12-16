package no.uio.aeroscript.runtime;

import no.uio.aeroscript.type.Memory;
import no.uio.aeroscript.type.Point;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;

public class DroneStateTest {
    private Map<String, Object> variables;
    private DroneState droneState;

    @BeforeEach
    void setUp() {
        variables = new HashMap<>();
        variables.put("battery level", 75.5f);
        variables.put("altitude", 25.0f);
        variables.put("distance travelled", 150.0f);
        variables.put("current position", new Point(10.0f, 20.0f));
        droneState = new DroneState(variables);
    }

    @Test
    void testGetBatteryLevel() {
        assertEquals(75.5f, droneState.getBatteryLevel());
    }

    @Test
    void testGetAltitude() {
        assertEquals(25.0f, droneState.getAltitude());
    }

    @Test
    void testGetDistanceTravelled() {
        assertEquals(150.0f, droneState.getDistanceTravelled());
    }

    @Test
    void testGetPosition() {
        Point position = droneState.getPosition();
        assertNotNull(position);
        assertEquals(10.0f, position.getX());
        assertEquals(20.0f, position.getY());
    }

    @Test
    void testDefaultValues() {
        Map<String, Object> emptyVars = new HashMap<>();
        DroneState emptyState = new DroneState(emptyVars);
        
        assertEquals(0.0f, emptyState.getBatteryLevel());
        assertEquals(0.0f, emptyState.getAltitude());
        assertEquals(0.0f, emptyState.getDistanceTravelled());
        assertNull(emptyState.getPosition());
    }
}
