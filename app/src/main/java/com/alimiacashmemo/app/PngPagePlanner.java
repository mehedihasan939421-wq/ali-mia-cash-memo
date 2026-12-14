package com.alimiacashmemo.app;

import java.io.IOException;
import java.util.ArrayList;

/** Plans A4 portrait PNG pages: full header once, continuous rows, finishing art at the end. */
final class PngPagePlanner {
    static final int PAGE_HEIGHT=1493;
    static final int FOOTER_HEIGHT=353;
    static final int FOOTER_GAP=12;
    static final int BOTTOM_MARGIN=72;
    static final int PRODUCT_ARTWORK_HEIGHT=265;
    static final int CONTINUATION_TABLE_Y=96;

    private PngPagePlanner(){}

    static int footerTop(){return PAGE_HEIGHT-FOOTER_HEIGHT;}

    static ArrayList<int[]> plan(int[] rowHeights,int firstTableY,int firstHeaderHeight)throws IOException{
        if(rowHeights==null)throw new IOException("PNG product rows are missing");
        int firstRowsY=firstTableY+firstHeaderHeight;
        int firstPageCapacity=PAGE_HEIGHT-BOTTOM_MARGIN-firstRowsY;
        int firstFinalCapacity=PAGE_HEIGHT-FOOTER_HEIGHT-FOOTER_GAP-firstRowsY;
        int continuationCapacity=PAGE_HEIGHT-BOTTOM_MARGIN-CONTINUATION_TABLE_Y;
        int finalContinuationCapacity=PAGE_HEIGHT-FOOTER_HEIGHT-FOOTER_GAP-CONTINUATION_TABLE_Y;
        if(firstPageCapacity<0||firstFinalCapacity<0||continuationCapacity<=0||finalContinuationCapacity<0)
            throw new IOException("PNG page has no room for product rows");

        long totalHeight=0;
        for(int height:rowHeights){
            if(height<=0)throw new IOException("Invalid PNG product row height");
            totalHeight+=height;
        }
        ArrayList<int[]> pages=new ArrayList<>();
        if(totalHeight<=firstFinalCapacity){
            pages.add(new int[]{0,rowHeights.length});
            return pages;
        }

        // Page one has the full header, customer details and table column heading.
        int firstEnd=0;
        long firstUsed=0;
        while(firstEnd<rowHeights.length-1&&firstUsed+rowHeights[firstEnd]<=firstPageCapacity){
            firstUsed+=rowHeights[firstEnd];
            firstEnd++;
        }
        // If a single unusually tall row cannot fit below the header, keep page one as the cover.
        pages.add(new int[]{0,firstEnd});
        int start=firstEnd;
        long remainingHeight=totalHeight-firstUsed;

        // Middle pages contain only the next product rows, without repeating the header.
        while(remainingHeight>finalContinuationCapacity){
            int end=start;
            long used=0;
            while(end<rowHeights.length-1&&used+rowHeights[end]<=continuationCapacity){
                used+=rowHeights[end];
                end++;
            }
            if(end==start){
                if(start<rowHeights.length&&rowHeights[start]>finalContinuationCapacity)
                    throw new IOException("A product row is too tall for the final PNG page");
                throw new IOException("A product row is too tall for a continuation PNG page");
            }
            pages.add(new int[]{start,end});
            start=end;
            remainingHeight-=used;
        }
        if(remainingHeight>finalContinuationCapacity)
            throw new IOException("Final PNG page would clip product rows");
        pages.add(new int[]{start,rowHeights.length});
        return pages;
    }
}
