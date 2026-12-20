// Synthetic examples only. Each alert stands on its own, regardless of arrival order.
function parseExample(bank, time, text) {
  const match = /^(Списание|Зачисление) ([\d \u00a0\u202f]+)(?:[,.](\d{1,2}))? (?:сом|KGS)$/iu.exec(text);
  if (!match) return null;
  const n = Number(match[2].replace(/\s/g,''))*100 + Number((match[3] || '').padEnd(2,'0'));
  if (!Number.isSafeInteger(n) || n <= 0) return null;
  return {bank, time, n, incoming:match[1].toLowerCase()==='зачисление',
          type:null, account:null, other:null, category:null, record:null, skipped:false};
}
const alerts = [
  parseExample('MBANK','14:32','Списание 1 500 сом'),
  parseExample('MBANK','15:14','Списание 350,00 KGS'),
  parseExample('O!Bank','16:08','Зачисление 1 500 сом')
];
const pending = a => !a.record && !a.skipped;
const signed = a => (a.incoming?'+':'−')+money(a.n);
const bankLabel = a => a.bank+' · '+a.time;
const direction = a => a.incoming?'Зачисление':'Списание';
const bell = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 10a7 7 0 0 1 14 0v4l2 3H3l2-3ZM10 20q2 2 4 0"/></svg>';
function inboxPanel(){
  const queue=alerts.filter(pending), a=queue[0];
  return btn('inbox()', '<span class="tag">'+bell+'</span><div class="fill"><b>Уведомления банков</b><small>'+
    (a ? bankLabel(a)+' · '+signed(a) : 'Всё разобрано')+'</small></div>'+
    (a?'<strong class="badge">'+queue.length+'</strong>':'')+ic('arrow'),'panel row');
}
function inbox(){
  msg.innerHTML='';
  const active=[],done=[];
  alerts.forEach((a,id)=>{
    const state=a.skipped?'Пропущено':a.record?'Учтено':a.type===null?direction(a):'Черновик';
    const label=a.bank+' · '+a.time;
    const icon=tag(a.incoming?'income':'up',a.incoming?'#73f4c3':'#ff957f');
    const row=item(icon,label,state,'<b>'+signed(a)+'</b>', 'reviewAlert('+id+')');
    (pending(a)?active:done).push(row);
  });
  show('Уведомления банков',
    (active.length?'<p>Выбери уведомление, чтобы записать операцию.</p>'+rows(active):'<p>Новых уведомлений нет.</p>')+
    (done.length?area('Разобранные')+rows(done):''));
}
function reviewAlert(id){
  const a=alerts[id];
  if(!pending(a)){
    show(bankLabel(a),a.record?
      '<p>Уведомление связано с этой записью.</p>'+rows([op(a.record)]):
      '<p>Уведомление пропущено. Остатки не менялись.</p>'+btn('restoreAlert('+id+')','Вернуть в список','action'));
    return;
  }
  const own=a.type===2;
  const side=a.incoming?'Куда':'Откуда';
  const other=a.incoming?'Откуда':'Куда';
  const link=(slot,label,value)=>btn('alertPick('+id+','+slot+')',
    '<small>'+label+'</small><b>'+value+'</b>'+ic('down'),'field');
  const kind=(type,icon,label)=>btn('setKind('+id+','+type+')',ic(icon)+label,'kind'+(a.type===type?' chosen':''));
  const fields=a.type===null?'':'<div class="fields">'+
    link(0,own?side:'Счёт',a.account===null?'Выбери счёт':nameOf(a.account))+
    (own?link(1,other,a.other===null?'Свой счёт':nameOf(a.other)):
         link(2,'Категория',a.category===null?'Выбери категорию':cats[a.category]))+
    '</div><button class="action" onclick="postAlert('+id+')" '+(alertReady(a)?'':'disabled')+'>Сохранить</button>';
  show(bankLabel(a),'<div class="alertSum">'+
    '<strong class="'+(a.incoming?'pos':'neg')+'">'+signed(a)+'</strong><small>'+direction(a)+'</small></div>'+
    '<div class="choices">'+kind(a.incoming?1:0,a.incoming?'income':'up',a.incoming?'Доход':'Расход')+
    kind(2,'swap',a.incoming?'Со своего счёта':'К себе')+'</div>'+fields+
    '<div class="shortcuts">'+btn('linkList('+id+')','Уже записано')+
    btn('skipAlert('+id+')','Пропустить')+btn('hide()','Позже')+'</div>');
}
function setKind(id,type){
  const a=alerts[id];
  if(!pending(a) || (type!==2 && type!==(a.incoming?1:0)))return;
  if(a.type!==type){
    a.type=type;
    a.other=a.category=null;
    if(a.account!==null&&!validAccount(a,0,a.account))a.account=null;
  }
  reviewAlert(id);
}
function validAccount(a,slot,i){
  if(!acc[i] || (slot===0 && acc[i][0]!==a.bank))return false;
  if(a.type!==2)return slot===0 && (a.incoming?i!==ZERO:i!==SAV);
  const source=slot===0?!a.incoming:a.incoming;
  return (!source || i!==ZERO) && i!==(slot===0?a.other:a.account);
}
const validCategories=a=>a.incoming?[5,6,9]:[0,1,2,3,8,4];
function alertPick(id,slot){
  const a=alerts[id];
  const title=slot===2?'Категория':slot===0?'Счёт · '+a.bank:(a.incoming?'Откуда перевёл':'Куда перевёл');
  const pick=i=>'setField('+id+','+slot+','+i+')';
  const choices=slot===2?validCategories(a).map(c=>item(tag(ci[c],colors[c]),cats[c],'','',pick(c))):
    acc.map(([bank,account],i)=>validAccount(a,slot,i)?item(mark(i),bank,account,'',pick(i)):'').filter(Boolean);
  show(title,options(choices)+btn('reviewAlert('+id+')','Назад','link'));
}
function setField(id,slot,value){
  const a=alerts[id];
  if(!pending(a)||a.type===null)return;
  if(slot===2){
    if(a.type===2||!validCategories(a).includes(value))return;
    a.category=value;
  }else{
    if(!validAccount(a,slot,value))return;
    if(slot===0)a.account=value;
    else a.other=value;
  }
  reviewAlert(id);
}
function alertReady(a){
  return pending(a)&&a.type!==null&&validAccount(a,0,a.account)&&
    (a.type===2?validAccount(a,1,a.other):validCategories(a).includes(a.category));
}
function postAlert(id){
  const a=alerts[id];
  if(!alertReady(a))return;
  const transfer=a.type===2;
  const t={a:transfer&&a.incoming?a.other:a.account, n:a.n, d:20,
           c:transfer?7:a.category, to:transfer?(a.incoming?a.account:a.other):null};
  const problem=balanceProblem(t);
  if(problem){
    show('Проверь счета','<p>'+problem+'</p>'+btn('reviewAlert('+id+')','Вернуться','action'));
    return;
  }
  a.record=t;
  hide();
  recordEntry(t);
}
function skipAlert(id){
  const a=alerts[id];
  if(!pending(a))return;
  a.skipped=true;
  hide();render();notice('Пропущено · баланс без изменений');
}
function restoreAlert(id){
  alerts[id].skipped=false;
  render();reviewAlert(id);
}
// The user opens history and explicitly chooses a record. No pairing or time window.
function linkList(id){
  const a=alerts[id];
  if(!pending(a))return;
  show('Уже записано', '<p>'+bankLabel(a)+' · '+signed(a)+'</p>'+
    '<p>Выбери запись из истории. Остатки не изменятся.</p>'+
    btn('skipAlert('+id+')','Просто пропустить','act alt')+
    rows(log.map((t,index)=>{
      const route=t.c===7?nameOf(t.a)+' → '+nameOf(t.to):nameOf(t.a);
      return item(tag(ci[t.c],colors[t.c]),t.d+' дек · '+cats[t.c],route,money(t.n),'confirmLink('+id+','+index+')');
    }))+btn('reviewAlert('+id+')','Назад','link'));
}
function compatible(a,t){
  if(!t || a.n!==t.n)return false;
  if(t.c!==7 && income(t)!==a.incoming)return false;
  const account=t.c===7&&a.incoming?t.to:t.a;
  return acc[account][0]===a.bank;
}
function confirmLink(id,index){
  const a=alerts[id],t=log[index];
  if(!pending(a))return;
  if(!compatible(a,t)){
    show('Запись не подходит','<p>Проверь сумму, банк и направление операции.</p>'+btn('linkList('+id+')','Выбрать другую запись','action'));
    return;
  }
  show('Связать с записью?', '<p>'+bankLabel(a)+' · '+signed(a)+'</p>'+rows([op(t)])+
    '<p>Баланс и отчёты останутся прежними.</p>'+btn('attachAlert('+id+','+index+')','Привязать','action')+
    btn('linkList('+id+')','Назад','link'));
}
function attachAlert(id,index){
  const a=alerts[id],t=log[index];
  if(!pending(a)||!compatible(a,t))return;
  a.record=t;
  hide();render();notice('Уведомление привязано');
}
