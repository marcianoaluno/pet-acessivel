package br.com.marciano.pet;
import android.app.*;
import android.content.*;
import android.media.MediaPlayer;
public class VerificadorFome extends BroadcastReceiver {
    public static void agendar(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = PendingIntent.getBroadcast(c, 7,
            new Intent(c, VerificadorFome.class),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + 15 * 60000, 15 * 60000, pi);
    }
    @Override public void onReceive(Context c, Intent i) {
        SharedPreferences p = c.getSharedPreferences("pet", Context.MODE_PRIVATE);
        String nome = p.getString("nome", "");
        if (nome.isEmpty() || !p.getBoolean("vivo", true)) return;
        float fome = p.getFloat("fome", 80);
        long ultimo = p.getLong("ultimoTempo", System.currentTimeMillis());
        float minutos = (System.currentTimeMillis() - ultimo) / 60000f;
        boolean dormindo = p.getBoolean("dormindo", false);
        fome = Math.max(0, fome - minutos * (dormindo ? 0.25f : 0.5f));
        if (fome > 15) return;
        try {
            MediaPlayer mp = MediaPlayer.create(c, R.raw.fome);
            if (mp != null) { mp.setOnCompletionListener(m -> m.release()); mp.start(); }
        } catch (Exception e) {}
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel("fome", "Papagaio com fome", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent abrir = PendingIntent.getActivity(c, 8, new Intent(c, MainActivity.class),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        nm.notify(2, new Notification.Builder(c, "fome")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(nome + " está com fome!")
            .setContentText("Ele está chamando você. Abra o Pet Acessível e dê comida pra ele.")
            .setContentIntent(abrir).setAutoCancel(true).build());
    }
}
