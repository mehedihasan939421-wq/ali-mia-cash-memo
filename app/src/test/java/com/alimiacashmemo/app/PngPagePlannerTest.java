package com.alimiacashmemo.app;

import static org.junit.Assert.*;
import java.io.IOException;
import org.junit.Test;

public class PngPagePlannerTest {
    private static int[] rows(int count,int height){
        int[] values=new int[count];
        java.util.Arrays.fill(values,height);
        return values;
    }

    @Test public void emptyMemoStillProducesOneContinuousImageWithFinishingArtwork()throws Exception{
        int[] heights=new int[0];
        int bottom=PngPagePlanner.singlePageTableBottom(heights,552,66);
        assertEquals(618,bottom);
        assertEquals(PngPagePlanner.footerTop(bottom)+PngPagePlanner.FOOTER_HEIGHT,
            PngPagePlanner.pageHeight(bottom));
    }

    @Test public void allRowsStayInOneImageAndArtworkFollowsTheLastRow()throws Exception{
        int[] heights=rows(60,54);
        int bottom=PngPagePlanner.singlePageTableBottom(heights,552,66);
        assertEquals(552+66+60*54,bottom);
        int pageHeight=PngPagePlanner.pageHeight(bottom);
        assertEquals(PngPagePlanner.footerTop(bottom)+353,pageHeight);
        float gapMm=(PngPagePlanner.footerTop(bottom)+PngPagePlanner.PRODUCT_TOP_INSET-bottom-
            PngPagePlanner.TABLE_BORDER_HALF)*PngPagePlanner.PIXEL_SCALE*25.4f/300f;
        assertEquals(3f,gapMm,0.25f);
    }

    @Test public void ordinaryLongImageKeepsFullHdWidthAndFourMmSideMargins()throws Exception{
        int[] heights=rows(56,54);
        int pageHeight=PngPagePlanner.pageHeight(PngPagePlanner.singlePageTableBottom(heights,552,66));
        float scale=PngPagePlanner.singleImageScale(pageHeight);
        assertEquals(PngPagePlanner.PIXEL_SCALE,scale,0.0001f);
        assertEquals(2480,PngPagePlanner.outputWidth(scale));
        assertEquals(4f,PngPagePlanner.SIDE_MARGIN_PX*25.4f/300f,0.1f);
        assertEquals(2480f,PngPagePlanner.DESIGN_WIDTH*scale+2*PngPagePlanner.SIDE_MARGIN_PX,0.1f);
    }

    @Test public void veryLongListStaysOneImageAndAdaptsResolutionSafely()throws Exception{
        int[] heights=rows(500,54);
        int bottom=PngPagePlanner.singlePageTableBottom(heights,552,66);
        assertEquals(552+66+500*54,bottom);
        int pageHeight=PngPagePlanner.pageHeight(bottom);
        float scale=PngPagePlanner.singleImageScale(pageHeight);
        assertTrue("Long image may reduce scale to avoid Android memory exhaustion",scale<PngPagePlanner.PIXEL_SCALE);
        int width=PngPagePlanner.outputWidth(scale),height=PngPagePlanner.outputHeight(pageHeight,scale);
        assertTrue(height<=PngPagePlanner.MAX_OUTPUT_HEIGHT);
        assertTrue((long)width*height<=PngPagePlanner.MAX_OUTPUT_PIXELS);
        assertTrue("One continuous image must include all 500 rows",bottom>=552+66+500*54);
    }

    @Test public void variableHeightRowsAreAllIncludedInTheSameImage()throws Exception{
        int[] heights={45,60,90,54,110,45,75,60,90,54,110,45,900,60};
        int expected=552+66;
        for(int h:heights)expected+=h;
        assertEquals(expected,PngPagePlanner.singlePageTableBottom(heights,552,66));
        assertTrue(PngPagePlanner.pageHeight(expected)>expected);
    }

    @Test public void rejectsInvalidRowsAndImagesThatCannotStayReadableAsOnePng(){
        try{
            PngPagePlanner.singlePageTableBottom(new int[]{54,0,54},552,66);
            fail("Expected invalid row height error");
        }catch(IOException expected){assertTrue(expected.getMessage().contains("Invalid"));}
        try{
            PngPagePlanner.singleImageScale(70000);
            fail("Expected single-image height safety error");
        }catch(IOException expected){assertTrue(expected.getMessage().contains("একটি PNG"));}
    }
}
