package kg.somflow

import android.content.Context
import android.view.*
import android.widget.*
import android.app.DatePickerDialog
import java.time.ZoneId

class Pad(private val ctx:Context, private val close:()->Unit, private val minimize:(()->Unit)?=null,
          private val saved:()->Unit=close, private val alert:Alert?=null, private val editing:Tx?=null,
          startType:Int=OUT, startWallet:String="",startTo:String="") {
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
        if(i!=type){type=i;cat="";src="";dst="";draw()}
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
        choose(if(type!=MOVE)"Выбери счёт" else if(to)"Куда" else "Откуда",list.map{it.id to it.label}){
            if(to)dst=it else src=it
        }
    }
    private fun category(){
        val list=if(type==IN)incomes else (expenses+book.custom).distinct()
        choose("Категория",list.map{it to it}){cat=it}
    }
    private fun save(){
        val n=amount(raw)?:return
        val t=Tx(type,n,src,dst,cat,note,time,editing?.id?:uid())
        ctx.app.change{it.save(t,alert?.key,editing!=null)}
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
    private fun draw(){
        with(ctx){
            view.removeAllViews()
            if(alert!=null)view.put(txt(alert.bank+"  ·  "+(if(alert.incoming)"Зачисление" else "Списание"),14,lilac,true).apply{pad(6)})
            val top=row()
            val choices=if(alert==null)types else if(alert.incoming)listOf("Доход","Со своего") else listOf("Расход","К себе")
            top.put(tabs(choices,if(alert==null)type else if(type==MOVE)1 else if(type<0)-1 else 0){
                switch(if(alert==null)it else if(it==1)MOVE else if(alert.incoming)IN else OUT)
            },1)
            if(minimize!=null)top.put(chip("−",minimize,size=20).apply{contentDescription="Свернуть"},gap=5,w=38,h=40)
            top.put(chip("×",{dismiss()},size=20).apply{contentDescription="Закрыть"},gap=5,w=38,h=40)
            view.put(top)
            val value=row()
            val display=fmt(raw.substringBefore(',').toLongOrNull()?:0L)+(if(',' in raw)","+raw.substringAfter(',') else "")
            value.put(txt(display+" сом",if(display.length>9)20 else 26,white,true).apply{pad(5,7)},1)
            if(!compact&&alert==null)value.put(chip(if(note.isBlank())"Дата и заметка" else "Заметка •",{extras()},card,pale,12))
            view.put(value)
            if(type<0){view.put(txt("Выбери, как записать операцию",14,pale).apply{pad(6)});return}
            val grid=row()
            if(alert==null){
                val keys=col()
                ("123456789,0⌫").toList().chunked(3).forEach{part->
                    val r=row()
                    part.forEachIndexed{i,ch->
                        r.put(chip(ch.toString(),{add(ch.toString())},size=19).apply{pad(0,1)},1,h=height,gap=i.coerceAtMost(1)*4)
                    }
                    keys.put(r,gap=4)
                }
                grid.put(keys,14)
            }
            val side=col()
            fun choice(s:String,set:Boolean,f:()->Unit)=chip(s,f,if(set)ink else keyColor,if(set)mint else white,13).apply{
                pad(4,3);maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END
            }
            side.put(choice(book.wallet(src)?.label?:if(type==MOVE)"Откуда" else "Выбрать счёт",src!=""){pick(false)},1,gap=4)
            if(type==MOVE)side.put(choice(book.wallet(dst)?.label?:"Куда",dst!=""){pick(true)},1,gap=4)
            else side.put(choice(cat.ifEmpty{"Категория"},cat!=""){category()},1,gap=4)
            val ready=(amount(raw)?:0)>0 && src!="" && (if(type==MOVE)dst!=""&&dst!=src else cat!="")
            side.put(primary("Сохранить",{save()}).apply{isEnabled=ready;alpha=if(ready)1f else .36f},1,gap=4)
            grid.put(side,10,h=4*(height+4),gap=if(alert==null)7 else 0)
            view.put(grid)
        }
    }
}
