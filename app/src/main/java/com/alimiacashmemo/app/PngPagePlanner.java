package com.alimiacashmemo.app;

import java.io.IOException;

/** Calculates one continuous, tightly-cropped PNG image containing every selected product row. */
final class PngPagePlanner {
    static final int OUTPUT_WIDTH=2480;
    static final int DESIGN_WIDTH=1056;
    static final float PIXEL_SCALE=OUTPUT_WIDTH/(float)DESIGN_WIDTH;
    static final float TABLE_SIDE_MARGIN_MM=4f;
    static final int TABLE_SIDE_MARGIN_UNITS=(int)Math.round(TABLE_SIDE_MARGIN_MM*300d/25.4d/PIXEL_SCALE);
    static final int FOOTER_HEIGHT=353;
    // 3 mm measured from the table's outer stroke to the first product-artwork pixels.
    static final int PRODUCT_TOP_INSET=8;
    static final float TABLE_BORDER_HALF=1.2f;
    static final float THREE_MM=(float)(3d*300d/25.4d)/PIXEL_SCALE;
    static final int FOOTER_GAP=(int)Math.ceil(THREE_MM+TABLE_BORDER_HALF-PRODUCT_TOP_INSET);
    static final int PRODUCT_ARTWORK_HEIGHT=265;
    static final int MAX_OUTPUT_HEIGHT=30000;
    static final long MAX_OUTPUT_PIXELS=50_000_000L;
    static final float MIN_OUTPUT_SCALE=0.5f;

    private PngPagePlanner(){}

    static int footerTop(int tableBottom){return tableBottom+FOOTER_GAP;}

    static int singlePageTableBottom(int[] heights,int firstTableY,int firstHeaderHeight)throws IOException{
        if(heights==null)throw new IOException("PNG product rows are missing");
        long bottom=(long)firstTableY+firstHeaderHeight;
        for(int height:heights){
            if(height<=0)throw new IOException("Invalid PNG product row height");
            bottom+=height;
            if(bottom>Integer.MAX_VALUE)throw new IOException("PNG product list is too long");
        }
        return (int)bottom;
    }

    static int pageHeight(int tableBottom){
        return footerTop(tableBottom)+FOOTER_HEIGHT;
    }

    static int outputWidth(float scale){
        return (int)Math.ceil(DESIGN_WIDTH*(double)scale);
    }

    static int outputHeight(int pageHeight,float scale){
        return (int)Math.ceil(pageHeight*(double)scale);
    }

    /** Reduces resolution only when needed to keep one tall bitmap within safe Android memory limits. */
    static float singleImageScale(int pageHeight)throws IOException{
        if(pageHeight<=0)throw new IOException("Invalid PNG image height");
        float scale=Math.min(PIXEL_SCALE,(MAX_OUTPUT_HEIGHT-1)/(float)pageHeight);
        for(int attempt=0;attempt<128;attempt++){
            long pixels=(long)outputWidth(scale)*outputHeight(pageHeight,scale);
            if(pixels<=MAX_OUTPUT_PIXELS)break;
            scale*=0.98f;
        }
        long pixels=(long)outputWidth(scale)*outputHeight(pageHeight,scale);
        if(scale<MIN_OUTPUT_SCALE||outputHeight(pageHeight,scale)>MAX_OUTPUT_HEIGHT||pixels>MAX_OUTPUT_PIXELS)
            throw new IOException("এই তালিকাটি একটি PNG ছবিতে রাখার জন্য অতিরিক্ত লম্বা। পণ্যের লেখা ছোট না করে তালিকা কমাতে হবে।");
        return scale;
    }
}
