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
        assertEquals("The CPVC-UPVC catalog must contain exactly 22 supplied products", 22, MainActivity.FIRST_PAGE_PRODUCTS.length);
        for (int i = 0; i < MainActivity.FIRST_PAGE_PRODUCTS.length; i++) {
            assertEquals("First-page product row " + (i + 1), MainActivity.FIRST_PAGE_PRODUCTS[i], main.items().optJSONObject(i).optString("description"));
        }
        assertEquals("The final first-page row must be an empty custom-product slot", "", main.items().optJSONObject(MainActivity.FIRST_PAGE_SIZE - 1).optString("description"));

        JSONArray legacyRows = new JSONArray();
        for (int i = 0; i < MainActivity.FIRST_PAGE_SIZE; i++) {
            JSONObject row = new JSONObject();
            row.put("description", MainActivity.LEGACY_FIRST_PAGE_PRODUCTS[i]);
            row.put("quantity", "");
            row.put("amount", "");
            legacyRows.put(row);
        }
        JSONObject previouslyUsed = legacyRows.getJSONObject(0);
        previouslyUsed.put("quantity", "2");
        previouslyUsed.put("amount", "300");
        main.seedFirstPageCatalog(legacyRows);
        assertEquals("Existing entered product descriptions must be preserved", MainActivity.LEGACY_FIRST_PAGE_PRODUCTS[0], previouslyUsed.optString("description"));
        assertEquals("Unused old preset descriptions must migrate to the new catalog", MainActivity.FIRST_PAGE_PRODUCTS[1], legacyRows.getJSONObject(1).optString("description"));
        assertEquals("Unused retired 23rd preset must be cleared", "", legacyRows.getJSONObject(MainActivity.FIRST_PAGE_SIZE - 1).optString("description"));
        assertFalse("MainActivity is unexpectedly finishing", activity.isFinishing());
        activity.finish();
    }
}
