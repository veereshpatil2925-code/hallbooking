const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;
const ns='http://www.w3.org/2000/svg';
const make=(t,a)=>{const e=document.createElementNS(ns,t);for(const k in a)e.setAttribute(k,a[k]);return e};

/* ---- Toran: drops in, then sways ---- */
(function(){
  const svg=document.getElementById('toran');
  const bead=(g,x,y,r,i)=>{g.appendChild(make('circle',{cx:x,cy:y,r:r,fill:i%2?'#F29F05':'#E06A00'}));
    g.appendChild(make('circle',{cx:x,cy:y,r:r*.38,fill:'#FFD36B'}))};
  const gap=150; let n=0;
  for(let x0=0;x0<1200;x0+=gap){
    const sw=make('g',{class:'swag'}); sw.style.animationDelay=(n++*0.06)+'s';
    for(let i=0;i<=14;i++){const t=i/14;bead(sw,x0+gap*t,6+4*34*t*(1-t),6.5,i)}
    svg.appendChild(sw);
  }
  n=0;
  for(let x=0;x<=1200;x+=gap){
    const g=make('g',{class:'strand'}); g.style.transformOrigin=x+'px 6px';
    g.style.animationDelay=(n*0.06)+'s, '+(1+n*0.25)+'s'; n++;
    for(let i=0;i<6;i++)bead(g,x,14+i*12,5.5,i+1);
    g.appendChild(make('path',{d:`M${x} 84 q-9 14 0 28 q9 -14 0 -28z`,fill:'#2E7D5B'}));
    svg.appendChild(g);
  }
  for(let x=gap/2;x<1200;x+=gap){
    const g=make('g',{class:'strand'}); g.style.transformOrigin=x+'px 40px';
    g.style.animationDelay='.2s, '+(1.3+x/1000)+'s';
    g.appendChild(make('path',{d:`M${x} 44 q-7 11 0 22 q7 -11 0 -22z`,fill:'#3C9A70'}));
    svg.appendChild(g);
  }
})();

/* ---- Mandala behind the date box ---- */
(function(){
  const m=document.getElementById('mandala');
  const ring=(n,r,len,w,col)=>{for(let i=0;i<n;i++){const g=make('g',{transform:`rotate(${i*360/n})`});
    g.appendChild(make('path',{d:`M0 ${-r} q${w} ${-len/2} 0 ${-len} q${-w} ${len/2} 0 ${len}z`,fill:'none',stroke:col,'stroke-width':.8}));m.appendChild(g)}};
  ring(12,20,22,7,'#C2185B'); ring(16,46,24,6,'#E06A00'); ring(24,72,20,4,'#2E7D5B');
  [18,44,70,94].forEach((r,i)=>m.appendChild(make('circle',{r:r,fill:'none',stroke:['#C2185B','#E06A00','#2E7D5B','#C2185B'][i],'stroke-width':.6,'stroke-dasharray':i%2?'2 3':'none'})));
})();

/* ---- Rotating event word ---- */
(function(){
  if(calm) return;
  const words=[...document.querySelectorAll('#swap b')]; let i=0;
  setInterval(()=>{
    const cur=words[i], next=words[(i+1)%words.length];
    cur.classList.add('out');
    requestAnimationFrame(()=>requestAnimationFrame(()=>next.classList.remove('in-wait')));
    setTimeout(()=>{cur.style.transition='none';cur.classList.remove('out');cur.classList.add('in-wait');
      void cur.offsetWidth;cur.style.transition=''},650);
    i=(i+1)%words.length;
  },2400);
})();

/* ---- Count-up numbers ---- */
function runCounts(){document.querySelectorAll('[data-count]').forEach(el=>{
  const end=+el.dataset.count, money='money' in el.dataset, t0=performance.now()+600;
  const fmt=v=>money?Math.round(v).toLocaleString('en-IN'):Math.round(v);
  if(calm){el.textContent=fmt(end);return}
  (function tick(t){const p=Math.min(1,Math.max(0,(t-t0)/1400));el.textContent=fmt(end*(1-Math.pow(1-p,3)));if(p<1)requestAnimationFrame(tick)})(t0);
});}

