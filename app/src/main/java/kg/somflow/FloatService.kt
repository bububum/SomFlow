package kg.somflow

import android.app.*
import android.content.*
import android.graphics.PixelFormat
import android.os.*
import android.provider.Settings
import android.service.quicksettings.*
import android.view.*
import android.widget.*
import kotlin.math.abs

class QuickTile:TileService(){
    override fun onStartListening(){
        qsTile?.apply{state=if(FloatService.active)Tile.STATE_ACTIVE else Tile.STATE_INACTIVE;updateTile()}
    }
    @Suppress("DEPRECATION")
    override fun onClick(){
        unlockAndRun{
            val intent=Intent(this,ToggleActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if(Build.VERSION.SDK_INT>=34)startActivityAndCollapse(PendingIntent.getActivity(this,45,intent,PendingIntent.FLAG_IMMUTABLE))
            else startActivityAndCollapse(intent)
        }
    }
}
class ToggleActivity:Activity(){
    override fun onResume(){
        super.onResume()
        if(Settings.canDrawOverlays(this)){
            attempt{startForegroundService(Intent(this,FloatService::class.java))}
        }else{
            say("Разреши показ поверх приложений в настройках SomFlow")
            startActivity(Intent(this,MainActivity::class.java).putExtra("page",4))
        }
        finish()
    }
}
class FloatService:Service(){
    companion object {var active=false;private set}
    private val wm by lazy{getSystemService(WindowManager::class.java)}
    private val box by lazy{FrameLayout(this)}
    private lateinit var pad:Pad
    private val lp=WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_SECURE,PixelFormat.TRANSLUCENT)
    private var x=0
    private var y=0
    private var expanded=false
    private val screen=object:BroadcastReceiver(){
        override fun onReceive(ctx:Context,i:Intent){if(i.action==Intent.ACTION_SCREEN_OFF && active)collapse()}
    }
    override fun onBind(i:Intent?)=null
    override fun onCreate(){
        super.onCreate()
        val filter=IntentFilter(Intent.ACTION_SCREEN_OFF)
        if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,filter,RECEIVER_NOT_EXPORTED) else registerReceiver(screen,filter)
    }
    override fun onStartCommand(i:Intent?,flags:Int,id:Int):Int{
        if(active){stopSelf();return START_NOT_STICKY}
        val nm=getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("pad","Плавающая кнопка",NotificationManager.IMPORTANCE_LOW))
        val stop=PendingIntent.getService(this,100,Intent(this,FloatService::class.java),PendingIntent.FLAG_IMMUTABLE)
        startForeground(21,Notification.Builder(this,"pad").setSmallIcon(R.drawable.mark)
            .setContentTitle("Плавающий ввод SomFlow").setContentText("Нажми, чтобы закрыть")
            .setContentIntent(stop).setOngoing(true).build())
        if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY}
        try{
            val metrics=resources.displayMetrics
            x=metrics.widthPixels-dp(64)
            y=(metrics.heightPixels*.52f).toInt()
            reset()
            active=true
            collapse()
        }catch(e:Exception){say("Не удалось показать кнопку");stopSelf()}
        return START_NOT_STICKY
    }
    private fun reset(){
        pad=Pad(this,{stopSelf()},{collapse()},{reset();collapse()},manageTemplates={
            collapse()
            startActivity(Intent(this,MainActivity::class.java).putExtra("templates",true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
        })
    }
    private fun display(v:View){
        box.removeAllViews()
        box.addView(v)
        if(box.isAttachedToWindow)wm.updateViewLayout(box,lp) else wm.addView(box,lp)
    }
    private fun collapse(){
        expanded=false
        lp.gravity=Gravity.TOP or Gravity.START
        lp.width=dp(54);lp.height=dp(54);lp.x=x;lp.y=y
        val icon=ImageView(this).apply{
            setImageResource(R.drawable.logo)
            contentDescription="Открыть SomFlow"
            background=round(ink,22);pad(5)
            setOnClickListener{if(!getSystemService(KeyguardManager::class.java).isDeviceLocked)expand()}
        }
        var sx=0f;var sy=0f;var ox=0;var oy=0;var moved=false
        icon.setOnTouchListener{v,e->
            val m=resources.displayMetrics
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{sx=e.rawX;sy=e.rawY;ox=x;oy=y;moved=false}
                MotionEvent.ACTION_MOVE->{
                    if(abs(e.rawX-sx)+abs(e.rawY-sy)>dp(6))moved=true
                    if(moved){
                        x=(ox+(e.rawX-sx).toInt()).coerceIn(0,(m.widthPixels-lp.width).coerceAtLeast(0))
                        y=(oy+(e.rawY-sy).toInt()).coerceIn(0,(m.heightPixels-lp.height).coerceAtLeast(0))
                        lp.x=x;lp.y=y;wm.updateViewLayout(box,lp)
                    }
                }
                MotionEvent.ACTION_UP->if(!moved)v.performClick() else {
                    x=if(x<m.widthPixels/2)dp(6) else m.widthPixels-dp(60)
                    lp.x=x;wm.updateViewLayout(box,lp)
                }
            }
            true
        }
        display(icon)
    }
    private fun expand(){
        if(app.book.wallets.isEmpty()){say("Сначала добавь счёт в SomFlow");return}
        expanded=true
        lp.gravity=Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        lp.x=0;lp.y=dp(6);lp.width=minOf(resources.displayMetrics.widthPixels-dp(10),dp(480));lp.height=-2
        pad.refresh();display(pad.view)
    }
    override fun onDestroy(){
        active=false
        if(box.isAttachedToWindow)wm.removeViewImmediate(box)
        unregisterReceiver(screen)
        super.onDestroy()
    }
}
