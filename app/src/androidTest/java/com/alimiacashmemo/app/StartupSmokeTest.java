package com.alimiacashmemo.app;

import android.app.Activity;
import android.content.Intent;
import android.test.InstrumentationTestCase;
import org.json.JSONArray;
import org.json.JSONObject;

public class StartupSmokeTest extends InstrumentationTestCase {
    private MainActivity launchMain() throws Exception {
        Intent intent = new Intent(getInstrumentation().getTargetContext(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity activity = getInstrumentation().startActivitySync(intent);
        assertNotNull("MainActivity did not launch", activity);
        getInstrumentation().waitForIdleSync();
        MainActivity main = (MainActivity) activity;
        assertFalse("MainActivity fell back to the startup-error screen", main.startupUiFailed);
        assertNotNull("Main screen was not created", main.root);
        return main;
    }

    private JSONArray legacyRows(int count, String prefix) throws Exception {
        JSONArray rows = new JSONArray();
        for (int i = 0; i < count; i++) {
            JSONObject row = new JSONObject();
            row.put("description", prefix + "-row-" + i);
            row.put("quantity", "");
            row.put("amount", "");
            rows.put(row);
        }
        return rows;
    }

    private void setEntry(JSONArray rows, int index, String description, String quantity, String amount) throws Exception {
        JSONObject row = rows.getJSONObject(index);
        row.put("description", description);
        row.put("quantity", quantity);
        row.put("amount", amount);
    }

    private void verifyOldFourthAndFifthPagesWereReplaced(
            MainActivity main, JSONArray oldRows, int layoutVersion, int catalogVersion,
            int oldFourthStart, int oldFifthStart, int expectedTotal, boolean keepSecondPage
    ) throws Exception {
        setEntry(oldRows, oldFourthStart, "old-fourth-page-product", "4", "800");
        setEntry(oldRows, oldFifthStart, "old-fifth-page-product", "3", "300");
        if (keepSecondPage) {
            setEntry(oldRows, MainActivity.FIRST_PAGE_SIZE, "old-second-page-product", "2", "200");
        }
        JSONObject oldMemo = new JSONObject();
        oldMemo.put("items", oldRows);
        oldMemo.put("pageLayoutVersion", layoutVersion);
        oldMemo.put("catalogVersion", catalogVersion);
        oldMemo.put("page", 3);
        main.memo = oldMemo;

        main.ensurePageRows();

        assertEquals("Migrated memo must have exactly 145 active rows", 145, main.items().length());
        assertEquals("Fourth page name must be upvc", "upvc", main.pageName(3));
        assertEquals("Fourth page must start at row 86", 85, main.pageStart(3));
        assertEquals("Fourth page must contain exactly 30 products", 30, MainActivity.FOURTH_PAGE_PRODUCTS.length);
        assertEquals("Fourth page capacity must match the 30 products", 30, main.pageEnd(3) - main.pageStart(3));
        assertEquals("Fifth page must start at row 116", 115, main.pageStart(4));
        assertEquals("Fifth page name must be Plumbing হিসাব", "প্লাম্বিং হিসাব", main.pageName(4));
        assertEquals("Fifth page must contain exactly 30 rows", 30, MainActivity.FIFTH_PAGE_PRODUCTS.length);
        assertEquals("Fifth page capacity must match the 30 products", 30, main.pageEnd(4) - main.pageStart(4));
        assertEquals("Fourth page serial must restart at 1", 1, main.serialForIndex(85));
        assertEquals("Fourth page last serial must be 30", 30, main.serialForIndex(114));
        assertEquals("Fifth page serial must restart at 1", 1, main.serialForIndex(115));

        for (int i = 0; i < MainActivity.FOURTH_PAGE_PRODUCTS.length; i++) {
            JSONObject row = main.items().getJSONObject(85 + i);
            assertEquals("UPVC product row " + (i + 1), MainActivity.FOURTH_PAGE_PRODUCTS[i], row.optString("description"));
            assertEquals("UPVC row quantity must be empty " + (i + 1), "", row.optString("quantity"));
            assertEquals("UPVC row amount must be empty " + (i + 1), "", row.optString("amount"));
        }
        for (int i = 0; i < MainActivity.FIFTH_PAGE_PRODUCTS.length; i++) {
            JSONObject row = main.items().getJSONObject(115 + i);
            assertEquals("Plumbing product row " + (i + 1), MainActivity.FIFTH_PAGE_PRODUCTS[i], row.optString("description"));
            assertEquals("Plumbing row quantity must be empty " + (i + 1), "", row.optString("quantity"));
            assertEquals("Plumbing row amount must be empty " + (i + 1), "", row.optString("amount"));
        }
        assertEquals("Fifth page serial must restart at 1", 1, main.serialForIndex(115));
        assertEquals("Fifth page last serial must be 30", 30, main.serialForIndex(144));
        assertEquals("Only preserved first-four-page amounts should remain in totals", String.valueOf(expectedTotal), main.num(main.sum()));
        assertFalse("Old fifth-page data must not be archived", main.memo.has("retiredFifthPageRows"));
        if (keepSecondPage) {
            assertEquals("Earlier second-page amount must be preserved", "200", main.items().getJSONObject(22).optString("amount"));
        } else {
            assertEquals("Replaced second-page amount must be cleared", "", main.items().getJSONObject(22).optString("amount"));
        }
    }

    public void testLauncherStartsAndAllFiveCatalogsHaveExactRows() throws Exception {
        MainActivity main = launchMain();
        assertNotNull("Toilet product image did not decode", main.toiletArtwork);
        assertNotNull("Motor product image did not decode, including fallback", main.waterPumpArtwork);
        assertEquals("Page 1 name", "CPVC-UPVC", main.pageName(0));
        assertEquals("Page 2 name", "Pvc-cpvc-upvc", main.pageName(1));
        assertEquals("Page 3 name", "pvc-cpvc-upvc", main.pageName(2));
        assertEquals("Page 4 name", "upvc", main.pageName(3));
        assertEquals("Page 5 name", "প্লাম্বিং হিসাব", main.pageName(4));
        assertEquals("Page 1 product count", 22, MainActivity.FIRST_PAGE_PRODUCTS.length);
        assertEquals("Page 2 product count", 26, MainActivity.SECOND_PAGE_PRODUCTS.length);
        assertEquals("Page 3 product count", 37, MainActivity.THIRD_PAGE_PRODUCTS.length);
        assertEquals("Page 4 product count", 30, MainActivity.FOURTH_PAGE_PRODUCTS.length);
        assertEquals("Page 5 product count", 30, MainActivity.FIFTH_PAGE_PRODUCTS.length);
        assertEquals("Memo must contain exactly 145 product rows", 145, main.items().length());
        int[] starts = {0, 22, 48, 85, 115};
        int[] counts = {22, 26, 37, 30, 30};
        String[][] products = {
            MainActivity.FIRST_PAGE_PRODUCTS, MainActivity.SECOND_PAGE_PRODUCTS,
            MainActivity.THIRD_PAGE_PRODUCTS, MainActivity.FOURTH_PAGE_PRODUCTS,
            MainActivity.FIFTH_PAGE_PRODUCTS
        };
        for (int page = 0; page < products.length; page++) {
            assertEquals("Page " + (page + 1) + " start", starts[page], main.pageStart(page));
            assertEquals("Page " + (page + 1) + " row count", counts[page], main.pageEnd(page) - main.pageStart(page));
            for (int i = 0; i < products[page].length; i++) {
                assertEquals("Page " + (page + 1) + " product " + (i + 1),
                        products[page][i], main.items().getJSONObject(starts[page] + i).optString("description"));
            }
        }
        assertFalse("MainActivity is unexpectedly finishing", main.isFinishing());
        main.finish();
    }

    public void testVersion11MigrationReplacesOldFifthPage() throws Exception {
        MainActivity main = launchMain();
        JSONArray oldRows = legacyRows(137, "old-v11");
        verifyOldFourthAndFifthPagesWereReplaced(main, oldRows, 11, 11, 85, 115, 1000, true);
        main.finish();
    }

    public void testVersion10MigrationDeletesOldFourthPageAndMovesFifthPage() throws Exception {
        MainActivity main = launchMain();
        JSONArray oldRows = legacyRows(151, "old-v10");
        verifyFourthPageWasReplacedAndFifthWasKept(main, oldRows, 10, 10, 85, 129, 500, true);
        main.finish();
    }

    public void testVersion9MigrationDeletesOldFourthPageAndMovesFifthPage() throws Exception {
        MainActivity main = launchMain();
        JSONArray oldRows = legacyRows(141, "old-v9");
        verifyFourthPageWasReplacedAndFifthWasKept(main, oldRows, 9, 9, 75, 119, 500, true);
        main.finish();
    }

    public void testVersion8MigrationDeletesOldFourthPageAndMovesFifthPage() throws Exception {
        MainActivity main = launchMain();
        JSONArray oldRows = legacyRows(141, "old-v8");
        verifyFourthPageWasReplacedAndFifthWasKept(main, oldRows, 8, 8, 75, 119, 300, false);
        main.finish();
    }

    public void testVersion7MigrationDeletesOldFourthPageAndMovesFifthPage() throws Exception {
        MainActivity main = launchMain();
        JSONArray oldRows = legacyRows(147, "old-v7");
        verifyFourthPageWasReplacedAndFifthWasKept(main, oldRows, 7, 7, 81, 125, 300, false);
        main.finish();
    }
}
