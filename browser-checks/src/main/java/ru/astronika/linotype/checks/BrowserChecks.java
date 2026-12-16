package ru.astronika.linotype.checks;

import com.microsoft.playwright.*;
import ru.astronika.linotype.cli.PreviewServer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Real browser execution, including the original Java API and the new project model. */
public final class BrowserChecks {
    public static void main(String[] args) throws Exception {
        try(var counter = new PreviewServer(Path.of(args[0]), 0);
            var model = new PreviewServer(Path.of(args[1]), 0);
            var playwright = Playwright.create()) {
            for(var type : List.of(playwright.chromium(),playwright.firefox(),playwright.webkit())) {
                try(var browser=type.launch()) {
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
                            page.locator("#details").click();
                            require(page.locator("h1").innerText().equals("Details"),"model route");
                            page.locator("#home").click();
                            require(page.locator("h1").innerText().equals("Java model"),"model return");
                            require(Boolean.TRUE.equals(page.evaluate("document.documentElement.scrollWidth <= innerWidth+1")),"model horizontal overflow");
                            require(errors.isEmpty(),"browser errors: "+errors);
                            System.out.println("PASS "+type.name()+" "+width+"px");
                        }
                    }
                }
            }
        }
    }
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
