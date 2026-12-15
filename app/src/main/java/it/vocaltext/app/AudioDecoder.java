package it.vocaltext.app;
import android.media.*;
import java.io.*;
import java.nio.*;
import java.util.Arrays;

final class AudioDecoder {
    // Safety bound for the initial build: 30 minutes at 16 kHz.
    static final int MAX=16000*60*30;
    static class Samples {
        float[] a=new float[16000*10]; int size=0;
        void add(float v)throws IOException{if(size>=MAX)throw new IOException("Audio oltre 30 minuti (limite versione di prova)");if(size==a.length)a=Arrays.copyOf(a,Math.min(MAX,a.length*2));a[size++]=v;}
    }
    static class Resampler {
        final Samples out; int rate; long index; double next; float prev;
        Resampler(Samples out,int rate){this.out=out;this.rate=rate;}
        void put(float v)throws IOException{if(index==0){out.add(v);next=rate/16000.0;}else{while(next<=index){float t=(float)(next-(index-1));out.add(prev+(v-prev)*t);next+=rate/16000.0;}}prev=v;index++;}
    }
    static float[] decode(File file,Engine.Progress progress)throws Exception{
        MediaExtractor ex=new MediaExtractor(); MediaCodec codec=null;
        try{
            ex.setDataSource(file.getAbsolutePath()); MediaFormat fmt=null;
            for(int i=0;i<ex.getTrackCount();i++){MediaFormat f=ex.getTrackFormat(i);String mime=f.getString(MediaFormat.KEY_MIME);if(mime!=null&&mime.startsWith("audio/")){fmt=f;ex.selectTrack(i);break;}}
            if(fmt==null)throw new IOException("Formato audio non riconosciuto");
            int rate=fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE),channels=fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT),encoding=AudioFormat.ENCODING_PCM_16BIT;
            codec=MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));codec.configure(fmt,null,null,0);codec.start();
            MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();boolean inDone=false,outDone=false;Samples samples=new Samples();Resampler res=new Resampler(samples,rate);long last=System.nanoTime();
            while(!outDone){Engine.checkCancelled(progress);boolean active=false;
                if(!inDone){int i=codec.dequeueInputBuffer(10000);if(i>=0){ByteBuffer b=codec.getInputBuffer(i);b.clear();int n=ex.readSampleData(b,0);if(n<0){codec.queueInputBuffer(i,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inDone=true;}else{codec.queueInputBuffer(i,0,n,ex.getSampleTime(),0);ex.advance();}active=true;}}
                int o=codec.dequeueOutputBuffer(info,10000);
                if(o==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){MediaFormat f=codec.getOutputFormat();int newRate=f.getInteger(MediaFormat.KEY_SAMPLE_RATE);channels=f.getInteger(MediaFormat.KEY_CHANNEL_COUNT);encoding=f.containsKey(MediaFormat.KEY_PCM_ENCODING)?f.getInteger(MediaFormat.KEY_PCM_ENCODING):AudioFormat.ENCODING_PCM_16BIT;if(newRate!=rate){rate=newRate;res=new Resampler(samples,rate);}active=true;}
                else if(o>=0){try{ByteBuffer b=codec.getOutputBuffer(o);if(b!=null&&info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){b.position(info.offset);b.limit(info.offset+info.size);b.order(ByteOrder.nativeOrder());int step=encoding==AudioFormat.ENCODING_PCM_FLOAT?4:2;if(encoding!=AudioFormat.ENCODING_PCM_FLOAT&&encoding!=AudioFormat.ENCODING_PCM_16BIT)throw new IOException("PCM non supportato");while(b.remaining()>=step*channels){float v=0;for(int ch=0;ch<channels;ch++)v+=step==4?b.getFloat():b.getShort()/32768f;res.put(v/channels);}}outDone=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;}finally{codec.releaseOutputBuffer(o,false);}active=true;}
                if(active)last=System.nanoTime();else if(System.nanoTime()-last>30_000_000_000L)throw new IOException("Decodifica audio bloccata");
            }
            if(samples.size==0)throw new IOException("Audio vuoto");return Arrays.copyOf(samples.a,samples.size);
        }finally{if(codec!=null){try{codec.stop();}catch(Exception ignored){}codec.release();}ex.release();}
    }
}
