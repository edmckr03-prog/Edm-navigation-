package com.rotavia.navigation;

import android.Manifest;
import android.app.*;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.location.*;
import android.os.*;
import org.json.JSONObject;

public class GpsService extends Service implements LocationListener {
    private static volatile boolean running=false;
    private static volatile String status="GPS testi kapalı";
    private static volatile Location last=null;
    private static final String CHANNEL="rotavia_gps";
    private LocationManager manager;
    @Override public void onCreate(){super.onCreate();manager=(LocationManager)getSystemService(LOCATION_SERVICE);
        NotificationChannel c=new NotificationChannel(CHANNEL,"GPS testi",NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(c);}
    private Notification notification(String content){
        Intent open=new Intent(this,MainActivity.class);
        PendingIntent pi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Intent stop=new Intent(this,GpsService.class).setAction("STOP");
        PendingIntent ps=PendingIntent.getService(this,1,stop,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this,CHANNEL).setSmallIcon(com.rotavia.navigation.R.drawable.ic_route)
            .setContentTitle("Rotavia • GPS testi").setContentText(content).setContentIntent(pi)
            .addAction(new Notification.Action.Builder(null,"Durdur",ps).build()).setOngoing(true).setOnlyAlertOnce(true).build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent!=null && "STOP".equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){stopSelf();return START_NOT_STICKY;}
        if(running)return START_NOT_STICKY;
        try{
            if(Build.VERSION.SDK_INT>=29)startForeground(7,notification("GPS sinyali bekleniyor"),ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            else startForeground(7,notification("GPS sinyali bekleniyor"));
            last=null;running=true;
            status=manager.isProviderEnabled(LocationManager.GPS_PROVIDER)?"GPS sinyali bekleniyor":"Telefonun GPS konumunu açın";
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,this,Looper.getMainLooper());
        }catch(Exception e){status="GPS başlatılamadı";stopSelf();}
        return START_NOT_STICKY;
    }
    @Override public void onLocationChanged(Location location){
        last=new Location(location);status="GPS aktif";
        getSystemService(NotificationManager.class).notify(7,notification("Konum alınıyor • "+(location.hasAccuracy()?Math.round(location.getAccuracy())+" m hassasiyet":"hassasiyet bilinmiyor")));
    }
    @Override public void onProviderDisabled(String provider){last=null;status="GPS kapalı";}
    @Override public void onProviderEnabled(String provider){status="GPS sinyali bekleniyor";}
    @Override public void onStatusChanged(String provider,int status,Bundle extras){}
    @Override public void onDestroy(){
        if(manager!=null)try{manager.removeUpdates(this);}catch(Exception ignored){}
        running=false;last=null;status="GPS testi kapalı";stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent){return null;}
    public static String snapshot(){
        JSONObject o=new JSONObject();
        try{
            o.put("running",running);o.put("status",status);
            Location l=last;
            if(l!=null){o.put("lat",l.getLatitude());o.put("lon",l.getLongitude());
                o.put("age",Math.max(0,(SystemClock.elapsedRealtimeNanos()-l.getElapsedRealtimeNanos())/1000000000L));
                if(l.hasAccuracy())o.put("accuracy",l.getAccuracy());if(l.hasSpeed())o.put("speed",l.getSpeed()*3.6);
            }
        }catch(Exception ignored){}
        return o.toString();
    }
}
