package it.mourad.arabiatv;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.webkit.WebView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class WebPlayerTest {
    private final Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
    @Test public void everyChannelHasSomethingToOpenInsideTheApp() throws Exception {
        for(Channel channel:CatalogStore.load(context))assertTrue(channel.id,Channel.isHttps(channel.stream)||Channel.isHttps(channel.official));
    }
    @Test public void officialPageOpensInsideTheApp() {
        Intent launch=new Intent(context,WebPlayerActivity.class).putExtra("title","Test").putExtra("page","https://www.france24.com/ar/");
        AtomicBoolean loaded=new AtomicBoolean();long deadline=SystemClock.elapsedRealtime()+40000;
        try(ActivityScenario<WebPlayerActivity> scenario=ActivityScenario.launch(launch)) {
            while(!loaded.get()&&SystemClock.elapsedRealtime()<deadline) {
                scenario.onActivity(activity->{WebView web=activity.getWindow().getDecorView().findViewWithTag("web-player");loaded.set(web!=null&&web.getProgress()>=70&&web.getContentHeight()>0);});
                if(!loaded.get())SystemClock.sleep(500);
            }
            assertTrue("The page did not load in the app",loaded.get());
        }
    }
}
