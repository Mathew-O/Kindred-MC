// Lists every method call, method reference and game field read under a source root,
// with the receiver's declared type where the source says it. Parse only: no Minecraft
// classpath is needed. Usage: java Calls.java <repo> > calls.tsv
import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.nio.file.*;
import java.util.*;
import javax.tools.*;

public class Calls {
    public static void main(String[] args) throws Exception {
        Path repo = Path.of(args[0]).toAbsolutePath().normalize();
        var compiler = ToolProvider.getSystemJavaCompiler();
        var files = compiler.getStandardFileManager(null, null, null);
        List<Path> sources = new ArrayList<>();
        try (var s = Files.walk(repo)) {
            s.filter(p -> p.toString().endsWith(".java") && p.toString().contains("/src/main/")).sorted().forEach(sources::add);
        }
        var task = (JavacTask) compiler.getTask(null, files, d -> {}, List.of("-proc:none"), null,
                files.getJavaFileObjectsFromPaths(sources));
        List<CompilationUnitTree> units = new ArrayList<>();
        task.parse().forEach(units::add);
        // First pass: every type we declare, its methods' return types and its fields' types.
        Map<String, Map<String, String>> members = new HashMap<>();
        for (var unit : units) new TreeScanner<Void, String>() {
            @Override public Void visitClass(ClassTree c, String outer) {
                String name = c.getSimpleName().toString();
                var m = members.computeIfAbsent(name, k -> new HashMap<>());
                for (Tree t : c.getMembers()) {
                    if (t instanceof MethodTree mt && mt.getReturnType() != null)
                        m.put(mt.getName() + "()", simple(mt.getReturnType().toString()));
                    if (t instanceof VariableTree v && v.getType() != null) {
                        m.put(v.getName().toString(), simple(v.getType().toString()));
                        if (c.getKind() == Tree.Kind.RECORD) m.put(v.getName() + "()", simple(v.getType().toString()));
                    }
                }
                return super.visitClass(c, name);
            }
        }.scan(unit, null);
        var trees = Trees.instance(task);
        for (var unit : units) {
            String path = repo.relativize(Path.of(unit.getSourceFile().toUri())).toString();
            if (!path.startsWith("companion-server-adapter/")) continue;
            Set<String> mc = new HashSet<>();
            for (var i : unit.getImports()) {
                String q = i.getQualifiedIdentifier().toString();
                if (q.startsWith("net.minecraft") || q.startsWith("net.fabricmc") || q.startsWith("com.mojang"))
                    mc.add(q.substring(q.lastIndexOf('.') + 1));
            }
            var lines = unit.getLineMap();
            new TreePathScanner<Void, Void>() {
                final Deque<String> classes = new ArrayDeque<>();
                final Deque<String> methods = new ArrayDeque<>();
                Map<String, String> locals = new HashMap<>();
                int logging = 0;
                boolean command = false; // Inside a method a command source is handed to.

                @Override public Void visitClass(ClassTree c, Void v) {
                    classes.push(c.getSimpleName().toString());
                    super.visitClass(c, v);
                    classes.pop();
                    return null;
                }
                @Override public Void visitMethod(MethodTree m, Void v) {
                    var saved = locals;
                    locals = new HashMap<>(locals);
                    methods.push(m.getName().toString());
                    boolean outer = command;
                    for (var p : m.getParameters())
                        if (p.getType() != null && p.getType().toString().matches(".*(ServerCommandSource|CommandContext).*")) command = true;
                    super.visitMethod(m, v);
                    command = outer;
                    methods.pop();
                    locals = saved;
                    return null;
                }
                @Override public Void visitVariable(VariableTree t, Void v) {
                    super.visitVariable(t, v);
                    String type = t.getType() == null ? null : simple(t.getType().toString());
                    if ((type == null || type.equals("var")) && t.getInitializer() != null) type = typeOf(t.getInitializer());
                    if (type != null && !type.equals("var")) locals.put(t.getName().toString(), type);
                    else locals.remove(t.getName().toString());
                    return null;
                }
                @Override public Void visitBindingPattern(BindingPatternTree t, Void v) {
                    var var = t.getVariable();
                    if (var.getType() != null) locals.put(var.getName().toString(), simple(var.getType().toString()));
                    return null;
                }
                String typeOf(ExpressionTree e) {
                    if (e instanceof ParenthesizedTree p) return typeOf(p.getExpression());
                    if (e instanceof TypeCastTree c) return simple(c.getType().toString());
                    if (e instanceof NewClassTree n) return simple(n.getIdentifier().toString());
                    if (e instanceof IdentifierTree id) {
                        String n = id.getName().toString();
                        if (n.equals("this")) return classes.peek();
                        if (locals.containsKey(n)) return locals.get(n);
                        for (String c : classes) {
                            String t = members.getOrDefault(c, Map.of()).get(n);
                            if (t != null) return t;
                        }
                        if (Character.isUpperCase(n.charAt(0))) return n;
                        return null;
                    }
                    if (e instanceof MemberSelectTree s) {
                        String owner = typeOf(s.getExpression());
                        String n = s.getIdentifier().toString();
                        if (owner != null && members.containsKey(owner) && members.get(owner).containsKey(n)) return members.get(owner).get(n);
                        if (Character.isUpperCase(n.charAt(0))) return n;
                        return null;
                    }
                    if (e instanceof MethodInvocationTree i) {
                        var f = i.getMethodSelect();
                        if (f instanceof MemberSelectTree s) {
                            String owner = typeOf(s.getExpression());
                            if (owner != null && members.containsKey(owner)) return members.get(owner).get(s.getIdentifier() + "()");
                            return null;
                        }
                        for (String c : classes) {
                            String t = members.getOrDefault(c, Map.of()).get(f + "()");
                            if (t != null) return t;
                        }
                    }
                    return null;
                }
                void emit(Tree at, String kind, String receiverType, String receiver, String name) {
                    long pos = trees.getSourcePositions().getEndPosition(unit, at);
                    if (pos < 0) pos = trees.getSourcePositions().getStartPosition(unit, at);
                    String owner = "?";
                    if (receiverType != null && members.containsKey(receiverType) && !mc.contains(receiverType)) owner = "ours";
                    else if (receiverType != null && mc.contains(receiverType)) owner = "game";
                    receiver = receiver.replaceAll("\\s+", " ");
                    if (receiver.length() > 60) receiver = "…" + receiver.substring(receiver.length() - 59);
                    System.out.println(String.join("\t", path, "" + lines.getLineNumber(pos),
                            methods.isEmpty() ? "-" : methods.peek(), kind, owner,
                            receiverType == null ? "-" : receiverType, receiver, name, logging > 0 ? "log" : command ? "cmd" : "-"));
                }
                @Override public Void visitMethodInvocation(MethodInvocationTree t, Void v) {
                    var f = t.getMethodSelect();
                    String name = f instanceof MemberSelectTree s ? s.getIdentifier().toString() : f.toString();
                    String receiver = f instanceof MemberSelectTree s ? s.getExpression().toString() : "";
                    boolean log = receiver.matches("(?i).*\\b(log|logger)\\b.*") && name.matches("info|warn|error|debug|trace");
                    if (f instanceof MemberSelectTree s) emit(t, "call", typeOf(s.getExpression()), receiver, name);
                    else {
                        boolean own = false;
                        for (String c : classes) if (members.getOrDefault(c, Map.of()).containsKey(name + "()")) own = true;
                        if (!own) emit(t, "call", null, "", name);
                    }
                    if (log) logging++;
                    super.visitMethodInvocation(t, v);
                    if (log) logging--;
                    return null;
                }
                @Override public Void visitMemberReference(MemberReferenceTree t, Void v) {
                    emit(t, "ref", typeOf(t.getQualifierExpression()), t.getQualifierExpression().toString(), t.getName().toString());
                    return super.visitMemberReference(t, v);
                }
                @Override public Void visitMemberSelect(MemberSelectTree t, Void v) {
                    var parent = getCurrentPath().getParentPath().getLeaf();
                    boolean called = parent instanceof MethodInvocationTree i && i.getMethodSelect() == t;
                    String n = t.getIdentifier().toString();
                    String type = typeOf(t.getExpression());
                    // A field read on a game object: a lower-case name, not ours, not a package or a constant.
                    // Fields reached through a method call have no declared type, so these are also taken by name.
                    boolean named = n.matches("age|hurtTime|maxHurtTime|deathTime|selectedSlot|currentScreenHandler|playerScreenHandler|horizontalCollision|verticalCollision|fallDistance|experienceLevel|networkHandler|interactionManager|abilities|timeUntilRegen|forwardSpeed|sidewaysSpeed|sleepTimer|portalManager|lastAttackedTicks|fishHook|isClient|random");
                    if (!called && Character.isLowerCase(n.charAt(0)) && (mc.contains(type) || named && (type == null || !members.containsKey(type))))
                        emit(t, "field", type, t.getExpression().toString(), n);
                    return super.visitMemberSelect(t, v);
                }
            }.scan(unit, null);
        }
    }

    static String simple(String type) {
        String t = type.replaceAll("<.*", "").replace("[]", "").replace("...", "");
        return t.substring(t.lastIndexOf('.') + 1);
    }
}
