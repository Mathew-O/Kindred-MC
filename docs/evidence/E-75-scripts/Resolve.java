// For every game member the adapter uses, asks the compiler which class declares it, and whether a class an
// ordinary client also has declares it. Needs the compile classpath of :companion-server-adapter.
// Usage: java Resolve.java <repo> <classpath> > members.tsv
import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.nio.file.*;
import java.util.*;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.lang.model.util.*;
import javax.tools.*;

public class Resolve {
    static Elements elements;
    static Types types;

    /** A class only a server's side has: the dedicated and integrated server's own classes, and its commands' source. */
    static boolean serverClass(TypeElement type) {
        String name = type.getQualifiedName().toString();
        return name.startsWith("net.minecraft.server.");
    }

    /** The nearest class outside the server that declares what {@code method} overrides, or null. */
    static TypeElement sharedDeclarer(ExecutableElement method, TypeElement from) {
        Deque<TypeMirror> next = new ArrayDeque<>(types.directSupertypes(from.asType()));
        Set<TypeElement> seen = new HashSet<>();
        while (!next.isEmpty()) {
            var type = (TypeElement) types.asElement(next.poll());
            if (type == null || !seen.add(type)) continue;
            next.addAll(types.directSupertypes(type.asType()));
            String name = type.getQualifiedName().toString();
            if (serverClass(type) || !name.startsWith("net.minecraft.")) continue;
            for (var other : ElementFilter.methodsIn(type.getEnclosedElements()))
                if (elements.overrides(method, other, from)) return type;
        }
        return null;
    }

    public static void main(String[] args) throws Exception {
        Path repo = Path.of(args[0]).toAbsolutePath().normalize();
        var compiler = ToolProvider.getSystemJavaCompiler();
        var files = compiler.getStandardFileManager(null, null, null);
        List<Path> sources = new ArrayList<>();
        for (String module : List.of("server-adapter")) // The other parts come compiled, on the classpath.
            try (var walk = Files.walk(repo.resolve("companion-" + module + "/src/main/java"))) {
                walk.filter(p -> p.toString().endsWith(".java")).sorted().forEach(sources::add);
            }
        var errors = new DiagnosticCollector<JavaFileObject>();
        var task = (JavacTask) compiler.getTask(null, files, errors, List.of("-proc:none", "-classpath", args[1]), null,
                files.getJavaFileObjectsFromPaths(sources));
        List<CompilationUnitTree> units = new ArrayList<>();
        task.parse().forEach(units::add);
        task.analyze();
        elements = task.getElements();
        types = task.getTypes();
        var trees = Trees.instance(task);
        long failed = errors.getDiagnostics().stream().filter(d -> d.getKind() == Diagnostic.Kind.ERROR).count();
        System.err.println("compile errors: " + failed);
        errors.getDiagnostics().stream().filter(d -> d.getKind() == Diagnostic.Kind.ERROR).limit(5).forEach(System.err::println);
        for (var unit : units) {
            String path = repo.relativize(Path.of(unit.getSourceFile().toUri())).toString();
            if (!path.startsWith("companion-server-adapter/")) continue;
            var lines = unit.getLineMap();
            new TreePathScanner<Void, Void>() {
                void emit(Tree at, String name) {
                    var element = trees.getElement(getCurrentPath());
                    if (element == null || !(element.getEnclosingElement() instanceof TypeElement owner)) return;
                    var kind = element.getKind();
                    if (kind != ElementKind.METHOD && kind != ElementKind.FIELD) return;
                    String declared = owner.getQualifiedName().toString();
                    if (!declared.startsWith("net.minecraft.") && !declared.startsWith("net.fabricmc.")) return;
                    String side = "shared";
                    if (serverClass(owner)) {
                        var up = element instanceof ExecutableElement m && !m.getModifiers().contains(Modifier.STATIC) ? sharedDeclarer(m, owner) : null;
                        if (up != null) declared = up.getQualifiedName().toString();
                        else side = "server";
                    }
                    long pos = trees.getSourcePositions().getEndPosition(unit, at);
                    if (pos < 0) pos = trees.getSourcePositions().getStartPosition(unit, at);
                    System.out.println(String.join("\t", path.substring(path.lastIndexOf('/') + 1), "" + lines.getLineNumber(pos), name, side, declared));
                }
                @Override public Void visitMethodInvocation(MethodInvocationTree t, Void v) {
                    var select = t.getMethodSelect();
                    String name = select instanceof MemberSelectTree s ? s.getIdentifier().toString() : select.toString();
                    emit(t, name);
                    return super.visitMethodInvocation(t, v);
                }
                @Override public Void visitMemberReference(MemberReferenceTree t, Void v) {
                    emit(t, t.getName().toString());
                    return super.visitMemberReference(t, v);
                }
                @Override public Void visitMemberSelect(MemberSelectTree t, Void v) {
                    // A call's own select was counted with the call.
                    var parent = getCurrentPath().getParentPath().getLeaf();
                    if (!(parent instanceof MethodInvocationTree i && i.getMethodSelect() == t)) emit(t, t.getIdentifier().toString());
                    return super.visitMemberSelect(t, v);
                }
            }.scan(unit, null);
        }
    }
}
