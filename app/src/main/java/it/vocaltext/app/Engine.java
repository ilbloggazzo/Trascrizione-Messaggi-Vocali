package it.vocaltext.app;
import android.content.Context;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.*;

final class Engine {
    enum Model {
        TINY_Q("Rapida ottimizzata", "tiny-q5_1",32152673L,"818710568da3ca15689e31a743197b520007872ff9576237bda97bd1b469c3d7"),
        BASE_Q("Bilanciata ottimizzata", "base-q5_1",59707625L,"422f1ae452ade6f30a004d7e5c6a43195e4433bc370bf23fac9cc591f01a8898"),
        SMALL_Q("Alta precisione ottimizzata", "small-q5_1",190085487L,"ae85e4a935d7a567bd102fe55afc16bb595bdb618e11b2fc7591bc08120411bb"),
        TINY("Rapida (originale)", "tiny", 77691713L,"be07e048e1e599ad46341c8d2a135645097a538221678b7acdd1b1919c6e1b21"),
        BASE("Bilanciata (originale)", "base",147951465L,"60ed5bc3dd14eea856493d334349b405782ddcaf0028d4b5df4088345fba2efe"),
        SMALL("Massima precisione (originale)", "small",487601967L,"1be3a9b2063867b937e64e2ec7483364a79917e157fa98c5d94b5c1fffea987b");
        final String label,key,sha; final long size;
        Model(String l,String k,long s,String h){label=l;key=k;size=s;sha=h;}
        String description(){return label+" · "+Math.round(size/1000000.0)+" MB";}
    }
    interface Progress { void update(String text); default void partial(String text){} default void percent(int p){} default void estimate(String eta){} default boolean cancelled(){return false;} }
    static final class Segment {final long start,end;final String text;Segment(long a,long b,String t){start=a;end=b;text=t;}}
    static final class Result {final String text;final int seconds;final java.util.List<Segment> segments;Result(String t,int s,java.util.List<Segment> seg){text=t;seconds=s;segments=java.util.Collections.unmodifiableList(new java.util.ArrayList<>(seg));}}
    static File model(Context c,Model m){return new File(c.getFilesDir(),"ggml-"+m.key+".bin");}
    static boolean ready(Context c,Model m){return model(c,m).length()==m.size;}
    static Model selected(Context c){try{return Model.valueOf(Prefs.p(c).getString("model",ready(c,Model.BASE)?"BASE":"BASE_Q"));}catch(Exception e){return Model.BASE_Q;}}
    static synchronized void download(Context c,Model m, Progress progress) throws Exception {
        if(ready(c,m))return;
        File dst=model(c,m),part=new File(c.getFilesDir(),"ggml-"+m.key+".part");
        if(c.getFilesDir().getUsableSpace()<m.size+20_000_000L)throw new IOException("Spazio insufficiente per il modello");
        HttpURLConnection conn=(HttpURLConnection)new URL("https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-"+m.key+".bin").openConnection();
        conn.setConnectTimeout(20000);conn.setReadTimeout(30000);
        MessageDigest sha=MessageDigest.getInstance("SHA-256");
        try {
            if(conn.getResponseCode()!=200)throw new IOException("Download non disponibile: HTTP "+conn.getResponseCode());
            try(InputStream in=conn.getInputStream();FileOutputStream out=new FileOutputStream(part)){
                byte[] b=new byte[65536];long count=0;int n,last=-1;
                while((n=in.read(b))!=-1){count+=n;if(count>m.size)throw new IOException("Dimensione modello non valida");out.write(b,0,n);sha.update(b,0,n);int pct=(int)(count*100/m.size);if(pct!=last){last=pct;progress.percent(pct);progress.update("Download modello… "+pct+"%");}}
                if(count!=m.size)throw new IOException("Download incompleto");
            }
            StringBuilder hex=new StringBuilder();for(byte b:sha.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));
            if(!m.sha.equals(hex.toString()))throw new IOException("Controllo integrità del modello fallito");
            if(dst.exists()&&!dst.delete())throw new IOException("Impossibile sostituire il modello");if(!part.renameTo(dst))throw new IOException("Impossibile salvare il modello");
        }finally{conn.disconnect();part.delete();}
    }
    // Only one transcription at a time; free the native model after 60s idle.
    private static final ScheduledExecutorService CACHE = Executors.newSingleThreadScheduledExecutor(r -> { Thread t = new Thread(r,"whisper-cache"); t.setDaemon(true); return t; });
    private static ScheduledFuture<?> release;
    private static long cacheGeneration;
    private static void scheduleRelease() {
        final long g=++cacheGeneration;
        release=CACHE.schedule(()->{synchronized(Engine.class){if(g==cacheGeneration)clearNativeCache();}},60,TimeUnit.SECONDS);
    }
    static final class NativeProgress {
        final Progress p; final boolean shortContext; final java.util.ArrayList<Segment> segments=new java.util.ArrayList<>(); final long started=android.os.SystemClock.elapsedRealtime(); long readyAt; NativeProgress(Progress p,boolean shortContext){this.p=p;this.shortContext=shortContext;}
        public boolean isCancelled(){return p.cancelled();}
        public void onReady(){readyAt=android.os.SystemClock.elapsedRealtime();p.update(shortContext?"Trascrizione rapida in italiano…":"Trascrizione in italiano…");p.percent(0);p.estimate("");}
        public void onProgress(int n){int v=Math.max(0,Math.min(99,n));p.percent(v);p.estimate(SmartPolicy.eta(SmartPolicy.remaining(android.os.SystemClock.elapsedRealtime()-readyAt,v)));}
        public void onPartial(byte[] b){p.partial(new String(b,StandardCharsets.UTF_8).trim());}
        public void onSegment(long start,long end,byte[] b){String s=new String(b,StandardCharsets.UTF_8).trim();if(start>=0&&end>start&&!s.isEmpty())segments.add(new Segment(start,end,s));}
    }
    static boolean gpuAvailable(){try{System.loadLibrary("vocaltext");return hasVulkan();}catch(LinkageError e){return false;}}
    static boolean gpuCompatible(Context c){return gpuAvailable()&&android.os.Build.VERSION.SDK_INT>=31&&c.getPackageManager().hasSystemFeature(android.content.pm.PackageManager.FEATURE_VULKAN_HARDWARE_VERSION,(1<<22)|(2<<12));}
    private static int rank(Model m){return (m==Model.TINY||m==Model.TINY_Q)?0:(m==Model.BASE||m==Model.BASE_Q)?1:2;}
    static Model smart(Context c,Model chosen,int seconds,boolean gpu){
        if(!Prefs.on(c,"smartModel",false))return chosen;
        android.app.ActivityManager am=(android.app.ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE);
        int target=SmartPolicy.choose(rank(chosen),seconds,am!=null&&am.isLowRamDevice(),gpu);
        Model[] q={Model.TINY_Q,Model.BASE_Q,Model.SMALL_Q},original={Model.TINY,Model.BASE,Model.SMALL};
        for(int i=target;i>=0;i--){if(ready(c,q[i]))return q[i];if(ready(c,original[i]))return original[i];}
        return chosen;
    }
    static Model jobModel(Context c){Model m=selected(c);if(ready(c,m)||!Prefs.on(c,"smartModel",false))return m;return smart(c,m,1,false);}
    static String diagnostics(Context c){return Prefs.p(c).getString("perfLast","Nessuna misura disponibile. Trascrivi un audio per iniziare.");}
    private static long now(){return android.os.SystemClock.elapsedRealtime();}
    private static String ms(long n){return String.format(Locale.ITALIAN,"%.2f s",n/1000.0);}
    static synchronized Result transcribe(Context c,File f,Model m,Progress p) throws Exception {
        if(!ready(c,m))throw new IOException("Scarica prima il modello selezionato");
        long start=now();p.update("Preparazione dell’audio…");p.percent(-1);checkCancelled(p);float[] audio=AudioDecoder.decode(f,p);checkCancelled(p);
        int original=audio.length; if(original==0)throw new IOException("Audio vuoto");
        if(Prefs.on(c,"noiseFilter",false))audio=AudioPrep.highPass(audio);
        int trimOffset=0;if(Prefs.on(c,"trimSilence",false)){AudioPrep.Trim trimmed=AudioPrep.trimWithOffset(audio);audio=trimmed.samples;trimOffset=trimmed.offset;}
        float peak=0;for(float v:audio)peak=Math.max(peak,Math.abs(v));
        if(peak>0.001f&&peak<0.25f){float gain=Math.min(4f,0.65f/peak);for(int i=0;i<audio.length;i++)audio[i]*=gain;}
        long preparation=now()-start;
        p.update("Preparazione modello…");p.percent(-1);System.loadLibrary("vocaltext");
        if(Prefs.on(c,"gpuInFlight",false)){Prefs.p(c).edit().putBoolean("gpuInFlight",false).putBoolean("gpuExperimental",false).commit();}
        boolean turbo=Prefs.on(c,"turbo",true),gpu=Prefs.on(c,"gpuExperimental",false)&&gpuCompatible(c);
        Model requested=m;m=smart(c,m,Math.max(1,Math.round(original/16000f)),gpu);p.update("Modello: "+m.label);
        int cores=Math.max(1,Math.min(8,Runtime.getRuntime().availableProcessors()));
        int threads=Math.min(turbo?6:4,cores);
        String tuneKey="tunedThreads_"+m.name()+"_"+turbo;
        if(turbo&&!gpu)threads=Math.max(1,Math.min(cores,Prefs.p(c).getInt(tuneKey,threads)));
        int beam=(m==Model.TINY||m==Model.TINY_Q)?1:((m==Model.SMALL||m==Model.BASE)?(turbo?3:5):(turbo?2:5));
        String words=Prefs.p(c).getString("dictionary","").trim().replace('\n',',');
        byte[] prompt=words.getBytes(StandardCharsets.UTF_8);
        boolean benchmark=Prefs.on(c,"benchmarkNext",false)&&original<=30*16000&&!gpu&&turbo;
        if(benchmark)Prefs.p(c).edit().putBoolean("benchmarkNext",false).apply();
        ++cacheGeneration;if(release!=null)release.cancel(false);
        byte[] bytes; boolean shortContext=turbo&&Prefs.on(c,"shortContext",true)&&audio.length<=20*16000;
        long load=0,inference=0;StringBuilder notes=new StringBuilder();java.util.ArrayList<Segment> segments=new java.util.ArrayList<>();
        if(gpu)Prefs.p(c).edit().putBoolean("gpuInFlight",true).commit();
        try {
            NativeProgress np=new NativeProgress(p,shortContext);
            bytes=checkedNative(model(c,m).getAbsolutePath(),audio,threads,beam,shortContext,gpu,prompt,np);
            long end=now();load+=np.readyAt==0?end-np.started:np.readyAt-np.started;inference+=np.readyAt==0?0:end-np.readyAt;
            if(gpu&&bytes==null){gpu=false;Prefs.p(c).edit().putBoolean("gpuExperimental",false).apply();notes.append("GPU: errore, ritorno alla CPU.\n");p.partial("");p.update("GPU non disponibile, riprovo con CPU…");p.percent(-1);np=new NativeProgress(p,shortContext);bytes=checkedNative(model(c,m).getAbsolutePath(),audio,threads,beam,shortContext,false,prompt,np);end=now();load+=np.readyAt==0?end-np.started:np.readyAt-np.started;inference+=np.readyAt==0?0:end-np.readyAt;}
            if(shortContext&&(bytes==null||new String(bytes,StandardCharsets.UTF_8).trim().isEmpty())){
                notes.append("Ripetizione con contesto standard.\n");p.partial("");p.update("Verifica con precisione originale…");p.percent(-1);
                shortContext=false;np=new NativeProgress(p,false);bytes=checkedNative(model(c,m).getAbsolutePath(),audio,threads,beam,false,gpu,prompt,np);end=now();load+=np.readyAt==0?end-np.started:np.readyAt-np.started;inference+=np.readyAt==0?0:end-np.readyAt;
            }
            if(gpu&&bytes==null){gpu=false;Prefs.p(c).edit().putBoolean("gpuExperimental",false).apply();notes.append("GPU: errore con contesto standard, ritorno alla CPU.\n");p.partial("");p.update("GPU non disponibile, riprovo con CPU…");p.percent(-1);np=new NativeProgress(p,false);bytes=checkedNative(model(c,m).getAbsolutePath(),audio,threads,beam,false,false,prompt,np);end=now();load+=np.readyAt==0?end-np.started:np.readyAt-np.started;inference+=np.readyAt==0?0:end-np.readyAt;}
            if(bytes!=null){long offset=trimOffset*1000L/16000,max=original*1000L/16000;for(Segment seg:np.segments){long a=Math.min(max,seg.start+offset),b=Math.min(max,seg.end+offset);if(b>a)segments.add(new Segment(a,b,seg.text));}}
            // Retain original transcription. Compare thread settings only if the resulting text agrees.
            if(benchmark&&bytes!=null&&bytes.length>0){
                String baseline=new String(bytes,StandardCharsets.UTF_8).trim();
                int best=threads;long bestMs=Long.MAX_VALUE;StringBuilder trials=new StringBuilder();
                java.util.LinkedHashSet<Integer> candidates=new java.util.LinkedHashSet<>();candidates.add(Math.min(4,cores));candidates.add(Math.min(6,cores));candidates.add(cores);
                int k=0;for(int t:candidates){final int step=++k;String stage="Benchmark "+step+"/"+candidates.size()+" · "+t+" thread";p.update(stage);p.percent(-1);
                    NativeProgress bp=new NativeProgress(new Progress(){public void update(String s){p.update(stage);}public void percent(int v){p.percent(v);} public boolean cancelled(){return p.cancelled();} },shortContext);
                    byte[] test=checkedNative(model(c,m).getAbsolutePath(),audio,t,beam,shortContext,false,prompt,bp);long finish=now();long took=bp.readyAt==0?Long.MAX_VALUE:finish-bp.readyAt;boolean same=test!=null&&baseline.equals(new String(test,StandardCharsets.UTF_8).trim());
                    trials.append(t).append(" thread: ").append(took==Long.MAX_VALUE?"errore":ms(took)).append(same?" · testo uguale":" · escluso").append('\n');
                    if(same&&took<bestMs){bestMs=took;best=t;}
                }
                if(bestMs!=Long.MAX_VALUE)Prefs.p(c).edit().putInt(tuneKey,best).apply();
                notes.append("Benchmark (indicativo):\n").append(trials).append("Thread scelti per i prossimi audio: ").append(best).append('\n');
                p.partial(baseline);
            }
        } finally {if(Prefs.on(c,"gpuInFlight",false))Prefs.p(c).edit().putBoolean("gpuInFlight",false).commit();scheduleRelease();}
        String report="Modello: "+m.key+(requested!=m?" (scelto automaticamente)":"")+"\nBackend richiesto: "+(gpu?"Vulkan sperimentale (CPU possibile)":"CPU")+"\nThread: "+threads+" · beam: "+beam+"\nAudio originale: "+ms(original*1000L/16000)+"\nAudio analizzato: "+ms(audio.length*1000L/16000)+"\nPreparazione: "+ms(preparation)+"\nCaricamento modello / setup: "+ms(load)+"\nInferenza (escluso benchmark): "+ms(inference)+"\nTotale: "+ms(now()-start)+"\nContesto breve: "+(shortContext?"sì":"no")+"\n"+notes;
        Prefs.p(c).edit().putString("perfLast",report).apply();android.util.Log.i("VocalTextPerf",report);
        if(bytes==null)throw new IOException("Il motore non ha completato la trascrizione");
        checkCancelled(p);String text=new String(bytes,StandardCharsets.UTF_8).trim();p.percent(100);
        return new Result(text.isEmpty()?"Nessun parlato riconosciuto.":text,Math.max(1,Math.round(original/16000f)),segments);
    }
    static void checkCancelled(Progress p){if(p.cancelled())throw new java.util.concurrent.CancellationException("Trascrizione annullata");}
    private static byte[] checkedNative(String model,float[] audio,int threads,int beam,boolean shortContext,boolean gpu,byte[] prompt,NativeProgress progress){checkCancelled(progress.p);byte[] result=transcribeNative(model,audio,threads,beam,shortContext,gpu,prompt,progress);checkCancelled(progress.p);return result;}
    private static native byte[] transcribeNative(String model,float[] audio,int threads,int beam,boolean shortContext,boolean gpu,byte[] prompt,NativeProgress progress);
    private static native boolean hasVulkan();
    private static native void clearNativeCache();
}
