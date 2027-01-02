package com.bplus.surveynavigator;

// Survey Navigator - GPLv3-or-later. See LICENSE.
import static org.junit.Assert.*;
import android.view.View;
import java.nio.charset.Charset;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** Jan 3, the systematic sweep: every DXF entity type his drawings can carry, what the reader makes of each,
    what the SurPad export does with it, and whether a declared codepage survives. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33, qualifiers="w360dp-h760dp-xxhdpi")
public class Round144Test {

    /** A drawing with one of each entity type a survey CAD file carries. */
    private static String drawing(String nameText, String codeText) { return drawing(nameText, codeText, "ANSI_1252"); }
    private static String drawing(String nameText, String codeText, String codepage) {
        StringBuilder d = new StringBuilder();
        d.append("0\r\nSECTION\r\n2\r\nHEADER\r\n9\r\n$INSUNITS\r\n70\r\n6\r\n9\r\n$DWGCODEPAGE\r\n3\r\n").append(codepage).append("\r\n0\r\nENDSEC\r\n");
        d.append("0\r\nSECTION\r\n2\r\nTABLES\r\n0\r\nTABLE\r\n2\r\nLAYER\r\n");
        d.append("0\r\nLAYER\r\n2\r\nSVY\r\n62\r\n6\r\n70\r\n0\r\n");
        d.append("0\r\nLAYER\r\n2\r\nName\r\n62\r\n7\r\n70\r\n0\r\n");
        d.append("0\r\nLAYER\r\n2\r\nCode\r\n62\r\n7\r\n70\r\n0\r\n");
        d.append("0\r\nLAYER\r\n2\r\nSHAPES\r\n62\r\n3\r\n70\r\n0\r\n");
        d.append("0\r\nENDTAB\r\n0\r\nENDSEC\r\n");
        d.append("0\r\nSECTION\r\n2\r\nBLOCKS\r\n");
        d.append("0\r\nBLOCK\r\n2\r\nSYMBOL\r\n70\r\n0\r\n10\r\n0.0\r\n20\r\n0.0\r\n");
        d.append("0\r\nLINE\r\n8\r\nSHAPES\r\n10\r\n0.0\r\n20\r\n0.0\r\n11\r\n2.0\r\n21\r\n0.0\r\n");
        d.append("0\r\nENDBLK\r\n");
        d.append("0\r\nENDSEC\r\n");
        d.append("0\r\nSECTION\r\n2\r\nENTITIES\r\n");
        // point with its name and code labels beside it
        d.append("0\r\nPOINT\r\n8\r\nSVY\r\n10\r\n530000.0\r\n20\r\n2367000.0\r\n30\r\n75.0\r\n");
        d.append("0\r\nTEXT\r\n8\r\nName\r\n10\r\n530000.0\r\n20\r\n2367000.0\r\n40\r\n0.3\r\n1\r\n").append(nameText).append("\r\n");
        d.append("0\r\nTEXT\r\n8\r\nCode\r\n10\r\n530000.0\r\n20\r\n2366999.4\r\n40\r\n0.3\r\n1\r\n").append(codeText).append("\r\n");
        // a second point with no labels
        d.append("0\r\nPOINT\r\n8\r\nSVY\r\n10\r\n530050.0\r\n20\r\n2367050.0\r\n30\r\n76.0\r\n");
        // plain line
        d.append("0\r\nLINE\r\n8\r\nSHAPES\r\n10\r\n530000.0\r\n20\r\n2367000.0\r\n11\r\n530010.0\r\n21\r\n2367010.0\r\n");
        // polyline with a bulge (an arc segment)
        d.append("0\r\nLWPOLYLINE\r\n8\r\nSHAPES\r\n90\r\n3\r\n70\r\n1\r\n");
        d.append("10\r\n530000.0\r\n20\r\n2367020.0\r\n42\r\n0.5\r\n");
        d.append("10\r\n530010.0\r\n20\r\n2367020.0\r\n");
        d.append("10\r\n530010.0\r\n20\r\n2367030.0\r\n");
        // old-style POLYLINE/VERTEX
        d.append("0\r\nPOLYLINE\r\n8\r\nSHAPES\r\n66\r\n1\r\n70\r\n0\r\n");
        d.append("0\r\nVERTEX\r\n8\r\nSHAPES\r\n10\r\n530020.0\r\n20\r\n2367020.0\r\n");
        d.append("0\r\nVERTEX\r\n8\r\nSHAPES\r\n10\r\n530030.0\r\n20\r\n2367030.0\r\n");
        d.append("0\r\nSEQEND\r\n8\r\nSHAPES\r\n");
        // circle, arc, ellipse, spline
        d.append("0\r\nCIRCLE\r\n8\r\nSHAPES\r\n10\r\n530040.0\r\n20\r\n2367040.0\r\n40\r\n5.0\r\n");
        d.append("0\r\nARC\r\n8\r\nSHAPES\r\n10\r\n530060.0\r\n20\r\n2367040.0\r\n40\r\n5.0\r\n50\r\n0.0\r\n51\r\n90.0\r\n");
        d.append("0\r\nELLIPSE\r\n8\r\nSHAPES\r\n10\r\n530080.0\r\n20\r\n2367040.0\r\n11\r\n5.0\r\n21\r\n0.0\r\n40\r\n0.5\r\n41\r\n0.0\r\n42\r\n6.283185307\r\n");
        d.append("0\r\nSPLINE\r\n8\r\nSHAPES\r\n70\r\n8\r\n71\r\n3\r\n72\r\n3\r\n73\r\n2\r\n74\r\n0\r\n");
        d.append("10\r\n530090.0\r\n20\r\n2367050.0\r\n10\r\n530095.0\r\n20\r\n2367060.0\r\n10\r\n530100.0\r\n20\r\n2367050.0\r\n");
        // block insert
        d.append("0\r\nINSERT\r\n8\r\nSHAPES\r\n2\r\nSYMBOL\r\n10\r\n530110.0\r\n20\r\n2367050.0\r\n");
        // a hatch with a square boundary
        d.append("0\r\nHATCH\r\n8\r\nSHAPES\r\n2\r\nSOLID\r\n70\r\n1\r\n91\r\n1\r\n92\r\n1\r\n72\r\n0\r\n73\r\n1\r\n93\r\n4\r\n");
        d.append("10\r\n530120.0\r\n20\r\n2367000.0\r\n10\r\n530130.0\r\n20\r\n2367000.0\r\n10\r\n530130.0\r\n20\r\n2367010.0\r\n10\r\n530120.0\r\n20\r\n2367010.0\r\n");
        d.append("97\r\n0\r\n75\r\n0\r\n76\r\n1\r\n98\r\n0\r\n");
        // a free note that is not a name or a code
        d.append("0\r\nMTEXT\r\n8\r\nSHAPES\r\n10\r\n530000.0\r\n20\r\n2367060.0\r\n40\r\n0.5\r\n1\r\nNOTE 1\r\n");
        d.append("0\r\nENDSEC\r\n0\r\nEOF\r\n");
        return d.toString();
    }

