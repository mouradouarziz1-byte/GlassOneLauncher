package it.mourad.arabiatv;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** Shows the broadcaster's own live page inside the app, with its own player, rules and sign-in. */
public final class WebPlayerActivity extends androidx.activity.ComponentActivity {
    private WebView web;
    private FrameLayout frame;
    private LinearLayout header,tools;
    private TextView message;
    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;
    private boolean arabic,backupUsed,desktop;
    private String page,backup,mobileAgent;

    private String t(String italian,String ar){return arabic?ar:italian;}
    private int dp(float value){return Ui.dp(this,value);}
    private Button button(String label) {
        Button view=new Button(this);view.setText(label);view.setAllCaps(false);view.setTextSize(12);view.setTextColor(Ui.ACCENT);
        view.setBackground(Ui.shape(this,Ui.SURFACE,12));view.setMinHeight(dp(48));return view;
    }

    @SuppressLint("SetJavaScriptEnabled") // Broadcasters' players cannot work without it; no bridge to the app is exposed.
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        page=getIntent().getStringExtra("page");backup=getIntent().getStringExtra("backup");arabic=getIntent().getBooleanExtra("arabic",false);
        if(!Channel.isHttps(page)){finish();return;}
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(Ui.BG);
        root.setLayoutDirection(arabic?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);setContentView(root);Ui.insets(this,root);

