package kg.somflow

import android.widget.LinearLayout
import android.widget.Space

fun MainActivity.quickTemplates(){
    val p=panel("Быстрые операции")
    p.put(primary("＋ Новый шаблон",{editQuickTemplate()}),gap=12)
    if(book.templates.isEmpty())p.put(txt("Создай шаблон для частой операции. Счёт можно выбирать каждый раз.",14,pale),gap=12)
    val list=book.templates
    list.forEachIndexed{i,q->
        val details=col(card)
        val source=if(q.from.isEmpty())"Выбирать счёт" else book.label(q.from)
        val route=if(q.type==MOVE)source+" → "+(if(q.to.isEmpty())"Выбирать счёт" else book.label(q.to)) else source+" · "+q.cat
        details.put(line(q.icon+" "+q.name,types[q.type]+" · "+route,money(q.n),mint){editQuickTemplate(q)})
        val actions=row()
        actions.put(chip("↑",{app.change{it.moveTemplate(q.id,-1)};quickTemplates()},size=16).apply{isEnabled=i>0;alpha=if(i>0)1f else .3f},w=36)
        actions.put(chip("↓",{app.change{it.moveTemplate(q.id,1)};quickTemplates()},size=16).apply{isEnabled=i<list.lastIndex;alpha=if(i<list.lastIndex)1f else .3f},w=36,gap=5)
        actions.put(chip("Изменить",{editQuickTemplate(q)},size=12),1,gap=5)
        actions.put(chip("Удалить",{
            ask("Удалить шаблон?",q.name+" — сохранённые операции останутся.","Удалить"){
                app.change{it.copy(templates=it.templates.filterNot{t->t.id==q.id})};quickTemplates()
            }
        },keyColor,coral,12),1,gap=5)
        details.put(actions,gap=3)
        p.put(details,gap=12)
    }
    showSheet(p)
}

fun MainActivity.editQuickTemplate(existing:QuickTemplate?=null,transaction:Tx?=null){
    val p=panel(if(existing==null)"Новый шаблон" else "Изменить шаблон")
    var type=existing?.type?:transaction?.type?:OUT
    var icon=existing?.icon?:"⚡"
    var from=existing?.from?:transaction?.from.orEmpty()
    var to=existing?.to?:transaction?.to.orEmpty()
    var cat=existing?.cat?:transaction?.cat.orEmpty()
    val name=field("Название, например Автобус",existing?.name?:transaction?.let{it.note.ifBlank{book.title(it)}.take(36)}.orEmpty())
    val sum=field("Сумма в сомах",(existing?.n?:transaction?.n)?.let(::plain).orEmpty(),true)
    val note=field("Заметка (необязательно)",existing?.note?:transaction?.note.orEmpty())
    val fields=col()
    p.put(name,gap=12);p.put(sum,gap=8);p.put(fields,gap=8);p.put(note,gap=8)
    fun refresh(){
        fields.removeAllViews()
        fields.put(tabs(types,type){i->
            if(type!=i){type=i;from="";to="";cat="";refresh()}
        })
        fields.put(chip("Иконка · "+icon,{
            choose("Иконка",quickIcons){i->icon=quickIcons[i];refresh()}
        }),gap=7)
        fun walletChoice(dest:Boolean){
            val id=if(dest)to else from
            val label=if(type!=MOVE)"Счёт" else if(dest)"Куда" else "Откуда"
            fields.put(chip(label+" · "+(book.wallet(id)?.label?:"Выбирать при записи"),{
                val ws=book.wallets.filter{(dest||type==OUT||it.kind!=CREDIT)&&it.id!=(if(dest)from else to)}
                choose(label,listOf("Выбирать при записи")+ws.map{it.label}){i->
                    val selected=if(i==0)"" else ws[i-1].id
                    if(dest)to=selected else from=selected
                    refresh()
                }
            }),gap=7)
        }
        walletChoice(false)
        if(type==MOVE)walletChoice(true) else fields.put(chip("Категория · "+cat.ifBlank{"Выбрать"},{
            val cats=(if(type==IN)incomes else expenses+book.custom).distinct()
            choose("Категория",cats){i->cat=cats[i];refresh()}
        }),gap=7)
    }
    refresh()
    p.put(primary("Сохранить шаблон",{
        val title=name.text.toString().trim()
        require(title.length in 1..36){"Название от 1 до 36 символов"}
        val n=amount(sum.text.toString())?:throw IllegalArgumentException("Введи сумму в сомах")
        require(n>0){"Сумма должна быть больше нуля"}
        val q=QuickTemplate(title,icon,type,n,from,if(type==MOVE)to else "",if(type==MOVE)"" else cat,note.text.toString().trim(),existing?.id?:uid())
        app.change{it.template(q)}
        quickTemplates()
    }),gap=14)
    p.put(chip("К списку",{quickTemplates()},card,pale),gap=7)
    showSheet(p)
}
