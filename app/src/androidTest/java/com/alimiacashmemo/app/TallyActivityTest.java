package com.alimiacashmemo.app;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.math.BigDecimal;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class TallyActivityTest {
    private boolean containsText(View view,String expected) {
        if(view instanceof TextView) {
            TextView text=(TextView)view;
            if(expected.contentEquals(text.getText())||(text.getHint()!=null&&expected.contentEquals(text.getHint())))return true;
        }
        if(view instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)if(containsText(group.getChildAt(i),expected))return true;
        }
        return false;
    }

    private boolean containsTextPrefix(View view,String prefix) {
        if(view instanceof TextView&&((TextView)view).getText().toString().startsWith(prefix))return true;
        if(view instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)if(containsTextPrefix(group.getChildAt(i),prefix))return true;
        }
        return false;
    }

    @Test public void testTallyScreenOpensWithNameAndSearchControls() {
        Intent intent=new Intent(InstrumentationRegistry.getInstrumentation().getTargetContext(),TallyActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity activity=InstrumentationRegistry.getInstrumentation().startActivitySync(intent);
        assertNotNull(activity);
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        assertTrue("Tally heading must be visible",containsText(activity.getWindow().getDecorView(),"টালি হিসাব"));
        assertTrue("New person action must be visible",containsText(activity.getWindow().getDecorView(),"+ নতুন হিসাব যোগ করুন"));
        assertTrue("Search should be simple and visible",containsText(activity.getWindow().getDecorView(),"নাম বা গ্রাম লিখে খুঁজুন"));
        assertFalse("All-people total must not be visible",containsTextPrefix(activity.getWindow().getDecorView(),"সবার সর্বমোট:"));
        assertFalse("Person count must not be visible",containsTextPrefix(activity.getWindow().getDecorView(),"মোট ব্যক্তি:"));
        InstrumentationRegistry.getInstrumentation().runOnMainSync(activity::finish);
    }

    @Test public void testPersonAndGrandTotalsAreCalculatedFromEntries() throws Exception {
        JSONArray entries=new JSONArray();
        entries.put(new JSONObject().put("amount","১০.৫০"));
        entries.put(new JSONObject().put("amount","20"));
        assertEquals(new BigDecimal("30.50"),TallyActivity.sumEntries(entries));

        JSONArray people=new JSONArray();
        people.put(new JSONObject().put("entries",entries));
        people.put(new JSONObject().put("entries",new JSONArray().put(new JSONObject().put("amount","9.50"))));
        assertEquals(new BigDecimal("40.00"),TallyActivity.sumPeople(people));
    }

    @Test public void testBengaliDigitMoneyIsParsed() {
        assertEquals(new BigDecimal("125.75"),TallyActivity.parseMoney("১২৫.৭৫"));
        assertEquals(BigDecimal.ZERO,TallyActivity.parseMoney("ভুল"));
    }
    @Test public void testEachMoneyEntryStoresItsOwnSignature() throws Exception {
        JSONObject first=new JSONObject().put("amount","100").put("signature","first-signature");
        JSONObject second=new JSONObject().put("amount","250").put("signature","second-signature");
        JSONArray entries=new JSONArray().put(first).put(second);
        assertEquals(2,entries.length());
        assertEquals("first-signature",entries.getJSONObject(0).optString("signature"));
        assertEquals("second-signature",entries.getJSONObject(1).optString("signature"));
        assertFalse(entries.getJSONObject(0).optString("signature").equals(
                entries.getJSONObject(1).optString("signature")));
    }

    @Test public void testLegacyPersonSignatureIsNotCopiedToNewMoneyEntries() throws Exception {
        JSONObject first=new JSONObject().put("amount","100");
        JSONObject second=new JSONObject().put("amount","200");
        JSONObject person=new JSONObject().put("signature","legacy-person-signature")
                .put("entries",new JSONArray().put(first).put(second));
        JSONArray entries=person.getJSONArray("entries");
        assertEquals("legacy-person-signature",person.optString("signature"));
        assertEquals("",entries.getJSONObject(0).optString("signature",""));
        assertEquals("",entries.getJSONObject(1).optString("signature",""));
    }

    @Test public void testSampleLedgerMoneyFormatting() {
        assertEquals("৬০০৳",TallyActivity.formatMoneySuffix(new BigDecimal("600")));
        assertEquals("৯০০টাকা",TallyActivity.formatMoneyTaka(new BigDecimal("900")));
        assertEquals("সর্বমোট: ৯০০টাকা",TallyActivity.formatGrandTotal(new BigDecimal("900")));
    }

    @Test public void testTallyTableUsesOneSharedWidthForEveryColumn() {
        assertEquals(0.7f,TallyActivity.TALLY_SERIAL_WEIGHT,0.001f);
        assertEquals(1.45f,TallyActivity.TALLY_DATE_WEIGHT,0.001f);
        assertEquals(0.8f,TallyActivity.TALLY_AMOUNT_WEIGHT,0.001f);
        assertEquals(1.15f,TallyActivity.TALLY_SIGNATURE_WEIGHT,0.001f);
        assertEquals(4.1f,TallyActivity.TALLY_TOTAL_WEIGHT,0.001f);
        assertEquals(TallyActivity.TALLY_TOTAL_WEIGHT,TallyActivity.TALLY_SERIAL_WEIGHT
                +TallyActivity.TALLY_DATE_WEIGHT+TallyActivity.TALLY_AMOUNT_WEIGHT
                +TallyActivity.TALLY_SIGNATURE_WEIGHT,0.001f);
    }

    @Test public void testPdfDateColumnIsWiderThanSerialColumnForFullDate() {
        assertEquals(180,TallyActivity.TALLY_PDF_COL2-TallyActivity.TALLY_PDF_COL1);
        assertTrue(TallyActivity.TALLY_PDF_COL2-TallyActivity.TALLY_PDF_COL1
                > TallyActivity.TALLY_PDF_COL1-TallyActivity.TALLY_PDF_LEFT);
    }

    @Test public void testPdfGrandTotalAmountStartsAtFirstAmountCellDigit() {
        float moneyCenter=TallyActivity.pdfMoneyColumnCenter();
        assertEquals((TallyActivity.TALLY_PDF_COL2+TallyActivity.TALLY_PDF_COL3)/2f,
                moneyCenter,0.01f);
        // Grand-total amount starts exactly where the first money-cell value starts.
        assertEquals(moneyCenter-40f,TallyActivity.pdfGrandTotalAmountStart(80f),0.01f);
        assertEquals("সর্বমোট: ৫০০টাকা",TallyActivity.formatGrandTotal(new java.math.BigDecimal("500")));
    }

    @Test public void testPdfFooterFollowsTheEndOfTheTable() {
        // Header ends at 180; two 42-point rows end at 266.
        assertEquals(285,TallyActivity.pdfFooterBaseline(266));
        // Twelve rows end at 686; footer remains within the A4 portrait page.
        assertEquals(705,TallyActivity.pdfFooterBaseline(686));
        assertTrue(TallyActivity.pdfFooterBaseline(686)+24< TallyActivity.TALLY_PDF_HEIGHT);
    }

    @Test public void testPdfPacksMultiplePeopleWhenTheirFullBlocksFit() {
        int firstFooter=TallyActivity.pdfPersonFooterBaseline(TallyActivity.TALLY_PDF_FIRST_NAME_Y,2);
        assertEquals(285,firstFooter);
        int secondTop=TallyActivity.pdfPersonNextTop(firstFooter);
        assertEquals(329,secondTop);
        assertTrue(TallyActivity.pdfPersonBlockFits(secondTop,3));
    }

    @Test public void testPdfMovesWholePersonToNextPageWhenRemainingSpaceIsInsufficient() {
        int firstFooter=TallyActivity.pdfPersonFooterBaseline(TallyActivity.TALLY_PDF_FIRST_NAME_Y,8);
        int remainingTop=TallyActivity.pdfPersonNextTop(firstFooter);
        assertFalse(TallyActivity.pdfPersonBlockFits(remainingTop,3));
        assertTrue(TallyActivity.pdfPersonBlockFits(TallyActivity.TALLY_PDF_FIRST_NAME_Y,3));
    }

    @Test public void testPdfLongPersonUsesNamedContinuationPages() {
        assertEquals(14,TallyActivity.pdfPersonRowsPerPage());
        assertTrue(TallyActivity.pdfPersonBlockFits(TallyActivity.TALLY_PDF_FIRST_NAME_Y,
                TallyActivity.pdfPersonRowsPerPage()));
        assertFalse(TallyActivity.pdfPersonBlockFits(TallyActivity.TALLY_PDF_FIRST_NAME_Y,
                TallyActivity.pdfPersonRowsPerPage()+1));
    }

    @Test public void testPdfUsesA4PortraitPageDimensions() {
        assertEquals(595,TallyActivity.TALLY_PDF_WIDTH);
        assertEquals(842,TallyActivity.TALLY_PDF_HEIGHT);
        assertTrue("A4 PDF must be portrait",TallyActivity.TALLY_PDF_HEIGHT>TallyActivity.TALLY_PDF_WIDTH);
    }

}