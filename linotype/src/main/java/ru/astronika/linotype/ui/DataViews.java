package ru.astronika.linotype.ui;

import ru.astronika.linotype.core.DataSpec;
import ru.astronika.linotype.core.ProjectModel.Kind;
import ru.astronika.linotype.client.Browser;
import java.util.List;

/** Typed data-view operations for the TeaVM client. No raw markup is accepted. */
public final class DataViews {
    private DataViews(){}
    public static String selectedKey(String id){return Browser.selectedKey(id);}
    public static void select(String id,String key){Browser.selectKey(id,key);}
    public static void replace(String id,Kind kind,DataSpec data){
        data.validate(kind);
        var out=new StringBuilder();
        out.append("{\"columns\":");strings(out,data.columns());
        out.append(",\"selectedKey\":");quote(out,data.selectedKey());
        out.append(",\"items\":");items(out,data.items());out.append('}');
        Browser.replaceData(id,kind.name(),out.toString());
    }
    public static State.Subscription bind(State<DataSpec> state,String id,Kind kind){
        return state.bind(value->replace(id,kind,value));
    }
    private static void items(StringBuilder out,List<DataSpec.Item> items){
        out.append('[');
        boolean first=true;
        for(var item:items){
            if(!first)out.append(',');first=false;
            out.append("{\"key\":");quote(out,item.key());
            out.append(",\"cells\":");strings(out,item.cells());
            out.append(",\"expanded\":").append(item.expanded());
            out.append(",\"children\":");items(out,item.children());out.append('}');
        }
        out.append(']');
    }
    private static void strings(StringBuilder out,List<String> values){
        out.append('[');boolean first=true;
        for(String value:values){if(!first)out.append(',');first=false;quote(out,value);}
        out.append(']');
    }
    private static void quote(StringBuilder out,String value){
        out.append('"');
        for(int i=0;i<value.length();i++){
            char c=value.charAt(i);
            if(c=='"'||c=='\\')out.append('\\').append(c);
            else if(c<32||Character.isSurrogate(c)){
                out.append("\\u");
                for(int shift=12;shift>=0;shift-=4)out.append("0123456789abcdef".charAt((c>>shift)&15));
            }else out.append(c);
        }
        out.append('"');
    }
}
