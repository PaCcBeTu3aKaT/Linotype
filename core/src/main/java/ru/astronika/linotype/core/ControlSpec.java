package ru.astronika.linotype.core;

import java.util.*;

/** Target-independent initial control value and constraints. */
public record ControlSpec(String value,List<Choice> choices,int min,int max,int step,boolean disabled) {
    public record Choice(String value,String label) {
        public Choice {
            Objects.requireNonNull(value);Objects.requireNonNull(label);
            if(value.isEmpty()||label.isBlank())throw new IllegalArgumentException("Empty choice");
        }
    }
    public ControlSpec {
        Objects.requireNonNull(value);
        choices=List.copyOf(choices);
        var ids=new HashSet<String>();
        for(var choice:choices)if(!ids.add(choice.value()))throw new IllegalArgumentException("Duplicate choice: "+choice.value());
    }
    public static ControlSpec text(String initial){return new ControlSpec(initial,List.of(),0,0,0,false);}
    public static ControlSpec checkbox(boolean checked){return text(Boolean.toString(checked));}
    public static ControlSpec select(String selected,Choice... choices){return new ControlSpec(selected,List.of(choices),0,0,0,false);}
    public static ControlSpec range(int value,int min,int max,int step){return new ControlSpec(Integer.toString(value),List.of(),min,max,step,false);}
    public ControlSpec disabled(boolean value){return new ControlSpec(this.value,choices,min,max,step,value);}

    void validate(ProjectModel.Kind kind) {
        if(kind!=ProjectModel.Kind.SELECT&&!choices.isEmpty())throw new IllegalArgumentException("Unexpected choices");
        if(kind!=ProjectModel.Kind.RANGE&&(min!=0||max!=0||step!=0))throw new IllegalArgumentException("Unexpected range");
        switch(kind){
            case TEXT_FIELD -> {}
            case CHECK_BOX -> {if(!Set.of("true","false").contains(value))throw new IllegalArgumentException("Expected boolean");}
            case SELECT -> {if(choices.stream().noneMatch(c->c.value().equals(value)))throw new IllegalArgumentException("Unknown selected choice");}
            case RANGE -> {
                int n;
                try{n=Integer.parseInt(value);}catch(NumberFormatException ex){throw new IllegalArgumentException("Expected integer range value",ex);}
                if(min>=max||step<=0||n<min||n>max||((long)n-min)%step!=0)throw new IllegalArgumentException("Invalid range");
            }
            default -> throw new IllegalArgumentException("Not a control");
        }
    }
}
