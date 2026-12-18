package ru.astronika.linotype.checks;

import com.microsoft.playwright.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import ru.astronika.linotype.cli.PreviewServer;

/** Runs generated client code in a real browser, without a handwritten DOM test double. */
public final class CounterBrowserChecks {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Expected generated counter site directory");
        try (var server = new PreviewServer(Path.of(args[0]), 0);
             var playwright = Playwright.create()) {
            var options = new BrowserType.LaunchOptions();
            String chromium = System.getenv("CHROMIUM_PATH");
            if (chromium != null && !chromium.isBlank()) options.setExecutablePath(Path.of(chromium));
            try (var browser = playwright.chromium().launch(options);
                 var context = browser.newContext()) {
                var page = context.newPage();
                List<String> errors = new ArrayList<>();
                page.onPageError(errors::add);
                verify(page, server.address().toString());
                require(errors.isEmpty(), "Browser errors: " + errors);
            }
        }
        System.out.println("PASS: generated client, five and six clicks, reset, two boolean states");
    }

    static void verify(Page page, String address) {
        var response = page.navigate(address);
        require(response != null && response.ok(), "Counter page");
        require(page.locator("#counter").innerText().equals("0"), "Initial counter");
        var increment = page.locator("[data-linotype-click=increment]");
        for (int i = 0; i < 5; i++) increment.click();
        require(page.locator("#counter").innerText().equals("5"), "Five clicks");
        require(page.locator("#message").innerText().equals("Пять нажатий!"), "Five-click branch");
        increment.click();
        require(page.locator("#counter").innerText().equals("6"), "Six clicks");
        require(page.locator("#message").innerText().equals("Счётчик работает в браузере."), "Default branch");
        page.locator("[data-linotype-click=reset]").click();
        require(page.locator("#counter").innerText().equals("0"), "Reset counter");
        require(page.locator("#message").innerText().equals("Счётчик сброшен."), "Reset message");
        var toggle = page.locator("#toggle");
        toggle.click();
        require(toggle.innerText().equals("Состояние: включено"), "Toggle on");
        toggle.click();
        require(toggle.innerText().equals("Состояние: выключено"), "Toggle off");
    }

    private static void require(boolean condition, String details) {
        if (!condition) throw new AssertionError(details);
    }
}
