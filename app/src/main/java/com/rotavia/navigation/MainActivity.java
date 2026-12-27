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
import android.widget.FrameLayout;
import android.view.ViewGroup;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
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
    private PilotRouter router;
    private String mapData, worldData;
    private final ExecutorService routeWorker=Executors.newSingleThreadExecutor();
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
        router=new PilotRouter(this);
        FrameLayout root=new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(18,40,31));
        root.addView(web,new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        // Insets belong to the native parent, not the WebView's page padding.
        if(Build.VERSION.SDK_INT>=30){
            getWindow().setDecorFitsSystemWindows(false);
            getWindow().setStatusBarColor(Color.TRANSPARENT);
            getWindow().setNavigationBarColor(Color.TRANSPARENT);
            getWindow().setNavigationBarContrastEnforced(false);
            root.setOnApplyWindowInsetsListener((v,insets)->{
                android.graphics.Insets bars=insets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                android.graphics.Insets ime=insets.getInsets(WindowInsets.Type.ime());
                v.setPadding(bars.left,bars.top,bars.right,Math.max(bars.bottom,ime.bottom));
                return WindowInsets.CONSUMED;
            });
        }
        setContentView(root);
        root.post(root::requestApplyInsets);
        try(java.io.InputStream in=getAssets().open("index.html")){
            java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
            byte[] buf=new byte[8192]; int n; while((n=in.read(buf))!=-1)out.write(buf,0,n);
            web.loadDataWithBaseURL("https://rotavia.local/",out.toString("UTF-8"),"text/html","UTF-8",null);
        }catch(java.io.IOException ex){web.loadData("Uygulama dosyası okunamadı.","text/plain","UTF-8");}
    }
    public class Bridge{
        @JavascriptInterface public String mapChunk(int offset){
            try{
                if(mapData==null)mapData=PilotRouter.read(getAssets().open("pilot/map.json"));
                if(offset<0||offset>=mapData.length())return "";
                return mapData.substring(offset,Math.min(mapData.length(),offset+120000));
            }catch(Exception e){return "";}
        }
        @JavascriptInterface public String worldChunk(int offset){
            try{
                if(worldData==null)worldData=PilotRouter.read(getAssets().open("world.geojson"));
                if(offset<0||offset>=worldData.length())return "";
                return worldData.substring(offset,Math.min(worldData.length(),offset+120000));
            }catch(Exception e){return "";}
        }
        @JavascriptInterface public void calculate(String payload,int token){
            if(payload==null||payload.length()>8192)return;
            routeWorker.submit(()->{
                String result="";
                try{result=router.route(payload);}
                catch(Exception e){result="{\"error\":\"Bu bölge veya araç için rota hesaplanamadı. Başlangıç ve hedefi kontrol edin.\"}";}
                catch(LinkageError e){result="{\"error\":\"Rota motoru bu cihazda açılamadı.\"}";}
                final String message=result;
                runOnUiThread(()->{if(web!=null)web.evaluateJavascript("window.pilotRouteResult("+token+","+JSONObject.quote(message)+")",null);});
            });
        }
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
    @Override protected void onDestroy(){handler.removeCallbacks(update);if(router!=null){routeWorker.submit(()->router.close());routeWorker.shutdown();}mapData=null;if(web!=null){web.removeJavascriptInterface("RotaviaAndroid");web.destroy();web=null;}super.onDestroy();}
}
