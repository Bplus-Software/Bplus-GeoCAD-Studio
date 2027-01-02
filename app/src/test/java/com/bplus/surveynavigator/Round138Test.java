package com.bplus.surveynavigator;

// Survey Navigator - GPLv3-or-later. See LICENSE.
import static org.junit.Assert.*;
import android.app.Dialog;
import android.content.ContentValues;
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
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

/** Jan 2, pre-upload check: a field drawing must never lose shapes quietly.
    1. Exporting to SurPad PD names every shape the format cannot hold, and writes nothing until he says continue.
    2. Saving back into a SurPad file leaves entity types we never decoded exactly as they were. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33, qualifiers="w360dp-h760dp-xxhdpi")
public class Round138Test {

    private File cache() { return RuntimeEnvironment.getApplication().getCacheDir(); }
    private static void idle() { ShadowLooper.runUiThreadTasksIncludingDelayedTasks(); }
    private static void collect(View v, List<View> out) { out.add(v); if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out); } }
    private static String latestText() {
        Dialog d = ShadowDialog.getLatestDialog();
        if (d == null || d.getWindow() == null) return "";
        StringBuilder sb = new StringBuilder(); List<View> all = new ArrayList<>(); collect(d.getWindow().getDecorView(), all);
        for (View v : all) if (v instanceof TextView) sb.append(((TextView) v).getText()).append(" | ");
        return sb.toString();
    }
    private static View latestButton(String label) {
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

    /** A drawing with every shape class SurPad cannot hold: a circle, an arc, a hatch, a revision cloud, plus texts. */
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
        for (double[] c : new double[][]{{529000, 2364950}, {529020, 2364960}, {529040, 2364950}}) arc.pts.add(new double[]{c[0], c[1], 10});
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

    private static Object cfg(String format, boolean withPoints, boolean withLines) throws Exception {
        Class<?> k = Class.forName("com.bplus.surveynavigator.MainActivity$ExportCfg");
        java.lang.reflect.Constructor<?> ctor = k.getDeclaredConstructors()[0]; ctor.setAccessible(true);
        Object c = ctor.newInstance();
        java.lang.reflect.Field f;
        f = k.getDeclaredField("format"); f.setAccessible(true); f.set(c, format);
        f = k.getDeclaredField("crs"); f.setAccessible(true); f.set(c, Crs.fromKey("UTM:38"));
        f = k.getDeclaredField("withPoints"); f.setAccessible(true); f.set(c, withPoints);
        f = k.getDeclaredField("withLines"); f.setAccessible(true); f.set(c, withLines);
        f = k.getDeclaredField("name"); f.setAccessible(true); f.set(c, "check");
        return c;
    }
    private static void runExport(MainActivity a, Object c) throws Exception {
        Class<?> k = Class.forName("com.bplus.surveynavigator.MainActivity$ExportCfg");
        java.lang.reflect.Method m = MainActivity.class.getDeclaredMethod("doExport", k);
        m.setAccessible(true); m.invoke(a, c);
        idle();
    }
    private static byte[] pendingBytes(MainActivity a) throws Exception {
        java.lang.reflect.Field f = MainActivity.class.getDeclaredField("pendingBytes");
        f.setAccessible(true); return (byte[]) f.get(a);
    }

    @Test public void theExportNamesEveryShapeSurPadCannotHoldBeforeWriting() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        mixedDrawing(a);
        runExport(a, cfg("pd", true, true));

        String text = latestText();
        assertTrue("the notice is on screen: " + text, text.contains("will be left out"));
        assertTrue("the free texts are named: " + text, text.contains("2 texts"));
        assertTrue("it says point names travel in the point table: " + text, text.contains("Point names travel in the point table"));
        assertTrue("it points at DXF/DWG instead: " + text, text.contains("DXF or DWG"));
        assertFalse("circles now travel as polylines, so they are not listed: " + text, text.contains("1 circle"));
        assertFalse("nor arcs: " + text, text.contains("1 arc"));
        assertFalse("nor hatches: " + text, text.contains("1 hatch"));
        assertNull("nothing is written before he agrees", pendingBytes(a));

        View ok = latestButton("Continue"); assertNotNull("a continue button", ok); ok.performClick(); idle();
        byte[] data = pendingBytes(a);
        assertNotNull("the file is written once he continues", data);
        File out = new File(cache(), "mixed-export.pd");
        java.nio.file.Files.write(out.toPath(), data);
        EsurveyPd.Project back = EsurveyPd.read(out);
        assertEquals("the point is in the file", 1, back.points.size());
        assertEquals("and every shape travels as a polyline: polyline, circle, arc, hatch boundary, cloud", 5, back.lines.size());
        List<Store.SLine> lines = EsurveyPd.toSLines(back, "UTM:38");
        assertEquals("the plain polyline keeps its layer and vertices", "WALL", lines.get(0).layer);
        assertEquals(3, lines.get(0).pts.size());
        // the circle is sampled around its centre and comes back closed
        Store.SLine circ = lines.get(1);
        assertEquals("the circle's layer", "TREE", circ.layer);
        assertTrue("it is closed: " + circ.pts.size(), circ.closed);
        assertTrue("sampled around the circle: " + circ.pts.size(), circ.pts.size() >= 72);
        double cx = 0, cy = 0; for (double[] v : circ.pts) { cx += v[0]; cy += v[1]; }
        cx /= circ.pts.size(); cy /= circ.pts.size();
        assertEquals("its centre east", 529010.0, cx, 0.5);
        assertEquals("its centre north", 2364910.0, cy, 0.5);
        for (double[] v : circ.pts) assertEquals("every vertex sits on the 5 m radius", 5.0, Math.hypot(v[0] - 529010, v[1] - 2364910), 0.01);
        // the arc follows its curve rather than the straight chord
        Store.SLine arcOut = lines.get(2);
        assertEquals("the arc's layer", "ROAD", arcOut.layer);
        assertTrue("the arc is sampled: " + arcOut.pts.size(), arcOut.pts.size() > 8);
        // the hatch travels as its boundary ring
        Store.SLine hatchOut = lines.get(3);
        assertTrue("the hatch boundary is closed", hatchOut.closed);
        assertEquals("with its ring", 3, hatchOut.pts.size());
        // the revision cloud keeps its bulge
        assertTrue("the cloud is sampled: " + lines.get(4).pts.size(), lines.get(4).pts.size() > 3);
    }

    @Test public void cancelWritesNothing() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        mixedDrawing(a);
        runExport(a, cfg("pd", true, true));
        View no = latestButton("Cancel"); assertNotNull("a cancel button", no); no.performClick(); idle();
        assertNull("no file was produced", pendingBytes(a));
    }

    @Test public void aPlainDrawingExportsWithoutAnyNotice() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.store.points.clear(); a.store.lines.clear(); a.store.texts.clear();
        Store.SPoint p = new Store.SPoint(); p.name = "1"; p.e = 529000; p.n = 2364900; p.z = 10; p.hasZ = true; p.crs = "UTM:38"; p.layer = "0";
        a.store.points.add(p);
        Store.SLine l = new Store.SLine(); l.crs = "UTM:38"; l.layer = "WALL";
        for (double[] c : new double[][]{{529000, 2364900}, {529030, 2364900}}) l.pts.add(new double[]{c[0], c[1], 10});
        a.store.lines.add(l);
        runExport(a, cfg("pd", true, true));
        byte[] data = pendingBytes(a);
        assertNotNull("nothing to warn about, so it just exports", data);
        assertFalse("and no dialog was raised: " + latestText(), latestText().contains("will be left out"));
    }

    /** An entity type the reader has never seen (7) and a circle (1) sit in a real SurPad file. After a save-back
        that edits a point and a polyline, both must still be there, byte for byte, with the same row ids. */
    @Test public void saveBackLeavesUndecodedEntityTypesByteForByte() throws Exception {
        File pd = new File(cache(), "unknown-types.pd");
        if (pd.exists()) pd.delete();
        SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(pd, null);
        db.execSQL("CREATE TABLE Point (ID INTEGER PRIMARY KEY,NAME CHAR,CODE CHAR,Latitude DOUBLE,Longitude DOUBLE,Altitude DOUBLE,North DOUBLE,East DOUBLE,Height DOUBLE,CoordinateType INT,PointType INT,DeleteSign INT,GPSID CHAR)");
        db.execSQL("CREATE TABLE [CadEntityTable] ([ID] INTEGER PRIMARY KEY AUTOINCREMENT, [LayerID] int, [EntityType] int, [EntityColor] int, [ValueDetails] BLOB, [CodeName] CHAR, [CodeId] CHAR, [CodeStyle] BLOB, [AutoToLineFinish] int,[SaveByCoorsysChange] int DEFAULT 1)");
        db.execSQL("CREATE TABLE [CadLayerTable] ([ID] INTEGER PRIMARY KEY AUTOINCREMENT, [LayerName] CHAR, [LayerColor] int, [Visible] BOOL, [Selectable] BOOL, [LineStyle] int)");
        db.execSQL("CREATE TABLE GPSCoordinate (ID CHAR NOT NULL, WGS84Latitude DOUBLE)");
        Crs crs = Crs.fromKey("UTM:38");
        for (int i = 0; i < 2; i++) {
            double[] ll = crs.toLatLon(529000 + i * 10, 2364900 + i * 10);
            ContentValues v = new ContentValues();
            v.put("ID", i + 1); v.put("NAME", String.valueOf(i + 1)); v.put("CODE", "MH");
            v.put("Latitude", ll[0]); v.put("Longitude", ll[1]); v.put("Altitude", 10.0);
            v.put("North", 2364900 + i * 10.0); v.put("East", 529000 + i * 10.0); v.put("Height", 10.0);
            v.put("CoordinateType", 1); v.put("PointType", 1); v.put("DeleteSign", 0); v.put("GPSID", "g" + i);
            db.insertOrThrow("Point", null, v);
        }
        db.execSQL("INSERT INTO CadLayerTable (ID,LayerName,LayerColor,Visible,Selectable,LineStyle) VALUES (1,'0',-16777216,1,1,1)");
        ContentValues lv = new ContentValues();
        lv.put("LayerID", 1); lv.put("EntityType", 2); lv.put("EntityColor", -16777216); lv.put("CodeName", "WALL"); lv.put("CodeId", "");
        lv.put("AutoToLineFinish", 0); lv.put("SaveByCoorsysChange", 1);
        List<double[]> open = new ArrayList<>();
        for (double[] c : new double[][]{{529000, 2364900}, {529040, 2364940}}) { double[] ll = crs.toLatLon(c[0], c[1]); open.add(new double[]{ll[0], ll[1], 10}); }
        lv.put("ValueDetails", EsurveyPdCore.encodeVerts(open, (byte) 1));
        db.insertOrThrow("CadEntityTable", null, lv);
        byte[] unseen = {7, 7, 7, 42, 99, 1, 2, 3, 4, 5};
        ContentValues uv = new ContentValues();
        uv.put("LayerID", 1); uv.put("EntityType", 7); uv.put("EntityColor", -16777216); uv.put("ValueDetails", unseen);
        uv.put("CodeName", "TXTSTYLE"); uv.put("CodeId", "c9"); uv.put("AutoToLineFinish", 0); uv.put("SaveByCoorsysChange", 1);
        db.insertOrThrow("CadEntityTable", null, uv);
        byte[] circle = {0, 0, 0, 9, 1, 2, 3};
        ContentValues cv = new ContentValues();
        cv.put("LayerID", 1); cv.put("EntityType", 1); cv.put("EntityColor", -16777216); cv.put("ValueDetails", circle);
        cv.put("CodeName", "TREE"); cv.put("CodeId", ""); cv.put("AutoToLineFinish", 0); cv.put("SaveByCoorsysChange", 1);
        db.insertOrThrow("CadEntityTable", null, cv);
        db.close();

        File copy = new File(cache(), "unknown-types-copy.pd");
        java.nio.file.Files.copy(pd.toPath(), copy.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);

        EsurveyPd.Project before = EsurveyPd.read(copy);
        assertEquals("three entities in the file", 3, before.lines.size());
        assertFalse("the polyline is understood", !before.lines.get(0).convertible());
        assertFalse("the unseen type is kept, not decoded", before.lines.get(1).convertible());
        assertFalse("so is the circle", before.lines.get(2).convertible());
        assertEquals("the app only shows what it can draw", 1, EsurveyPd.toSLines(before, "UTM:38").size());

        // the app edits the point and the polyline, then writes back
        EsurveyPdCore.PdPoint pt = before.points.get(0); pt.name = "EDITED"; pt.east = 529111.5;
        EsurveyPdCore.PdLine line = before.lines.get(0);
        List<double[]> moved = new ArrayList<>();
        for (double[] v : line.verts) moved.add(new double[]{v[0] + 0.00001, v[1], v[2]});
        line.verts = moved;
        int written = EsurveyPd.writeBack(copy, EsurveyPd.toSPoints(before, "UTM:38"), EsurveyPd.toSLines(before, "UTM:38"), "UTM:38");
        assertEquals("both edited rows went in", 2, written);

        SQLiteDatabase raw = SQLiteDatabase.openDatabase(copy.getPath(), null, SQLiteDatabase.OPEN_READONLY);
        try {
            try (Cursor c = raw.rawQuery("SELECT ID,EntityType,CodeName,ValueDetails FROM CadEntityTable ORDER BY ID", null)) {
                assertEquals("no entity row was lost or added", 3, c.getCount());
                c.moveToFirst();
                assertEquals("the polyline keeps its id", 1L, c.getLong(0));
                c.moveToNext();
                assertEquals("the unseen entity keeps its row id", 2L, c.getLong(0));
                assertEquals("its entity type is untouched", 7, c.getInt(1));
                assertEquals("its code is untouched", "TXTSTYLE", c.getString(2));
                assertArrayEquals("its blob is byte-for-byte the same", unseen, c.getBlob(3));
                c.moveToNext();
                assertEquals("the circle keeps its row id", 3L, c.getLong(0));
                assertEquals("and its type", 1, c.getInt(1));
                assertArrayEquals("and its blob", circle, c.getBlob(3));
            }
            try (Cursor c = raw.rawQuery("SELECT NAME,East FROM Point WHERE ID=1", null)) {
                c.moveToFirst(); assertEquals("the edited point did change", "EDITED", c.getString(0));
                assertEquals(529111.5, c.getDouble(1), 0.001);
            }
            try (Cursor c = raw.rawQuery("SELECT count(*) FROM GPSCoordinate", null)) {
                c.moveToFirst(); assertEquals("observation tables stay empty as SurPad wrote them", 0, c.getInt(0));
            }
        } finally { raw.close(); }

        EsurveyPd.Project after = EsurveyPd.read(copy);
        assertEquals("reading it back still yields the same three entities", 3, after.lines.size());
        assertFalse("and the unseen one is still not decoded", after.lines.get(1).convertible());
        assertEquals("the edit survived", "EDITED", after.points.get(0).name);
    }
}
