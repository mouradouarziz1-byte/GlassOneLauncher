package it.mourad.arabiatv;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
@androidx.annotation.OptIn(markerClass=androidx.media3.common.util.UnstableApi.class)
public class FullscreenTest {
    /** Share of the window height given to the video, plus the cast button state. */
    private static String layout(ActivityScenario<PlayerActivity> scenario) {
        AtomicReference<String> result=new AtomicReference<>("");
        scenario.onActivity(activity->{
            View decor=activity.getWindow().getDecorView(),video=decor.findViewWithTag("player-view"),cast=decor.findViewWithTag("cast-player");
            boolean landscape=decor.getWidth()>decor.getHeight();
            result.set((landscape?"landscape":"portrait")+" cast="+(cast.getVisibility()==View.VISIBLE)+" large="+(video.getHeight()>=decor.getHeight()*0.85));
        });
        return result.get();
    }
    private static void expect(ActivityScenario<PlayerActivity> scenario,String expected) {
        long deadline=SystemClock.elapsedRealtime()+15000;String actual;
        while(!(actual=layout(scenario)).equals(expected)&&SystemClock.elapsedRealtime()<deadline)SystemClock.sleep(250);
        assertEquals(expected,actual);
    }
    @Test public void fullscreenGivesTheScreenToTheVideoAndBackRestoresTheControls() throws Exception {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        Channel live=null;for(Channel channel:CatalogStore.load(context))if(channel.id.equals("france24"))live=channel;
        Intent launch=new Intent(context,PlayerActivity.class).putExtra("title",live.name).putExtra("stream",live.stream).putExtra("official",live.official);
        try(ActivityScenario<PlayerActivity> scenario=ActivityScenario.launch(launch)) {
            expect(scenario,"portrait cast=true large=false");
            scenario.onActivity(activity->activity.getWindow().getDecorView().findViewWithTag("fullscreen").performClick());
            expect(scenario,"landscape cast=false large=true");
            scenario.onActivity(activity->activity.getOnBackPressedDispatcher().onBackPressed());
            expect(scenario,"portrait cast=true large=false");
        }
    }
}
