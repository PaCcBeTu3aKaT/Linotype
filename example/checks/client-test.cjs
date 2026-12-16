// Optional verification of generated JS using a small DOM test double, not a browser.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
const file = path.resolve(__dirname, '../build/site/client.js');
const targets = {counter:{textContent:'0'},message:{textContent:''},toggle:{textContent:'Состояние: выключено'}};
const click = {};
const buttons = ['increment','reset','toggle'].map(name=>({dataset:{linotypeClick:name}, addEventListener(type, fn){assert.equal(type,'click');click[name]=fn;}}));
const document={getElementById(id){assert.ok(targets[id]);return targets[id];},querySelectorAll(selector){assert.equal(selector,'[data-linotype-click]');return buttons;}};
vm.runInNewContext(fs.readFileSync(file,'utf8'),{document});
for(let i=0;i<5;i++) click.increment();
assert.equal(targets.counter.textContent,'5');assert.equal(targets.message.textContent,'Пять нажатий!');
click.increment();assert.equal(targets.counter.textContent,'6');assert.equal(targets.message.textContent,'Счётчик работает в браузере.');
click.reset();assert.equal(targets.counter.textContent,'0');assert.equal(targets.message.textContent,'Счётчик сброшен.');
click.toggle();assert.equal(targets.toggle.textContent,'Состояние: включено');
click.toggle();assert.equal(targets.toggle.textContent,'Состояние: выключено');
console.log('PASS: generated JavaScript, 5/6 clicks, reset, two boolean states (DOM test double).');