    private static void collect(View v, java.util.List<View> out) { out.add(v); if (v instanceof android.view.ViewGroup) { android.view.ViewGroup g = (android.view.ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out); } }

    @Test public void everyEntityTypeIsRead() {
        Importer.Result r = Importer.parseDxf(drawing("1", "SPH"));
        System.out.println("SWEEP points=" + r.points.size() + " lines=" + r.lines.size() + " texts=" + r.texts.size() + " blocks=" + r.blocks.size() + " inserts=" + r.inserts.size());
        Map<String, Integer> kinds = new TreeMap<>();
        for (Importer.Line l : r.lines) kinds.merge(l.kind == null || l.kind.isEmpty() ? "plain" : l.kind, 1, Integer::sum);
        System.out.println("SWEEP kinds=" + kinds + " pointLayers=" + r.points.get(0).layer);
        assertEquals("two points", 2, r.points.size());
        assertEquals("the name comes from its label", "1", r.points.get(0).name);
        assertEquals("and the code from the Code layer", "SPH", r.points.get(0).code);
        assertEquals("the second point has no code", "", r.points.get(1).code == null ? "" : r.points.get(1).code);
        assertEquals("one block definition", 1, r.blocks.size());
        assertEquals("one insert", 1, r.inserts.size());
        assertEquals("the free note stays a text", 1, r.texts.size());
        assertTrue("the circle is a circle: " + kinds, kinds.containsKey("C"));
        assertTrue("the arc is an arc: " + kinds, kinds.containsKey("A"));
        // the hatch is parsed without taking the file down; the kind it lands as is reported above
        assertTrue("the polyline and the old-style polyline are there: " + kinds,
                kinds.getOrDefault("plain", 0) >= 2);
    }

