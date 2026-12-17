package ru.astronika.example;

import ru.astronika.linotype.core.ProjectModel;
import ru.astronika.linotype.core.ProjectModel.Page;
import ru.astronika.linotype.client.ClientBackends;
import ru.astronika.linotype.web.ProjectExporter;
import static ru.astronika.linotype.ui.Ui.*;
import java.util.List;
import java.nio.file.Path;

public final class WidgetDemo {
    public static void main(String[] args)throws Exception{
        var source=Path.of(args[0]).toAbsolutePath().normalize();
        var root=column("root",heading("title","Linotype widgets"),
            tabs("workspace","Workspace","overview",
                tab("overview","Overview",label("intro","Project overview")),
                tab("settings","Settings",textField("name","Name","Kit","changed"))),
            dialog("information","Information",label("message","Native modal dialog")),
            menu("actions","Actions",button("save","Save","save"),button("reset","Reset","reset")),
            contextMenu("context","File actions",label("file","Project.java"),
                button("copy","Copy","copy"),button("rename","Rename","rename")),
            label("status","None"));
        var model=new ProjectModel(1,"Widgets",List.of(new Page("","Widgets","en",root)),List.of(),source.getFileName().toString());
        ProjectExporter.build(model,source.getParent(),Path.of(args[1]),ClientBackends.find(args[2]));
    }
}
