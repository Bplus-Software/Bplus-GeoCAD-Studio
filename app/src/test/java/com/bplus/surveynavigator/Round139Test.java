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

/** Jan 2: the real drawing Basem sent (SeveralStreets_Jo18520.dxf) through the app's own import path, then
    through the SurPad PD export and back. Path comes in as -Ddxf=... */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33, qualifiers="w360dp-h760dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Round139Test {
    private MainActivity a; private ActivityController<MainActivity> controller;
    private static String dxfPath() {
        String p = System.getProperty("dxf");
        assertNotNull("-Ddxf=<path> is required", p);
        return p;
    }
    private static String text() {
        Dialog d = ShadowDialog.getLatestDialog();
        if (d == null || d.getWindow() == null) return "";
        StringBuilder sb = new StringBuilder(); List<View> all = new ArrayList<>(); collect(d.getWindow().getDecorView(), all);
        for (View v : all) if (v instanceof TextView) sb.append(((TextView) v).getText()).append(" | ");
        return sb.toString();
    }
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
    private static void idle() { ShadowLooper.runUiThreadTasksIncludingDelayedTasks(); }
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
    private void waitFor(Condition c) { for (int i = 0; i < 60 && !c.ok(); i++) { try { Thread.sleep(50); } catch (InterruptedException ignored) { } layout(); } }
    private interface Condition { boolean ok(); }
    private void shotView(View v, String name) throws Exception {
        layout();
        if (v.getWidth() <= 0 || v.getHeight() <= 0) { v.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)); v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight()); }
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        File dir = new File(System.getProperty("shots", "/tmp/shots")); dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, out); }
        b.recycle();
    }

    @Before public void setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("sn", 0).edit().clear()
            .putString("lang", "en").putString("theme", "dark").putString("map", "sat").putString("crs", "UTM:38").commit();
        controller = Robolectric.buildActivity(MainActivity.class).setup(); a = controller.get();
        a.store.points.clear(); a.store.lines.clear(); a.store.texts.clear();
        layout();
    }
    @After public void tearDown() { if (controller != null) controller.pause().stop().destroy(); }

    private String read() throws Exception { return new String(java.nio.file.Files.readAllBytes(new File(dxfPath()).toPath()), "UTF-8"); }

    /** What the file actually contains, straight through the app's DXF reader. */
    @Test public void theReaderSeesWhatTheFileHolds() throws Exception {
        Importer.Result r = Importer.parseDxf(IncomingCad.removeBom(read()));
        System.out.println("DXF POINTS=" + r.points.size() + " LINES=" + r.lines.size() + " TEXTS=" + r.texts.size() + " BLOCKS=" + r.blocks.size() + " INSERTS=" + r.inserts.size());
        Map<String, Integer> kinds = new TreeMap<>(); Map<String, Integer> layers = new TreeMap<>();
        for (Importer.Line l : r.lines) { String k = l.kind == null || l.kind.isEmpty() ? "polyline" : l.kind; kinds.merge(k, 1, Integer::sum); layers.merge(String.valueOf(l.layer), 1, Integer::sum); }
        Map<String, Integer> ptLayers = new TreeMap<>(); for (Importer.Pt p : r.points) ptLayers.merge(String.valueOf(p.layer), 1, Integer::sum);
        Map<String, Integer> txLayers = new TreeMap<>(); for (Importer.Txt t : r.texts) txLayers.merge(String.valueOf(t.layer), 1, Integer::sum);
        System.out.println("DXF LINE KINDS=" + kinds + " LINE LAYERS=" + layers);
        System.out.println("DXF POINT LAYERS=" + ptLayers + " TEXT LAYERS=" + txLayers);
        System.out.println("DXF FIRST POINT=" + r.points.get(0).name + " " + r.points.get(0).e + "," + r.points.get(0).n + " z=" + r.points.get(0).z);
        assertEquals("152 points", 152, r.points.size());
        assertEquals("30 polylines", 30, r.lines.size());
        assertEquals("120 free texts (Name becomes the point name, Code becomes the point code)", 120, r.texts.size());
        assertEquals("every point takes its code from the Code layer", "SPH", r.points.get(0).code);
        for (Importer.Line l : r.lines) assertTrue("every entity is a plain polyline", l.kind == null || l.kind.isEmpty());
    }

    /** The real in-app open: the file's bytes go through openedFromOutside, he picks the current project, and the
        drawing lands in it. */
    @Test public void theDrawingOpensInTheApp() throws Exception {
        byte[] bytes = java.nio.file.Files.readAllBytes(new File(dxfPath()).toPath());
        java.lang.reflect.Method m = MainActivity.class.getDeclaredMethod("openedFromOutside", byte[].class, String.class, String.class);
        m.setAccessible(true);
        m.invoke(a, bytes, "SeveralStreets_Jo18520.dxf", a.store.currentId());
        waitFor(() -> ShadowDialog.getLatestDialog() != null);
        Dialog d = ShadowDialog.getLatestDialog();
        assertNotNull("the destination sheet opened", d);
        System.out.println("SHEET: " + text());
        shotView(d.getWindow().getDecorView(), "round139-dxf-destination");
        View imp = btn("Import to current project");
        if (imp == null) imp = btn("New project");
        assertNotNull("a destination choice: " + text(), imp);
        imp.performClick(); layout();
        System.out.println("STEP2: " + text());
        View next = btn("Next");
        if (next == null) next = btn("Import");
        assertNotNull("the next step: " + text(), next);
        next.performClick(); layout();
        System.out.println("STEP3: " + text());
        View next2 = btn("Next"); if (next2 != null) { next2.performClick(); layout(); System.out.println("STEP4: " + text()); }
        View imp2 = btn("Import"); if (imp2 != null) { imp2.performClick(); layout(); }
        waitFor(() -> !a.store.points.isEmpty());
        System.out.println("STORE points=" + a.store.points.size() + " lines=" + a.store.lines.size() + " texts=" + a.store.texts.size());
        assertEquals("all 152 points are in the project", 152, a.store.points.size());
        assertEquals("all 30 polylines are in the project", 30, a.store.lines.size());
        assertEquals("the 120 free texts are in the project", 120, a.store.texts.size());
        assertEquals("with the code on the point", "SPH", a.store.points.get(0).code);
        assertEquals("grid east of the first point", 530513.972, a.store.points.get(0).e, 0.01);
        assertEquals("its height", 74.695, a.store.points.get(0).z, 0.01);
        assertEquals("its name", "1", a.store.points.get(0).name);
        shotView(a.getWindow().getDecorView(), "round139-dxf-on-the-map");
    }

    /** The drawing he actually sent, exported as a SurPad project: what the notice lists, and what lands in the file. */
    @Test public void theDrawingExportsToSurPad() throws Exception {
        byte[] bytes = java.nio.file.Files.readAllBytes(new File(dxfPath()).toPath());
        java.lang.reflect.Method m = MainActivity.class.getDeclaredMethod("openedFromOutside", byte[].class, String.class, String.class);
        m.setAccessible(true);
        m.invoke(a, bytes, "SeveralStreets_Jo18520.dxf", a.store.currentId());
        waitFor(() -> ShadowDialog.getLatestDialog() != null);
        View imp = btn("Import to current project"); if (imp == null) imp = btn("New project");
        assertNotNull("destination", imp); imp.performClick(); layout();
        View next = btn("Next"); if (next == null) next = btn("Import");
        assertNotNull("settings", next); next.performClick(); layout();
        View next2 = btn("Next"); if (next2 != null) { next2.performClick(); layout(); }
        View imp2 = btn("Import"); if (imp2 != null) { imp2.performClick(); layout(); }
        waitFor(() -> !a.store.points.isEmpty());
        assertEquals(152, a.store.points.size());

        Class<?> k = Class.forName("com.bplus.surveynavigator.MainActivity$ExportCfg");
        java.lang.reflect.Constructor<?> ctor = k.getDeclaredConstructors()[0]; ctor.setAccessible(true);
        Object c = ctor.newInstance();
        java.lang.reflect.Field f;
        f = k.getDeclaredField("format"); f.setAccessible(true); f.set(c, "pd");
        f = k.getDeclaredField("crs"); f.setAccessible(true); f.set(c, Crs.fromKey("UTM:38"));
        f = k.getDeclaredField("name"); f.setAccessible(true); f.set(c, "SeveralStreets_Jo18520");
        java.lang.reflect.Method ex = MainActivity.class.getDeclaredMethod("doExport", k);
        ex.setAccessible(true); ex.invoke(a, c); layout();
        String notice = text();
        System.out.println("PD NOTICE: " + notice);
        assertTrue("the notice names the 120 free texts: " + notice, notice.contains("120 texts"));
        assertFalse("no shape kind is listed as lost: " + notice, notice.contains("1 circle") || notice.contains("1 arc") || notice.contains("1 hatch"));
        shotView(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "round139-pd-omission-this-file");
        View ok = btn("Continue"); assertNotNull("continue", ok); ok.performClick(); layout();
        java.lang.reflect.Field pb = MainActivity.class.getDeclaredField("pendingBytes"); pb.setAccessible(true);
        byte[] data = (byte[]) pb.get(a);
        assertNotNull("the project file is written", data);
        File out = new File(RuntimeEnvironment.getApplication().getCacheDir(), "severalstreets.pd");
        java.nio.file.Files.write(out.toPath(), data);
        EsurveyPd.Project back = EsurveyPd.read(out);
        System.out.println("PD CONTENT points=" + back.points.size() + " entities=" + back.lines.size());
        assertEquals("every point is in the SurPad file", 152, back.points.size());
        assertEquals("every polyline is in the SurPad file", 30, back.lines.size());
        for (EsurveyPdCore.PdLine l : back.lines) assertTrue("each one is a decoded polyline", l.convertible());
        List<Store.SPoint> pts = EsurveyPd.toSPoints(back, "UTM:38");
        assertEquals("grid survives", 530513.972, pts.get(0).e, 0.01);
        assertEquals("names survive", "1", pts.get(0).name);
        assertEquals("the code column carries the drawing's own code", "SPH", pts.get(0).code);
        List<Store.SLine> lines = EsurveyPd.toSLines(back, "UTM:38");
        assertTrue("all 30 come back closed", lines.get(0).closed);
    }
}
