package it.vocaltext.app;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import org.json.*;
final class Updates {
    static final String REPO="https://github.com/ilbloggazzo/Trascrizione-Messaggi-Vocali/";
    static final String API="https://api.github.com/repos/ilbloggazzo/Trascrizione-Messaggi-Vocali/releases?per_page=30";
    static final class Release { final String name,url; Release(String n,String u){name=n;url=u;} }
    static String read(String url,int limit)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(10000);c.setRequestProperty("Accept","application/json");c.setRequestProperty("User-Agent","VocalText-Android");
        try{int status=c.getResponseCode();if(status!=200)throw new IOException("HTTP "+status);try(InputStream in=c.getInputStream();ByteArrayOutputStream o=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(o.size()+n>limit)throw new IOException("Risposta troppo grande");o.write(b,0,n);}return new String(o.toByteArray(),StandardCharsets.UTF_8);}}finally{c.disconnect();}
    }
    static Release find(String current)throws Exception{
        JSONArray releases=new JSONArray(read(API,2*1024*1024));Release best=null;
        for(int i=0;i<releases.length();i++){JSONObject rel=releases.getJSONObject(i);String tag=rel.optString("tag_name");if(rel.optBoolean("draft")||VersionPolicy.parts(tag)==null||VersionPolicy.compare(tag,current)<=0||best!=null&&VersionPolicy.compare(tag,best.name)<=0)continue;JSONArray assets=rel.optJSONArray("assets");if(assets==null)continue;
            for(int k=0;k<assets.length();k++){JSONObject a=assets.getJSONObject(k);String name=a.optString("name"),url=a.optString("browser_download_url");if(name.equals("Trascrizione-Messaggi-Vocali-"+(tag.startsWith("v")?tag.substring(1):tag)+".apk")&&a.optString("state").equals("uploaded")&&a.optLong("size")>0&&url.equals(REPO+"releases/download/"+tag+"/"+name)){best=new Release(tag,url);break;}}
        }return best;
    }
}
