package ru.astronika.linotype.web;

/** Shared target adapter for native dialogs, tab navigation and action popups. */
final class WidgetRuntime {
    private WidgetRuntime(){}
    static final String SCRIPT="""
        (() => {
          for (const root of document.querySelectorAll('[data-lt-tabs]')) {
            const list=root.querySelector(':scope > [role=tablist]');
            const tabs=Array.from(list.querySelectorAll(':scope > [role=tab]'));
            function activate(tab,focus) {
              for(const button of tabs) {
                const active=button===tab;
                button.setAttribute('aria-selected',String(active));
                button.tabIndex=active?0:-1;
                document.getElementById(button.getAttribute('aria-controls')).hidden=!active;
              }
              root.dataset.activeTab=tab.getAttribute('aria-controls');
              if(focus)tab.focus();
            }
            list.addEventListener('click',event=>{
              const tab=event.target.closest('[role=tab]');
              if(tabs.includes(tab))activate(tab,true);
            });
            list.addEventListener('keydown',event=>{
              const index=tabs.indexOf(event.target);
              if(index<0)return;
              let next;
              switch(event.key){
                case 'ArrowRight':next=(index+1)%tabs.length;break;
                case 'ArrowLeft':next=(index+tabs.length-1)%tabs.length;break;
                case 'Home':next=0;break;
                case 'End':next=tabs.length-1;break;
                default:return;
              }
              event.preventDefault();
              activate(tabs[next],true);
            });
          }
          for(const trigger of document.querySelectorAll('[data-lt-dialog-open]')){
            const dialog=document.getElementById(trigger.dataset.ltDialogOpen);
            trigger.addEventListener('click',()=>{
              if(!dialog.open)dialog.showModal();
            });
            for(const button of dialog.querySelectorAll('[data-lt-dialog-close]')){
              if(button.closest('dialog')===dialog)button.addEventListener('click',()=>dialog.close());
            }
            dialog.addEventListener('close',()=>{if(trigger.isConnected)trigger.focus();});
          }
          let active=null;
          function close(restore){
            if(!active)return;
            const old=active;active=null;
            old.popup.hidden=true;old.trigger.setAttribute('aria-expanded','false');
            if(restore&&old.origin.isConnected)old.origin.focus({preventScroll:true});
          }
          for(const root of document.querySelectorAll('[data-lt-menu]')){
            const trigger=root.querySelector(':scope > [data-lt-menu-trigger]');
            const popup=root.querySelector(':scope > [role=menu]');
            const surface=root.querySelector(':scope > [data-lt-context-surface]');
            const items=()=>Array.from(popup.querySelectorAll('[role=menuitem]:not(:disabled)'));
            function open(origin,x,y,last=false){
              close(false);
              popup.hidden=false;trigger.setAttribute('aria-expanded','true');
              const rect=popup.getBoundingClientRect();
              popup.style.left=Math.max(8,Math.min(x,innerWidth-rect.width-8))+'px';
              popup.style.top=Math.max(8,Math.min(y,innerHeight-rect.height-8))+'px';
              active={root,trigger,popup,origin};
              const buttons=items();
              (last?buttons.at(-1):buttons[0])?.focus({preventScroll:true});
            }
            function anchored(last=false){
              const rect=trigger.getBoundingClientRect();
              open(trigger,rect.left,rect.bottom+4,last);
            }
            trigger.addEventListener('click',()=>{
              if(active?.root===root)close(true);
              else anchored();
            });
            trigger.addEventListener('keydown',event=>{
              if(event.key==='ArrowDown'||event.key==='ArrowUp'){
                event.preventDefault();anchored(event.key==='ArrowUp');
              }
            });
            if(surface){
              surface.addEventListener('contextmenu',event=>{
                event.preventDefault();
                open(surface,event.clientX,event.clientY);
              });
              surface.addEventListener('keydown',event=>{
                if(event.key==='ContextMenu'||(event.shiftKey&&event.key==='F10')){
                  event.preventDefault();
                  const rect=surface.getBoundingClientRect();open(surface,rect.left,rect.bottom);
                }
              });
            }
            popup.addEventListener('keydown',event=>{
              const buttons=items(), index=buttons.indexOf(document.activeElement);
              let next;
              switch(event.key){
                case 'ArrowDown':next=(index+1)%buttons.length;break;
                case 'ArrowUp':next=(index+buttons.length-1)%buttons.length;break;
                case 'Home':next=0;break;
                case 'End':next=buttons.length-1;break;
                case 'Escape':event.preventDefault();event.stopPropagation();close(true);return;
                case 'Tab':close(true);return;
                default:return;
              }
              event.preventDefault();buttons[next]?.focus({preventScroll:true});
            });
            popup.addEventListener('click',event=>{
              if(event.target.closest('[role=menuitem]')&&active?.root===root)close(true);
            });
          }
          document.addEventListener('pointerdown',event=>{
            if(active&&!active.root.contains(event.target))close(false);
          });
          document.addEventListener('focusin',event=>{
            if(active&&!active.root.contains(event.target))close(false);
          });
          document.addEventListener('keydown',event=>{
            if(active&&event.key==='Escape'){event.preventDefault();close(true);}
          });
          window.addEventListener('resize',()=>close(false));
        })();
        """;
}
