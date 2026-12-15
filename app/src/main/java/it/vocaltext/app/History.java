package it.vocaltext.app;
import android.content.Context;
import org.json.*;
import java.util.*;
final class History {
    static final class Item { final String id,text;final long time;final int seconds;Item(String i,String t,long d,int s){id=i;text=t;time=d;seconds=s;} }
    static synchronized ArrayList<Item> all(Context c){ArrayList<Item> list=new ArrayList<>();try{JSONArray a=new JSONArray(c.getSharedPreferences("history",0).getString("items","[]"));for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);list.add(new Item(x.getString("id"),x.getString("text"),x.getLong("time"),x.getInt("seconds")));}}catch(JSONException ignored){}return list;}
    static synchronized void save(Context c,Engine.Result r){if(!Prefs.on(c,"history",false))return;ArrayList<Item> a=all(c);a.add(0,new Item(UUID.randomUUID().toString(),r.text,System.currentTimeMillis(),r.seconds));if(a.size()>200)a.subList(200,a.size()).clear();write(c,a);}
    static synchronized void remove(Context c,String id){ArrayList<Item>a=all(c);a.removeIf(i->i.id.equals(id));write(c,a);}
    static synchronized void clear(Context c){write(c,new ArrayList<>());}
    private static void write(Context c,ArrayList<Item> a){JSONArray out=new JSONArray();for(Item i:a){try{JSONObject o=new JSONObject();o.put("id",i.id);o.put("text",i.text);o.put("time",i.time);o.put("seconds",i.seconds);out.put(o);}catch(JSONException ignored){}}c.getSharedPreferences("history",0).edit().putString("items",out.toString()).apply();}
}
