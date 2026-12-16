package ru.astronika.linotype.teavm;

import com.sun.source.tree.*;
import com.sun.source.util.*;
import org.teavm.backend.javascript.JSModuleType;
import org.teavm.tooling.*;
import ru.astronika.linotype.client.*;
import javax.lang.model.element.*;
import javax.lang.model.type.TypeKind;
import javax.tools.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Compile trusted client sources to bytecode, then to a self-contained browser script. */
public final class TeaVmBackend implements ClientBackend {
    private static final String BROWSER = "ru.astronika.linotype.client.Browser";
    private static final Set<String> SUPPORTED = Set.of("text","value","checked","setValue","setChecked","setDisabled","selectedKey","selectKey","replaceData","setTheme","restoreTheme","setPreference","restorePreference");
    private record Metadata(String packageName,String className,Set<String> handlers,Set<String> targets) {}

    @Override public String id() { return "teavm"; }

    @Override public ClientCompiler.Result compile(Path source) throws IOException {
        var compiler=ToolProvider.getSystemJavaCompiler();
        if (compiler==null) throw new IOException("TeaVM backend requires a full JDK");
        Path temp=Files.createTempDirectory("linotype-teavm-");
        try {
            Path classes=Files.createDirectory(temp.resolve("classes"));
            String cp=System.getProperty("java.class.path");
            Metadata metadata=compileClient(compiler,source,classes,cp);
            String entry=metadata.packageName().isEmpty()?"LinotypeGeneratedEntry":metadata.packageName()+".LinotypeGeneratedEntry";
            Path bootstrap=temp.resolve("LinotypeGeneratedEntry.java");
            Files.writeString(bootstrap,bootstrap(metadata),StandardCharsets.UTF_8);
            compileBootstrap(compiler,bootstrap,classes,cp);
            if (!Files.isRegularFile(classes.resolve(entry.replace('.','/')+".class"))) throw new IOException("Missing generated entry class");

            var classpath=new ArrayList<File>();
            classpath.add(classes.toFile());
            for(String item:cp.split(java.util.regex.Pattern.quote(File.pathSeparator))) {
                if(!item.isBlank()) classpath.add(new File(item).getAbsoluteFile());
            }
            try (var loader=new URLClassLoader(new URL[]{classes.toUri().toURL()},TeaVmBackend.class.getClassLoader())) {
                var tool=new TeaVMTool();
                tool.setClassLoader(loader);
                tool.setClassPath(classpath);
                tool.setTargetType(TeaVMTargetType.JAVASCRIPT);
                tool.setJsModuleType(JSModuleType.UMD);
                tool.setMainClass(entry);
                tool.setEntryPointName("linotypeTeaVMStart");
                tool.setTargetDirectory(temp.toFile());
                tool.setTargetFileName("client.js");
                tool.setStrict(true);
                tool.setObfuscated(true);
                var log=new ConsoleTeaVMToolLog(false);
                try { tool.generate(); }
                catch(TeaVMToolException ex) { throw new IOException("TeaVM compilation failed",ex); }
                if(tool.wasCancelled() || tool.getProblemProvider()==null) throw new IOException("TeaVM compilation did not complete");
                if(!tool.getProblemProvider().getSevereProblems().isEmpty()) {
                    TeaVMProblemRenderer.describeProblems(tool.getDependencyInfo().getCallGraph(),tool.getProblemProvider(),log);
                    throw new IOException("TeaVM rejected client bytecode; see compiler diagnostics");
                }
            }
            Path result=temp.resolve("client.js");
            if(!Files.isRegularFile(result)) throw new IOException("TeaVM did not generate JavaScript");
            String script=Files.readString(result,StandardCharsets.UTF_8)+"\n;globalThis.linotypeTeaVMStart([]);\n";
            return new ClientCompiler.Result(script,metadata.handlers(),metadata.targets());
        } finally {
            try(var paths=Files.walk(temp)) {
                for(var path:paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }

    private static Metadata compileClient(JavaCompiler compiler, Path source, Path classes, String cp) throws IOException {
        var diagnostics=new DiagnosticCollector<JavaFileObject>();
        try(var manager=compiler.getStandardFileManager(diagnostics,Locale.ROOT,StandardCharsets.UTF_8)) {
            var task=(JavacTask)compiler.getTask(null,manager,diagnostics,
                List.of("-proc:none","-classpath",cp,"-d",classes.toString()),null,manager.getJavaFileObjects(source));
            var unit=task.parse().iterator().next();
            task.analyze();
            failOnErrors(diagnostics);
            String className=source.getFileName().toString().replaceFirst("[.]java$","");
            if(!className.matches("[A-Za-z][A-Za-z0-9_]*")||className.equals("LinotypeGeneratedEntry")) throw new IOException("Invalid client class name");
            String packageName=unit.getPackageName()==null?"":unit.getPackageName().toString();
            if(!packageName.isEmpty()&&!packageName.matches("[A-Za-z_][A-Za-z0-9_]*(?:[.][A-Za-z_][A-Za-z0-9_]*)*"))
                throw new IOException("Unsupported package name");
            var type=unit.getTypeDecls().stream().filter(c->c instanceof ClassTree ct && ct.getSimpleName().contentEquals(className))
                .map(c->(ClassTree)c).findFirst().orElseThrow(()->new IOException("Missing client class "+className));
            if(type.getKind()!=Tree.Kind.CLASS) throw new IOException("Expected a client class");
            var handlers=new TreeSet<String>();
            for(var member:type.getMembers()) {
                if(member instanceof MethodTree method
                    && method.getModifiers().getFlags().containsAll(Set.of(Modifier.PUBLIC,Modifier.STATIC))
                    && method.getReturnType()!=null && method.getReturnType().toString().equals("void")
                    && method.getParameters().isEmpty() && method.getThrows().isEmpty()) {
                    String name=method.getName().toString();
                    if(!name.matches("[A-Za-z][A-Za-z0-9_]*")) throw new IOException("Unsupported handler name: "+name);
                    handlers.add(name);
                }
            }
            if(handlers.isEmpty()) throw new IOException("No public static void handlers without arguments");
            var targets=new TreeSet<String>();
            var problems=new ArrayList<String>();
            var trees=Trees.instance(task);
            new TreePathScanner<Void,Void>() {
                private void inspect(javax.lang.model.element.Element element,List<? extends ExpressionTree> args) {
                    if(!(element instanceof ExecutableElement method)||!method.getEnclosingElement().toString().equals(BROWSER)) return;
                    String name=method.getSimpleName().toString();
                    if(!SUPPORTED.contains(name)) problems.add("Browser."+name+" is not supported by the TeaVM bridge; use source-js or a supported API");
                    else if(Set.of("text","value","checked","setValue","setChecked","setDisabled","selectedKey","selectKey","replaceData").contains(name)&&!args.isEmpty()&&args.getFirst() instanceof LiteralTree literal&&literal.getValue() instanceof String id) targets.add(id);
                }
                @Override public Void visitMethodInvocation(MethodInvocationTree tree,Void unused) {
                    inspect(trees.getElement(getCurrentPath()),tree.getArguments());
                    return super.visitMethodInvocation(tree,unused);
                }
                @Override public Void visitMemberReference(MemberReferenceTree tree,Void unused) {
                    inspect(trees.getElement(getCurrentPath()),List.of());
                    return super.visitMemberReference(tree,unused);
                }
            }.scan(unit,null);
            if(!problems.isEmpty()) throw new IOException(String.join("; ",problems));
            task.generate();
            failOnErrors(diagnostics);
            return new Metadata(packageName,className,handlers,targets);
        }
    }

    private static void compileBootstrap(JavaCompiler compiler,Path source,Path classes,String cp) throws IOException {
        var diagnostics=new DiagnosticCollector<JavaFileObject>();
        try(var manager=compiler.getStandardFileManager(diagnostics,Locale.ROOT,StandardCharsets.UTF_8)) {
            var options=List.of("-proc:none","-classpath",classes+File.pathSeparator+cp,"-d",classes.toString());
            if(!compiler.getTask(null,manager,diagnostics,options,null,manager.getJavaFileObjects(source)).call())
                throw new IOException("TeaVM bootstrap compilation failed: "+diagnostics.getDiagnostics());
        }
    }

    private static void failOnErrors(DiagnosticCollector<JavaFileObject> diagnostics) throws IOException {
        try {CompilationDiagnostics.requireValid(diagnostics,"client-java");}
        catch(CompilationDiagnostics ex){throw new IOException(ex.getMessage(),ex);}
    }

    private static String bootstrap(Metadata data) {
        var source=new StringBuilder();
        if(!data.packageName().isEmpty()) source.append("package ").append(data.packageName()).append(";\n");
        source.append("import ru.astronika.linotype.client.Browser;\n")
            .append("import ru.astronika.linotype.teavm.TeaVmBrowser;\n")
            .append("public final class LinotypeGeneratedEntry {\n public static void main(String[] args) {\n")
            .append("  Browser.installRuntime(new TeaVmBrowser());\n");
        for(String handler:data.handlers()) source.append("  TeaVmBrowser.bind(\"").append(handler).append("\",")
            .append(data.className()).append("::").append(handler).append(");\n");
        for(String handler:data.handlers()) source.append("  TeaVmBrowser.initialize(\"").append(handler).append("\",")
            .append(data.className()).append("::").append(handler).append(");\n");
        return source.append(" }\n}\n").toString();
    }
}
