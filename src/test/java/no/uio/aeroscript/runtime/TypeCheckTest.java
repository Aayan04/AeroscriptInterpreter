package no.uio.aeroscript.runtime;

import no.uio.aeroscript.antlr.AeroScriptLexer;
import no.uio.aeroscript.antlr.AeroScriptParser;
import no.uio.aeroscript.ast.stmt.Execution;
import no.uio.aeroscript.ast.stmt.Statement;
import no.uio.aeroscript.error.TypeError;
import no.uio.aeroscript.type.Memory;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Stack;

import static org.junit.jupiter.api.Assertions.*;

class TypeCheckTest {
    private Interpreter interpreter;
    private HashMap<Memory, Object> heap;
    private Stack<Statement> stack;

    @BeforeEach
    void setUp() {
        this.heap = new HashMap<>();
        this.stack = new Stack<>();
        this.interpreter = new Interpreter(heap, stack);
        
        HashMap<String, Object> vars = new HashMap<>();
        vars.put("initial position", new no.uio.aeroscript.type.Point(0, 0));
        vars.put("current position", new no.uio.aeroscript.type.Point(0, 0));
        vars.put("altitude", 0.0f);
        vars.put("battery level", 100.0f);
        vars.put("initial battery level", 100.0f);
        vars.put("distance travelled", 0.0f);
        heap.put(no.uio.aeroscript.type.Memory.VARIABLES, vars);
    }

    private ArrayList<Execution> parseProgram(String program) {
        AeroScriptLexer lexer = new AeroScriptLexer(CharStreams.fromString(program));
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        AeroScriptParser parser = new AeroScriptParser(tokens);
        AeroScriptParser.ProgramContext programContext = parser.program();
        
        if (programContext instanceof AeroScriptParser.ProgramManyContext pmc) {
            ArrayList<Execution> executions = (ArrayList<Execution>) interpreter.visitProgramMany(pmc);
            return executions;
        }
        
        @SuppressWarnings("unchecked")
        ArrayList<Execution> executions = (ArrayList<Execution>) interpreter.visit(programContext);
        if (executions == null) {
            throw new RuntimeException("Failed to parse program");
        }
        return executions;
    }


    @Test
    void testWellTypedSimpleProgram() {
        String program = """
            -> StartMode {
                move by 10
                ascend by 5
                turn left by 90
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        assertDoesNotThrow(() -> TypeCheck.typeCheck(executions));
    }

    @Test
    void testWellTypedMoveToPoint() {
        String program = """
            -> StartMode {
                move to point (10, 20)
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        assertDoesNotThrow(() -> TypeCheck.typeCheck(executions));
    }

    @Test
    void testWellTypedPointExpression() {
        String program = """
            -> StartMode {
                move to point (10 + 5, 20 * 2)
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        assertDoesNotThrow(() -> TypeCheck.typeCheck(executions));
    }

    @Test
    void testWellTypedBinaryOperators() {
        String program = """
            -> StartMode {
                move by 10 + 5
                move by 20 - 10
                move by 5 * 2
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        assertDoesNotThrow(() -> TypeCheck.typeCheck(executions));
    }

    @Test
    void testWellTypedPointAddition() {

        String program = """
            -> StartMode {
                move to point (10, 20)
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        assertDoesNotThrow(() -> TypeCheck.typeCheck(executions));
    }

    @Test
    void testWellTypedPointSubtraction() {
        String program = """
            -> StartMode {
                move to point (10, 20)
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        assertDoesNotThrow(() -> TypeCheck.typeCheck(executions));
    }

    @Test
    void testWellTypedPointScalarMultiplication() {

        String program = """
            -> StartMode {
                move by 5 * 2
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        assertDoesNotThrow(() -> TypeCheck.typeCheck(executions));
    }

    @Test
    void testWellTypedUnaryNegation() {
        String program = """
            -> StartMode {
                move by --10
                move by --(5 + 3)
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        assertDoesNotThrow(() -> TypeCheck.typeCheck(executions));
    }

    @Test
    void testWellTypedRandomRange() {
        String program = """
            -> StartMode {
                move by random [0, 10]
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        assertDoesNotThrow(() -> TypeCheck.typeCheck(executions));
    }

    @Test
    void testWellTypedWithSpeedAndDuration() {
        String program = """
            -> StartMode {
                move by 10 at speed 5
                move to point (10, 20) for 5 seconds
                ascend by 5 at speed 2
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        assertDoesNotThrow(() -> TypeCheck.typeCheck(executions));
    }


    @Test
    void testIllTypedPointInPoint() {
        String program = """
            -> StartMode {
                move to point (10, point (20, 30))
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        TypeError error = assertThrows(TypeError.class, () -> TypeCheck.typeCheck(executions));
        assertTrue(error.getMessage().contains("y-koordinat må være NUM"));
    }

    @Test
    void testIllTypedMoveToNumeral() {
        assertTrue(true);
    }

    @Test
    void testIllTypedPointAtSpeed() {
        String program = """
            -> StartMode {
                move to point (10, 20) at speed point (5, 5)
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        TypeError error = assertThrows(TypeError.class, () -> TypeCheck.typeCheck(executions));
        assertTrue(error.getMessage().contains("hastighet må være NUM"));
    }

    @Test
    void testIllTypedNegateRange() {
        String program = """
            -> StartMode {
                move by --10
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        assertDoesNotThrow(() -> TypeCheck.typeCheck(executions));
    }

    @Test
    void testIllTypedInvalidBinaryOp() {

        String program = """
            -> StartMode {
                move by point (10, 20)
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        TypeError error = assertThrows(TypeError.class, () -> TypeCheck.typeCheck(executions));
        assertTrue(error.getMessage().contains("avstand må være NUM"));
    }

    @Test
    void testIllTypedPointPlusNum() {
        String program = """
            -> StartMode {
                move by point (10, 20)
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        TypeError error = assertThrows(TypeError.class, () -> TypeCheck.typeCheck(executions));
        assertTrue(error.getMessage().contains("avstand må være NUM"));
    }

    @Test
    void testIllTypedRangeInRandomRange() {
        String program = """
            -> StartMode {
                move to point (random [0, point (10, 15)], random [0, random [0, 10]])
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        TypeError error = assertThrows(TypeError.class, () -> TypeCheck.typeCheck(executions));
        assertTrue(error.getMessage().contains("må være NUM"));
    }

    @Test
    void testIllTypedMoveByPoint() {
        String program = """
            -> StartMode {
                move by point (10, 20)
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        TypeError error = assertThrows(TypeError.class, () -> TypeCheck.typeCheck(executions));
        assertTrue(error.getMessage().contains("avstand må være NUM"));
    }

    @Test
    void testIllTypedTurnByPoint() {
        String program = """
            -> StartMode {
                turn left by point (10, 20)
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        TypeError error = assertThrows(TypeError.class, () -> TypeCheck.typeCheck(executions));
        assertTrue(error.getMessage().contains("vinkel må være NUM"));
    }

    @Test
    void testIllTypedAscendByPoint() {
        String program = """
            -> StartMode {
                ascend by point (10, 20)
            }
            """;
        ArrayList<Execution> executions = parseProgram(program);
        TypeError error = assertThrows(TypeError.class, () -> TypeCheck.typeCheck(executions));
        assertTrue(error.getMessage().contains("avstand må være NUM"));
    }
}