/* ---- Falling marigold petals (a few at a time, pauses when tab hidden) ---- */
(function(){
  if(calm) return;
  const box=document.getElementById('petals'), cols=['#F29F05','#E06A00','#F6B93B','#C2185B'];
  let live=0;
  function drop(){
    if(document.hidden||live>8||scrollY>700) return;
    const p=document.createElement('i'); p.className='petal'; live++;
    const dur=4.5+Math.random()*2.5, s=.6+Math.random()*.7;
    p.style.left=Math.random()*100+'vw';
    p.style.width=14*s+'px'; p.style.height=10*s+'px';
    p.style.background=cols[Math.floor(Math.random()*cols.length)];
    p.style.setProperty('--dx',(Math.random()*160-80)+'px');
    p.style.setProperty('--rot',(Math.random()*720-360)+'deg');
    p.style.animationDuration=dur+'s';
    box.appendChild(p);
    setTimeout(()=>{p.remove();live--},dur*1000);
  }
  setTimeout(()=>{for(let k=0;k<8;k++)setTimeout(drop,k*180)},900);
  const pid=setInterval(drop,1200); setTimeout(()=>clearInterval(pid),5000);
})();

/* ---- Halls come from the database: draw a rangoli pattern for halls without a photo ---- */
const kolam=(bg,fg)=>{let d='',k=0;for(let y=0;y<4;y++)for(let x=0;x<5;x++)d+=`<circle class="dot" style="transition-delay:${(k++)*40}ms" cx="${14+x*28}" cy="${14+y*26}" r="2.4" fill="${fg}"/>`;
 return `<svg class="kolam" viewBox="0 0 140 105" preserveAspectRatio="xMidYMid slice"><rect width="140" height="105" fill="${bg}"/>${d}
 <g fill="none" stroke="${fg}" stroke-width="1.6" opacity=".8"><path class="draw" d="M28 14 Q42 27 56 14 T84 14 T112 14"/><path class="draw" d="M28 92 Q42 79 56 92 T84 92 T112 92"/><circle class="draw" cx="70" cy="53" r="20"/>
 <g class="petalring"><path class="draw" d="M70 33 Q90 53 70 73 Q50 53 70 33z"/><path class="draw" d="M50 53 Q70 33 90 53 Q70 73 50 53z"/></g></g></svg>`};
const tones=[['#F6D9E4','#C2185B'],['#DCEFE5','#2E7D5B'],['#FDEBCF','#E06A00'],['#E4E0F7','#5B4BB7']];
const hallRows=[...document.querySelectorAll('.hall')];
hallRows.forEach((li,i)=>{
  li.style.transitionDelay=(i%6)*90+'ms';
  const th=li.querySelector('.thumb');
  if(!th.querySelector('img')) th.innerHTML=kolam(...tones[i%tones.length]);
});

/* ---- Facts in the hero, worked out from the halls ---- */
(function(){
  const caps=hallRows.map(h=>+h.dataset.cap), prices=hallRows.map(h=>+h.dataset.price);
  const facts=document.getElementById('facts');
  if(!hallRows.length){facts.remove();return}
  document.getElementById('factCount').dataset.count=hallRows.length;
  document.getElementById('factPrice').dataset.count=Math.min(...prices);
  const r=document.getElementById('factRange');
  r.textContent=r.dataset.text.replace('{min}',Math.min(...caps)).replace('{max}',Math.max(...caps));
})();

/* ---- Scroll reveal ---- */
const io=new IntersectionObserver(es=>es.forEach(e=>{if(e.isIntersecting){
  const el=e.target; el.classList.add('show'); io.unobserve(el);
  setTimeout(()=>el.style.transitionDelay='0ms',1200);   // hover stays quick after the reveal
}}),{threshold:.2});
document.querySelectorAll('.reveal').forEach(el=>io.observe(el));
document.querySelectorAll('.steps li').forEach((li,i)=>li.style.transitionDelay=i*150+'ms');


/* ================= PREMIUM MOTION ================= */
const finePointer = matchMedia('(hover:hover) and (pointer:fine)').matches;

/* Opening: a wedding invitation. The envelope floats in, the golden seal pops and breaks,
   the flap opens, the card rises and then zooms toward you into the page.
   Plays every time the home page opens and removes itself after about 2.8 seconds. */
