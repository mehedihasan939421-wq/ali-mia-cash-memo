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
        assertEquals(3,pages.size());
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
            float gapMm=(top+PngPagePlanner.PRODUCT_TOP_INSET-bottom-PngPagePlanner.TABLE_BORDER_HALF)*PngPagePlanner.PIXEL_SCALE*25.4f/300f;
            assertEquals(3f,gapMm,0.25f);
            assertEquals(top+PngPagePlanner.FOOTER_HEIGHT,PngPagePlanner.pageHeight(bottom,true));
            assertTrue(PngPagePlanner.outputHeight(PngPagePlanner.pageHeight(bottom,true))<=3508);
        }
    }

    @Test public void finalPageWithSixRowsHasNoLargeBlankSpace(){
        int[] heights=rows(6,54);
        int bottom=PngPagePlanner.tableBottom(heights,0,6,552,66,false);
        assertEquals(PngPagePlanner.CONTINUATION_TABLE_Y+6*54,bottom);
        int compact=PngPagePlanner.pageHeight(bottom,true);
        assertTrue(compact<1000);
        assertEquals(PngPagePlanner.outputHeight(bottom),PngPagePlanner.outputHeight(PngPagePlanner.pageHeight(bottom,false)));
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

    @Test public void equalFourMmMarginsAndNoBlankPageEnds()throws Exception{
        assertEquals(4f,PngPagePlanner.SIDE_MARGIN_PX*25.4f/300f,0.1f);
        assertEquals(2480f,PngPagePlanner.DESIGN_WIDTH*PngPagePlanner.PIXEL_SCALE+2*PngPagePlanner.SIDE_MARGIN_PX,0.01f);
        assertEquals(0,PngPagePlanner.CONTINUATION_TABLE_Y);
        assertEquals(0,PngPagePlanner.BOTTOM_MARGIN);
        for(int count=1;count<=120;count++){
            int[] heights=rows(count,54);
            ArrayList<int[]> pages=PngPagePlanner.plan(heights,552,66);
            int next=0;
            for(int i=0;i<pages.size();i++){
                int[] range=pages.get(i);
                assertEquals(next,range[0]);
                int bottom=PngPagePlanner.tableBottom(heights,range[0],range[1],552,66,i==0);
                int height=PngPagePlanner.pageHeight(bottom,i==pages.size()-1);
                assertTrue(height<=PngPagePlanner.PAGE_HEIGHT);
                if(i<pages.size()-1)assertEquals(bottom,height);
                next=range[1];
            }
            assertEquals(count,next);
        }
    }

    @Test public void allPagesAreCroppedToActualRowsForShortAndLongLists()throws Exception{
        int[] counts={0,1,5,8,9,10,14,15,38,39,56,57,120,500};
        for(int count:counts){
            int[] heights=rows(count,54);
            ArrayList<int[]> pages=PngPagePlanner.plan(heights,552,66);
            int next=0;
            for(int i=0;i<pages.size();i++){
                int[] range=pages.get(i);
                assertEquals(next,range[0]);
                boolean first=i==0, last=i==pages.size()-1;
                if(!first)assertEquals(0,PngPagePlanner.CONTINUATION_TABLE_Y);
                int bottom=PngPagePlanner.tableBottom(heights,range[0],range[1],552,66,first);
                int height=PngPagePlanner.pageHeight(bottom,last);
                assertTrue("Page exceeds maximum height for "+count+" rows",height<=PngPagePlanner.PAGE_HEIGHT);
                if(!last)assertEquals("Non-final page must end exactly at its final row",bottom,height);
                next=range[1];
            }
            assertEquals("All rows must be exported exactly once for "+count+" rows",count,next);
        }
    }

    @Test public void rejectsRowThatCannotFitBesideFinalArtwork(){
        try{
            PngPagePlanner.plan(new int[]{1200},552,66);
            fail("Expected a clear final-page capacity error");
        }catch(IOException expected){assertTrue(expected.getMessage().contains("final PNG page"));}
    }
}
