package it.vocaltext.app;
import java.util.regex.*;
final class VersionPolicy {
    static int[] parts(String s){
        Matcher m=Pattern.compile("^v?(\\d{1,4})\\.(\\d{1,4})\\.(\\d{1,4})(?:-(alpha|beta|rc)(\\d{1,4})?)?$").matcher(s);
        if(!m.matches())return null;
        String stage=m.group(4);return new int[]{Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),Integer.parseInt(m.group(3)),stage==null?3:stage.equals("rc")?2:stage.equals("beta")?1:0,m.group(5)==null?0:Integer.parseInt(m.group(5))};
    }
    static int compare(String a,String b){int[] x=parts(a),y=parts(b);if(x==null||y==null)return 0;for(int i=0;i<x.length;i++){int cmp=Integer.compare(x[i],y[i]);if(cmp!=0)return cmp;}return 0;}
}
