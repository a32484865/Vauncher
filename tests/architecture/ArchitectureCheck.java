import com.sun.source.tree.*;
import com.sun.source.util.*;

import java.io.*;
import java.util.*;

import javax.lang.model.element.*;
import javax.tools.*;

/** Run on resolved Java symbols so static imports, lambdas and method references are checked. */
public final class ArchitectureCheck {
    private static final String ROOT = "com.val.carlauncher";
    private static final Map<String, Set<String>> ALLOWED =
            Map.ofEntries(
                    Map.entry("core", Set.of()),
                    Map.entry("localization", Set.of()),
                    Map.entry("images", Set.of()),
                    Map.entry("bluetooth", Set.of()),
                    Map.entry("platform", Set.of()),
                    Map.entry("platform.ts18", Set.of("platform")),
                    Map.entry("media", Set.of()),
                    Map.entry("preferences", Set.of("localization")),
                    Map.entry("apps", Set.of("localization", "preferences")),
                    Map.entry("vehicle", Set.of("core", "images", "localization")),
                    Map.entry("permissions", Set.of("core", "localization")),
                    Map.entry("setup", Set.of("preferences", "localization")),
                    Map.entry("startup", Set.of("apps", "preferences")),
                    Map.entry("navigation", Set.of("startup", "preferences", "localization")),
                    Map.entry(
                            "settings",
                            Set.of(
                                    "core",
                                    "preferences",
                                    "permissions",
                                    "apps",
                                    "vehicle",
                                    "localization")),
                    Map.entry(
                            "ui",
                            Set.of(
                                    "core",
                                    "preferences",
                                    "images",
                                    "apps",
                                    "media",
                                    "localization")));
    private final Map<String, Set<String>> classes = new TreeMap<>(), packages = new TreeMap<>();

    private static String module(String pkg) {
        return pkg.equals(ROOT) ? "entry" : pkg.substring(ROOT.length() + 1);
    }

    private static void add(Map<String, Set<String>> graph, String from, String to) {
        graph.computeIfAbsent(from, k -> new TreeSet<>());
        if (!from.equals(to)) graph.get(from).add(to);
    }

    private void inspect(CompilationUnitTree unit, Trees trees) {
        String pkg = unit.getPackageName().toString();
        String source =
                pkg + "." + new File(unit.getSourceFile().getName()).getName().replace(".java", "");
        if (source.equals(ROOT + ".R")) return;
        String from = module(pkg);
        if (!from.equals("entry") && !ALLOWED.containsKey(from))
            throw new IllegalStateException("Unknown module " + from);
        add(classes, source, source);
        add(packages, from, from);
        new TreePathScanner<Void, Void>() {
            public Void visitImport(ImportTree t, Void v) {
                return null;
            }

            private void reference() {
                Element element = trees.getElement(getCurrentPath());
                while (element != null
                        && !(element.getEnclosingElement() instanceof PackageElement))
                    element = element.getEnclosingElement();
                if (!(element instanceof TypeElement type)) return;
                String name = type.getQualifiedName().toString();
                if (from.equals("core") && name.startsWith("android."))
                    throw new IllegalStateException("Android in core: " + source + " -> " + name);
                if (!name.startsWith(ROOT + ".") || name.equals(ROOT + ".R")) return;
                String to = module(type.getEnclosingElement().toString());
                boolean carPlayApi = name.equals(ROOT + ".platform.CarPlayModule")
                        && Set.of("startup", "setup", "settings", "ui").contains(from);
                boolean startupProtocol = from.equals("startup") && name.equals(ROOT + ".platform.ProjectionProtocol");
                if (!startupProtocol && !carPlayApi && !from.equals("entry") && !from.equals(to) && !ALLOWED.get(from).contains(to))
                    throw new IllegalStateException(
                            "Forbidden dependency: " + source + " -> " + name);
                add(classes, source, name);
                add(packages, from, to);
            }

            public Void visitIdentifier(IdentifierTree t, Void v) {
                reference();
                return super.visitIdentifier(t, v);
            }

            public Void visitMemberSelect(MemberSelectTree t, Void v) {
                reference();
                return super.visitMemberSelect(t, v);
            }

            public Void visitMemberReference(MemberReferenceTree t, Void v) {
                reference();
                return super.visitMemberReference(t, v);
            }
        }.scan(unit, null);
    }

    private static void visit(
            String n, Map<String, Set<String>> graph, Set<String> done, Set<String> path) {
        if (done.contains(n)) return;
        if (!path.add(n)) throw new IllegalStateException("Dependency cycle: " + path + " -> " + n);
        for (String next : graph.getOrDefault(n, Set.of())) visit(next, graph, done, path);
        path.remove(n);
        done.add(n);
    }

    private static void check(Map<String, Set<String>> graph) {
        Set<String> done = new HashSet<>();
        for (String node : graph.keySet()) visit(node, graph, done, new LinkedHashSet<>());
    }

    public static void main(String[] args) throws Exception {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        ArchitectureCheck audit = new ArchitectureCheck();
        try (var manager =
                compiler.getStandardFileManager(
                        null, null, java.nio.charset.StandardCharsets.UTF_8)) {
            var files = manager.getJavaFileObjects(Arrays.copyOfRange(args, 2, args.length));
            var opts =
                    List.of(
                            "-encoding",
                            "UTF-8",
                            "-proc:none",
                            "-source",
                            "8",
                            "-target",
                            "8",
                            "-bootclasspath",
                            args[0],
                            "-d",
                            args[1]);
            var errors = new DiagnosticCollector<JavaFileObject>();
            JavacTask task = (JavacTask) compiler.getTask(null, manager, errors, opts, null, files);
            var units = task.parse();
            task.analyze();
            diagnostics(errors);
            Trees trees = Trees.instance(task);
            for (var unit : units) audit.inspect(unit, trees);
            check(audit.classes);
            check(audit.packages);
            System.out.printf(
                    "PASS: %d source units, %d packages, dependency rules and acyclic graphs%n",
                    audit.classes.size(), audit.packages.size());
            task.generate();
            diagnostics(errors);
            for (var d : errors.getDiagnostics()) System.err.println(d);
        }
    }

    private static void diagnostics(DiagnosticCollector<JavaFileObject> errors) {
        if (errors.getDiagnostics().stream().anyMatch(d -> d.getKind() == Diagnostic.Kind.ERROR)) {
            for (var d : errors.getDiagnostics()) System.err.println(d);
            throw new IllegalStateException("Compilation failed");
        }
    }
}
