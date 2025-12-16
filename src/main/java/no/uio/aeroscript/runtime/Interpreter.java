package no.uio.aeroscript.runtime;

import no.uio.aeroscript.antlr.AeroScriptBaseVisitor;
import no.uio.aeroscript.antlr.AeroScriptParser;
import no.uio.aeroscript.ast.expr.*;
import no.uio.aeroscript.ast.stmt.*;
import no.uio.aeroscript.type.*;

import java.util.*;
public class Interpreter extends AeroScriptBaseVisitor<Object> {
    private final HashMap<Memory, Object> heap;
    private final Stack<Statement> stack;

    // For tester/bruk: lagre programmet og første execution
    private ArrayList<Execution> programExecutions = new ArrayList<>();
    private Execution firstExecution = null;

    public Interpreter(HashMap<Memory, Object> heap, Stack<Statement> stack) {
        this.heap = heap;
        this.stack = stack;
    }

    /* ---------- Små hjelpere ---------- */

    @SuppressWarnings("unchecked")
    private Map<String, Object> vars() {
        Map<String, Object> v = (Map<String, Object>) heap.get(Memory.VARIABLES);
        if (v == null) {
            v = new HashMap<>();
            heap.put(Memory.VARIABLES, v);
        }
        return v;
    }

    private ArrayList<Execution> finalizeProgram(ArrayList<Execution> executions) {
        this.programExecutions = executions;
        this.firstExecution = executions.isEmpty() ? null : executions.get(0);
        vars().put("initial execution", this.firstExecution);
        // Klargjør tabeller for hendelser (Oblig 3)
        heap.putIfAbsent(Memory.MESSAGES, new HashMap<String, String>());
        heap.putIfAbsent(Memory.REACTIONS, new HashMap<String, String>());
        return executions;
    }

    //Punkt og intervall

    @Override
    public Object visitPoint(AeroScriptParser.PointContext ctx) {
        Expression xNode = (Expression) visit(ctx.expression(0));
        Expression yNode = (Expression) visit(ctx.expression(1));
        float x = Float.parseFloat(xNode.evaluate().toString());
        float y = Float.parseFloat(yNode.evaluate().toString());
        return new Point(x, y);
    }

    @Override
    public Object visitRange(AeroScriptParser.RangeContext ctx) {
        Expression startNode = (Expression) visit(ctx.expression(0));
        Expression endNode = (Expression) visit(ctx.expression(1));
        float start = Float.parseFloat(startNode.evaluate().toString());
        float end = Float.parseFloat(endNode.evaluate().toString());
        return new Range(start, end);
    }

    /* ---------- Program (entry) ---------- */

    // Grammatikken ga label #ProgramMany; denne treffer ved visit(program)
    @Override
    public ArrayList<Execution> visitProgramMany(AeroScriptParser.ProgramManyContext ctx) {
        ArrayList<Execution> executions = new ArrayList<>();
        for (AeroScriptParser.ExecutionContext eCtx : ctx.execution()) {
            Object r = visit(eCtx);
            if (!(r instanceof Execution)) {
                throw new RuntimeException("visit(execution) must return Execution");
            }
            executions.add((Execution) r);
        }
        return finalizeProgram(executions);
    }

    /* ---------- execution/mode ---------- */

    // execution : ARROW? name=ID modeBlock (ARROW nextName=ID)?    #Exec
    public Object visitExec(AeroScriptParser.ExecContext ctx) {
        String name = ctx.name.getText();
        @SuppressWarnings("unchecked")
        ArrayList<Statement> stmts =
                (ArrayList<Statement>) visit(ctx.modeBlock());
        Execution execution = new Execution(name, stmts);
        // Marker startmodus dersom denne er prefikset med ->
        boolean isStart = ctx.getStart() != null && "->".equals(ctx.getStart().getText());
        execution.setStartMode(isStart);
        
        // Sett nextMode hvis den finnes
        if (ctx.nextName != null) {
            String nextModeName = ctx.nextName.getText();
            execution.setNextMode(nextModeName);
        }
        
        return execution;
    }

    // modeBlock : LCURL statement* RCURL  #ModeBlk
    public Object visitModeBlk(AeroScriptParser.ModeBlkContext ctx) {
        ArrayList<Statement> stmts = new ArrayList<>();
        for (AeroScriptParser.StatementContext sCtx : ctx.statement()) {
            stmts.add((Statement) visit(sCtx));
        }
        return stmts;
    }

    // statement : action | reaction | execution  #Stmt, #ReactionStmt, #ExecutionStmt
    @Override
    public Statement visitStmt(AeroScriptParser.StmtContext ctx) {
        return (Statement) visit(ctx.action());
    }

    @Override
    public Statement visitReactionStmt(AeroScriptParser.ReactionStmtContext ctx) {
        return (Statement) visit(ctx.reaction());
    }

