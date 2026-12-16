package ru.astronika.linotype.core;

import java.util.*;

/** Immutable, renderer-independent appearance properties. Distances are logical pixels.
 * No raw CSS, selectors, URLs or browser-specific code in the model. */
public record NodeStyle(Map<Property,String> values) {
    public enum Property {
        BACKGROUND, FOREGROUND, BORDER_COLOR, BORDER_WIDTH, CORNER_RADIUS,
        PADDING, GAP, FONT_SIZE, FONT_WEIGHT, MAX_WIDTH, MIN_HEIGHT,
        ALIGN, JUSTIFY, TEXT_ALIGN, GRID_COLUMNS
    }
    public enum Viewport {
        PHONE(600), TABLET(900);
        private final int maxWidth;
        Viewport(int maxWidth) { this.maxWidth=maxWidth; }
        public int maxWidth() { return maxWidth; }
    }

    public NodeStyle {
        var copy=new EnumMap<Property,String>(Property.class);
        Objects.requireNonNull(values).forEach((key,value)-> {
            validate(key,value); copy.put(key,value);
        });
        values=Collections.unmodifiableMap(copy);
    }
    public static NodeStyle empty() { return new NodeStyle(Map.of()); }
    public NodeStyle with(Property key,int value) { return with(key,Integer.toString(value)); }
    public NodeStyle with(Property key,String value) {
        var copy=new EnumMap<Property,String>(Property.class);
        copy.putAll(values); copy.put(key,value); return new NodeStyle(copy);
    }
    public NodeStyle color(Property key,int rgb) {
        if(rgb<0||rgb>0xffffff)throw new IllegalArgumentException("Expected 24-bit RGB");
        return with(key,String.format(Locale.ROOT,"#%06x",rgb));
    }
    private static void validate(Property key,String value) {
        Objects.requireNonNull(key); Objects.requireNonNull(value);
        boolean valid=switch(key) {
            case BACKGROUND,FOREGROUND,BORDER_COLOR -> value.matches("#[0-9a-fA-F]{6}");
            case ALIGN -> Set.of("START","CENTER","END","STRETCH").contains(value);
            case JUSTIFY -> Set.of("START","CENTER","END","BETWEEN").contains(value);
            case TEXT_ALIGN -> Set.of("START","CENTER","END").contains(value);
            case FONT_WEIGHT -> Set.of("NORMAL","BOLD").contains(value);
            case GRID_COLUMNS -> integer(value,1,12);
            case FONT_SIZE -> integer(value,8,200);
            case BORDER_WIDTH -> integer(value,0,20);
            case MAX_WIDTH,MIN_HEIGHT -> integer(value,0,8192);
            default -> integer(value,0,512);
        };
        if(!valid)throw new IllegalArgumentException("Invalid "+key+": "+value);
    }
    private static boolean integer(String value,int min,int max) {
        if(!value.matches("0|[1-9][0-9]{0,4}"))return false;
        int n=Integer.parseInt(value); return n>=min&&n<=max;
    }
}
