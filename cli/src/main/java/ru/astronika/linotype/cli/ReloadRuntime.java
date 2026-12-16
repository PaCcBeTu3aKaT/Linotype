package ru.astronika.linotype.cli;

/** Development-only browser runtime; never included in exported production sites. */
final class ReloadRuntime {
    private ReloadRuntime() {}
    static final String SCRIPT="""
        (() => {
          const revision = new URL(document.currentScript.src).searchParams.get('v');
          let notice;
          function show(message) {
            if (!notice) {
              notice = document.createElement('div');
              notice.id = 'linotype-development-status';
              notice.setAttribute('role','status');
              Object.assign(notice.style, {
                position:'fixed',bottom:'12px',left:'12px',right:'12px',zIndex:'2147483647',
                padding:'12px',background:'#272c30',color:'#f4e3d0',border:'1px solid #d88a55',
                font:'14px system-ui,sans-serif',whiteSpace:'pre-wrap'
              });
              document.body.appendChild(notice);
            }
            notice.textContent=message;
          }
          async function poll() {
            try {
              const response=await fetch('/.linotype/status',{cache:'no-store'});
              if(!response.ok)throw new Error('preview unavailable');
              const [current,status]=(await response.text()).split('\\n');
              if(current!==revision) {location.reload();return;}
              if(status==='error') show('Linotype: build failed. Last successful version is shown. See the terminal.');
              else if(notice) {notice.remove();notice=undefined;}
            } catch (error) {
              show('Linotype: development server unavailable. Reconnecting.');
            }
            setTimeout(poll,600);
          }
          poll();
        })();
        """;
}
