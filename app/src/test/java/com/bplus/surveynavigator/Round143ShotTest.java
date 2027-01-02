package com.bplus.surveynavigator;

// Survey Navigator - GPLv3-or-later. See LICENSE.
import static org.junit.Assert.*;
import android.app.Dialog;
import android.graphics.*;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.*;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

/** Jan 3: his drawing as he reads it - name and code on every point, and the line colours he drew.
    These are the pictures for the round. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33, qualifiers="w360dp-h760dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Round143ShotTest {
    private MainActivity a; private ActivityController<MainActivity> controller;
    private static void idle() { ShadowLooper.runUiThreadTasksIncludingDelayedTasks(); }
    private static void collect(View v, List<View> out) { out.add(v); if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out); } }
    private static View btn(String label) {
        Dialog d = ShadowDialog.getLatestDialog();
        if (d == null || d.getWindow() == null) return null;
        List<View> all = new ArrayList<>(); collect(d.getWindow().getDecorView(), all);
        for (View v : all) {
            boolean m = (v instanceof TextView && label.contentEquals(((TextView) v).getText())) || label.contentEquals(String.valueOf(v.getContentDescription()));
            if (!m) continue;
            View c = v; while (c != null && !c.hasOnClickListeners()) { if (!(c.getParent() instanceof View)) { c = null; break; } c = (View) c.getParent(); }
            if (c != null) return c;
        }
        return null;
    }
    private void layout() {
        View v = a.getWindow().getDecorView();
        v.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(2280, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, 1080, 2280); idle();
        Dialog d = ShadowDialog.getLatestDialog();
        if (d != null && d.isShowing() && d.getWindow() != null && d.getWindow().getDecorView() != null) {
            View dv = d.getWindow().getDecorView();
            dv.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(2280, View.MeasureSpec.AT_MOST));
            dv.layout(0, 0, 1080, dv.getMeasuredHeight());
        }
        idle();
    }
    private void shot(String name) throws Exception {
        layout();
        View v = a.getWindow().getDecorView();
        if (v.getWidth() <= 0 || v.getHeight() <= 0) { v.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(2280, View.MeasureSpec.EXACTLY)); v.layout(0, 0, 1080, 2280); }
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        File dir = new File(System.getProperty("shots", "/tmp/shots")); dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, out); }
        b.recycle();
    }

    private void openHisDrawing(String imp1, String nextL, String impL) throws Exception {
        String path = System.getProperty("dxf");
        assertNotNull("-Ddxf", path);
        byte[] bytes = java.nio.file.Files.readAllBytes(new File(path).toPath());
        java.lang.reflect.Method m = MainActivity.class.getDeclaredMethod("openedFromOutside", byte[].class, String.class, String.class);
        m.setAccessible(true);
        m.invoke(a, bytes, "SeveralStreets_Jo18520.dxf", a.store.currentId());
        for (int i = 0; i < 60 && ShadowDialog.getLatestDialog() == null; i++) { try { Thread.sleep(50); } catch (InterruptedException ignored) { } layout(); }
        View imp = btn(imp1); assertNotNull("destination: " + imp1, imp); imp.performClick(); layout();
        View next = btn(nextL); assertNotNull("settings: " + nextL, next); next.performClick(); layout();
        View next2 = btn(nextL); if (next2 != null) { next2.performClick(); layout(); }
        View imp2 = btn(impL); if (imp2 != null) { imp2.performClick(); layout(); }
        for (int i = 0; i < 60 && a.store.points.isEmpty(); i++) { try { Thread.sleep(50); } catch (InterruptedException ignored) { } layout(); }
        assertEquals(152, a.store.points.size());
    }

    @Test public void hisDrawingWithNameAndCode() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("sn", 0).edit().clear()
            .putString("lang", "en").putString("theme", "dark").putString("map", "sat").putString("crs", "UTM:38")
            .putBoolean("labNum", true).putBoolean("labCode", true).putBoolean("labZ", false).commit();
        controller = Robolectric.buildActivity(MainActivity.class).setup(); a = controller.get();
        a.store.points.clear(); a.store.lines.clear(); a.store.texts.clear();
        layout();
        openHisDrawing("Import to current project", "Next", "Import");
        assertEquals("the code is on the point", "SPH", a.store.points.get(0).code);
        assertEquals("labels read name and code", "1 · SPH", MapLabels.horizontal(a.store.points.get(0), a.store.prefs));
        a.afterEdit(); layout();
        View fab = a.getWindow().getDecorView().findViewWithTag("map-fit-work");
        assertNotNull("the fit button", fab); fab.performClick(); layout(); layout();
        shot("round143-name-and-code");
        controller.pause().stop().destroy();
    }

    @Test public void hisDrawingInArabic() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("sn", 0).edit().clear()
            .putString("lang", "ar").putString("theme", "dark").putString("map", "sat").putString("crs", "UTM:38")
            .putBoolean("labNum", true).putBoolean("labCode", true).putBoolean("labZ", false).commit();
        controller = Robolectric.buildActivity(MainActivity.class).setup(); a = controller.get();
        a.store.points.clear(); a.store.lines.clear(); a.store.texts.clear();
        layout();
        openHisDrawing("استيراد إلى المشروع الحالي", "التالي", "استيراد");
        a.afterEdit(); layout();
        View fab2 = a.getWindow().getDecorView().findViewWithTag("map-fit-work");
        if (fab2 != null) { fab2.performClick(); layout(); layout(); }
        shot("round143-name-and-code-ar");
        controller.pause().stop().destroy();
    }
}
