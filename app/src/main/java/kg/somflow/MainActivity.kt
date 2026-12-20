package kg.somflow

import android.app.*
import android.os.*
import android.content.*
import android.graphics.*
import android.view.*
import android.widget.*
import android.text.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity:Activity(){
    val book get()=app.book
    private lateinit var root:LinearLayout
    private var page=0
    private var month=YearMonth.now()
    private var filter=0
    private var sheet:Dialog?=null
    private var query=""
    private val ru=Locale.forLanguageTag("ru")
    private val labels=listOf("Обзор","Счета","История","Отчёты")
    private val transactions get()=book.tx.filter{YearMonth.from(day(it.time))==month}
    private val sums get()=transactions.filter{it.type==OUT}.groupBy{it.cat}.mapValues{(_,v)->v.sumOf{it.n}}.toList().sortedByDescending{it.second}
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        root=col()
        if(Build.VERSION.SDK_INT>=30){
            root.setOnApplyWindowInsetsListener{v,insets->
                val b=insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(b.left,b.top,b.right,b.bottom);insets
            }
            window.setDecorFitsSystemWindows(false)
        }
        setContentView(root)
        receive(intent)
    }
    override fun onNewIntent(intent:Intent){super.onNewIntent(intent);receive(intent)}
    private fun receive(i:Intent){
        page=i.getIntExtra("page",page).coerceIn(0,4)
        val id=i.getStringExtra("alert")
        if(id!=null){
            close()
            book.alerts.find{it.key==id && it.link.isEmpty()}?.let{review(it)}?:say("Уведомление уже обработано")
        }
        if(i.getBooleanExtra("templates",false)){close();page=4;quickTemplates()}
        i.removeExtra("alert");i.removeExtra("page");i.removeExtra("templates")
    }
    override fun onResume(){
        super.onResume()
        app.onChange={render()}
        render()
    }
    override fun onPause(){app.onChange=null;super.onPause()}
    override fun onDestroy(){close();super.onDestroy()}
    @Deprecated("Back navigation")
    override fun onBackPressed(){if(page!=0)go(0)else super.onBackPressed()}
    fun go(i:Int){page=i;filter=0;query="";render()}
    fun close(){sheet?.dismiss();sheet=null}
    fun showSheet(content:View){
        close()
        val d=Dialog(this,android.R.style.Theme_Material_Dialog_NoActionBar)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val w=d.window!!
        w.setBackgroundDrawableResource(android.R.color.transparent)
        w.setGravity(Gravity.BOTTOM)
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        val sc=scroll(content)
        d.setContentView(sc)
        d.setCanceledOnTouchOutside(true)
        d.show()
        w.setLayout(minOf(resources.displayMetrics.widthPixels,dp(520)),-2)
        sheet=d
    }
    fun panel(title:String):LinearLayout{
        val v=col(card,23).apply{pad(16,18)}
        v.put(row().apply{
            put(txt(title,19,white,true),1)
            put(chip("×",{close()},size=20).apply{contentDescription="Закрыть"},w=42)
        })
        return v
    }
    fun ask(title:String,text:String,ok:String,action:()->Unit){
        AlertDialog.Builder(this).setTitle(title).setMessage(text).setNegativeButton("Отмена",null)
            .setPositiveButton(ok){_,_->attempt(action)}.show()
    }
    fun choose(title:String,items:List<String>,action:(Int)->Unit){
        AlertDialog.Builder(this).setTitle(title).setItems(items.toTypedArray()){_,i->attempt{action(i)}}.show()
    }
    fun openPad(t:Tx?=null,a:Alert?=null,type:Int=OUT,src:String="",dst:String=""){
        if(book.wallets.isEmpty()){newWallet();return}
        val pad=Pad(this,{close()},saved={
            close()
            if(a!=null)getSystemService(NotificationManager::class.java).cancel(a.key,12)
            if(t==null)month=YearMonth.now()
            render()
        },alert=a,editing=t,startType=type,startWallet=src,startTo=dst,manageTemplates={quickTemplates()})
        showSheet(pad.view)
    }
    private fun render(){
        root.removeAllViews()
        val content=col().apply{pad(16,12)}
        val top=row()
        if(page==0)top.put(ImageView(this).apply{setImageResource(R.drawable.logo)},w=36,h=36)
        top.put(txt(if(page==0)"SomFlow" else labels.getOrNull(page)?:"Настройки",23,white,true),1,gap=if(page==0)7 else 0)
        if(page!=4){
            top.put(chip("Шторка",{quickSetup()},card,white,13))
            top.put(chip("⚙",{go(4)},card,white,20).apply{contentDescription="Настройки"},w=44,gap=6)
        }else top.put(chip("Готово",{go(0)}))
        content.put(top)
        when(page){
            0->home(content)
            1->accounts(content)
            2->history(content)
            3->reports(content)
            else->settingsPage(content)
        }
        root.put(scroll(content),1)
        val bar=row().apply{setBackgroundColor(0xff171c23.toInt());pad(4,8)}
        val icons=listOf("⌂","▤","◷","◫")
        labels.forEachIndexed{i,s->
            if(i==2)bar.put(primary("+",{openPad()}).apply{textSize=27f;pad(0,0);contentDescription="Новая операция"},h=48,w=48)
            val button=col()
            val c=if(i==page)mint else pale
            button.put(txt(icons[i],23,c,true,true))
            button.put(txt(s,12,c,true,true),gap=3)
            button.tap{go(i)}
            bar.put(button,1)
        }
        root.put(bar)
    }
    private fun LinearLayout.title(s:String,link:String="",action:()->Unit={}){
        val r=row()
        r.put(txt(s,18,white,true),1)
        if(link!="")r.put(chip(link,action,bg,mint,13))
        put(r,gap=17)
    }
    private fun home(v:LinearLayout){
        val hero=hero()
        hero.put(txt("Доступно для трат",14,0xffc0d8d0.toInt()))
        hero.put(txt(money(book.total(CASH)),if(book.total(CASH)<1000000000)32 else 23,white,true),gap=6)
        val h=row()
        for((k,label) in listOf(SAVINGS to "В копилках",CREDIT to "Долг")){
            val b=col()
            b.put(txt(label,12,pale));b.put(txt(money(kotlin.math.abs(book.total(k))),16,if(k==CREDIT)coral else mint,true),gap=5)
            b.tap{go(1)};h.put(b,1)
        }
        hero.put(h,gap=20);v.put(hero,gap=18)
        if(book.wallets.isEmpty()){
            val intro=col(card).apply{pad(16)}
            intro.put(txt("С чего начнём?",19,white,true))
            intro.put(txt("Добавь первый счёт и укажи, сколько денег на нём сейчас. Начальный остаток не попадёт в доходы.",15,pale),gap=8)
            intro.put(primary("Добавить счёт",{newWallet()}),gap=14)
            v.put(intro,gap=15)
        }
        val count=book.alerts.count{it.link==""}
        val pending=book.alerts.firstOrNull{it.link==""}
        v.put(line("Уведомления банков",pending?.let{it.bank+" · "+(if(it.incoming)"+" else "−")+money(it.n)}?:"Новых операций нет",
            if(count>0)"$count  ›" else "›",lilac){inbox()}.apply{background=round(card)},gap=12)
        val now=YearMonth.now()
        val list=book.tx.filter{YearMonth.from(day(it.time))==now}
        v.title("Расходы за месяц","Отчёт  ›"){month=now;go(3)}
        breakdown(v,list)
        v.title("Последние записи","Все  ›"){month=now;go(2)}
        transactionRows(v,book.tx.take(5))
    }
    private fun breakdown(v:LinearLayout,list:List<Tx>){
        val parts=list.filter{it.type==OUT}.groupBy{it.cat}.mapValues{(_,xs)->xs.sumOf{it.n}}.toList().sortedByDescending{it.second}
        val b=col(card).apply{pad(14,13)}
        b.put(txt(money(parts.sumOf{it.second}),21,white,true))
        if(parts.isEmpty())b.put(txt("Здесь появятся расходы по категориям",14,pale),gap=7)
        else{
            val r=row()
            val items=if(parts.size<=5)parts else parts.take(4)+("Остальные" to parts.drop(4).sumOf{it.second})
            r.put(Ring(this,items.map{it.second}),w=95,h=95)
            val desc=col()
            items.forEachIndexed{i,p->
                desc.put(row().apply{
                    put(txt("●",12,palette[i]));put(txt(p.first,13),1,gap=6);put(txt(fmt(p.second),13,white,true))
                },gap=6)
            }
            r.put(desc,1,gap=15)
            b.put(r,gap=6)
        }
        v.put(b,gap=6)
    }
    fun txLine(t:Tx,action:()->Unit):View{
        val name=book.title(t)
        val desc=day(t.time).format(DateTimeFormatter.ofPattern("d MMM",ru))+" · "+book.route(t)+if(t.note!="")" · "+t.note else ""
        return line(name,desc,listOf("−","+","")[t.type]+money(t.n),listOf(white,mint,lilac)[t.type],action)
    }
    private fun transactionRows(v:LinearLayout,list:List<Tx>){
        if(list.isEmpty()){v.put(txt("Пока нет записей",14,pale).apply{pad(8)});return}
        val box=col(card)
        fun append(start:Int){
            list.drop(start).take(40).forEach{t->
                box.put(txLine(t){choose(book.title(t)+" · "+money(t.n),listOf("Изменить","Создать шаблон","Удалить")){i->
                    if(i==0)openPad(t=t)
                    else if(i==1)editQuickTemplate(transaction=t)
                    else ask("Удалить запись?",book.route(t)+" · "+money(t.n),"Удалить"){app.change{it.remove(t.id)}}
                }})
            }
            if(list.size>start+40)box.put(chip("Ещё",{box.removeViewAt(box.childCount-1);append(start+40)}))
        }
        append(0);v.put(box,gap=5)
    }
    private fun accounts(v:LinearLayout){
        val hero=hero()
        hero.put(txt("Капитал за вычетом долга",14,pale))
        hero.put(txt(money(book.balances.values.sum()),28,white,true),gap=5)
        v.put(hero,gap=15)
        v.put(primary("＋  Добавить счёт",{newWallet()}),gap=12)
        listOf("Для расходов","Копилки","Рассрочки").forEachIndexed{i,title->
            val ws=book.wallets.filter{it.kind==i}
            if(ws.isNotEmpty()){
                v.title(title)
                val b=col(card)
                ws.forEach{w->
                    val value=book.balances.getValue(w.id)
                    val caption=w.name+(if(w.target>0)" · цель "+money(w.target) else "")
                    b.put(line(w.bank,caption,money(value),listOf(white,mint,coral)[i]){walletDetails(w)})
                    if(w.target>0)b.put(progress(value,w.target),h=7)
                }
                v.put(b,gap=9)
            }
        }
    }
    private fun progress(n:Long,goal:Long)=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{
        max=1000;progress=(1000.0*n/goal).toInt().coerceIn(0,1000)
        progressTintList=android.content.res.ColorStateList.valueOf(if(n>goal)coral else mint)
    }
    private fun walletDetails(w:Wallet){
        val b=panel(w.label)
        val n=book.balances.getValue(w.id)
        b.put(txt(money(n),28,if(n<0)coral else mint,true),gap=12)
        if(w.target>0)b.put(txt("До цели · "+money((w.target-n).coerceAtLeast(0)),14,pale),gap=5)
        val r=row()
        if(w.kind==CREDIT){
            r.put(primary("Погасить",{openPad(type=MOVE,dst=w.id)}),1)
            r.put(chip("Покупка",{openPad(src=w.id)}),1,gap=7)
        }else{
            r.put(primary(if(w.kind==CASH)"Расход" else "Пополнить",{
                if(w.kind==CASH)openPad(src=w.id) else openPad(type=MOVE,dst=w.id)
            }),1)
            r.put(chip(if(w.kind==CASH)"Перевести" else "Снять",{openPad(type=MOVE,src=w.id)}),1,gap=7)
        }
        b.put(r,gap=12)
        b.put(chip("Изменить счёт",{newWallet(w)}),gap=8)
        val list=book.tx.filter{it.from==w.id||it.to==w.id}
        if(list.isEmpty())b.put(chip("Удалить счёт",{
            ask("Удалить счёт?",w.label,"Удалить"){app.change{it.removeWallet(w.id)};close()}
        },card,coral))
        else transactionRows(b,list)
        showSheet(b)
    }
    private fun newWallet(w:Wallet?=null){
        val b=panel(if(w==null)"Новый счёт" else "Изменить счёт")
        var bank=w?.bank?:banks.first()
        var kind=w?.kind?:CASH
        val name=field("Название счёта",w?.name?:"Основной")
        val start=field("0 сом",w?.let{plain(kotlin.math.abs(it.opening))}?:"",true)
        val target=field("Цель в сомах, если есть",w?.target?.takeIf{it>0}?.let(::plain)?:"",true)
        val caption=txt("",14,pale)
        val options=col()
        fun refresh(){
            options.removeAllViews()
            options.put(chip("$bank    ▾",{
                choose("Банк или кошелёк",banks){i->
                    bank=banks[i]
                    kind=if(bank=="ZERO")CREDIT else CASH
                    name.setText(if(kind==CREDIT)"Рассрочка" else "Основной")
                    refresh()
                }
            }).apply{isEnabled=w==null})
            if(w==null)options.put(tabs(listOf("Обычный","Копилка","Кредит"),kind){
                kind=it;name.setText(listOf("Основной","Копилка","Рассрочка")[it]);refresh()
            },gap=10)
            caption.text=if(kind==CREDIT)"Начальный долг в сомах, без минуса" else "Начальный остаток в сомах"
            target.visibility=if(kind==SAVINGS)View.VISIBLE else View.GONE
        }
        refresh()
        b.put(options,gap=12);b.put(name,gap=10)
        b.put(caption,gap=15);b.put(start,gap=6);b.put(target,gap=10)
        b.put(primary("Сохранить",{
            val title=name.text.toString().trim()
            require(title.isNotEmpty()&&title.length<=36){"Название от 1 до 36 символов"}
            val n=amount(start.text.toString().ifEmpty{"0"})?:errorInput()
            val goal=if(kind==SAVINGS)amount(target.text.toString().ifEmpty{"0"})?:errorInput() else 0L
            val wallet=Wallet(bank,title,kind,if(kind==CREDIT)-n else n,goal,w?.id?:uid())
            app.change{it.copy(wallets=if(w==null)it.wallets+wallet else it.wallets.map{old->if(old.id==w.id)wallet else old})}
            close()
        }),gap=15)
        showSheet(b)
    }
    private fun errorInput():Nothing=throw IllegalArgumentException("Проверь сумму, до двух знаков после запятой")
    private fun period(v:LinearLayout){
        val r=row()
        r.put(chip("‹",{month=month.minusMonths(1);render()},size=21),w=43)
        r.put(txt(month.format(DateTimeFormatter.ofPattern("LLLL yyyy",ru)),17,white,true,true).apply{tap{month=YearMonth.now();render()}},1)
        r.put(chip("›",{month=month.plusMonths(1);render()},size=21).apply{isEnabled=month<YearMonth.now();if(!isEnabled)alpha=.3f},w=43)
        v.put(r,gap=15)
    }
    private fun history(v:LinearLayout){
        period(v)
        v.put(tabs(listOf("Все","Расход","Доход","Перевод"),filter){filter=it;render()},gap=10)
        val f=field("Поиск по счёту, заметке или категории",query)
        v.put(f,gap=12)
        val result=col()
        fun refresh(){
            result.removeAllViews()
            transactionRows(result,transactions.filter{(filter==0||it.type==filter-1)&&
                (it.note+" "+book.title(it)+" "+book.route(it)).contains(query,true)})
        }
        refresh()
        f.addTextChangedListener(object:TextWatcher{
            override fun afterTextChanged(s:Editable){query=s.toString();refresh()}
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){}
        })
        v.put(result,gap=8)
    }
    private fun reports(v:LinearLayout){
        period(v)
        val list=transactions
        val earned=list.filter{it.type==IN}.sumOf{it.n}
        val spent=list.filter{it.type==OUT}.sumOf{it.n}
        val b=col(card)
        b.put(line("Доходы",right=money(earned),color=mint))
        b.put(line("Расходы",right=money(spent),color=coral))
        b.put(line("Разница",right=money(earned-spent)))
        v.put(b,gap=12);v.title("По категориям");breakdown(v,list)
        v.title("Лимиты в месяц","Изменить"){choose("Категория",expenses+book.custom){i->limit((expenses+book.custom)[i])}}
        if(book.budgets.isEmpty())v.put(txt("Задай лимит для нужной категории.",14,pale))
        book.budgets.forEach{(cat,n)->
            val used=sums.toMap()[cat]?:0
            v.put(line(cat,right=fmt(used)+" / "+money(n),color=if(used>n)coral else white){limit(cat)})
            v.put(progress(used,n),h=9)
        }
    }
    private fun limit(cat:String){
        val b=panel(cat)
        val f=field("Лимит в сомах",book.budgets[cat]?.let(::plain)?:"",true)
        b.put(f,gap=10);b.put(txt("0 — убрать лимит",13,pale),gap=8)
        b.put(primary("Сохранить",{
            val n=amount(f.text.toString())?:errorInput()
            app.change{it.copy(budgets=if(n==0L)it.budgets-cat else it.budgets+(cat to n))};close()
        }),gap=15);showSheet(b)
    }
    @Deprecated("System document picker")
    override fun onActivityResult(request:Int,result:Int,data:Intent?){
        super.onActivityResult(request,result,data)
        if(result==RESULT_OK && request in 61..62)data?.data?.let{backupPassword(it,request==62)}
    }
}
