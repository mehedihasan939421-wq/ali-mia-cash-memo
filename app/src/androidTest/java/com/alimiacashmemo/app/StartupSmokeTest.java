package com.alimiacashmemo.app;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.*;
import android.net.Uri;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import org.json.JSONArray;
import org.json.JSONObject;

@RunWith(AndroidJUnit4.class)
public class StartupSmokeTest {
    private MainActivity launchMain() throws Exception {
        Intent intent = new Intent(InstrumentationRegistry.getInstrumentation().getTargetContext(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity activity = InstrumentationRegistry.getInstrumentation().startActivitySync(intent);
        assertNotNull("MainActivity did not launch", activity);
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        MainActivity main = (MainActivity) activity;
        assertFalse("MainActivity fell back to the startup-error screen", main.startupUiFailed);
        assertNotNull("Main screen was not created", main.root);
        return main;
    }

    private boolean containsText(View view, String expected) {
        if (view instanceof TextView && expected.contentEquals(((TextView) view).getText())) return true;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (containsText(group.getChildAt(i), expected)) return true;
            }
        }
        return false;
    }

    @Test
    public void testLandlordNameAndVillageFieldsAppearAndSave() throws Exception {
        MainActivity main = launchMain();
        File target = main.memoFile(main.id());
        try {
            assertTrue("Landlord name label must appear",
                    containsText(main.root, "বাড়িওয়ালার নাম"));
            assertTrue("Village field must appear",
                    containsText(main.root, "গ্রাম"));
            assertFalse("Customer name label must be removed",
                    containsText(main.root, "ক্রেতার নাম"));
            assertTrue("Mobile number field must remain",
                    containsText(main.root, "মোবাইল নং"));

            main.memo.put("customer", "রহিম");
            main.memo.put("village", "বদলপুর");
            assertTrue("Memo with landlord and village data must save", main.save());
            JSONObject stored = main.read(target);
            assertEquals("রহিম", stored.getString("customer"));
            assertEquals("বদলপুর", stored.getString("village"));
        } finally {
            new android.util.AtomicFile(target).delete();
            InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
        }
    }

