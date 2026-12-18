'use strict';
const $=id=>document.getElementById(id), M=window.Beuty;
const MAX_ROWS=5000,MAX_BACKUP=250*1024*1024, MAX_IMAGE=12*1024*1024;
const KINDS=['portrait','full'], TYPES=['image/jpeg','image/png','image/webp'];
const panels=['rate','pair','profile','library'];
let tab='rate',db, photos=[], meta={events:[],pairs:[]}, current=null, undo=null, duo=null, pairCursor=0, busy=false, limit=24;
const urls=new WeakMap();
function say(msg){$('status').textContent=msg;}
function blobURL(x){if(!urls.has(x.blob))urls.set(x.blob,URL.createObjectURL(x.blob));return urls.get(x.blob);}
function dispose(x){if(x?.blob&&urls.has(x.blob)){URL.revokeObjectURL(urls.get(x.blob));urls.delete(x.blob);}}
function el(tag,txt){const x=document.createElement(tag);if(txt)x.textContent=txt;return x;}
function btn(txt,fn){const b=el('button',txt);b.type='button';b.onclick=fn;return b;}
function image(x,alt){const img=el('img');img.src=blobURL(x);img.alt=alt;return img;}
function request(req){return new Promise((resolve,reject)=>{req.onsuccess=()=>resolve(req.result);req.onerror=()=>reject(req.error);});}
function txWork(fn){return new Promise((resolve,reject)=>{
 const t=db.transaction(['photos','meta'],'readwrite');t.oncomplete=resolve;t.onabort=t.onerror=()=>reject(t.error||new Error('Kayıt tamamlanamadı'));
 try{fn(t.objectStore('photos'),t.objectStore('meta'));}catch(e){t.abort();reject(e);}
});}
const persist=(row,next)=>txWork((p,m)=>{if(row)p.put(row);if(next)m.put(next,'app');});
const refresh=()=>{if(tab==='rate')renderRate();if(tab==='profile')renderProfile();if(tab==='pair')renderPair();if(tab==='library')renderLibrary();};
function run(fn){if(!db||busy)return;busy=true;return Promise.resolve().then(fn).catch(e=>say(e.message||'İşlem tamamlanamadı.')).finally(()=>{busy=false;});}
function openTab(next){tab=next;for(const p of panels){$(p).hidden=p!==next;$('nav-'+p).setAttribute('aria-pressed',String(p===next));}refresh();}
panels.forEach(p=>$('nav-'+p).onclick=()=>openTab(p));$('go-library').onclick=()=>openTab('library');
function pick(){
 const r=M.recommend(photos,meta.events,Math.random,meta.pairs);if(!r)return null;
 return {...r,photo:photos.find(x=>x.id===r.id)};
}
function renderRate(){
 if(!current||!photos.some(x=>x.id===current.id&&!M.valid(x.rating)&&!x.skipped))current=pick();
 $('empty').hidden=!!current;$('card').hidden=!current;
 $('undo').disabled=!undo;
 if(!current){
  $('portrait').removeAttribute('src');
  $('empty').querySelector('h2').textContent=photos.length?'Sıradaki kare kalmadı':'İlk fotoğrafların';
  $('empty').querySelector('p').textContent=photos.length?'Yeni kare ekle veya Kütüphane’den atlananları yeniden aç.':'Kütüphaneden izinli yetişkin fotoğrafları ekle. Beuty hazır bir kişi listesi indirmez.';
  return;
 }
 $('portrait').src=blobURL(current.photo);
 $('mode').textContent={calibration:'KALİBRASYON',match:'SANA YAKIN',explore:'KEŞİF'}[current.mode];
}
for(let n=1;n<=10;n++)$('scores').append(btn(String(n),()=>answer(n)));
$('skip').onclick=()=>answer(null);
function answer(value){run(async()=>{
 if(!current)return;
 const row=current.photo, old=meta, nextRow={...row,rating:value,skipped:value===null};
 const {photo,...record}=current;
 const next={...old,events:[...old.events,{...record,rating:value,at:Date.now()}].slice(-MAX_ROWS*3)};
 await persist(nextRow,next);
 undo={row,meta:old};photos=photos.map(x=>x.id===row.id?nextRow:x);meta=next;current=null;
 say(value===null?'Kare atlandı.':value+'/10 cihazda kaydedildi.');renderRate();
});}
$('undo').onclick=()=>run(async()=>{
 if(!undo)return;const u=undo;
 await persist(u.row,u.meta);meta=u.meta;photos=photos.map(x=>x.id===u.row.id?u.row:x);
 undo=null;current=null;say('Son puanlama işlemi geri alındı.');refresh();
});
function renderProfile(){
 const s=M.measure(meta.events);
 $('metrics').replaceChildren(el('p',photos.filter(x=>M.valid(x.rating)).length+' puanlanan kare · '+meta.pairs.length+' ikili seçim'),
 el('p',s.n?'Gruplandırılmış yeni kişilerde: '+s.n+' ölçüm. Yakın önerilerde '+s.ten+'/'+s.match+' tam 10, '+s.nine+'/'+s.match+' en az 9. Keşifte '+s.discoveries+'/'+s.explore+' tam 10.':'Henüz ölçülebilir yeni kişi yok. İlk 12 kişi öğrenme aşamasıdır; yeni kişileri Kütüphane’de etiketle. Etiketsiz kartlar isabet hesabına girmez.'));
 const e=M.insights(photos,$('profile-kind').value);
 $('insights').replaceChildren(...(e.length?e.map(x=>el('li',x.tag+': '+(x.delta>=0?'+':'')+x.delta.toFixed(1)+' puan farkı · '+x.n+' etiketli / '+x.control+' karşı örnek')):[el('li','Yeterli örnek yok. Her etiket için iki tarafta da en az üç farklı kişi grubu gerekli.')]));
}
$('profile-kind').onchange=renderProfile;
function renderPair(){
 const safe=photos.filter(x=>x.blob&&M.valid(x.rating));
 const ordered=safe.slice(pairCursor%safe.length).concat(safe.slice(0,pairCursor%safe.length));
 duo=M.pair(ordered,$('same').checked);$('tie').hidden=!duo;
 $('duo').replaceChildren(...(duo?duo.map((x,i)=>{const c=el('div');c.append(image(x,i?'İkinci kare':'İlk kare'),btn(i?'İkinciyi seç':'İlki seç',()=>pairAnswer(x.id)));return c;}):[el('p','Henüz bu türde karşılaştırılabilir iki puanlı kare yok.')]));
}
$('same').onchange=()=>{pairCursor=0;renderPair();};$('tie').onclick=()=>pairAnswer(null);$('pair-next').onclick=()=>{pairCursor++;renderPair();};
function pairAnswer(winner){run(async()=>{
 if(!duo)return;const next={...meta,pairs:[...meta.pairs,{first:duo[0].id,second:duo[1].id,winner,at:Date.now()}].slice(-MAX_ROWS*3)};
 await persist(null,next);meta=next;undo=null;pairCursor++;say('Karşılaştırma cihazda kaydedildi.');renderPair();
});}
function textField(label,value,onChange){
 const l=el('label',label),input=el('input');input.value=value;input.maxLength=200;input.onchange=()=>onChange(input.value);l.append(input);return l;
}
function change(row,patch){run(async()=>{
 const x={...row,...patch};await persist(x);photos=photos.map(q=>q.id===x.id?x:q);undo=null;current=null;say('Kare bilgisi kaydedildi.');if(tab!=='library')refresh();
});}
function renderLibrary(){
 const q=M.clean($('search').value);const list=photos.filter(x=>!q||[x.person,...x.tags].some(t=>M.clean(t).includes(q)));
 $('more').hidden=list.length<=limit;
 $('gallery').replaceChildren(...list.slice(0,limit).map(x=>{
  const c=el('article');c.className='tile';
  const k=el('label','Fotoğraf türü');const s=el('select');
  for(const [v,txt] of [['portrait','Portre'],['full','Tam boy']]){const o=el('option',txt);o.value=v;s.append(o);}s.value=x.kind;s.onchange=()=>change(x,{kind:s.value});k.append(s);
  const thumb=image(x,'Kütüphane örneği');thumb.loading='lazy';
  c.append(thumb,textField('Kişi etiketi',x.person,v=>change(x,{person:M.clean(v)})),
   textField('Kare etiketleri',x.tags.join(', '),v=>change(x,{tags:tags(v)})),k,
   el('span',M.valid(x.rating)?x.rating+'/10':x.skipped?'Atlandı':'Puanlanmadı'),
   btn('Puanı kaldır',()=>removeScore(x)),btn('Kareyi sil',()=>removePhoto(x)));
  return c;
 }));
}
function tags(v){return [...new Set(String(v).split(',').map(M.clean).filter(Boolean))].slice(0,16);}
$('search').oninput=()=>{limit=24;renderLibrary();};
$('more').onclick=()=>{limit+=24;renderLibrary();};
function removeScore(x){run(async()=>{
 const y={...x,rating:null,skipped:false},next={...meta,events:meta.events.filter(e=>e.id!==x.id),pairs:meta.pairs.filter(p=>p.first!==x.id&&p.second!==x.id)};
 await persist(y,next);photos=photos.map(i=>i.id===x.id?y:i);meta=next;undo=null;current=null;refresh();
});}
function removePhoto(x){run(async()=>{
 const next={...meta,events:meta.events.filter(e=>e.id!==x.id),pairs:meta.pairs.filter(p=>p.first!==x.id&&p.second!==x.id)};
 await txWork((p,m)=>{p.delete(x.id);m.put(next,'app');});photos=photos.filter(i=>i.id!==x.id);dispose(x);meta=next;undo=null;current=null;refresh();
});}
$('retry-skipped').onclick=()=>run(async()=>{
 const changes=photos.filter(x=>x.skipped).map(x=>({...x,skipped:false}));const ids=new Set(changes.map(x=>x.id));
 const next={...meta,events:meta.events.filter(e=>!(ids.has(e.id)&&!M.valid(e.rating)))};
 await txWork((p,m)=>{changes.forEach(x=>p.put(x));m.put(next,'app');});photos=photos.map(x=>ids.has(x.id)?{...x,skipped:false}:x);meta=next;undo=null;current=null;refresh();say(changes.length+' kare yeniden açıldı.');
});
$('rights').onchange=()=>{$('files').disabled=!$('rights').checked;};
async function hash(blob){const raw=await blob.arrayBuffer();const d=await crypto.subtle.digest('SHA-256',raw);return Array.from(new Uint8Array(d),x=>x.toString(16).padStart(2,'0')).join('');}
async function imageValid(file){
 if(!TYPES.includes(file.type)||!file.size||file.size>MAX_IMAGE)return false;
 const b=new Uint8Array(await file.slice(0,16).arrayBuffer());
 if(file.type==='image/png')return [137,80,78,71,13,10,26,10].every((v,i)=>b[i]===v);
 if(file.type==='image/jpeg')return b[0]===255&&b[1]===216&&b[2]===255;
 return String.fromCharCode(...b.slice(0,4))==='RIFF'&&String.fromCharCode(...b.slice(8,12))==='WEBP';
}
$('files').onchange=()=>{const files=[...$('files').files];$('files').value='';run(async()=>{
 if(!$('rights').checked||!files.length)return;
 const rows=[],seen=new Set(photos.map(x=>x.id));
 for(const f of files){
  if(photos.length+rows.length>=MAX_ROWS)break;
  if(!await imageValid(f))continue;
  const id=await hash(f);if(seen.has(id))continue;seen.add(id);
  rows.push({id,blob:f,kind:$('import-kind').value,person:'',tags:[],rating:null,skipped:false});
 }
 await txWork(p=>rows.forEach(x=>p.put(x)));
 photos.push(...rows);undo=null;current=null;say(rows.length+' kare eklendi; '+(files.length-rows.length)+' dosya atlandı (kopya, format veya sınır).');refresh();
});};
function dataURL(blob){return new Promise((ok,no)=>{const r=new FileReader();r.onload=()=>ok(r.result);r.onerror=()=>no(r.error);r.readAsDataURL(blob);});}
$('export').onclick=()=>run(async()=>{
 if(photos.reduce((n,x)=>n+x.blob.size,0)*1.36>MAX_BACKUP)throw Error('Bu defter tek yedek için çok büyük.');
 const out=[];for(const {blob,...x} of photos)out.push({...x,data:await dataURL(blob)});
 const file=new Blob([JSON.stringify({schema:1,photos:out,meta})],{type:'application/json'});
 if(file.size>MAX_BACKUP)throw Error('Bu defter tek yedek için çok büyük.');
 const url=URL.createObjectURL(file),a=el('a');a.href=url;a.download='beuty-ozel-yedek.json';a.click();setTimeout(()=>URL.revokeObjectURL(url),10000);say('Özel yedek indiriliyor.');
});
async function fromURL(s){
 const v=/^data:(image\/(?:jpeg|png|webp));base64,([A-Za-z0-9+/=]+)$/.exec(String(s));
 if(!v||v[2].length>MAX_IMAGE*1.34+8)throw Error('Yedekte geçersiz görsel.');
 const bin=atob(v[2]),bytes=Uint8Array.from(bin,c=>c.charCodeAt(0));
 const b=new Blob([bytes],{type:v[1]});if(!await imageValid(b))throw Error('Yedek görsel biçimi uyuşmuyor.');return b;
}
$('restore').onchange=()=>{const f=$('restore').files[0];$('restore').value='';run(async()=>{
 if(!f||!confirm('Bu defter mevcut yerel defterin yerini alsın mı?'))return;
 if(f.size>MAX_BACKUP)throw Error('Yedek çok büyük.');
 const b=JSON.parse(await f.text());
 if(b.schema!==1||!Array.isArray(b.photos)||b.photos.length>MAX_ROWS||!Array.isArray(b.meta?.events)||!Array.isArray(b.meta?.pairs))throw Error('Beuty yedek biçimi geçersiz.');
 const rows=[],ids=new Set();
 for(const x of b.photos){
  if(!x||!KINDS.includes(x.kind))throw Error('Yedekte geçersiz kategori.');
  const blob=await fromURL(x.data),id=await hash(blob);
  if(id!==x.id||ids.has(id))throw Error('Yedekte kare kimliği uyuşmuyor.');
  ids.add(id);rows.push({id,blob,kind:x.kind,person:M.clean(x.person),tags:tags(Array.isArray(x.tags)?x.tags.join(','):''),rating:M.valid(x.rating)?x.rating:null,skipped:!!x.skipped&&!M.valid(x.rating)});
 }
 const next={events:b.meta.events.slice(-MAX_ROWS*3).filter(x=>x&&ids.has(x.id)&&['calibration','match','explore'].includes(x.mode)).map(x=>({id:x.id,person:M.clean(x.person),mode:x.mode,prediction:Number.isFinite(x.prediction)?x.prediction:5.5,support:Number.isSafeInteger(x.support)?x.support:0,rating:M.valid(x.rating)?x.rating:null,audit:x.audit===true,at:Number.isFinite(x.at)?x.at:0})),
 pairs:b.meta.pairs.slice(-MAX_ROWS*3).filter(x=>x&&ids.has(x.first)&&ids.has(x.second)&&(x.winner===null||x.winner===x.first||x.winner===x.second)).map(x=>({first:x.first,second:x.second,winner:x.winner,at:Number.isFinite(x.at)?x.at:0}))};
 await txWork((p,m)=>{p.clear();rows.forEach(x=>p.put(x));m.put(next,'app');});
 photos.forEach(dispose);photos=rows;meta=next;undo=null;current=null;refresh();say('Yedek geri yüklendi.');
});};
$('reset').onclick=()=>run(async()=>{
 if(!confirm('Bu tarayıcıdaki Beuty fotoğrafları ve puanları silinsin mi? Kaynak dosyalar kalır.'))return;
 await txWork((p,m)=>{p.clear();m.clear();});photos.forEach(dispose);photos=[];meta={events:[],pairs:[]};undo=null;current=null;refresh();say('Yerel defter sıfırlandı.');
});
(async()=>{try{
 const req=indexedDB.open('beuty-private-v1',1);req.onupgradeneeded=()=>{req.result.createObjectStore('photos',{keyPath:'id'});req.result.createObjectStore('meta');};
 const opened=await request(req);const t=opened.transaction(['photos','meta']);
 const [rows,state]=await Promise.all([request(t.objectStore('photos').getAll()),request(t.objectStore('meta').get('app'))]);
 photos=rows;meta=state||meta;db=opened;refresh();
}catch(e){say('Yerel kayıt alanı açılamadı. Normal bir tarayıcı sekmesiyle tekrar dene.');}})();
