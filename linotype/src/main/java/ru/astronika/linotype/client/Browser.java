package ru.astronika.linotype.client;

/** Common client API. The lightweight compiler recognizes calls; a bytecode backend installs a bridge. */
public final class Browser {
    private static Runtime runtime;

    private Browser() {}

    public interface Runtime {
        void text(String id, String value);
        default String value(String id){throw unsupported();}
        default boolean checked(String id){throw unsupported();}
        default void setValue(String id,String value){throw unsupported();}
        default void setChecked(String id,boolean value){throw unsupported();}
        default void setDisabled(String id,boolean value){throw unsupported();}
        default String selectedKey(String id){throw unsupported();}
        default void selectKey(String id,String key){throw unsupported();}
        default void replaceData(String id,String kind,String payload){throw unsupported();}
        default void setTheme(String key, String value) { throw unsupported(); }
        default void restoreTheme(String key, String fallback) { throw unsupported(); }
        default void setPreference(String key, String value) { throw unsupported(); }
        default void restorePreference(String key, String fallback) { throw unsupported(); }
    }

    /** Backend bootstrap only. This is not a user event handler API. */
    public static void installRuntime(Runtime implementation) {
        if (runtime != null) throw new IllegalStateException("Browser runtime already installed");
        runtime = java.util.Objects.requireNonNull(implementation);
    }

    private static Runtime runtime() {
        if (runtime == null) throw unsupported();
        return runtime;
    }

    private static UnsupportedOperationException unsupported() {
        return new UnsupportedOperationException("Browser API requires a compatible exported client runtime");
    }

    public static void text(String id, String value) { runtime().text(id,value); }
    public static String value(String id){return runtime().value(id);}
    public static boolean checked(String id){return runtime().checked(id);}
    public static void setValue(String id,String value){runtime().setValue(id,value);}
    public static void setChecked(String id,boolean value){runtime().setChecked(id,value);}
    public static void setDisabled(String id,boolean value){runtime().setDisabled(id,value);}
    public static String selectedKey(String id){return runtime().selectedKey(id);}
    public static void selectKey(String id,String key){runtime().selectKey(id,key);}
    public static void replaceData(String id,String kind,String payload){runtime().replaceData(id,kind,payload);}
    public static void setTheme(String key, String value) { runtime().setTheme(key,value); }
    public static void restoreTheme(String key, String fallback) { runtime().restoreTheme(key,fallback); }
    public static void setPreference(String key, String value) { runtime().setPreference(key,value); }
    public static void restorePreference(String key, String fallback) { runtime().restorePreference(key,fallback); }

    // These specialized APIs are currently implemented by the lightweight compiler only.
    public static void enableDiagram(String id,String mode) { throw unsupported(); }
    public static void enablePageMotion(String navigationSelector,String orderAttribute) { throw unsupported(); }
    public static void enableMailForm(String id,String recipient) { throw unsupported(); }
}