(function(){
  const intro=document.getElementById('intro');
  const start=()=>{document.body.classList.remove('loading');runCounts()};
  if(calm){intro.remove();start();return}
  const env=intro.querySelector('.i3-env');
  // marigold on the card
  const g=intro.querySelector('.i3-petals');
  for(let r=0;r<2;r++) for(let i=0;i<12;i++){
    const w=document.createElementNS(ns,'g'); w.setAttribute('transform',`rotate(${i*30+r*15})`);
    const e=document.createElementNS(ns,'ellipse');
    e.setAttribute('cx',0);e.setAttribute('cy',-(16+r*12));e.setAttribute('rx',6-r);e.setAttribute('ry',11-r*2);
    e.setAttribute('fill',r?'#F6B93B':'#E06A00'); e.style.animationDelay=(.1+(r*12+i)*.015)+'s';
    w.appendChild(e); g.appendChild(w);
  }
  // flower pressed into the seal
  const sf=intro.querySelector('.i3-seal-flower');
  for(let i=0;i<8;i++){const p=document.createElementNS(ns,'path');p.setAttribute('transform',`rotate(${i*45})`);p.setAttribute('d','M0 -9 Q9 -22 0 -34 Q-9 -22 0 -9z');sf.appendChild(p);}
  // card name rises word by word
  const nm=document.getElementById('introName');
  nm.innerHTML=nm.textContent.trim().split(/\s+/).map((w,i)=>`<span class="w"><span style="animation-delay:${.15+i*.08}s">${w.replace(/&/g,'&amp;').replace(/</g,'&lt;')}</span></span>`).join(' ');
  // gold dust rising behind
  const dust=document.getElementById('i3Dust');
  for(let k=0;k<26;k++){const d=document.createElement('i');d.style.left=Math.random()*100+'%';d.style.setProperty('--dx',(Math.random()*120-60)+'px');
    d.style.animationDuration=(2.2+Math.random()*1.6)+'s';d.style.animationDelay=(Math.random()*1.2)+'s';d.style.scale=.6+Math.random()*1.4;dust.appendChild(d);}
  // paisley pattern pressed into the envelope
  const pz=document.getElementById('i3Paisley');
  for(let y=0;y<4;y++) for(let x=0;x<8;x++){
    const p=document.createElementNS(ns,'path'), cx=36+x*64+(y%2?32:0), cy=180+y*40;
    if(cy>320||cx>500) continue;
    p.setAttribute('d',`M${cx} ${cy} q10 -14 0 -22 q-12 4 -8 14 q3 6 8 8z`);pz.appendChild(p);
  }
  // burst of petals and sparkles for when the card comes out
  const bu=document.getElementById('i3Burst'), cs=['#F29F05','#E06A00','#F6B93B','#C2185B'];
  for(let k=0;k<30;k++){const q=document.createElement('i');q.className=k%3?'p':'s';if(k%3)q.style.background=cs[k%4];
    const ang=-Math.PI/2+(Math.random()-.5)*Math.PI*1.4, dd=120+Math.random()*260;
    q.style.setProperty('--x',Math.cos(ang)*dd+'px');q.style.setProperty('--y',Math.sin(ang)*dd+'px');q.style.setProperty('--r',(Math.random()*540-270)+'deg');
    q.style.animationDelay=(Math.random()*.15)+'s';bu.appendChild(q);}
  setTimeout(()=>intro.classList.add('lit'),1050);
  setTimeout(()=>env.classList.add('open'),1050);     // seal cracks, flap opens
  setTimeout(()=>env.classList.add('rise'),1450);     // card slides up
  setTimeout(()=>{intro.classList.add('out');setTimeout(start,350)},2500);  // zoom into the page
  setTimeout(()=>intro.remove(),3550);
})();

/* Letter-by-letter headings */
document.querySelectorAll('.split').forEach(h=>{
  let i=0;
  h.innerHTML=h.textContent.split(' ').map(w=>'<span class="w">'+[...w].map(c=>`<span class="ch" style="transition-delay:${(i++)*35}ms">${c}</span>`).join('')+'</span>').join(' ');
  io.observe(h);
});

