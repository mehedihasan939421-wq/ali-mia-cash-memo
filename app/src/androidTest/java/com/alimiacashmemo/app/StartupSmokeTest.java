package com.alimiacashmemo.app;

import android.app.Activity;
import android.content.Intent;
import android.test.InstrumentationTestCase;
import org.json.JSONArray;
import org.json.JSONObject;

public class StartupSmokeTest extends InstrumentationTestCase {
    public void testLauncherStartsAndAllThreePlumbingCatalogsDecode() throws Exception {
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
        assertEquals("Third page must be named pvc-cpvc-upvc", "pvc-cpvc-upvc", main.pageName(2));
        assertEquals("First page must contain exactly 22 products", 22, MainActivity.FIRST_PAGE_PRODUCTS.length);
        assertEquals("First page capacity must match its product count", 22, MainActivity.FIRST_PAGE_SIZE);
        assertEquals("Second page must contain exactly 26 products", 26, MainActivity.SECOND_PAGE_PRODUCTS.length);
        assertEquals("Second page capacity must match its product count", 26, MainActivity.SECOND_PAGE_SIZE);
        assertEquals("New memo must contain exactly 151 catalog rows", 151, main.items().length());
        assertEquals("First page must display exactly 22 rows", 22, main.pageEnd(0) - main.pageStart(0));
        assertEquals("Second page must start after the first 22 products", 22, main.pageStart(1));
        assertEquals("Second page must display exactly 26 rows", 26, main.pageEnd(1) - main.pageStart(1));
        assertEquals("Third page must contain exactly 37 products", 37, MainActivity.THIRD_PAGE_PRODUCTS.length);
        assertEquals("Third page capacity must match its product count", 37, MainActivity.THIRD_PAGE_SIZE);
        assertEquals("Third page must start after 22 + 26 products", 48, main.pageStart(2));
        assertEquals("Third page must display exactly 37 rows", 37, main.pageEnd(2) - main.pageStart(2));
        assertEquals("Fourth page must start at row 86", 85, main.pageStart(3));
        assertEquals("Fourth page must display exactly 44 rows", 44, main.pageEnd(3) - main.pageStart(3));
        assertEquals("Fifth page must start at row 130", 129, main.pageStart(4));
        assertEquals("Fifth page must display exactly 22 rows", 22, main.pageEnd(4) - main.pageStart(4));
        for (int i = 0; i < MainActivity.FIRST_PAGE_PRODUCTS.length; i++) {
            assertEquals("First-page product row " + (i + 1), MainActivity.FIRST_PAGE_PRODUCTS[i], main.items().optJSONObject(i).optString("description"));
        }
        for (int i = 0; i < MainActivity.SECOND_PAGE_PRODUCTS.length; i++) {
            assertEquals("Second-page product row " + (i + 1), MainActivity.SECOND_PAGE_PRODUCTS[i], main.items().optJSONObject(MainActivity.FIRST_PAGE_SIZE + i).optString("description"));
        }
        for (int i = 0; i < MainActivity.THIRD_PAGE_PRODUCTS.length; i++) {
            assertEquals("Third-page product row " + (i + 1), MainActivity.THIRD_PAGE_PRODUCTS[i], main.items().optJSONObject(MainActivity.FIRST_PAGE_SIZE + MainActivity.SECOND_PAGE_SIZE + i).optString("description"));
        }
        assertFalse("MainActivity is unexpectedly finishing", activity.isFinishing());
        activity.finish();
    }

    public void testV7MemoDropsOldSecondAndThirdPagesAndKeepsLaterPages() throws Exception {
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
        JSONObject oldThirdPageFirst = legacyRows.getJSONObject(54);
        oldThirdPageFirst.put("description", "old-third-page-first-product");
        oldThirdPageFirst.put("quantity", "4");
        oldThirdPageFirst.put("amount", "888");
        JSONObject oldMemo = new JSONObject();
        oldMemo.put("items", legacyRows);
        oldMemo.put("pageLayoutVersion", 7);
        oldMemo.put("catalogVersion", 7);
        oldMemo.put("page", 1);
        main.memo = oldMemo;
        main.ensurePageRows();

        assertEquals("Migrated memo must have exactly 151 active rows", 151, main.items().length());
        assertFalse("Old second-page data must not be archived", main.memo.has("retiredSecondPageRows"));
        assertEquals("New second-page row 1 must use the requested catalog", MainActivity.SECOND_PAGE_PRODUCTS[0], main.items().getJSONObject(22).optString("description"));
        assertEquals("New second-page row 1 must not inherit old quantities", "", main.items().getJSONObject(22).optString("quantity"));
        assertEquals("New second-page row 1 must not inherit old amounts", "", main.items().getJSONObject(22).optString("amount"));
        assertEquals("Old third-page description must be removed", MainActivity.THIRD_PAGE_PRODUCTS[0], main.items().getJSONObject(48).optString("description"));
        assertEquals("Old third-page quantity must be removed", "", main.items().getJSONObject(48).optString("quantity"));
        assertEquals("Old third-page amount must be removed", "", main.items().getJSONObject(48).optString("amount"));
        assertEquals("Fourth page must shift to the new row 86", "legacy-row-81", main.items().getJSONObject(85).optString("description"));
        assertEquals("Fifth page must shift to the new row 130", "legacy-row-125", main.items().getJSONObject(129).optString("description"));
        assertEquals("Archived old second-page totals must not be included in the new memo", "0", main.num(main.sum()));
        assertEquals("Second page must still have exactly 26 rows", 26, main.pageEnd(1) - main.pageStart(1));
        assertEquals("Third page must have exactly 37 rows", 37, main.pageEnd(2) - main.pageStart(2));
        assertFalse("Old third-page data must not be archived", main.memo.has("retiredThirdPageRows"));
        activity.finish();
    }

