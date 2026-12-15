package it.vocaltext.app;
public class TestPolicies {
 static void eq(long a,long b){if(a!=b)throw new AssertionError(a+" != "+b);}
 static void yes(boolean v){if(!v)throw new AssertionError();}
 public static void main(String[] args){
  eq(SmartPolicy.choose(2,12,false,false),2);eq(SmartPolicy.choose(2,60,false,false),1);eq(SmartPolicy.choose(2,121,false,false),0);eq(SmartPolicy.choose(1,12,true,true),0);eq(SmartPolicy.choose(0,12,false,true),0);eq(SmartPolicy.choose(2,60,false,true),2);eq(SmartPolicy.choose(2,181,false,true),1);
  eq(SmartPolicy.remaining(1000,30),-1);eq(SmartPolicy.remaining(5000,0),-1);eq(SmartPolicy.remaining(20000,50),20);eq(SmartPolicy.remaining(10000,100),-1);eq(SmartPolicy.remaining(5000,10),45);yes(SmartPolicy.eta(-1).isEmpty());
  yes(VersionPolicy.compare("v1.3.0-beta01","1.2.1-beta01")>0);yes(VersionPolicy.compare("v1.3.0-beta02","1.3.0-beta01")>0);yes(VersionPolicy.compare("v1.3.0","1.3.0-rc02")>0);yes(VersionPolicy.compare("v1.3.0-beta01","1.3.0")<0);yes(VersionPolicy.parts("garbage")==null);eq(VersionPolicy.compare("v1.3.0-beta01","1.3.0-beta01"),0);
  float[] audio=new float[64000];for(int i=16000;i<32000;i++)audio[i]=.1f;AudioPrep.Trim trimmed=AudioPrep.trimWithOffset(audio);yes(trimmed.offset>0);yes(trimmed.samples.length<audio.length);yes(trimmed.samples[16000-trimmed.offset]>.01f);eq(AudioPrep.trimWithOffset(new float[16000]).offset,0);
  System.out.println("Passed 22 policy/trim assertions");
 }
}
