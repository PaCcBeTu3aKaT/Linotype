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