    /** Whatever the reader makes of them, the SurPad export must write a shape for every one and say what it drops. */
    @Test public void theExportKeepsEveryShapeKind() throws Exception {
        Importer.Result r = Importer.parseDxf(drawing("1", "SPH"));
        // through the app's own export path, which is where circles, arcs and hatches become polylines
        MainActivity act = Robolectric.buildActivity(MainActivity.class).setup().get();
        CadImportData.populate(act.store, r, "sweep.dxf", null, Crs.fromKey("UTM:38"), false);
        int shapes = act.store.lines.size();
        Class<?> k = Class.forName("com.bplus.surveynavigator.MainActivity$ExportCfg");
        java.lang.reflect.Constructor<?> ctor = k.getDeclaredConstructors()[0]; ctor.setAccessible(true);
        Object c = ctor.newInstance();
        java.lang.reflect.Field f;
        f = k.getDeclaredField("format"); f.setAccessible(true); f.set(c, "pd");
        f = k.getDeclaredField("crs"); f.setAccessible(true); f.set(c, Crs.fromKey("UTM:38"));
        f = k.getDeclaredField("name"); f.setAccessible(true); f.set(c, "sweep");
        java.lang.reflect.Method ex = MainActivity.class.getDeclaredMethod("doExport", k);
        ex.setAccessible(true); ex.invoke(act, c);
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks();
        java.lang.reflect.Field pb = MainActivity.class.getDeclaredField("pendingBytes"); pb.setAccessible(true);
        byte[] data = (byte[]) pb.get(act);
        if (data == null) {   // the notice sheet is up: accept it
            android.app.Dialog d = org.robolectric.shadows.ShadowDialog.getLatestDialog();
            java.util.List<View> all = new java.util.ArrayList<>(); collect(d.getWindow().getDecorView(), all);
            for (View v : all) if (v instanceof android.widget.TextView && "Continue".contentEquals(((android.widget.TextView) v).getText())) {
                View cl = v; while (cl != null && !cl.hasOnClickListeners()) { if (!(cl.getParent() instanceof View)) { cl = null; break; } cl = (View) cl.getParent(); }
                if (cl != null) cl.performClick();
            }
            org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks();
            data = (byte[]) pb.get(act);
        }
        assertNotNull("the export produced a file", data);
        java.io.File out = new java.io.File(RuntimeEnvironment.getApplication().getCacheDir(), "sweep.pd");
        java.nio.file.Files.write(out.toPath(), data);
        EsurveyPd.Project back = EsurveyPd.read(out);
        System.out.println("SWEEP PD points=" + back.points.size() + " entities=" + back.lines.size());
        assertEquals("both points travel", 2, back.points.size());
        assertTrue("every shape the app holds became an entity: app had " + shapes + ", file has " + back.lines.size(),
                back.lines.size() >= shapes);
        for (EsurveyPdCore.PdLine l : back.lines) assertTrue("each one is a decoded polyline", l.convertible());
        assertEquals("the point code travels", "SPH", back.points.get(0).code);
    }

    /** A file saved on an Arabic or Chinese Windows machine declares its codepage; the labels must survive it. */
    @Test public void aDeclaredCodepageIsHonoured() {
        String arabic = drawing("نقطة", "صنف", "ANSI_1256");
        byte[] bytes;
        try { bytes = arabic.getBytes(Charset.forName("windows-1256")); }
        catch (Exception e) { bytes = arabic.getBytes(Charset.forName("UTF-8")); }
        String decoded = IncomingCad.decode(bytes);
        Importer.Result r = Importer.parseDxf(decoded);
        System.out.println("SWEEP ARABIC name=" + r.points.get(0).name + " code=" + r.points.get(0).code);
        assertEquals("the Arabic name survives the codepage", "نقطة", r.points.get(0).name);
        assertEquals("and the code", "صنف", r.points.get(0).code);
    }

    @Test public void utf8FilesStillRead() {
        Importer.Result r = Importer.parseDxf(IncomingCad.decode(drawing("1", "SPH").getBytes(Charset.forName("UTF-8"))));
        assertEquals("1", r.points.get(0).name);
        assertEquals("SPH", r.points.get(0).code);
    }
}
