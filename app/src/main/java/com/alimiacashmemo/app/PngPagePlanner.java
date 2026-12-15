package com.alimiacashmemo.app;

import java.io.IOException;
import java.util.ArrayList;

/** Plans A4 portrait PNG pages: full header once, continuous rows, finishing art at the end. */
final class PngPagePlanner {
    static final int PAGE_HEIGHT=1493;
    static final int OUTPUT_WIDTH=2480;
    static final int SIDE_MARGIN_PX=(int)Math.ceil(4d*300d/25.4d);
    static final int DESIGN_WIDTH=1056;
    static final float PIXEL_SCALE=(OUTPUT_WIDTH-2f*SIDE_MARGIN_PX)/DESIGN_WIDTH;
    static final int FOOTER_HEIGHT=353;
    // 3 mm at the existing A4 scale, measured from the table's outer stroke.
    static final int PRODUCT_TOP_INSET=8;
    static final float TABLE_BORDER_HALF=1.2f;
    static final float THREE_MM=(float)(3d*300d/25.4d)/PIXEL_SCALE;
    static final int FOOTER_GAP=(int)Math.ceil(THREE_MM+TABLE_BORDER_HALF-PRODUCT_TOP_INSET);
    // Minimum space to retain the full outer table stroke.
    static final int BOTTOM_MARGIN=2;
    static final int PRODUCT_ARTWORK_HEIGHT=265;
    static final int CONTINUATION_TABLE_Y=2;

    private PngPagePlanner(){}

    static int footerTop(int tableBottom){return tableBottom+FOOTER_GAP;}

    static int tableBottom(int[] heights,int start,int end,int firstTableY,int firstHeaderHeight,boolean firstPage){
        int bottom=firstPage?firstTableY+firstHeaderHeight:CONTINUATION_TABLE_Y;
        for(int i=start;i<end;i++)bottom+=heights[i];
        return bottom;
    }

    static int pageHeight(int tableBottom,boolean finalPage){
        return finalPage?footerTop(tableBottom)+FOOTER_HEIGHT:tableBottom+BOTTOM_MARGIN;
    }

    static int outputHeight(int pageHeight){
        return (int)Math.ceil(pageHeight*(double)PIXEL_SCALE);
    }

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
