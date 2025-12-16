package no.uio.aeroscript;

import no.uio.aeroscript.antlr.AeroScriptLexer;
import no.uio.aeroscript.antlr.AeroScriptParser;
import no.uio.aeroscript.ast.stmt.Execution;
import no.uio.aeroscript.runtime.Interpreter;
import no.uio.aeroscript.runtime.REPL;
import no.uio.aeroscript.runtime.TypeCheck;
import no.uio.aeroscript.error.TypeError;
import no.uio.aeroscript.type.Memory;
import no.uio.aeroscript.type.Point;
import no.uio.aeroscript.ast.stmt.Statement;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.misc.ParseCancellationException;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Stack;

public class Main {
    public static void main(String[] args) {
        System.setProperty("org.jline.terminal.dumb", "true");
        HashMap<Memory, Object> heap = new HashMap<>();
        Stack<Statement> stack = new Stack<>();
        float batteryLevel;
        Point initialPosition;

        if (args.length < 1) {
            System.err.println("Usage: java -jar aeroscript.jar <path to file> [-b <battery level>] [-p <x> <y>]");
            System.exit(1);
        }
        String path = args[0];
        // valgfri: -b for å sette startbatteri
        if (args.length > 1 && args[1].equals("-b")) {
            batteryLevel = Float.parseFloat(args[2]);
        } else if (args.length > 3 && args[4].equals("-b")) {
            batteryLevel = Float.parseFloat(args[5]);
        } else {
            batteryLevel = 100.0f;
        }

        // valgfri: -p for å sette startposisjon
        if (args.length > 1 && args[1].equals("-p")) {
            initialPosition = new Point(Float.parseFloat(args[2]), Float.parseFloat(args[3]));
        } else if (args.length > 3 && args[3].equals("-p")) {
            initialPosition = new Point(Float.parseFloat(args[4]), Float.parseFloat(args[5]));
        } else {
            initialPosition = new Point(0.0f, 0.0f);
        }

        float initialX = initialPosition.getX();
        float initialY = initialPosition.getY();
        float initialZ = 0.0f;

        HashMap<Memory, HashMap<String, Object>> variables = new HashMap<>();
        variables.put(Memory.VARIABLES, new HashMap<>());
        HashMap<String, Object> vars = variables.get(Memory.VARIABLES);

        vars.put("initial position", initialPosition);
        vars.put("current position", initialPosition);
        vars.put("battery level", batteryLevel);
        vars.put("initial battery level", batteryLevel);
        vars.put("distance travelled", 0.0f);
        vars.put("altitude", 0.0f);
        vars.put("initial mode", null);

        heap.put(Memory.VARIABLES, vars);
        try {
            String content = new String(Files.readAllBytes(Paths.get(path)));
            try {
                // Les hele fila og parse via ANTLR/Interpreter
                AeroScriptLexer lexer = new AeroScriptLexer(CharStreams.fromString(content));
                CommonTokenStream tokens = new CommonTokenStream(lexer);
                AeroScriptParser parser = new AeroScriptParser(tokens);
                AeroScriptParser.ProgramContext programContext = parser.program();

                Interpreter interpreter = new Interpreter(heap, stack);
                
                // Parse programmet til executions
                @SuppressWarnings("unchecked")
                ArrayList<Execution> executions = (ArrayList<Execution>) interpreter.visit(programContext);
                
                // Static type checking (Oblig 4)
                try {
                    TypeCheck.typeCheck(executions);
                } catch (TypeError e) {
                    System.err.println("Type error: " + e.getMessage());
                    System.exit(1);
                }
                
                // Skriv ut initial tilstand før kjøring
                System.out.printf("Initial position: (%.1f, %.1f)%n", initialPosition.getX(), initialPosition.getY());
                System.out.printf("Initial battery level: %.1f%%%n", batteryLevel);
                System.out.printf("Initial altitude: %.1f meters%n", 0.0f);
                System.out.println("Starting program execution...");
                System.out.println();
                
                // Kjør programmet og få initial execution for REPL
                Execution initial = new no.uio.aeroscript.runtime.ExecutionEngine(heap, stack).run(executions);

                // Start REPL hvis vi har en execution
                if (initial != null) {
                    REPL repl = new REPL(heap, interpreter.getListeners(), initial);
                    System.out.println("Welcome to the AeroScript REPL! Type 'help' for commands.");
                    System.out.println("MO> ");
                    
                    // Enkel leseløkke fra stdin (Scanner holder stdin åpen i Gradle)
                    java.util.Scanner scanner = new java.util.Scanner(System.in);
                    while (!repl.isTerminating()) {
                        System.out.print("MO> ");
                        try {
                            String line = scanner.nextLine();
                            if (line == null) break; // EOF
                            line = line.trim();
                            if (line.isEmpty()) {
                                continue;
                            }
                            System.out.println("DEBUG: Read input: '" + line + "'");
                            String[] splits = line.split(" ", 2);
                            String cmd = splits[0];
                            String param = splits.length == 2 ? splits[1].trim() : "";
                            System.out.println("DEBUG: Command: '" + cmd + "', Param: '" + param + "'");
                            repl.command(cmd, param);
                        } catch (Exception e) {
                            System.err.println("Error reading input: " + e.getMessage());
                            break;
                        }
                    }
                    scanner.close();
                }
                
                // Oppsummer slutt-tilstand etter kjøring
                Point finalPosition = interpreter.getPosition();
                float finalBattery = interpreter.getBatteryLevel();
                float finalDistance = interpreter.getDistanceTravelled();
                float finalAltitude = interpreter.getAltitude();
                
                System.out.println();
                System.out.printf("Final position: (%.1f, %.1f)%n", finalPosition.getX(), finalPosition.getY());
                System.out.printf("Final battery level: %.1f%%%n", finalBattery);
                System.out.printf("Final altitude: %.1f meters%n", finalAltitude);
                System.out.printf("Total distance travelled: %.2f meters%n", finalDistance);
                System.out.println("Execution complete!");

                // Avslutt med failure dersom batteriet var lavt uten definert reaction
                Object failure = vars.get("failure");
                if (failure instanceof Boolean && ((Boolean) failure)) {
                    System.exit(1);
                }
            } catch (ParseCancellationException e) {
                System.err.println("Parser error: " + e.getMessage());
            }
        }  catch (/*IOException e*/Exception e) {
            System.err.println("Error reading file: " + e.getMessage());
        }
    }
}