package com.rotavia.navigation;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import java.io.ByteArrayInputStream;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private WebView web;
    private static final int GPS_REQUEST=10;
    private final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable update=new Runnable(){public void run(){
        if(web!=null){web.evaluateJavascript("window.nativeGpsUpdate && window.nativeGpsUpdate("+GpsService.snapshot()+")",null);}
        handler.postDelayed(this,1000);
    }};
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        web=new WebView(this);
        web.setBackgroundColor(Color.rgb(18,40,31));
        WebSettings s=web.getSettings();
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false); s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false); s.setAllowUniversalAccessFromFileURLs(false);
        s.setBlockNetworkLoads(true);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
            @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){
                return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
            }
        });
        web.addJavascriptInterface(new Bridge(),"RotaviaAndroid");
        // Apply safe insets when Android enforces edge-to-edge.
        web.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets a=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                v.setPadding(a.left,a.top,a.right,a.bottom);
            } else {v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());}
            return insets;
        });
        setContentView(web);
        try(java.io.InputStream in=getAssets().open("index.html")){
            java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
            byte[] buf=new byte[8192]; int n; while((n=in.read(buf))!=-1)out.write(buf,0,n);
            web.loadDataWithBaseURL("https://rotavia.local/",out.toString("UTF-8"),"text/html","UTF-8",null);
        }catch(java.io.IOException ex){web.loadData("Uygulama dosyası okunamadı.","text/plain","UTF-8");}
    }
    public class Bridge{
        @JavascriptInterface public void startGps(){runOnUiThread(()->{
            if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
                requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},GPS_REQUEST);
            } else {startGpsService();}
        });}
        @JavascriptInterface public void stopGps(){runOnUiThread(()->stopService(new Intent(MainActivity.this,GpsService.class)));}
    }
    private void startGpsService(){
        try{startForegroundService(new Intent(this,GpsService.class));}
        catch(Exception ex){ android.widget.Toast.makeText(this,"GPS başlatılamadı.",android.widget.Toast.LENGTH_LONG).show(); }
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},11);
        }
    }
    @Override public void onRequestPermissionsResult(int req,String[] p,int[] grants){
        super.onRequestPermissionsResult(req,p,grants);
        if(req==GPS_REQUEST){
            if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)startGpsService();
            else android.widget.Toast.makeText(this,"GPS testi için kesin konum izni gerekiyor.",android.widget.Toast.LENGTH_LONG).show();
        }
    }
    @Override protected void onResume(){super.onResume();handler.removeCallbacks(update);handler.post(update);}
    @Override protected void onPause(){handler.removeCallbacks(update);super.onPause();}
    @Override protected void onDestroy(){handler.removeCallbacks(update);if(web!=null){web.removeJavascriptInterface("RotaviaAndroid");web.destroy();web=null;}super.onDestroy();}
}