/* One smooth loop for scroll + mouse effects */
(function(){
  if(calm) return;
  const bar=document.getElementById('progress'), toran=document.querySelector('.toran svg'),
        mandala=document.getElementById('mandala'), glow=document.querySelector('.glow'),
        dot=document.getElementById('cur'), ring=document.getElementById('curRing');
  let mx=innerWidth/2,my=innerHeight/2,rx=mx,ry=my;
  let awake=0;
  const wake=()=>{ if(!awake){ awake=1; requestAnimationFrame(loop);} awake=1; idle=0; };
  let idle=0;
  addEventListener('pointermove',e=>{mx=e.clientX;my=e.clientY;document.body.classList.add('moved');wake()},{passive:true});
  addEventListener('scroll',wake,{passive:true});
  function loop(){
    const y=scrollY, max=document.documentElement.scrollHeight-innerHeight;
    bar.style.transform=`scaleX(${max>0?y/max:0})`;
    if(y<1000){
      toran.style.transform=`translateY(${y*.25}px)`;
      mandala.style.translate=`0 ${y*-.12}px`;
      glow.style.transform=`translate(${(mx/innerWidth-.5)*-40}px,${y*.3+(my/innerHeight-.5)*-30}px)`;
    }
    if(finePointer){
      rx+=(mx-rx)*.18; ry+=(my-ry)*.18;
      dot.style.transform=`translate(${mx}px,${my}px)`;
      ring.style.transform=`translate(${rx}px,${ry}px)`;
    }
    // sleep when nothing is moving
    if(Math.abs(mx-rx)+Math.abs(my-ry)<.5 && ++idle>20){awake=0;return}
    requestAnimationFrame(loop);
  }
  wake();
  if(finePointer){
    document.addEventListener('pointerover',e=>{
      const t=e.target;
      ring.classList.toggle('big',!!t.closest('a,button,select,.hall'));
      ring.classList.toggle('text',!!t.closest('input'));
    });
    document.addEventListener('pointerdown',()=>ring.animate([{scale:1},{scale:.7},{scale:1}],{duration:400,easing:'ease-out'}));
  }
})();

/* Magnetic buttons and links */
if(!calm && finePointer){
  document.querySelectorAll('.btn, .nav a, .brand').forEach(el=>{
    el.classList.add('mag');
    el.addEventListener('pointermove',e=>{
      const r=el.getBoundingClientRect(), x=e.clientX-r.left-r.width/2, y=e.clientY-r.top-r.height/2;
      el.style.transform=`translate(${x*.25}px,${y*.35}px)`;
    });
    el.addEventListener('pointerleave',()=>el.style.transform='');
  });
}

/* 3D tilt with light reflection on the date box */
if(!calm && finePointer){
  const t=document.getElementById('tilt'), card=document.getElementById('checker');
  t.addEventListener('pointermove',e=>{
    const r=t.getBoundingClientRect(), px=(e.clientX-r.left)/r.width, py=(e.clientY-r.top)/r.height;
    t.style.transition='transform .15s linear';
    t.style.transform=`perspective(900px) rotateX(${(.5-py)*8}deg) rotateY(${(px-.5)*10}deg)`;
    card.style.setProperty('--gx',px*100+'%'); card.style.setProperty('--gy',py*100+'%');
  });
  t.addEventListener('pointerleave',()=>{t.style.transition='';t.style.transform=''});
}

/* Ripple where you click a button */
document.addEventListener('click',e=>{
  const b=e.target.closest('.btn'); if(!b||calm) return;
  const r=b.getBoundingClientRect(), d=Math.max(r.width,r.height)*2, s=document.createElement('span');
  s.className='ripple'; s.style.cssText=`width:${d}px;height:${d}px;left:${e.clientX-r.left-d/2}px;top:${e.clientY-r.top-d/2}px`;
  b.appendChild(s); setTimeout(()=>s.remove(),700);
});


/* ================= PREMIUM TOUCH 2 ================= */
/* Smooth inertia scrolling (computer only) */
let lenis=null;
if(false){
  lenis=new Lenis({lerp:.09,smoothWheel:true});
  (function raf(t){lenis.raf(t);requestAnimationFrame(raf)})(performance.now());
}
const goTo=(target)=>lenis?lenis.scrollTo(target,{offset:-90,duration:1.4}):document.querySelector(target).scrollIntoView({behavior:calm?'auto':'smooth'});
document.querySelectorAll('a[href^="#"]').forEach(a=>{
  const id=a.getAttribute('href'); if(id.length<2) return;
  a.addEventListener('click',e=>{e.preventDefault();goTo(id); if(id==='#checker') setTimeout(()=>document.getElementById('date').focus({preventScroll:true}),1200)});
});

