package it.vocaltext.app;
import java.util.Arrays;
final class AudioPrep {
    static float[] highPass(float[] a){
        float[] b=new float[a.length]; float prev=0,out=0;
        // 80 Hz first-order high pass, for low-frequency rumble only.
        for(int i=0;i<a.length;i++){out=0.96954f*(out+a[i]-prev);prev=a[i];b[i]=Math.max(-1,Math.min(1,out));}return b;
    }
    static final class Trim {final float[] samples;final int offset;Trim(float[] s,int o){samples=s;offset=o;}}
    static Trim trimWithOffset(float[] a){
        int block=320, first=-1,last=-1; final float threshold=0.001f;
        for(int i=0;i<a.length;i+=block){float peak=0;for(int k=i;k<Math.min(i+block,a.length);k++)peak=Math.max(peak,Math.abs(a[k]));if(peak>=threshold){if(first<0)first=i;last=Math.min(i+block,a.length);}}
        if(first<0)return new Trim(a,0); // Do not assume very quiet audio contains no speech.
        int start=Math.max(0,first-4800),end=Math.min(a.length,last+4800);
        if(a.length-(end-start)<8000 || end-start<8000)return new Trim(a,0);
        return new Trim(Arrays.copyOfRange(a,start,end),start);
    }
}