    @Test
    public void testMobileBackupControlsRemainWithoutDriveUpload() throws Exception {
        MainActivity main = launchMain();
        assertTrue("Mobile backup button must remain", containsText(main.root, "মোবাইল ব্যাকআপ"));
        assertTrue("Restore button must remain", containsText(main.root, "ব্যাকআপ ফিরিয়ে আনুন"));
        assertFalse("Direct Drive Upload button must be removed", containsText(main.root, "Drive Upload"));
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

    private void assertEightPageStructure(MainActivity main) throws Exception {
        assertEquals("There must be eight pages", 8, main.pageCount());
        assertEquals("Page 1 name", "CPVC-UPVC", main.pageName(0));
        assertEquals("Page 2 name", "Pvc-cpvc-upvc", main.pageName(1));
        assertEquals("Page 3 name", "pvc-cpvc-upvc", main.pageName(2));
        assertEquals("Page 4 name", "upvc", main.pageName(3));
        assertEquals("Page 5 name", "প্লাম্বিং হিসাব", main.pageName(4));
        assertEquals("Page 6 name", "ইলেকট্রিক মাল", main.pageName(5));
        assertEquals("Page 7 name", "ইলেকট্রিক মাল-২", main.pageName(6));
        assertEquals("Page 8 name", "ইলেকট্রিক মাল-৩", main.pageName(7));
        java.util.ArrayList<String> selectorNames = main.pageNames(main.pageCount());
        assertEquals("Page selector must contain all eight pages", 8, selectorNames.size());
        assertEquals("Sixth page must be selectable from the page list", "ইলেকট্রিক মাল", selectorNames.get(5));
        assertEquals("Seventh page must be selectable from the page list", "ইলেকট্রিক মাল-২", selectorNames.get(6));
        assertEquals("Eighth page must be selectable from the page list", "ইলেকট্রিক মাল-৩", selectorNames.get(7));
        assertEquals("Memo must contain exactly 251 rows", 251, main.items().length());
        int[] starts = {0, 22, 48, 85, 115, 145, 183, 205};
        int[] counts = {22, 26, 37, 30, 30, 38, 22, 46};
        for (int page = 0; page < 8; page++) {
            assertEquals("Page " + (page + 1) + " start", starts[page], main.pageStart(page));
            assertEquals("Page " + (page + 1) + " row count", counts[page],
                    main.pageEnd(page) - main.pageStart(page));
            assertEquals("Page " + (page + 1) + " first serial", 1,
                    main.serialForIndex(starts[page]));
            assertEquals("Page " + (page + 1) + " last serial", counts[page],
                    main.serialForIndex(starts[page] + counts[page] - 1));
        }
    }

    private void assertCatalogAt(MainActivity main, String[] products, int start, String pageLabel) throws Exception {
        for (int i = 0; i < products.length; i++) {
            JSONObject row = main.items().getJSONObject(start + i);
            assertEquals(pageLabel + " product " + (i + 1), products[i], row.optString("description"));
            assertEquals(pageLabel + " quantity must be blank " + (i + 1), "", row.optString("quantity"));
            assertEquals(pageLabel + " amount must be blank " + (i + 1), "", row.optString("amount"));
        }
    }

    private void verifyLegacyMigrationAddsEighthPage(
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
        oldMemo.put("page", 5);
        main.memo = oldMemo;

        main.ensurePageRows();

        assertEightPageStructure(main);
        assertCatalogAt(main, MainActivity.FIFTH_PAGE_PRODUCTS, 115, "Plumbing");
        assertCatalogAt(main, MainActivity.SIXTH_PAGE_PRODUCTS, 145, "Electric");
        assertCatalogAt(main, MainActivity.SEVENTH_PAGE_PRODUCTS, 183, "Electric 2");
        assertCatalogAt(main, MainActivity.EIGHTH_PAGE_PRODUCTS, 205, "Electric 3");
        assertEquals("Old fifth-page data must not be archived", false,
                main.memo.has("retiredFifthPageRows"));
        assertEquals("Only rows retained by the migration may contribute to totals",
                String.valueOf(expectedTotal), main.num(main.sum()));
        if (keepSecondPage) {
            assertEquals("Earlier second-page amount must be preserved", "200",
                    main.items().getJSONObject(22).optString("amount"));
        } else {
            assertEquals("Discarded second-page amount must not remain", "",
                    main.items().getJSONObject(22).optString("amount"));
        }
    }

    @Test
    public void testCustomElectricPlumbingLauncherIconIsConfiguredAndLoads() throws Exception {
        android.content.Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        android.content.pm.ApplicationInfo appInfo = context.getApplicationInfo();
        assertNotEquals("Application launcher icon must be configured", 0, appInfo.icon);
        assertNotNull("Launcher icon drawable must load", context.getPackageManager().getApplicationIcon(appInfo));
        assertTrue("Adaptive launcher icon resource must exist",
                context.getResources().getIdentifier("ic_launcher", "mipmap", context.getPackageName()) != 0);
        assertTrue("Round launcher icon resource must exist",
                context.getResources().getIdentifier("ic_launcher_round", "mipmap", context.getPackageName()) != 0);
        assertTrue("Vector foreground artwork must exist",
                context.getResources().getIdentifier("ic_launcher_foreground", "drawable", context.getPackageName()) != 0);
    }

    @Test
    public void testBackupValidationRejectsInvalidAndDuplicateIds() throws Exception {
        JSONObject record=new JSONObject();
        record.put("id",java.util.UUID.randomUUID().toString());
        record.put("items",new JSONArray().put(new JSONObject()));
        JSONObject backup=new JSONObject();
        backup.put("format",MainActivity.BACKUP_FORMAT);
        backup.put("version",1);
        backup.put("memos",new JSONArray().put(record));
        assertEquals(1,MainActivity.validateBackup(backup).size());
        backup.put("memos",new JSONArray().put(record).put(record));
        try{MainActivity.validateBackup(backup);fail("Duplicate IDs accepted");}catch(IOException expected){}
        record.put("id","../../bad");
        backup.put("memos",new JSONArray().put(record));
        try{MainActivity.validateBackup(backup);fail("Invalid ID accepted");}catch(IOException expected){}
    }

    @Test
    public void testBackupMergePreservesExistingMemo() throws Exception {
        MainActivity main=launchMain();
        JSONObject record=main.fresh();
        String key=record.getString("id");
        File target=main.memoFile(key);
        try{
            record.put("customer","Original");
            java.util.ArrayList<JSONObject> records=new java.util.ArrayList<>();
            records.add(record);
            assertArrayEquals(new int[]{1,0,0},main.mergeBackup(records));
            record.put("customer","Changed");
            assertArrayEquals(new int[]{0,1,0},main.mergeBackup(records));
            assertEquals("Original",main.read(target).getString("customer"));
            JSONObject snapshot=main.backupSnapshot();
            boolean found=false;
            JSONArray memos=snapshot.getJSONArray("memos");
            for(int i=0;i<memos.length();i++)if(key.equals(memos.getJSONObject(i).optString("id")))found=true;
            assertTrue("Saved memo missing from backup",found);
        }finally{
            new android.util.AtomicFile(target).delete();
            InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
        }
    }

    @Test
    public void testApplicationLabel() {
        android.content.Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("ইলেকট্রিক হিসাব", context.getApplicationInfo().loadLabel(context.getPackageManager()).toString());
    }

    @Test
    public void testLauncherStartsAndAllEightCatalogsHaveExactRows() throws Exception {
        MainActivity main = launchMain();
        assertNotNull("Toilet product image did not decode", main.toiletArtwork);
        assertNotNull("Motor product image did not decode, including fallback", main.waterPumpArtwork);
        assertEightPageStructure(main);
        assertEquals("Page 1 product count", 22, MainActivity.FIRST_PAGE_PRODUCTS.length);
        assertEquals("Page 2 product count", 26, MainActivity.SECOND_PAGE_PRODUCTS.length);
        assertEquals("Page 3 product count", 37, MainActivity.THIRD_PAGE_PRODUCTS.length);
        assertEquals("Page 4 product count", 30, MainActivity.FOURTH_PAGE_PRODUCTS.length);
        assertEquals("Page 5 product count", 30, MainActivity.FIFTH_PAGE_PRODUCTS.length);
        assertEquals("Page 6 product count", 38, MainActivity.SIXTH_PAGE_PRODUCTS.length);
        assertEquals("Page 7 product count", 22, MainActivity.SEVENTH_PAGE_PRODUCTS.length);
        assertEquals("Page 8 product count", 46, MainActivity.EIGHTH_PAGE_PRODUCTS.length);
        assertCatalogAt(main, MainActivity.FIRST_PAGE_PRODUCTS, 0, "Page 1");
        assertCatalogAt(main, MainActivity.SECOND_PAGE_PRODUCTS, 22, "Page 2");
        assertCatalogAt(main, MainActivity.THIRD_PAGE_PRODUCTS, 48, "Page 3");
        assertCatalogAt(main, MainActivity.FOURTH_PAGE_PRODUCTS, 85, "Page 4");
        assertCatalogAt(main, MainActivity.FIFTH_PAGE_PRODUCTS, 115, "Page 5");
        assertCatalogAt(main, MainActivity.SIXTH_PAGE_PRODUCTS, 145, "Page 6");
        assertCatalogAt(main, MainActivity.SEVENTH_PAGE_PRODUCTS, 183, "Page 7");
        assertCatalogAt(main, MainActivity.EIGHTH_PAGE_PRODUCTS, 205, "Page 8");
        assertFalse("MainActivity is unexpectedly finishing", main.isFinishing());
        InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
    }

    @Test
    public void testVersion14MigrationPreservesAllSevenPagesAndAddsElectric3Page() throws Exception {
        MainActivity main = launchMain();
        JSONArray oldRows = legacyRows(205, "saved-v14");
        setEntry(oldRows, 0, "saved-first-page-item", "1", "10");
        setEntry(oldRows, 22, "saved-second-page-item", "1", "20");
        setEntry(oldRows, 48, "saved-third-page-item", "1", "30");
        setEntry(oldRows, 85, "saved-upvc-item", "1", "40");
        setEntry(oldRows, 115, "saved-plumbing-item", "1", "50");
        setEntry(oldRows, 145, "saved-electric-item", "1", "60");
        setEntry(oldRows, 183, "saved-electric-2-item", "1", "70");
        setEntry(oldRows, 204, "saved-electric-2-last-item", "1", "80");
        JSONObject oldMemo = new JSONObject();
        oldMemo.put("items", oldRows);
        oldMemo.put("pageLayoutVersion", 14);
        oldMemo.put("catalogVersion", 14);
        oldMemo.put("page", 6);
        main.memo = oldMemo;

        main.ensurePageRows();

        assertEightPageStructure(main);
        assertEquals("First page data must be preserved", "saved-first-page-item", main.items().getJSONObject(0).optString("description"));
        assertEquals("Second page data must be preserved", "saved-second-page-item", main.items().getJSONObject(22).optString("description"));
        assertEquals("Third page data must be preserved", "saved-third-page-item", main.items().getJSONObject(48).optString("description"));
        assertEquals("UPVC page data must be preserved", "saved-upvc-item", main.items().getJSONObject(85).optString("description"));
        assertEquals("Plumbing page data must be preserved", "saved-plumbing-item", main.items().getJSONObject(115).optString("description"));
        assertEquals("Electric page data must be preserved", "saved-electric-item", main.items().getJSONObject(145).optString("description"));
        assertEquals("Electric 2 first item data must be preserved", "saved-electric-2-item", main.items().getJSONObject(183).optString("description"));
        assertEquals("Electric 2 last item data must be preserved", "saved-electric-2-last-item", main.items().getJSONObject(204).optString("description"));
        assertEquals("Electric quantity must be preserved", "1", main.items().getJSONObject(145).optString("quantity"));
        assertEquals("Electric amount must be preserved", "60", main.items().getJSONObject(145).optString("amount"));
        assertCatalogAt(main, MainActivity.EIGHTH_PAGE_PRODUCTS, 205, "Electric 3");
        InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
    }

    @Test
    public void testVersion13MigrationPreservesAllSixPagesAndAddsElectric2Page() throws Exception {
        MainActivity main = launchMain();
        JSONArray oldRows = legacyRows(183, "saved-v13");
        setEntry(oldRows, 0, "saved-first-page-item", "1", "10");
        setEntry(oldRows, 22, "saved-second-page-item", "2", "20");
        setEntry(oldRows, 85, "saved-upvc-item", "3", "30");
        setEntry(oldRows, 115, "saved-plumbing-item", "4", "40");
        setEntry(oldRows, 145, "saved-electric-item", "5", "50");
        setEntry(oldRows, 182, "saved-electric-last-item", "6", "60");
        JSONObject oldMemo = new JSONObject();
        oldMemo.put("items", oldRows);
        oldMemo.put("pageLayoutVersion", 13);
        oldMemo.put("catalogVersion", 13);
        oldMemo.put("page", 5);
        main.memo = oldMemo;

        main.ensurePageRows();

        assertEightPageStructure(main);
        assertEquals("First page data must be preserved", "saved-first-page-item", main.items().getJSONObject(0).optString("description"));
        assertEquals("Second page data must be preserved", "saved-second-page-item", main.items().getJSONObject(22).optString("description"));
        assertEquals("UPVC page data must be preserved", "saved-upvc-item", main.items().getJSONObject(85).optString("description"));
        assertEquals("Plumbing page data must be preserved", "saved-plumbing-item", main.items().getJSONObject(115).optString("description"));
        assertEquals("Electric page data must be preserved", "saved-electric-item", main.items().getJSONObject(145).optString("description"));
        assertEquals("Electric last row data must be preserved", "saved-electric-last-item", main.items().getJSONObject(182).optString("description"));
        assertEquals("Electric quantity must be preserved", "5", main.items().getJSONObject(145).optString("quantity"));
        assertEquals("Electric amount must be preserved", "50", main.items().getJSONObject(145).optString("amount"));
        assertCatalogAt(main, MainActivity.SEVENTH_PAGE_PRODUCTS, 183, "Electric 2");
        assertCatalogAt(main, MainActivity.EIGHTH_PAGE_PRODUCTS, 205, "Electric 3");
        assertEquals("Only preserved saved data contributes to total", "210", main.num(main.sum()));
        InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
    }

    @Test
    public void testVersion12MigrationPreservesFivePagesAndAddsBothElectricPages() throws Exception {
        MainActivity main = launchMain();
        JSONArray oldRows = legacyRows(145, "saved-v12");
        setEntry(oldRows, 0, "saved-first-page-item", "1", "10");
        setEntry(oldRows, 22, "saved-second-page-item", "2", "20");
        setEntry(oldRows, 85, "saved-upvc-item", "3", "30");
        setEntry(oldRows, 115, "saved-plumbing-item", "4", "40");
        JSONObject oldMemo = new JSONObject();
        oldMemo.put("items", oldRows);
        oldMemo.put("pageLayoutVersion", 12);
        oldMemo.put("catalogVersion", 12);
        oldMemo.put("page", 4);
        main.memo = oldMemo;

        main.ensurePageRows();

        assertEightPageStructure(main);
        assertEquals("First page data must be preserved", "saved-first-page-item",
                main.items().getJSONObject(0).optString("description"));
        assertEquals("Second page data must be preserved", "saved-second-page-item",
                main.items().getJSONObject(22).optString("description"));
        assertEquals("UPVC page data must be preserved", "saved-upvc-item",
                main.items().getJSONObject(85).optString("description"));
        assertEquals("Plumbing page data must be preserved", "saved-plumbing-item",
                main.items().getJSONObject(115).optString("description"));
        assertEquals("Plumbing quantity must be preserved", "4",
                main.items().getJSONObject(115).optString("quantity"));
        assertEquals("Plumbing amount must be preserved", "40",
                main.items().getJSONObject(115).optString("amount"));
        assertCatalogAt(main, MainActivity.SIXTH_PAGE_PRODUCTS, 145, "Electric");
        assertCatalogAt(main, MainActivity.SEVENTH_PAGE_PRODUCTS, 183, "Electric 2");
        assertCatalogAt(main, MainActivity.EIGHTH_PAGE_PRODUCTS, 205, "Electric 3");
        assertEquals("Only preserved saved data contributes to total", "100",
                main.num(main.sum()));
        InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
    }

    @Test
    public void testVersion11MigrationReplacesOldFifthPageAndAddsBothElectricPages() throws Exception {
        MainActivity main = launchMain();
        verifyLegacyMigrationAddsEighthPage(main, legacyRows(137, "old-v11"),
                11, 11, 85, 115, 1000, true);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
    }

    @Test
    public void testVersion10MigrationAddsEighthPage() throws Exception {
        MainActivity main = launchMain();
        verifyLegacyMigrationAddsEighthPage(main, legacyRows(151, "old-v10"),
                10, 10, 85, 129, 200, true);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
    }

    @Test
    public void testVersion9MigrationAddsEighthPage() throws Exception {
        MainActivity main = launchMain();
        verifyLegacyMigrationAddsEighthPage(main, legacyRows(141, "old-v9"),
                9, 9, 75, 119, 200, true);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
    }

    @Test
    public void testVersion8MigrationAddsEighthPage() throws Exception {
        MainActivity main = launchMain();
        verifyLegacyMigrationAddsEighthPage(main, legacyRows(141, "old-v8"),
                8, 8, 75, 119, 0, false);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
    }

    @Test
    public void testVersion7MigrationAddsEighthPage() throws Exception {
        MainActivity main = launchMain();
        verifyLegacyMigrationAddsEighthPage(main, legacyRows(147, "old-v7"),
                7, 7, 81, 125, 0, false);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
    }

    @Test
    public void testPaymentSummaryHandlesMissingDepositBalanceRefundAndExactPayment() throws Exception {
        MainActivity main = launchMain();
        main.memo = main.fresh();
        JSONObject first = main.items().getJSONObject(0);
        first.put("quantity", "1");
        first.put("amount", "78");

        main.memo.put("paid", "");
        assertEquals("No deposit must show the total amount, not a balance",
                "মোট টাকার পরিমাণ", main.summaryLabel());
        assertEquals("No deposit must show the full total amount",
                "78", main.num(main.summaryValue()));
        assertEquals("Blank deposit must stay visually blank",
                "", main.paidDisplay());
        assertEquals("No-deposit summary UI text",
                "মোট টাকার পরিমাণ: ৳ ৭৮", main.balance());

        main.memo.put("paid", "50");
        assertEquals("Lower deposit must show remaining balance",
                "মোট বাকি টাকার পরিমাণ", main.summaryLabel());
        assertEquals("Remaining balance must be total minus deposit",
                "28", main.num(main.summaryValue()));

        main.memo.put("paid", "100");
        assertEquals("Higher deposit must show refund",
                "মোট টাকা (ফেরত)", main.summaryLabel());
        assertEquals("Refund must be deposit minus total",
                "22", main.num(main.summaryValue()));

        main.memo.put("paid", "78");
        assertEquals("Exact payment must show zero balance",
                "মোট বাকি টাকার পরিমাণ", main.summaryLabel());
        assertEquals("Exact payment difference must be zero",
                "0", main.num(main.summaryValue()));

        main.memo.put("paid", "0");
        assertEquals("Explicit zero deposit is a entered deposit and leaves the full amount due",
                "মোট বাকি টাকার পরিমাণ", main.summaryLabel());
        assertEquals("Explicit zero deposit leaves full balance",
                "78", main.num(main.summaryValue()));
        InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
    }

    @Test
    public void testMoneySummaryIsAbsentFromTheAppScreen() throws Exception {
        MainActivity main = launchMain();
        assertFalse("The total money label must not appear on the app screen",
                containsText(main.root, "টাকার পরিমাণ"));
        assertFalse("The deposit field label must not appear on the app screen",
                containsText(main.root, "জমা টাকা"));
        assertFalse("The summary hint must not appear on the app screen",
                containsText(main.root, "পরিমাণ ও টাকা দুটো ঘর পূরণ করা পণ্যই মোট হিসাবে, PDF ও PNG-তে আসবে।"));
        InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
    }

    @Test
    public void testQuantityOnlyProductsAppearWithoutAnAmountColumn() throws Exception {
        MainActivity main = launchMain();
        main.memo = main.fresh();
        ViewGroup horizontalScroll = (ViewGroup) main.rows.getChildAt(3);
        ViewGroup table = (ViewGroup) horizontalScroll.getChildAt(0);
        assertEquals("The app table header must have only three cells", 3,
                ((ViewGroup) table.getChildAt(0)).getChildCount());
        assertEquals("The app product row must have only three cells", 3,
                ((ViewGroup) table.getChildAt(1)).getChildCount());
        JSONObject first = main.items().getJSONObject(0);
        first.put("quantity", "2");
        first.put("amount", "");
        assertTrue("A product with a quantity must be selected without an amount cell",
                main.isSelectedProduct(first));
        MainActivity.MemoRender render = main.new MemoRender();
        assertEquals("Quantity-only product must appear in the export", 1, render.count);
        assertEquals("Quantity-only product quantity must remain in the third column",
                "2", render.cells[0][2].getText().toString());
        assertEquals("A missing product amount must safely total as zero", "0", main.num(main.sum()));
        assertTrue("A blank hidden amount must not block saving", main.save());
        InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
    }

    @Test
    public void testPdfExportCreatesShareablePdfAndProviderReportsMimeType() throws Exception {
        MainActivity main = launchMain();
        main.memo = main.fresh();
        JSONArray rows = main.items();
        for (int i = 0; i < 48; i++) {
            JSONObject row = rows.getJSONObject(i);
            row.put("quantity", "1");
            row.put("amount", "10");
        }

        File pdf = main.makePdf();
        assertTrue("PDF file must be created", pdf.isFile() && pdf.length() > 1000);
        byte[] signature = new byte[5];
        ByteArrayOutputStream pdfBytes = new ByteArrayOutputStream();
        try (FileInputStream input = new FileInputStream(pdf)) {
            assertEquals("PDF header must contain five bytes", 5, input.read(signature));
        }
        try (InputStream input = new FileInputStream(pdf)) {
            byte[] buffer = new byte[8192];
            int length;
            while ((length = input.read(buffer)) != -1) pdfBytes.write(buffer, 0, length);
        }
        assertEquals("Generated file must have a PDF signature", "%PDF-",
                new String(signature, "US-ASCII"));
        String pdfSource = new String(pdfBytes.toByteArray(), "ISO-8859-1");
        assertTrue("PDF must contain vector font resources; text must not be flattened into a page image",
                pdfSource.contains("/Font"));
        java.util.regex.Matcher imageMatcher =
                java.util.regex.Pattern.compile("/Subtype\\s*/Image").matcher(pdfSource);
        int embeddedImageCount = 0;
        while (imageMatcher.find()) embeddedImageCount++;
        assertEquals("Normal PDF must contain no raster images or PNG artwork",
                0, embeddedImageCount);
        java.util.regex.Matcher pageMatcher =
                java.util.regex.Pattern.compile("/Type\\s*/Page\\b").matcher(pdfSource);
        int pageCount = 0;
        while (pageMatcher.find()) pageCount++;
        assertEquals("48 product rows must use a first page plus a header-free continuation page", 2, pageCount);
        MainActivity.MemoRender render = main.new MemoRender();
        assertEquals("HD PNG must contain exactly three table columns", 3, render.headerCells.length);
        assertEquals("PDF must contain exactly three table columns", 3, render.pdfHeaderCells.length);
        assertEquals("HD PNG product rows must contain no amount cell", 3, render.cells[0].length);
        assertEquals("PDF product rows must contain no amount cell", 3, render.pdfCells[0].length);
        assertEquals("Quantity heading remains visible", "পরিমাণ", render.headerCells[2].getText().toString());
        assertEquals("PDF quantity heading remains visible", "পরিমাণ", render.pdfHeaderCells[2].getText().toString());
        assertEquals("Quantity values remain visible in HD PNG", "1", render.cells[0][2].getText().toString());
        assertEquals("Quantity values remain visible in PDF", "1", render.pdfCells[0][2].getText().toString());
        assertEquals("Removing the visible amount column must preserve existing saved amount data",
                "10", main.items().getJSONObject(0).optString("amount"));
        assertEquals("Existing saved amounts must still feed the unchanged totals", "480", main.num(main.sum()));
        assertEquals("PDF outer margin must be 9 millimetres", 9f, MainActivity.PDF_MARGIN_MM, 0.001f);
        assertEquals("PDF information text must be larger for readability",
                32, MainActivity.PDF_INFO_FONT_SIZE);
        assertEquals("PDF date must remain at the far-right edge",
                MainActivity.PDF_RIGHT_X, MainActivity.PDF_DATE_X);
        assertEquals("PDF date must move down above the table",
                378, MainActivity.PDF_DATE_Y);
        assertEquals("PDF date must use the full right-side layout width",
                MainActivity.PDF_RIGHT_WIDTH, MainActivity.PDF_DATE_WIDTH);
        assertTrue("PDF date must be below the landlord name",
                MainActivity.PDF_DATE_Y > MainActivity.PDF_CUSTOMER_Y);
        assertTrue("PDF table must start below the date row",
                MainActivity.PDF_FIRST_TABLE_Y >= MainActivity.PDF_DATE_Y + 48);
        assertEquals("Village must appear below the landlord name",
                MainActivity.PDF_CUSTOMER_Y < MainActivity.PDF_CUSTOMER_VILLAGE_Y);
        assertEquals("Village must use the left-side layout",
                MainActivity.PDF_LEFT_X, MainActivity.PDF_CUSTOMER_VILLAGE_X);
        assertEquals("Village must use the left-side layout width",
                MainActivity.PDF_LEFT_WIDTH, MainActivity.PDF_CUSTOMER_VILLAGE_WIDTH);
        assertEquals("Landlord mobile number must appear on the left below the village",
                MainActivity.PDF_LEFT_X, MainActivity.PDF_CUSTOMER_PHONE_X);
        assertTrue("Landlord mobile number must be below the village",
                MainActivity.PDF_CUSTOMER_PHONE_Y > MainActivity.PDF_CUSTOMER_VILLAGE_Y);
        assertEquals("Landlord mobile number must use the left-side layout width",
                MainActivity.PDF_LEFT_WIDTH, MainActivity.PDF_CUSTOMER_PHONE_WIDTH);
        assertEquals("Date and landlord mobile must share the lower information row",
                MainActivity.PDF_CUSTOMER_PHONE_Y, MainActivity.PDF_DATE_Y);
        assertEquals("Date must remain aligned to the far-right edge",
                MainActivity.PDF_RIGHT_X + MainActivity.PDF_RIGHT_WIDTH,
                MainActivity.PDF_DATE_X + MainActivity.PDF_DATE_WIDTH);
        assertEquals("PDF table header text must be larger",
                31, MainActivity.PDF_TABLE_HEADER_FONT_SIZE);
        assertEquals("PDF table body text must be larger and bold",
                29, MainActivity.PDF_TABLE_BODY_FONT_SIZE);
        assertEquals("PDF table must retain a readable minimum row height",
                46, MainActivity.PDF_TABLE_ROW_MIN_HEIGHT);
        assertNotNull("PDF must use its own table text layouts",
                render.pdfCells[0][1]);
        assertTrue("PDF-specific row height must accommodate its larger text",
                render.pdfRowHeights[0] >= MainActivity.PDF_TABLE_ROW_MIN_HEIGHT);
        assertNotSame("Larger PDF text must not change HD PNG text layouts",
                render.cells[0][1], render.pdfCells[0][1]);
        assertEquals("Shop title must use the full PDF canvas width",
                1056, MainActivity.PDF_TITLE_WIDTH);
        assertEquals("PDF shop title must be blue", 0xff0b4b9d, MainActivity.PDF_TITLE_COLOR);
        assertEquals("PDF address line must be pink", 0xffc2185b, MainActivity.PDF_ADDRESS_COLOR);
        assertEquals("PDF craftsman mobile line must be green", 0xff008000, MainActivity.PDF_SHOP_PHONE_COLOR);
        assertEquals("PDF shop title must use a larger size and full-width fit",
                92, MainActivity.PDF_TITLE_SIZE);
        assertEquals("PDF subtitle must match the requested Bengali wording",
                "অভিজ্ঞ মিস্ত্রি দ্বারা ইলেকট্রিক এবং প্লাম্বার কাজ করানো হয়",
                MainActivity.PDF_SUBTITLE);
        assertEquals("PDF subtitle must use a medium font size",
                30, MainActivity.PDF_SUBTITLE_FONT_SIZE);
        assertEquals("PDF subtitle must be centered across nearly the full page width",
                1008, MainActivity.PDF_SUBTITLE_WIDTH);
        assertTrue("PDF subtitle must be positioned below the main title",
                MainActivity.PDF_SUBTITLE_Y >= MainActivity.PDF_TITLE_Y + MainActivity.PDF_TITLE_HEIGHT);
        assertTrue("PDF divider must appear below the subtitle",
                MainActivity.PDF_HEADER_RULE_Y >= MainActivity.PDF_SUBTITLE_Y + MainActivity.PDF_SUBTITLE_HEIGHT);
        assertTrue("PDF information section must start below the new title and subtitle",
                MainActivity.PDF_ADDRESS_Y > MainActivity.PDF_HEADER_RULE_Y);
        float pdfMarginPoints = main.pdfMarginPoints();
        float pdfContentScale = main.pdfContentScale(595);
        assertTrue("Left/right PDF margins must be at least 9mm",
                pdfMarginPoints * 2f + 595f * pdfContentScale <= 595.01f);
        int pageUnits = main.pdfPageUnits(595, 842, render.width);
        float pointsPerUnit = 595f / render.width;
        assertTrue("PDF content must leave at least 9mm at the bottom edge",
                pdfMarginPoints + pageUnits * pointsPerUnit * pdfContentScale
                        <= 842f - pdfMarginPoints + 0.01f);
        java.util.ArrayList<int[]> ranges = main.planPdfPages(render, pageUnits);
        assertEquals("PDF page planner must omit repeated headers on continuation pages", 2, ranges.size());

        assertEquals("First page must start at selected row zero", 0, ranges.get(0)[0]);
        assertEquals("Second page must continue at the exact next selected row",
                ranges.get(0)[1], ranges.get(1)[0]);
        assertEquals("Every selected product must appear on the final page range", 48, ranges.get(1)[1]);
        assertEquals("First selected product serial", "১", render.cells[0][0].getText().toString());
        assertEquals("Serial continues after the PDF page break", "২৩", render.cells[22][0].getText().toString());
        assertEquals("PDF uses the same continuous serial number after a page break", "২৩", render.pdfCells[22][0].getText().toString());
        assertEquals("Last selected product keeps its continuous serial", "৪৮", render.cells[47][0].getText().toString());
        java.util.regex.Matcher mediaBoxMatcher =
                java.util.regex.Pattern.compile("/MediaBox\\s*\\[\\s*0\\s+0\\s+595(?:\\.0)?\\s+842(?:\\.0)?\\s*\\]").matcher(pdfSource);
        int portraitPageCount = 0;
        while (mediaBoxMatcher.find()) portraitPageCount++;
        assertEquals("Every PDF page must use A4 portrait dimensions", 2, portraitPageCount);

        Uri uri = Uri.parse("content://com.alimiacashmemo.ap2.png/" + pdf.getName());
        assertEquals("MemoProvider must report PDF MIME type", "application/pdf",
                main.getContentResolver().getType(uri));
        try (InputStream shared = main.getContentResolver().openInputStream(uri)) {
            assertNotNull("PDF content provider must open the shared file", shared);
            assertEquals("Shared PDF must start with %", '%', shared.read());
        }
        assertTrue("Temporary PDF must be removable after verification", pdf.delete());
        InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
    }

    @Test
    public void testLongMemoPngIsOneContinuousImage() throws Exception {
        MainActivity main = launchMain();
        main.memo = main.fresh();
        JSONArray rows = main.items();
        for (int i = 0; i < 56; i++) {
            JSONObject row = rows.getJSONObject(i);
            row.put("quantity", "1");
            row.put("amount", "10");
        }

        MainActivity.MemoRender render=main.new MemoRender();
        assertEquals("All selected rows must be included in the one PNG",56,render.count);
        assertEquals("PNG table body text must display at about 20px in the 650px preview",20f,
                render.cells[0][1].getPaint().getTextSize()*650f/render.width,0.1f);
        assertEquals("PNG table heading text must display at about 20px in the 650px preview",20f,
                render.headerCells[1].getPaint().getTextSize()*650f/render.width,0.1f);
        assertTrue("PNG table body text must be bold for clarity",render.cells[0][1].getPaint().getTypeface().isBold());
        int pageHeight=PngPagePlanner.pageHeight(
            PngPagePlanner.singlePageTableBottom(render.rowHeights,render.tableY,render.headH));
        float scale=PngPagePlanner.singleImageScale(pageHeight);
        File png=main.makePng();
        assertTrue("The single HD PNG must be created",png.isFile()&&png.length()>0);
        BitmapFactory.Options bounds=new BitmapFactory.Options();
        bounds.inJustDecodeBounds=true;
        BitmapFactory.decodeFile(png.getAbsolutePath(),bounds);
        assertEquals("Normal-length continuous PNG keeps full HD width",2480,bounds.outWidth);
        assertEquals("The table alone keeps a 4mm left inset",4f,
                render.xs[0]*scale*25.4f/300f,0.1f);
        assertEquals("The table alone keeps a 4mm right inset",4f,
                (render.width-render.xs[3])*scale*25.4f/300f,0.1f);
        assertTrue("All rows must remain in one image taller than an A4 page",bounds.outHeight>3508);
        assertEquals("PNG height must include all 56 rows and finishing artwork",
            PngPagePlanner.outputHeight(pageHeight,scale),bounds.outHeight);
        BitmapFactory.Options sampledOptions=new BitmapFactory.Options();
        sampledOptions.inSampleSize=4;
        Bitmap exported=BitmapFactory.decodeFile(png.getAbsolutePath(),sampledOptions);
        assertNotNull("The complete long PNG must decode",exported);
        try{
            int y=exported.getHeight()/2;
            assertNotEquals("The page header must reach the left image edge",android.graphics.Color.WHITE,exported.getPixel(1,1));
            assertNotEquals("The page header must reach the right image edge",android.graphics.Color.WHITE,exported.getPixel(exported.getWidth()-2,1));
        }finally{exported.recycle();}
        assertTrue("Single continuous HD PNG must be removable",png.delete());
        InstrumentationRegistry.getInstrumentation().runOnMainSync(main::finish);
    }
}
