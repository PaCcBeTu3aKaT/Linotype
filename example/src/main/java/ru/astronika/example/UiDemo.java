package ru.astronika.example;

import ru.astronika.linotype.core.*;
import ru.astronika.linotype.core.ProjectModel.Page;
import ru.astronika.linotype.core.ControlSpec.Choice;
import ru.astronika.linotype.client.ClientBackends;
import ru.astronika.linotype.web.ProjectExporter;
import java.nio.file.Path;
import java.util.List;
import static ru.astronika.linotype.ui.Ui.*;
import static ru.astronika.linotype.core.NodeStyle.Property.*;

public final class UiDemo {
    public static void main(String[] args)throws Exception{
        var source=Path.of(args[0]).toAbsolutePath().normalize();
        var root=column("root",
            heading("title","Linotype UI"),
            textField("name","Name","","nameChanged"),
            label("greeting","Hello"),
            checkBox("enabled","Enable calculations",true,"enabledChanged"),
            select("mode","Mode","basic","modeChanged",new Choice("basic","Basic"),new Choice("advanced","Advanced")),
            label("selected","Basic"),
            slider("amount","Amount",3,1,10,1,"amountChanged"),
            label("quantity","3"),
            row("actions",button("add","Add","add"),button("reset","Reset","reset")),
            label("total","0")
        ).styled(NodeStyle.empty().with(MAX_WIDTH,640).with(PADDING,20).with(GAP,12));
        var project=new ProjectModel(1,"Linotype UI",List.of(new Page("","Linotype UI","en",root)),List.of(),source.getFileName().toString(),"initialize");
        ProjectExporter.build(project,source.getParent(),Path.of(args[1]),ClientBackends.find("teavm"));
    }
}