    @Override
    public Statement visitExecutionStmt(AeroScriptParser.ExecutionStmtContext ctx) {
        return (Statement) visit(ctx.execution());
    }

    // reaction : ON event ARROW target=ID  #ReactionRule
    @Override
    public Statement visitReactionRule(AeroScriptParser.ReactionRuleContext ctx) {
        // Fyll reaction-tabellene og returner en no-op (reactions kjøres ikke umiddelbart)
        @SuppressWarnings("unchecked")
        Map<String, String> reactions = (Map<String, String>) heap.get(Memory.REACTIONS);
        @SuppressWarnings("unchecked")
        Map<String, String> messages = (Map<String, String>) heap.get(Memory.MESSAGES);

        // Sørg for at tabellene ikke er null
        if (reactions == null) {
            reactions = new HashMap<>();
            heap.put(Memory.REACTIONS, reactions);
        }
        if (messages == null) {
            messages = new HashMap<>();
            heap.put(Memory.MESSAGES, messages);
        }

        Object ev = visit(ctx.event());
        String target = ctx.target.getText();

        if (ev instanceof String evStr) {
            if ("obstacle".equals(evStr) || "low battery".equals(evStr)) {
                reactions.put(evStr, target);
            } else {
                // Andre tolkes som meldinger
                messages.put(evStr, target);
                // Legg til lytter for denne meldingen
                listeners.putIfAbsent(evStr, () -> {});
            }
        }

        // Legg også inn lytter-kroker slik at REPL kan sende videres
        listeners.putIfAbsent("obstacle", () -> {});
        listeners.putIfAbsent("low battery", () -> {});

        return new Statement() {
            @Override
            public void execute(HashMap<Memory, Object> heap, Stack<Statement> stack) {}
            @Override
            public Statement copy() { return this; }
        };
    }

    // event : OBSTACLE | LOW_BATTERY | MESSAGE [id]  #ObstacleEvent, #LowBatteryEvent, #MessageEvent
    @Override
    public Object visitObstacleEvent(AeroScriptParser.ObstacleEventContext ctx) {
        return "obstacle";
    }

    @Override
    public Object visitLowBatteryEvent(AeroScriptParser.LowBatteryEventContext ctx) {
        return "low battery";
    }

    @Override
    public Object visitMessageEvent(AeroScriptParser.MessageEventContext ctx) {
        return ctx.id.getText();
    }

    /* ---------- Actions ---------- */

    // RETURN TO BASE
    public Statement visitActReturnBase(AeroScriptParser.ActReturnBaseContext ctx) {
        return new ReturnToBase();
    }

    // MOVE TO POINT p=point (FOR t=expr SECONDS | AT SPEED s=expr)?
    public Statement visitActMoveToPoint(AeroScriptParser.ActMoveToPointContext ctx) {
        Expression x = visitExpression(ctx.p.left);
        Expression y = visitExpression(ctx.p.right);

        Expression duration = null;
        Expression speed = null;
        if (ctx.tail != null) {
            if (ctx.tail instanceof AeroScriptParser.TailTimeContext tt) {
                duration = visitExpression(tt.t);
            } else if (ctx.tail instanceof AeroScriptParser.TailSpeedContext ts) {
                speed = visitExpression(ts.s);
            }
        }
        return new MoveToPoint(x, y, duration, speed);
    }

    // MOVE BY dist=expr (FOR t=expr SECONDS | AT SPEED s=expr)?
    public Statement visitActMoveBy(AeroScriptParser.ActMoveByContext ctx) {
        Expression delta = visitExpression(ctx.dist);
        Expression duration = null, speed = null;
        if (ctx.tail != null) {
            if (ctx.tail instanceof AeroScriptParser.TailTimeContext tt) {
                duration = visitExpression(tt.t);
            } else if (ctx.tail instanceof AeroScriptParser.TailSpeedContext ts) {
                speed = visitExpression(ts.s);
            }
        }
        return new MoveBy(delta, duration, speed);
    }

    /* TURN (LEFT|RIGHT)? BY angle=expression (AT SPEED s=expression)? */
    public Statement visitActTurn(AeroScriptParser.ActTurnContext ctx) {
        // retning som String – Turn(String, Expression, Expression)
        String dir = "";
        if (ctx.dir != null) {
            String d = ctx.dir.getText().toLowerCase();
            if (d.equals("left"))  dir = "left";
            if (d.equals("right")) dir = "right";
        }

        Expression angle = visitExpression(ctx.angle);

        Expression speed = null;
        if (ctx.sp != null && ctx.sp instanceof AeroScriptParser.OnlySpeedContext os) {
            speed = visitExpression(os.s);
        }

        return new Turn(dir, angle, speed);
    }


