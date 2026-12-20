'use strict';
const $=s=>document.querySelector(s), root=$('main'), nav=$('nav'), layer=$('section'), modal=$('aside'), msg=$('output');
const paths={
 home:'M3 10 12 3l9 7v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1Z M9 16h6',
 wallet:'M20 8V6H5a2 2 0 0 1 0-4h13v4M3 4v15a2 2 0 0 0 2 2h15V8H5 M21 12h-5a2 2 0 0 0 0 4h5Z',
 clock:'M3 11a9 9 0 1 1 2 7M3 5v6h5M12 7v5l4 2',
 chart:'M4 20v-6M12 20V4M20 20V9',plus:'M5 12h14M12 5v14',minus:'M5 12h14',x:'M6 6l12 12M6 18 18 6',
 arrow:'M9 6l6 6-6 6',down:'M5 9l7 7 7-7',swap:'M3 8h17l-4-4M21 16H4l4 4',
 coffee:'M3 9h14v5a6 6 0 0 1-6 6H9a6 6 0 0 1-6-6ZM17 10h2a3 3 0 0 1 0 6h-2M7 3v2M12 3v2',
 car:'M4 11l2-6h12l2 6M3 11h18v7H3ZM5 18v2m14-2v2M7 14h1m8 0h1',
 bag:'M4 7h16l1 14H3ZM9 10V6a3 3 0 0 1 6 0v4',
 food:'M4 3v5q0 3 3 3t3-3V3M7 3v18M19 21V3q-5 2-5 10h5',more:'M4 12h1M11.5 12h1M19 12h1',
 tile:'M8 3H3v5h5ZM21 3h-5v5h5ZM8 16H3v5h5ZM21 16h-5v5h5Z',
 back:'M15 5l-7 7 7 7',ok:'M4 12l5 5L20 6',erase:'M9 5h12v14H9l-7-7ZM12 9l6 6m0-6-6 6',
 target:'M21 12a9 9 0 1 1-9-9M16 12a4 4 0 1 1-4-4M12 12l8-8M16 4h4v4',
 card:'M3 5h18v14H3ZM3 10h18M7 15h2',phone:'M6 2h12v20H6ZM11 18h2',
 up:'M5 12l7-7 7 7M12 5v15',income:'M5 12l7 7 7-7M12 4v15'
};
function ic(k){return '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.85" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="'+paths[k]+'"/></svg>'}
const logo='<svg class="logo" viewBox="0 0 40 40" fill="none"><rect x="1" y="1" width="38" height="38" rx="13" fill="#76f3c4"/><path d="M29 11H17c-5 0-7 4-7 7h11L11 29h12c5 0 7-4 7-7H19Z" fill="#0e3029"/></svg>';
const art='<svg class="art" viewBox="0 0 230 170" fill="none" preserveAspectRatio="none">'+Array.from({length:25},(_,i)=>'<path d="M30 '+(122+i*2)+' C 100 '+(133+i)+' '+(111+i*1.7)+' '+(12+i)+' 170 '+(35+2*i)+' S220 '+(34-i*4)+' 264 0" stroke="#87ffcf" stroke-opacity="'+(.16+i*.016)+'" stroke-width=".85"/>').join('')+'</svg>';
const fmt=n=>(n/100).toLocaleString('ru-RU',{maximumFractionDigits:2}), money=n=>fmt(n)+' сом';
const btn=(code,html,cls='',label='')=>'<button class="'+cls+'" onclick="'+code+'" aria-label="'+(label||html.replace(/<[^>]*>/g,' ')).trim()+'">'+html+'</button>';
const tag=(k,c='#73f4c3')=>'<span class="tag" style="background:'+c+'19;color:'+c+'">'+(paths[k]?ic(k):k)+'</span>';
const line=(l,r)=>'<div class="between">'+l+r+'</div>';
const area=(title,link='')=>'<div class="area between"><h2>'+title+'</h2>'+link+'</div>';
const rows=arr=>'<div class="rows">'+arr.join('')+'</div>';
const item=(icon,h,s,v,code='')=>{let inner=icon+'<span class="fill"><b>'+h+'</b><small>'+s+'</small></span><span class="val">'+v+'</span>';return code?btn(code,inner,'item'):'<div class="item">'+inner+'</div>'};
const track=(p,c='var(--mint)')=>'<div class="track"><div style="width:'+Math.max(0,Math.min(100,p))+'%;background:'+c+'"></div></div>';
const cats=['Еда','Транспорт','Покупки','Кофе','Другое','Зарплата','Проценты','Перевод','Комиссия','Другой доход'];
const ci=['food','car','bag','coffee','more','income','income','swap','up','income'],colors=['#73f4c3','#b4a4ff','#ffac81','#87c7ff','#f3d472','#73f4c3','#73f4c3','#aab4c8','#ffa38a','#73f4c3'];
// All stored amounts are integer tyiyn. The December balance snapshot already includes seed entries.
const acc=[['MBANK','Основной',24500,'#79dfb1'],['MBANK','Вторая карта',5400,'#79dfb1'],['O!Bank','Основной',8500,'#ff8ebe'],['Компаньон','Карта',6350,'#ffb678'],['Компаньон','Копилка',35000,'#b9abff'],['Наличные','Кошелёк',2500,'#7ee4dc'],['MegaPay','Кошелёк',0,'#afe374'],['Оптима','Основной',0,'#ff957f'],['Simbank','Основной',0,'#c9a2ff'],['KICB','Основной',0,'#8ccaff'],['ZERO','Рассрочка',-12000,'#ff957f']];
const SAV=4, ZERO=10, initial=acc.map(a=>a[2]*100),nameOf=i=>acc[i][0]+' · '+acc[i][1];
let bal=[...initial], seed=[[3,310,0,20],[1,220,2,20],[0,470,1,20],[7,3000,0,19,SAV],[2,4200,10,18],[0,7450,0,15],[1,2600,3,12],[3,1190,0,10],[4,2000,5,8],[5,60000,0,5]].map(([c,n,a,d,to])=>({c,n:n*100,a,d,to})),log=[...seed];
let page=0, tab=0, review=true, floating=false, draft, timer;
const total=a=>a.reduce((p,x)=>p+x,0), sum=filter=>total(log.filter(filter).map(t=>t.n)),income=t=>[5,6,9].includes(t.c),out=t=>!income(t)&&t.c!==7;
const available=()=>total(bal)-bal[SAV]-bal[ZERO], expense=()=>sum(out);
const head=['Обзор','Счета','История','Отчёты'],icons=['home','wallet','clock','chart'];
function jump(i){page=i;tab=0;floating=false;layer.innerHTML=modal.innerHTML='';root.scrollTop=0;render()}
function render(){
 if(floating){receipt();return}
 root.className='';nav.style.display='';
 nav.innerHTML=head.map((x,i)=>(i===2?btn('entry()',ic('plus'),'add','Новая операция'):'')+btn('jump('+i+')',ic(icons[i])+x,i===page?'active':'')).join('');
 root.innerHTML='<header>'+(page?'<h1>'+head[page]+'</h1>':'<div class="brand">'+logo+'SomFlow</div>')+'<div class="row">'+btn('demo()',ic('tile')+' Шторка','chip')+btn('info()',ic('more'),'icon','О макете')+'</div></header>'+[home,accounts,historyView,reports][page]();
}
function op(t){
 const transfer=t.c===7, plus=income(t),label=transfer?(t.to===ZERO?'Погашение ZERO':t.to===SAV?'В копилку':'Перевод'):cats[t.c];
 return item(tag(ci[t.c],colors[t.c]),label,transfer?acc[t.a][0]+' → '+acc[t.to][0]:nameOf(t.a),'<b class="'+(plus?'pos':'')+'">'+(transfer?'':plus?'+':'−')+money(t.n)+'</b>');
}
function donut(){
 let all=expense(),data=[0,1,2,3,4,8].map(c=>[c,sum(t=>t.c===c)]).filter(x=>x[1]).sort((a,b)=>b[1]-a[1]),cur=0;
 let stops=data.map(([c,n])=>{let s=cur;cur+=360*n/all;let end=Math.max(s,cur-2);return colors[c]+' '+s+'deg '+end+'deg,var(--card) '+end+'deg '+cur+'deg'});
 return '<div class="card row" style="gap:6%"><div class="donut" style="background:conic-gradient('+stops+')"><div class="core"><b>'+fmt(all)+'</b><small>сом</small></div></div><div class="legend">'+data.map(([c,n])=>line('<span><i class="dot" style="background:'+colors[c]+'"></i>'+cats[c]+'</span>','<b>'+fmt(n)+'</b>')).join('')+'</div></div>'
}
function home(){
 return '<div class="hero">'+art+'<div class="mut">Доступно для трат</div><div class="big">'+fmt(available())+' <em>сом</em></div><div class="pair">'+btn('detail(4)','<small>Копилка</small><b class="pos">'+money(bal[SAV])+'</b>')+btn('detail(10)','<small>Долг ZERO</small><b class="neg">'+money(-bal[ZERO])+'</b>')+'</div></div>'+
 (review?btn('match()',tag('swap','#b9abff')+'<div class="fill"><b>Это перевод между счетами?</b><small>MBANK → O!Bank · 1 500 сом</small></div>'+ic('arrow'),'panel row'):'')+
 area('Расходы за декабрь',btn('jump(3)','Отчёт '+ic('arrow'),'link'))+donut()+
 area('Сегодня, 20 декабря',btn('jump(2)','Все '+ic('arrow'),'link'))+rows(log.filter(t=>t.d===20).slice(0,4).map(op))
}
const mark=i=>tag(i===SAV?'target':i===ZERO?'card':i===5?'wallet':acc[i][0][0],acc[i][3]);
const accRow=(i,action='detail')=>item(mark(i),acc[i][0],acc[i][1],'<b class="'+(i===ZERO?'neg':'')+'">'+money(bal[i])+'</b>',action+'('+i+')');
function accounts(){
 return '<div class="hero">'+art+'<div class="mut">Капитал с учётом долга</div><div class="big">'+fmt(total(bal))+' <em>сом</em></div><div class="mut">Все свои деньги за вычетом долга ZERO</div></div>'+
 area('Накопления и рассрочка')+rows([accRow(SAV),accRow(ZERO)])+area('Для расходов','<b class="pos">'+money(available())+'</b>')+rows(acc.map((_,i)=>i===SAV||i===ZERO?'':accRow(i)))
}
function detail(i){
 let s=i===SAV,z=i===ZERO;
 let title=s?'Копилка · Компаньон':z?'Рассрочка ZERO':nameOf(i);
 let text=s?'На телефон · цель 60 000 сом':z?'Осталось погасить':'Остаток по счёту';
 show(title,'<div class="stack"><p>'+text+'</p><div class="big">'+money(Math.abs(bal[i]))+'</div>'+(s?track(bal[i]/60000)+'<small>Осталось накопить '+money(Math.max(0,6000000-bal[i]))+'</small>':'')+'</div>'+
 (s?'<p>Пополнение и снятие учитываем как переводы. Проценты можно внести после зачисления.</p>':z?'<p>Покупка увеличивает долг и попадает в расходы один раз. Погашение уменьшает долг и остаток на выбранном счёте.</p>':'')+
 '<div class="actions">'+(s?btn('entry(2,null,4)','Пополнить','action')+btn('entry(2,4)','Снять','act alt'):z?btn('entry(2,null,10)','Погасить','action')+btn('entry(0,10)','Покупка','act alt'):btn('entry(0,'+i+')','Расход','action')+btn('entry(2,'+i+')','Перевод','act alt'))+'</div>'+
 area('Операции')+(log.some(t=>t.a===i||t.to===i)?rows(log.filter(t=>t.a===i||t.to===i).map(op)):'<p>За декабрь операций нет.</p>'))
}
function tabs(labels,active,fn){return '<div class="tabs">'+labels.map((s,i)=>btn(fn+'('+i+')',s,i===active?'on':'')).join('')+'</div>'}
function filter(i){tab=i;render()}
function historyView(){
 let data=log.filter([()=>true,out,income,t=>t.c===7][tab]);
 return tabs(['Все','Расходы','Доходы','Переводы'],tab,'filter')+[...new Set(data.map(x=>x.d))].map(d=>area(d+' декабря')+rows(data.filter(t=>t.d===d).map(op))).join('')
}
function reports(){
 let e=expense(),n=sum(income);
 return '<p>1–20 декабря 2026</p><div class="pair" style="margin-top:12px"><div class="card"><small>Доходы</small><b class="pos">+'+money(n)+'</b></div><div class="card"><small>Расходы</small><b class="neg">−'+money(e)+'</b></div></div>'+area('По категориям')+donut()+area('Месячные лимиты')+
 '<div class="card">'+[[0,14000],[1,4000],[2,5000],[3,2200]].map(([c,limit])=>{let used=sum(t=>t.c===c);return line('<b>'+cats[c]+'</b>','<small>'+fmt(used)+' / '+money(limit*100)+'</small>')+track(used/limit,used>limit*100?'var(--red)':colors[c])}).join('')+'</div>'+area('Итоги')+rows([item(tag('chart'),'В среднем за день','За 20 дней',money(Math.round(e/20))),item(tag('swap'),'Доходы минус расходы','Без внутренних переводов',money(n-e))])
}
function hide(){modal.innerHTML=''}
function show(title,body){modal.innerHTML='<div class="sheet" onclick="if(event.target===this)hide()"><div class="paper">'+line('<h2>'+title+'</h2>',btn('hide()',ic('x'),'close','Назад'))+body+'</div></div>'}
function info(){show('SomFlow · Макет 01','<p>Все суммы вымышлены. Данные хранятся до перезагрузки страницы. Доступа к банкам и системным уведомлениям нет.</p><p>«Шторка» показывает быстрый ввод поверх примера чека. Кнопка «+» открывает ту же форму внутри приложения.</p>'+btn('location.reload()','Сбросить макет','action alt'))}
function match(){show('Это твой перевод?','<p>Два примера уведомлений с разницей в семь секунд. Пока ты не подтвердишь перевод, остатки не изменятся.</p>'+rows([item(mark(0),'MBANK','Основной · 14:32:05','−1 500 сом'),item(mark(2),'O!Bank','Основной · 14:32:12','+1 500 сом')])+'<p>Расходы и доходы останутся прежними.</p>'+btn('accept()','Да, это перевод','action')+'<div class="actions">'+btn('hide()','Решу позже','act alt')+btn('dismiss()','Не связывать','act alt')+'</div>')}
function dismiss(){review=false;hide();render();notice('Счета не изменились')}
function accept(){if(!review)return;if(bal[0]<150000){show('Проверь остаток','<p>На основном счёте MBANK меньше 1 500 сом. Перевод пока не записан.</p>');return}hide();entry(2,0,2);draft.raw='1500';save(true)}
function demo(){floating=true;draft=null;layer.innerHTML='';render();quick()}
function receipt(){
 root.className='receipt';nav.style.display='none';
 root.innerHTML='<header>'+btn('leave()',ic('back')+' SomFlow','chip')+btn('quick()',ic('tile')+' Шторка','chip')+'</header><div class="ticket">'+tag('ok')+'<h2>Оплата прошла</h2><div class="big">350 сом</div><p>Кофейня · Бишкек</p><br>'+line('<small>Счёт списания</small>','<b>MBANK · Основной</b>')+line('<small>Дата</small>','<b>20 декабря, 15:14</b>')+'</div><p style="text-align:center;margin:16px 0;font-size:12px">Демонстрационный чек</p>';
}
function quick(){modal.innerHTML='<div class="qs"><header><h2>Быстрые настройки</h2>'+btn('hide()',ic('x'),'close','Скрыть шторку')+'</header><div class="pair">'+btn('toggleTile()',logo+'SomFlow','card '+(layer.innerHTML?'enabled':''))+'<div class="card">'+ic('tile')+' Wi-Fi</div></div><p>Нажми SomFlow, чтобы '+(layer.innerHTML?'скрыть значок':'показать значок поверх чека')+'</p></div>'}
function toggleTile(){hide();if(layer.innerHTML)closeEntry();else miniLogo()}
function miniLogo(){layer.innerHTML=btn('resume()',logo,'bubble','Открыть SomFlow')}
function resume(){draft?draw():entry()}
function leave(){if(draft&&dirty())return confirmDiscard(true);draft=null;jump(page)}
function dirty(){return draft.raw||draft.a!==null||draft.to!==null||draft.c!==null}
function confirmDiscard(exit){show('Удалить черновик?','<p>Введённые данные ещё не сохранены.</p><div class="actions">'+btn('hide()','Оставить','act alt')+btn('discard('+exit+')','Удалить','action')+'</div>')}
function discard(exit=false){draft=null;hide();layer.innerHTML='';if(exit)jump(page)}
function closeEntry(){if(draft&&dirty())return confirmDiscard(false);discard()}
function entry(type=0,a=null,to=null){msg.innerHTML='';hide();draft={type,a,to,c:null,raw:''};draw()}
function changeType(i){if(i!==draft.type){let raw=draft.raw;entry(i);draft.raw=raw;draw()}}
function cents(){let [w,f='']=draft.raw.split(',');return Number(w)*100+Number((f+'00').slice(0,2))}
function key(k){let s=draft.raw;if(k==='del')s=s.slice(0,-1);else if(k===','){if(!s.includes(','))s=(s||'0')+','}else if(/^\d{0,7}$/.test(s)||/^\d{1,8},\d?$/.test(s))s=s==='0'?k:s+k;draft.raw=s;draw()}
function canSave(){
 const {a,to,c,type}=draft,n=cents();
 return n>0&&a!==null&&(type===2?to!==null&&a!==to:c!==null)
}
function draw(){
 if(!draft)return;
 const {type,a,to,c,raw}=draft;
 const pickBtn=(slot,i,text)=>btn('pick('+slot+')',i===null?text:acc[i][0]+'<small>'+acc[i][1]+'</small>',i!==null?'ready':'');
 layer.innerHTML='<div class="shade"><div class="mini"><div class="keytop">'+tabs(['Расход','Доход','Перевод'],type,'changeType')+(floating?btn('miniLogo()',ic('minus'),'close','Свернуть'):'')+btn('closeEntry()',ic('x'),'close','Закрыть')+'</div>'+
 line('<div class="money">'+Number(raw.split(',')[0]).toLocaleString('ru-RU')+(raw.includes(',')?','+raw.split(',')[1]:'')+' сом</div>','<small>'+(type===2?(to===ZERO?'Погашение':'Между своими'):a===ZERO?'В рассрочку':'')+'</small>')+
 '<div class="keygrid"><div class="keys">'+['1','2','3','4','5','6','7','8','9',',','0','del'].map(k=>btn("key('"+k+"')",k==='del'?ic('erase'):k,'',k==='del'?'Стереть':k)).join('')+'</div><div class="side">'+pickBtn(0,a,type===2?'Откуда':'Выбрать счёт')+(type===2?pickBtn(1,to,'Куда'):btn('categories()',c===null?'Категория':cats[c],c===null?'':'ready'))+'<button class="action" onclick="save()" '+(canSave()?'':'disabled')+'>Сохранить</button></div></div></div></div>'
}
function allowed(i,slot){
 let {type,a,to}=draft;
 if(type===2)return slot?i!==a:i!==to&&i!==ZERO;
 if(type===1)return i!==ZERO;
 return i!==SAV
}
const options=arr=>'<div class="options">'+arr.join('')+'</div>';
function pick(slot){
 const title=draft.type===2?(slot?'Куда зачислить':'Откуда списать'):'Выбери счёт';
 const action=slot?'chooseTo':'chooseFrom';
 show(title,options(acc.map(([bank,account],i)=>allowed(i,slot)?item(mark(i),bank,account,'',action+'('+i+')'):'').filter(Boolean)))
}
function chooseTo(i){draft.to=i;hide();draw()}
function chooseFrom(i){draft.a=i;hide();draw()}
function categories(){show('Категория',options((draft.type?[5,6,9]:[0,1,2,3,8,4]).map(c=>item(tag(ci[c],colors[c]),cats[c],'',draft.c===c?ic('ok'):'','chooseCat('+c+')'))))}
function chooseCat(c){draft.c=c;hide();draw()}
function notice(s,undo=false){clearTimeout(timer);msg.innerHTML='<span>'+s+'</span>'+(undo?btn('revert()','Отменить'):'');timer=setTimeout(()=>msg.innerHTML='',4500)}
function apply(t,dir){
 bal[t.a]+=dir*t.n*(income(t)?1:-1);
 if(t.c===7)bal[t.to]+=dir*t.n;
}
function save(matched=false){
 if(!draft||!canSave())return;
 let {a,c,to,type}=draft,n=cents();
 if(a!==ZERO&&type!==1&&bal[a]<n){show('Не хватает денег','<p>На этом счёте '+money(bal[a])+'. Проверь сумму или выбери другой счёт.</p>'+btn('pick(0)','Сменить счёт','action'));return}
 if(to===ZERO&&n> -bal[ZERO]){show('Платёж больше долга','<p>Осталось погасить '+money(-bal[ZERO])+'. Уменьши сумму.</p>'+btn('hide()','Вернуться','action'));return}
 const t={a,c:type===2?7:c,to,n,d:20,matched};
 if(matched)review=false;
 apply(t,1);log.unshift(t);draft=null;layer.innerHTML='';if(floating)miniLogo();render();notice('Записано · '+money(n),true)
}
function revert(){let t=log.shift();apply(t,-1);if(t.matched)review=true;msg.innerHTML='';render()}
jump(0);