/* Glass menu bar: floats after the top, hides when going down */
(function(){
  const bar=document.getElementById('topbar'); let last=0;
  addEventListener('scroll',()=>{
    const y=scrollY;
    bar.classList.toggle('stuck',y>140);
    bar.classList.toggle('hide',y>400 && y>last+4);
    if(y<last-4) bar.classList.remove('hide');
    last=y;
  },{passive:true});
})();

/* Floating hall preview that follows the mouse */
(function(){
  if(calm||!finePointer) return;
  const peek=document.getElementById('peek'); let x=0,y=0,px=0,py=0,on=false;
  document.querySelectorAll('.hall').forEach(h=>{
    h.addEventListener('pointerenter',()=>{
      peek.innerHTML=h.querySelector('.thumb').innerHTML+`<span class="peek-label"></span>`;
      peek.lastElementChild.textContent=h.querySelector('h3').textContent;
      peek.classList.add('on'); on=true;
    });
    h.addEventListener('pointerleave',()=>{peek.classList.remove('on'); on=false});
  });
  let run=false;
  function loop(){
    const vx=x-px; px+=vx*.14; py+=(y-py)*.14;
    peek.style.transform=`translate(${px+180}px,${py}px) rotate(${Math.max(-12,Math.min(12,vx*.15))}deg)`;
    if(on||Math.abs(vx)>.5) requestAnimationFrame(loop); else run=false;
  }
  addEventListener('pointermove',e=>{x=e.clientX;y=e.clientY;if(on&&!run){run=true;requestAnimationFrame(loop)}},{passive:true});
})();

/* Rising sparks in the closing section */
(function(){
  if(calm) return;
  const f=document.getElementById('finale');
  for(let i=0;i<18;i++){
    const s=document.createElement('i'); s.className='spark';
    s.style.left=(10+Math.random()*80)+'%';
    s.style.setProperty('--sx',(Math.random()*120-60)+'px');
    s.style.animationDuration=(5+Math.random()*6)+'s';
    s.style.animationDelay=(-Math.random()*10)+'s';
    s.style.scale=.5+Math.random();
    f.appendChild(s);
  }
})();

/* Smooth curtain when going to another page */
(function(){
  const veil=document.getElementById('veil');
  addEventListener('pageshow',()=>veil.classList.remove('cover'));
  document.addEventListener('click',e=>{
    const a=e.target.closest('a'); if(!a||calm) return;
    const href=a.getAttribute('href');
    if(!href||href.startsWith('#')||a.target==='_blank'||e.ctrlKey||e.metaKey||e.shiftKey) return;
    e.preventDefault(); veil.classList.add('cover');
    setTimeout(()=>location.href=a.href,220);
  });
})();

/* ---- Checker ---- */
const dateIn=document.getElementById('date');
const guestsIn=document.getElementById('guests');
const form=document.getElementById('checker');
const lang=document.documentElement.lang||'en';
const iso=d=>d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0');
dateIn.min=iso(new Date());

/* title letters */
(function(){
  const h=form.querySelector('.ck-title'); if(!h||calm) return;
  const t=h.textContent.trim(); let i=0;
  h.innerHTML=t.split(' ').map(w=>'<span style="display:inline-block;white-space:nowrap">'+[...w].map(c=>`<span class="ch" style="animation-delay:${.6+(i++)*.035}s">${c}</span>`).join('')+'</span>').join(' ');
})();

/* turning marigold in the corner */
(function(){
  const g=form.querySelector('.ck-petals'); if(!g) return;
  for(let r=0;r<2;r++) for(let i=0;i<14;i++){
    const e=document.createElementNS(ns,'ellipse');
    e.setAttribute('cx',0);e.setAttribute('cy',-(18+r*12));e.setAttribute('rx',6-r);e.setAttribute('ry',11-r*2);
    e.setAttribute('fill',r?'#F6B93B':'#E06A00');e.setAttribute('transform',`rotate(${i*360/14+r*13})`);g.appendChild(e);
  }
})();

