package it.vocaltext.app;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

final class Ui {
    static int dp(Context c,float x){return (int)(x*c.getResources().getDisplayMetrics().density+.5f);}
    static boolean dark(Context c){return (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;}
    static int bg(Context c){return Color.parseColor(dark(c)?"#111A19":"#F5F8F7");}
    static int card(Context c){return Color.parseColor(dark(c)?"#202D2A":"#FFFFFF");}
    static int ink(Context c){return Color.parseColor(dark(c)?"#EAF5F2":"#17332F");}
    static int muted(Context c){return Color.parseColor(dark(c)?"#B2CDC6":"#546D67");}
    static int green(){return Color.parseColor("#087F70");}
    static GradientDrawable round(Context c,int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius));return d;}
    static TextView text(Context c,String s,int size,boolean bold){TextView t=new TextView(c);t.setText(s);t.setTextSize(size);t.setTextColor(ink(c));if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    static LinearLayout col(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);return l;}
    static void pad(Context c,View v,int x){int p=dp(c,x);v.setPadding(p,p,p,p);}
    static void gap(Context c,LinearLayout l,int n){View v=new View(c);l.addView(v,new LinearLayout.LayoutParams(1,dp(c,n)));}
    static Button button(Context c,String s,boolean primary,Runnable run){Button b=new Button(c);b.setText(s);b.setAllCaps(false);b.setTextColor(primary?Color.WHITE:ink(c));b.setTextSize(14);b.setPadding(dp(c,8),0,dp(c,8),0);b.setMinWidth(0);b.setMinimumWidth(0);b.setBackground(round(c,primary?green():card(c),14));b.setMinimumHeight(dp(c,48));b.setOnClickListener(v->run.run());return b;}
    // Consistent vector actions, minimum 48dp touch targets, accessible labels.
    static ImageButton action(Context c,int icon,String label,boolean primary,Runnable run){
        ImageButton b=new ImageButton(c); b.setScaleType(ImageView.ScaleType.CENTER); b.setPadding(0,0,0,0); b.setMinimumWidth(dp(c,48)); b.setMinimumHeight(dp(c,48)); b.setFocusable(true);
        actionIcon(b,icon,label); actionStyle(b,primary,false); b.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);run.run();}); return b;
    }
    static void actionIcon(ImageButton b,int icon,String label){b.setImageResource(icon);b.setContentDescription(label);b.setTooltipText(label);}
    static void actionStyle(ImageButton b,boolean selected,boolean danger){
        Context c=b.getContext();int fg=danger?(dark(c)?0xFFFFB4AB:0xFFB3261E):selected?(dark(c)?0xFF76DCC4:green()):ink(c);
        int base=danger?(dark(c)?0xFF53302E:0xFFFFE9E7):selected?(dark(c)?0xFF29443C:0xFFE5F5EF):(dark(c)?0xFF293A35:0xFFF0F4F2);
        int[][] states={{-android.R.attr.state_enabled}, {}}; int disabled=dark(c)?0xFF667C76:0xFFA3B0AC;
        b.setImageTintList(new android.content.res.ColorStateList(states,new int[]{disabled,fg}));
        android.graphics.drawable.StateListDrawable bg=new android.graphics.drawable.StateListDrawable();bg.addState(states[0],round(c,card(c),12));bg.addState(states[1],round(c,base,12));
        b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(dark(c)?0x33FFFFFF:0x22087F70),bg,null));b.setSelected(selected);
    }
    static HorizontalScrollView actionBar(Context c,ImageButton... buttons){
        HorizontalScrollView scroll=new HorizontalScrollView(c);scroll.setFillViewport(true);scroll.setHorizontalScrollBarEnabled(false);scroll.setClipToPadding(false);
        LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);row.setOrientation(LinearLayout.HORIZONTAL);
        for(ImageButton b:buttons){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(c,48),dp(c,48),1);lp.leftMargin=dp(c,2);lp.rightMargin=dp(c,2);row.addView(b,lp);}
        scroll.addView(row,new android.widget.FrameLayout.LayoutParams(-2,-2));return scroll;
    }
    static void copied(ImageButton b){actionIcon(b,R.drawable.ic_action_check,"Testo copiato");b.postDelayed(()->actionIcon(b,R.drawable.ic_action_copy,"Copia testo"),1000);}
    static void playback(ImageButton b,boolean playing){actionIcon(b,playing?R.drawable.ic_action_pause:R.drawable.ic_action_play,playing?"Metti in pausa":"Ascolta audio");actionStyle(b,playing,false);}
    static void copy(Context c,String s){((ClipboardManager)c.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Trascrizione",s));Toast.makeText(c,"Testo copiato",Toast.LENGTH_SHORT).show();}
    static void export(Context c,String s){Intent i=new Intent(c,MainActivity.class).setAction("it.vocaltext.EXPORT").putExtra("text",s);if(!(c instanceof android.app.Activity))i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(i);}
    static void share(Context c,String s){Intent i=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,s);Intent chooser=Intent.createChooser(i,"Condividi trascrizione");if(!(c instanceof android.app.Activity))chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(chooser);}
}
