package ru.astronika.example;

import ru.astronika.linotype.web.*;
import ru.astronika.linotype.client.ClientBackends;
import java.nio.file.Path;
import static ru.astronika.linotype.web.Element.*;

public final class TeaVmDemo {
    public static void main(String[] args) throws Exception {
        var css=new Css().rule("body","font","16px/1.5 system-ui,sans-serif","margin","0","background","#e7e4d9","color","#303d3f")
            .rule("html[data-theme=dark] body","background","#191d20","color","#ced1c8")
            .rule("main","max-width","40rem","margin","auto","padding","24px")
            .rule("button","font","inherit","padding","8px 12px","margin","4px");
        var site=new Website(css,Path.of(args[0]),null,"paper","initialize","Java bytecode demo",ClientBackends.find("teavm"));
        site.addPage("",new Page("TeaVM / Linotype", "ru",Element.main(
            heading("Java через TeaVM"),
            paragraph("Сумма с коэффициентом 2"),paragraph("0").id("total"),
            paragraph("Записей"),paragraph("0").id("count"),
            paragraph("Последняя запись"),paragraph("—").id("last"),
            button("Добавить").onClick("add"),button("Сброс").onClick("reset"),
            button("Бумага").attr("data-theme","paper").attr("aria-pressed","true").onClick("paper"),
            button("Графит").attr("data-theme","dark").attr("aria-pressed","false").onClick("dark")
        )));
        site.build(Path.of(args[1]));
    }
}
