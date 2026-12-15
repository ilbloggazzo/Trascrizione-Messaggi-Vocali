package it.vocaltext.app;
import android.app.*;import android.content.*;import android.media.MediaPlayer;import android.os.*;import android.widget.*;import java.io.*;import java.util.*;
final class Extras {
    static String duration(int sec){return String.format(Locale.ITALY,"%d:%02d",sec/60,sec%60);}
    // Extractive, offline: selects original sentences, never generates new facts.
    static String summary(String text){String[] sentences=text.trim().split("(?<=[.!?])\\s+");if(sentences.length<=3)return text;Set<String> stop=new HashSet<>(Arrays.asList("che","per","una","uno","sono","come","con","della","delle","questo","quello","anche","alla","dalla","del","dei","nel","non","poi","più","ciao"));Map<String,Integer> counts=new HashMap<>();for(String w:text.toLowerCase(Locale.ITALIAN).split("[^\\p{L}\\p{N}]+"))if(w.length()>3&&!stop.contains(w))counts.merge(w,1,Integer::sum);ArrayList<Integer> ids=new ArrayList<>();double[] score=new double[sentences.length];for(int i=0;i<sentences.length;i++){ids.add(i);String[] ws=sentences[i].toLowerCase(Locale.ITALIAN).split("[^\\p{L}\\p{N}]+");for(String w:ws)score[i]+=counts.getOrDefault(w,0);score[i]/=Math.sqrt(Math.max(1,ws.length));}ids.sort((a,b)->Double.compare(score[b],score[a]));ids=new ArrayList<>(ids.subList(0,Math.min(3,ids.size())));Collections.sort(ids);StringBuilder out=new StringBuilder();for(int i:ids){if(out.length()>0)out.append("\n\n");out.append(sentences[i]);}return out.toString();}
    static void vibrate(Context c){if(!Prefs.on(c,"vibrate",false))return;try{Vibrator v=(Vibrator)c.getSystemService(Context.VIBRATOR_SERVICE);if(v!=null&&v.hasVibrator())v.vibrate(VibrationEffect.createOneShot(90,VibrationEffect.DEFAULT_AMPLITUDE));}catch(Exception ignored){}}
    static class Player {
        private MediaPlayer player; private boolean preparing; private ImageButton control; private File audio;
        void stop(){MediaPlayer old=player;player=null;preparing=false;audio=null;if(old!=null){try{old.release();}catch(Exception ignored){}}if(control!=null){Ui.playback(control,false);control=null;}}
        void toggle(Context c,File f,ImageButton b){
            if(player!=null&&f!=null&&f.equals(audio)){
                if(preparing)return;
                try{if(player.isPlaying()){player.pause();Ui.playback(b,false);}else{player.start();Ui.playback(b,true);}return;}catch(Exception e){stop();}
            }
            stop();if(f==null||!f.exists()){Toast.makeText(c,"Audio non disponibile",0).show();return;}
            try{player=new MediaPlayer();control=b;audio=f;preparing=true;player.setDataSource(f.getAbsolutePath());
                player.setOnCompletionListener(mp->{if(player==mp)stop();});
                player.setOnPreparedListener(mp->{if(player==mp){preparing=false;try{mp.start();Ui.playback(b,true);}catch(Exception e){stop();Toast.makeText(c,"Audio non riproducibile",0).show();}}});
                player.setOnErrorListener((mp,a,z)->{if(player==mp){stop();Toast.makeText(c,"Audio non riproducibile",0).show();}return true;});player.prepareAsync();
            }catch(Exception e){stop();Toast.makeText(c,"Audio non riproducibile",0).show();}
        }
    }
}
