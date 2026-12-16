package ru.astronika.linotype.core;

import java.util.*;

/** Immutable keyed rows for tables, data lists and disclosure trees. */
public record DataSpec(List<String> columns,List<Item> items,String selectedKey) {
    public record Item(String key,List<String> cells,List<Item> children,boolean expanded) {
        public Item {
            if(key==null||!key.matches("[A-Za-z0-9][A-Za-z0-9_-]*"))throw new IllegalArgumentException("Invalid item key");
            cells=List.copyOf(cells);children=List.copyOf(children);
            if(cells.isEmpty())throw new IllegalArgumentException("Missing item text");
        }
        public static Item row(String key,String... cells){return new Item(key,List.of(cells),List.of(),false);}
        public static Item branch(String key,String label,boolean expanded,Item... children){
            return new Item(key,List.of(label),List.of(children),expanded);
        }
    }
    public DataSpec {
        columns=List.copyOf(columns);items=List.copyOf(items);
        selectedKey=selectedKey==null?"":selectedKey;
        var keys=new HashSet<String>();
        for(var item:items)collect(item,keys,0);
        if(!selectedKey.isEmpty()&&!keys.contains(selectedKey))throw new IllegalArgumentException("Unknown selected key: "+selectedKey);
    }
    private static void collect(Item item,Set<String> keys,int depth){
        if(depth>32||keys.size()>=10000)throw new IllegalArgumentException("Data view exceeds limits");
        if(!keys.add(item.key()))throw new IllegalArgumentException("Duplicate data key: "+item.key());
        for(var child:item.children())collect(child,keys,depth+1);
    }
    public void validate(ProjectModel.Kind kind){
        if(kind==ProjectModel.Kind.TABLE){
            if(columns.isEmpty()||columns.size()>64||columns.stream().anyMatch(String::isBlank))throw new IllegalArgumentException("Invalid columns");
        }else if(!columns.isEmpty())throw new IllegalArgumentException("Columns require table");
        if(!Set.of(ProjectModel.Kind.TABLE,ProjectModel.Kind.DATA_LIST,ProjectModel.Kind.TREE).contains(kind))throw new IllegalArgumentException("Not a data view");
        for(var item:items)validateItem(item,kind);
    }
    private void validateItem(Item item,ProjectModel.Kind kind){
        int width=kind==ProjectModel.Kind.TABLE?columns.size():1;
        if(item.cells().size()!=width)throw new IllegalArgumentException("Wrong cell count: "+item.key());
        if(kind!=ProjectModel.Kind.TREE&&(!item.children().isEmpty()||item.expanded()))throw new IllegalArgumentException("Branches require tree");
        for(var child:item.children())validateItem(child,kind);
    }
    public DataSpec select(String key){return new DataSpec(columns,items,key);}
    public DataSpec withItems(List<Item> next){
        var keys=new HashSet<String>();
        for(var item:next)collect(item,keys,0);
        return new DataSpec(columns,next,keys.contains(selectedKey)?selectedKey:"");
    }
}
