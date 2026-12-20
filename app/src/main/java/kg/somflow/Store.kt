package kg.somflow

import android.app.Application
import android.content.Context
import android.database.sqlite.*
import org.json.*
import java.io.ByteArrayOutputStream

private fun JSONArray.items()=List(length()){getJSONArray(it)}
private fun arrays(rows:List<List<Any>>)=JSONArray().apply{rows.forEach{put(JSONArray(it))}}
fun Book.bytes():ByteArray=JSONObject().apply {
    put("schema",1)
    put("accounts",arrays(wallets.map{listOf(it.bank,it.name,it.kind,it.opening,it.target,it.id)}))
    put("operations",arrays(tx.map{listOf(it.type,it.n,it.from,it.to,it.cat,it.note,it.time,it.id)}))
    put("inbox",arrays(alerts.map{listOf(it.key,it.bank,it.n,it.incoming,it.time,it.link)}))
    put("limits",JSONObject(budgets))
    put("categories",JSONArray(custom))
    put("templates",arrays(templates.map{listOf(it.name,it.icon,it.type,it.n,it.from,it.to,it.cat,it.note,it.id)}))
}.toString().toByteArray()

fun decode(data:ByteArray):Book {
    val o=JSONObject(String(data,Charsets.UTF_8))
    require(o.getInt("schema")==1)
    val limits=o.getJSONObject("limits")
    val cats=o.getJSONArray("categories")
    return Book(
        o.getJSONArray("accounts").items().map{Wallet(it.getString(0),it.getString(1),it.getInt(2),it.getLong(3),it.getLong(4),it.getString(5))},
        o.getJSONArray("operations").items().map{Tx(it.getInt(0),it.getLong(1),it.getString(2),it.getString(3),it.getString(4),it.getString(5),it.getLong(6),it.getString(7))},
        o.getJSONArray("inbox").items().map{Alert(it.getString(0),it.getString(1),it.getLong(2),it.getBoolean(3),it.getLong(4),it.getString(5))},
        limits.keys().asSequence().associateWith{limits.getLong(it)},
        List(cats.length()){cats.getString(it)},
        (o.optJSONArray("templates")?:JSONArray()).items().map{
            QuickTemplate(it.getString(0),it.getString(1),it.getInt(2),it.getLong(3),it.getString(4),
                it.getString(5),it.getString(6),it.getString(7),it.getString(8))
        }
    ).checkBook()
}

// Store a versioned snapshot in bounded rows to avoid Android's cursor window limit.
class LocalDb(ctx:Context):SQLiteOpenHelper(ctx,"somflow.db",null,1){
    override fun onCreate(db:SQLiteDatabase)=db.execSQL("CREATE TABLE ledger(part INTEGER PRIMARY KEY, data BLOB NOT NULL)")
    override fun onUpgrade(db:SQLiteDatabase,old:Int,new:Int)=error("Unsupported database version")
    fun read():Book{
        val buf=ByteArrayOutputStream()
        readableDatabase.rawQuery("SELECT data FROM ledger ORDER BY part",null).use{
            while(it.moveToNext())buf.write(it.getBlob(0))
        }
        return if(buf.size()==0)Book() else decode(buf.toByteArray())
    }
    fun write(data:ByteArray){
        val db=writableDatabase
        db.beginTransaction()
        try{
            db.delete("ledger",null,null)
            for(i in data.indices step 262144){
                db.execSQL("INSERT INTO ledger VALUES (?,?)",arrayOf(i,data.copyOfRange(i,minOf(i+262144,data.size))))
            }
            db.setTransactionSuccessful()
        }finally{db.endTransaction()}
    }
}
class SomApp:Application(){
    private val db by lazy{LocalDb(this)}
    private var current:Book?=null
    val book get()=current?:db.read().also{current=it}
    var onChange:(()->Unit)?=null
    val prefs by lazy{getSharedPreferences("banks",MODE_PRIVATE)}
    // UI and service callbacks use the same main-thread ledger.
    fun change(f:(Book)->Book){
        val next=f(book).checkBook()
        val data=next.bytes()
        require(data.size<=24*1024*1024){"Достигнут лимит базы"}
        db.write(data)
        current=next
        onChange?.invoke()
    }
}
val Context.app get()=applicationContext as SomApp
