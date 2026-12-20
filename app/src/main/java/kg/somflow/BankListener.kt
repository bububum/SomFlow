package kg.somflow

import android.app.*
import android.content.Intent
import android.service.notification.*
import java.security.MessageDigest

class BankListener:NotificationListenerService(){
    override fun onNotificationPosted(sbn:StatusBarNotification){
        val pkg=sbn.packageName
        if(pkg==packageName)return
        val bank=app.prefs.getString("source:$pkg",null)?:return
        val mode=app.prefs.getInt("mode:$bank",0)
        if(mode==0 || sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY!=0)return
        val extras=sbn.notification.extras?:return
        val title=extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val line=(extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?:extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        val result=Parser.read("$title $line")?:return
        val key=MessageDigest.getInstance("SHA-256").digest("${sbn.key}|${sbn.postTime}".toByteArray()).joinToString(""){"%02x".format(it)}
        if(app.book.alerts.any{it.key==key})return
        val alert=Alert(key,bank,result.first,result.second,sbn.postTime)
        runCatching{
            app.change{it.copy(alerts=listOf(alert)+it.alerts)}
            if(mode==2){
                val nm=getSystemService(NotificationManager::class.java)
                nm.createNotificationChannel(NotificationChannel("inbox","Банковские черновики",NotificationManager.IMPORTANCE_HIGH))
                val open=Intent(this,MainActivity::class.java).putExtra("alert",key).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                val pi=PendingIntent.getActivity(this,key.hashCode(),open,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                nm.notify(key,12,Notification.Builder(this,"inbox").setSmallIcon(R.drawable.mark)
                    .setVisibility(Notification.VISIBILITY_SECRET).setContentTitle("Записать операцию?")
                    .setContentText("Проверь уведомление в SomFlow").setContentIntent(pi).setAutoCancel(true).build())
            }
        }
    }
}
