package kg.somflow

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.InputType
import android.widget.*
import java.io.ByteArrayOutputStream
import java.time.*
import java.time.format.DateTimeFormatter

private fun MainActivity.requestNotices(){
    if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
        requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),100)
}
fun MainActivity.quickSetup(){
    val box=panel("Плавающий ввод")
    val ready=Settings.canDrawOverlays(this)
    box.put(txt("Добавь SomFlow в шторку Android. Нажатие на плитку включает или выключает значок. Перетащи его к удобному краю экрана.",14,pale),gap=12)
    box.put(primary(if(!ready)"Разрешить поверх приложений" else if(FloatService.active)"Выключить значок" else "Показать значок",{
        close()
        if(ready){
            if(!FloatService.active)requestNotices()
            startForegroundService(Intent(this,FloatService::class.java))
        }else startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")))
    }),gap=14)
    if(Build.VERSION.SDK_INT>=33){
        box.put(chip("Добавить плитку в шторку",{
            close()
            getSystemService(android.app.StatusBarManager::class.java).requestAddTileService(
                ComponentName(this,QuickTile::class.java),applicationInfo.loadLabel(packageManager),Icon.createWithResource(this,R.drawable.mark),mainExecutor
            ){state->say(when(state){
                android.app.StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED->"Плитка добавлена"
                android.app.StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED->"Плитка уже добавлена"
                else->"Можно добавить вручную через редактирование шторки"
            })}
        }),gap=8)
    }
    box.put(txt("Если банк скрывает плавающие окна, открой SomFlow через значок приложения.",13,pale),gap=13)
    showSheet(box)
}
fun MainActivity.settingsPage(box:LinearLayout){
    fun group(s:String){box.put(txt(s,18,white,true),gap=20)}
    fun choice(name:String,sub:String,action:()->Unit){
        box.put(line(name,sub,"›",mint,action).apply{background=round(card)},gap=8)
    }
    group("Быстрый ввод")
    choice("Быстрые операции","Создать и настроить шаблоны"){quickTemplates()}
    choice("Шторка и значок","Настроить плавающее окно"){quickSetup()}
    choice("Категории расходов","Добавить свою категорию"){
        val p=panel("Новая категория")
        val f=field("Например, доставка")
        p.put(f,gap=12)
        p.put(primary("Добавить",{
            val s=f.text.toString().trim()
            require(s.length in 1..24 && (expenses+book.custom).none{it.equals(s,true)}){"Введи новое название до 24 символов"}
            app.change{it.copy(custom=it.custom+s)};close()
        }),gap=10);showSheet(p)
    }
    group("Уведомления")
    choice("Приложения банков","Выбери источник и режим для каждого банка"){sources()}
    choice("Доступ к уведомлениям",listenerStatus()){
        ask("Доступ Android","Системный доступ охватывает уведомления всех приложений. SomFlow обрабатывает только выбранные источники и сохраняет банк, сумму, направление, время и идентификатор. Текст уведомления не сохраняется. Разбор экспериментальный.","Настроить"){
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }
    choice("Проверить уведомления","Доступ к шторке и результат обработки"){inbox()}
    choice("Показывать подсказки",if(hintsEnabled())"Разрешены" else "Подсказки выключены в Android"){
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            requestNotices()
        else startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,packageName))
    }
    group("Перенос данных")
    choice("Создать копию","Счета, операции, уведомления, лимиты и шаблоны"){
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream")
            .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"SomFlow-${LocalDate.now()}.somflow"),61)
    }
    choice("Восстановить из файла","Понадобится пароль копии"){
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),62)
    }
    box.put(txt("SomFlow 0.4.0   ·   Данные на устройстве",13,pale,true,true),gap=20)
}
private val modes=listOf("Выключено","Тихий сбор","Предлагать запись")
private fun MainActivity.sources(){
    val p=panel("Приложения банков")
    val prefs=app.prefs
    p.put(txt("Сначала выбери банковское приложение, затем режим. Разрешения Android выдаются отдельно в настройках SomFlow.",14,pale),gap=10)
    for(bank in banks.dropLast(1)){
        val pkg=prefs.all.entries.firstOrNull{it.key.startsWith("source:")&&it.value==bank}?.key?.removePrefix("source:")
        val mode=prefs.getInt("mode:$bank",0)
        p.put(line(bank,pkg?:"Не выбрано",modes[mode],if(mode>0)mint else pale){
            fun assign(id:String?,m:Int){
                val edit=prefs.edit()
                if(pkg!=null)edit.remove("source:$pkg")
                if(id!=null)edit.putString("source:$id",bank)
                edit.putInt("mode:$bank",m).apply()
                sources()
                if(m==2)requestNotices()
            }
            fun select(id:String){
                choose("$bank · режим",modes){m->assign(id,m)}
            }
            fun listApps(){
                val intent=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val apps=packageManager.queryIntentActivities(intent,0).map{
                    it.loadLabel(packageManager).toString() to it.activityInfo.packageName
                }.distinctBy{it.second}.filter{it.second!=packageName}.sortedBy{it.first.lowercase()}
                choose("Источник · $bank",apps.map{it.first+"\n"+it.second}){i->
                    val id=apps[i].second
                    val owner=prefs.getString("source:$id",null)
                    require(owner==null || owner==bank){"Приложение уже выбрано для $owner"}
                    select(id)
                }
            }
            if(pkg==null)listApps() else choose(bank,listOf("Изменить режим","Выбрать приложение","Отключить и отвязать")){
                when(it){0->select(pkg);1->listApps();else->assign(null,0)}
            }
        })
    }
    showSheet(p)
}
private fun Alert.caption()=bank+" · "+Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd.MM HH:mm"))
private fun MainActivity.hasListenerAccess()=getSystemService(NotificationManager::class.java)
    .isNotificationListenerAccessGranted(ComponentName(this,BankListener::class.java))
