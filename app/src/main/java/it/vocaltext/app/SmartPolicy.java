package it.vocaltext.app;
final class SmartPolicy {
    // Never download or substitute a larger model than the user's selected ceiling.
    // 0=Tiny, 1=Base, 2=Small. Use a conservative threshold for low RAM.
    static int choose(int ceiling,int seconds,boolean lowRam,boolean gpu){
        int target=lowRam?0:seconds>120?0:seconds>20?1:ceiling;
        if(gpu&&!lowRam)target=seconds>180?1:ceiling;
        return Math.max(0,Math.min(ceiling,target));
    }
    static long remaining(long elapsed,int percent){
        if(elapsed<2000||percent<10||percent>=99)return -1;
        long estimate=Math.round((elapsed/1000.0)*(100-percent)/percent);
        return Math.max(1,Math.min(86400,estimate));
    }
    static String eta(long seconds){return seconds<0?"":seconds<60?" · circa "+seconds+" s":" · circa "+((seconds+59)/60)+" min";}
}
