/* Beuty local preference model. Training uses only human ratings and optional tags. */
(function(g){
'use strict';
const avg=(xx)=>xx.length?xx.reduce((a,b)=>a+b,0)/xx.length:0;
const clean=(s)=>String(s??'').trim().toLocaleLowerCase('tr').slice(0,64);
const group=x=>clean(x.person)||'@'+x.id;
const tokens=x=>new Set((x.tags||[]).map(clean).filter(Boolean));
const clamp=(v,l,h)=>Math.max(l,Math.min(h,v));
const valid=n=>Number.isInteger(n)&&n>=1&&n<=10;
const fit=(photos,item,omit='')=>{
 const data=photos.filter(x=>x.kind===item.kind&&valid(x.rating)&&group(x)!==omit);
 const by=new Map();
 for(const x of data){const k=group(x);if(!by.has(k))by.set(k,[]);by.get(k).push(x);}
 const baseline=by.size?avg([...by.values()].map(r=>avg(r.map(x=>x.rating)))):5.5;
 const target=tokens(item);
 const near=[];
 for(const rows of by.values()){
  let best=0,score=0;
  for(const x of rows){
   const a=tokens(x),i=[...a].filter(t=>target.has(t)).length;
   const sim=i?(i/(a.size+target.size-i)):0;
   if(sim>best){best=sim;score=x.rating;}
  }
  if(best)near.push([best,score]);
 }
 near.sort((a,b)=>b[0]-a[0]);
 const lead=near.slice(0,12),sum=lead.reduce((s,a)=>s+a[0],0);
 return {value:clamp((2*baseline+lead.reduce((s,[w,v])=>s+w*v,0))/(2+sum),1,10),support:lead.length};
};
function recommend(photos,history=[],random=Math.random,pairs=[]){
 const recent=history.slice(-9), blocked=new Set(recent.map(x=>x.person));
 const pool=photos.filter(x=>x.blob&&!valid(x.rating)&&!x.skipped);
 const historyGroups=new Set(history.map(x=>x.person));
 const unseen=pool.filter(x=>!historyGroups.has(group(x)));
 let choices=unseen.length?unseen:pool.filter(x=>!blocked.has(group(x)));
 if(!choices.length)choices=pool;
 if(!choices.length)return null;
 const ready=new Set(photos.filter(x=>valid(x.rating)).map(group)).size>=12;
 const mode=!ready?'calibration':history.filter(x=>x.mode!=='calibration').length%10===9?'explore':'match';
 const photosById=new Map(photos.map(x=>[x.id,x]));
 const recentPairs=pairs.slice(-32).filter(q=>q.winner!==null);
 const secondary=item=>{
  const a=tokens(item);let t=0,n=0;
  for(const q of recentPairs){
   const w=photosById.get(q.winner),l=photosById.get(q.winner===q.first?q.second:q.first);
   if(!w||!l||w.kind!==item.kind||group(w)===group(item)||group(l)===group(item))continue;
   const sim=x=>{const b=tokens(x),common=[...b].filter(k=>a.has(k)).length;return common?common/(b.size+a.size-common):0;};
   const vote=sim(w)-sim(l);if(vote){t+=vote;n++;}
  }
  return n?0.16*t/n:0;
 };
 const scored=choices.map(item=>{const p=fit(photos,item,group(item));return {item,p,key:mode==='match'?p.value+secondary(item)+random()*.001:mode==='explore'?p.value*.25+2/(1+p.support)+random()*.2:random()};});
 const winner=scored.sort((a,b)=>b.key-a.key)[0];
 return {id:winner.item.id,person:group(winner.item),mode,prediction:winner.p.value,support:winner.p.support,
   audit:ready&&winner.p.support>0&&Boolean(clean(winner.item.person))&&!photos.some(x=>group(x)===group(winner.item)&&valid(x.rating))&&!historyGroups.has(group(winner.item))};
}
function insights(photos,kind){
 const tags=new Map(), all=photos.filter(x=>valid(x.rating)&&x.kind===kind);
 for(const t of new Set(all.flatMap(x=>[...tokens(x)]))){
  const yes=new Map(), no=new Map();
  for(const x of all){const m=tokens(x).has(t)?yes:no,k=group(x);if(!m.has(k))m.set(k,[]);m.get(k).push(x.rating);}
  for(const k of yes.keys())no.delete(k); // avoid putting the same face in both groups
  if(yes.size<3||no.size<3)continue;
  const d=avg([...yes.values()].map(avg))-avg([...no.values()].map(avg));
  tags.set(t,{tag:t,delta:d,n:yes.size,control:no.size});
 }
 return [...tags.values()].sort((a,b)=>Math.abs(b.delta)-Math.abs(a.delta)).slice(0,5);
}
function measure(h){
 const rs=h.filter(x=>x.audit&&valid(x.rating)), match=rs.filter(x=>x.mode==='match'), explore=rs.filter(x=>x.mode==='explore');
 return {n:rs.length,match:match.length,ten:match.filter(x=>x.rating===10).length,nine:match.filter(x=>x.rating>=9).length,
  explore:explore.length,discoveries:explore.filter(x=>x.rating===10).length};
}
function pair(photos, preferSame=false){
 const seen=photos.filter(x=>valid(x.rating)&&x.blob);
 for(const a of [...seen].reverse()){
  const b=seen.find(x=>x.id!==a.id&&x.kind===a.kind&&(preferSame?Boolean(clean(a.person))&&group(x)===group(a):group(x)!==group(a)&&Math.abs(x.rating-a.rating)<=1));
  if(b)return [a,b];
 }
 return null;
}
const api={fit,recommend,insights,measure,pair,group,valid,clean};
if(typeof module==='object'&&module.exports)module.exports=api;else g.Beuty=api;
})(globalThis);