private fun MainActivity.hintsEnabled():Boolean{
    val nm=getSystemService(NotificationManager::class.java)
    return nm.areNotificationsEnabled() && nm.getNotificationChannel("inbox")?.importance!=NotificationManager.IMPORTANCE_NONE
}
private fun MainActivity.listenerStatus()=when{
    !hasListenerAccess()->"Нет доступа к уведомлениям Android"
    BankListener.connected==null->"Доступ есть, служба не подключена"
    else->"Служба подключена"
}
fun MainActivity.inbox(summary:String=""){
    val b=panel("Уведомления банков")
    val access=hasListenerAccess()
    val live=access && BankListener.connected!=null
    b.put(txt(listenerStatus(),15,if(live)mint else coral,true),gap=12)
    if(!hintsEnabled())b.put(txt("Подсказки выключены в Android. Это не мешает сохранять черновики.",13,pale),gap=6)
    val label=when{
        !access->"Настроить доступ"
        !live->"Переподключить службу"
        else->"Проверить шторку"
    }
    b.put(primary(label,{
        when{
            !hasListenerAccess()->{
                close()
                ask("Доступ к уведомлениям","Android даст доступ к уведомлениям всех приложений. SomFlow обрабатывает сообщения только выбранных банков. Текст не сохраняется.","Настроить"){
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
            }
            BankListener.connected==null->{
                android.service.notification.NotificationListenerService.requestRebind(ComponentName(this,BankListener::class.java))
                close()
                window.decorView.postDelayed({
                    if(!isFinishing&&!isDestroyed && hasWindowFocus())inbox(if(BankListener.connected==null)"Если служба не подключилась, проверь доступ в настройках Android." else "")
                },1100)
            }
            else->inbox(BankListener.connected?.scan().orEmpty())
        }
    }),gap=10)
    if(summary.isNotBlank())b.put(txt(summary,14,lilac,true),gap=10)
    if(BankListener.recent.isNotEmpty()){
        b.put(chip("Последняя обработка по банкам",{
            val p=panel("Диагностика")
            p.put(txt("Последний результат за время работы службы. Текст и суммы здесь не сохраняются.",13,pale),gap=8)
            BankListener.recent.toMap().forEach{(bank,status)->p.put(line(bank,status))}
            p.put(primary("Назад",{inbox()}),gap=10)
            showSheet(p)
        }),gap=8)
    }
    if(book.alerts.isEmpty()){
        b.put(txt("Каждое списание или зачисление появится отдельно. Только ты решаешь, как его записать.",15,pale),gap=14)
        b.put(chip("Настроить уведомления",{close();go(4)}),gap=12)
    }
    val rows=book.alerts.sortedBy{it.link!=""}
    fun more(start:Int){
        rows.drop(start).take(35).forEach{a->
            val status=when(a.link){""->"Выбрать операцию";"skip"->"Пропущено";else->"Уже учтено"}
            b.put(line(a.caption(),status,(if(a.incoming)"+" else "−")+money(a.n),if(a.incoming)mint else coral){
                if(a.link=="")review(a)
                else{
                    val t=book.tx.find{it.id==a.link}
                    val desc=t?.let{book.route(it)+" · "+money(it.n)}?:"Пропущено"
                    ask("Вернуть в список?",desc+". Сама операция не изменится.","Вернуть"){
                        app.change{it.link(a.key,"")};inbox()
                    }
                }
            })
        }
        if(rows.size>start+35)b.put(chip("Ещё",{b.removeViewAt(b.childCount-1);more(start+35)}))
    }
    more(0);showSheet(b)
}
fun MainActivity.review(a:Alert){
    val b=panel(a.caption())
    b.put(txt((if(a.incoming)"Зачисление  +" else "Списание  −")+money(a.n),21,if(a.incoming)mint else coral,true),gap=14)
    b.put(primary("Записать операцию",{
        if(book.wallets.none{it.bank==a.bank}){say("Сначала добавь счёт "+a.bank);close();go(1)}
        else openPad(a=a)
    }),gap=12)
    fun done(id:String){
        app.change{it.link(a.key,id)}
        getSystemService(NotificationManager::class.java).cancel(a.key,12)
        close();say("Баланс не изменился")
    }
    b.put(chip("Уже записано",{
        val list=book.tx
        if(list.isEmpty())say("В истории пока пусто")
        else choose("Выбери запись",list.map{day(it.time).toString()+" · "+money(it.n)+" · "+book.title(it)+"\n"+book.route(it)}){i->
            val t=list[i]
            require(book.compatible(a,t)){"Проверь банк, сумму и направление"}
            ask("Привязать без повторной записи?",book.route(t)+" · "+money(t.n),"Привязать"){done(t.id)}
        }
    }),gap=8)
    b.put(row().apply{put(chip("Пропустить",{done("skip")}),1);put(chip("Позже",{close()}),1,gap=7)},gap=8)
    showSheet(b)
}

fun MainActivity.backupPassword(uri:Uri,restore:Boolean){
    val p=panel(if(restore)"Открыть копию" else "Зашифровать копию")
    fun password(h:String)=field(h).apply{
        inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        importantForAutofill=android.view.View.IMPORTANT_FOR_AUTOFILL_NO
    }
    val pass=password("Пароль от 8 символов")
    val again=password("Повтори пароль")
    p.put(pass,gap=12)
    if(!restore)p.put(again,gap=10)
    p.put(txt("Сохрани пароль отдельно. Без него восстановить данные невозможно.",14,pale),gap=10)
    p.put(primary(if(restore)"Проверить файл" else "Сохранить",{
        require(pass.length()>=8 && (restore||pass.text.toString()==again.text.toString())){"Проверь длину и совпадение паролей"}
        val secret=pass.text.toString().toCharArray()
        val current=book
        close();say("Обрабатываю копию…")
        Thread{
            try{
                if(restore){
                    val bytes=ByteArrayOutputStream()
                    requireNotNull(contentResolver.openInputStream(uri)).use{input->
                        val chunk=ByteArray(32768)
                        while(true){
                            val n=input.read(chunk)
                            if(n<0)break
                            require(bytes.size()+n<=25*1024*1024){"Файл копии больше 25 МБ"}
                            bytes.write(chunk,0,n)
                        }
                    }
                    val data=decode(Backup.unpack(bytes.toByteArray(),secret))
                    runOnUiThread{
                        if(!isDestroyed&&!isFinishing)ask("Заменить текущие данные?","В копии счетов: ${data.wallets.size}, операций: ${data.tx.size}. Текущая база будет заменена.","Восстановить"){
                            stopService(Intent(this,FloatService::class.java))
                            app.change{data};go(0);say("Данные восстановлены")
                        }
                    }
                }else{
                    val out=Backup.pack(current.bytes(),secret)
                    requireNotNull(contentResolver.openOutputStream(uri,"wt")).use{it.write(out)}
                    runOnUiThread{say("Копия сохранена")}
                }
            }catch(e:Exception){runOnUiThread{say(if(restore)restoreError(e) else "Не удалось сохранить копию")}}
            finally{secret.fill(' ')}
        }.start()
    }),gap=13)
    showSheet(p)
}

private fun restoreError(e:Exception)=when(e){
    is javax.crypto.AEADBadTagException -> "Неверный пароль или файл повреждён"
    is org.json.JSONException -> "Копия из несовместимой версии SomFlow"
    is java.io.IOException, is SecurityException -> "Не удалось прочитать файл"
    is IllegalArgumentException -> e.message?.takeIf{it!="Failed requirement."}?:"Данные копии не прошли проверку"
    else -> "Ошибка восстановления: "+e.javaClass.simpleName
}
