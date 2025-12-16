package no.uio.aeroscript.ast.stmt;

import no.uio.aeroscript.type.Memory;

import java.util.*;

public class Execution extends Statement {
    private final String name;
    private final List<Statement> statements;
    private final Map<String, Execution> nestedExecutions;
    private final HashMap<String, Runnable> listeners;
    private final HashMap<Memory, Object> heap;
    private final Stack<Statement> stack;
    private final Stack<Statement> emergencyStack;
    private final List<String> declare = new ArrayList<>();
    private final boolean toExec;
    private boolean messageReceivingEnabled = true;
    private String nextMode; // valgfri: neste modus som skal kjøres når denne er tom
    private boolean startMode = false; // markert med -> i koden

    public Execution(String name, List<Statement> statements,
                     Map<String, Execution> nestedExecutions,
                     HashMap<Memory, Object> heap,
                     Stack<Statement> stack,
                     HashMap<String, Runnable> listeners,
                     boolean toExec) {
        this.name = name;
        this.statements = statements;
        this.nestedExecutions = nestedExecutions;
        this.heap = heap;
        this.stack = stack;
        this.listeners = listeners;
        this.emergencyStack = new Stack<>();
        this.toExec = toExec;
    }

    // Eldre konstruktør (støtte for tidligere oppgaver)
    public Execution(String name, ArrayList<Statement> statements) {
        this.name = name;
        this.statements = statements;
        this.nestedExecutions = new HashMap<>();
        this.heap = new HashMap<>();
        this.stack = new Stack<>();
        this.listeners = new HashMap<>();
        this.emergencyStack = new Stack<>();
        this.toExec = true; // som standard kjørbar
    }

    public String getName() {
        return name;
    }

    public List<Statement> getStatements() {
        return statements;
    }

    public Map<String, Execution> getNestedExecutions() {
        return nestedExecutions;
    }

    public void addListener(String message, Runnable listener) {
        listeners.put(message, listener);
    }

    public List<String> getDeclare() {
        return declare;
    }

    public void addDeclare(String variable) {
        declare.add(variable);
    }

    public boolean getExec() {
        return toExec;
    }

    public boolean isStartMode() {
        return startMode;
    }

    public void setStartMode(boolean start) {
        this.startMode = start;
    }

    // Eldre API (støtte for tidligere oppgaver)
    public String getNextMode() { 
        return nextMode;
    }
    
    public void setNextMode(String next) { 
        this.nextMode = next;
    }

    public void receiveMessage(String message) {
        if (!messageReceivingEnabled) {
            // Hvis vi allerede er i nødlanding ønsker vi ikke flere hendelser
            return;
        }

        Map<String, String> messages = (Map<String, String>) this.heap.get(Memory.MESSAGES);
        Map<String, String> triggers = (Map<String, String>) this.heap.get(Memory.REACTIONS);

        if(messages != null && messages.containsKey(message)) {
            Map<String, Execution> executions = (Map<String, Execution>) this.heap.get(Memory.EXECUTIONS);
            if(executions != null) {
                System.out.println("Reacting to " + message);
                Execution execution = executions.get(messages.get(message));
                this.stack.addAll(execution.getStatements());
                // Ved melding tar vi med kjeden videre (-> neste)
                this.nextMode = execution.getNextMode();

                if (!execution.getDeclare().isEmpty()) {
                    for (String variable : execution.getDeclare()) {
                        this.stack.addAll(executions.get(variable).getStatements());
                    }
                }
            }
        } else if (triggers != null && triggers.containsKey(message)) {
            Map<String, Execution> executions = (Map<String, Execution>) this.heap.get(Memory.EXECUTIONS);
            if(executions != null) {
                assert heap.get(Memory.VARIABLES) instanceof HashMap;
                HashMap<String, Object> vars = (HashMap<String, Object>) heap.get(Memory.VARIABLES);
                System.out.println("Reacting to " + message);
                Execution execution = executions.get(triggers.get(message));

                // Ved lavt batteri kjører vi kun nødsekvensen
                if (message.equals("low battery")) {
                    messageReceivingEnabled = false;
                    emergencyStack.addAll(execution.getStatements());
                }
                this.stack.addAll(0, execution.getStatements());
                // For triggere (obstacle/low battery) beholder vi nåværende nextMode

                if (!execution.getDeclare().isEmpty()) {
                    for (String variable : execution.getDeclare()) {
                        this.stack.addAll(0, executions.get(variable).getStatements());
                    }
                }
            }
        }

        execute();
    }

