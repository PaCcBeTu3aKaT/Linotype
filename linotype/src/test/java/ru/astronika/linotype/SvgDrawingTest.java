package ru.astronika.linotype;
import org.junit.jupiter.api.Test;
import ru.astronika.linotype.web.SvgDrawing;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;
class SvgDrawingTest {
    @Test void serializesPrimitivesAndEscapesLabels(){
        var d=new SvgDrawing(100,100).circle(50,50,20,"#123456",2,"none").text(10,20,"A < B","#123456",8);
        var text=new String(d.bytes(),StandardCharsets.UTF_8);
        assertTrue(text.contains("A &lt; B"));
        assertTrue(text.contains("viewBox=\"0 0 100 100\""));
        assertTrue(text.endsWith("</svg>"));
        assertThrows(IllegalStateException.class,()->d.text(0,0,"x","#123456",1));
    }
}
