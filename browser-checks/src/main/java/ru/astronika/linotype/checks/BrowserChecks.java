package ru.astronika.linotype.checks;

import com.microsoft.playwright.*;
import ru.astronika.linotype.cli.PreviewServer;
import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;
import java.util.Comparator;
import ru.astronika.linotype.cli.LivePreview;
import ru.astronika.linotype.core.ProjectModel;
import ru.astronika.linotype.web.ProjectExporter;
import static ru.astronika.linotype.core.ProjectModel.*;
import static ru.astronika.linotype.core.ProjectModel.Node.text;
import java.util.ArrayList;
import java.util.List;

/** Real browser execution, including the original Java API and the new project model. */
public final class BrowserChecks {
    public static void main(String[] args) throws Exception {
        try(var counter = new PreviewServer(Path.of(args[0]), 0);
            var model = new PreviewServer(Path.of(args[1]), 0);
            var teavm = new PreviewServer(Path.of(args[2]), 0);
            var ui = new PreviewServer(Path.of(args[3]), 0);
            var data = new PreviewServer(Path.of(args[4]), 0);
            var widgets = new PreviewServer(Path.of(args[5]), 0);
            var teaWidgets = new PreviewServer(Path.of(args[6]), 0);
            var playwright = Playwright.create()) {
            for(var type : List.of(playwright.chromium(),playwright.firefox(),playwright.webkit())) {
                try(var browser=type.launch()) {
                    verifyLivePreview(browser);
                    for(int width : new int[]{390,1280}) {
                        try(var context=browser.newContext(new Browser.NewContextOptions().setViewportSize(width,844))) {
                            var page=context.newPage();
                            var errors=new ArrayList<String>();page.onPageError(errors::add);
                            page.navigate(counter.address().toString());
                            require(page.locator("#counter").innerText().equals("0"),"initial count");
                            for(int i=0;i<5;i++)page.locator("[data-linotype-click=increment]").click();
                            require(page.locator("#counter").innerText().equals("5"),"count");
                            require(page.locator("#message").innerText().equals("Пять нажатий!"),"condition");
                            page.locator("[data-linotype-click=reset]").click();
                            require(page.locator("#counter").innerText().equals("0"),"reset");
                            page.locator("#toggle").click();
                            require(page.locator("#toggle").innerText().equals("Состояние: включено"),"toggle");
                            require(Boolean.TRUE.equals(page.evaluate("document.documentElement.scrollWidth <= innerWidth+1")),"counter horizontal overflow");
                            page.navigate(model.address().toString());
                            require(page.locator("h1").innerText().equals("Java model"),"model home");
                            var columns=(Number)page.locator("#cards").evaluate("e => getComputedStyle(e).gridTemplateColumns.split(' ').length");
                            require(columns.intValue()==(width<=600?1:2),"responsive model grid");
                            require(page.locator("#cards").evaluate("e => getComputedStyle(e).gap").equals(width<=600?"8px":"20px"),"responsive model gap");
                            page.locator("#details").click();
                            require(page.locator("h1").innerText().equals("Details"),"model route");
                            page.locator("#home").click();
                            require(page.locator("h1").innerText().equals("Java model"),"model return");
                            require(Boolean.TRUE.equals(page.evaluate("document.documentElement.scrollWidth <= innerWidth+1")),"model horizontal overflow");
                            page.navigate(teavm.address().toString());
                            require(page.locator("#total").innerText().equals("0"),"TeaVM initialization");
                            for(int i=0;i<3;i++) page.locator("[data-linotype-click=add]").click();
                            require(page.locator("#total").innerText().equals("18"),"TeaVM Java collection calculation");
                            require(page.locator("#count").innerText().equals("3"),"TeaVM count");
                            require(page.locator("#last").innerText().equals("Запись 3"),"TeaVM record");
                            page.locator("[data-linotype-click=dark]").click();
                            require(page.locator("html").getAttribute("data-theme").equals("dark"),"TeaVM theme");
                            page.reload();
                            require(page.locator("html").getAttribute("data-theme").equals("dark"),"TeaVM persisted theme");
                            page.locator("[data-linotype-click=add]").click();
                            page.locator("[data-linotype-click=reset]").click();
                            require(page.locator("#count").innerText().equals("0"),"TeaVM reset");
                            page.navigate(ui.address().toString());
                            require(page.locator("#greeting").innerText().equals("Hello"),"UI initial greeting");
                            page.locator("#name").fill("Kit");
                            require(page.locator("#greeting").innerText().equals("Hello, Kit"),"reactive name");
                            page.locator("#mode").selectOption("advanced");
                            require(page.locator("#selected").innerText().equals("Advanced"),"reactive select");
                            page.locator("#amount").focus();
                            page.locator("#amount").press("End");
                            require(page.locator("#quantity").innerText().equals("10"),"reactive slider");
                            page.locator("#add").click();
                            require(page.locator("#total").innerText().equals("20"),"reactive calculation");
                            page.locator("#enabled").uncheck();
                            require(page.locator("#add").isDisabled(),"reactive disabled");
                            page.locator("#reset").click();
                            require(page.locator("#total").innerText().equals("0"),"UI reset");
                            require(page.locator("#name").inputValue().isEmpty(),"name reset");
                            require(page.locator("#enabled").isChecked(),"checkbox reset");
                            require(page.locator("#mode").inputValue().equals("basic"),"select reset");
                            require(page.locator("#amount").inputValue().equals("3"),"slider reset");
                            require(page.locator("#add").isEnabled(),"button reset");
                            require(Boolean.TRUE.equals(page.evaluate("document.documentElement.scrollWidth <= innerWidth+1")),"UI horizontal overflow");
                            page.navigate(data.address().toString());
                            page.locator("#products [data-lt-key=linotype]").click();
                            require(page.locator("#selection").innerText().equals("linotype"),"table selection");
                            page.locator("#sort").click();
                            require(page.locator("#products tbody tr").first().innerText().contains("Irkut"),"table sort");
                            require(page.locator("#products [data-lt-key=linotype]").getAttribute("aria-pressed").equals("true"),"selection preserved");
                            page.locator("#products [data-lt-key=orbita]").click();
                            page.locator("#filter").click();
                            require(page.locator("#products tbody tr").count()==1,"table filter");
                            require(page.locator("#products").getAttribute("data-selected-key").isEmpty(),"removed key cleared");
                            page.locator("#restore").click();
                            require(page.locator("#products tbody tr").count()==3,"table restore");
                            page.locator("#categories [data-lt-key=tools]").click();
                            require(page.locator("#selection").innerText().equals("tools"),"list selection");
                            page.locator("#files summary").last().click();
                            page.locator("#files [data-lt-key=main]").click();
                            require(page.locator("#selection").innerText().equals("main"),"tree selection");
                            page.locator("#refresh").click();
                            require(page.locator("#files [data-lt-key=extra]").isVisible(),"expanded tree retained");
                            require(page.locator("#files [data-lt-key=main]").getAttribute("aria-pressed").equals("true"),"tree selection retained");
                            require(Boolean.TRUE.equals(page.evaluate("document.documentElement.scrollWidth <= innerWidth+1")),"data horizontal overflow");
                            for(var server:List.of(widgets,teaWidgets)){
                                page.navigate(server.address().toString());
                                require(page.locator("#overview").isVisible()&&!page.locator("#settings").isVisible(),"initial tab");
                                page.locator("#overview-lt-tab").press("ArrowRight");
                                require(page.locator("#settings").isVisible(),"keyboard tab");
                                page.locator("#name").fill("Other");
                                page.locator("#overview-lt-tab").click();
                                page.locator("#settings-lt-tab").click();
                                require(page.locator("#name").inputValue().equals("Other"),"tab state retained");
                                page.locator("#information button[data-lt-dialog-open]").click();
                                require(page.locator("#information-lt-dialog").isVisible(),"dialog open");
                                page.keyboard().press("Escape");
                                require(!page.locator("#information-lt-dialog").isVisible(),"dialog escape");
                                require(Boolean.TRUE.equals(page.locator("#information button[data-lt-dialog-open]").evaluate("e => e===document.activeElement")),"dialog focus restored");
                                page.locator("#actions button[data-lt-menu-trigger]").press("ArrowDown");
                                page.keyboard().press("ArrowDown");
                                page.keyboard().press("Enter");
                                require(page.locator("#status").innerText().equals("Reset"),"menu keyboard action");
                                require(!page.locator("#actions-lt-popup").isVisible(),"menu action closes");
                                page.locator("#file").click(new Locator.ClickOptions().setButton(com.microsoft.playwright.options.MouseButton.RIGHT));
                                require(page.locator("#context-lt-popup").isVisible(),"context menu");
                                page.locator("#copy").click();
                                require(page.locator("#status").innerText().equals("Copied"),"context action");
                                page.locator("#context button[data-lt-menu-trigger]").click();
                                page.keyboard().press("Escape");
                                require(!page.locator("#context-lt-popup").isVisible(),"context escape");
                                require(Boolean.TRUE.equals(page.evaluate("document.documentElement.scrollWidth <= innerWidth+1")),"widgets horizontal overflow");
                            }
                            require(errors.isEmpty(),"browser errors: "+errors);
                            System.out.println("PASS "+type.name()+" "+width+"px");
                        }
                    }
                }
            }
        }
    }
    private static void verifyLivePreview(Browser browser)throws Exception {
        Path temp=Files.createTempDirectory("linotype-browser-live-");
        try {
            Path source=Files.writeString(temp.resolve("content.txt"),"Before");
            try(var live=new LivePreview(temp,0,dir->{
                String value=Files.readString(source);
                if(value.equals("broken"))throw new IOException("Intentional invalid project");
                var project=new ProjectModel(1,"Live preview",List.of(
                    new ProjectModel.Page("","Home","en",text("title",Kind.HEADING,value))),List.of(),null);
                ProjectExporter.build(project,temp,dir);
            });var context=browser.newContext()){
                var page=context.newPage();
                var errors=new ArrayList<String>();page.onPageError(errors::add);
                page.navigate(live.address().toString());
                require(page.locator("h1").innerText().equals("Before"),"live initial build");
                Files.writeString(source,"broken");
                require(!live.refreshIfChanged(),"broken build must not publish");
                page.locator("#linotype-development-status").waitFor();
                require(page.locator("h1").innerText().equals("Before"),"live keeps previous build");
                Files.writeString(source,"After recovery");
                require(live.refreshIfChanged(),"live publish");
                page.waitForFunction("document.querySelector('h1')?.textContent === 'After recovery'");
                require(page.locator("#linotype-development-status").count()==0,"notice removed after reload");
                require(errors.isEmpty(),"live browser errors: "+errors);
                System.out.println("PASS live reload and recovery "+browser.browserType().name());
            }
        }finally{
            try(var paths=Files.walk(temp)){
                for(var path:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);
            }
        }
    }

    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
