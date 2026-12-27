package com.rotavia.navigation;

import android.content.Context;
import com.valhalla.valhalla.Valhalla;
import org.json.JSONObject;
import java.io.*;

final class PilotRouter implements Closeable {
    private final Context context;
    private Valhalla actor;
    PilotRouter(Context context) {this.context=context.getApplicationContext();}
    static String read(InputStream in) throws IOException {
        try(InputStream input=in; ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[32768]; int n; while((n=input.read(buf))!=-1)out.write(buf,0,n);
            return out.toString("UTF-8");
        }
    }
    private synchronized void open() throws Exception {
        if(actor!=null)return;
        File dir=new File(context.getFilesDir(),"pilot-v2"); if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Harita dizini oluşturulamadı.");
        File tar=new File(dir,"valhalla_tiles.tar");
        if(!tar.isFile()||tar.length()<1024){
            File part=new File(dir,"tiles.partial");
            try(InputStream in=context.getAssets().open("pilot/valhalla_tiles.tar");OutputStream out=new FileOutputStream(part)){
                byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
            }catch(Exception e){part.delete();throw e;}
            if(!part.renameTo(tar)){part.delete();throw new IOException("Harita kurulamadı.");}
        }
        JSONObject config=new JSONObject(read(context.getAssets().open("pilot/config.json")));
        JSONObject mj=config.getJSONObject("mjolnir");
        mj.put("tile_dir",new File(dir,"tiles").getAbsolutePath());
        mj.put("tile_extract",tar.getAbsolutePath());mj.remove("tile_url");mj.remove("traffic_extract");
        File f=new File(dir,"valhalla.json");
        try(Writer w=new OutputStreamWriter(new FileOutputStream(f),java.nio.charset.StandardCharsets.UTF_8)){w.write(config.toString());}
        actor=new Valhalla(f.getAbsolutePath());
    }
    synchronized String route(String req) throws Exception {
        open();
        String r=actor.routeRaw(req);
        JSONObject obj=new JSONObject(r);
        if(!obj.has("trip"))throw new IOException("Rota bulunamadı.");
        return obj.toString();
    }
    @Override public synchronized void close(){if(actor!=null){actor.close();actor=null;}}
}
