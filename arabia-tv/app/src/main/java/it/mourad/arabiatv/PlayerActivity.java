package it.mourad.arabiatv;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.ui.PlayerView;

@androidx.annotation.OptIn(markerClass=androidx.media3.common.util.UnstableApi.class)
public final class PlayerActivity extends androidx.activity.ComponentActivity {
    private ExoPlayer player;
    private PlayerView playerView;
    private ProgressBar progress;
    private TextView status;
    private String stream,official;
    private boolean arabic,playWhenReady=true;
    private int quality=0;
    private boolean fullscreen;
    private LinearLayout root;
    private final java.util.List<View> chrome=new java.util.ArrayList<>(),errorControls=new java.util.ArrayList<>();
    private androidx.activity.OnBackPressedCallback exitFullscreen;
    private String t(String it,String ar){return arabic?ar:it;}
    private int dp(float value){return Ui.dp(this,value);}
    private Button button(String label) {
        Button view=new Button(this);view.setText(label);view.setAllCaps(false);view.setTextSize(12);view.setTextColor(Ui.ACCENT);
        view.setBackground(Ui.shape(this,Ui.SURFACE,12));view.setMinHeight(dp(48));return view;
    }
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        stream=getIntent().getStringExtra("stream");official=getIntent().getStringExtra("official");arabic=getIntent().getBooleanExtra("arabic",false);
        if(!Channel.isHttps(stream)){finish();return;}
        quality=getSharedPreferences("arabia",MODE_PRIVATE).getInt("quality",0);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(Ui.BG);root.setLayoutDirection(arabic?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);
        setContentView(root);Ui.insets(this,root);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(12),dp(10),dp(12),dp(10));
        Button back=button("‹");back.setContentDescription(t("Torna ai canali","العودة إلى القنوات"));back.setOnClickListener(view->finish());header.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView name=Ui.text(this,getIntent().getStringExtra("title"),19,Ui.TEXT,true);name.setPadding(dp(14),0,dp(8),0);header.addView(name,new LinearLayout.LayoutParams(0,-2,1));root.addView(header);chrome.add(header);
        Button cast=button(t("Trasmetti su TV Samsung / DLNA","البث على تلفزيون سامسونج / DLNA"));cast.setTag("cast-player");cast.setOnClickListener(v->TvCastUi.show(this,stream,getIntent().getStringExtra("title"),false,()->{if(player!=null)player.pause();}));root.addView(cast,new LinearLayout.LayoutParams(-1,dp(48)));chrome.add(cast);
        FrameLayout frame=new FrameLayout(this);root.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
        playerView=new PlayerView(this);playerView.setTag("player-view");playerView.setShowNextButton(false);playerView.setShowPreviousButton(false);playerView.setKeepContentOnPlayerReset(false);frame.addView(playerView,new FrameLayout.LayoutParams(-1,-1));
        progress=new ProgressBar(this);FrameLayout.LayoutParams progressLayout=new FrameLayout.LayoutParams(dp(44),dp(44),Gravity.CENTER);frame.addView(progress,progressLayout);
        status=Ui.text(this,t("Connessione alla diretta…","جارٍ الاتصال بالبث…"),13,Ui.MUTED,false);status.setTag("playback-status");status.setPadding(dp(20),dp(15),dp(20),dp(10));root.addView(status);errorControls.add(status);
        LinearLayout controls=new LinearLayout(this);controls.setPadding(dp(12),0,dp(12),dp(8));
        Button retry=button(t("Riprova","أعد المحاولة"));retry.setOnClickListener(view->{if(player!=null){status.setText(t("Connessione…","جارٍ الاتصال…"));player.seekToDefaultPosition();player.prepare();player.play();}});controls.addView(retry,new LinearLayout.LayoutParams(0,dp(48),1));
        Button qualityButton=button(t("Qualità","الجودة"));qualityButton.setOnClickListener(view->chooseQuality());LinearLayout.LayoutParams control=new LinearLayout.LayoutParams(0,dp(48),1);control.setMargins(dp(7),0,dp(7),0);controls.addView(qualityButton,control);
        Button full=button(t("Schermo intero","ملء الشاشة"));full.setTag("fullscreen");full.setOnClickListener(view->requestFullscreen(true));controls.addView(full,new LinearLayout.LayoutParams(0,dp(48),1));root.addView(controls);errorControls.add(controls);
        if(Channel.isHttps(official)) {
            Button source=button(t("Guarda dalla pagina ufficiale","المشاهدة من الصفحة الرسمية"));LinearLayout.LayoutParams sourceLayout=new LinearLayout.LayoutParams(-1,dp(48));sourceLayout.setMargins(dp(12),0,dp(12),dp(12));root.addView(source,sourceLayout);chrome.add(source);
            source.setOnClickListener(view->openOfficial(false));
        }
        // setFullscreenButtonState() also calls this listener: without the check the two would loop forever.
        playerView.setFullscreenButtonClickListener(enabled->{if(enabled!=fullscreen)requestFullscreen(enabled);});
        exitFullscreen=new androidx.activity.OnBackPressedCallback(false){@Override public void handleOnBackPressed(){requestFullscreen(false);}};
        getOnBackPressedDispatcher().addCallback(this,exitFullscreen);
        applyFullscreen(isPhoneLandscape(getResources().getConfiguration()));
    }
    private static boolean isPhoneLandscape(Configuration configuration) {
        return configuration.smallestScreenWidthDp<600&&configuration.orientation==Configuration.ORIENTATION_LANDSCAPE;
    }
    /** Explicit request from a button or Back: also turns the phone; large screens only hide the controls. */
    void requestFullscreen(boolean enabled) {
        setRequestedOrientation(enabled?ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE:ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        applyFullscreen(enabled);
    }
    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        if(root!=null&&configuration.smallestScreenWidthDp<600)applyFullscreen(isPhoneLandscape(configuration));
    }
    private void applyFullscreen(boolean enabled) {
        fullscreen=enabled;exitFullscreen.setEnabled(enabled);root.setBackgroundColor(enabled?android.graphics.Color.BLACK:Ui.BG);
        Ui.systemBars(this,!enabled);
        playerView.setFullscreenButtonState(enabled);updateChrome();
    }
    /** In full screen only the video stays; after an error the message and Retry come back. */
    private void updateChrome() {
        for(View view:chrome)view.setVisibility(fullscreen?View.GONE:View.VISIBLE);
        boolean failed=player!=null&&player.getPlayerError()!=null;
        for(View view:errorControls)view.setVisibility(fullscreen&&!failed?View.GONE:View.VISIBLE);
    }
    private void initializePlayer() {
        DefaultHttpDataSource.Factory http=new DefaultHttpDataSource.Factory().setUserAgent("ArabiaTV/1.0 (Android)")
            .setConnectTimeoutMs(15000).setReadTimeoutMs(15000).setAllowCrossProtocolRedirects(false);
        player=new ExoPlayer.Builder(this).setMediaSourceFactory(new DefaultMediaSourceFactory(http)).build();
        player.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),true);player.setHandleAudioBecomingNoisy(true);
        playerView.setPlayer(player);applyQuality();
        MediaItem.Builder item=new MediaItem.Builder().setUri(stream);
        if(Uri.parse(stream).getPath()!=null&&Uri.parse(stream).getPath().toLowerCase(java.util.Locale.ROOT).contains(".m3u8"))item.setMimeType(MimeTypes.APPLICATION_M3U8);
        player.setMediaItem(item.build());
        player.addListener(new Player.Listener() {
            @Override public void onPlaybackStateChanged(int state) {
                progress.setVisibility(state==Player.STATE_BUFFERING?View.VISIBLE:View.GONE);updateChrome();
                if(state==Player.STATE_READY)status.setText(player.isCurrentMediaItemLive()?t("● In diretta · qualità adattiva","● مباشر · جودة تلقائية"):t("Riproduzione · qualità adattiva","مشاهدة · جودة تلقائية"));
                else if(state==Player.STATE_BUFFERING)status.setText(t("Caricamento della diretta…","جارٍ تحميل البث…"));
                else if(state==Player.STATE_ENDED)status.setText(t("La trasmissione è terminata.","انتهى البث."));
            }
            @Override public void onIsPlayingChanged(boolean isPlaying) {
                if(isPlaying)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
            @Override public void onPlayerError(PlaybackException error) {
                if(error.errorCode==PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    player.seekToDefaultPosition();player.prepare();return; // Paused for too long: rejoin the live edge.
                }
                if(refused(error)&&Channel.isHttps(official)&&!isFinishing()){openOfficial(true);return;}
                progress.setVisibility(View.GONE);updateChrome();
                status.setText(Channel.isHttps(official)?t("Diretta non disponibile. Riprova o apri il sito ufficiale. Il canale potrebbe applicare limiti territoriali.","البث غير متاح. أعد المحاولة أو افتح الموقع الرسمي. قد تطبق القناة قيوداً جغرافية."):t("Diretta non disponibile. Controlla la rete e l’indirizzo nella tua playlist.","البث غير متاح. تحقق من الشبكة وعنوان البث في قائمتك."));
            }
        });
        player.prepare();player.setPlayWhenReady(playWhenReady);
    }
    /** The stream itself is refused or gone (country limits, moved address): not a problem of the user's network. */
    static boolean refused(PlaybackException error) {
        switch(error.errorCode) {
            case PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS:
            case PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND:
            case PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE:
            case PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED:return true;
            default:return false;
        }
    }
    private void openOfficial(boolean replace) {
        startActivity(new Intent(this,WebPlayerActivity.class).putExtras(getIntent()).putExtra("page",official).putExtra("fallback",replace));
        if(replace)finish();
    }
    private void chooseQuality() {
        String[] options={t("Automatica","تلقائية"),t("Risparmio dati · fino a 480p","توفير البيانات · حتى 480p"),t("Fino a 720p","حتى 720p"),t("Fino a 1080p","حتى 1080p")};
        new AlertDialog.Builder(this).setTitle(t("Qualità massima","الحد الأقصى للجودة")).setSingleChoiceItems(options,quality,(dialog,which)->{
            quality=which;getSharedPreferences("arabia",MODE_PRIVATE).edit().putInt("quality",which).apply();applyQuality();dialog.dismiss();
        }).setNegativeButton(t("Chiudi","إغلاق"),null).show();
    }
    private void applyQuality() {
        if(player==null)return;
        int[][] limits={{Integer.MAX_VALUE,Integer.MAX_VALUE,Integer.MAX_VALUE},{854,480,1400000},{1280,720,3500000},{1920,1080,6500000}};
        int[] limit=limits[Math.max(0,Math.min(quality,3))];
        player.setTrackSelectionParameters(player.getTrackSelectionParameters().buildUpon().setMaxVideoSize(limit[0],limit[1]).setMaxVideoBitrate(limit[2]).build());
    }
    @Override protected void onStart(){super.onStart();if(Channel.isHttps(stream)&&playerView!=null)initializePlayer();}
    @Override protected void onStop(){if(player!=null){playWhenReady=player.getPlayWhenReady();playerView.setPlayer(null);player.release();player=null;}getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);super.onStop();}
}
