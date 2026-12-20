package kg.somflow

import java.time.*
import java.util.UUID
import java.math.BigDecimal

const val CASH = 0
const val SAVINGS = 1
const val CREDIT = 2
const val OUT = 0
const val IN = 1
const val MOVE = 2
val banks = listOf("MBANK","O!Bank","Компаньон","MegaPay","Оптима","Simbank","KICB","ZERO","Бакай Банк","Наличные")
val expenses = listOf("Еда","Транспорт","Продукты","Кофе","Покупки","Дом","Связь","Подписки","Здоровье","Досуг","Комиссия","Другое")
val incomes = listOf("Зарплата","Подработка","Подарок","Проценты","Возврат","Другое")
val types = listOf("Расход","Доход","Перевод")
fun uid() = UUID.randomUUID().toString()
fun amount(s:String): Long? {
    val raw = s.replace(Regex("[ \\u00a0\\u202f]"),"").replace(',','.')
    if (!Regex("""\d{1,10}(\.\d{0,2})?""").matches(raw)) return null
    return BigDecimal(raw).movePointRight(2).longValueExact()
}
fun plain(n:Long)=BigDecimal.valueOf(n,2).stripTrailingZeros().toPlainString().replace('.',',')
private fun groupWhole(s:String)=s.reversed().chunked(3).joinToString(" ").reversed()

// Keypad text is already in soms, unlike fmt(), whose input is in tyiyns.
// Preserve a trailing decimal separator and entered fractional digits while typing.
fun formatInput(raw:String):String {
    val whole=raw.substringBefore(',').ifEmpty{"0"}
    return groupWhole(whole)+(if(',' in raw) ","+raw.substringAfter(',') else "")
}

fun fmt(n:Long):String {
    val s=plain(n)
    val whole=groupWhole(s.substringBefore(',').removePrefix("-"))
    return (if(n<0) "−" else "")+whole+(if(n%100L!=0L) ","+s.substringAfter(',').padEnd(2,'0') else "")
}
fun money(n:Long)=fmt(n)+" сом"
fun day(time:Long):LocalDate=Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate()

data class Wallet(val bank:String,val name:String,val kind:Int,val opening:Long,val target:Long=0,val id:String=uid()){
    val label get()="$bank · $name"
}
data class Tx(val type:Int,val n:Long,val from:String,val to:String="",val cat:String="",val note:String="",
              val time:Long=System.currentTimeMillis(),val id:String=uid())
