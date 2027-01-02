package com.bplus.surveynavigator;

// Survey Navigator - GPLv3-or-later. See LICENSE.
import static org.junit.Assert.*;
import android.app.Dialog;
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
import org.robolectric.shadows.ShadowToast;

/** Jan 2, his screenshot: a DXF opened from WhatsApp, "Save to a new project" then "Save project" ends in
    "Could not save the drawing as a new project". Reproduce the save step on a real drawing and find the throw. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33, qualifiers="w360dp-h760dp-xxhdpi")
public class Round140Test {
    private MainActivity a; private ActivityController<MainActivity> controller;
    private static String dxfPath() { return System.getProperty("dxf"); }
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
        idle();
    }
    @After public void tearDown() { if (controller != null) controller.pause().stop().destroy(); }

    private Importer.Result parse() throws Exception {
        String text = new String(java.nio.file.Files.readAllBytes(new File(dxfPath()).toPath()), "UTF-8");
        return Importer.parseDxf(IncomingCad.removeBom(text));
    }

    /** The save itself, called the way nameDrawingProject calls it, with the throw printed instead of swallowed. */
    @Test public void theSaveStepOfANewProject() throws Exception {
        Importer.Result r = parse();
        Crs crs = Crs.fromKey("UTM:38");
        Store drawing = a.store.detachedDrawing("AlSanabel-DES2026_Asbuilt", crs);
        String made = null;
        Throwable thrown = null;
        try {
            CadImportData.populate(drawing, r, "AlSanabel-DES2026_Asbuilt.dxf", null, crs, false);
            made = drawing.saveDetachedDrawing();
        } catch (Throwable t) { thrown = t; }
        if (thrown != null) thrown.printStackTrace();
        System.out.println("DETACHED SAVE: id=" + made + " thrown=" + thrown + " points=" + drawing.points.size() + " lines=" + drawing.lines.size() + " texts=" + drawing.texts.size() + " inserts=" + drawing.inserts.size() + " blocks=" + drawing.blocks.size());
        assertNull("the detached save threw: " + thrown, thrown);
        assertNotNull("a project id came back", made);
        assertTrue("the project file exists", new File(RuntimeEnvironment.getApplication().getFilesDir(), "projects/" + made + ".json").isFile());
    }

    /** The whole flow he used: the drawing sheet's third choice, the name sheet, then "Save project". */
    @Test public void saveToANewProjectFromTheDrawingSheet() throws Exception {
        Importer.Result r = parse();
        java.lang.reflect.Method m = MainActivity.class.getDeclaredMethod("finishDrawingChoice",
                Importer.Result.class, String.class, String.class, Class.forName("com.bplus.surveynavigator.MainActivity$DrawingDestination"),
                Crs.class, boolean.class, Set.class, Class.forName("com.bplus.surveynavigator.MainActivity$DrawingFormat"));
        m.setAccessible(true);
        Object dest = null;
        for (Object o : Class.forName("com.bplus.surveynavigator.MainActivity$DrawingDestination").getEnumConstants())
            if (o.toString().equals("NEW")) dest = o;
        Object fmt = null;
        for (Object o : Class.forName("com.bplus.surveynavigator.MainActivity$DrawingFormat").getEnumConstants())
            if (o.toString().equals("DXF")) fmt = o;
        assertNotNull(dest); assertNotNull(fmt);
        int before = a.store.projects().size();
        m.invoke(a, r, "AlSanabel-DES2026_Asbuilt.dxf", a.store.currentId(), dest, Crs.fromKey("UTM:38"), false, null, fmt);
        idle();
        View save = btn("Save project");
        assertNotNull("the name sheet is up", save);
        save.performClick();
        for (int i = 0; i < 60 && a.store.projects().size() == before; i++) { try { Thread.sleep(50); } catch (InterruptedException ignored) { } idle(); }
        System.out.println("FLOW: projects before=" + before + " after=" + a.store.projects().size() + " toast=" + ShadowToast.getTextOfLatestToast());
        assertEquals("a new project was created", before + 1, a.store.projects().size());
    }

    /** A drawing with one degenerate vertex (a coordinate that overflows to infinity) must not stop the save.
        This is the shape of the failure he hit: the save thread threw and the sheet only said "could not save". */
    @Test public void aDegenerateVertexDoesNotBlockTheSave() throws Exception {
        StringBuilder d = new StringBuilder();
        d.append("0\r\nSECTION\r\n2\r\nHEADER\r\n9\r\n$INSUNITS\r\n70\r\n6\r\n0\r\nENDSEC\r\n");
        d.append("0\r\nSECTION\r\n2\r\nENTITIES\r\n");
        d.append("0\r\nPOINT\r\n8\r\nSurveyPoint\r\n10\r\n530000.0\r\n20\r\n2367000.0\r\n30\r\n75.0\r\n");
        d.append("0\r\nLWPOLYLINE\r\n8\r\nSVY_0\r\n90\r\n3\r\n70\r\n1\r\n");
        d.append("10\r\n530000.0\r\n20\r\n2367000.0\r\n");
        d.append("10\r\n1e999\r\n20\r\n2367010.0\r\n");
        d.append("10\r\n530010.0\r\n20\r\n2367010.0\r\n");
        d.append("0\r\nENDSEC\r\n0\r\nEOF\r\n");
        Importer.Result r = Importer.parseDxf(d.toString());
        System.out.println("DEGENERATE PARSE: points=" + r.points.size() + " lines=" + r.lines.size()
                + " verts=" + (r.lines.isEmpty() ? 0 : r.lines.get(0).pts.size()));
        if (!r.lines.isEmpty()) for (double[] v : r.lines.get(0).pts) System.out.println("  vertex " + v[0] + "," + v[1]);
        Crs crs = Crs.fromKey("UTM:38");
        Store drawing = a.store.detachedDrawing("Degenerate", crs);
        Throwable thrown = null; String made = null;
        try {
            CadImportData.populate(drawing, r, "degenerate.dxf", null, crs, false);
            made = drawing.saveDetachedDrawing();
        } catch (Throwable t) { thrown = t; t.printStackTrace(); }
        assertNull("the save threw on a degenerate vertex: " + thrown, thrown);
        assertNotNull("a project id came back", made);
        for (Store.SLine l : drawing.lines) for (double[] v : l.pts)
            assertTrue("every stored vertex is finite: " + v[0] + "," + v[1], Double.isFinite(v[0]) && Double.isFinite(v[1]));
    }

    /** A degenerate number anywhere in the drawing must not cost him the save: org.json refuses NaN, so the writer
        has to keep it out. */
    @Test public void degenerateNumbersDoNotBlockTheSave() throws Exception {
        Crs crs = Crs.fromKey("UTM:38");
        Store d = a.store.detachedDrawing("Degenerate numbers", crs);
        Store.SPoint p = new Store.SPoint(); p.name = "1"; p.e = 530000; p.n = 2367000; p.z = Double.NaN; p.hasZ = true; p.crs = "UTM:38"; d.points.add(p);
        Store.SLine l = new Store.SLine(); l.crs = "UTM:38"; l.layer = "0";
        l.pts.add(new double[]{530000, 2367000}); l.pts.add(new double[]{Double.NaN, 2367010}); l.pts.add(new double[]{530010, 2367010});
        d.lines.add(l);
        Store.SText t = new Store.SText(); t.crs = "UTM:38"; t.layer = "0"; t.text = "x"; t.e = 530000; t.n = 2367000; t.h = Double.NaN; d.texts.add(t);
        Throwable thrown = null; String made = null;
        try { made = d.saveDetachedDrawing(); } catch (Throwable x) { thrown = x; x.printStackTrace(); }
        assertNull("the save threw on a degenerate number: " + thrown, thrown);
        assertNotNull("the project was written", made);
    }

    /** A repair must be counted and said out loud: a dropped vertex or a zeroed elevation is not a faithful import. */
    @Test public void repairsAreCountedAndReported() throws Exception {
        Crs crs = Crs.fromKey("UTM:38");
        Store d = a.store.detachedDrawing("Repairs", crs);
        Store.SPoint p = new Store.SPoint(); p.name = "1"; p.e = 530000; p.n = 2367000; p.z = Double.NaN; p.hasZ = true; p.crs = "UTM:38"; d.points.add(p);
        Store.SLine l = new Store.SLine(); l.crs = "UTM:38"; l.layer = "0";
        l.pts.add(new double[]{530000, 2367000}); l.pts.add(new double[]{Double.NaN, 2367010}); l.pts.add(new double[]{530010, 2367010});
        d.lines.add(l);
        final int[] told = {-1};
        d.onRepaired = n -> told[0] = n;
        String made = d.saveDetachedDrawing();
        assertNotNull("the project was written", made);
        assertEquals("the elevation and the vertex are both counted", 2, d.repaired);
        assertEquals("and the app is told the count", 2, told[0]);
    }

    /** A clean drawing reports nothing at all. */
    @Test public void aCleanSaveReportsNoRepairs() throws Exception {
        Crs crs = Crs.fromKey("UTM:38");
        Store d = a.store.detachedDrawing("Clean", crs);
        Store.SPoint p = new Store.SPoint(); p.name = "1"; p.e = 530000; p.n = 2367000; p.z = 75; p.hasZ = true; p.crs = "UTM:38"; d.points.add(p);
        Store.SLine l = new Store.SLine(); l.crs = "UTM:38"; l.layer = "0";
        l.pts.add(new double[]{530000, 2367000}); l.pts.add(new double[]{530010, 2367010});
        d.lines.add(l);
        final int[] told = {-1};
        d.onRepaired = n -> told[0] = n;
        assertNotNull(d.saveDetachedDrawing());
        assertEquals("nothing repaired", 0, d.repaired);
        assertEquals("and nothing said", -1, told[0]);
    }
}