/* quick date chips: the next three Saturdays and Sundays */
(function(){
  const box=document.getElementById('dateChips'); const d=new Date(); let made=0, k=0;
  d.setDate(d.getDate()+1);
  while(made<3 && k<30){
    if(d.getDay()===6||d.getDay()===0){
      const b=document.createElement('button'); b.type='button'; b.className='chip'; b.dataset.date=iso(d);
      b.style.animationDelay=(1.2+made*.12)+'s';
      b.textContent=d.toLocaleDateString(lang,{weekday:'short',day:'numeric',month:'short'});
      b.addEventListener('click',()=>{dateIn.value=b.dataset.date;dateIn.dispatchEvent(new Event('change',{bubbles:true}))});
      box.appendChild(b); made++;
    }
    d.setDate(d.getDate()+1); k++;
  }
})();
const markDate=()=>{
  dateIn.closest('.inbox').classList.toggle('has',!!dateIn.value);
  document.querySelectorAll('#dateChips .chip').forEach(c=>c.classList.toggle('on',c.dataset.date===dateIn.value));
};
dateIn.addEventListener('change',markDate); dateIn.addEventListener('input',markDate);

/* guests: + and - buttons and live "halls that fit" */
const live=document.getElementById('liveFit');
function updateLive(){
  const g=parseInt(guestsIn.value)||0;
  guestsIn.closest('.inbox').classList.toggle('has',g>0);
  if(!g||!hallRows.length){live.innerHTML='';live.classList.remove('bad');return}
  const fit=hallRows.filter(h=>g<=+h.dataset.cap).length;
  const dots='<span class="dots">'+hallRows.map((h,i)=>`<i class="${i<fit?'on':''}"></i>`).join('')+'</span>';
  live.classList.toggle('bad',fit===0);
  live.innerHTML=dots+'<span>'+(fit===0?live.dataset.none:live.dataset.text.replace('{n}','<b class="n">'+fit+'</b>').replace('{t}',hallRows.length))+'</span>';
}
guestsIn.addEventListener('input',updateLive);
form.querySelectorAll('.step').forEach(b=>b.addEventListener('click',()=>{
  const v=Math.max(0,(parseInt(guestsIn.value)||0)+(+b.dataset.step));
  guestsIn.value=v||''; guestsIn.classList.remove('bump'); void guestsIn.offsetWidth; guestsIn.classList.add('bump');
  updateLive();
}));

/* submit: shake if the date is missing, dots while "searching", then show halls */
form.addEventListener('invalid',()=>{form.classList.remove('shake');void form.offsetWidth;form.classList.add('shake')},true);
form.addEventListener('submit',e=>{
  e.preventDefault();
  if(!hallRows.length) return;
  const btn=form.querySelector('.ck-go'); btn.classList.add('busy');
  setTimeout(()=>{
    btn.classList.remove('busy'); form.classList.remove('done'); void form.offsetWidth; form.classList.add('done');
    const g=parseInt(guestsIn.value)||0;
    let fits=0;
    hallRows.forEach((li,i)=>{
      const ok=!g||g<=+li.dataset.cap; if(ok)fits++;
      li.classList.remove('fits');
      li.classList.toggle('too-small',!ok);
      li.querySelector('.fit').textContent=ok?'':form.dataset.toosmall.replace('{g}',g);
      li.querySelectorAll('a[data-href]').forEach(a=>a.href=a.dataset.href+'?date='+dateIn.value);
      if(ok) setTimeout(()=>li.classList.add('fits'),500+i*120);
    });
    const when=new Date(dateIn.value+'T00:00').toLocaleDateString(lang,{day:'numeric',month:'long'});
    const s=document.getElementById('status');
    s.textContent=(g?form.dataset.status:form.dataset.statusnog).replace('{t}',hallRows.length).replace('{n}',fits).replace('{g}',g).replace('{d}',when);
    s.classList.remove('pop'); void s.offsetWidth; s.classList.add('pop');
    goTo('#halls');
  },calm?0:700);
});

/* ---- Language: change and stay on this page (no extra Back step) ---- */
function switchLang(code){const u=new URL(location.href);u.searchParams.set('lang',code);location.replace(u.toString())}

/* things lower down only move while you can see them */
(function(){
  const io=new IntersectionObserver(es=>es.forEach(e=>e.target.classList.toggle('inview',e.isIntersecting)));
  document.querySelectorAll('.finale,.band').forEach(el=>io.observe(el));
})();

/* PHONE SPEED: on touch phones, stop decorations that loop forever once the page has settled */
(function(){
  if(!matchMedia('(max-width: 760px), (pointer: coarse)').matches) return;
  const still=()=>document.getAnimations().forEach(a=>{try{if(a.effect&&a.effect.getTiming().iterations===Infinity)a.pause()}catch(e){}});
  setTimeout(still,4500); setTimeout(still,9000);
})();
