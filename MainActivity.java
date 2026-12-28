package br.com.mibebe;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private static final String PREF = "mibebe";
    private LinearLayout page, recordsBox;
    private EditText mlInput;
    private TextView sleepStatus;
    private boolean sleeping = false;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(137, 190, 224));
        getWindow().setNavigationBarColor(Color.rgb(137, 190, 224));
        createChannel();
        askNotificationPermission();
        buildScreen();
        refreshRecords();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(28, 24, 28, 28); page.setBackgroundColor(Color.rgb(239,248,255));
        scroll.addView(page); setContentView(scroll);

        TextView title = new TextView(this); title.setText("🍼 Mi Bebê"); title.setTextSize(30);
        title.setTextColor(Color.rgb(45,105,150)); title.setGravity(Gravity.CENTER); title.setPadding(0,8,0,20); page.addView(title);

        addLabel("Registrar mamadeira");
        mlInput = new EditText(this); mlInput.setSingleLine(true); mlInput.setHint("Quantidade em ml");
        mlInput.setInputType(2); page.addView(mlInput);
        addButton("Salvar mamadeira", v -> saveFeeding());

        addLabel("Lembrete de mamadeira");
        addButton("Lembrar a cada 3 horas", v -> { schedule(3 * 60 * 60 * 1000L); Toast.makeText(this,"Lembrete ativado: a cada 3 horas.",Toast.LENGTH_LONG).show(); });
        addButton("Testar som e notificação", v -> showNotification("Teste do Mi Bebê", "O teste do lembrete está funcionando."));
        addButton("Cancelar lembrete", v -> { cancelAlarm(); Toast.makeText(this,"Lembrete cancelado.",Toast.LENGTH_SHORT).show(); });

        addLabel("Sono do bebê");
        sleepStatus = new TextView(this); sleepStatus.setText("Sono não iniciado"); sleepStatus.setTextSize(16); page.addView(sleepStatus);
        addButton("Iniciar / finalizar sono", v -> { sleeping = !sleeping; sleepStatus.setText(sleeping ? "😴 Bebê está dormindo" : "☀️ Sono finalizado"); });

        addLabel("Histórico de mamadeiras");
        recordsBox = new LinearLayout(this); recordsBox.setOrientation(LinearLayout.VERTICAL); page.addView(recordsBox);
    }

    private void addLabel(String s) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(19); t.setTextColor(Color.rgb(55,115,155)); t.setPadding(0,22,0,8); page.addView(t);
    }
    private void addButton(String s, View.OnClickListener l) {
        Button b = new Button(this); b.setText(s); b.setAllCaps(false); b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(112,174,215)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,7,0,7); page.addView(b,p); b.setOnClickListener(l);
    }
    private void saveFeeding() {
        String value = mlInput.getText().toString().trim();
        if (value.isEmpty()) { mlInput.setError("Digite a quantidade em ml"); return; }
        try {
            int ml = Integer.parseInt(value); if (ml <= 0 || ml > 2000) throw new Exception();
            JSONArray a = getRecords(); JSONObject item = new JSONObject();
            item.put("ml",ml); item.put("time",System.currentTimeMillis()); a.put(item);
            getPreferences(0).edit().putString("records",a.toString()).apply();
            mlInput.setText(""); refreshRecords();
        } catch(Exception e) { mlInput.setError("Digite um número válido"); }
    }
    private JSONArray getRecords() {
        try { return new JSONArray(getPreferences(0).getString("records","[]")); } catch(Exception e) { return new JSONArray(); }
    }
    private void refreshRecords() {
        if (recordsBox == null) return;
        recordsBox.removeAllViews(); JSONArray a = getRecords();
        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", Locale.getDefault());
        for (int i=a.length()-1;i>=0;i--) {
            final int index=i;
            try {
                JSONObject o=a.getJSONObject(i);
                LinearLayout line=new LinearLayout(this); line.setOrientation(LinearLayout.HORIZONTAL); line.setGravity(Gravity.CENTER_VERTICAL);
                TextView txt=new TextView(this); txt.setText(o.getInt("ml")+" ml — "+f.format(new Date(o.getLong("time")))); txt.setTextColor(Color.DKGRAY); txt.setTextSize(15);
                line.addView(txt,new LinearLayout.LayoutParams(0,-2,1));
                Button edit=new Button(this); edit.setText("Editar"); edit.setAllCaps(false); line.addView(edit);
                edit.setOnClickListener(v -> editRecord(index));
                Button del=new Button(this); del.setText("Excluir"); del.setAllCaps(false); line.addView(del);
                del.setOnClickListener(v -> deleteRecord(index));
                recordsBox.addView(line);
            } catch(Exception ignored) {}
        }
        if (a.length()==0) { TextView empty=new TextView(this); empty.setText("Nenhuma mamadeira registrada ainda."); recordsBox.addView(empty); }
    }
    private void editRecord(int index) {
        JSONArray a=getRecords();
        try {
            EditText input=new EditText(this); input.setInputType(2); input.setText(String.valueOf(a.getJSONObject(index).getInt("ml")));
            new AlertDialog.Builder(this).setTitle("Editar quantidade (ml)").setView(input)
                .setNegativeButton("Cancelar",null).setPositiveButton("Salvar",(d,w)->{
                    try { int n=Integer.parseInt(input.getText().toString()); if(n<1||n>2000) throw new Exception();
                        a.getJSONObject(index).put("ml",n); getPreferences(0).edit().putString("records",a.toString()).apply(); refreshRecords();
                    } catch(Exception e) { Toast.makeText(this,"Quantidade inválida.",Toast.LENGTH_SHORT).show(); }
                }).show();
        } catch(Exception ignored) {}
    }
    private void deleteRecord(int index) {
        JSONArray old=getRecords(), next=new JSONArray();
        for(int i=0;i<old.length();i++) if(i!=index) next.put(old.opt(i));
        getPreferences(0).edit().putString("records",next.toString()).apply(); refreshRecords();
    }
    private void schedule(long delay) {
        getPreferences(0).edit().putBoolean("alarm_on",true).putLong("alarm_interval",delay).apply();
        setAlarm(delay);
    }
    private void setAlarm(long delay) {
        Intent i=new Intent(this,FeedingAlarmReceiver.class);
        PendingIntent pi=PendingIntent.getBroadcast(this,100,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);
        if(am!=null) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,System.currentTimeMillis()+delay,pi);
    }
    private void cancelAlarm() {
        getPreferences(0).edit().putBoolean("alarm_on",false).apply();
        PendingIntent pi=PendingIntent.getBroadcast(this,100,new Intent(this,FeedingAlarmReceiver.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE); if(am!=null) am.cancel(pi);
    }
    private void createChannel() {
        if(Build.VERSION.SDK_INT>=26) {
            NotificationChannel c=new NotificationChannel("mibebe_alerts","Lembretes Mi Bebê",NotificationManager.IMPORTANCE_HIGH);
            c.setDescription("Avisos de horário da mamadeira");
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
    }
    private void askNotificationPermission() {
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},10);
    }
    static void notify(Context c,String title,String message) {
        if(Build.VERSION.SDK_INT>=33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) return;
        Notification n=new Notification.Builder(c,"mibebe_alerts").setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title).setContentText(message).setAutoCancel(true).setDefaults(Notification.DEFAULT_ALL).build();
        ((NotificationManager)c.getSystemService(NOTIFICATION_SERVICE)).notify((int)System.currentTimeMillis(),n);
    }
    private void showNotification(String t,String m) { notify(this,t,m); }
}
