package br.com.mibebe;
import android.content.*;
public class FeedingAlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        MainActivity.notify(context,"Hora da mamadeira 🍼","Está na hora de conferir a próxima mamadeira do bebê.");
        android.content.SharedPreferences p=context.getSharedPreferences("mibebe",0);
        if(p.getBoolean("alarm_on",false)) {
            long interval=p.getLong("alarm_interval",3*60*60*1000L);
            android.app.AlarmManager am=(android.app.AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
            Intent i=new Intent(context,FeedingAlarmReceiver.class);
            android.app.PendingIntent pi=android.app.PendingIntent.getBroadcast(context,100,i,android.app.PendingIntent.FLAG_UPDATE_CURRENT|android.app.PendingIntent.FLAG_IMMUTABLE);
            if(am!=null) am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP,System.currentTimeMillis()+interval,pi);
        }
    }
}
