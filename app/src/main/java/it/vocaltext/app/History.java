package it.vocaltext.app;
import android.content.Context;
import org.json.*;
import java.util.*;
final class History {
    static final class Item { final String id,text;final long time;final int seconds;Item(String i,String t,long d,int s){id=i;text=t;time=d;seconds=s;} }
    static synchronized ArrayList<Item> all(Context c){ArrayList<Item> list=new ArrayList<>();try{JSONArray a=new JSONArray(c.getSharedPreferences("history",0).getString("items","[]"));for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);list.add(new Item(x.getString("id"),x.getString("text"),x.getLong("time"),x.getInt("seconds")));}}catch(JSONException ignored){}int days=Prefs.p(c).getInt("historyDays",0);if(list.removeIf(i->SmartText.expired(i.time,days,System.currentTimeMillis())))write(c,list);return list;}
    static synchronized String save(Context c,Engine.Result r){if(!Prefs.on(c,"history",false))return null;ArrayList<Item> a=all(c);String id=UUID.randomUUID().toString();a.add(0,new Item(id,r.text,System.currentTimeMillis(),r.seconds));if(a.size()>200)a.subList(200,a.size()).clear();write(c,a);return id;}
    static synchronized void update(Context c,String id,String text){ArrayList<Item>a=all(c);for(int i=0;i<a.size();i++){Item x=a.get(i);if(x.id.equals(id)){a.set(i,new Item(x.id,text,x.time,x.seconds));write(c,a);return;}}}
    static synchronized void remove(Context c,String id){ArrayList<Item>a=all(c);a.removeIf(i->i.id.equals(id));write(c,a);}
    static synchronized void clear(Context c){write(c,new ArrayList<>());}
    private static void write(Context c,ArrayList<Item> a){JSONArray out=new JSONArray();for(Item i:a){try{JSONObject o=new JSONObject();o.put("id",i.id);o.put("text",i.text);o.put("time",i.time);o.put("seconds",i.seconds);out.put(o);}catch(JSONException ignored){}}c.getSharedPreferences("history",0).edit().putString("items",out.toString()).apply();}
}