    public void addStatements(List<Statement> statements) {
        this.stack.addAll(statements);
    }

    @Override
    public void execute(HashMap<Memory, Object> heap, Stack<Statement> stack) {
        assert heap.get(Memory.VARIABLES) instanceof HashMap;
        HashMap<String, Object> vars = (HashMap<String, Object>) heap.get(Memory.VARIABLES);

        if (!emergencyStack.isEmpty()) {
            Iterator<Statement> emergencyIterator = emergencyStack.iterator();
            while (emergencyIterator.hasNext()) {
                Statement statement = emergencyIterator.next();
                statement.execute(heap, stack);
                emergencyIterator.remove();
            }
            emergencyStack.clear();
            System.out.println("Batterinivå for lavt, avslutter kjøringen");
            // Avslutt ryddig: tøm resterende arbeid og stopp videre kjeding
            this.stack.clear();
            this.nextMode = null;
            return;
        }

        // Hovedløkken med automatisk kjeding via nextMode
        while (true) {
            Iterator<Statement> iterator = this.stack.iterator();
            while (iterator.hasNext()) {
                Statement statement = iterator.next();
                
            // Sjekk for lavt batteri mellom hver instruksjon
            if (vars.containsKey("battery low event")) {
                Map<String, String> reactions = (Map<String, String>) heap.get(Memory.REACTIONS);
                boolean hasLowBatteryReaction = reactions != null && reactions.containsKey("low battery");
                if (!hasLowBatteryReaction) {
                    System.out.println("Low battery and no reaction defined. Terminating with failure.");
                    // Marker feil og avslutt all videre kjøring/kjeding
                    vars.put("failure", true);
                    vars.remove("battery low event");
                    this.stack.clear();
                    this.nextMode = null;
                    return;
                }
                receiveMessage("low battery");
                vars.remove("battery low event"); // Tøm hendelsesflagget
                break; // Avbryt loopen og håndter hendelsen
            }
                
                if (statement instanceof Execution execStatement) {
                    if (!execStatement.toExec) {
                        iterator.remove();
                        continue;
                    }
                    if (!execStatement.getDeclare().isEmpty()) {
                        for (String variable : execStatement.getDeclare()) {
                            this.stack.addAll(execStatement.getNestedExecutions().get(variable).getStatements());
                        }
                    }
                }
                statement.execute(heap, stack);
                iterator.remove();
            }
            
            // Når nåværende modus er tom, kjør nextMode automatisk om den finnes
            if (this.stack.isEmpty() && this.nextMode != null) {
                @SuppressWarnings("unchecked")
                Map<String, Execution> executions = (Map<String, Execution>) this.heap.get(Memory.EXECUTIONS);
                if (executions != null && executions.containsKey(this.nextMode)) {
                    Execution next = executions.get(this.nextMode);
                    System.out.println("Går videre til neste modus: " + this.nextMode);
                    // Legg inn instruksjonene for neste modus og ta med eventuell videre kjede
                    this.stack.addAll(next.getStatements());
                    this.nextMode = next.getNextMode();
                    // Fortsett loopen for å kjøre neste modus
                    continue;
                }
            }
            
            // Ikke flere instruksjoner og ingen nextMode -> ferdig
            break;
        }
    }

    public void execute() {
        execute(heap, stack);
    }

    @Override
    public Statement copy() {
        // For Execution holder det med en «overflatisk kopi» – objektet håndterer egen tilstand
        Execution e = new Execution(name, new ArrayList<>(statements), nestedExecutions, heap, stack, listeners, toExec);
        e.setNextMode(this.nextMode);
        e.setStartMode(this.startMode);
        return e;
    }
}
