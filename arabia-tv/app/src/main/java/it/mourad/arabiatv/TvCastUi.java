package it.mourad.arabiatv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.wifi.WifiManager;
import android.provider.Settings;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public final class TvCastUi {
    private static volatile DlnaClient.Device lastDevice;

    /** Follows the language chosen on the TV home screen. */
    private static String t(Activity activity,String italian,String arabic) {
        return activity.getSharedPreferences("arabia",Context.MODE_PRIVATE).getBoolean("arabic",false)?arabic:italian;
    }
    private static boolean gone(Activity activity){return activity.isFinishing()||activity.isDestroyed();}

    public static void show(Activity activity,String stream,String title,boolean audio,Runnable accepted) {
        List<String> options=new ArrayList<>();
        options.add(t(activity,"Cerca TV sulla rete (DLNA)","البحث عن تلفزيون على الشبكة (DLNA)"));
        options.add(t(activity,"Smart View / proietta schermo","Smart View / عرض الشاشة"));
        options.add(t(activity,"Come collegare la TV","كيفية توصيل التلفزيون"));
        if(lastDevice!=null)options.add(t(activity,"Controlla ultima TV","التحكم بآخر تلفزيون"));
        new AlertDialog.Builder(activity).setTitle(t(activity,"Trasmetti su TV Samsung","البث على تلفزيون سامسونج"))
            .setItems(options.toArray(new String[0]),(dialog,which)->{
                if(which==0) {
                    if(stream==null||stream.isEmpty())help(activity,t(activity,"Apri prima una diretta In app o una stazione radio, poi premi Trasmetti su TV nel lettore.","افتح أولاً بثاً داخل التطبيق أو محطة راديو، ثم اضغط زر البث على التلفزيون في المشغّل."));
                    else discover(activity,stream,title,audio,accepted);
                } else if(which==1) {
                    help(activity,t(activity,"Su Galaxy: apri il pannello rapido, scegli Smart View e seleziona la TV. Conferma sulla Samsung se richiesto. La condivisione schermo mantiene il telefono attivo; la compatibilità dipende dal modello. Provo ad aprire le opzioni di trasmissione Android.","على هاتف Galaxy: افتح اللوحة السريعة واختر Smart View ثم التلفزيون، ووافق على الطلب على شاشة سامسونج إن ظهر. تُبقي مشاركة الشاشة الهاتف نشطاً، ويعتمد التوافق على الطراز. سأحاول فتح خيارات البث في أندرويد."));
                    try{activity.startActivity(new Intent(Settings.ACTION_CAST_SETTINGS));}
                    catch(ActivityNotFoundException error){Toast.makeText(activity,t(activity,"Apri Smart View dal pannello rapido del telefono","افتح Smart View من اللوحة السريعة للهاتف"),Toast.LENGTH_LONG).show();}
                } else if(which==3&&lastDevice!=null) {
                    controls(activity,lastDevice,DlnaClient.Playback.UNKNOWN);
                } else help(activity,t(activity,"Telefono e TV devono essere sulla stessa rete Wi-Fi. Accendi il TV e autorizza il telefono se richiesto. La modalità DLNA funziona solo sui modelli che espongono AVTransport e sui formati video/audio supportati dal TV: molti TV non accettano le dirette HLS dei canali televisivi. Se il TV non compare o non riproduce il flusso, usa Smart View dal pannello rapido del Galaxy. I canali che aprono un sito ufficiale restano gestiti da quel servizio.","يجب أن يكون الهاتف والتلفزيون على شبكة Wi-Fi نفسها. شغّل التلفزيون واسمح للهاتف إن طُلب ذلك. يعمل وضع DLNA فقط مع الطرازات التي تدعم AVTransport ومع الصيغ التي يدعمها التلفزيون، وكثير من الأجهزة لا يقبل بث HLS للقنوات. إذا لم يظهر التلفزيون أو لم يشغّل البث فاستخدم Smart View من اللوحة السريعة. القنوات التي تفتح موقعاً رسمياً تبقى ضمن تلك الخدمة."));
            }).setNegativeButton(t(activity,"Chiudi","إغلاق"),null).show();
    }
    private static void help(Activity activity,String message) {
        new AlertDialog.Builder(activity).setTitle(t(activity,"TV Samsung · collegamento","تلفزيون سامسونج · الاتصال")).setMessage(message).setPositiveButton("OK",null).show();
    }
    private static void discover(Activity activity,String stream,String title,boolean audio,Runnable accepted) {
        AtomicBoolean cancelled=new AtomicBoolean();
        AlertDialog progress=new AlertDialog.Builder(activity).setTitle(t(activity,"Ricerca TV","البحث عن تلفزيون"))
            .setMessage(t(activity,"Cerco dispositivi DLNA sulla rete locale…","جارٍ البحث عن أجهزة DLNA على الشبكة المحلية…"))
            .setNegativeButton(t(activity,"Annulla","إلغاء"),(dialog,which)->cancelled.set(true)).create();
        progress.setOnCancelListener(dialog->cancelled.set(true));progress.show();
        new Thread(()->{
            WifiManager.MulticastLock lock=null;List<DlnaClient.Device> found=null;
            try {
                WifiManager wifi=(WifiManager)activity.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                if(wifi!=null){lock=wifi.createMulticastLock("ArabiaTvDiscovery");lock.setReferenceCounted(false);lock.acquire();}
                found=DlnaClient.discover();
            } catch(Exception ignored) { /* found stays null: reported below */ }
            finally{if(lock!=null&&lock.isHeld())lock.release();}
            final List<DlnaClient.Device> devices=found;
            activity.runOnUiThread(()->{
                if(gone(activity)||cancelled.get())return;
                progress.dismiss();
                if(devices==null){help(activity,t(activity,"Ricerca non riuscita. Verifica la rete Wi-Fi e riprova.","تعذر البحث. تحقق من شبكة Wi-Fi وأعد المحاولة."));return;}
                if(devices.isEmpty()){help(activity,t(activity,"Nessun TV DLNA trovato. Controlla che telefono e TV siano sulla stessa rete, che il TV sia acceso e che il router non isoli i dispositivi. Se il tuo modello non espone DLNA, usa Smart View dal pannello rapido del Galaxy.","لم يُعثر على تلفزيون DLNA. تأكد من أن الهاتف والتلفزيون على الشبكة نفسها، وأن التلفزيون يعمل، وأن الموجّه لا يعزل الأجهزة. إذا كان الطراز لا يدعم DLNA فاستخدم Smart View من اللوحة السريعة."));return;}
                String[] names=new String[devices.size()];for(int i=0;i<names.length;i++)names[i]=devices.get(i).name;
                new AlertDialog.Builder(activity).setTitle(t(activity,"Scegli il televisore","اختر التلفزيون"))
                    .setItems(names,(dialog,which)->start(activity,devices.get(which),stream,title,audio,accepted))
                    .setNegativeButton(t(activity,"Annulla","إلغاء"),null).show();
            });
        },"tv-discovery").start();
    }
    private static void start(Activity activity,DlnaClient.Device device,String stream,String title,boolean audio,Runnable accepted) {
        Toast.makeText(activity,t(activity,"Invio al TV… verifico che parta","جارٍ الإرسال إلى التلفزيون… والتحقق من التشغيل"),Toast.LENGTH_LONG).show();
        new Thread(()->{
            DlnaClient.Playback playback;
            try {
                DlnaClient.play(device,stream,title,audio);
                playback=DlnaClient.confirmPlayback(device,8,1000);
            } catch(Exception error) { playback=DlnaClient.Playback.FAILED; }
            final DlnaClient.Playback result=playback;
            activity.runOnUiThread(()->{
                if(gone(activity))return;
                if(result==DlnaClient.Playback.FAILED){help(activity,t(activity,"Il TV non riproduce questo flusso: il formato o l’indirizzo potrebbe non essere supportato. La riproduzione sul telefono resta disponibile; puoi usare Smart View.","التلفزيون لا يشغّل هذا البث: قد لا تكون الصيغة أو العنوان مدعومين. يبقى التشغيل على الهاتف متاحاً، ويمكنك استخدام Smart View."));return;}
                accepted.run();controls(activity,device,result);
            });
        },"tv-play").start();
    }
    private static void controls(Activity activity,DlnaClient.Device device,DlnaClient.Playback playback) {
        lastDevice=device;
        String status=playback==DlnaClient.Playback.PLAYING
            ?t(activity,"Il TV conferma la riproduzione.","أكد التلفزيون بدء التشغيل.")
            :t(activity,"Comando inviato. Verifica sul televisore che audio/video siano partiti.","أُرسل الأمر. تحقق على التلفزيون من بدء الصوت والصورة.");
        new AlertDialog.Builder(activity).setTitle(device.name)
            .setMessage(status+" "+t(activity,"Il TV scarica il flusso direttamente dall’emittente. Il timer della radio non ferma la riproduzione sul televisore.","يستقبل التلفزيون البث مباشرة من القناة. لا يوقف مؤقت الراديو التشغيل على التلفزيون."))
            .setPositiveButton(t(activity,"Pausa","إيقاف مؤقت"),(dialog,which)->command(activity,device,"Pause"))
            .setNeutralButton(t(activity,"Riprendi","استئناف"),(dialog,which)->command(activity,device,"Play"))
            .setNegativeButton(t(activity,"Ferma TV","إيقاف التلفزيون"),(dialog,which)->command(activity,device,"Stop")).show();
    }
    private static void command(Activity activity,DlnaClient.Device device,String action) {
        new Thread(()->{
            boolean sent;
            try{DlnaClient.send(device,action);sent=true;}catch(Exception error){sent=false;}
            final boolean ok=sent;
            activity.runOnUiThread(()->{
                if(gone(activity))return;
                if(!ok)help(activity,t(activity,"Il TV non risponde al comando. Usa il telecomando o riprova.","لا يستجيب التلفزيون للأمر. استخدم جهاز التحكم أو أعد المحاولة."));
                else if(action.equals("Stop")){lastDevice=null;Toast.makeText(activity,t(activity,"Comando di arresto inviato al TV","أُرسل أمر الإيقاف إلى التلفزيون"),Toast.LENGTH_LONG).show();}
                else controls(activity,device,DlnaClient.Playback.UNKNOWN);
            });
        },"tv-control").start();
    }
}
