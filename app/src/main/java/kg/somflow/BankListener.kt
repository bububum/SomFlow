package kg.somflow

import android.app.*
import android.content.Intent
import android.service.notification.*
import java.security.MessageDigest
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class BankListener:NotificationListenerService(){
    companion object {
        // Android dispatches all listener callbacks and the inbox button on the main thread.
        var connected:BankListener?=null
            private set
        val recent=mutableMapOf<String,String>()
    }

    override fun onListenerConnected(){
        super.onListenerConnected()
        connected=this
    }
    override fun onListenerDisconnected(){
        if(connected===this)connected=null
        super.onListenerDisconnected()
    }
    override fun onDestroy(){
        if(connected===this)connected=null
        super.onDestroy()
    }

    private enum class State { IGNORED, ADDED, KNOWN, MISSED, ERROR }
    override fun onNotificationPosted(sbn:StatusBarNotification){
        process(sbn,notify=true)
    }

    // Explicit user action only. Never reopen discarded alerts or post a burst of reminders.
    fun scan():String{
        val current=runCatching{activeNotifications}.getOrNull()
            ?:return "Android не отдал список. Проверь доступ и повтори."
        val stats=current.sortedBy{it.postTime}.map{process(it,notify=false)}.groupingBy{it}.eachCount()
        val count=stats.filterKeys{it!=State.IGNORED}.values.sum()
        if(count==0)return "Нет доступных отдельных сообщений выбранных банков. Проверь источники и шторку."
        return listOf("Добавлено" to State.ADDED, "Уже в списке" to State.KNOWN,
            "Пропущено" to State.MISSED, "Ошибок" to State.ERROR)
            .filter{stats.containsKey(it.second)}.joinToString("  ·  "){(label,k)->"$label — "+stats[k]}
    }
    private fun process(sbn:StatusBarNotification,notify:Boolean):State {
        val pkg=sbn.packageName
        if(pkg==packageName)return State.IGNORED
        val bank=app.prefs.getString("source:$pkg",null)?:return State.IGNORED
        val mode=app.prefs.getInt("mode:$bank",0)
        if(mode==0 || sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY!=0)return State.IGNORED
        fun report(state:State,message:String):State{
            recent[bank]=LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))+" · "+message
            return state
        }
        return try{
            val key=MessageDigest.getInstance("SHA-256").digest((sbn.key+"|"+sbn.postTime).toByteArray())
                .joinToString(""){"%02x".format(it)}
            if(app.book.alerts.any{it.key==key})return report(State.KNOWN,"Уже в списке")
            val extras=sbn.notification.extras
            val parts=listOf(Notification.EXTRA_TITLE,Notification.EXTRA_TEXT,Notification.EXTRA_BIG_TEXT,
                Notification.EXTRA_TITLE_BIG).mapNotNull{extras?.getCharSequence(it)?.toString()}+
                extras?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES).orEmpty().map{it.toString()}
            val parsed=Parser.inspect(parts,bank)
            val result=parsed.value?:return report(State.MISSED,parsed.status.label)
            val alert=Alert(key,bank,result.first,result.second,sbn.postTime)
            app.change{it.copy(alerts=(listOf(alert)+it.alerts).sortedByDescending{a->a.time})}
            val hint=if(notify&&mode==2)runCatching{postHint(key)}.getOrDefault(false) else true
            report(State.ADDED,if(hint)"Добавлено" else "Добавлено без подсказки")
        }catch(_:Exception){
            report(State.ERROR,"Ошибка обработки")
        }
    }
    private fun postHint(key:String):Boolean{
        val nm=getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("inbox","Банковские черновики",NotificationManager.IMPORTANCE_HIGH))
        if(!nm.areNotificationsEnabled() || nm.getNotificationChannel("inbox")?.importance==NotificationManager.IMPORTANCE_NONE)
            return false
        val open=Intent(this,MainActivity::class.java).putExtra("alert",key).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pi=PendingIntent.getActivity(this,key.hashCode(),open,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        nm.notify(key,12,Notification.Builder(this,"inbox").setSmallIcon(R.drawable.mark)
            .setVisibility(Notification.VISIBILITY_SECRET).setContentTitle("Записать операцию?")
            .setContentText("Проверь уведомление в SomFlow").setContentIntent(pi).setAutoCancel(true).build())
        return true
    }
}
