package kg.somflow

import android.content.Context
import android.view.*
import android.widget.*
import android.app.DatePickerDialog
import java.time.ZoneId

class Pad(private val ctx:Context, private val close:()->Unit, private val minimize:(()->Unit)?=null,
          private val saved:()->Unit=close, private val alert:Alert?=null, private val editing:Tx?=null,
          startType:Int=OUT, startWallet:String="",startTo:String="",private val manageTemplates:(()->Unit)?=null) {
    val view=ctx.col(card,22)
    private val book get()=ctx.app.book
    private var type=editing?.type?:if(alert!=null)-1 else startType
    private var raw=(editing?.n?:alert?.n)?.let(::plain)?:""
    private var src=editing?.from?:startWallet
    private var dst=editing?.to?:startTo
    private var cat=editing?.cat?:""
    private var note=editing?.note?:""
    private var time=editing?.time?:alert?.time?:System.currentTimeMillis()
    private var dirty=false
    private var quick=false
    private var selected:QuickTemplate?=null
    private var editingAmount=false
    private val allowsQuick get()=alert==null && editing==null
    fun refresh(){draw()}
    private val compact get()=minimize!=null
    private val height get()=if(ctx.resources.configuration.screenHeightDp<720)38 else 44
    init { view.pad(10,10);draw() }
    private fun dismiss(){
        if(!dirty){close();return}
        view.removeAllViews()
        with(ctx){
            view.put(txt("Сбросить черновик?",18,white,true).apply{pad(8)})
            view.put(row().apply{
                put(chip("Вернуться",{draw()}),1)
                put(chip("Сбросить",close,keyColor,coral),1,gap=7)
            },gap=10)
        }
    }
    private fun switch(i:Int){
        if(i==3 && allowsQuick){
            quick=true;editingAmount=false;draw();return
        }
        if(quick){quick=false;selected=null;editingAmount=false;raw="";cat="";src="";dst="";note="";dirty=false}
        if(i!=type){type=i;cat="";src="";dst=""}
        draw()
    }
    private fun selectTemplate(q:QuickTemplate){
        selected=q;type=q.type;raw=plain(q.n);src=q.from;dst=q.to;cat=q.cat;note=q.note
        time=System.currentTimeMillis();editingAmount=false;dirty=true;draw()
    }
    private fun backToTemplates(){
        selected=null;editingAmount=false;dirty=false;raw="";src="";dst="";cat="";note="";draw()
    }
    private fun add(k:String){
        when(k){
            "⌫"->raw=raw.dropLast(1)
            ","->if(',' !in raw)raw=raw.ifEmpty{"0"}+","
            else->{
                val next=if(raw=="0")k else raw+k
                if(amount(next)!=null)raw=next
            }
        }
        dirty=true
        draw()
    }
    private fun choose(title:String,values:List<Pair<String,String>>,select:(String)->Unit){
        with(ctx){
            view.removeAllViews()
            view.put(row().apply{put(txt(title,16,white,true),1);put(chip("Назад",{draw()}))})
            val items=col()
            if(values.isEmpty())items.put(txt("Добавь нужный счёт в разделе «Счета».",14,pale).apply{pad(12)})
            for(pair in values.chunked(2)){
                val line=row()
                pair.forEachIndexed{i,(id,label)->line.put(chip(label,{dirty=true;select(id);draw()},size=13),1,gap=i*5)}
                if(pair.size==1)line.put(Space(ctx),1)
                items.put(line,gap=5)
            }
            view.put(scroll(items),h=minOf(248,resources.configuration.screenHeightDp/2),gap=5)
        }
    }
    private fun pick(to:Boolean){
        val constrained=alert!=null&&(type!=MOVE||to==alert.incoming)
        val list=book.wallets.filter{w->
            (!constrained||w.bank==alert?.bank) && w.id!=(if(to)src else dst) &&
                (to||w.kind!=CREDIT||type==OUT)
        }
        val last=selected?.let{ctx.app.prefs.getString("quick:last:"+it.id+":"+to,null)}
        choose(if(type!=MOVE)"Выбери счёт" else if(to)"Куда" else "Откуда",list.sortedBy{it.id!=last}.map{it.id to it.label}){
            if(to)dst=it else src=it
        }
    }
    private fun category(){
        val list=if(type==IN)incomes else (expenses+book.custom).distinct()
        choose("Категория",list.map{it to it}){cat=it}
    }
    private fun save(){
        val n=amount(raw)?:return
        val q=selected?.takeIf{quick}
        val t=q?.draft(n,src,dst,cat)?:Tx(type,n,src,dst,cat,note,time,editing?.id?:uid())
        ctx.app.change{it.save(t,alert?.key,editing!=null)}
        if(q!=null)ctx.app.prefs.edit().putString("quick:last:"+q.id+":false",src)
            .putString("quick:last:"+q.id+":true",dst).apply()
        ctx.say("Сохранено · "+money(n))
        saved()
    }
    private fun extras(){
        with(ctx){
            view.removeAllViews()
            val input=field("Комментарий",note)
            view.put(input)
            view.put(chip("Дата · "+day(time),{
                val d=day(time)
                DatePickerDialog(ctx,{_,y,m,dd->
                    time=java.time.LocalDate.of(y,m+1,dd).atTime(12,0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    dirty=true;note=input.text.toString();extras()
                },d.year,d.monthValue-1,d.dayOfMonth).apply{datePicker.maxDate=System.currentTimeMillis()}.show()
            }),gap=8)
            view.put(primary("Готово",{note=input.text.toString().trim();dirty=true;draw()}),gap=8)
        }
    }
    private fun ready()=(amount(raw)?:0)>0 && book.wallet(src)!=null &&
        (if(type==MOVE)book.wallet(dst)!=null&&dst!=src else cat.isNotEmpty())
    private fun keypad():LinearLayout=with(ctx){
        val keys=col()
        ("123456789,0⌫").toList().chunked(3).forEach{part->
            val r=row()
            part.forEachIndexed{i,ch->
                r.put(chip(ch.toString(),{add(ch.toString())},size=19).apply{pad(0,1)},1,h=height,gap=i.coerceAtMost(1)*4)
            }
            keys.put(r,gap=4)
        }
        keys
    }
    private fun drawQuick():Unit=with(ctx){
        val q=selected
        if(q==null){
            view.put(row().apply{
                put(txt("Мои шаблоны",17,white,true),1)
                manageTemplates?.let{put(chip("+ Шаблон",it,card,mint,12))}
            },gap=4)
            val items=col()
            if(book.templates.isEmpty())items.put(txt("Добавь шаблон для частой операции.",14,pale).apply{pad(8)})
            for(part in book.templates.chunked(2)){
                val r=row()
                part.forEachIndexed{i,t->
                    val tile=col(keyColor,13).apply{pad(10,9)}
                    tile.put(row().apply{
                        put(txt(t.icon,22),w=28)
                        val text=col()
                        text.put(txt(t.name,13,white,true).apply{maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END})
                        text.put(txt(money(t.n),14,mint,true).apply{maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END},gap=4)
                        put(text,1,gap=6)
                    })
                    tile.tap{selectTemplate(t)}
                    r.put(tile,1,h=68,gap=if(i==0)0 else 6)
                }
                if(part.size==1)r.put(Space(ctx),1,gap=6)
                items.put(r,gap=6)
            }
            view.put(scroll(items),h=if(book.templates.isEmpty())-2 else minOf(222,74*((book.templates.size+1)/2)),gap=2)
            return@with
        }
        val display=formatInput(raw)+" сом"
        view.put(row().apply{
            put(col().apply{put(txt(q.icon+" "+q.name,17,white,true).apply{maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END});put(txt(types[type],12,pale),gap=3)},1)
            put(col().apply{
                put(txt(display,if(display.length>11)17 else 23,white,true))
                if(!editingAmount)put(chip("Изменить сумму",{editingAmount=true;draw()},card,mint,12))
            })
        },gap=8)
        if(editingAmount){
            view.put(keypad(),gap=4)
            view.put(primary("Готово",{editingAmount=false;draw()}),gap=8)
            return@with
        }
        fun field(label:String,value:String,set:Boolean,action:()->Unit):LinearLayout=col(keyColor,13).apply{
            pad(10,9)
            put(txt(label,12,pale))
            put(txt(value+"  ▾",13,if(set)mint else white,true).apply{maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END},gap=4)
            tap(action)
        }
        view.put(row().apply{
            put(field(if(type==MOVE)"Откуда" else "Счёт",book.wallet(src)?.label?:"Выбрать",book.wallet(src)!=null){pick(false)},1,h=66)
            if(type==MOVE)put(field("Куда",book.wallet(dst)?.label?:"Выбрать",book.wallet(dst)!=null){pick(true)},1,h=66,gap=6)
            else put(field("Категория",cat.ifBlank{"Выбрать"},cat.isNotBlank()){category()},1,h=66,gap=6)
        },gap=5)
        val ok=ready()
        view.put(primary("Сохранить · "+display,{save()}).apply{isEnabled=ok;alpha=if(ok)1f else .36f},gap=8)
        view.put(chip("‹ К шаблонам",{backToTemplates()},card,pale,12),gap=3)
    }
    private fun draw(){
        with(ctx){
            view.removeAllViews()
            if(alert!=null)view.put(txt(alert.bank+"  ·  "+(if(alert.incoming)"Зачисление" else "Списание"),14,lilac,true).apply{pad(6)})
            val top=row()
            val choices=if(allowsQuick)types+"Быстрые" else if(alert==null)types else if(alert.incoming)listOf("Доход","Со своего") else listOf("Расход","К себе")
            val tabIndex=if(quick)3 else if(alert==null)type else if(type==MOVE)1 else if(type<0)-1 else 0
            top.put(row().apply{
                choices.forEachIndexed{i,label->
                    val action={switch(if(alert==null)i else if(i==1)MOVE else if(alert.incoming)IN else OUT)}
                    put(chip(label,action,if(i==tabIndex)ink else card,if(i==tabIndex)mint else pale,if(allowsQuick)11 else 13).apply{pad(1,7)},1,gap=if(i==0)0 else 2)
                }
            },1)
            if(minimize!=null)top.put(chip("−",minimize,size=20).apply{contentDescription="Свернуть"},gap=4,w=32,h=40)
            top.put(chip("×",{dismiss()},size=20).apply{contentDescription="Закрыть"},gap=4,w=32,h=40)
            view.put(top)
            if(quick){drawQuick();return}
            val value=row()
            val display=formatInput(raw)
            value.put(txt(display+" сом",if(display.length>9)20 else 26,white,true).apply{pad(5,7)},1)
            if(!compact&&alert==null)value.put(chip(if(note.isBlank())"Дата и заметка" else "Заметка •",{extras()},card,pale,12))
            view.put(value)
            if(type<0){view.put(txt("Выбери, как записать операцию",14,pale).apply{pad(6)});return}
            val grid=row()
            if(alert==null){
                grid.put(keypad(),14)
            }
            val side=col()
            fun choice(s:String,set:Boolean,f:()->Unit)=chip(s,f,if(set)ink else keyColor,if(set)mint else white,13).apply{
                pad(4,3);maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END
            }
            side.put(choice(book.wallet(src)?.label?:if(type==MOVE)"Откуда" else "Выбрать счёт",src!=""){pick(false)},1,gap=4)
            if(type==MOVE)side.put(choice(book.wallet(dst)?.label?:"Куда",dst!=""){pick(true)},1,gap=4)
            else side.put(choice(cat.ifEmpty{"Категория"},cat!=""){category()},1,gap=4)
            val ready=ready()
            side.put(primary("Сохранить",{save()}).apply{isEnabled=ready;alpha=if(ready)1f else .36f},1,gap=4)
            grid.put(side,10,h=4*(height+4),gap=if(alert==null)7 else 0)
            view.put(grid)
        }
    }
}
