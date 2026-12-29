package it.mourad.arabiatv;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class CatalogStore {
    /** The catalog of the published branch: editing that file updates installed apps without a new APK. */
    private static final String REMOTE_URL="https://raw.githubusercontent.com/mouradouarziz1-byte/GlassOneLauncher/codex/arabia-tv-android/arabia-tv/app/src/main/assets/channels.json";
    private static final String REMOTE_FILE="catalog-remote.json";
    private static final int MIN_REMOTE_CHANNELS=20;
    public static List<Channel> load(Context context) throws Exception {
        List<Channel> channels=loadRemote(context);
        if(channels==null)try(InputStream input=context.getAssets().open("channels.json")) { channels=decode(read(input)); }
        if(context.getFileStreamPath("imports.json").exists()) {
            try(InputStream input=new android.util.AtomicFile(context.getFileStreamPath("imports.json")).openRead()) { channels.addAll(decode(read(input))); }
            catch(Exception ignored) { /* Keep the bundled catalog usable if an imported file is corrupt. */ }
        }
        return channels;
    }
    private static List<Channel> loadRemote(Context context) {
        try {
            java.io.File file=context.getFileStreamPath(REMOTE_FILE);
            // A catalog downloaded before the last app update is older than the bundled one.
            if(!file.exists()||file.lastModified()<context.getPackageManager().getPackageInfo(context.getPackageName(),0).lastUpdateTime)return null;
            try(InputStream input=new android.util.AtomicFile(file).openRead()) { return decodeRemote(read(input)); }
        } catch(Exception error) { return null; }
    }
    private static List<Channel> decodeRemote(String text) throws Exception {
        List<Channel> channels=decode(text);java.util.Set<String> ids=new java.util.HashSet<>();
        for(Channel channel:channels)if(!ids.add(channel.id))throw new IllegalArgumentException("ID duplicato");
        if(channels.size()<MIN_REMOTE_CHANNELS)throw new IllegalArgumentException("Catalogo incompleto");
        return channels;
    }
    /** Blocking download; call from a background thread. An invalid catalog never replaces a good one. */
    public static void refreshRemote(Context context) throws Exception {
        java.net.HttpURLConnection connection=(java.net.HttpURLConnection)new java.net.URL(REMOTE_URL).openConnection();
        connection.setConnectTimeout(10000);connection.setReadTimeout(10000);connection.setInstanceFollowRedirects(false);
        try {
            if(connection.getResponseCode()!=200)throw new java.io.IOException("HTTP "+connection.getResponseCode());
            String text;try(InputStream input=connection.getInputStream()) { text=read(input); }
            decodeRemote(text);write(context,REMOTE_FILE,text);
        } finally { connection.disconnect(); }
    }
    private static void write(Context context,String name,String text) throws Exception {
        android.util.AtomicFile file=new android.util.AtomicFile(context.getFileStreamPath(name));
        java.io.FileOutputStream output=null;
        try { output=file.startWrite();output.write(text.getBytes(StandardCharsets.UTF_8));file.finishWrite(output); }
        catch(Exception error) { if(output!=null)file.failWrite(output);throw error; }
    }
    public static void saveImports(Context context,List<Channel> channels) throws Exception {
        JSONArray data=new JSONArray();
        for(Channel channel:channels) {
            JSONObject item=new JSONObject();
            item.put("id",channel.id);item.put("name",channel.name);item.put("arabic",channel.arabic);
            item.put("country",channel.country);item.put("category",channel.category);
            item.put("official",channel.official);item.put("stream",channel.stream);data.put(item);
        }
        write(context,"imports.json",data.toString());
    }
    private static List<Channel> decode(String text) throws Exception {
        JSONArray items=new JSONArray(text); List<Channel> channels=new ArrayList<>();
        for(int i=0;i<items.length();i++) {
            JSONObject item=items.getJSONObject(i);
            String official=item.optString("official"),stream=item.optString("stream"),backup=item.optString("backup");
            channels.add(new Channel(item.getString("id"),item.getString("name"),item.getString("arabic"),
                item.getString("country"),item.getString("category"),Channel.isHttps(official)?official:"",Channel.isHttps(stream)?stream:"",Channel.isHttps(backup)?backup:"",item.optString("access")));
        }
        return channels;
    }
    public static String read(InputStream input) throws Exception {
        ByteArrayOutputStream output=new ByteArrayOutputStream();byte[] buffer=new byte[8192];int count;
        while((count=input.read(buffer))!=-1) {
            if(output.size()+count>PlaylistParser.MAX_BYTES)throw new IllegalArgumentException("File troppo grande");
            output.write(buffer,0,count);
        }
        return output.toString(StandardCharsets.UTF_8.name());
    }
}