    public void testV8MemoStartsWithCleanSecondAndThirdPagesAndKeepsLaterPages() throws Exception {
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

        assertEquals("Migrated v8 memo must have exactly 151 active rows", 151, main.items().length());
        assertFalse("Old second-page data must not be archived", main.memo.has("retiredSecondPageRows"));
        assertEquals("Second page row 1 must use the new catalog", MainActivity.SECOND_PAGE_PRODUCTS[0], main.items().getJSONObject(22).optString("description"));
        assertEquals("Second page row 1 quantity must be empty", "", main.items().getJSONObject(22).optString("quantity"));
        assertEquals("Second page row 1 amount must be empty", "", main.items().getJSONObject(22).optString("amount"));
        assertEquals("Old third-page description must be replaced", MainActivity.THIRD_PAGE_PRODUCTS[0], main.items().getJSONObject(48).optString("description"));
        assertEquals("Old third-page quantity must be cleared", "", main.items().getJSONObject(48).optString("quantity"));
        assertEquals("Old third-page amount must be cleared", "", main.items().getJSONObject(48).optString("amount"));
        assertEquals("Fourth page data must shift to its new row", "old-v8-row-75", main.items().getJSONObject(85).optString("description"));
        assertEquals("Fifth page data must shift to its new row", "old-v8-row-119", main.items().getJSONObject(129).optString("description"));
        assertEquals("Discarded old second-page amount must not enter totals", "0", main.num(main.sum()));
        activity.finish();
    }

    public void testV9MemoDropsOldThirdPageAndKeepsSecondFourthAndFifthPages() throws Exception {
        Intent intent = new Intent(getInstrumentation().getTargetContext(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity activity = getInstrumentation().startActivitySync(intent);
        getInstrumentation().waitForIdleSync();
        MainActivity main = (MainActivity) activity;

        JSONArray oldRows = new JSONArray();
        for (int i = 0; i < 141; i++) {
            JSONObject row = new JSONObject();
            row.put("description", "old-v9-row-" + i);
            row.put("quantity", "");
            row.put("amount", "");
            oldRows.put(row);
        }
        JSONObject oldSecond = oldRows.getJSONObject(22);
        oldSecond.put("description", MainActivity.SECOND_PAGE_PRODUCTS[0]);
        oldSecond.put("quantity", "2");
        oldSecond.put("amount", "200");
        JSONObject oldThird = oldRows.getJSONObject(48);
        oldThird.put("description", "old-v9-third-page-product");
        oldThird.put("quantity", "5");
        oldThird.put("amount", "700");
        JSONObject oldMemo = new JSONObject();
        oldMemo.put("items", oldRows);
        oldMemo.put("pageLayoutVersion", 9);
        oldMemo.put("catalogVersion", 9);
        oldMemo.put("page", 2);
        main.memo = oldMemo;
        main.ensurePageRows();

        assertEquals("Migrated v9 memo must have exactly 151 rows", 151, main.items().length());
        assertEquals("Second page quantity must be retained", "2", main.items().getJSONObject(22).optString("quantity"));
        assertEquals("Second page amount must be retained", "200", main.items().getJSONObject(22).optString("amount"));
        assertEquals("Old third-page description must be discarded", MainActivity.THIRD_PAGE_PRODUCTS[0], main.items().getJSONObject(48).optString("description"));
        assertEquals("Old third-page quantity must be cleared", "", main.items().getJSONObject(48).optString("quantity"));
        assertEquals("Old third-page amount must be cleared", "", main.items().getJSONObject(48).optString("amount"));
        assertEquals("Fourth page data must move to row 86", "old-v9-row-75", main.items().getJSONObject(85).optString("description"));
        assertEquals("Fifth page data must move to row 130", "old-v9-row-119", main.items().getJSONObject(129).optString("description"));
        assertFalse("Old third-page data must not be archived", main.memo.has("retiredThirdPageRows"));
        assertEquals("Discarded third-page amount must not enter totals", "200", main.num(main.sum()));
        assertEquals("Third page must have exactly 37 rows", 37, main.pageEnd(2) - main.pageStart(2));
        activity.finish();
    }

}
