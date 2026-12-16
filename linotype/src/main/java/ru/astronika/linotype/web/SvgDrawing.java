package ru.astronika.linotype.web;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Vector drawing primitives. The SVG serialization belongs to the browser target. */
public final class SvgDrawing {
    private final MarkupWriter writer=new MarkupWriter();
    private boolean closed;
    public SvgDrawing(int width,int height) {
        if(width<=0||height<=0)throw new IllegalArgumentException("Invalid drawing bounds");
        writer.start("svg");writer.attribute("xmlns","http://www.w3.org/2000/svg");
        writer.attribute("viewBox","0 0 "+width+" "+height);writer.attribute("fill","none");writer.finish();
    }
    private SvgDrawing shape(String kind,String... attrs) {
        if(closed)throw new IllegalStateException("Drawing already exported");
        writer.start(kind);
        for(int i=0;i<attrs.length;i+=2)writer.attribute(attrs[i],attrs[i+1]);
        writer.finish();writer.end(kind);return this;
    }
    public SvgDrawing line(double x1,double y1,double x2,double y2,String ink,double width,String dash){
        return shape("line","x1",""+x1,"y1",""+y1,"x2",""+x2,"y2",""+y2,"stroke",ink,"stroke-width",""+width,"stroke-dasharray",dash);
    }
    public SvgDrawing rectangle(double x,double y,double width,double height,String ink,double stroke,String dash){
        return shape("rect","x",""+x,"y",""+y,"width",""+width,"height",""+height,"stroke",ink,"stroke-width",""+stroke,"stroke-dasharray",dash);
    }
    public SvgDrawing circle(double x,double y,double radius,String ink,double stroke,String dash){
        return shape("circle","cx",""+x,"cy",""+y,"r",""+radius,"stroke",ink,"stroke-width",""+stroke,"stroke-dasharray",dash);
    }
    public SvgDrawing ellipse(double x,double y,double rx,double ry,double rotation,String ink,double stroke){
        return shape("ellipse","cx",""+x,"cy",""+y,"rx",""+rx,"ry",""+ry,"transform","rotate("+rotation+" "+x+" "+y+")","stroke",ink,"stroke-width",""+stroke);
    }
    public SvgDrawing path(String geometry,String ink,double stroke,String fill){
        return shape("path","d",geometry,"stroke",ink,"stroke-width",""+stroke,"fill",fill,"stroke-linecap","round","stroke-linejoin","round");
    }
    public SvgDrawing text(double x,double y,String text,String ink,double size){
        if(closed)throw new IllegalStateException("Drawing already exported");
        writer.start("text");writer.attribute("x",""+x);writer.attribute("y",""+y);writer.attribute("fill",ink);writer.attribute("font-size",""+size);writer.attribute("font-family","monospace");writer.finish();writer.text(Objects.requireNonNull(text));writer.end("text");return this;
    }
    public byte[] bytes(){
        if(!closed){writer.end("svg");closed=true;}
        return writer.toString().getBytes(StandardCharsets.UTF_8);
    }
}
