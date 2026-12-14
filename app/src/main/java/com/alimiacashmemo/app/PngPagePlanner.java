package com.alimiacashmemo.app;

import java.io.IOException;
import java.util.ArrayList;

/** Plans fixed A4 portrait PNG pages without shrinking or clipping product rows. */
final class PngPagePlanner {
    static final int PAGE_HEIGHT=1493;
    static final int FOOTER_HEIGHT=353;
    static final int FOOTER_GAP=12;
    static final int BOTTOM_MARGIN=72;
    static final int PRODUCT_ARTWORK_HEIGHT=265;

    private PngPagePlanner(){}

    static int footerTop(){return PAGE_HEIGHT-FOOTER_HEIGHT;}

    static ArrayList<int[]> plan(int[] rowHeights,int tableY,int headerHeight)throws IOException{
        if(rowHeights==null)throw new IOException("PNG product rows are missing");
        int normalCapacity=PAGE_HEIGHT-BOTTOM_MARGIN-tableY-headerHeight;
        int finalCapacity=PAGE_HEIGHT-FOOTER_HEIGHT-FOOTER_GAP-tableY-headerHeight;
        if(normalCapacity<=0||finalCapacity<0)throw new IOException("PNG page has no room for product rows");

        long totalHeight=0;
        for(int height:rowHeights){
            if(height<=0)throw new IOException("Invalid PNG product row height");
            totalHeight+=height;
        }
        ArrayList<int[]> pages=new ArrayList<>();
        if(totalHeight<=finalCapacity){
            pages.add(new int[]{0,rowHeights.length});
            return pages;
        }

        // Fill the final page from the end first, reserving its bottom finishing artwork.
        int finalStart=rowHeights.length;
        long finalUsed=0;
        while(finalStart>0&&finalUsed+rowHeights[finalStart-1]<=finalCapacity){
            finalUsed+=rowHeights[finalStart-1];
            finalStart--;
        }
        if(finalStart==rowHeights.length)
            throw new IOException("A product row is too tall for the final PNG page");

        // Fill earlier pages to their available height; every row remains intact.
        int start=0;
        while(start<finalStart){
            int end=start;
            long used=0;
            while(end<finalStart&&used+rowHeights[end]<=normalCapacity){
                used+=rowHeights[end];
                end++;
            }
            if(end==start)throw new IOException("A product row is too tall for an A4 PNG page");
            pages.add(new int[]{start,end});
            start=end;
        }
        pages.add(new int[]{finalStart,rowHeights.length});
        return pages;
    }
}
