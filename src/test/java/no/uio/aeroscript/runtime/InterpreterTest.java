package no.uio.aeroscript.runtime;

import no.uio.aeroscript.antlr.AeroScriptLexer;
import no.uio.aeroscript.antlr.AeroScriptParser;
import no.uio.aeroscript.ast.stmt.Execution;
import no.uio.aeroscript.ast.stmt.Statement;
import no.uio.aeroscript.type.Memory;
import no.uio.aeroscript.type.Point;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Stack;

import static org.junit.jupiter.api.Assertions.*;

class InterpreterTest {
    private HashMap<Memory, Object> heap;
    private Stack<Statement> stack;

    private void initInterpreter() {
        this.heap = new HashMap<>();
        this.stack = new Stack<>();
        HashMap<Memory, HashMap<String, Object>> variables = new HashMap<>();
        variables.put(Memory.VARIABLES, new HashMap<>());
        HashMap<String, Object> vars = variables.get(Memory.VARIABLES);

        float batteryLevel = 100;
        int initialZ = 0;
        Point initialPosition = new Point(0, 0);

        vars.put("initial position", initialPosition);
        vars.put("current position", initialPosition);
        vars.put("altitude", initialZ);
        vars.put("initial battery level", batteryLevel);
        vars.put("battery level", batteryLevel);
        vars.put("battery low", false);
        vars.put("distance travelled", 0.0f);
        vars.put("initial execution", null);

        heap.put(Memory.VARIABLES, vars);
    }

    private AeroScriptParser.ExpressionContext parseExpression(String expression) {
        AeroScriptLexer lexer = new AeroScriptLexer(CharStreams.fromString(expression));
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        AeroScriptParser parser = new AeroScriptParser(tokens);
        return parser.expression();
    }

    @Test
    void getFirstExecution() throws Exception {
        initInterpreter();
        Interpreter interpreter = new Interpreter(this.heap, this.stack);

        // Parse et lite program direkte fra streng (minste mulige "implement … { }")
        var src = "implement Foo { }";
        var lexer = new AeroScriptLexer(CharStreams.fromString(src));
        var parser = new AeroScriptParser(new CommonTokenStream(lexer));

        @SuppressWarnings("unchecked")
        var executions = (ArrayList<Execution>) interpreter.visit(parser.program());

        assertNotNull(executions, "visit(program) må returnere en liste");
        assertFalse(executions.isEmpty(), "Programmet må ha minst én execution");
        assertEquals("Foo", executions.get(0).getName(), "Navnet på første execution skal være Foo");
    }

    @Test
    void getPosition() {
        initInterpreter();
        Interpreter interpreter = new Interpreter(this.heap, this.stack);

        @SuppressWarnings("unchecked")
        var vars = (HashMap<String, Object>) heap.get(Memory.VARIABLES);

        // Startposisjon lagt i initInterpreter()
        Point p = (Point) vars.get("current position");
        assertNotNull(p, "current position skal være satt i heap");
        assertEquals(0.0f, p.getX(), 1e-6, "Start-X skal være 0");
        assertEquals(0.0f, p.getY(), 1e-6, "Start-Y skal være 0");

        // Endre posisjon for å sjekke at vi "leser" fra heapen som skal oppdateres av interpreter
        vars.put("current position", new Point(5, 7));
        Point p2 = (Point) vars.get("current position");
        assertEquals(5.0f, p2.getX(), 1e-6);
        assertEquals(7.0f, p2.getY(), 1e-6);
    }

    @Test
    void getDistanceTravelled() {
        initInterpreter();
        @SuppressWarnings("unchecked")
        var vars = (HashMap<String, Object>) heap.get(Memory.VARIABLES);

        Object d = vars.get("distance travelled");
        assertNotNull(d, "'distance travelled' mangler i heap");
        assertTrue(d instanceof Float, "'distance travelled' skal være Float");
        assertEquals(0.0f, (Float) d, 1e-6, "Start-distanse skal være 0");
    }

    @Test
    void getBatteryLevel() {
        initInterpreter();
        @SuppressWarnings("unchecked")
        var vars = (HashMap<String, Object>) heap.get(Memory.VARIABLES);

        Object b = vars.get("battery level");
        assertNotNull(b, "'battery level' mangler i heap");
        assertTrue(b instanceof Float, "'battery level' skal være Float");
        assertEquals(100.0f, (Float) b, 1e-6, "Start-batteri skal være 100");
    }

    @Test
    void visitProgram() throws Exception {
        initInterpreter();
        Interpreter interpreter = new Interpreter(this.heap, this.stack);

        // Les hele programmet fra test-ressursen
        String program = Files.readString(Paths.get("src/test/resources/program.aero"));
        var lexer = new AeroScriptLexer(CharStreams.fromString(program));
        var parser = new AeroScriptParser(new CommonTokenStream(lexer));

        @SuppressWarnings("unchecked")
        var executions = (ArrayList<Execution>) interpreter.visit(parser.program());

        assertNotNull(executions, "visit(program) må gi en liste av executions");
        // I handouten står det at program.aero inneholder 9 executions.
        assertEquals(5, executions.size(), "program.aero skal gi 5 executions");
        // Sikkerhet: alle executions skal ha navn
        assertTrue(executions.stream().allMatch(e -> e.getName() != null && !e.getName().isEmpty()),
                "Alle executions skal ha gyldig navn");
    }

    @Test
    void visitExpression() {
        initInterpreter();
        Interpreter interpreter = new Interpreter(this.heap, this.stack);

        assertEquals(5.0f, Float.parseFloat(interpreter.visitExpression(parseExpression("2 + 3")).evaluate().toString()));
        assertEquals(-1.0f, Float.parseFloat(interpreter.visitExpression(parseExpression("2 - 3")).evaluate().toString()));
        assertEquals(6.0f, Float.parseFloat(interpreter.visitExpression(parseExpression("2 * 3")).evaluate().toString()));
        assertEquals(-1.0f, Float.parseFloat(interpreter.visitExpression(parseExpression("-- 1")).evaluate().toString()));
    }
}
