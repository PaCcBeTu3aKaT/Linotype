package ru.astronika.linotype.ui;

import ru.astronika.linotype.core.ProjectModel.*;
import ru.astronika.linotype.core.ControlSpec;
import ru.astronika.linotype.core.DataSpec;

/** Java-facing component factories. Components remain editable model nodes. */
public final class Ui {
    private Ui(){}
    public static Node column(String id,Node... children){return Node.container(id,Kind.COLUMN,children);}
    public static Node row(String id,Node... children){return Node.container(id,Kind.ROW,children);}
    public static Node grid(String id,Node... children){return Node.container(id,Kind.GRID,children);}
    public static Node heading(String id,String text){return Node.text(id,Kind.HEADING,text);}
    public static Node label(String id,String text){return Node.text(id,Kind.TEXT,text);}
    public static Node button(String id,String text,String handler){return Node.button(id,text,handler);}
    public static Node textField(String id,String label,String initial,String handler){
        return Node.control(id,Kind.TEXT_FIELD,label,handler,ControlSpec.text(initial));
    }
    public static Node checkBox(String id,String label,boolean initial,String handler){
        return Node.control(id,Kind.CHECK_BOX,label,handler,ControlSpec.checkbox(initial));
    }
    public static Node select(String id,String label,String initial,String handler,ControlSpec.Choice... choices){
        return Node.control(id,Kind.SELECT,label,handler,ControlSpec.select(initial,choices));
    }
    public static Node table(String id,String label,String handler,DataSpec data){return Node.dataView(id,Kind.TABLE,label,handler,data);}
    public static Node dataList(String id,String label,String handler,DataSpec data){return Node.dataView(id,Kind.DATA_LIST,label,handler,data);}
    public static Node tree(String id,String label,String handler,DataSpec data){return Node.dataView(id,Kind.TREE,label,handler,data);}
    public static Node slider(String id,String label,int value,int min,int max,int step,String handler){
        return Node.control(id,Kind.RANGE,label,handler,ControlSpec.range(value,min,max,step));
    }
}
