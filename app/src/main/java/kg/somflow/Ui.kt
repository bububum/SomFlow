package kg.somflow

import android.content.Context
import android.view.*
import android.widget.*
import android.graphics.*
import android.graphics.drawable.*
import android.text.*
import kotlin.math.roundToInt

val bg=Color.rgb(16,20,25)
val card=Color.rgb(28,34,42)
val keyColor=Color.rgb(41,50,62)
val mint=Color.rgb(115,244,195)
val lilac=Color.rgb(185,171,255)
val coral=Color.rgb(255,149,127)
val pale=Color.rgb(163,177,192)
val ink=Color.rgb(13,48,39)
val white=Color.rgb(244,248,253)
val palette=listOf(mint,lilac,coral,0xff84cafe.toInt(),0xfff3d472.toInt(),0xffffa3cf.toInt())
fun Context.dp(n:Int)=(n*resources.displayMetrics.density).roundToInt()
fun Context.say(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
fun Context.attempt(action:()->Unit){
    try{action()}catch(e:IllegalArgumentException){say(e.message?:"Проверь данные")}
    catch(e:Exception){say("Не удалось выполнить действие. Проверь данные и разрешения.")}
}
fun Context.round(color:Int,r:Int=16)=GradientDrawable().apply{setColor(color);cornerRadius=dp(r).toFloat()}
fun View.pad(x:Int,y:Int=x){setPadding(context.dp(x),context.dp(y),context.dp(x),context.dp(y))}
fun View.tap(f:()->Unit){
    isFocusable=true
    setOnClickListener{context.attempt(f)}
    foreground=RippleDrawable(android.content.res.ColorStateList.valueOf(0x25ffffff),null,context.round(white))
}
fun LinearLayout.put(v:View,weight:Int=0,h:Int=-2,gap:Int=0,w:Int=if(orientation==LinearLayout.HORIZONTAL)-2 else -1){
    val horizontal=orientation==LinearLayout.HORIZONTAL
    val p=LinearLayout.LayoutParams(if(horizontal&&weight>0)0 else if(w>0)context.dp(w) else w,
        if(!horizontal&&weight>0)0 else if(h>0)context.dp(h) else h,weight.toFloat())
    if(horizontal)p.marginStart=context.dp(gap) else p.topMargin=context.dp(gap)
    addView(v,p)
}
fun Context.col(color:Int=0,r:Int=18)=LinearLayout(this).apply{
    orientation=LinearLayout.VERTICAL
    if(color!=0)background=round(color,r)
}
fun Context.row()=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;orientation=LinearLayout.HORIZONTAL}
fun Context.txt(s:String,size:Int=15,c:Int=white,bold:Boolean=false,center:Boolean=false)=TextView(this).apply{
    text=s;textSize=size.toFloat();setTextColor(c)
    if(bold)typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
    gravity=if(center)Gravity.CENTER else Gravity.CENTER_VERTICAL
    includeFontPadding=false
}
fun Context.chip(s:String,action:()->Unit,color:Int=keyColor,tc:Int=white,size:Int=14)=txt(s,size,tc,true,true).apply{
    pad(9,9);minHeight=dp(42);background=round(color,13);tap(action)
}
fun Context.primary(s:String,action:()->Unit)=chip(s,action,mint,ink,15)
fun Context.field(hintText:String,value:String="",number:Boolean=false)=EditText(this).apply{
    setText(value);hint=hintText;setTextColor(white);setHintTextColor(pale);textSize=16f;setSingleLine()
    pad(13,12);background=round(keyColor,13)
    if(number)inputType=InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
    filters=arrayOf(InputFilter.LengthFilter(if(number)13 else 100))
}
fun Context.scroll(child:View)=ScrollView(this).apply{isVerticalScrollBarEnabled=false;addView(child)}
fun Context.line(title:String,sub:String="",right:String="",color:Int=white,click:(()->Unit)?=null):LinearLayout{
    val l=row();l.pad(12,13)
    val a=col();a.put(txt(title,15,white,true))
    if(sub.isNotEmpty())a.put(txt(sub,12,pale),gap=4)
    l.put(a,1)
    if(right.isNotEmpty())l.put(txt(right,14,color,true).apply{maxWidth=dp(142);gravity=Gravity.END},gap=7)
    if(click!=null)l.tap(click)
    return l
}
fun Context.tabs(labels:List<String>,choice:Int,click:(Int)->Unit)=row().apply{
    labels.forEachIndexed{i,s->put(chip(s,{click(i)},if(i==choice)ink else card,if(i==choice)mint else pale,13),1,gap=if(i>0)4 else 0)}
}
fun Context.hero():LinearLayout=col().apply{
    background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(0xff205046.toInt(),0xff122928.toInt())).apply{cornerRadius=dp(25).toFloat()}
    pad(19,18)
}
class Ring(ctx:Context,val parts:List<Long>):View(ctx){
    override fun onDraw(c:Canvas){
        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeWidth=context.dp(12).toFloat()}
        val r=(minOf(width,height)-p.strokeWidth)/2
        val rect=RectF(width/2f-r,height/2f-r,width/2f+r,height/2f+r)
        var start=-90f
        parts.forEachIndexed{i,n->
            val size=360f*n/parts.sum().coerceAtLeast(1)
            p.color=palette[i%palette.size]
            c.drawArc(rect,start,(size-if(parts.size==1)0f else 2f).coerceAtLeast(.5f),false,p)
            start+=size
        }
        p.style=Paint.Style.FILL;p.textAlign=Paint.Align.CENTER;p.color=white;p.textSize=context.dp(16).toFloat()
        c.drawText(parts.size.toString(),width/2f,height/2f+2,p)
        p.color=pale;p.textSize=context.dp(10).toFloat()
        c.drawText("категорий",width/2f,height/2f+context.dp(15),p)
    }
}
