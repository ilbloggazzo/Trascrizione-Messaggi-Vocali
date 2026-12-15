package it.vocaltext.app;
import android.content.Context;import android.graphics.*;import android.os.SystemClock;import android.view.View;
// Decorative activity animation, not an audio waveform measurement.
final class WaveView extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    WaveView(Context c){super(c);setContentDescription("Elaborazione audio in corso");}
    @Override protected void onDraw(Canvas c){super.onDraw(c);p.setColor(Ui.green());float t=SystemClock.uptimeMillis()/270f;float w=Ui.dp(getContext(),4),gap=Ui.dp(getContext(),5),x=getWidth()/2f-4*(w+gap),mid=getHeight()/2f;for(int i=0;i<9;i++){float h=(float)(0.25+0.65*Math.abs(Math.sin(t+i*0.68)))*getHeight()/2f;c.drawRoundRect(x,mid-h,x+w,mid+h,w/2,w/2,p);x+=w+gap;}if(isShown())postInvalidateDelayed(45);}
}
