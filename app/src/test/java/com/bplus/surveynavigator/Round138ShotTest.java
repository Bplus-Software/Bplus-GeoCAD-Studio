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

/** Jan 2: the export sheet's omission notice, English and Arabic - the picture Basem sees before 1.0.117 goes up. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33, qualifiers="w360dp-h760dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Round138ShotTest {
    private MainActivity a; private ActivityController<MainActivity> controller;

    @Before public void setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("sn", 0).edit().clear()
            .putString("lang", "en").putString("theme", "dark").putString("map", "sat").putString("crs", "UTM:38").commit();
        controller = Robolectric.buildActivity(MainActivity.class).setup(); a = controller.get();
        layout();
        mixedDrawing(a);
    }
    @After public void tearDown() { if (controller != null) controller.pause().stop().destroy(); }

    private void mixedDrawing(MainActivity a) {
        a.store.points.clear(); a.store.lines.clear(); a.store.texts.clear();
        Store.SPoint p = new Store.SPoint(); p.name = "1"; p.e = 529000; p.n = 2364900; p.z = 10; p.hasZ = true; p.crs = "UTM:38"; p.code = "MH"; p.layer = "0";
        a.store.points.add(p);
        Store.SLine poly = new Store.SLine(); poly.crs = "UTM:38"; poly.layer = "WALL";
        for (double[] c : new double[][]{{529000, 2364900}, {529030, 2364900}, {529030, 2364930}}) poly.pts.add(new double[]{c[0], c[1], 10});
        a.store.lines.add(poly);
        Store.SLine circle = new Store.SLine(); circle.crs = "UTM:38"; circle.layer = "TREE"; circle.closed = true; circle.kind = "C"; circle.param = 5;
        for (double[] c : new double[][]{{529010, 2364910}, {529020, 2364910}, {529020, 2364920}, {529010, 2364920}}) circle.pts.add(new double[]{c[0], c[1], 10});
        a.store.lines.add(circle);
        Store.SLine arc = new Store.SLine(); arc.crs = "UTM:38"; arc.layer = "ROAD"; arc.kind = "A"; arc.param = 12;
        for (double[] c : new double[][]{{529000, 2364950}, {529020, 2364950}, {529040, 2364950}}) arc.pts.add(new double[]{c[0], c[1], 10});
        a.store.lines.add(arc);
        Store.SLine hatch = new Store.SLine(); hatch.crs = "UTM:38"; hatch.layer = "FILL"; hatch.closed = true; hatch.kind = "H";
        for (double[] c : new double[][]{{529000, 2364900}, {529030, 2364900}, {529030, 2364930}}) hatch.pts.add(new double[]{c[0], c[1], 10});
        a.store.lines.add(hatch);
        Store.SLine cloud = new Store.SLine(); cloud.crs = "UTM:38"; cloud.layer = "REV"; cloud.closed = true; cloud.kind = "R"; cloud.param = 3;
        for (double[] c : new double[][]{{529000, 2364900}, {529010, 2364900}, {529010, 2364910}}) cloud.pts.add(new double[]{c[0], c[1], 10});
        a.store.lines.add(cloud);
        for (int i = 0; i < 2; i++) {
            Store.SText t = new Store.SText(); t.crs = "UTM:38"; t.layer = "TXT"; t.text = "NOTE " + (i + 1);
            t.e = 529000 + i * 10; t.n = 2364900; t.h = 2; a.store.texts.add(t);
        }
        a.afterEdit();
    }

    private void layout() {
        View v = a.getWindow().getDecorView();
        v.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(2280, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, 1080, 2280); ShadowLooper.runUiThreadTasksIncludingDelayedTasks();
        Dialog d = ShadowDialog.getLatestDialog();
        if (d != null && d.isShowing() && d.getWindow() != null && d.getWindow().getDecorView() != null) {
            View dv = d.getWindow().getDecorView();
            dv.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(2280, View.MeasureSpec.AT_MOST));
            dv.layout(0, 0, 1080, dv.getMeasuredHeight());
        }
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks();
    }
    private static void collect(View v, List<View> out) { out.add(v); if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out); } }
    private static String latestText() {
        Dialog d = ShadowDialog.getLatestDialog();
        if (d == null || d.getWindow() == null) return "";
        StringBuilder sb = new StringBuilder(); List<View> all = new ArrayList<>(); collect(d.getWindow().getDecorView(), all);
        for (View v : all) if (v instanceof TextView) sb.append(((TextView) v).getText()).append(" | ");
        return sb.toString();
    }
    private void shotDialog(String name) throws Exception {
        layout();
        Dialog d = ShadowDialog.getLatestDialog(); assertNotNull("a dialog is up", d);
        View v = d.getWindow().getDecorView();
        if (v.getWidth() <= 0 || v.getHeight() <= 0) { v.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)); v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight()); }
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        File dir = new File(System.getProperty("shots", "/tmp/shots")); dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, out); }
        b.recycle();
    }
    private void exportPd() throws Exception {
        Class<?> k = Class.forName("com.bplus.surveynavigator.MainActivity$ExportCfg");
        java.lang.reflect.Constructor<?> ctor = k.getDeclaredConstructors()[0]; ctor.setAccessible(true);
        Object c = ctor.newInstance();
        java.lang.reflect.Field f;
        f = k.getDeclaredField("format"); f.setAccessible(true); f.set(c, "pd");
        f = k.getDeclaredField("crs"); f.setAccessible(true); f.set(c, Crs.fromKey("UTM:38"));
        f = k.getDeclaredField("name"); f.setAccessible(true); f.set(c, "Project_1-UTM-38");
        java.lang.reflect.Method m = MainActivity.class.getDeclaredMethod("doExport", k);
        m.setAccessible(true); m.invoke(a, c);
        layout();
    }

    @Test public void theOmissionNoticeInEnglish() throws Exception {
        exportPd();
        assertTrue("the notice is up: " + latestText(), latestText().contains("will be left out"));
        shotDialog("round138-pd-omission");
    }

    @Test public void theOmissionNoticeInArabic() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("sn", 0).edit().putString("lang", "ar").apply();
        controller.pause().stop().destroy();
        controller = Robolectric.buildActivity(MainActivity.class).setup(); a = controller.get(); layout();
        mixedDrawing(a);
        exportPd();
        String text = latestText();
        assertTrue("the Arabic notice is up: " + text, text.contains("سيتم تخطي"));
        shotDialog("round138-pd-omission-ar");
    }
}
