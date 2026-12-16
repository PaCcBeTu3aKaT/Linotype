package ru.astronika.linotype.client;
/** Client API recognized by the prototype compiler, not a JVM DOM implementation. */
public final class Browser {
    private Browser() {}
    public static void enableDiagram(String id,String mode) { throw new UnsupportedOperationException("Browser API executes in the exported client"); }
    public static void enablePageMotion(String navigationSelector,String orderAttribute) { throw new UnsupportedOperationException("Browser API executes in the exported client"); }
    public static void setPreference(String key,String value) { throw new UnsupportedOperationException("Browser API executes in the exported client"); }
    public static void restorePreference(String key,String fallback) { throw new UnsupportedOperationException("Browser API executes in the exported client"); }
    public static void enableMailForm(String id,String recipient) { throw new UnsupportedOperationException("Browser API executes in the exported client"); }
    public static void text(String id, String value) { throw new UnsupportedOperationException("Browser API executes in the exported client"); }
    public static void setTheme(String storageKey, String value) { throw new UnsupportedOperationException("Browser API executes in the exported client"); }
    public static void restoreTheme(String storageKey, String fallback) { throw new UnsupportedOperationException("Browser API executes in the exported client"); }
}
