package ru.astronika.example;

import ru.astronika.linotype.web.*;
import java.nio.file.Path;
import static ru.astronika.linotype.web.Element.*;

/** All layout, style and event bindings are expressed in Java. */
public class Main {
    public static void main(String[] args) throws Exception {
        var buttonStyle = new Style().background(0x283c42).foreground(0xffffff)
                .padding(12).radius(3).borderless().pointer();
        var page = new Page("Линотип — Java Web", "ru", Element.main(
            section(
                paragraph("ЛИНОТИП / 0.2.0 ALPHA").styled(new Style().fontSize(13)),
                heading("Сайт на Java"),
                paragraph("Структура, оформление и логика этой страницы написаны только на Java."),
                subheading("Интерактивный счётчик"),
                paragraph("0").id("counter").styled(new Style().fontSize(52).bold()),
                div(button("+1").onClick("increment").styled(buttonStyle),
                    button("Сброс").onClick("reset").styled(buttonStyle)).styled(new Style().row().gap(10)),
                paragraph("Счётчик работает в браузере.").id("message"),
                button("Состояние: выключено").id("toggle").onClick("toggle").styled(buttonStyle),
                paragraph("Java → HTML / CSS / JavaScript. JVM посетителю не требуется.").styled(new Style().fontSize(13).marginTop(25))
            ).styled(new Style().maxWidth(700).center().padding(24))
        ).styled(new Style().background(0xeeede5).foreground(0x283c42).systemFont().padding(16)));
        WebExporter.build(page, Path.of(args[0]), Path.of(args[1]));
        System.out.println("Generated Java-only demo: "+args[1]);
    }
}
