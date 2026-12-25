package it.mourad.arabiatv;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.mourad.radiomaroc.RadioService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Drives the radio service the way Android Auto and the phone screen do. */
@RunWith(AndroidJUnit4.class)
@androidx.annotation.OptIn(markerClass=androidx.media3.common.util.UnstableApi.class)
public class RadioServiceTest {
    private final Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
    private ActivityScenario<com.mourad.radiomaroc.MainActivity> screen;
    private MediaController controller;

    private static void onMain(Runnable action){InstrumentationRegistry.getInstrumentation().runOnMainSync(action);}
    private boolean waitFor(Predicate<Player> condition) {
        AtomicBoolean done=new AtomicBoolean();long deadline=SystemClock.elapsedRealtime()+15000;
        while(!done.get()&&SystemClock.elapsedRealtime()<deadline){onMain(()->done.set(condition.test(controller)));if(!done.get())SystemClock.sleep(200);}
        return done.get();
    }
    private static boolean isStation(Player player,String id){return player.getCurrentMediaItem()!=null&&id.equals(player.getCurrentMediaItem().mediaId);}
    private static MediaItem spoken(String query) {
        return new MediaItem.Builder().setRequestMetadata(new MediaItem.RequestMetadata.Builder().setSearchQuery(query).build()).build();
    }
    @Before public void connect() throws Exception {
        screen=ActivityScenario.launch(com.mourad.radiomaroc.MainActivity.class);
        controller=new MediaController.Builder(context,new SessionToken(context,new ComponentName(context,RadioService.class)))
            .setApplicationLooper(android.os.Looper.getMainLooper()).buildAsync().get(20,TimeUnit.SECONDS);
    }
    @After public void disconnect() {
        if(controller!=null)onMain(()->{controller.stop();controller.release();});
        context.stopService(new Intent(context,RadioService.class));
        if(screen!=null)screen.close();
    }
    @Test public void voiceRequestSelectsTheStationAndUnknownOnesAreIgnored() {
        onMain(()->{controller.setMediaItem(spoken("metti Hit Radio"));controller.prepare();});
        assertTrue("Voice search did not select HIT Radio",waitFor(player->isStation(player,"hit_radio")&&player.getMediaItemCount()==22));
        onMain(()->controller.setMediaItem(new MediaItem.Builder().setMediaId("unknown-station").build()));
        assertTrue("Unknown item replaced the station",waitFor(player->isStation(player,"hit_radio")));
    }
    @Test public void playButtonAndNextWorkAgainAfterThePlayerStopped() {
        onMain(()->{controller.setMediaItem(spoken("Radio Mars"));controller.prepare();controller.play();});
        assertTrue(waitFor(player->isStation(player,"radio_mars")&&player.getPlaybackState()!=Player.STATE_IDLE));
        // After stop() the player is idle, exactly as after a network error.
        onMain(()->controller.stop());
        assertTrue(waitFor(player->player.getPlaybackState()==Player.STATE_IDLE));
        send(RadioService.ACTION_TOGGLE);
        assertTrue("Play did not restart the radio",waitFor(player->player.getPlaybackState()!=Player.STATE_IDLE&&player.getPlayWhenReady()&&isStation(player,"radio_mars")));
        onMain(()->controller.stop());
        assertTrue(waitFor(player->player.getPlaybackState()==Player.STATE_IDLE));
        send(RadioService.ACTION_NEXT);
        assertTrue("Next did not restart the radio",waitFor(player->player.getPlaybackState()!=Player.STATE_IDLE&&isStation(player,"hit_radio")));
    }
    private void send(String action){screen.onActivity(activity->activity.startService(new Intent(activity,RadioService.class).setAction(action)));}
}
