package no.uio.aeroscript.runtime;

import no.uio.aeroscript.ast.stmt.Execution;
import no.uio.aeroscript.ast.stmt.MoveBy;
import no.uio.aeroscript.ast.stmt.Statement;
import no.uio.aeroscript.ast.expr.NumberExpression;
import no.uio.aeroscript.type.Memory;
import no.uio.aeroscript.type.Point;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Stack;

public class ExecutionEngineTest {
    private HashMap<Memory, Object> heap;
    private Stack<Statement> stack;
    private ExecutionEngine engine;

    @BeforeEach
    void setUp() {
        heap = new HashMap<>();
        stack = new Stack<>();
        
        // Initialiser heap med nødvendige variabler
        HashMap<String, Object> variables = new HashMap<>();
        variables.put("current position", new Point(0.0f, 0.0f));
        variables.put("battery level", 100.0f);
        variables.put("distance travelled", 0.0f);
        variables.put("altitude", 0.0f);
        heap.put(Memory.VARIABLES, variables);
        
        engine = new ExecutionEngine(heap, stack);
    }

    @Test
    void testRunEmptyExecutionList() {
        ArrayList<Execution> emptyList = new ArrayList<>();
        assertDoesNotThrow(() -> engine.run(emptyList));
    }

    @Test
    void testRunNullExecutionList() {
        assertDoesNotThrow(() -> engine.run(null));
    }

    @Test
    void testRunSingleExecution() {
        ArrayList<Statement> statements = new ArrayList<>();
        statements.add(new MoveBy(new NumberExpression(10.0f), null, null));
        
        Execution execution = new Execution("TestMode", statements);
        ArrayList<Execution> executions = new ArrayList<>();
        executions.add(execution);
        
        assertDoesNotThrow(() -> engine.run(executions));
    }

    @Test
    void testRunExecutionWithModeChaining() {
        ArrayList<Statement> statements1 = new ArrayList<>();
        statements1.add(new MoveBy(new NumberExpression(5.0f), null, null));
        Execution execution1 = new Execution("Mode1", statements1);
        execution1.setNextMode("Mode2");
        
        ArrayList<Statement> statements2 = new ArrayList<>();
        statements2.add(new MoveBy(new NumberExpression(5.0f), null, null));
        Execution execution2 = new Execution("Mode2", statements2);
        
        ArrayList<Execution> executions = new ArrayList<>();
        executions.add(execution1);
        executions.add(execution2);
        
        assertDoesNotThrow(() -> engine.run(executions));
    }
}
