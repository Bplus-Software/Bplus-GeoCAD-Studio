package com.bplus.surveynavigator;

// Survey Navigator - GPLv3-or-later. See LICENSE.
import static org.junit.Assert.*;
import android.view.View;
import android.view.ViewGroup;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowLooper;

/** Jan 3, his report: Settings sections come back collapsed after the app is closed and reopened.
    The state must survive a restart. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33, qualifiers="w360dp-h760dp-xxhdpi")
public class Round145Test {
    private MainActivity a; private ActivityController<MainActivity> controller;
    private static void idle() { ShadowLooper.runUiThreadTasksIncludingDelayedTasks(); }
    private static void collect(View v, List<View> out) { out.add(v); if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out); } }
    private List<View> heads(MainActivity act) {
        List<View> all = new ArrayList<>(); collect(act.getWindow().getDecorView(), all);
        List<View> out = new ArrayList<>();
        for (View v : all) if ("sec-head".equals(v.getTag())) out.add(v);
        return out;
    }
    private View bodyOf(View head) {
        View card = (View) head.getParent();
        List<View> all = new ArrayList<>(); collect(card, all);
        for (View v : all) if ("sec-body".equals(v.getTag())) return v;
        return null;
    }
    private void open(MainActivity act) throws Exception {
        java.lang.reflect.Method m = MainActivity.class.getDeclaredMethod("showTab", int.class);
        m.setAccessible(true); m.invoke(act, 3); idle();
    }

    @Before public void setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("sn", 0).edit().clear()
            .putString("lang", "en").putString("theme", "dark").putString("map", "sat").putString("crs", "UTM:38").commit();
    }
    @After public void tearDown() { if (controller != null) controller.pause().stop().destroy(); }

    @Test public void anOpenSectionStaysOpenAfterARestart() throws Exception {
        controller = Robolectric.buildActivity(MainActivity.class).setup(); a = controller.get(); idle();
        open(a);
        List<View> hs = heads(a);
        assertTrue("the settings screen has sections: " + hs.size(), hs.size() >= 2);
        View head = hs.get(1);
        View body = bodyOf(head);
        assertNotNull("the section body", body);
        assertEquals("sections start closed", View.GONE, body.getVisibility());
        head.performClick(); idle();
        assertEquals("the section opened", View.VISIBLE, body.getVisibility());
        String title = String.valueOf(head.getContentDescription());
        // the prefs hold the state
        boolean stored = false;
        for (String k : RuntimeEnvironment.getApplication().getSharedPreferences("sn", 0).getAll().keySet())
            if (k.startsWith("secOpen") && RuntimeEnvironment.getApplication().getSharedPreferences("sn", 0).getBoolean(k, false)) stored = true;
        assertTrue("the open state was stored", stored);

        controller.pause().stop().destroy(); idle();
        controller = Robolectric.buildActivity(MainActivity.class).setup(); a = controller.get(); idle();
        open(a);
        View reopened = null;
        for (View h : heads(a)) if (title.equals(String.valueOf(h.getContentDescription()))) reopened = h;
        assertNotNull("the same section is there after the restart: " + title, reopened);
        View body2 = bodyOf(reopened);
        assertEquals("and it is still open", View.VISIBLE, body2.getVisibility());
    }
}
