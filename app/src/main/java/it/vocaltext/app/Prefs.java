package it.vocaltext.app;
import android.content.*;
final class Prefs {
    static SharedPreferences p(Context c){return c.getSharedPreferences("settings",0);}
    static boolean on(Context c,String key,boolean def){return p(c).getBoolean(key,def);}
    static int textSize(Context c){return p(c).getInt("textSize",17);}
}