        header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(12),dp(8),dp(12),dp(8));root.addView(header);
        Button back=button("‹");back.setContentDescription(t("Torna ai canali","العودة إلى القنوات"));back.setOnClickListener(view->finish());header.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView name=Ui.text(this,getIntent().getStringExtra("title"),18,Ui.TEXT,true);name.setMaxLines(1);name.setPadding(dp(12),0,dp(8),0);header.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        tools=new LinearLayout(this);tools.setPadding(dp(12),0,dp(12),dp(6));root.addView(tools);
        Button reload=button(t("Ricarica","إعادة تحميل"));addTool(tools,reload);
        Button other=button(t("Altra fonte","مصدر آخر"));other.setTag("web-backup");if(Channel.isHttps(backup))addTool(tools,other);
        Button layout=button(t("Versione PC","نسخة الحاسوب"));addTool(tools,layout);
        Button browser=button(t("Browser","المتصفح"));addTool(tools,browser);
        browser.setOnClickListener(view->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(web.getUrl()!=null&&Channel.isHttps(web.getUrl())?web.getUrl():page)));}catch(Exception error){show(t("Nessuna app disponibile per aprire il sito.","لا يوجد تطبيق لفتح الموقع."));}});

        message=Ui.text(this,"",13,Ui.MUTED,false);message.setTag("web-message");message.setPadding(dp(16),dp(6),dp(16),dp(8));root.addView(message);
        show(hint());
        frame=new FrameLayout(this);root.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
        web=new WebView(this);web.setTag("web-player");web.setBackgroundColor(Ui.BG);frame.addView(web,new FrameLayout.LayoutParams(-1,-1));
        ProgressBar progress=new ProgressBar(this);frame.addView(progress,new FrameLayout.LayoutParams(dp(44),dp(44),Gravity.CENTER));
        reload.setOnClickListener(view->{show(hint());web.reload();});
        other.setOnClickListener(view->{backupUsed=!backupUsed;show(hint());web.loadUrl(backupUsed?backup:page);});
        layout.setOnClickListener(view->{desktop=!desktop;layout.setText(desktop?t("Versione mobile","نسخة الهاتف"):t("Versione PC","نسخة الحاسوب"));
            web.getSettings().setUserAgentString(desktop?desktopAgent(mobileAgent):null);web.reload();});

        WebSettings settings=web.getSettings();
        mobileAgent=settings.getUserAgentString();
        settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setUseWideViewPort(true);settings.setLoadWithOverviewMode(true);
        settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.setWebViewClient(new WebViewClient() {
            // Stay on secure web pages: no other apps, stores or intent links opened by the site.
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request) {
                return request.isForMainFrame()&&!Channel.isHttps(request.getUrl().toString());
            }
            @Override public void onPageFinished(WebView view,String url){progress.setVisibility(View.GONE);}
            @Override public void onReceivedError(WebView view,WebResourceRequest request,WebResourceError error) {
                if(request.isForMainFrame())pageFailed();
            }
            @Override public void onReceivedHttpError(WebView view,WebResourceRequest request,android.webkit.WebResourceResponse response) {
                // 401/403 pages may be a sign-in or a browser check that the user can complete.
                int code=response.getStatusCode();
                if(request.isForMainFrame()&&(code==404||code==410||code>=500))pageFailed();
            }
            private void pageFailed() {
                progress.setVisibility(View.GONE);
                if(Channel.isHttps(backup)&&!backupUsed) {
                    backupUsed=true;show(t("La prima pagina non risponde: provo l’altra fonte ufficiale.","الصفحة الأولى لا تستجيب: جارٍ تجربة المصدر الرسمي الآخر."));
                    web.post(()->{if(web!=null)web.loadUrl(backup);});
                } else show(t("Il sito dell’emittente non risponde. Riprova più tardi.","موقع القناة لا يستجيب. أعد المحاولة لاحقاً."));
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            // Protected playback only; camera, microphone and location are never granted.
            @Override public void onPermissionRequest(PermissionRequest request) {
                for(String resource:request.getResources())if(PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID.equals(resource)){request.grant(new String[]{resource});return;}
                request.deny();
            }
            @Override public void onShowCustomView(View view,CustomViewCallback callback) {
                if(customView!=null){callback.onCustomViewHidden();return;}
                customView=view;customViewCallback=callback;frame.addView(view,new FrameLayout.LayoutParams(-1,-1));showImmersive(true);
            }
            @Override public void onHideCustomView(){closeCustomView();}
        });
        getOnBackPressedDispatcher().addCallback(this,new androidx.activity.OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if(customView!=null)closeCustomView();else if(web.canGoBack())web.goBack();else finish();
            }
        });
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web.loadUrl(page);
    }
    private void addTool(LinearLayout row,Button tool) {
        tool.setPadding(dp(4),0,dp(4),0);tool.setMaxLines(1);
        LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(0,dp(48),1);layout.setMargins(dp(3),0,dp(3),0);row.addView(tool,layout);
    }
    /** Same browser, asking for the full site instead of the phone one: some phone pages only advertise the broadcaster's app. */
    static String desktopAgent(String agent) {
        return agent==null?null:agent.replaceFirst("\\(Linux; [^)]*\\)","(X11; Linux x86_64)").replace(" Mobile "," ").replace(" Version/4.0","");
    }
    private String hint() {
        String access=getIntent().getStringExtra("access"),lead=getIntent().getBooleanExtra("fallback",false)?t("Il flusso diretto è stato rifiutato: ecco la fonte ufficiale. ","تم رفض البث المباشر: هذا هو المصدر الرسمي. "):"";
        if("account".equals(access))return lead+t("Questa emittente chiede di accedere o abbonarsi sul proprio sito per vedere la diretta.","تطلب هذه القناة تسجيل الدخول أو الاشتراك في موقعها لمشاهدة البث.");
        if("geo".equals(access))return lead+t("L’emittente può limitare la diretta ad alcuni Paesi.","قد تقصر القناة البث على بعض البلدان.");
        if("none".equals(access))return lead+t("L’emittente non pubblica una diretta web di questo canale: qui trovi solo il suo sito.","لا تنشر القناة بثاً مباشراً على الويب: هنا موقعها فقط.");
        if("language".equals(access))return lead+t("La pagina araba dell’emittente può trasmettere la diretta in inglese.","قد تعرض الصفحة العربية للقناة البث باللغة الإنجليزية.");
        return lead+t("Pagina ufficiale dell’emittente: se la diretta non parte da sola, premi Play nella pagina.","صفحة القناة الرسمية: إذا لم يبدأ البث تلقائياً فاضغط زر التشغيل في الصفحة.");
    }
    private void show(String text){message.setText(text);}
    private void closeCustomView() {
        if(customView==null)return;
        frame.removeView(customView);customView=null;customViewCallback.onCustomViewHidden();customViewCallback=null;showImmersive(false);
    }
    private void showImmersive(boolean enabled) {
        header.setVisibility(enabled?View.GONE:View.VISIBLE);tools.setVisibility(enabled?View.GONE:View.VISIBLE);message.setVisibility(enabled?View.GONE:View.VISIBLE);web.setVisibility(enabled?View.INVISIBLE:View.VISIBLE);
        setRequestedOrientation(enabled?android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE:android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        Ui.systemBars(this,!enabled);
    }
    @Override protected void onStart(){super.onStart();if(web!=null)web.onResume();}
    @Override protected void onStop(){if(web!=null)web.onPause();super.onStop();}
    @Override protected void onDestroy() {
        if(web!=null){closeCustomView();frame.removeView(web);web.destroy();web=null;}
        super.onDestroy();
    }
}
