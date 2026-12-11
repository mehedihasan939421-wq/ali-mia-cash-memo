package com.alimiacashmemo.app;

import android.app.Activity;
import android.content.Intent;
import android.test.InstrumentationTestCase;
import org.json.JSONArray;
import org.json.JSONObject;

public class StartupSmokeTest extends InstrumentationTestCase {
    public void testLauncherStartsAndProductImagesDecode() throws Exception {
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
        assertEquals("The CPVC-UPVC catalog must contain exactly 22 products", 22, MainActivity.FIRST_PAGE_PRODUCTS.length);
        assertEquals("The first page capacity must match the product count", 22, MainActivity.FIRST_PAGE_SIZE);
        assertEquals("The new memo must contain exactly the 147 catalog rows", 147, main.items().length());
        assertEquals("The CPVC-UPVC page must display exactly 22 rows", 22, main.pageEnd(0) - main.pageStart(0));
        for (int i = 0; i < MainActivity.FIRST_PAGE_PRODUCTS.length; i++) {
            assertEquals("First-page product row " + (i + 1), MainActivity.FIRST_PAGE_PRODUCTS[i], main.items().optJSONObject(i).optString("description"));
        }
        assertEquals("Second page must start immediately after the 22 first-page products", 22, main.pageStart(1));
        assertEquals("Second page must have exactly its 32 products", MainActivity.SECOND_PAGE_PRODUCTS.length, main.pageEnd(1) - main.pageStart(1));
        assertEquals("Third page must have exactly its 27 products", MainActivity.THIRD_PAGE_PRODUCTS.length, main.pageEnd(2) - main.pageStart(2));
        assertEquals("Fourth page must have exactly its 44 products", MainActivity.FOURTH_PAGE_PRODUCTS.length, main.pageEnd(3) - main.pageStart(3));
        assertEquals("Fifth page must have exactly its 22 products", MainActivity.FIFTH_PAGE_PRODUCTS.length, main.pageEnd(4) - main.pageStart(4));

        JSONArray legacyRows = new JSONArray();
        for (int i = 0; i < 148; i++) {
            JSONObject row = new JSONObject();
            row.put("description", "legacy-row-" + i);
            row.put("quantity", "");
            row.put("amount", "");
            legacyRows.put(row);
        }
        JSONObject legacyExtra = legacyRows.getJSONObject(22);
        legacyExtra.put("description", "পুরোনো কাস্টম পণ্য");
        legacyExtra.put("quantity", "3");
        legacyExtra.put("amount", "999");
        JSONObject oldMemo = new JSONObject();
        oldMemo.put("items", legacyRows);
        oldMemo.put("pageLayoutVersion", 6);
        oldMemo.put("catalogVersion", 6);
        oldMemo.put("page", 0);
        main.memo = oldMemo;
        main.ensurePageRows();

        assertEquals("Migrated memo must have no extra active product row", 147, main.items().length());
        assertEquals("The old second page must shift to the new row 23", "legacy-row-23", main.items().getJSONObject(22).optString("description"));
        assertEquals("The old third page must shift without losing rows", "legacy-row-55", main.items().getJSONObject(54).optString("description"));
        assertEquals("The old fourth page must shift without losing rows", "legacy-row-82", main.items().getJSONObject(81).optString("description"));
        assertEquals("The old fifth page must shift without losing rows", "legacy-row-126", main.items().getJSONObject(125).optString("description"));
        assertEquals("Previously entered 23rd-row data must remain archived", "পুরোনো কাস্টম পণ্য", main.memo.optJSONObject("retiredFirstPageExtra").optString("description"));
        assertEquals("Archived extra-row data must not become an active bill row", "0", main.num(main.sum()));
        assertEquals("Migrated first page must still have exactly 22 rows", 22, main.pageEnd(0) - main.pageStart(0));
        assertFalse("MainActivity is unexpectedly finishing", activity.isFinishing());
        activity.finish();
    }
}
