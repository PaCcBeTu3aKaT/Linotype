package ru.astronika.linotype.teavm;

import org.teavm.jso.*;
import ru.astronika.linotype.client.Browser;

/** Browser-side implementation, linked by TeaVM only. */
public final class TeaVmBrowser implements Browser.Runtime {
    @JSFunctor
    public interface Handler extends JSObject {
        void run();
    }

    @JSBody(params={"name","handler"},script="""
        for (const element of document.querySelectorAll('[data-linotype-click]')) {
            if (element.getAttribute('data-linotype-click') === name) {
                element.addEventListener('click', () => handler());
            }
        }
        """)
    public static native void bind(String name, Handler handler);

    @JSBody(params={"name","handler"},script="""
        if (document.documentElement.getAttribute('data-linotype-init') === name) handler();
        """)
    public static native void initialize(String name, Handler handler);

    @JSBody(params={"id","value"},script="""
        const node = document.getElementById(id);
        if (!node) throw new Error('Linotype: unknown DOM target '+id);
        node.textContent = value;
        """)
    private static native void writeText(String id, String value);

    @Override public void text(String id,String value) { writeText(id,value); }

    @JSBody(params={"key","value","persist"},script="""
        const buttons = Array.from(document.querySelectorAll('button[data-theme]'));
        if (!buttons.some(b => b.dataset.theme === value)) return;
        document.documentElement.dataset.theme = value;
        for (const b of buttons) b.setAttribute('aria-pressed',String(b.dataset.theme === value));
        if (persist) {try {localStorage.setItem(key,value);} catch (ignored) {}}
        """)
    private static native void applyTheme(String key,String value,boolean persist);

    @JSBody(params={"key","fallback"},script="""
        try {
            const saved = localStorage.getItem(key);
            if (Array.from(document.querySelectorAll('button[data-theme]')).some(b => b.dataset.theme === saved)) return saved;
        } catch (ignored) {}
        return fallback;
        """)
    private static native String savedTheme(String key,String fallback);

    @Override public void setTheme(String key,String value) { applyTheme(key,value,true); }
    @Override public void restoreTheme(String key,String fallback) { applyTheme(key,savedTheme(key,fallback),false); }

    @JSBody(params={"key","value","persist"},script="""
        const options={grid:['off','normal','strong'],scale:['small','normal','large'],motion:['on','off']};
        if (!Object.hasOwn(options,key) || !options[key].includes(value)) return;
        document.documentElement.dataset[key]=value;
        for (const b of document.querySelectorAll('button[data-pref]')) {
            if(b.dataset.pref===key) b.setAttribute('aria-pressed',String(b.dataset.value===value));
        }
        if(persist) {try {localStorage.setItem('linotype-pref-'+key,value);} catch (ignored) {}}
        """)
    private static native void applyPreference(String key,String value,boolean persist);

    @JSBody(params={"key","fallback"},script="""
        try {return localStorage.getItem('linotype-pref-'+key)||fallback;} catch (ignored) {return fallback;}
        """)
    private static native String savedPreference(String key,String fallback);

    @Override public void setPreference(String key,String value) { applyPreference(key,value,true); }
    @Override public void restorePreference(String key,String fallback) { applyPreference(key,savedPreference(key,fallback),false); }
}
