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

    @Test public void finalArtworkFollowsTableWithApproximatelyThreeMillimetresGap(){
        for(int bottom:new int[]{420,700,1000}){
            int top=PngPagePlanner.footerTop(bottom);
            float gapMm=(top+PngPagePlanner.PRODUCT_TOP_INSET-bottom-PngPagePlanner.TABLE_BORDER_HALF)*297f/PngPagePlanner.PAGE_HEIGHT;
            assertEquals(3f,gapMm,0.25f);
            assertEquals(top+PngPagePlanner.FOOTER_HEIGHT,PngPagePlanner.pageHeight(bottom,true));
            assertTrue(PngPagePlanner.outputHeight(PngPagePlanner.pageHeight(bottom,true))<=3508);
        }
    }

    @Test public void finalPageWithSixRowsHasNoLargeBlankSpace(){
        int[] heights=rows(6,54);
        int bottom=PngPagePlanner.tableBottom(heights,0,6,552,66,false);
        assertEquals(420,bottom);
        int compact=PngPagePlanner.pageHeight(bottom,true);
        assertTrue(compact<1000);
        assertEquals(3508,PngPagePlanner.outputHeight(PngPagePlanner.pageHeight(bottom,false)));
        assertEquals(PngPagePlanner.footerTop(bottom)+353,compact);
    }

    @Test public void allFinalPagesFitAtOriginalPixelScale()throws Exception{
        for(int count=0;count<=120;count++){
            int[] heights=rows(count,54);
            ArrayList<int[]> pages=PngPagePlanner.plan(heights,552,66);
            int[] last=pages.get(pages.size()-1);
            int bottom=PngPagePlanner.tableBottom(heights,last[0],last[1],552,66,pages.size()==1);
            assertTrue(PngPagePlanner.pageHeight(bottom,true)<=PngPagePlanner.PAGE_HEIGHT);
        }
    }

    @Test public void rejectsRowThatCannotFitBesideFinalArtwork(){
        try{
            PngPagePlanner.plan(new int[]{1100},552,66);
            fail("Expected a clear final-page capacity error");
        }catch(IOException expected){assertTrue(expected.getMessage().contains("final PNG page"));}
    }
}
