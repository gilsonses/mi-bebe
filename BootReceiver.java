package br.com.mibebe;
import android.content.*;
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if(!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) return;
        android.content.SharedPreferences p=c.getSharedPreferences("mibebe",0);
        if(p.getBoolean("alarm_on",false)) {
            long interval=p.getLong("alarm_interval",3*60*60*1000L);
            android.app.AlarmManager am=(android.app.AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
            Intent alarm=new Intent(c,FeedingAlarmReceiver.class);
            android.app.PendingIntent pi=android.app.PendingIntent.getBroadcast(c,100,alarm,android.app.PendingIntent.FLAG_UPDATE_CURRENT|android.app.PendingIntent.FLAG_IMMUTABLE);
            if(am!=null) am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP,System.currentTimeMillis()+interval,pi);
        }
    }
}