    // ASCEND BY dist=expr (FOR t=expr SECONDS | AT SPEED s=expr)?
    public Statement visitActAscend(AeroScriptParser.ActAscendContext ctx) {
        Expression meters = visitExpression(ctx.dist);
        Expression duration = null, speed = null;
        if (ctx.tail != null) {
            if (ctx.tail instanceof AeroScriptParser.TailTimeContext tt) {
                duration = visitExpression(tt.t);
            } else if (ctx.tail instanceof AeroScriptParser.TailSpeedContext ts) {
                speed = visitExpression(ts.s);
            }
        }
        return new AscendBy(meters, duration, speed);
    }

    // DESCEND BY dist=expr (FOR t=expr SECONDS | AT SPEED s=expr)?
    public Statement visitActDescend(AeroScriptParser.ActDescendContext ctx) {
        Expression meters = visitExpression(ctx.dist);
        Expression duration = null, speed = null;
        if (ctx.tail != null) {
            if (ctx.tail instanceof AeroScriptParser.TailTimeContext tt) {
                duration = visitExpression(tt.t);
            } else if (ctx.tail instanceof AeroScriptParser.TailSpeedContext ts) {
                speed = visitExpression(ts.s);
            }
        }
        return new DescendBy(meters, duration, speed);
    }

    // DESCEND TO GROUND
    public Statement visitActDescendGround(AeroScriptParser.ActDescendGroundContext ctx) {
        return new DescendToGround();
    }

    /* ---------- Expressions ---------- */

    public Expression visitExpression(AeroScriptParser.ExpressionContext ctx) {
        return switch (ctx) {
            case AeroScriptParser.PlusExpContext pex   -> visitPlusExp(pex);
            case AeroScriptParser.MinusExpContext pex  -> visitMinusExp(pex);
            case AeroScriptParser.TimesExpContext pex  -> visitTimesExp(pex);
            case AeroScriptParser.NumExpContext pex    -> visitNumExp(pex);
            case AeroScriptParser.NegExpContext pex    -> visitNegExp(pex);
            case AeroScriptParser.ParentExpContext pex -> visitParentExp(pex);
            case AeroScriptParser.RangeExpContext pex  -> visitRangeExp(pex);
            case AeroScriptParser.PointExpContext pex  -> visitPointExp(pex);
            default -> new NumberExpression(0.0f);
        };
    }

    @Override
    public Expression visitPlusExp(AeroScriptParser.PlusExpContext ctx) {
        Expression left  = visitExpression(ctx.left);
        Expression right = visitExpression(ctx.right);
        return new OperationExpression("PLUS", left, right);
    }

    @Override
    public Expression visitMinusExp(AeroScriptParser.MinusExpContext ctx) {
        Expression left  = visitExpression(ctx.left);
        Expression right = visitExpression(ctx.right);
        return new OperationExpression("MINUS", left, right);
    }

    @Override
    public Expression visitTimesExp(AeroScriptParser.TimesExpContext ctx) {
        Expression left  = visitExpression(ctx.left);
        Expression right = visitExpression(ctx.right);
        return new OperationExpression("TIMES", left, right);
    }

    @Override
    public Expression visitNumExp(AeroScriptParser.NumExpContext ctx) {
        return new NumberExpression(Float.parseFloat(ctx.NUMBER().getText()));
    }

    @Override
    public Expression visitNegExp(AeroScriptParser.NegExpContext ctx) {
        return new NegNumberExpression(visitExpression(ctx.expression()));
    }

    @Override
    public Expression visitParentExp(AeroScriptParser.ParentExpContext ctx) {
        return visitExpression(ctx.expression());
    }

    @Override
    public Expression visitPointExp(AeroScriptParser.PointExpContext ctx) {
        Expression left  = visitExpression(ctx.point().left);
        Expression right = visitExpression(ctx.point().right);
        return new PointExpression(left, right);
    }

    @Override
    public Expression visitRangeExp(AeroScriptParser.RangeExpContext ctx) {
        Expression left  = visitExpression(ctx.range().left);
        Expression right = visitExpression(ctx.range().right);
        return new RangeExpression(left, right);
    }

    // Deleger til DroneState for tilstandsinformasjon
    public float getBatteryLevel() {
        return new DroneState(vars()).getBatteryLevel();
    }

    public float getAltitude() {
        return new DroneState(vars()).getAltitude();
    }

    public float getDistanceTravelled() {
        return new DroneState(vars()).getDistanceTravelled();
    }

    public Point getPosition() {
        return new DroneState(vars()).getPosition();
    }

    // Deleger til ExecutionEngine for programkjøring
    public void run(ArrayList<Execution> execs) {
        new ExecutionEngine(heap, stack).run(execs);
    }

    // START: lagt til for Obligatorisk 3
    private Map<String, Runnable> listeners = new HashMap<>();

    public void setFirstExecution(Execution firstExecution) {
        this.firstExecution = firstExecution;
    }

    public Map<String, Runnable> getListeners() {
        return listeners;
    }

    public Execution getFirstExecution() {
        return firstExecution;
    }
    // SLUTT: lagt til for Obligatorisk 3
}