data class Alert(val key:String,val bank:String,val n:Long,val incoming:Boolean,val time:Long,val link:String="")
data class QuickTemplate(
    val name:String,val icon:String,val type:Int,val n:Long,val from:String="",val to:String="",
    val cat:String="",val note:String="",val id:String=uid()
){
    fun draft(n:Long=this.n,from:String=this.from,to:String=this.to,cat:String=this.cat,
              time:Long=System.currentTimeMillis()):Tx =
        Tx(type,n,from,if(type==MOVE)to else "",if(type==MOVE)"" else cat,note.ifBlank{name},time)
}
val quickIcons=listOf("⚡","🚌","🏠","☕","📱","🛒","🚕","🍔","💊","🎮","💸","💼","💳","🐷")
data class Book(val wallets:List<Wallet> = emptyList(),val tx:List<Tx> = emptyList(),val alerts:List<Alert> = emptyList(),
                val budgets:Map<String,Long> = emptyMap(), val custom:List<String> = emptyList(),val templates:List<QuickTemplate> = emptyList()){
    fun wallet(id:String)=wallets.firstOrNull{it.id==id}
    fun label(id:String)=wallet(id)?.label?:"Выбрать счёт"
    fun route(t:Tx)=label(t.from)+(if(t.type==MOVE) " → "+label(t.to) else "")
    fun title(t:Tx)=when {
        t.type!=MOVE -> t.cat
        wallet(t.to)?.kind==CREDIT -> "Погашение"
        wallet(t.to)?.kind==SAVINGS -> "В копилку"
        else -> "Перевод"
    }
    val balances:Map<String,Long> by lazy {
        val map=wallets.associate{it.id to it.opening}.toMutableMap()
        tx.forEach { t ->
            map[t.from]=Math.addExact(map.getValue(t.from),if(t.type==IN)t.n else -t.n)
            if(t.type==MOVE)map[t.to]=Math.addExact(map.getValue(t.to),t.n)
        }
        map
    }
    fun total(kind:Int)=wallets.filter{it.kind==kind}.sumOf{balances.getValue(it.id)}
    fun compatible(a:Alert,t:Tx):Boolean{
        val leg=if(a.incoming&&t.type==MOVE)t.to else t.from
        return a.n==t.n && wallet(leg)?.bank==a.bank && (t.type==MOVE || a.incoming==(t.type==IN))
    }
    fun checkBook():Book{
        require(wallets.size<=200 && tx.size<=100000 && wallets.distinctBy{it.id}.size==wallets.size)
        require(wallets.distinctBy{it.label.lowercase()}.size==wallets.size){"Такой счёт уже есть"}
        val index=tx.associateBy{it.id}
        require(index.size==tx.size && alerts.distinctBy{it.key}.size==alerts.size)
        for(w in wallets){
            require(w.kind in CASH..CREDIT && w.bank.isNotBlank() && w.name.isNotBlank() && w.id.isNotEmpty())
            require(w.opening in -999999999999L..999999999999L && w.target>=0)
            require(if(w.kind==CREDIT)w.opening<=0 else w.opening>=0)
        }
        for(t in tx){
            val w=wallet(t.from)
            require(t.n in 1..999999999999L && w!=null && t.type in OUT..MOVE && t.id.isNotBlank())
            if(t.type==MOVE)require(t.to!=t.from&&wallet(t.to)!=null&&w.kind!=CREDIT){"Выбери два разных счёта"}
            else require(t.cat.isNotBlank()&&t.to.isEmpty()&&!(w.kind==CREDIT&&t.type==IN))
        }
        for(w in wallets){
            val b=balances.getValue(w.id)
            if(w.kind==CREDIT)require(b<=0){"Платёж больше долга по счёту «${w.label}»"}
            else require(b>=0){"Не хватает средств на счёте «${w.label}». Проверь остаток."}
        }
        require(templates.size<=100 && templates.distinctBy{it.id}.size==templates.size){"Максимум 100 шаблонов"}
        for(q in templates){
            require(q.id.isNotBlank() && q.name.isNotBlank() && q.name.length<=36 && q.icon in quickIcons &&
                q.type in OUT..MOVE && q.n in 1..999999999999L && q.note.length<=100){"Проверь данные шаблона"}
            require(q.from.isEmpty() || wallet(q.from)?.let{q.type==OUT||it.kind!=CREDIT}==true){"Некорректный счёт шаблона"}
            if(q.type==MOVE){
                require(q.cat.isEmpty() && (q.to.isEmpty() || wallet(q.to)!=null) &&
                    (q.from.isEmpty() || q.from!=q.to)){"Выбери разные счета"}
            }else require(q.to.isEmpty() && q.cat.isNotBlank()){"Выбери категорию"}
        }
        require(alerts.all{a->a.n>0 && (a.link==""||a.link=="skip"||index[a.link]?.let{compatible(a,it)}==true)})
        return this
    }
    fun template(t:QuickTemplate):Book{
        val existing=templates.any{it.id==t.id}
        return copy(templates=if(existing)templates.map{if(it.id==t.id)t else it} else templates+t).checkBook()
    }
    fun moveTemplate(id:String,delta:Int):Book{
        val list=templates.toMutableList()
        val i=list.indexOfFirst{it.id==id}
        if(i<0)return this
        val j=(i+delta).coerceIn(0,list.lastIndex)
        list.add(j,list.removeAt(i))
        return copy(templates=list).checkBook()
    }
    fun removeWallet(id:String):Book{
        require(tx.none{it.from==id||it.to==id})
        return copy(wallets=wallets.filterNot{it.id==id},templates=templates.map{
            it.copy(from=if(it.from==id)"" else it.from,to=if(it.to==id)"" else it.to)
        }).checkBook()
    }
    fun link(key:String,target:String):Book{
        require(alerts.any{it.key==key && (it.link.isEmpty() || target.isEmpty())}){"Уведомление уже обработано"}
        return copy(alerts=alerts.map{if(it.key==key)it.copy(link=target) else it}).checkBook()
    }
    fun save(t:Tx,key:String?=null,edit:Boolean=false):Book{
        if(edit)require(tx.any{it.id==t.id}){"Запись изменилась"}
        val updated=copy(tx=(if(edit)tx.map{if(it.id==t.id)t else it} else listOf(t)+tx).sortedByDescending{it.time},
            alerts=alerts.map{if(it.link==t.id&&!compatible(it,t))it.copy(link="") else it})
        return if(key!=null) updated.link(key,t.id) else updated.checkBook()
    }
    fun remove(id:String)=copy(tx=tx.filterNot{it.id==id},alerts=alerts.map{if(it.link==id)it.copy(link="") else it}).checkBook()
}
