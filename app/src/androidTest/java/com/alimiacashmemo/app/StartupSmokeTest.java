package com.alimiacashmemo.app;

import android.app.Activity;
import android.content.Intent;
import android.test.InstrumentationTestCase;
import org.json.JSONArray;
import org.json.JSONObject;

public class StartupSmokeTest extends InstrumentationTestCase {
    public void testLauncherStartsAndBothPlumbingCatalogsDecode() throws Exception {
        Intent intent = new Intent(getInstrumentation().getTargetContext(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity activity = getInstrumentation().startActivitySync(intent);
        assertNotNull("MainActivity did not launch", activity);
        getInstrumentation().waitForIdleSync();
        MainActivity main = (MainActivity) activity;
        assertFalse("MainActivity fell back to the startup-error screen", main.startupUiFailed);
        assertNotNull("Main screen was not created", main.root);
        assertNotNull("Toilet product image did not decode", main.toiletArtwork);
        assertNotNull("Motor product image did not decode, including fallback", main.waterPumpArtwork);

        assertEquals("First page must be named CPVC-UPVC", "CPVC-UPVC", main.pageName(0));
        assertEquals("Second page must be named Pvc-cpvc-upvc", "Pvc-cpvc-upvc", main.pageName(1));
        assertEquals("First page must contain exactly 22 products", 22, MainActivity.FIRST_PAGE_PRODUCTS.length);
        assertEquals("First page capacity must match its product count", 22, MainActivity.FIRST_PAGE_SIZE);
        assertEquals("Second page must contain exactly 26 products", 26, MainActivity.SECOND_PAGE_PRODUCTS.length);
        assertEquals("Second page capacity must match its product count", 26, MainActivity.SECOND_PAGE_SIZE);
        assertEquals("New memo must contain exactly 141 catalog rows", 141, main.items().length());
        assertEquals("First page must display exactly 22 rows", 22, main.pageEnd(0) - main.pageStart(0));
        assertEquals("Second page must start after the first 22 products", 22, main.pageStart(1));
        assertEquals("Second page must display exactly 26 rows", 26, main.pageEnd(1) - main.pageStart(1));
        assertEquals("Third page must display exactly 27 rows", 27, main.pageEnd(2) - main.pageStart(2));
        assertEquals("Fourth page must display exactly 44 rows", 44, main.pageEnd(3) - main.pageStart(3));
        assertEquals("Fifth page must display exactly 22 rows", 22, main.pageEnd(4) - main.pageStart(4));
        for (int i = 0; i < MainActivity.FIRST_PAGE_PRODUCTS.length; i++) {
            assertEquals("First-page product row " + (i + 1), MainActivity.FIRST_PAGE_PRODUCTS[i], main.items().optJSONObject(i).optString("description"));
        }
        for (int i = 0; i < MainActivity.SECOND_PAGE_PRODUCTS.length; i++) {
            assertEquals("Second-page product row " + (i + 1), MainActivity.SECOND_PAGE_PRODUCTS[i], main.items().optJSONObject(MainActivity.FIRST_PAGE_SIZE + i).optString("description"));
        }
        assertFalse("MainActivity is unexpectedly finishing", activity.isFinishing());
        activity.finish();
    }

    public void testV7MemoDropsOldSecondPageAndKeepsLaterPages() throws Exception {
        Intent intent = new Intent(getInstrumentation().getTargetContext(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity activity = getInstrumentation().startActivitySync(intent);
        getInstrumentation().waitForIdleSync();
        MainActivity main = (MainActivity) activity;

        JSONArray legacyRows = new JSONArray();
        for (int i = 0; i < 147; i++) {
            JSONObject row = new JSONObject();
            row.put("description", "legacy-row-" + i);
            row.put("quantity", "");
            row.put("amount", "");
            legacyRows.put(row);
        }
        JSONObject oldSecondPageFirst = legacyRows.getJSONObject(22);
        oldSecondPageFirst.put("description", "old-second-page-first-product");
        oldSecondPageFirst.put("quantity", "3");
        oldSecondPageFirst.put("amount", "999");
        JSONObject oldMemo = new JSONObject();
        oldMemo.put("items", legacyRows);
        oldMemo.put("pageLayoutVersion", 7);
        oldMemo.put("catalogVersion", 7);
        oldMemo.put("page", 1);
        main.memo = oldMemo;
        main.ensurePageRows();

        assertEquals("Migrated memo must have exactly 141 active rows", 141, main.items().length());
        assertFalse("Old second-page data must not be archived", main.memo.has("retiredSecondPageRows"));
        assertEquals("New second-page row 1 must use the requested catalog", MainActivity.SECOND_PAGE_PRODUCTS[0], main.items().getJSONObject(22).optString("description"));
        assertEquals("New second-page row 1 must not inherit old quantities", "", main.items().getJSONObject(22).optString("quantity"));
        assertEquals("New second-page row 1 must not inherit old amounts", "", main.items().getJSONObject(22).optString("amount"));
        assertEquals("Third page must shift to the new row 49", "legacy-row-54", main.items().getJSONObject(48).optString("description"));
        assertEquals("Fourth page must shift to the new row 76", "legacy-row-81", main.items().getJSONObject(75).optString("description"));
        assertEquals("Fifth page must shift to the new row 120", "legacy-row-125", main.items().getJSONObject(119).optString("description"));
        assertEquals("Archived old second-page totals must not be included in the new memo", "0", main.num(main.sum()));
        assertEquals("Second page must still have exactly 26 rows", 26, main.pageEnd(1) - main.pageStart(1));
        activity.finish();
    }

    public void testV8MemoStartsWithCleanSecondPageAndKeepsOtherPages() throws Exception {
        Intent intent = new Intent(getInstrumentation().getTargetContext(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity activity = getInstrumentation().startActivitySync(intent);
        getInstrumentation().waitForIdleSync();
        MainActivity main = (MainActivity) activity;

        JSONArray oldRows = new JSONArray();
        for (int i = 0; i < 141; i++) {
            JSONObject row = new JSONObject();
            row.put("description", "old-v8-row-" + i);
            row.put("quantity", "");
            row.put("amount", "");
            oldRows.put(row);
        }
        JSONObject oldSecondPageFirst = oldRows.getJSONObject(22);
        oldSecondPageFirst.put("description", "old-v8-second-page-product");
        oldSecondPageFirst.put("quantity", "7");
        oldSecondPageFirst.put("amount", "500");
        JSONObject oldMemo = new JSONObject();
        oldMemo.put("items", oldRows);
        oldMemo.put("pageLayoutVersion", 8);
        oldMemo.put("catalogVersion", 8);
        oldMemo.put("retiredSecondPageRows", new JSONArray().put(oldSecondPageFirst));
        oldMemo.put("page", 1);
        main.memo = oldMemo;
        main.ensurePageRows();

        assertEquals("Migrated v8 memo must have exactly 141 active rows", 141, main.items().length());
        assertFalse("Old second-page data must not be archived", main.memo.has("retiredSecondPageRows"));
        assertEquals("Second page row 1 must use the new catalog", MainActivity.SECOND_PAGE_PRODUCTS[0], main.items().getJSONObject(22).optString("description"));
        assertEquals("Second page row 1 quantity must be empty", "", main.items().getJSONObject(22).optString("quantity"));
        assertEquals("Second page row 1 amount must be empty", "", main.items().getJSONObject(22).optString("amount"));
        assertEquals("Third page data must remain in place", "old-v8-row-48", main.items().getJSONObject(48).optString("description"));
        assertEquals("Fourth page data must remain in place", "old-v8-row-75", main.items().getJSONObject(75).optString("description"));
        assertEquals("Fifth page data must remain in place", "old-v8-row-119", main.items().getJSONObject(119).optString("description"));
        assertEquals("Discarded old second-page amount must not enter totals", "0", main.num(main.sum()));
        activity.finish();
    }
}
