package com.alimiacashmemo.app;

import static org.junit.Assert.*;
import java.io.IOException;
import java.util.ArrayList;
import org.junit.Test;

public class PngPagePlannerTest {
    private static int[] rows(int count,int height){
        int[] values=new int[count];
        java.util.Arrays.fill(values,height);
        return values;
    }

    @Test public void emptyMemoStillProducesOneFinishedFirstPage()throws Exception{
        ArrayList<int[]> pages=PngPagePlanner.plan(new int[0],552,66);
        assertEquals(1,pages.size());
        assertArrayEquals(new int[]{0,0},pages.get(0));
    }

    @Test public void shortListFitsOnFirstPageWithHeaderAndFinishingArtwork()throws Exception{
        ArrayList<int[]> pages=PngPagePlanner.plan(rows(5,54),552,66);
        assertEquals(1,pages.size());
        assertArrayEquals(new int[]{0,5},pages.get(0));
    }

    @Test public void overflowMovesToHeaderlessContinuationPage()throws Exception{
        ArrayList<int[]> pages=PngPagePlanner.plan(rows(10,54),552,66);
        assertEquals(2,pages.size());
        assertArrayEquals(new int[]{0,9},pages.get(0));
        assertArrayEquals(new int[]{9,10},pages.get(1));
    }

    @Test public void longListUsesFirstPageMiddlePagesAndFinalFinishingPage()throws Exception{
        int[] heights=rows(60,54);
        ArrayList<int[]> pages=PngPagePlanner.plan(heights,552,66);
        assertEquals(4,pages.size());
        int next=0;
        for(int i=0;i<pages.size();i++){
            int[] range=pages.get(i);
            assertEquals(next,range[0]);
            assertTrue(range[1]>range[0]);
            long used=0;
            for(int row=range[0];row<range[1];row++)used+=heights[row];
            int capacity=i==0
                ?PngPagePlanner.PAGE_HEIGHT-PngPagePlanner.BOTTOM_MARGIN-552-66
                :i==pages.size()-1
                    ?PngPagePlanner.PAGE_HEIGHT-PngPagePlanner.FOOTER_HEIGHT-PngPagePlanner.FOOTER_GAP-PngPagePlanner.CONTINUATION_TABLE_Y
                    :PngPagePlanner.PAGE_HEIGHT-PngPagePlanner.BOTTOM_MARGIN-PngPagePlanner.CONTINUATION_TABLE_Y;
            assertTrue(used<=capacity);
            next=range[1];
        }
        assertEquals(heights.length,next);
    }

    @Test public void variableHeightRowsAreKeptWholeAndInOriginalOrder()throws Exception{
        int[] heights={45,60,90,54,110,45,75,60,90,54,110,45,900,60};
        ArrayList<int[]> pages=PngPagePlanner.plan(heights,552,66);
        int next=0;
        for(int i=0;i<pages.size();i++){
            int[] range=pages.get(i);
            assertEquals(next,range[0]);
            long used=0;
            for(int row=range[0];row<range[1];row++)used+=heights[row];
            int capacity=i==0
                ?PngPagePlanner.PAGE_HEIGHT-PngPagePlanner.BOTTOM_MARGIN-552-66
                :i==pages.size()-1
                    ?PngPagePlanner.PAGE_HEIGHT-PngPagePlanner.FOOTER_HEIGHT-PngPagePlanner.FOOTER_GAP-PngPagePlanner.CONTINUATION_TABLE_Y
                    :PngPagePlanner.PAGE_HEIGHT-PngPagePlanner.BOTTOM_MARGIN-PngPagePlanner.CONTINUATION_TABLE_Y;
            assertTrue(used<=capacity);
            next=range[1];
        }
        assertEquals(heights.length,next);
    }

    @Test public void oversizedFirstRowCanContinueAfterHeaderOnlyFirstPage()throws Exception{
        ArrayList<int[]> pages=PngPagePlanner.plan(new int[]{900},552,66);
        assertEquals(2,pages.size());
        assertArrayEquals(new int[]{0,0},pages.get(0));
        assertArrayEquals(new int[]{0,1},pages.get(1));
    }

    @Test public void rejectsRowThatCannotFitBesideFinalArtwork(){
        try{
            PngPagePlanner.plan(new int[]{1100},552,66);
            fail("Expected a clear final-page capacity error");
        }catch(IOException expected){assertTrue(expected.getMessage().contains("final PNG page"));}
    }
}
