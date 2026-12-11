package com.alimiacashmemo.app;

import android.app.Activity;
import android.content.Intent;
import android.test.InstrumentationTestCase;

public class StartupSmokeTest extends InstrumentationTestCase {
    public void testLauncherStartsAndProductImagesDecode() {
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
        assertFalse("MainActivity is unexpectedly finishing", activity.isFinishing());
        activity.finish();
    }
}
