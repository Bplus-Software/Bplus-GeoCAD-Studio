package com.bplus.surveynavigator;

// Survey Navigator - GPLv3-or-later. See LICENSE.
import static org.junit.Assert.*;
import android.app.Dialog;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.File;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

/** Jan 3, his report: line colours did not survive the SurPad export - everything came out black.
    The PD entity row carries EntityColor, so a line keeps its own colour (ACI, true colour, or its layer's). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33, qualifiers="w360dp-h760dp-xxhdpi")
public class Round142Test {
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
    @Before public void setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("sn", 0).edit().clear()
            .putString("lang", "en").putString("theme", "dark").putString("map", "sat").putString("crs", "UTM:38").commit();
        controller = Robolectric.buildActivity(MainActivity.class).setup(); a = controller.get();
        a.store.points.clear(); a.store.lines.clear(); a.store.texts.clear(); a.store.layers.clear();
        idle();
    }
    @After public void tearDown() { if (controller != null) controller.pause().stop().destroy(); }

    private byte[] exportPd() throws Exception {
        Class<?> k = Class.forName("com.bplus.surveynavigator.MainActivity$ExportCfg");
        java.lang.reflect.Constructor<?> ctor = k.getDeclaredConstructors()[0]; ctor.setAccessible(true);
        Object c = ctor.newInstance();
        java.lang.reflect.Field f;
        f = k.getDeclaredField("format"); f.setAccessible(true); f.set(c, "pd");
        f = k.getDeclaredField("crs"); f.setAccessible(true); f.set(c, Crs.fromKey("UTM:38"));
        f = k.getDeclaredField("name"); f.setAccessible(true); f.set(c, "colours");
        java.lang.reflect.Method ex = MainActivity.class.getDeclaredMethod("doExport", k);
        ex.setAccessible(true); ex.invoke(a, c); idle();
        View ok = btn("Continue"); if (ok != null) { ok.performClick(); idle(); }
        java.lang.reflect.Field pb = MainActivity.class.getDeclaredField("pendingBytes"); pb.setAccessible(true);
        byte[] data = (byte[]) pb.get(a);
        assertNotNull("the project file was written", data);
        return data;
    }
    private File write(byte[] data, String name) throws Exception {
        File out = new File(RuntimeEnvironment.getApplication().getCacheDir(), name);
        java.nio.file.Files.write(out.toPath(), data);
        return out;
    }
    private List<int[]> entityColors(File pd) {
        List<int[]> out = new ArrayList<>();
        SQLiteDatabase db = SQLiteDatabase.openDatabase(pd.getPath(), null, SQLiteDatabase.OPEN_READONLY);
        try (Cursor c = db.rawQuery("SELECT LayerID, EntityColor FROM CadEntityTable ORDER BY ID", null)) {
            while (c.moveToNext()) out.add(new int[]{c.getInt(0), c.getInt(1)});
        }
        db.close();
        return out;
    }
    private Map<String, Integer> layerColors(File pd) {
        Map<String, Integer> out = new LinkedHashMap<>();
        SQLiteDatabase db = SQLiteDatabase.openDatabase(pd.getPath(), null, SQLiteDatabase.OPEN_READONLY);
        try (Cursor c = db.rawQuery("SELECT LayerName, LayerColor FROM CadLayerTable ORDER BY ID", null)) {
            while (c.moveToNext()) out.put(c.getString(0), c.getInt(1));
        }
        db.close();
        return out;
    }

    /** One line with an ACI colour, one with a true colour, one ByLayer on a coloured layer. */
    @Test public void eachLineKeepsItsColour() throws Exception {
        Store.SLayer green = new Store.SLayer("GREEN"); green.color = 3; a.store.layers.add(green);
        Store.SPoint p = new Store.SPoint(); p.name = "1"; p.e = 530000; p.n = 2367000; p.z = 75; p.hasZ = true; p.crs = "UTM:38"; p.layer = "0";
        a.store.points.add(p);
        Store.SLine red = new Store.SLine(); red.crs = "UTM:38"; red.layer = "0"; red.color = 1;
        red.pts.add(new double[]{530000, 2367000}); red.pts.add(new double[]{530010, 2367010});
        a.store.lines.add(red);
        Store.SLine trueGreen = new Store.SLine(); trueGreen.crs = "UTM:38"; trueGreen.layer = "0"; trueGreen.colorRgb = 0x00FF00;
        trueGreen.pts.add(new double[]{530000, 2367010}); trueGreen.pts.add(new double[]{530010, 2367020});
        a.store.lines.add(trueGreen);
        Store.SLine byLayer = new Store.SLine(); byLayer.crs = "UTM:38"; byLayer.layer = "GREEN";
        byLayer.pts.add(new double[]{530000, 2367020}); byLayer.pts.add(new double[]{530010, 2367030});
        a.store.lines.add(byLayer);

        File pd = write(exportPd(), "colours.pd");
        List<int[]> colours = entityColors(pd);
        assertEquals("three entities written", 3, colours.size());
        int redArgb = Aci.rgb(1, false), greenArgb = Aci.rgb(3, false);
        System.out.println("COLOURS red=" + Integer.toHexString(redArgb) + " green=" + Integer.toHexString(greenArgb) + " got=" + colours.get(0)[1] + "," + colours.get(1)[1] + "," + colours.get(2)[1]);
        assertEquals("the ACI line keeps its red", redArgb, colours.get(0)[1]);
        assertEquals("the true-colour line keeps its green", 0xFF00FF00, colours.get(1)[1]);
        assertEquals("the ByLayer line takes its layer's green", greenArgb, colours.get(2)[1]);
        Map<String, Integer> layers = layerColors(pd);
        assertTrue("both layers exist: " + layers, layers.containsKey("0") && layers.containsKey("GREEN"));
        assertEquals("the GREEN layer carries its colour", greenArgb, (int) layers.get("GREEN"));
        assertEquals("and each entity sits on its own layer", colours.get(2)[0], 2);
    }

    /** His SeveralStreets drawing: every polyline is ACI 6 (magenta) on layer SVY_0. */
    @Test public void hisDrawingKeepsItsMagentaLines() throws Exception {
        String path = System.getProperty("dxf");
        if (path == null) return;
        byte[] bytes = java.nio.file.Files.readAllBytes(new File(path).toPath());
        java.lang.reflect.Method m = MainActivity.class.getDeclaredMethod("openedFromOutside", byte[].class, String.class, String.class);
        m.setAccessible(true);
        m.invoke(a, bytes, "SeveralStreets_Jo18520.dxf", a.store.currentId());
        for (int i = 0; i < 60 && ShadowDialog.getLatestDialog() == null; i++) { try { Thread.sleep(50); } catch (InterruptedException ignored) { } idle(); }
        View imp = btn("Import to current project"); assertNotNull(imp); imp.performClick(); idle();
        View next = btn("Next"); assertNotNull(next); next.performClick(); idle();
        View next2 = btn("Next"); if (next2 != null) { next2.performClick(); idle(); }
        View imp2 = btn("Import"); if (imp2 != null) { imp2.performClick(); idle(); }
        for (int i = 0; i < 60 && a.store.points.isEmpty(); i++) { try { Thread.sleep(50); } catch (InterruptedException ignored) { } idle(); }
        assertEquals(30, a.store.lines.size());
        int magenta = Aci.rgb(6, false);
        assertEquals("the imported lines carry ACI 6", 6, a.store.lines.get(0).color);
        File pd = write(exportPd(), "severalstreets-colours.pd");
        List<int[]> colours = entityColors(pd);
        assertEquals(30, colours.size());
        int notMagenta = 0;
        for (int[] c : colours) if (c[1] != magenta) notMagenta++;
        System.out.println("SEVERALSTREETS COLOURS magenta=" + Integer.toHexString(magenta) + " notMagenta=" + notMagenta + " first=" + Integer.toHexString(colours.get(0)[1]) + " layers=" + layerColors(pd));
        assertEquals("every line came out magenta, none black", 0, notMagenta);
        assertEquals("on its own layer", "SVY_0", layerColors(pd).keySet().iterator().next());
    }
}
