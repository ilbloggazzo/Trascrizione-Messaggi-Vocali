package it.vocaltext.app;
import android.app.*;import android.content.*;import android.content.pm.PackageManager;import android.os.Build;
final class Completion {
    static final String CHANNEL="transcription_done";
    static void notify(Context c,int count){
        if(count<1||!Prefs.on(c,"notifyDone",false))return;
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
        try{NotificationManager nm=c.getSystemService(NotificationManager.class);if(!nm.areNotificationsEnabled())return;nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Trascrizioni completate",NotificationManager.IMPORTANCE_DEFAULT));
            PendingIntent open=PendingIntent.getActivity(c,32,new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_vocal).setContentTitle("Trascrizione completata").setContentText(count==1?"Il vocale è pronto":"Vocali pronti: "+count).setContentIntent(open).setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true).build();nm.notify(32,n);
        }catch(RuntimeException ignored){}
    }
}
