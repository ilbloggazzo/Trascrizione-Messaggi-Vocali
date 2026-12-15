package it.vocaltext.app;
import android.app.*;import android.content.*;import android.media.MediaPlayer;import android.os.*;import android.widget.*;import java.io.*;import java.util.*;
final class Extras {
    static String duration(int sec){return String.format(Locale.ITALY,"%d:%02d",sec/60,sec%60);}
    // Extractive, offline: selects original sentences, never generates new facts.
    static String summary(String text){String[] sentences=text.trim().split("(?<=[.!?])\\s+");if(sentences.length<=3)return text;Set<String> stop=new HashSet<>(Arrays.asList("che","per","una","uno","sono","come","con","della","delle","questo","quello","anche","alla","dalla","del","dei","nel","non","poi","più","ciao"));Map<String,Integer> counts=new HashMap<>();for(String w:text.toLowerCase(Locale.ITALIAN).split("[^\\p{L}\\p{N}]+"))if(w.length()>3&&!stop.contains(w))counts.merge(w,1,Integer::sum);ArrayList<Integer> ids=new ArrayList<>();double[] score=new double[sentences.length];for(int i=0;i<sentences.length;i++){ids.add(i);String[] ws=sentences[i].toLowerCase(Locale.ITALIAN).split("[^\\p{L}\\p{N}]+");for(String w:ws)score[i]+=counts.getOrDefault(w,0);score[i]/=Math.sqrt(Math.max(1,ws.length));}ids.sort((a,b)->Double.compare(score[b],score[a]));ids=new ArrayList<>(ids.subList(0,Math.min(3,ids.size())));Collections.sort(ids);StringBuilder out=new StringBuilder();for(int i:ids){if(out.length()>0)out.append("\n\n");out.append(sentences[i]);}return out.toString();}
    static void vibrate(Context c){if(!Prefs.on(c,"vibrate",false))return;try{Vibrator v=(Vibrator)c.getSystemService(Context.VIBRATOR_SERVICE);if(v!=null&&v.hasVibrator())v.vibrate(VibrationEffect.createOneShot(90,VibrationEffect.DEFAULT_AMPLITUDE));}catch(Exception ignored){}}
    static class Player {
        private MediaPlayer player; private boolean preparing; private ImageButton control; private File audio;
        private LinearLayout panel;private SeekBar seek;private TextView time,phrase;private Button speedButton;private boolean dragging;private float speed=1f;
        private java.util.List<Engine.Segment> segments=java.util.Collections.emptyList();
        private final Handler handler=new Handler(Looper.getMainLooper());
        private final Runnable tick=new Runnable(){public void run(){refresh();if(player!=null&&!preparing)handler.postDelayed(this,250);}};
        LinearLayout controls(Context c){
            panel=Ui.col(c);panel.setVisibility(android.view.View.GONE);Ui.pad(c,panel,6);panel.setBackground(Ui.round(c,Ui.bg(c),12));
            LinearLayout row=new LinearLayout(c);row.setGravity(android.view.Gravity.CENTER_VERTICAL);time=Ui.text(c,"0:00 / 0:00",12,false);row.addView(time,new LinearLayout.LayoutParams(0,-2,1));
            speedButton=Ui.button(c,"1×",false,()->cycleSpeed(c));row.addView(speedButton,new LinearLayout.LayoutParams(Ui.dp(c,64),Ui.dp(c,48)));panel.addView(row);
            seek=new SeekBar(c);seek.setMax(1);seek.setContentDescription("Posizione audio");seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int v,boolean user){if(user&&player!=null&&!preparing){try{time.setText(duration(v/1000)+" / "+duration(player.getDuration()/1000));if(!dragging)player.seekTo(v,MediaPlayer.SEEK_CLOSEST);}catch(Exception ignored){}}}public void onStartTrackingTouch(SeekBar s){dragging=true;}public void onStopTrackingTouch(SeekBar s){dragging=false;try{if(player!=null&&!preparing)player.seekTo(s.getProgress(),MediaPlayer.SEEK_CLOSEST);}catch(Exception ignored){}}});panel.addView(seek);
            phrase=Ui.text(c,"",14,true);phrase.setTextColor(Ui.dark(c)?0xFF76DCC4:Ui.green());phrase.setMaxLines(3);phrase.setEllipsize(android.text.TextUtils.TruncateAt.END);phrase.setVisibility(android.view.View.GONE);panel.addView(phrase);return panel;
        }
        private void cycleSpeed(Context c){if(player==null||preparing)return;float next=speed==1f?1.5f:speed==1.5f?2f:1f;try{boolean playing=player.isPlaying();player.setPlaybackParams(player.getPlaybackParams().setSpeed(next));if(!playing)player.pause();speed=next;speedButton.setText(speed==1f?"1×":speed==1.5f?"1,5×":"2×");}catch(Exception e){Toast.makeText(c,"Velocità non supportata",0).show();}}
        private void refresh(){if(player==null||preparing||panel==null)return;try{int pos=player.getCurrentPosition(),dur=player.getDuration();if(!dragging){seek.setMax(Math.max(1,dur));seek.setProgress(pos);time.setText(duration(pos/1000)+" / "+duration(dur/1000));}String current="";for(Engine.Segment s:segments)if(pos>=s.start&&pos<s.end){current=duration((int)(s.start/1000))+" · "+s.text;break;}phrase.setVisibility(current.isEmpty()?android.view.View.GONE:android.view.View.VISIBLE);if(!current.contentEquals(phrase.getText()))phrase.setText(current);}catch(Exception ignored){}}
        void stop(){handler.removeCallbacks(tick);MediaPlayer old=player;player=null;preparing=false;audio=null;dragging=false;speed=1f;segments=java.util.Collections.emptyList();if(old!=null){try{old.release();}catch(Exception ignored){}}if(control!=null){Ui.playback(control,false);control=null;}if(panel!=null){panel.setVisibility(android.view.View.GONE);speedButton.setText("1×");phrase.setVisibility(android.view.View.GONE);}}
        void toggle(Context c,File f,ImageButton b,java.util.List<Engine.Segment> timed){
            if(player!=null&&f!=null&&f.equals(audio)){
                if(preparing)return;
                try{if(player.isPlaying()){player.pause();Ui.playback(b,false);}else{player.start();Ui.playback(b,true);}return;}catch(Exception e){stop();}
            }
            stop();if(f==null||!f.exists()){Toast.makeText(c,"Audio non disponibile",0).show();return;}
            try{player=new MediaPlayer();control=b;audio=f;segments=timed==null?java.util.Collections.emptyList():timed;preparing=true;player.setDataSource(f.getAbsolutePath());
                player.setOnCompletionListener(mp->{if(player==mp)stop();});
                player.setOnPreparedListener(mp->{if(player==mp){preparing=false;try{mp.start();Ui.playback(b,true);if(panel!=null)panel.setVisibility(android.view.View.VISIBLE);handler.removeCallbacks(tick);handler.post(tick);}catch(Exception e){stop();Toast.makeText(c,"Audio non riproducibile",0).show();}}});
                player.setOnErrorListener((mp,a,z)->{if(player==mp){stop();Toast.makeText(c,"Audio non riproducibile",0).show();}return true;});player.prepareAsync();
            }catch(Exception e){stop();Toast.makeText(c,"Audio non riproducibile",0).show();}
        }
    }
}
