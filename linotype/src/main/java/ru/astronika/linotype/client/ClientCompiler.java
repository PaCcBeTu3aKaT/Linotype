package ru.astronika.linotype.client;

import com.sun.source.tree.*;
import com.sun.source.util.JavacTask;
import com.sun.source.util.Trees;
import com.sun.source.util.TreePath;
import javax.tools.*;
import javax.lang.model.type.TypeKind;
import java.nio.file.*;
import java.io.*;
import java.util.*;

/** Experimental allowlisted Java-source to JS compiler. Unsupported syntax fails the build. */
public final class ClientCompiler {
    public record Result(String javascript, Set<String> handlers, Set<String> targets) {
        public Result { handlers=Set.copyOf(handlers); targets=Set.copyOf(targets); }
    }
    private final Map<String,VariableTree> fields=new LinkedHashMap<>();
    private final Map<javax.lang.model.element.Element,String> locals=new HashMap<>();
    private int localCounter;
    private int loopDepth;
    private final Map<String,MethodTree> methods=new LinkedHashMap<>();
    private final Set<String> targets=new LinkedHashSet<>();
    private final StringBuilder out=new StringBuilder();
    private boolean themeRuntime;
    private boolean preferenceRuntime;
    private boolean mailRuntime;
    private boolean navigationRuntime;
    private boolean diagramRuntime;
    private Trees trees;
    private CompilationUnitTree unit;
    private ClientCompiler() {}
    public static Result compile(Path source) throws IOException {
        var compiler=ToolProvider.getSystemJavaCompiler();
        if(compiler==null) throw new IllegalStateException("A JDK is required");
        var diagnostics=new DiagnosticCollector<JavaFileObject>();
        try(var manager=compiler.getStandardFileManager(diagnostics,Locale.ROOT,java.nio.charset.StandardCharsets.UTF_8)) {
            var task=(JavacTask)compiler.getTask(null,manager,diagnostics,List.of("-proc:none","-classpath",System.getProperty("java.class.path")),null,manager.getJavaFileObjects(source));
            var units=task.parse().iterator();
            var unit=units.next();
            CompilationDiagnostics.requireValid(diagnostics,"client-java");
            // Collect the user-declared members before javac inserts a synthetic constructor.
            if(unit.getTypeDecls().size()!=1 || !(unit.getTypeDecls().getFirst() instanceof ClassTree cls) || cls.getKind()!=Tree.Kind.CLASS) throw error("Expected one client class");
            var members=List.copyOf(cls.getMembers());
            task.analyze();
            CompilationDiagnostics.requireValid(diagnostics,"client-java");
            var c=new ClientCompiler(); c.trees=Trees.instance(task); c.unit=unit;
            try {return c.emit(cls,members);}
            catch(CompilationDiagnostics ex){throw ex;}
            catch(IllegalArgumentException ex){
                throw new CompilationDiagnostics(List.of(new ru.astronika.linotype.core.BuildDiagnostic(
                    "linotype.unsupported",ru.astronika.linotype.core.BuildDiagnostic.Severity.ERROR,
                    "client-js",source.toString(),-1,-1,ex.getMessage())));
            }
        }
    }
    private Result emit(ClassTree cls,List<? extends Tree> members) {
        if(cls.getExtendsClause()!=null || !cls.getImplementsClause().isEmpty() || !cls.getTypeParameters().isEmpty() || !cls.getModifiers().getAnnotations().isEmpty()) throw error("Client inheritance, generics and annotations are unsupported");
        for(var member:members) {
            if(member instanceof VariableTree v) {
                var flags=v.getModifiers().getFlags();
                if(!flags.contains(javax.lang.model.element.Modifier.STATIC) || !Set.of(javax.lang.model.element.Modifier.STATIC,javax.lang.model.element.Modifier.PUBLIC,javax.lang.model.element.Modifier.PROTECTED,javax.lang.model.element.Modifier.PRIVATE).containsAll(flags) || v.getInitializer()==null || !v.getModifiers().getAnnotations().isEmpty()) throw error("Expected initialized mutable static field");
                if(!Set.of("int","boolean","java.lang.String").contains(trees.getTypeMirror(TreePath.getPath(unit,v.getType())).toString())) throw error("Unsupported field type: "+v.getType());
                fields.put(name(v.getName().toString()),v);
            } else if(member instanceof MethodTree m) {
                if(!m.getModifiers().getFlags().contains(javax.lang.model.element.Modifier.STATIC) || !Set.of(javax.lang.model.element.Modifier.STATIC,javax.lang.model.element.Modifier.PUBLIC,javax.lang.model.element.Modifier.PROTECTED,javax.lang.model.element.Modifier.PRIVATE).containsAll(m.getModifiers().getFlags()) || m.getReturnType()==null || !m.getReturnType().toString().equals("void") || !m.getParameters().isEmpty() || !m.getTypeParameters().isEmpty() || !m.getThrows().isEmpty() || m.getBody()==null || !m.getModifiers().getAnnotations().isEmpty()) throw error("Expected static void handler with no arguments");
                methods.put(name(m.getName().toString()),m);
            } else throw error("Unsupported member: "+member.getKind());
        }
        out.append("// Generated by Linotype. Do not edit.\n\"use strict\";\n(() => {\n");
        for(var e:fields.entrySet()) {
            if(!(e.getValue().getInitializer() instanceof LiteralTree)) throw error("Field initializer must be a literal");
            out.append("let v_").append(e.getKey()).append(" = ").append(expr(e.getValue().getInitializer())).append(";\n");
        }
        for(var e:methods.entrySet()) { locals.clear(); out.append("function h_").append(e.getKey()).append("() "); stmt(e.getValue().getBody()); out.append("\n"); }
        out.append("const handlers = new Map([");
        for(var key:methods.keySet()) out.append("[").append(quote(key)).append(",h_").append(key).append("],");
        out.append("]);\nfor (const el of document.querySelectorAll('[data-linotype-click]')) {\n  const handler = handlers.get(el.dataset.linotypeClick);\n  if (handler) el.addEventListener('click', handler);\n}\nfor (const event of ['input','change']) {\n  for (const el of document.querySelectorAll('[data-linotype-'+event+']')) {\n    const handler = handlers.get(el.getAttribute('data-linotype-'+event));\n    if (handler) el.addEventListener(event,handler);\n  }\n}\nfor(const root of document.querySelectorAll('[data-linotype-select]')) {\n  const handler=handlers.get(root.getAttribute('data-linotype-select'));\n  if(handler) root.addEventListener('click',event=>{\n    const button=event.target.closest('button[data-lt-key]');\n    if(!button||button.closest('[data-linotype-select]')!==root)return;\n    root.dataset.selectedKey=button.dataset.ltKey;\n    for(const item of root.querySelectorAll('button[data-lt-key]')) item.setAttribute('aria-pressed',String(item===button));\n    handler();\n  });\n}\n");
        if(themeRuntime) out.append("""
            function themeButtons() { return Array.from(document.querySelectorAll('button[data-theme]')); }
            function applyTheme(key, value, persist) {
              const buttons = themeButtons();
              if (!buttons.some(b => b.dataset.theme === value)) return;
              document.documentElement.dataset.theme = value;
              for (const b of buttons) b.setAttribute('aria-pressed', String(b.dataset.theme === value));
              if (persist) { try { localStorage.setItem(key, value); } catch {} }
            }
            function restoreTheme(key, fallback) {
              let value = fallback;
              try { const saved = localStorage.getItem(key); if (themeButtons().some(b => b.dataset.theme === saved)) value = saved; } catch {}
              applyTheme(key, value, false);
            }
            """);
        if(preferenceRuntime) out.append("""
            function preference(key,value,persist) {
              if (!['grid','scale','motion'].includes(key)) return;
              const options = {grid:['off','normal','strong'],scale:['small','normal','large'],motion:['on','off']};
              if (!options[key].includes(value)) return;
              document.documentElement.dataset[key] = value;
              for (const b of document.querySelectorAll('button[data-pref]')) {
                if (b.dataset.pref === key) b.setAttribute('aria-pressed',String(b.dataset.value===value));
              }
              if(persist) {try {localStorage.setItem('linotype-pref-'+key,value);} catch {}}
            }
            function restorePreference(key,fallback) {
              let value=fallback;
              try {value=localStorage.getItem('linotype-pref-'+key)||fallback;} catch {}
              preference(key,value,false);
            }
            """);
        if(mailRuntime) out.append("""
            function enableMailForm(id,recipient) {
              const form=document.getElementById(id);
              if(!form || form.dataset.mailRecipient!==recipient) return;
              form.addEventListener('submit',event=>{
                event.preventDefault();
                if(!form.reportValidity()) return;
                const subject=form.elements.namedItem('subject').value.trim();
                const body=form.elements.namedItem('message').value.trim();
                const product=form.elements.namedItem('product')?.value || '';
                const kind=form.elements.namedItem('kind')?.value || '';
                if(!subject || !body) return;
                location.href='mailto:'+recipient+'?subject='+encodeURIComponent([product,kind,subject].filter(Boolean).join(' / '))+'&body='+encodeURIComponent(body);
              });
            }
            """);
        if(navigationRuntime) out.append("""
            function enablePageMotion(selector,attribute) {
              function rank(url) {
                if(!url) return -1;
                const target=new URL(url,location.href);
                const norm=u=>u.pathname.replace(/index[.]html$/,'').replace(/[/]$/,'');
                for(const a of document.querySelectorAll(selector)) {
                  const link=new URL(a.href,location.href);
                  if(link.origin===target.origin && norm(link)===norm(target)) return Number(a.getAttribute(attribute));
                }
                return -1;
              }
              function direction(activation,transition) {
                if(!transition) return;
                let motion='on';
                try {motion=localStorage.getItem('linotype-pref-motion')||'on';} catch {}
                if(motion==='off'||matchMedia('(prefers-reduced-motion: reduce)').matches) {transition.skipTransition();return;}
                const from=rank(activation?.from?.url),to=rank(activation?.entry?.url);
                if(from>=0&&to>=0&&from>to) transition.types?.add('backwards');
              }
              addEventListener('pageswap',e=>direction(e.activation,e.viewTransition));
              addEventListener('pagereveal',e=>direction(window.navigation?.activation,e.viewTransition));
              try {
                if(sessionStorage.getItem('linotype-drawing-seen')) document.documentElement.dataset.seen='yes';
                else if(document.querySelector('.intro figure')) sessionStorage.setItem('linotype-drawing-seen','yes');
              } catch {}
            }
            """);
        if(diagramRuntime) out.append("""
            function enableDiagram(id,mode) {
              const root=document.getElementById(id);
              if(!root || root.dataset.interactive) return;
              const nodes=[...root.querySelectorAll('[data-node]')];
              const edges=[...root.querySelectorAll('[data-edge-from]')];
              const details=[...root.querySelectorAll('[data-detail]')];
              const scroll=root.querySelector('.diagram-scroll'), canvas=root.querySelector('.diagram-canvas');
              const selected=new Set();
              let multi=false, zoom=1, drag=null;
              root.dataset.interactive='true';
              function render() {
                const neighbors=new Set(selected);
                for(const e of edges) {
                  const active=selected.has(e.dataset.edgeFrom)||selected.has(e.dataset.edgeTo);
                  e.classList.toggle('related',active);
                  if(active){neighbors.add(e.dataset.edgeFrom);neighbors.add(e.dataset.edgeTo);}
                }
                root.toggleAttribute('data-selection',selected.size>0);
                for(const n of nodes){
                  const active=selected.has(n.dataset.node);
                  n.classList.toggle('selected',active);
                  n.classList.toggle('related',neighbors.has(n.dataset.node));
                  n.setAttribute('aria-pressed',String(active));
                }
                for(const d of details)d.classList.toggle('selected',selected.has(d.dataset.detail));
              }
              function select(n,additive) {
                if(!additive)selected.clear();
                if(selected.has(n.dataset.node))selected.delete(n.dataset.node);
                else selected.add(n.dataset.node);
                render();
              }
              function scale(value) {
                zoom=Math.max(1,Math.min(2.5,value));
                canvas.style.width=(zoom*100)+'%';
                canvas.style.minWidth=(540*zoom)+'px';
                root.querySelector('.diagram-scale').textContent=Math.round(zoom*100)+'%';
              }
              for(const n of nodes){
                n.setAttribute('role','button');
                n.addEventListener('click',e=>{e.preventDefault();select(n,mode==='multiple'&&(e.shiftKey||multi));});
                n.addEventListener('keydown',e=>{if(e.key===' '){e.preventDefault();select(n,mode==='multiple'&&(e.shiftKey||multi));}});
                if(location.hash==='#'+n.id)selected.add(n.dataset.node);
              }
              root.addEventListener('click',e=>{
                const action=e.target.closest('[data-diagram-action]');
                if(!action)return;
                e.preventDefault();
                switch(action.dataset.diagramAction){
                  case 'clear':selected.clear();render();break;
                  case 'in':scale(zoom+.25);break;
                  case 'out':scale(zoom-.25);break;
                  case 'reset':scale(1);scroll.scrollLeft=0;scroll.scrollTop=0;break;
                  case 'multi':multi=!multi;action.setAttribute('aria-pressed',String(multi));break;
                }
              });
              root.addEventListener('keydown',e=>{if(e.key==='Escape'){selected.clear();render();}});
              scroll.addEventListener('pointerdown',e=>{
                if(e.pointerType!=='mouse'||e.button!==0||e.target.closest('[data-node]'))return;
                drag={x:e.clientX,y:e.clientY,left:scroll.scrollLeft,top:scroll.scrollTop,moved:false};
                scroll.setPointerCapture(e.pointerId);
              });
              scroll.addEventListener('pointermove',e=>{
                if(!drag)return;
                if(Math.abs(e.clientX-drag.x)+Math.abs(e.clientY-drag.y)>4)drag.moved=true;
                if(drag.moved){scroll.dataset.dragging='true';scroll.scrollLeft=drag.left+drag.x-e.clientX;scroll.scrollTop=drag.top+drag.y-e.clientY;}
              });
              scroll.addEventListener('pointerup',()=>{if(drag&&!drag.moved){selected.clear();render();}drag=null;delete scroll.dataset.dragging;});
              scroll.addEventListener('pointercancel',()=>{drag=null;delete scroll.dataset.dragging;});
              render();
            }
            """);
        out.append("const init = document.documentElement && document.documentElement.dataset && document.documentElement.dataset.linotypeInit;\nif (init && handlers.has(init)) handlers.get(init)();\n})();\n");
        return new Result(out.toString(),methods.keySet(),targets);
    }
    private void stmt(StatementTree s) {
        switch(s) {
            case BlockTree b -> { out.append("{\n"); for(var item:b.getStatements()) stmt(item); out.append("}\n"); }
            case ExpressionStatementTree e -> {
                var x=e.getExpression();
                if(x instanceof AssignmentTree || isUpdate(x)) out.append(updateExpression(x)).append(";\n");
                else if(x instanceof MethodInvocationTree m) {
                    var element=trees.getElement(TreePath.getPath(unit,m));
                    if(element==null || !element.getEnclosingElement().toString().equals("ru.astronika.linotype.client.Browser") || m.getArguments().size()!=2 || !(m.getArguments().getFirst() instanceof LiteralTree l) || !(l.getValue() instanceof String id)) throw error("Expected supported Browser API call");
                    switch(element.getSimpleName().toString()) {
                        case "text" -> { targets.add(id); out.append("document.getElementById(").append(quote(id)).append(").textContent = ").append(expr(m.getArguments().get(1))).append(";\n"); }
                        case "setTheme" -> { themeRuntime=true; out.append("applyTheme(").append(quote(id)).append(',').append(expr(m.getArguments().get(1))).append(",true);\n"); }
                        case "restoreTheme" -> { themeRuntime=true; out.append("restoreTheme(").append(quote(id)).append(',').append(expr(m.getArguments().get(1))).append(");\n"); }
                        case "setPreference" -> { preferenceRuntime=true; out.append("preference(").append(quote(id)).append(',').append(expr(m.getArguments().get(1))).append(",true);\n"); }
                        case "restorePreference" -> { preferenceRuntime=true; out.append("restorePreference(").append(quote(id)).append(',').append(expr(m.getArguments().get(1))).append(");\n"); }
                        case "enableMailForm" -> { mailRuntime=true; out.append("enableMailForm(").append(quote(id)).append(',').append(expr(m.getArguments().get(1))).append(");\n"); }
                        case "enablePageMotion" -> { navigationRuntime=true; out.append("enablePageMotion(").append(quote(id)).append(',').append(expr(m.getArguments().get(1))).append(");\n"); }
                        case "enableDiagram" -> { diagramRuntime=true; out.append("enableDiagram(").append(quote(id)).append(',').append(expr(m.getArguments().get(1))).append(");\n"); }
                        default -> throw error("Unsupported Browser API: "+element.getSimpleName());
                    }
                } else throw error("Unsupported statement: "+x.getKind());
            }
            case VariableTree v -> {
                var symbol=trees.getElement(TreePath.getPath(unit,v));
                if(symbol==null||v.getInitializer()==null||!Set.of("int","boolean","java.lang.String").contains(symbol.asType().toString())
                    ||!v.getModifiers().getAnnotations().isEmpty()||!Set.of(javax.lang.model.element.Modifier.FINAL).containsAll(v.getModifiers().getFlags()))
                    throw error("Expected initialized int, boolean or String local variable");
                var value=expr(v.getInitializer());
                var key="l_"+(++localCounter);
                locals.put(symbol,key);
                out.append(v.getModifiers().getFlags().contains(javax.lang.model.element.Modifier.FINAL)?"const ":"let ").append(key).append(" = ").append(value).append(";\n");
            }
            case WhileLoopTree w -> {
                out.append("while (").append(expr(w.getCondition())).append(") {\n");
                loopDepth++; stmt(w.getStatement()); loopDepth--; out.append("}\n");
            }
            case DoWhileLoopTree w -> {
                out.append("do {\n");loopDepth++;stmt(w.getStatement());loopDepth--;
                out.append("} while (").append(expr(w.getCondition())).append(");\n");
            }
            case ForLoopTree f -> {
                out.append("{\n");
                for(var init:f.getInitializer())stmt(init);
                out.append("for (;").append(f.getCondition()==null?"true":expr(f.getCondition())).append(';');
                boolean first=true;
                for(var update:f.getUpdate()){
                    if(!first)out.append(',');
                    out.append(updateExpression(update.getExpression()));first=false;
                }
                out.append(") {\n");loopDepth++;stmt(f.getStatement());loopDepth--;out.append("}\n}\n");
            }
            case BreakTree b -> {
                if(loopDepth==0||b.getLabel()!=null)throw error("Only unlabelled loop break is supported");
                out.append("break;\n");
            }
            case ContinueTree b -> {
                if(loopDepth==0||b.getLabel()!=null)throw error("Only unlabelled loop continue is supported");
                out.append("continue;\n");
            }
            case IfTree i -> { out.append("if (").append(expr(i.getCondition())).append(") {\n"); stmt(i.getThenStatement()); out.append("}\n"); if(i.getElseStatement()!=null) {out.append("else {\n");stmt(i.getElseStatement());out.append("}\n");} }
            default -> throw error("Unsupported statement: "+s.getKind());
        }
    }
    private static boolean isUpdate(ExpressionTree x) {
        return x instanceof UnaryTree u && Set.of(Tree.Kind.POSTFIX_INCREMENT,Tree.Kind.PREFIX_INCREMENT,Tree.Kind.POSTFIX_DECREMENT,Tree.Kind.PREFIX_DECREMENT).contains(u.getKind());
    }
    private String updateExpression(ExpressionTree x) {
        if(x instanceof AssignmentTree a) return field(a.getVariable())+" = "+expr(a.getExpression());
        if(isUpdate(x)) {
            var u=(UnaryTree)x;var f=field(u.getExpression());
            boolean inc=u.getKind()==Tree.Kind.POSTFIX_INCREMENT||u.getKind()==Tree.Kind.PREFIX_INCREMENT;
            return f+" = ("+f+(inc?" + 1":" - 1")+") | 0";
        }
        throw error("Unsupported loop update: "+x.getKind());
    }
    private String field(ExpressionTree e) {
        if(e instanceof IdentifierTree) {
            var symbol=trees.getElement(TreePath.getPath(unit,e));
            if(locals.containsKey(symbol))return locals.get(symbol);
        }
        if(e instanceof IdentifierTree i && fields.containsKey(i.getName().toString()) && Objects.equals(trees.getElement(TreePath.getPath(unit,e)), trees.getElement(TreePath.getPath(unit,fields.get(i.getName().toString()))))) return "v_"+i.getName();
        throw error("Expected client state field: "+e);
    }
    private String expr(ExpressionTree e) {
        return switch(e) {
            case LiteralTree l -> switch(l.getValue()) { case Integer n -> n.toString(); case Boolean b -> b.toString(); case String s -> quote(s); default -> throw error("Unsupported literal"); };
            case IdentifierTree i -> field(i);
            case ParenthesizedTree p -> "("+expr(p.getExpression())+")";
            case UnaryTree u -> switch(u.getKind()) {case LOGICAL_COMPLEMENT -> "(!"+expr(u.getExpression())+")";case UNARY_MINUS -> "((-"+expr(u.getExpression())+")|0)";default -> throw error("Unsupported unary operator: "+u.getKind());};
            case BinaryTree b -> binary(b);
            default -> throw error("Unsupported expression: "+e.getKind());
        };
    }
    private String binary(BinaryTree b) {
        String a=expr(b.getLeftOperand()),z=expr(b.getRightOperand());
        var type=trees.getTypeMirror(TreePath.getPath(unit,b));
        if(b.getKind()==Tree.Kind.MULTIPLY) return "Math.imul("+a+","+z+")";
        if(b.getKind()==Tree.Kind.PLUS || b.getKind()==Tree.Kind.MINUS) {
            String op=b.getKind()==Tree.Kind.PLUS?"+":"-";
            if(type.getKind()==TypeKind.INT) return "(("+a+op+z+")|0)";
            if(b.getKind()==Tree.Kind.PLUS && type.toString().equals("java.lang.String")) return "("+a+"+"+z+")";
            throw error("Unsupported arithmetic type: "+type);
        }
        if((b.getKind()==Tree.Kind.EQUAL_TO || b.getKind()==Tree.Kind.NOT_EQUAL_TO) && (trees.getTypeMirror(TreePath.getPath(unit,b.getLeftOperand())).getKind()==TypeKind.DECLARED || trees.getTypeMirror(TreePath.getPath(unit,b.getRightOperand())).getKind()==TypeKind.DECLARED)) throw error("Reference equality is unsupported");
        String op=switch(b.getKind()) {case EQUAL_TO->"===";case NOT_EQUAL_TO->"!==";case LESS_THAN->"<";case LESS_THAN_EQUAL->"<=";case GREATER_THAN->">";case GREATER_THAN_EQUAL->">=";case CONDITIONAL_AND->"&&";case CONDITIONAL_OR->"||";default->throw error("Unsupported operator: "+b.getKind());};
        return "("+a+op+z+")";
    }
    private static String name(String value) { if(!value.matches("[A-Za-z][A-Za-z0-9_]*")) throw error("Unsupported identifier: "+value); return value; }
    private static IllegalArgumentException error(String message) { return new IllegalArgumentException("Linotype client: "+message); }
    static String quote(String s) { var b=new StringBuilder("\""); for(char c:s.toCharArray()) { if(c=='"' || c=='\\') b.append('\\').append(c); else if(c<32 || c>126 || c=='<') b.append("\\u%04x".formatted((int)c)); else b.append(c); } return b.append('"').toString(); }
}
