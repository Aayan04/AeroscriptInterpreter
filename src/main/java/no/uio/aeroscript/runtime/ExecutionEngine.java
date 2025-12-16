package no.uio.aeroscript.runtime;

import no.uio.aeroscript.ast.stmt.Execution;
import no.uio.aeroscript.ast.stmt.Statement;
import no.uio.aeroscript.type.Memory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Stack;

//Håndterer kjøring av Execution-objekter med støtte for event-driven execution.

public class ExecutionEngine {
    private final HashMap<Memory, Object> heap;
    private final Stack<Statement> stack;

    public ExecutionEngine(HashMap<Memory, Object> heap, Stack<Statement> stack) {
        this.heap = heap;
        this.stack = stack;
    }

    public Execution run(ArrayList<Execution> execs) {
        if (execs == null || execs.isEmpty()) return null;

        // Legg alle execution-objekter i heap slik at hendelser kan slå opp moduser
        Map<String, Execution> executionMap = new HashMap<>();
        for (Execution e : execs) {
            executionMap.put(e.getName(), e);
        }
        heap.put(Memory.EXECUTIONS, executionMap);

        // Finn og kjør første execution (den som er merket med ->)
        Execution firstExecution = findFirstExecution(execs);
        if (firstExecution != null) {
            // Sett opp et hendelsesdrevet Execution-objekt med riktig kontekst
            Execution eventDrivenExecution = new Execution(
                firstExecution.getName(),
                firstExecution.getStatements(),
                executionMap,
                heap,
                stack,
                new HashMap<>(), // lyttere fylles av tolken
                true // kjørbar = true for første execution
            );
            
            // Legg instruksjonene på stakken og start kjøring
            eventDrivenExecution.addStatements(firstExecution.getStatements());
            eventDrivenExecution.execute();
            return eventDrivenExecution;
        }
        return null;
    }
    
    private Execution findFirstExecution(ArrayList<Execution> execs) {
        // I Oblig 3 er første execution den som starter med ->
        for (Execution e : execs) {
            if (e.isStartMode()) return e;
        }
        // Fallback: første i lista dersom ingen er markert
        return execs.isEmpty() ? null : execs.get(0);
    }
}
