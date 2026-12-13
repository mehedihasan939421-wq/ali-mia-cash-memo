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
        if(view instanceof TextView&&expected.contentEquals(((TextView)view).getText()))return true;
        if(view instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)if(containsText(group.getChildAt(i),expected))return true;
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
        assertTrue("Grand total must be visible",containsText(activity.getWindow().getDecorView(),"সর্বমোট জমা: ৳ ০"));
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
}