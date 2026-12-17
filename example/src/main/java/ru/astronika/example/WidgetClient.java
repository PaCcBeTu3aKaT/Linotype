package ru.astronika.example;

import ru.astronika.linotype.client.Browser;

public final class WidgetClient {
    public static void changed(){Browser.text("status","Changed");}
    public static void save(){Browser.text("status","Saved");}
    public static void reset(){Browser.text("status","Reset");}
    public static void copy(){Browser.text("status","Copied");}
    public static void rename(){Browser.text("status","Renamed");}
}
