package com.alimiacashmemo.app;
import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;

import android.net.Uri;
import android.text.*;
import android.util.AtomicFile;
import android.util.Log;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    static final String SHOP="আলী ইলেকট্রিক ও প্লাম্বার";
    static final String PDF_SUBTITLE="অভিজ্ঞ মিস্ত্রি দ্বারা ইলেকট্রিক এবং প্লাম্বার কাজ করানো হয়";
    static final int PDF_FIRST_TABLE_Y=440, PDF_CONTINUATION_TABLE_Y=48, PDF_FINAL_EXTRA=0;
    static final float PDF_MARGIN_MM=9f;
    static final int PDF_TITLE_SIZE=92, PDF_TITLE_X=0, PDF_TITLE_Y=0, PDF_TITLE_WIDTH=1056, PDF_TITLE_HEIGHT=88;
    static final int PDF_SUBTITLE_FONT_SIZE=30, PDF_SUBTITLE_X=24, PDF_SUBTITLE_Y=90,
        PDF_SUBTITLE_WIDTH=1008, PDF_SUBTITLE_HEIGHT=40;
    static final int PDF_INFO_FONT_SIZE=32;
    static final int PDF_TITLE_COLOR=0xff0b4b9d;
    static final int PDF_ADDRESS_COLOR=0xffc2185b;
    static final int PDF_SHOP_PHONE_COLOR=0xff008000;
    static final int PDF_TABLE_HEADER_FONT_SIZE=31, PDF_TABLE_BODY_FONT_SIZE=29;
    static final int PDF_TABLE_ROW_MIN_HEIGHT=46, PDF_TABLE_PAD_Y=3;
    static final int PDF_LEFT_X=35, PDF_LEFT_WIDTH=500;
    static final int PDF_RIGHT_X=548, PDF_RIGHT_WIDTH=488;
    static final int PDF_ADDRESS_Y=174, PDF_MEMO_Y=226, PDF_CUSTOMER_Y=282, PDF_HEADER_RULE_Y=142;
    static final int PDF_DATE_X=PDF_RIGHT_X, PDF_DATE_Y=378, PDF_DATE_WIDTH=PDF_RIGHT_WIDTH;
    static final int PDF_CUSTOMER_VILLAGE_X=PDF_LEFT_X, PDF_CUSTOMER_VILLAGE_Y=330,
        PDF_CUSTOMER_VILLAGE_WIDTH=PDF_LEFT_WIDTH;
    static final int PDF_CUSTOMER_PHONE_X=PDF_LEFT_X, PDF_CUSTOMER_PHONE_Y=378,
        PDF_CUSTOMER_PHONE_WIDTH=PDF_LEFT_WIDTH;
    static final int GREEN=0xff123d38, TEAL=0xff176a59, INK=0xff192b28, GOLD=0xffe7c88b, PAPER=0xfff1f5f3;
    static final int BACKUP_CREATE=43, BACKUP_OPEN=44;
    static final int BACKUP_MAX_BYTES=64*1024*1024, BACKUP_MAX_MEMOS=5000;
    static final String BACKUP_FORMAT="electric-hisab-memos";
    static final int SAVE_PNG=42, PAGE_SIZE=10, FIRST_PAGE_SIZE=22, SECOND_PAGE_SIZE=26, THIRD_PAGE_SIZE=37, FOURTH_PAGE_SIZE=30, FIFTH_PAGE_SIZE=30, SIXTH_PAGE_SIZE=38, SEVENTH_PAGE_SIZE=22, EIGHTH_PAGE_SIZE=46, PAGE_COUNT=8;
    static final String[] FIRST_PAGE_PRODUCTS={"১১/৪ পাইপ","১১/৪ এলবো","১১/৪ টি","১১/৪ সকেট","১১/৪ নিপেল","১১/৪ ইউনিয়ন","১১/৪ ৪৫ডিগ্রি এলবো","১১/৪ টাংকি ফিটিং","১১/৪ বল বাল্প","১১/৪ femel সকেট","১১/৪ mel সকেট","১১/৪×১\" টি","১১/৪×১\" সকেট","১১/৪×১\" এলবো","১১/৪ কেলাম","১১/৪ স্ক্রপ","রয়েল প্লাক","১০০০লিটার টাংকি 3 লেয়ার","৫০০লিটার টাংকি ৩লেয়ার","১১/৪ বোনফ্লাক","ঘ্যেটেপ","cpvc ২০০গাম"};
    // Previous catalog names are used only to migrate unused rows safely.
    static final String[] LEGACY_FIRST_PAGE_PRODUCTS={"Pvc.cpvc","1\" পাইপ","১\" এলবো","১\" টি","১\" নিপেল","১\" সকেট","১\"ইউনিয়ন","১\" mel সকেট","১\" femelসকেট","১ ৩/৪mel সকেট","১x১/২ টি","১x ১/২ এলবো","১x১/২ সকেট","১/২\"বন প্লাগ","১\"বন প্লাগ","১\" কেপ","১\"বল বালপ","১/২বল বালপ","৩/৪বল বালপ","১\"কনসেলপস্টপ কল","৩/৪কনসেল  পস্টপ কল","২৫mmক্লিপ","৫\". ডিস"};
    static final String[] SECOND_PAGE_PRODUCTS={"১\" পাইপ","১\" এলবো","১\" টি","১\" নিপেল","১\" সকেট","১\" ইউনিয়ন","১\" mel সকেট","১\" femelসকেট","১ ৩/৪mel সকেট","১x১/২ টি","১x ১/২ এলবো","১x১/২ সকেট","১/২\"বন প্লাগ","১\"বন প্লাগ","১\" কেপ","১x৩/৪ সকেট","১\"বল বালপ","১/২বল বালপ","৩/৪বল বালপ","১\"কনসেলপস্টপ কল","৩/৪কনসেল  পস্টপ কল","২৫mmক্লিপ","৫\". ডিস","cpvc ১০০.গাম","cpvc  ২৫০mগাম","থ্যেটেপ"};
    static final String[] THIRD_PAGE_PRODUCTS={"৩/৪ কয়েল পাইপ","৩\"/৪ পাইপ","৩\"/৪ এলবো","৩\"/৪ টি","৩\"/৪ নিপেল","৩\"/৪ ইউনিয়ন","৩\"/৪ সকেট","৩\"/৪ জি আই সকেট","১১/২x  ৩/৪জালাই টি","২\" x১\" জ্বালাইটি","১\" সকেট","৩/৪x১/২ টি","৩/৪x১/২এলবো","৩/৪x১/২সকেট","৩/৪ বোন ব্লাক","১/২বল বাল্প","৩/৪বল বাল্প","১\"বল বাল্প","১/২নিপেন","১/২শর্ট পিস","৩/৪চেকবাল্প","৩/৪ওপেন চেকবাল্প","১\"ওপেন চেক বাল্প","১\"চেকবাল্প","৩/৪ হোস কেলাম","৩/৪ কেলাম","১ কেলাম","১\"স্ক্রপ","১১/৪ স্ক্রুপ","রয়েল প্লাগ","১ hp মোটর","৩/৪ হোস পাইপ","থ্যেরটেপ","১/২ বনফ্লক","১x৩/৪ টি","১x৩/৪ এলবো","১x৩/৪ সকেট"};
    static final String[] FOURTH_PAGE_PRODUCTS={"৪\"পাইপ","৪\" এলবো","৪\" টি","৪\"অফ সাইট","৪\"সকেট","৪\"লং টাপ","৪\"শর্ট টাপ","৪\"কাউয়াল","৪\" কেলাম","১১/২ স্ক্রুপ","রয়েল প্লাগ","৪\"ব্যাক ডোর টি","৪\"right সাইট ডোর টি","৪\"rape  সাইট ডোর টি","৪\" Y টি","৪\"+টি","৪\"সাইট ডোরএলবো","৪\" ব্যাক ডোর এলবো","৪\"ইন ক্যাপ","৪\"বন কেপ","৪\"x11/2 বুশ","৪\"x৩ বুস","১২০miliগাম","২৫০mili গাম","৫০০miliগাম","লো কমট","৪০.mm পাইপ","৪০ mmএলোব","৪০mm টি","৪০.mm ৪৫ডিগ্রি এলবো"};
    static final String[] FIFTH_PAGE_PRODUCTS={"বিপ কল","এগেল ইস্টপ কল","বিপ এগেল টুইন কল","পুসাওয়ার","হেন সাওয়ার","জরনা","লোডাওন","কনার স্লেপ","টাওয়ারের","রিন টাওয়ারের","সাবান দানি","টিস্যু বক্স","লিকুইড বোক্স","লেত পাইপ","গরম পানি লেত পাইপ","লুকিং গ্লাস","স্লেপ","গ্লাস ক্লি","১১/৪ ওয়েস্টার","১১/৪ম্যাজিক পাইপ","১১/৪ওয়েস্টার অটো","বেসিনের রয়েল বোর্ড","কোরিয়ান পুন্টি","১১/২ওয়েস্টার","১১/২ম্যাজিক","বেসিন পিলার কল","বেসিন","হাই কোমট জেট প্লাস","ক্যাবিনেট বেসিন","ওয়াল হ্যাঙ্গিং কমট"};
    static final String[] SIXTH_PAGE_PRODUCTS={"৩/৪ কয়েল পাইপ","৩/৪পাইপ","৩/৪ শর্ট ব্যান","৩/৪ লং ব্যান","৩/৪ সকেট","৩/৪ সার্কুলার বক্স ডাবল","৩/৪ সার্কুলার বক্স সিঙ্গেল","৩/৪ দোরপাইপ","ফ্যান বক্স","১৫০mmকেবল টাই","২০০কেবল টাই","২৫০mm কেবল টাই","৩০mmকেবল টাই","২\"মার্কিন টেপ","কসটিপ","ফ্লেক্সি ব্লেট","৫\"ডিস","সুপার গোলপ বড়","৬×৯ডিবি বক্স","১০×১৬ডিবি বক্স","৮×১২ডিবি বক্স","১৬×২০ডিবি বক্স এসডিবি","১/২\"দোরপাইপ","১/২\"পাইপ","১/২\"এলবো","১/২\"টি","১/২ সকেট","১৪mm কিলিপ","১৬ mmকিলিপ","২০mmকিলিপ","২৫mmকিলিপ","৩০mmকিলিপ","mk ১গেং স্টিল তলা","mk ২ গেংস্টিল তলা","mk৩ গেং স্টিল তলা","mk ৪ গেং স্টিল তলা","৫x১০ স্টিল বোড","৭x১২ স্টিল বোড"};
    static final String[] SEVENTH_PAGE_PRODUCTS={"১.১তার লাল","১.১তার কালো","১.৩তার কালো","১.৩তার লাল","১.৫তার হলুদ","১.৫ তার লাল","১.৫তার সবুজ সিঙ্গেল কভার","২.০তার লাল","২.০তার কালো","২.০তার হলুদ","২.৫তার লাল","২.৫তার কালো","৩.০তার লাল","৩.০কালো","লাল কসটিপ","কসটিপ কালো","কসটিপ হলুদ","কসটিপ সাদা","কসটিপ সবুজ","wifi তার","ডিস তার","১৬নাম্বার গুনা"};
    static final String[] EIGHTH_PAGE_PRODUCTS={"mk ১গ্যাং সুইচ","mk ২গেং সুইচ","mk৩গেং সুইচ","mk৪গংসুইচ","mk  ডিমার","mk৩ pinসকেট","mk৬pinসকেট","mk ১০সকেট","mk acসকেট","mkবেল পোষ","mk  ডিপি সুইচ","mkরিমোট কন্ট্রোল সুইচ","wifi সকেট","ডিস সকেট","mk ফ্লোসছ বোড","Hp৬ ampr mcb সার্কিট বেকার","Hp৭ ampr mcb সার্কিট বেকার","Hp10ampr mcb সার্কিট বেকার","Hp12 ampr mcb সার্কিট বেকার","Hp16 ampr mcb সার্কিট বেকার","Hp20 ampr mcb সার্কিট বেকার","32ampr RRCB","40ampr RRCB","63ampr RRCB","Dp32 ampr mcb সার্কিট বেকার","Dp40ampr mcb সার্কিট বেকার","Dp 63ampr mcb সার্কিট বেকার","৷বাটাম ফোল্ডার","সিলিংক লুস","কলিং বেল","৬x১২এবোনাট বোড","৭x৭এবোনাট বোড","৫x৫এবোনাট বোড","৩/৪ স্ক্রপ","১\" স্ক্রপ","১১/২\"স্ক্রপ","১১/৪স্ক্রপ","২\"স্ক্রপ","২.৫স্ক্রপ","রয়েল প্লাগ","রয়েল প্লাক","১২ what প্যানেল লাইট","১৫whatপ্যানেল লাইট","৪০what টিউবলাইট","৩x৩স্পটলাইট","টয়লেট সেট গ্লাস লাইট"};
    Typeface kalpurush, kalpurushBold;
    Bitmap toiletArtwork, waterPumpArtwork, breakerArtwork;
    JSONObject memo; LinearLayout root, rows; int currentPage=0; EditText firstEmptyDescription;
    File pendingPng; ArrayList<File> pendingPngs=new ArrayList<>(); int pendingPngIndex=0;
    boolean loading=false, storageBlocked=false, pristineDraft=false, startupUiFailed=false;
    String num(BigDecimal x){ return x.stripTrailingZeros().toPlainString(); }
    String bn(String s){ StringBuilder b=new StringBuilder(); for(char c:s.toCharArray()) b.append(c>='0'&&c<='9'?(char)('০'+c-'0'):c); return b.toString(); }
    BigDecimal amount(String s){try { StringBuilder b=new StringBuilder(); for(char c:s.trim().toCharArray()) b.append(c>='০'&&c<='৯'?(char)('0'+c-'০'):c); String v=b.toString(); if(!v.matches("[0-9]*(\\.[0-9]{0,2})?"))return BigDecimal.ZERO; BigDecimal n=new BigDecimal(v);return n.signum()<0?BigDecimal.ZERO:n;} catch(Exception e){return BigDecimal.ZERO;} }
    boolean validMoney(String s){StringBuilder b=new StringBuilder();for(char c:s.trim().toCharArray())b.append(c>='০'&&c<='৯'?(char)('0'+c-'০'):c);return b.toString().matches("[0-9]*(\\.[0-9]{0,2})?")&&!b.toString().equals(".");}
    int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    void put(JSONObject o,String k,Object v){try{o.put(k,v);}catch(JSONException e){throw new IllegalStateException(e);}}
    JSONArray items(){return memo.optJSONArray("items");}
    JSONObject item(){JSONObject o=new JSONObject();put(o,"description","");put(o,"quantity","");put(o,"amount","");return o;}
    void replaceItem(int index,JSONObject replacement){try{items().put(index,replacement);}catch(JSONException e){throw new IllegalStateException(e);}}
    int totalItemCount(){return FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE+FIFTH_PAGE_SIZE+SIXTH_PAGE_SIZE+SEVENTH_PAGE_SIZE+EIGHTH_PAGE_SIZE;}
    int pageStart(int page){if(page<=0)return 0;if(page==1)return FIRST_PAGE_SIZE;if(page==2)return FIRST_PAGE_SIZE+SECOND_PAGE_SIZE;if(page==3)return FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE;if(page==4)return FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE;if(page==5)return FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE+FIFTH_PAGE_SIZE;if(page==6)return FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE+FIFTH_PAGE_SIZE+SIXTH_PAGE_SIZE;return FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE+FIFTH_PAGE_SIZE+SIXTH_PAGE_SIZE+SEVENTH_PAGE_SIZE;}
    int pageCapacity(int page){if(page==0)return FIRST_PAGE_SIZE;if(page==1)return SECOND_PAGE_SIZE;if(page==2)return THIRD_PAGE_SIZE;if(page==3)return FOURTH_PAGE_SIZE;if(page==4)return FIFTH_PAGE_SIZE;if(page==5)return SIXTH_PAGE_SIZE;if(page==6)return SEVENTH_PAGE_SIZE;return EIGHTH_PAGE_SIZE;}
    int pageEnd(int page){return Math.min(items().length(),pageStart(page)+pageCapacity(page));}
    int serialForIndex(int index){
        if(index<FIRST_PAGE_SIZE)return index+1;
        if(index<FIRST_PAGE_SIZE+SECOND_PAGE_SIZE)return index-FIRST_PAGE_SIZE+1;
        if(index<FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE)return index-FIRST_PAGE_SIZE-SECOND_PAGE_SIZE+1;
        if(index<FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE)return index-FIRST_PAGE_SIZE-SECOND_PAGE_SIZE-THIRD_PAGE_SIZE+1;
        if(index<FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE+FIFTH_PAGE_SIZE)return index-FIRST_PAGE_SIZE-SECOND_PAGE_SIZE-THIRD_PAGE_SIZE-FOURTH_PAGE_SIZE+1;
        if(index<FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE+FIFTH_PAGE_SIZE+SIXTH_PAGE_SIZE)return index-FIRST_PAGE_SIZE-SECOND_PAGE_SIZE-THIRD_PAGE_SIZE-FOURTH_PAGE_SIZE-FIFTH_PAGE_SIZE+1;
        if(index<FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE+FIFTH_PAGE_SIZE+SIXTH_PAGE_SIZE+SEVENTH_PAGE_SIZE)return index-FIRST_PAGE_SIZE-SECOND_PAGE_SIZE-THIRD_PAGE_SIZE-FOURTH_PAGE_SIZE-FIFTH_PAGE_SIZE-SIXTH_PAGE_SIZE+1;
        return index-FIRST_PAGE_SIZE-SECOND_PAGE_SIZE-THIRD_PAGE_SIZE-FOURTH_PAGE_SIZE-FIFTH_PAGE_SIZE-SIXTH_PAGE_SIZE-SEVENTH_PAGE_SIZE+1;
    }
    void arrayPut(JSONArray a,int index,JSONObject value){try{a.put(index,value);}catch(JSONException e){throw new IllegalStateException(e);}}
    void seedFirstPageCatalog(JSONArray a){
        for(int i=0;i<FIRST_PAGE_PRODUCTS.length;i++){
            JSONObject row=a.optJSONObject(i);
            if(row==null){row=item();arrayPut(a,i,row);}
            String existing=row.optString("description").trim();
            boolean oldPreset=i<LEGACY_FIRST_PAGE_PRODUCTS.length&&existing.equals(LEGACY_FIRST_PAGE_PRODUCTS[i]);
            // Update unused preset rows, but never change a description attached to entered quantities or amounts.
            if(!hasEnteredValues(row)&&(existing.isEmpty()||oldPreset))put(row,"description",FIRST_PAGE_PRODUCTS[i]);
        }
    }
    void copyRows(JSONArray source,JSONArray destination,int oldStart,int newStart,int count){
        for(int i=0;i<count;i++){
            int oldIndex=oldStart+i;
            JSONObject row=source.optJSONObject(oldIndex);
            if(row!=null)arrayPut(destination,newStart+i,row);
        }
    }
    void archiveLegacyFirstPageExtra(JSONArray oldRows){
        JSONObject extra=oldRows.optJSONObject(22);
        if(extra==null)return;
        String description=extra.optString("description").trim();
        boolean oldPreset=description.equals(LEGACY_FIRST_PAGE_PRODUCTS[22]);
        // Keep any previously used/custom 23rd-row data in the saved memo, but not as an active product row.
        if(hasEnteredValues(extra)||(!description.isEmpty()&&!oldPreset)){
            if(!memo.has("retiredFirstPageExtra"))put(memo,"retiredFirstPageExtra",extra);
        }
    }
    JSONArray emptyRows(){
        JSONArray result=new JSONArray();
        for(int i=0;i<totalItemCount();i++)result.put(item());
        return result;
    }
    void seedSecondPageCatalog(JSONArray a){
        for(int i=0;i<SECOND_PAGE_PRODUCTS.length;i++){
            int index=FIRST_PAGE_SIZE+i;
            JSONObject row=a.optJSONObject(index);
            if(row==null){row=item();arrayPut(a,index,row);}
            // The new catalog replaces every previous second-page product description.
            put(row,"description",SECOND_PAGE_PRODUCTS[i]);
        }
    }
    boolean isSelectedProduct(JSONObject row){
        return row!=null&&!row.optString("quantity").trim().isEmpty();
    }
    boolean hasEnteredValues(JSONObject row){
        return row!=null&&(!row.optString("quantity").trim().isEmpty()||!row.optString("amount").trim().isEmpty());
    }
    void seedThirdPageCatalog(JSONArray a){
        for(int i=0;i<THIRD_PAGE_PRODUCTS.length;i++){
            int index=FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+i;
            JSONObject row=a.optJSONObject(index);
            if(row==null){row=item();arrayPut(a,index,row);}
            // Never relabel a previously entered custom product or its recorded amounts.
            if(row.optString("description").trim().isEmpty()&&!hasEnteredValues(row))
                put(row,"description",THIRD_PAGE_PRODUCTS[i]);
        }
    }
    void seedFourthPageCatalog(JSONArray a){
        for(int i=0;i<FOURTH_PAGE_PRODUCTS.length;i++){
            int index=FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+i;
            JSONObject row=a.optJSONObject(index);
            if(row==null){row=item();arrayPut(a,index,row);}
            if(row.optString("description").trim().isEmpty()&&!hasEnteredValues(row))
                put(row,"description",FOURTH_PAGE_PRODUCTS[i]);
        }
    }
    void seedFifthPageCatalog(JSONArray a){
        for(int i=0;i<FIFTH_PAGE_PRODUCTS.length;i++){
            int index=FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE+i;
            JSONObject row=a.optJSONObject(index);
            if(row==null){row=item();arrayPut(a,index,row);}
            if(row.optString("description").trim().isEmpty()&&!hasEnteredValues(row))
                put(row,"description",FIFTH_PAGE_PRODUCTS[i]);
        }
    }
    void seedSixthPageCatalog(JSONArray a){
        for(int i=0;i<SIXTH_PAGE_PRODUCTS.length;i++){
            int index=FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE+FIFTH_PAGE_SIZE+i;
            JSONObject row=a.optJSONObject(index);
            if(row==null){row=item();arrayPut(a,index,row);}
            if(row.optString("description").trim().isEmpty()&&!hasEnteredValues(row))
                put(row,"description",SIXTH_PAGE_PRODUCTS[i]);
        }
    }
    void seedSeventhPageCatalog(JSONArray a){
        for(int i=0;i<SEVENTH_PAGE_PRODUCTS.length;i++){
            int index=FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE+FIFTH_PAGE_SIZE+SIXTH_PAGE_SIZE+i;
            JSONObject row=a.optJSONObject(index);
            if(row==null){row=item();arrayPut(a,index,row);}
            if(row.optString("description").trim().isEmpty()&&!hasEnteredValues(row))
                put(row,"description",SEVENTH_PAGE_PRODUCTS[i]);
        }
    }
    void seedEighthPageCatalog(JSONArray a){
        for(int i=0;i<EIGHTH_PAGE_PRODUCTS.length;i++){
            int index=FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE+FIFTH_PAGE_SIZE+SIXTH_PAGE_SIZE+SEVENTH_PAGE_SIZE+i;
            JSONObject row=a.optJSONObject(index);
            if(row==null){row=item();arrayPut(a,index,row);}
            if(row.optString("description").trim().isEmpty()&&!hasEnteredValues(row))
                put(row,"description",EIGHTH_PAGE_PRODUCTS[i]);
        }
    }
    void ensurePageRows(){
        // The user requested replacement, not archiving, of old second, third and fourth-page rows.
        memo.remove("retiredSecondPageRows");
        memo.remove("retiredThirdPageRows");
        memo.remove("retiredFifthPageRows");
        JSONArray a=items();
        if(a==null){a=new JSONArray();put(memo,"items",a);}
        int layoutVersion=memo.optInt("pageLayoutVersion",1);
        if(layoutVersion<2){
            // Original 10 + 10 + 10 layout: keep the original first-page entries only.
            JSONArray migrated=emptyRows();
            copyRows(a,migrated,0,0,PAGE_SIZE);
            a=migrated;put(memo,"items",a);
        }else if(layoutVersion<3){
            // Previous 23 + 10 + 10 layout: keep the first page; old later catalogs are replaced.
            JSONArray migrated=emptyRows();
            copyRows(a,migrated,0,0,FIRST_PAGE_SIZE);
            archiveLegacyFirstPageExtra(a);
            a=migrated;put(memo,"items",a);
        }else if(layoutVersion<7){
            // Previous 23 + 32 + 27 + 44 + 22 layout: replace old second/third pages.
            JSONArray migrated=emptyRows();
            copyRows(a,migrated,0,0,FIRST_PAGE_SIZE);
            archiveLegacyFirstPageExtra(a);
            copyRows(a,migrated,23+32+27+44,FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE,FIFTH_PAGE_SIZE);
            a=migrated;put(memo,"items",a);
        }else if(layoutVersion<8){
            // Previous 22 + 32 + 27 + 44 + 22 layout: replace old second/third pages.
            JSONArray migrated=emptyRows();
            copyRows(a,migrated,0,0,FIRST_PAGE_SIZE);
            copyRows(a,migrated,FIRST_PAGE_SIZE+32+27+44,FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE,FIFTH_PAGE_SIZE);
            a=migrated;put(memo,"items",a);
        }else if(layoutVersion<9){
            // Previous 22 + 26 + 27 + 44 + 22 layout: replace old second/third pages.
            JSONArray migrated=emptyRows();
            copyRows(a,migrated,0,0,FIRST_PAGE_SIZE);
            copyRows(a,migrated,FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+27+44,FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE,FIFTH_PAGE_SIZE);
            a=migrated;put(memo,"items",a);
        }else if(layoutVersion<10){
            // Version 9 had 22 + 26 + 27 + 44 + 22 rows. Discard old third-page data only.
            JSONArray migrated=emptyRows();
            copyRows(a,migrated,0,0,FIRST_PAGE_SIZE+SECOND_PAGE_SIZE);
            copyRows(a,migrated,FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+27+44,FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE,FIFTH_PAGE_SIZE);
            a=migrated;put(memo,"items",a);
        }else if(layoutVersion<11){
            // Version 10 had 22 + 26 + 37 + 44 + 22 rows. Discard old fourth-page rows.
            // Keep the first three pages and move the fifth page after the new 30-row UPVC page.
            JSONArray migrated=emptyRows();
            copyRows(a,migrated,0,0,FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE);
            copyRows(a,migrated,FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+44,
                    FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE,FIFTH_PAGE_SIZE);
            a=migrated;put(memo,"items",a);
        }else{
            while(a.length()<totalItemCount())a.put(item());
            while(a.length()>totalItemCount())a.remove(a.length()-1);
        }
        if(layoutVersion<12){
            // Version 12 replaces the entire old fifth page; keep pages 1-4 and start page 5 blank.
            JSONArray migrated=emptyRows();
            int retainedRows=FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE;
            copyRows(a,migrated,0,0,retainedRows);
            a=migrated;put(memo,"items",a);
        }
        if(layoutVersion<13){
            // Version 13 adds a clean sixth page while preserving all five existing current catalogs.
            JSONArray migrated=emptyRows();
            int retainedRows=FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE+FIFTH_PAGE_SIZE;
            copyRows(a,migrated,0,0,retainedRows);
            a=migrated;put(memo,"items",a);
        }
        if(layoutVersion<14){
            // Version 14 adds a clean seventh page while preserving all six current catalogs and saved entries.
            JSONArray migrated=emptyRows();
            int retainedRows=FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE+FIFTH_PAGE_SIZE+SIXTH_PAGE_SIZE;
            copyRows(a,migrated,0,0,retainedRows);
            a=migrated;put(memo,"items",a);
        }
        if(layoutVersion<15){
            // Version 15 adds a clean eighth page while preserving all seven current catalogs and saved entries.
            JSONArray migrated=emptyRows();
            int retainedRows=FIRST_PAGE_SIZE+SECOND_PAGE_SIZE+THIRD_PAGE_SIZE+FOURTH_PAGE_SIZE+FIFTH_PAGE_SIZE+SIXTH_PAGE_SIZE+SEVENTH_PAGE_SIZE;
            copyRows(a,migrated,0,0,retainedRows);
            a=migrated;put(memo,"items",a);
        }
        put(memo,"pageLayoutVersion",15);
        int catalogVersion=memo.optInt("catalogVersion",0);
        if(catalogVersion<1)seedFirstPageCatalog(a);
        if(catalogVersion<2)seedSecondPageCatalog(a);
        if(catalogVersion<3)seedThirdPageCatalog(a);
        if(catalogVersion<4)seedFourthPageCatalog(a);
        if(catalogVersion<7)seedFirstPageCatalog(a);
        if(catalogVersion<9)seedSecondPageCatalog(a);
        if(catalogVersion<10)seedThirdPageCatalog(a);
        if(catalogVersion<11)seedFourthPageCatalog(a);
        if(catalogVersion<12)seedFifthPageCatalog(a);
        if(catalogVersion<13)seedSixthPageCatalog(a);
        if(catalogVersion<14)seedSeventhPageCatalog(a);
        if(catalogVersion<15)seedEighthPageCatalog(a);
        put(memo,"catalogVersion",15);
        currentPage=Math.max(0,Math.min(memo.optInt("page",0),pageCount()-1));
    }
    int pageCount(){return PAGE_COUNT;}
    File dir(){File d=new File(getFilesDir(),"memos");d.mkdirs();return d;}
    File memoFile(String id){return new File(dir(),id+".json");}
    JSONObject read(File f)throws Exception {return new JSONObject(new String(new AtomicFile(f).readFully(),java.nio.charset.StandardCharsets.UTF_8));}
    String id(){return memo.optString("id");}
    JSONObject fresh(){JSONObject m=new JSONObject();put(m,"id",UUID.randomUUID().toString());put(m,"date",new SimpleDateFormat("dd/MM/yyyy",Locale.US).format(new Date()));put(m,"customer","");put(m,"village","");put(m,"phone","");put(m,"paid","");put(m,"address",memo==null?getPreferences(MODE_PRIVATE).getString("draftAddress",""):memo.optString("address"));put(m,"shopPhone",memo==null?getPreferences(MODE_PRIVATE).getString("draftShopPhone",""):memo.optString("shopPhone"));JSONArray a=new JSONArray();for(int i=0;i<totalItemCount();i++)a.put(item());seedFirstPageCatalog(a);seedSecondPageCatalog(a);seedThirdPageCatalog(a);seedFourthPageCatalog(a);seedFifthPageCatalog(a);seedSixthPageCatalog(a);seedSeventhPageCatalog(a);seedEighthPageCatalog(a);put(m,"items",a);put(m,"pageLayoutVersion",15);put(m,"catalogVersion",15);put(m,"page",0);return m;}
    boolean save(){if(storageBlocked||memo==null)return false;pristineDraft=false;AtomicFile file=new AtomicFile(memoFile(id()));FileOutputStream out=null;try{put(memo,"updated",System.currentTimeMillis());out=file.startWrite();out.write(memo.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));file.finishWrite(out);getPreferences(MODE_PRIVATE).edit().putString("active",id()).commit();return true;}catch(Exception e){if(out!=null)file.failWrite(out);return false;}}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        try{
            kalpurush=Typeface.createFromAsset(getAssets(),"fonts/kalpurush.ttf");
        }catch(RuntimeException e){
            Log.e("AliMiaCashMemo","Kalpurush font could not be loaded; using system font",e);
            kalpurush=Typeface.DEFAULT;
        }
        kalpurushBold=Typeface.create(kalpurush,Typeface.BOLD);
        toiletArtwork=loadArtworkSafely("images/toilet.webp");
        waterPumpArtwork=loadArtworkBase64("images/water-pump-part-01.b64","images/water-pump-part-02.b64","images/water-pump-part-03.b64","images/water-pump-part-04.b64","images/water-pump-part-05.b64","images/water-pump-part-06.b64");
        breakerArtwork=loadArtworkBase64Safely("images/cnc-breaker-part-01.b64","images/cnc-breaker-part-02.b64","images/cnc-breaker-part-03.b64","images/cnc-breaker-part-04.b64","images/cnc-breaker-part-05.b64");
        boolean recoveredMemo=false;
        String active=getPreferences(MODE_PRIVATE).getString("active","");
        if(active.matches("[a-f0-9-]{36}")){
            try{
                memo=read(memoFile(active));
                if(items()==null)throw new IOException("Missing rows");
            }catch(Exception e){
                Log.e("AliMiaCashMemo","Previous memo could not be read; preserving original file and opening a new memo",e);
                JSONObject unreadable=memo;
                memo=fresh();
                if(unreadable!=null){
                    put(memo,"customer",unreadable.optString("customer"));
                    put(memo,"village",unreadable.optString("village"));
                    put(memo,"phone",unreadable.optString("phone"));
                    put(memo,"paid",unreadable.optString("paid"));
                    put(memo,"date",unreadable.optString("date",memo.optString("date")));
                }
                pristineDraft=true;
                recoveredMemo=true;
            }
        }else{
            memo=fresh();
            pristineDraft=true;
        }
        if(state!=null){
            ArrayList<String> savedPngPaths=state.getStringArrayList("pendingPngPaths");
            if(savedPngPaths!=null){
                pendingPngs=new ArrayList<>();
                for(String path:savedPngPaths)if(path!=null)pendingPngs.add(new File(path));
                pendingPngIndex=Math.max(0,state.getInt("pendingPngIndex",0));
                if(pendingPngIndex<pendingPngs.size())pendingPng=pendingPngs.get(pendingPngIndex);
            }else{
                String pending=state.getString("pendingPng");
                if(pending!=null)pendingPng=new File(pending);
            }
        }
        try{
            show();
            if(recoveredMemo){
                boolean saved=save();
                String message="আগের মেমো ফাইলটি মুছে ফেলা হয়নি; সেটি আগের মতোই রাখা হয়েছে। নতুন মেমো চালু হয়েছে।"+(saved?"":" নতুন মেমোটি এখনো সেভ হয়নি—সেভ করুন।");
                new AlertDialog.Builder(this).setTitle("পুরোনো মেমো পড়া যায়নি").setMessage(message).setPositiveButton("ঠিক আছে",null).setCancelable(false).show();
            }else{
                saveDraftIfNeeded();
            }
        }catch(RuntimeException e){
            startupUiFailed=true;
            Log.e("AliMiaCashMemo","Startup UI failed",e);
            showStartupError();
        }
    }
    void showStartupError(){
        LinearLayout fallback=vertical();
        fallback.setPadding(dp(20),dp(28),dp(20),dp(20));
        fallback.addView(bold("অ্যাপ চালু হতে সমস্যা হয়েছে",20,GREEN));
        fallback.addView(label("আপনার আগের হিসাবের ফাইল মুছবেন না। অ্যাপের ডেটা Clear করবেন না। আবার চেষ্টা করুন অথবা এই সমস্যার স্ক্রিনশট পাঠান।",15,INK));
        button(fallback,"আবার চেষ্টা করুন",this::recreate);
        setContentView(fallback);
    }
    @Override protected void onPause(){super.onPause();if(!loading&&memo!=null&&!storageBlocked)saveDraftIfNeeded();}
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);
        if(pendingPng!=null)state.putString("pendingPng",pendingPng.getAbsolutePath());
        if(pendingPngs!=null&&!pendingPngs.isEmpty()){
            ArrayList<String> paths=new ArrayList<>();
            for(File file:pendingPngs)paths.add(file.getAbsolutePath());
            state.putStringArrayList("pendingPngPaths",paths);
            state.putInt("pendingPngIndex",pendingPngIndex);
        }
    }
    void applyFont(View view){
        if(view instanceof TextView){TextView text=(TextView)view;Typeface current=text.getTypeface();text.setTypeface(current!=null&&current.isBold()?kalpurushBold:kalpurush);}
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++)applyFont(group.getChildAt(i));}
    }
    TextView label(String s,int size,int color){TextView t=new TextView(this);t.setTypeface(kalpurush);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    TextView bold(String s,int size,int color){TextView t=label(s,size,color);t.setTypeface(kalpurushBold);return t;}
    LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    android.graphics.drawable.GradientDrawable bg(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    boolean smallScreen(){return getResources().getConfiguration().screenWidthDp<360;}
    int availableTableWidthDp(){
        int screen=getResources().getConfiguration().screenWidthDp;
        if(screen<=0)screen=Math.round(getResources().getDisplayMetrics().widthPixels/getResources().getDisplayMetrics().density);
        int outer=smallScreen()?8:10,inner=smallScreen()?8:12;
        return Math.max(276,screen-2*outer-2*inner);
    }
    LinearLayout section(){LinearLayout l=vertical();int inset=smallScreen()?8:12;l.setPadding(dp(inset),dp(inset),dp(inset),dp(inset));l.setBackground(bg(Color.WHITE,12));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);root.addView(l,p);return l;}
    void button(LinearLayout parent,String title,Runnable action){
        Button b=new Button(this);b.setTypeface(kalpurush);b.setText(title);b.setTextSize(smallScreen()?12:13);
        b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setSingleLine(false);b.setMaxLines(2);
        b.setMinWidth(0);b.setPadding(dp(3),dp(2),dp(3),dp(2));b.setGravity(Gravity.CENTER);
        b.setBackground(bg(TEAL,8));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(48),1);
        p.setMargins(dp(2),dp(4),dp(2),dp(4));parent.addView(b,p);b.setOnClickListener(v->action.run());
    }
    interface Change{void apply(String s);}
    EditText edit(String value,String hint,int type,int max,Change change){EditText e=new EditText(this);e.setTextSize(14);e.setTextColor(INK);e.setHintTextColor(0xff667873);e.setHint(hint);e.setInputType(type);e.setTypeface(kalpurush);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});e.setText(value);e.setPadding(dp(6),dp(8),dp(6),dp(8));e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xffc6d8d0));e.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int c){if(!loading){change.apply(s.toString());save();}}public void afterTextChanged(Editable s){}});return e;}
    void field(LinearLayout l,String title,String key,int type,int max){l.addView(label(title,13,INK));l.addView(edit(memo.optString(key),title,type,max,s->put(memo,key,s)),new LinearLayout.LayoutParams(-1,-2));}
    void dateField(LinearLayout parent){
        parent.addView(label("তারিখ",13,INK));
        Button select=new Button(this);select.setTypeface(kalpurush);
        select.setAllCaps(false);select.setTextSize(smallScreen()?13:15);select.setTextColor(INK);
        select.setSingleLine(false);select.setMaxLines(2);select.setMinHeight(dp(52));
        select.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
        select.setPadding(dp(12),dp(6),dp(12),dp(6));
        select.setBackground(bg(0xffe5eef0,8));
        select.setText("📅  "+bn(memo.optString("date"))+"   — নির্বাচন করুন");
        select.setContentDescription("ক্যালেন্ডার থেকে দিন, মাস ও সাল নির্বাচন করুন");
        parent.addView(select,new LinearLayout.LayoutParams(-1,dp(52)));
        select.setOnClickListener(v->{
            Calendar cal=Calendar.getInstance();
            try{
                String raw=memo.optString("date");
                StringBuilder normalized=new StringBuilder();
                for(char ch:raw.toCharArray())normalized.append(ch>='০'&&ch<='৯'?(char)('0'+ch-'০'):ch);
                SimpleDateFormat parser=new SimpleDateFormat("dd/MM/yyyy",Locale.US);
                parser.setLenient(false);
                java.text.ParsePosition pos=new java.text.ParsePosition(0);
                Date parsed=parser.parse(normalized.toString(),pos);
                if(parsed!=null&&pos.getIndex()==normalized.length())cal.setTime(parsed);
            }catch(Exception ignored){}
            DatePickerDialog dialog=new DatePickerDialog(this,(view,year,month,day)->{
                String chosen=String.format(Locale.US,"%02d/%02d/%04d",day,month+1,year);
                put(memo,"date",chosen);
                select.setText("📅  "+bn(chosen)+"   — নির্বাচন করুন");
                if(!save())toast("তারিখ সেভ হয়নি — আবার সেভ করুন");
            },cal.get(Calendar.YEAR),cal.get(Calendar.MONTH),cal.get(Calendar.DAY_OF_MONTH));
            dialog.setTitle("দিন, মাস ও সাল নির্বাচন করুন");
            dialog.setButton(DialogInterface.BUTTON_POSITIVE,"নির্বাচন করুন",dialog);
            dialog.setButton(DialogInterface.BUTTON_NEGATIVE,"বাতিল",(DialogInterface.OnClickListener)null);
            dialog.show();applyFont(dialog.getWindow().getDecorView());
        });
    }
    int textType=InputType.TYPE_CLASS_TEXT;
    void show(){ensurePageRows();loading=true;ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(true);scroll.setBackgroundColor(PAPER);root=vertical();int outer=smallScreen()?8:10;root.setPadding(dp(outer),dp(smallScreen()?8:12),dp(outer),dp(smallScreen()?12:16));root.setFocusableInTouchMode(true);scroll.addView(root);setContentView(scroll);
        LinearLayout top=section();top.setBackground(bg(GREEN,12));LinearLayout header=horizontal();TextView title=bold(SHOP,smallScreen()?19:22,Color.WHITE);title.setGravity(Gravity.CENTER);title.setMaxLines(2);title.setPadding(dp(4),dp(4),dp(4),dp(4));header.addView(title,new LinearLayout.LayoutParams(0,-2,1));TextView menu=bold("⋮",30,Color.WHITE);menu.setGravity(Gravity.CENTER);menu.setContentDescription("মেনু");header.addView(menu,new LinearLayout.LayoutParams(dp(44),dp(48)));menu.setOnClickListener(v->{PopupMenu popup=new PopupMenu(this,menu);popup.getMenu().add("টালি");popup.setOnMenuItemClickListener(item->{startActivity(new Intent(this,TallyActivity.class));return true;});popup.show();});top.addView(header);LinearLayout nav=horizontal();root.addView(nav);button(nav,"নতুন মেমো",()->{if(saveDraftIfNeeded()){memo=fresh();pristineDraft=true;show();}else toast("আগের মেমো সেভ হয়নি");});button(nav,"পুরোনো মেমো",this::history);
        LinearLayout backupActions=horizontal();root.addView(backupActions);button(backupActions,"মোবাইল ব্যাকআপ",this::chooseBackup);
        LinearLayout restoreActions=horizontal();root.addView(restoreActions);button(restoreActions,"ব্যাকআপ ফিরিয়ে আনুন",this::chooseRestore);
        LinearLayout shop=section();field(shop,"দোকানের ঠিকানা","address",textType,180);field(shop,"দোকানের মোবাইল নং","shopPhone",InputType.TYPE_CLASS_PHONE,30);
        LinearLayout customer=section();field(customer,"বাড়িওয়ালার নাম","customer",textType,120);field(customer,"গ্রাম","village",textType,120);field(customer,"মোবাইল নং","phone",InputType.TYPE_CLASS_PHONE,30);dateField(customer);
        LinearLayout products=section();products.addView(bold("পণ্যের বিবরণ",17,GREEN));rows=vertical();products.addView(rows);renderRows();
         LinearLayout actions=horizontal();root.addView(actions);button(actions,"সেভ করুন",()->toast(save()?"মেমো সেভ হয়েছে":"সেভ হয়নি"));button(actions,"PDF শেয়ার",()->sharePdf());button(actions,"HD PNG শেয়ার",()->export(true));loading=false;root.requestFocus();}
    android.graphics.drawable.GradientDrawable cellBackground(int fill){
        android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();
        d.setColor(fill);d.setCornerRadius(0);d.setStroke(dp(1),0xff9aafa8);return d;
    }
    FrameLayout tableCell(View child,int width,int fill,int minHeight){
        FrameLayout box=new FrameLayout(this);
        box.setBackground(cellBackground(fill));
        box.setMinimumHeight(dp(minHeight));
        box.setLayoutParams(new LinearLayout.LayoutParams(dp(width),-2));
        box.setPadding(dp(5),dp(3),dp(5),dp(3));
        if(child instanceof TextView){
            TextView t=(TextView)child;t.setGravity(Gravity.CENTER);t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        }
        box.addView(child,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER));
        return box;
    }
    EditText productEdit(String value,String hint,int type,int max,Change change){
        EditText e=edit(value,hint,type,max,change);
        e.setBackgroundColor(Color.TRANSPARENT);
        e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.TRANSPARENT));
        e.setGravity(Gravity.CENTER);
        e.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        e.setTextSize(smallScreen()?12:14);e.setMinHeight(dp(46));
        if((type&InputType.TYPE_TEXT_FLAG_MULTI_LINE)!=0){
            e.setSingleLine(false);e.setHorizontallyScrolling(false);
            e.setMaxLines(5);
        }else e.setSingleLine(true);
        return e;
    }
    TextView pageSpinnerText(String value,boolean dropdown,int position){
        TextView t=label(value,smallScreen()?14:15,TEAL);
        t.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
        t.setPadding(dp(14),dp(8),dp(14),dp(8));
        t.setMinHeight(dp(48));
        if(dropdown)t.setBackgroundColor(position%2==0?Color.WHITE:0xffeaf4f1);
        return t;
    }
    String pageName(int page){return page==0?"CPVC-UPVC":(page==1?"Pvc-cpvc-upvc":(page==2?"pvc-cpvc-upvc":(page==3?"upvc":(page==4?"প্লাম্বিং হিসাব":(page==5?"ইলেকট্রিক মাল":(page==6?"ইলেকট্রিক মাল-২":(page==7?"ইলেকট্রিক মাল-৩":"পৃষ্ঠা "+bn(String.valueOf(page+1)))))))));}
    ArrayList<String> pageNames(int pages){
        ArrayList<String> names=new ArrayList<>();
        for(int p=0;p<pages;p++)names.add(pageName(p));
        return names;
    }
    void addPageSelector(int pages){
        rows.addView(label("পৃষ্ঠা নির্বাচন করুন",13,TEAL));
        ArrayList<String> pageNames=pageNames(pages);
        Spinner selector=new Spinner(this,Spinner.MODE_DIALOG);
        selector.setPrompt("পৃষ্ঠা নির্বাচন করুন");
        ArrayAdapter<String> adapter=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,pageNames){
            @Override public View getView(int position,View convertView,android.view.ViewGroup parent){
                return pageSpinnerText(getItem(position),false,position);
            }
            @Override public View getDropDownView(int position,View convertView,android.view.ViewGroup parent){
                TextView t=pageSpinnerText(getItem(position),true,position);
                t.setTextColor(position==currentPage?TEAL:INK);
                return t;
            }
        };
        selector.setAdapter(adapter);
        selector.setSelection(currentPage,false);
        selector.setPopupBackgroundDrawable(bg(Color.WHITE,8));
        selector.setBackgroundColor(Color.TRANSPARENT);
        selector.setPadding(dp(12),dp(2),dp(42),dp(2));
        FrameLayout dropdownBox=new FrameLayout(this);
        dropdownBox.setBackground(bg(0xffe5eef0,8));
        dropdownBox.addView(selector,new FrameLayout.LayoutParams(-1,dp(50)));
        TextView arrow=bold("▼",12,TEAL);
        arrow.setGravity(Gravity.CENTER);
        arrow.setClickable(false);arrow.setFocusable(false);
        FrameLayout.LayoutParams arrowParams=new FrameLayout.LayoutParams(dp(42),-1,Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        dropdownBox.addView(arrow,arrowParams);
        LinearLayout.LayoutParams boxParams=new LinearLayout.LayoutParams(-1,dp(50));
        boxParams.setMargins(dp(2),dp(5),dp(2),dp(5));
        rows.addView(dropdownBox,boxParams);
        selector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            @Override public void onItemSelected(AdapterView<?> parent,View view,int position,long id){
                if(position!=currentPage){
                    currentPage=position;put(memo,"page",position);
                    if(!save())toast("পৃষ্ঠা পরিবর্তনের তথ্য সেভ হয়নি");
                    renderRows();
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent){}
        });
        String hintText=currentPage==0?"CPVC-UPVC পাতায় ঠিক ২২টি পণ্য • অতিরিক্ত ঘর নেই":(currentPage==1?"Pvc-cpvc-upvc পাতায় ঠিক ২৬টি পণ্য • শুধু পরিমাণ লিখুন":(currentPage==2?"pvc-cpvc-upvc পাতায় ঠিক ৩৭টি পণ্য • শুধু পরিমাণ লিখুন":(currentPage==3?"upvc পাতায় ঠিক ৩০টি পণ্য • শুধু পরিমাণ লিখুন":(currentPage==4?"প্লাম্বিং হিসাব পাতায় ঠিক ৩০টি পণ্য • শুধু পরিমাণ লিখুন":(currentPage==5?"ইলেকট্রিক মাল পাতায় ঠিক ৩৮টি পণ্য • শুধু পরিমাণ লিখুন":(currentPage==6?"ইলেকট্রিক মাল-২ পাতায় ঠিক ২২টি পণ্য • শুধু পরিমাণ লিখুন":"ইলেকট্রিক মাল-৩ পাতায় ঠিক ৪৬টি পণ্য • শুধু পরিমাণ লিখুন"))))));
        TextView pageHint=label(hintText,11,0xff667873);
        pageHint.setGravity(Gravity.END);
        rows.addView(pageHint);
    }
    void renderRows(){
        rows.removeAllViews();firstEmptyDescription=null;
        int pages=pageCount();currentPage=Math.max(0,Math.min(currentPage,pages-1));
        addPageSelector(pages);
        boolean fixedPage=true;
        int tableWidth=availableTableWidthDp();
        int serialWidth=Math.max(32,Math.round(tableWidth*0.11f));
        int quantityWidth=Math.max(72,Math.round(tableWidth*0.23f));
        int descriptionWidth=tableWidth-serialWidth-quantityWidth;
        if(descriptionWidth<92){descriptionWidth=92;tableWidth=serialWidth+quantityWidth+descriptionWidth;}
        int headerHeight=smallScreen()?50:58,rowHeight=smallScreen()?52:54;
        int headerText=smallScreen()?12:13;
        LinearLayout table=vertical();
        LinearLayout header=horizontal();
        header.addView(tableCell(bold("নং",headerText,Color.WHITE),serialWidth,GREEN,headerHeight));
        header.addView(tableCell(bold("পণ্যের বিবরণ",headerText,Color.WHITE),descriptionWidth,GREEN,headerHeight));
        header.addView(tableCell(bold("পরিমাণ",headerText,Color.WHITE),quantityWidth,GREEN,headerHeight));
        if(!fixedPage)header.addView(tableCell(bold("মুছুন",12,Color.WHITE),58,GREEN,58));
        table.addView(header);
        int start=pageStart(currentPage),end=pageEnd(currentPage);
        for(int i=start;i<end;i++){
            final int index=i;JSONObject found=items().optJSONObject(i);
            if(found==null){found=item();replaceItem(i,found);}
            final JSONObject o=found;
            int fill=(i-start)%2==0?Color.WHITE:0xffeaf4f1;
            LinearLayout row=horizontal();
            row.addView(tableCell(bold(bn(String.valueOf(i-start+1)),smallScreen()?13:14,INK),serialWidth,fill,rowHeight));
            if(fixedPage){
                TextView description=label(o.optString("description"),smallScreen()?13:14,INK);
                description.setGravity(Gravity.CENTER);
                description.setPadding(dp(4),dp(4),dp(4),dp(4));
                row.addView(tableCell(description,descriptionWidth,fill,rowHeight));
            }else{
                EditText description=productEdit(o.optString("description"),"পণ্যের নাম লিখুন",textType|InputType.TYPE_TEXT_FLAG_MULTI_LINE,240,v->put(o,"description",v));
                if(firstEmptyDescription==null&&o.optString("description").trim().isEmpty()&&o.optString("quantity").trim().isEmpty())firstEmptyDescription=description;
                row.addView(tableCell(description,descriptionWidth,fill,rowHeight));
            }
            row.addView(tableCell(productEdit(o.optString("quantity"),"পরিমাণ",textType,24,v->put(o,"quantity",v)),quantityWidth,fill,rowHeight));
            if(!fixedPage){
                TextView remove=bold("×",23,0xffa13030);remove.setContentDescription("পণ্য সরান");
                FrameLayout deleteCell=tableCell(remove,58,fill,54);
                deleteCell.setOnClickListener(v->new AlertDialog.Builder(this)
                    .setMessage("এই পণ্যের তথ্য মুছবেন?")
                    .setNegativeButton("না",null)
                    .setPositiveButton("হ্যাঁ",(d,w)->{
                        replaceItem(index,item());renderRows();save();
                    }).show());
                row.addView(deleteCell);
            }
            table.addView(row);
        }
        HorizontalScrollView horizontal=new HorizontalScrollView(this);
        horizontal.setFillViewport(true);horizontal.setHorizontalScrollBarEnabled(true);horizontal.setScrollbarFadingEnabled(false);
        horizontal.setSmoothScrollingEnabled(true);horizontal.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        horizontal.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        horizontal.addView(table,new HorizontalScrollView.LayoutParams(-2,-2));
        rows.addView(horizontal,new LinearLayout.LayoutParams(-1,-2));
        if(fixedPage){
             String noteText=currentPage==0?"CPVC-UPVC পাতায় ঠিক ২২টি পণ্য; কোনো অতিরিক্ত ঘর নেই":(currentPage==1?"Pvc-cpvc-upvc পাতায় ঠিক ২৬টি পণ্য — শুধু পরিমাণ লিখুন":(currentPage==2?"pvc-cpvc-upvc পাতায় ঠিক ৩৭টি পণ্য — শুধু পরিমাণ লিখুন":(currentPage==3?"upvc পাতায় ঠিক ৩০টি পণ্য নির্ধারিত — শুধু পরিমাণ লিখুন":(currentPage==4?"প্লাম্বিং হিসাব পাতায় ঠিক ৩০টি পণ্য নির্ধারিত — শুধু পরিমাণ লিখুন":(currentPage==5?"ইলেকট্রিক মাল পাতায় ঠিক ৩৮টি পণ্য নির্ধারিত — শুধু পরিমাণ লিখুন":(currentPage==6?"ইলেকট্রিক মাল-২ পাতায় ঠিক ২২টি পণ্য নির্ধারিত — শুধু পরিমাণ লিখুন":"ইলেকট্রিক মাল-৩ পাতায় ঠিক ৪৬টি পণ্য নির্ধারিত — শুধু পরিমাণ লিখুন"))))));
            TextView note=label(noteText,12,TEAL);
            note.setGravity(Gravity.CENTER);note.setPadding(0,dp(8),0,dp(2));rows.addView(note);
        }else{
            LinearLayout add=horizontal();rows.addView(add);
            button(add,"+ পণ্য যুক্ত করুন",()->{
                if(firstEmptyDescription!=null){
                    firstEmptyDescription.requestFocus();
                    ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(firstEmptyDescription,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
                }else toast("তৃতীয় পাতার ১০টি ঘর পূরণ হয়েছে");
            });
        }
    }    BigDecimal sum(){BigDecimal s=BigDecimal.ZERO;for(int i=0;i<items().length();i++){JSONObject row=items().optJSONObject(i);if(isSelectedProduct(row))s=s.add(amount(row.optString("amount")));}return s;}
    BigDecimal paid(){return amount(memo.optString("paid"));}
    boolean hasPaidAmount(){return !memo.optString("paid","").trim().isEmpty();}
    String summaryLabel(){
        if(!hasPaidAmount())return "মোট টাকার পরিমাণ";
        int comparison=sum().compareTo(paid());
        if(comparison>0)return "মোট বাকি টাকার পরিমাণ";
        if(comparison<0)return "মোট টাকা (ফেরত)";
        return "মোট বাকি টাকার পরিমাণ";
    }
    BigDecimal summaryValue(){
        if(!hasPaidAmount())return sum();
        return sum().subtract(paid()).abs();
    }
    String paidDisplay(){return hasPaidAmount()?bn(num(paid())):"";}
    String balance(){return summaryLabel()+": ৳ "+bn(num(summaryValue()));}
    boolean validTotals(){return true;}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    boolean saveDraftIfNeeded(){return pristineDraft||save();}
    void chooseBackup(){
        if(!saveDraftIfNeeded()){toast("মেমো সেভ হয়নি");return;}
        Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE,"Electric-Hisab-Mobile-Backup-"+new SimpleDateFormat("yyyyMMdd-HHmmss",Locale.US).format(new Date())+".json");
        try{startActivityForResult(intent,BACKUP_CREATE);}
        catch(ActivityNotFoundException e){toast("ফাইল সেভ করার অ্যাপ পাওয়া যায়নি");}
    }
    void chooseRestore(){
        if(!saveDraftIfNeeded()){toast("মেমো সেভ হয়নি");return;}
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/json","application/octet-stream","text/plain"});
        try{startActivityForResult(intent,BACKUP_OPEN);}
        catch(ActivityNotFoundException e){toast("ফাইল খোলার অ্যাপ পাওয়া যায়নি");}
    }
    static boolean backupIdValid(String value){
        try{return UUID.fromString(value).toString().equals(value);}
        catch(Exception e){return false;}
    }
    JSONObject backupSnapshot()throws Exception{
        File[] files=dir().listFiles((d,n)->n.matches("[a-f0-9-]{36}\\.json"));
        if(files==null)throw new IOException("Cannot list saved memos");
        if(files.length>BACKUP_MAX_MEMOS)throw new IOException("Too many memos");
        Arrays.sort(files,(a,b)->a.getName().compareTo(b.getName()));
        JSONArray records=new JSONArray();
        for(File file:files){
            JSONObject record=read(file);
            String key=record.optString("id");
            if(!backupIdValid(key)||!file.getName().equals(key+".json")||record.optJSONArray("items")==null)
                throw new IOException("Invalid saved memo");
            records.put(record);
        }
        JSONObject snapshot=new JSONObject();
        snapshot.put("format",BACKUP_FORMAT);
        snapshot.put("version",1);
        snapshot.put("created",System.currentTimeMillis());
        snapshot.put("memos",records);
        return snapshot;
    }
    static ArrayList<JSONObject> validateBackup(JSONObject backup)throws Exception{
        if(!BACKUP_FORMAT.equals(backup.optString("format"))||backup.optInt("version",-1)!=1)
            throw new IOException("Unsupported backup");
        JSONArray records=backup.optJSONArray("memos");
        if(records==null||records.length()>BACKUP_MAX_MEMOS)throw new IOException("Invalid backup records");
        ArrayList<JSONObject> valid=new ArrayList<>();
        HashSet<String> ids=new HashSet<>();
        for(int i=0;i<records.length();i++){
            JSONObject record=records.getJSONObject(i);
            String key=record.optString("id");
            JSONArray products=record.optJSONArray("items");
            if(!backupIdValid(key)||!ids.add(key)||products==null||products.length()>500)
                throw new IOException("Invalid memo in backup");
            for(int j=0;j<products.length();j++)if(products.optJSONObject(j)==null)
                throw new IOException("Invalid product row");
            valid.add(record);
        }
        return valid;
    }
    JSONObject readBackup(Uri uri)throws Exception{
        try(InputStream in=getContentResolver().openInputStream(uri);
            ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
            if(in==null)throw new IOException("Cannot open backup");
            byte[] buf=new byte[8192];int n;
            while((n=in.read(buf))!=-1){
                if(n>BACKUP_MAX_BYTES-bytes.size())throw new IOException("Backup too large");
                bytes.write(buf,0,n);
            }
            return new JSONObject(new String(bytes.toByteArray(),java.nio.charset.StandardCharsets.UTF_8));
        }
    }
    int[] mergeBackup(ArrayList<JSONObject> records)throws Exception{
        int added=0,skipped=0,failed=0;
        for(JSONObject record:records){
            File target=memoFile(record.getString("id"));
            if(target.exists()||new File(target.getPath()+".bak").exists()){
                skipped++;continue;
            }
            AtomicFile atomic=new AtomicFile(target);
            FileOutputStream out=null;
            try{
                out=atomic.startWrite();
                out.write(record.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                atomic.finishWrite(out);
                added++;
            }catch(Exception e){
                if(out!=null)atomic.failWrite(out);
                failed++;
            }
        }
        return new int[]{added,skipped,failed};
    }
    void performBackup(Uri uri,boolean restore){
        if(!saveDraftIfNeeded()){toast("মেমো সেভ হয়নি");return;}
        final ProgressDialog progress=new ProgressDialog(this);
        progress.setMessage(restore?"ব্যাকআপ পড়া হচ্ছে…":"ব্যাকআপ সেভ হচ্ছে…");
        progress.setCancelable(false);
        progress.show();
        new Thread(()->{
            String message;
            try{
                if(restore){
                    ArrayList<JSONObject> records=validateBackup(readBackup(uri));
                    int[] counts=mergeBackup(records);
                    message="নতুন মেমো: "+bn(""+counts[0])+"\nআগে থেকে থাকা মেমো (অপরিবর্তিত): "+bn(""+counts[1])+
                        "\nসেভ ব্যর্থ: "+bn(""+counts[2])+"\nপুরোনো মেমো অপশন থেকে দেখুন।";
                }else{
                    JSONObject snapshot=backupSnapshot();
                    byte[] data=snapshot.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
                    if(data.length>BACKUP_MAX_BYTES)throw new IOException("Backup too large");
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        if(out==null)throw new IOException("Cannot write backup");
                        out.write(data);
                        out.flush();
                    }
                    message="মোবাইল ব্যাকআপ ফাইলে "+bn(""+snapshot.getJSONArray("memos").length())+"টি মেমো লেখা হয়েছে। ফোনের Download বা পছন্দের স্থানীয় ফোল্ডারে ফাইলটি সংরক্ষণ করুন।";
                }
            }catch(Exception e){
                Log.e("AliMiaCashMemo","Backup operation failed",e);
                message=restore?"ব্যাকআপ পড়া যায়নি। সঠিক ফাইল নির্বাচন করুন।":"মোবাইল ব্যাকআপ সেভ হয়নি। ফোনের স্টোরেজ পরীক্ষা করে আবার চেষ্টা করুন।";
            }
            final String result=message;
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed())return;
                progress.dismiss();
                new AlertDialog.Builder(this).setTitle(restore?"ব্যাকআপ ফিরিয়ে আনা":"মোবাইল ব্যাকআপ").setMessage(result).setPositiveButton("ঠিক আছে",null).show();
            });
        }).start();
    }
    void history(){
        if(!saveDraftIfNeeded()){toast("আগের মেমো সেভ হয়নি");return;}
        File[] fs=dir().listFiles((d,n)->n.matches("[a-f0-9-]{36}\\.json"));
        if(fs==null){toast("মেমোর তালিকা পড়া যায়নি");return;}
        final ArrayList<JSONObject> list=new ArrayList<>();
        for(File f:fs)try{
            JSONObject m=read(f);
            if(m.optJSONArray("items")!=null&&f.getName().equals(m.optString("id")+".json"))list.add(m);
        }catch(Exception e){toast("একটি মেমো পড়া যায়নি; ফাইল রাখা হয়েছে");}
        Collections.sort(list,(x,y)->Long.compare(y.optLong("updated"),x.optLong("updated")));
        if(list.isEmpty()){toast("কোনো সংরক্ষিত মেমো নেই");return;}
        final AlertDialog[] dialogRef=new AlertDialog[1];
        ListView view=new ListView(this);
        view.setDividerHeight(dp(1));
        BaseAdapter adapter=new BaseAdapter(){
            @Override public int getCount(){return list.size();}
            @Override public Object getItem(int position){return list.get(position);}
            @Override public long getItemId(int position){return position;}
            @Override public View getView(int position,View recycled,ViewGroup parent){
                final JSONObject item=list.get(position);
                LinearLayout row=horizontal();
                row.setPadding(dp(12),dp(6),dp(8),dp(6));
                TextView title=bold(bn(item.optString("date"))+" • "+(item.optString("customer").trim().isEmpty()?"নাম নেই":item.optString("customer")),16,INK);
                title.setPadding(dp(4),dp(10),dp(8),dp(10));
                row.addView(title,new LinearLayout.LayoutParams(0,-2,1));
                View.OnClickListener open=v->{
                    if(!saveDraftIfNeeded()){toast("বর্তমান মেমো সেভ হয়নি");return;}
                    try{JSONObject next=read(memoFile(item.optString("id")));
                        if(next.optJSONArray("items")==null)throw new IOException();
                        memo=next;pristineDraft=false;show();save();dialogRef[0].dismiss();
                    }catch(Exception e){toast("মেমো খোলা যায়নি");}
                };
                title.setOnClickListener(open);row.setOnClickListener(open);
                Button remove=new Button(MainActivity.this);remove.setTypeface(kalpurush);
                remove.setText("ডিলেট");remove.setTextSize(12);remove.setAllCaps(false);remove.setTextColor(Color.WHITE);
                remove.setContentDescription("মেমো ডিলেট: "+item.optString("customer"));
                remove.setBackground(bg(0xffb32626,8));remove.setPadding(dp(5),0,dp(5),0);
                row.addView(remove,new LinearLayout.LayoutParams(dp(76),dp(48)));
                remove.setOnClickListener(v->confirmDeleteMemo(item,list,this,dialogRef[0]));
                return row;
            }
        };
        view.setAdapter(adapter);
        dialogRef[0]=new AlertDialog.Builder(this).setTitle("সংরক্ষিত মেমো").setView(view).setNegativeButton("বন্ধ",null).create();
        dialogRef[0].show();applyFont(dialogRef[0].getWindow().getDecorView());
    }
    void confirmDeleteMemo(JSONObject target,ArrayList<JSONObject> list,BaseAdapter adapter,AlertDialog historyDialog){
        String customer=target.optString("customer").trim();
        if(customer.isEmpty())customer="নাম নেই";
        new AlertDialog.Builder(this).setTitle("মেমো ডিলেট করবেন?")
            .setMessage(bn(target.optString("date"))+" • "+customer+"\n\nএই মেমো স্থায়ীভাবে মুছে যাবে। অন্য মেমো মুছবে না।")
            .setNegativeButton("বাতিল",null)
            .setPositiveButton("ডিলেট",(dialog,which)->{
                String targetId=target.optString("id");
                if(!targetId.matches("[a-f0-9-]{36}")){toast("মেমোর আইডি সঠিক নয়");return;}
                boolean active=targetId.equals(id());
                File file=memoFile(targetId);
                // Clear the active pointer before deleting its file; a crash cannot reopen a deleted memo.
                if(active&&!getPreferences(MODE_PRIVATE).edit().remove("active").putString("draftAddress",memo.optString("address")).putString("draftShopPhone",memo.optString("shopPhone")).commit()){
                    toast("মেমো ডিলেট হয়নি");return;
                }
                new AtomicFile(file).delete();
                if(file.exists()||new File(file.getPath()+".bak").exists()||new File(file.getPath()+".new").exists()){
                    if(active)getPreferences(MODE_PRIVATE).edit().putString("active",targetId).commit();
                    toast("মেমো ডিলেট হয়নি");return;
                }
                list.remove(target);
                if(active){memo=fresh();pristineDraft=true;show();}
                adapter.notifyDataSetChanged();
                toast("মেমো ডিলেট হয়েছে");
                if(list.isEmpty())historyDialog.dismiss();
            }).show();
    }
    StaticLayout layout(String s,float size,int color,int width,boolean bold){TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG);p.setTextSize(size);p.setColor(color);p.setTypeface(bold?kalpurushBold:kalpurush);return StaticLayout.Builder.obtain(s,0,s.length(),p,width).setIncludePad(true).build();}
    void draw(Canvas c,StaticLayout l,float x,float y){c.save();c.translate(x,y);l.draw(c);c.restore();}
    int line(Canvas c,String s,float size,int color,int x,int y,int w,boolean bold){StaticLayout l=layout(s,size,color,w,bold);draw(c,l,x,y);return y+l.getHeight()+5;}
    StaticLayout aligned(String value,float size,int width,Layout.Alignment align){
        TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG);p.setTextSize(size);p.setColor(0xff252525);
        p.setTypeface(kalpurush);
        return StaticLayout.Builder.obtain(value,0,value.length(),p,width).setAlignment(align).setIncludePad(true).build();
    }
    String dotted(String label,String value){return label+(value.trim().isEmpty()?"...............":": "+value);}
    void rect(Canvas c,float x,float y,float w,float h,int color){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);c.drawRect(x,y,x+w,y+h,p);}
    void round(Canvas c,float x,float y,float w,float h,float r,int color){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);c.drawRoundRect(x,y,x+w,y+h,r,r,p);}
    void border(Canvas c,float x,float y,float w,float h,float radius,int color){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.4f);c.drawRoundRect(x,y,x+w,y+h,radius,radius,p);}
    void gradient(Canvas c,float x,float y,float w,float h,int a,int b){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setShader(new LinearGradient(x,y,x+w,y+h,a,b,Shader.TileMode.CLAMP));c.drawRect(x,y,x+w,y+h,p);}
    Paint paint(int color){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);return p;}
    void oval(Canvas c,float x,float y,float w,float h,int color){c.drawOval(x,y,x+w,y+h,paint(color));}
    void shadeOval(Canvas c,float x,float y,float w,float h,int a,int b){Paint p=paint(a);p.setShader(new LinearGradient(x,y,x+w,y+h,a,b,Shader.TileMode.CLAMP));c.drawOval(x,y,x+w,y+h,p);}
    void stroke(Canvas c,float x,float y,float x2,float y2,float width,int color){Paint p=paint(color);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,x2,y2,p);}
    void fillPath(Canvas c,Path path,int color){c.drawPath(path,paint(color));}
    void bolt(Canvas c,float x,float y,float scale,int color){c.save();c.translate(x,y);c.scale(scale,scale);Path p=new Path();p.moveTo(28,0);p.lineTo(0,40);p.lineTo(21,40);p.lineTo(10,75);p.lineTo(48,26);p.lineTo(25,26);p.close();fillPath(c,p,color);c.restore();}
    void bulb(Canvas c,float x,float y,float scale){c.save();c.translate(x,y);c.scale(scale,scale);
        Paint glow=paint(0xffffc72a);glow.setShader(new RadialGradient(48,48,68,new int[]{0xffffee9a,0x00ffcf31},null,Shader.TileMode.CLAMP));c.drawCircle(48,48,68,glow);
        shadeOval(c,7,0,83,88,Color.WHITE,0xffb7c4d2);round(c,25,60,48,43,13,0xffe4e9ee);round(c,30,96,38,33,5,0xff8094a6);
        for(int j=0;j<5;j++)stroke(c,31,100+j*5,67,100+j*5,2.4f,0xffe9eef3);oval(c,38,126,22,7,0xff333f4b);c.restore();}
    void coil(Canvas c,float x,float y,float scale,int base){c.save();c.translate(x,y);c.scale(scale,scale);
        oval(c,1,67,126,23,0x30000000);for(int i=0;i<11;i++){oval(c,0,52-i*4,126,36,base);Paint ring=paint(0x70ffffff);ring.setStyle(Paint.Style.STROKE);ring.setStrokeWidth(1.7f);c.drawOval(2,52-i*4,124,88-i*4,ring);}
        oval(c,24,15,78,20,0xff212b35);oval(c,30,18,67,12,base);oval(c,43,20,41,8,0xff263340);c.restore();}
    void socket(Canvas c,float x,float y,float scale){c.save();c.translate(x,y);c.scale(scale,scale);round(c,3,5,91,126,7,0x50000000);round(c,0,0,91,126,7,0xffe8eef3);border(c,0,0,91,126,7,0xffa5b3c0);round(c,7,7,77,112,5,Color.WHITE);
        for(int i=0;i<3;i++){round(c,12+i*23,13,19,41,3,0xffaebdcc);round(c,13+i*23,14,17,35,3,0xfffafcff);}
        for(int i=0;i<2;i++){oval(c,25+i*29,70,9,14,0xff142332);oval(c,37,96,15,9,0xff142332);}c.restore();}
    void flood(Canvas c,float x,float y,float scale){c.save();c.translate(x,y);c.scale(scale,scale);round(c,0,0,114,82,8,0xff202a36);round(c,7,7,100,68,4,0xff9daebc);round(c,14,14,86,54,2,0xfff4f9fc);
        for(int i=0;i<7;i++)for(int j=0;j<4;j++)rect(c,24+i*9,22+j*10,5,5,0xffffd44e);stroke(c,18,86,9,103,6,0xff263543);stroke(c,94,86,103,103,6,0xff263543);stroke(c,9,103,103,103,5,0xff263543);c.restore();}
    void breaker(Canvas c,float x,float y,float scale){c.save();c.translate(x,y);c.scale(scale,scale);round(c,2,5,84,112,5,0x30000000);round(c,0,0,84,112,5,0xfff4f7fa);
        for(int i=0;i<2;i++){int bx=i*42;round(c,bx+4,9,35,25,4,0xffa6b5c1);oval(c,bx+15,13,14,14,0xff344250);round(c,bx+8,38,27,38,4,0xff1557ba);round(c,bx+9,40,25,15,3,0xff73b8ff);oval(c,bx+15,89,14,14,0xff344250);}stroke(c,42,2,42,110,2,0xffc3ccd4);c.restore();}
    void panelLight(Canvas c,float x,float y,float scale){c.save();c.translate(x,y);c.scale(scale,scale);shadeOval(c,0,0,102,102,0xffb0c0cf,0xfff8fcff);oval(c,7,7,88,88,Color.WHITE);shadeOval(c,12,12,78,78,0xffe9f1f8,0xffc4d1dc);c.restore();}
    void fan(Canvas c,float x,float y,float scale){c.save();c.translate(x,y);c.scale(scale,scale);stroke(c,0,-46,0,-13,8,0xffe9e9e7);oval(c,-18,-56,36,15,0xffeee8d6);
        for(int a=0;a<3;a++){c.save();c.rotate(a*120-34);Path p=new Path();p.moveTo(10,-5);p.cubicTo(52,-13,94,-22,132,-18);p.quadTo(151,-9,131,4);p.lineTo(15,11);p.close();Paint bp=paint(Color.WHITE);bp.setShader(new LinearGradient(0,-18,0,12,0xffe0e9f2,Color.WHITE,Shader.TileMode.CLAMP));c.drawPath(p,bp);c.restore();}
        shadeOval(c,-28,-18,56,36,0xffffe9ad,0xffb58b38);shadeOval(c,-20,-12,40,25,Color.WHITE,0xffcfd7dd);c.restore();}
    void headerArtwork(Canvas c){
        gradient(c,0,0,1056,425,0xff052455,0xff075db9);
        Path wave=new Path();wave.moveTo(0,0);wave.lineTo(295,0);wave.cubicTo(150,18,42,92,0,160);wave.close();fillPath(c,wave,0xff1787e9);
        Path w2=new Path();w2.moveTo(0,0);w2.lineTo(143,0);w2.cubicTo(70,18,25,57,0,78);w2.close();fillPath(c,w2,0xffffd322);
        Path roof=new Path();roof.moveTo(411,65);roof.lineTo(499,13);roof.lineTo(574,63);roof.lineTo(560,74);roof.lineTo(499,33);roof.lineTo(423,78);roof.close();fillPath(c,roof,Color.WHITE);
        rect(c,447,58,9,25,Color.WHITE);for(int i=0;i<2;i++)for(int j=0;j<2;j++)rect(c,483+i*14,46+j*14,11,11,0xffffd522);bolt(c,540,11,0.97f,0xffffd322);
        bulb(c,40,30,0.85f);coil(c,0,236,0.9f,0xff086ac9);coil(c,0,200,0.9f,0xfff0bb13);coil(c,0,164,0.9f,0xffd91e32);socket(c,110,174,0.9f);
        fan(c,905,73,0.95f);flood(c,925,111,1f);panelLight(c,850,192,0.87f);coil(c,893,258,0.66f,0xffc8d4df);breaker(c,981,199,0.8f);
        // Continuous blue-to-paper transition with a single unbroken gold ribbon.
        Path lower=new Path();lower.moveTo(0,342);
        lower.cubicTo(185,270,295,401,495,345);
        lower.cubicTo(695,289,880,403,1056,306);
        lower.lineTo(1056,425);lower.lineTo(0,425);lower.close();
        fillPath(c,lower,0xffffd122);
        Path white=new Path();white.moveTo(0,365);
        white.cubicTo(185,293,295,424,495,368);
        white.cubicTo(695,312,880,426,1056,329);
        white.lineTo(1056,425);white.lineTo(0,425);white.close();
        fillPath(c,white,0xfff8fcff);
    }
    Bitmap loadArtwork(String assetName){
        try(InputStream in=getAssets().open(assetName)){
            Bitmap bitmap=BitmapFactory.decodeStream(in);
            if(bitmap==null)throw new IllegalStateException("Could not decode artwork: "+assetName);
            return bitmap;
        }catch(IOException e){throw new IllegalStateException("Missing artwork asset: "+assetName,e);}
    }
    Bitmap loadArtworkSafely(String assetName){
        try{
            return loadArtwork(assetName);
        }catch(RuntimeException e){
            Log.e("AliMiaCashMemo","Artwork could not be loaded: "+assetName,e);
            return null;
        }
    }
    Bitmap loadArtworkBase64(String... assetNames){
        try{
            ByteArrayOutputStream encoded=new ByteArrayOutputStream();
            byte[] buffer=new byte[8192];
            for(String assetName:assetNames){
                try(InputStream in=getAssets().open(assetName)){
                    int n;
                    while((n=in.read(buffer))!=-1)encoded.write(buffer,0,n);
                }
            }
            byte[] bytes=android.util.Base64.decode(encoded.toByteArray(),android.util.Base64.DEFAULT);
            Bitmap bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
            if(bitmap!=null)return bitmap;
            Log.e("AliMiaCashMemo","New motor image could not be decoded; using bundled legacy motor image");
        }catch(Exception e){
            Log.e("AliMiaCashMemo","New motor image could not be loaded; using bundled legacy motor image",e);
        }
        // Keep startup working if any split image asset is missing or damaged.
        // This older WebP asset was already bundled in previous working builds.
        return loadArtworkSafely("images/water-pump.webp");
    }
    Bitmap loadArtworkBase64Safely(String... assetNames){
        try{
            ByteArrayOutputStream encoded=new ByteArrayOutputStream();
            byte[] buffer=new byte[8192];
            for(String assetName:assetNames){
                try(InputStream in=getAssets().open(assetName)){
                    int n;
                    while((n=in.read(buffer))!=-1)encoded.write(buffer,0,n);
                }
            }
            byte[] bytes=android.util.Base64.decode(encoded.toByteArray(),android.util.Base64.DEFAULT);
            Bitmap bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
            if(bitmap!=null)return bitmap;
            Log.e("AliMiaCashMemo","Transparent circuit breaker image could not be decoded");
        }catch(Exception e){
            Log.e("AliMiaCashMemo","Transparent circuit breaker image could not be loaded",e);
        }
        return null;
    }
    void drawContain(Canvas c,Bitmap bitmap,float x,float y,float width,float height){
        if(bitmap==null)return;
        float scale=Math.min(width/bitmap.getWidth(),height/bitmap.getHeight());
        float drawWidth=bitmap.getWidth()*scale,drawHeight=bitmap.getHeight()*scale;
        Rect source=new Rect(0,0,bitmap.getWidth(),bitmap.getHeight());
        RectF target=new RectF(x+(width-drawWidth)/2f,y+(height-drawHeight)/2f,
            x+(width+drawWidth)/2f,y+(height+drawHeight)/2f);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG|Paint.DITHER_FLAG);
        c.drawBitmap(bitmap,source,target,p);
    }
    void productArtwork(Canvas c,int y){
        c.save();c.translate(0,y);
        // Transparent product cutouts are drawn directly on the memo canvas.
        // No image panels, borders, background fills, or ground/drop shadows.
        drawContain(c,toiletArtwork,14,8,205,207);
        drawContain(c,waterPumpArtwork,224,8,205,207);
        // The customer's real transparent circuit-breaker photo sits slightly lower in the reserved lower-right PNG area.
        // Keep its bottom clear of the decorative footer wave.
        drawContain(c,breakerArtwork,610,8,420,255);
        Path ribbon=new Path();ribbon.moveTo(460,151);ribbon.lineTo(447,220);ribbon.lineTo(478,207);ribbon.lineTo(490,238);ribbon.lineTo(509,173);ribbon.lineTo(528,237);ribbon.lineTo(542,209);ribbon.lineTo(568,219);ribbon.lineTo(546,151);ribbon.close();fillPath(c,ribbon,0xffc31928);
        Path seal=new Path();for(int i=0;i<40;i++){double a=-Math.PI/2+i*Math.PI/20;float rr=i%2==0?78:68;float x=505+(float)Math.cos(a)*rr, yy=101+(float)Math.sin(a)*rr;if(i==0)seal.moveTo(x,yy);else seal.lineTo(x,yy);}seal.close();fillPath(c,seal,0xffffca20);oval(c,441,37,128,128,0xff062c69);bolt(c,480,62,1.15f,0xffffd832);c.restore();
    }
    void footerArtwork(Canvas c,int y){
        c.save();c.translate(0,y);
        Path blue=new Path();blue.moveTo(0,0);blue.cubicTo(110,125,363,59,525,88);blue.cubicTo(730,44,933,95,1056,0);blue.lineTo(1056,88);blue.lineTo(0,88);blue.close();fillPath(c,blue,0xff093e89);
        Path gold=new Path();gold.moveTo(0,0);gold.cubicTo(130,100,363,38,525,83);gold.cubicTo(740,25,920,90,1056,0);gold.lineTo(1056,18);gold.cubicTo(920,108,732,50,525,88);gold.cubicTo(342,55,140,122,0,19);gold.close();fillPath(c,gold,0xffffce17);
        Path light=new Path();light.moveTo(0,26);light.cubicTo(133,113,330,60,470,88);light.lineTo(390,88);light.cubicTo(250,77,107,110,0,45);light.close();fillPath(c,light,0xff1190e9);
        c.restore();
    }
    StaticLayout colored(String str,float size,int color,int width,boolean bold,Layout.Alignment align){
        TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG);p.setTextSize(size);p.setColor(color);p.setTypeface(bold?kalpurushBold:kalpurush);
        return StaticLayout.Builder.obtain(str,0,str.length(),p,Math.max(1,width)).setAlignment(align).setIncludePad(true).build();
    }
    void fit(Canvas c,String str,float size,int color,int x,int y,int w,int h,boolean bold,Layout.Alignment align){
        StaticLayout l=colored(str,size,color,w,bold,align);
        while(l.getHeight()>h&&size>13){size-=1;l=colored(str,size,color,w,bold,align);}
        c.save();c.clipRect(x,y,x+w,y+h);draw(c,l,x,y+Math.max(0,(h-l.getHeight())/2f));c.restore();
    }

    // Draw one complete line only; shrink to fit instead of wrapping or clipping the shop title/date.
    void fitSingleLine(Canvas c,String str,float size,int color,int x,int y,int w,int h,
                       boolean bold,Layout.Alignment align){
        while(size>=12f){
            StaticLayout layout=colored(str,size,color,w,bold,align);
            if(layout.getLineCount()==1&&layout.getHeight()<=h){
                c.save();
                c.clipRect(x,y,x+w,y+h);
                draw(c,layout,x,y+Math.max(0,(h-layout.getHeight())/2f));
                c.restore();
                return;
            }
            size-=1f;
        }
        throw new IllegalArgumentException("PDF text cannot fit on one line: "+str);
    }

    float pdfMarginPoints(){
        return PDF_MARGIN_MM*72f/25.4f;
    }
    float pdfContentScale(int pageWidth){
        return (pageWidth-2f*pdfMarginPoints())/pageWidth;
    }
    int pdfPageUnits(int pageWidth,int pageHeight,int contentWidth){
        float pointsPerUnit=pageWidth/(float)contentWidth;
        return (int)Math.floor((pageHeight-2f*pdfMarginPoints())/
            (pointsPerUnit*pdfContentScale(pageWidth)));
    }
    // The exported shop title is intentionally larger and slightly heavier than other text.
    void drawShopTitle(Canvas c,int color){
        final int x=185,y=85,w=686,h=91;
        TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setTypeface(kalpurush);
        p.setFakeBoldText(true);
        float size=64f;
        StaticLayout title;
        do{
            p.setTextSize(size);
            title=StaticLayout.Builder.obtain(SHOP,0,SHOP.length(),p,w)
                .setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(true).build();
            if(title.getLineCount()==1&&title.getHeight()<=h)break;
            size-=1f;
        }while(size>=30f);
        draw(c,title,x,y+(h-title.getHeight())/2f);
    }
    final class MemoRender {
        final int width=1056, tableY=552;
        final int[] xs={21,121,821,1036};
        final int padX=12,padY=9;
        final StaticLayout[] headerCells=new StaticLayout[3];
        final StaticLayout[] pdfHeaderCells=new StaticLayout[3];
        final StaticLayout[][] cells;
        final StaticLayout[][] pdfCells;
        final int[] rowHeights;
        final int[] pdfRowHeights;
        final int count,headH,pdfHeadH,tableBottom,footer,height;

        MemoRender()throws IOException{
            final String[] heads={"ক্রমিক\nনং","পণ্যের নাম ও বিবরণ","পরিমাণ"};
            final ArrayList<JSONObject> filledRows=new ArrayList<>();
            for(int k=0;k<items().length();k++){
                JSONObject row=items().optJSONObject(k);
                if(isSelectedProduct(row))filledRows.add(row);
            }
            count=filledRows.size();
            if(count>500)throw new IOException("Too many rows");
            cells=new StaticLayout[count][3];
            pdfCells=new StaticLayout[count][3];
            rowHeights=new int[count];
            pdfRowHeights=new int[count];
            int measuredHeadHeight=66;
            int measuredPdfHeadHeight=66;
            for(int j=0;j<3;j++){
                int cellWidth=xs[j+1]-xs[j]-2*padX;
                headerCells[j]=colored(heads[j],27,Color.WHITE,
                    cellWidth,true,Layout.Alignment.ALIGN_CENTER);
                pdfHeaderCells[j]=colored(heads[j],PDF_TABLE_HEADER_FONT_SIZE,Color.BLACK,
                    cellWidth,true,Layout.Alignment.ALIGN_CENTER);
                measuredHeadHeight=Math.max(measuredHeadHeight,
                    headerCells[j].getHeight()+2*padY);
                measuredPdfHeadHeight=Math.max(measuredPdfHeadHeight,
                    pdfHeaderCells[j].getHeight()+2*PDF_TABLE_PAD_Y);
            }
            headH=measuredHeadHeight;
            pdfHeadH=measuredPdfHeadHeight;
            int measuredTableBottom=tableY+headH;
            for(int i=0;i<count;i++){
                JSONObject o=filledRows.get(i);
                String desc=o==null?"":o.optString("description");
                String qty=o==null?"":o.optString("quantity");
                String[] values={bn(String.valueOf(i+1)),desc,qty};
                rowHeights[i]=46;
                pdfRowHeights[i]=PDF_TABLE_ROW_MIN_HEIGHT;
                for(int j=0;j<3;j++){
                    int cellWidth=xs[j+1]-xs[j]-2*padX;
                    // The PNG keeps its established typography and spacing.
                    cells[i][j]=colored(values[j],25f,0xff101820,
                        cellWidth,false,Layout.Alignment.ALIGN_CENTER);
                    rowHeights[i]=Math.max(rowHeights[i],
                        cells[i][j].getHeight()+2*padY);
                    // PDF uses its own larger, bold vector text layouts.
                    pdfCells[i][j]=colored(values[j],PDF_TABLE_BODY_FONT_SIZE,Color.BLACK,
                        cellWidth,true,Layout.Alignment.ALIGN_CENTER);
                    pdfRowHeights[i]=Math.max(pdfRowHeights[i],
                        pdfCells[i][j].getHeight()+2*PDF_TABLE_PAD_Y);
                }
                measuredTableBottom+=rowHeights[i];
            }
            tableBottom=measuredTableBottom;
            footer=PngPagePlanner.footerTop(tableBottom);
            height=PngPagePlanner.PAGE_HEIGHT;
        }
    }

    void drawMemoPage(Canvas c,MemoRender r,int startRow,int endRow,boolean firstPage,boolean finalPage){
        final int navy=0xff062866,blue=0xff0b4b9d,black=0xff101820;
        final int[] xs=r.xs;
        int tableTop=firstPage?r.tableY:PngPagePlanner.CONTINUATION_TABLE_Y;
        int tableHeaderHeight=firstPage?r.headH:0;
        int rowStartY=tableTop+tableHeaderHeight;
        int pageTableBottom=PngPagePlanner.tableBottom(r.rowHeights,startRow,endRow,r.tableY,r.headH,firstPage);
        int pageFooter=PngPagePlanner.footerTop(pageTableBottom);

        // The complete shop header, memo/date and customer information appear only on page one.
        if(firstPage){
            headerArtwork(c);
            round(c,202,271,359,51,25,0xffffd221);round(c,569,271,285,51,25,0xffffd221);
            drawShopTitle(c,Color.WHITE);
            fit(c,"অভিজ্ঞ মিস্ত্রি দ্বারা\nইলেকট্রিক ও প্লাম্বার কাজ করানো হয়।",31,Color.WHITE,210,170,636,91,false,Layout.Alignment.ALIGN_CENTER);
            fit(c,"ঠিকানা: "+memo.optString("address"),23,black,212,273,340,47,true,Layout.Alignment.ALIGN_CENTER);
            fit(c,"মিস্ত্রির মোবাইল নং : "+memo.optString("shopPhone"),23,black,577,273,268,47,true,Layout.Alignment.ALIGN_CENTER);
            round(c,30,390,280,47,14,navy);round(c,700,390,329,47,14,navy);
            round(c,177,393,129,41,9,Color.WHITE);round(c,846,393,178,41,9,Color.WHITE);
            fit(c,"মেমো নং :",26,Color.WHITE,38,390,134,47,true,Layout.Alignment.ALIGN_CENTER);
            fit(c,id().substring(0,8).toUpperCase(Locale.US),18,navy,182,394,119,38,true,Layout.Alignment.ALIGN_CENTER);
            fit(c,"তারিখ :",26,Color.WHITE,707,390,132,47,true,Layout.Alignment.ALIGN_CENTER);
            fit(c,bn(memo.optString("date")),23,black,849,394,171,38,false,Layout.Alignment.ALIGN_CENTER);
            round(c,24,448,1008,90,13,Color.WHITE);border(c,24,448,1008,90,13,0xffa8bacb);
            fit(c,"বাড়িওয়ালার নাম : "+memo.optString("customer"),28,black,42,452,973,41,true,Layout.Alignment.ALIGN_NORMAL);
            fit(c,"গ্রাম : "+memo.optString("village"),28,black,42,494,470,40,false,Layout.Alignment.ALIGN_NORMAL);
            fit(c,"মোবাইল নং : "+memo.optString("phone"),28,black,535,494,485,40,false,Layout.Alignment.ALIGN_OPPOSITE);
        }

        // The table heading is drawn only on page one; later pages continue with product rows.
        round(c,xs[0],tableTop,xs[3]-xs[0],pageTableBottom-tableTop,18,Color.WHITE);
        c.save();
        Path clip=new Path();
        clip.addRoundRect(new RectF(xs[0],tableTop,xs[3],pageTableBottom),18,18,Path.Direction.CW);
        c.clipPath(clip);
        if(firstPage){
            gradient(c,xs[0],tableTop,xs[3]-xs[0],r.headH,blue,navy);
            for(int j=0;j<3;j++){
                draw(c,r.headerCells[j],xs[j]+r.padX,
                    tableTop+(r.headH-r.headerCells[j].getHeight())/2f);
            }
        }
        int y=rowStartY;
        for(int i=startRow;i<endRow;i++){
            rect(c,xs[0],y,xs[3]-xs[0],r.rowHeights[i],
                i%2==0?0xfff4faff:0xffa5d3f7);
            for(int j=0;j<3;j++){
                c.save();
                c.clipRect(xs[j]+2,y+2,xs[j+1]-2,y+r.rowHeights[i]-2);
                draw(c,r.cells[i][j],xs[j]+r.padX,
                    y+(r.rowHeights[i]-r.cells[i][j].getHeight())/2f);
                c.restore();
            }
            y+=r.rowHeights[i];
        }
        Paint grid=paint(navy);
        grid.setStyle(Paint.Style.STROKE);grid.setStrokeWidth(2f);grid.setStrokeCap(Paint.Cap.BUTT);
        for(int j=1;j<3;j++)c.drawLine(xs[j],tableTop,xs[j],pageTableBottom,grid);
        if(firstPage)c.drawLine(xs[0],rowStartY,xs[3],rowStartY,grid);
        y=rowStartY;
        for(int i=startRow;i<endRow-1;i++){
            y+=r.rowHeights[i];
            c.drawLine(xs[0],y,xs[3],y,grid);
        }
        c.restore();
        border(c,xs[0],tableTop,xs[3]-xs[0],pageTableBottom-tableTop,18,navy);

        // The four finishing pictures and footer appear only after the final product row.
        if(finalPage){
            productArtwork(c,pageFooter);
            footerArtwork(c,pageFooter+PngPagePlanner.PRODUCT_ARTWORK_HEIGHT);
        }
    }

    void drawPdfPage(Canvas c,MemoRender r,int startRow,int endRow,boolean firstPage,boolean finalPage){
        final int black=Color.BLACK;
        final int[] xs=r.xs;
        final int tableY=firstPage?PDF_FIRST_TABLE_Y:PDF_CONTINUATION_TABLE_Y;
        final int rowStartY=tableY+(firstPage?r.pdfHeadH:0);
        int pageTableBottom=rowStartY;
        for(int i=startRow;i<endRow;i++)pageTableBottom+=r.pdfRowHeights[i];

        Paint rule=paint(black);
        rule.setStyle(Paint.Style.STROKE);
        rule.setStrokeWidth(1.5f);

        // Only the first PDF page carries the shop/customer details and table headings.
        if(firstPage){
            fitSingleLine(c,SHOP,PDF_TITLE_SIZE,PDF_TITLE_COLOR,PDF_TITLE_X,PDF_TITLE_Y,
                PDF_TITLE_WIDTH,PDF_TITLE_HEIGHT,true,Layout.Alignment.ALIGN_CENTER);
            fitSingleLine(c,PDF_SUBTITLE,PDF_SUBTITLE_FONT_SIZE,black,PDF_SUBTITLE_X,PDF_SUBTITLE_Y,
                PDF_SUBTITLE_WIDTH,PDF_SUBTITLE_HEIGHT,false,Layout.Alignment.ALIGN_CENTER);
            c.drawLine(0,PDF_HEADER_RULE_Y,1056,PDF_HEADER_RULE_Y,rule);

            // Shop address/phone and memo number remain in their original rows.
            // Landlord name, village and landlord phone are stacked on the left; date sits lower-right above the table.
            fitSingleLine(c,"ঠিকানা : "+memo.optString("address"),
                PDF_INFO_FONT_SIZE,PDF_ADDRESS_COLOR,PDF_LEFT_X,PDF_ADDRESS_Y,PDF_LEFT_WIDTH,48,true,Layout.Alignment.ALIGN_NORMAL);
            fitSingleLine(c,"মিস্ত্রির মোবাইল নং : "+memo.optString("shopPhone"),
                PDF_INFO_FONT_SIZE,PDF_SHOP_PHONE_COLOR,PDF_RIGHT_X,PDF_ADDRESS_Y,PDF_RIGHT_WIDTH,48,true,Layout.Alignment.ALIGN_OPPOSITE);

            fitSingleLine(c,"মেমো নং : "+id().substring(0,8).toUpperCase(Locale.US),
                PDF_INFO_FONT_SIZE,black,PDF_LEFT_X,PDF_MEMO_Y,PDF_LEFT_WIDTH,48,true,Layout.Alignment.ALIGN_NORMAL);
            fitSingleLine(c,"তারিখ : "+bn(memo.optString("date")),
                PDF_INFO_FONT_SIZE,black,PDF_DATE_X,PDF_DATE_Y,PDF_DATE_WIDTH,48,true,Layout.Alignment.ALIGN_OPPOSITE);

            fitSingleLine(c,"বাড়িওয়ালার নাম : "+memo.optString("customer"),
                PDF_INFO_FONT_SIZE,black,PDF_LEFT_X,PDF_CUSTOMER_Y,PDF_LEFT_WIDTH,48,true,Layout.Alignment.ALIGN_NORMAL);
            fitSingleLine(c,"গ্রাম : "+memo.optString("village"),
                PDF_INFO_FONT_SIZE,black,PDF_CUSTOMER_VILLAGE_X,PDF_CUSTOMER_VILLAGE_Y,
                PDF_CUSTOMER_VILLAGE_WIDTH,48,true,Layout.Alignment.ALIGN_NORMAL);
            fitSingleLine(c,"মোবাইল নং : "+memo.optString("phone"),
                PDF_INFO_FONT_SIZE,black,PDF_CUSTOMER_PHONE_X,PDF_CUSTOMER_PHONE_Y,
                PDF_CUSTOMER_PHONE_WIDTH,48,true,Layout.Alignment.ALIGN_NORMAL);
            c.drawLine(24,PDF_HEADER_RULE_Y,1032,PDF_HEADER_RULE_Y,rule);
        }

        // Plain black-and-white vector table. Continuation pages start directly with product rows.
        c.save();
        c.clipRect(xs[0],tableY,xs[3],pageTableBottom);
        if(firstPage){
            for(int j=0;j<3;j++){
                draw(c,r.pdfHeaderCells[j],xs[j]+r.padX,
                    tableY+(r.pdfHeadH-r.pdfHeaderCells[j].getHeight())/2f);
            }
        }
        int y=rowStartY;
        for(int i=startRow;i<endRow;i++){
            for(int j=0;j<3;j++){
                c.save();
                c.clipRect(xs[j]+2,y+2,xs[j+1]-2,y+r.pdfRowHeights[i]-2);
                draw(c,r.pdfCells[i][j],xs[j]+r.padX,
                    y+(r.pdfRowHeights[i]-r.pdfCells[i][j].getHeight())/2f);
                c.restore();
            }
            y+=r.pdfRowHeights[i];
        }
        Paint grid=paint(black);
        grid.setStyle(Paint.Style.STROKE);
        grid.setStrokeWidth(1.25f);
        grid.setStrokeCap(Paint.Cap.BUTT);
        c.drawRect(xs[0],tableY,xs[3],pageTableBottom,grid);
        for(int j=1;j<3;j++)c.drawLine(xs[j],tableY,xs[j],pageTableBottom,grid);
        if(firstPage)c.drawLine(xs[0],rowStartY,xs[3],rowStartY,grid);
        y=rowStartY;
        for(int i=startRow;i<endRow-1;i++){
            y+=r.pdfRowHeights[i];
            c.drawLine(xs[0],y,xs[3],y,grid);
        }
        c.restore();

        // No money summary is added to the final PDF page.
    }

    ArrayList<File> makePngPages()throws Exception{
        MemoRender render=new MemoRender();
        ArrayList<int[]> pageRanges=PngPagePlanner.plan(render.rowHeights,render.tableY,render.headH);
        File directory=new File(getCacheDir(),"memos");
        if(!directory.exists()&&!directory.mkdirs())throw new IOException("Cannot create PNG cache folder");
        String exportId=UUID.randomUUID().toString();
        ArrayList<File> outputFiles=new ArrayList<>();
        for(int pageIndex=0;pageIndex<pageRanges.size();pageIndex++){
            Bitmap bitmap=null;
            try{
                int[] range=pageRanges.get(pageIndex);
                boolean firstPage=pageIndex==0,finalPage=pageIndex==pageRanges.size()-1;
                int tableBottom=PngPagePlanner.tableBottom(render.rowHeights,range[0],range[1],render.tableY,render.headH,firstPage);
                int pageHeight=PngPagePlanner.pageHeight(tableBottom,finalPage);
                int outputHeight=PngPagePlanner.outputHeight(pageHeight);
                bitmap=Bitmap.createBitmap(2480,outputHeight,Bitmap.Config.ARGB_8888);
                bitmap.setDensity(300);
                Canvas canvas=new Canvas(bitmap);
                // White 4 mm side margins; scale uniformly so artwork is not distorted.
                canvas.drawColor(Color.WHITE);
                canvas.save();
                canvas.clipRect(PngPagePlanner.SIDE_MARGIN_PX,0,2480-PngPagePlanner.SIDE_MARGIN_PX,outputHeight);
                canvas.translate(PngPagePlanner.SIDE_MARGIN_PX,0);
                canvas.scale(PngPagePlanner.PIXEL_SCALE,PngPagePlanner.PIXEL_SCALE);
                canvas.drawColor(0xfff8fcff);
                drawMemoPage(canvas,render,range[0],range[1],pageIndex==0,pageIndex==pageRanges.size()-1);
                canvas.restore();
                String page=String.format(Locale.US,"%02d",pageIndex+1);
                File file=new File(directory,"memo-"+id()+"-"+exportId+"-page-"+page+".png");
                try(FileOutputStream out=new FileOutputStream(file)){
                    if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("PNG encoding failed");
                    out.flush();
                }
                outputFiles.add(file);
            }catch(OutOfMemoryError error){
                throw new IOException("এই ফোনে HD PNG তৈরির জন্য পর্যাপ্ত মেমোরি নেই। কম সংখ্যক পণ্য দিয়ে আবার চেষ্টা করুন।",error);
            }finally{
                if(bitmap!=null&&!bitmap.isRecycled())bitmap.recycle();
            }
        }
        if(outputFiles.isEmpty())throw new IOException("No PNG pages were created");
        return outputFiles;
    }
    ArrayList<int[]> planPdfPages(MemoRender render,int pageUnits)throws IOException{
        ArrayList<int[]> ranges=new ArrayList<>();
        int firstNormalCapacity=pageUnits-PDF_FIRST_TABLE_Y-render.pdfHeadH;
        int firstFinalCapacity=firstNormalCapacity-PDF_FINAL_EXTRA;
        int continuationNormalCapacity=pageUnits-PDF_CONTINUATION_TABLE_Y;
        int continuationFinalCapacity=continuationNormalCapacity-PDF_FINAL_EXTRA;
        if(firstNormalCapacity<=0||firstFinalCapacity<0||
           continuationNormalCapacity<=0||continuationFinalCapacity<0)
            throw new IOException("A4 page has no room for memo content");

        int totalUnits=0;
        for(int h:render.pdfRowHeights)totalUnits+=h;
        if(totalUnits<=firstFinalCapacity){
            ranges.add(new int[]{0,render.count});
            return ranges;
        }

        int start=0;
        int remainingUnits=totalUnits;
        int firstUsed=0;
        // Reserve at least one selected product for the final page when the rows do not fit on page one.
        while(start<render.count&&start<render.count-1&&
              firstUsed+render.pdfRowHeights[start]<=firstNormalCapacity){
            firstUsed+=render.pdfRowHeights[start];
            start++;
        }
        if(start==0&&render.count>0&&render.pdfRowHeights[0]>continuationNormalCapacity)
            throw new IOException("A product row is taller than an A4 continuation page");
        ranges.add(new int[]{0,start});
        remainingUnits-=firstUsed;

        while(remainingUnits>continuationFinalCapacity){
            int used=0,end=start;
            // Keep at least one product row for the final page whenever possible.
            while(end<render.count&&end<render.count-1&&
                  used+render.pdfRowHeights[end]<=continuationNormalCapacity){
                used+=render.pdfRowHeights[end];
                end++;
            }
            if(end==start){
                if(start<render.count&&render.pdfRowHeights[start]<=continuationNormalCapacity){
                    used=render.pdfRowHeights[start];
                    end++;
                }else{
                    throw new IOException("A product row is taller than an A4 continuation page");
                }
            }
            ranges.add(new int[]{start,end});
            start=end;
            remainingUnits-=used;
        }

        int finalUsed=0;
        for(int i=start;i<render.count;i++)finalUsed+=render.pdfRowHeights[i];
        if(finalUsed>continuationFinalCapacity)
            throw new IOException("Final-page product rows would be clipped");
        ranges.add(new int[]{start,render.count});
        return ranges;
    }

    File makePdf()throws Exception{
        MemoRender render=new MemoRender();
        final int pageWidth=595;  // A4 portrait width in PDF points.
        final int pageHeight=842; // A4 portrait height in PDF points.
        final float pointsPerUnit=pageWidth/(float)render.width;
        final float marginPoints=pdfMarginPoints();
        final float contentScale=pdfContentScale(pageWidth);
        final int pageUnits=pdfPageUnits(pageWidth,pageHeight,render.width);
        if(marginPoints<=0||contentScale<=0||pageUnits<=0)
            throw new IOException("Invalid A4 PDF page margins");
        ArrayList<int[]> pageRanges=planPdfPages(render,pageUnits);

        PdfDocument pdf=new PdfDocument();
        try{
            for(int pageIndex=0;pageIndex<pageRanges.size();pageIndex++){
                int[] range=pageRanges.get(pageIndex);
                PdfDocument.PageInfo info=new PdfDocument.PageInfo.Builder(
                    pageWidth,pageHeight,pageIndex+1).create();
                PdfDocument.Page page=pdf.startPage(info);
                Canvas canvas=page.getCanvas();
                canvas.drawColor(Color.WHITE);
                canvas.save();
                canvas.scale(pointsPerUnit,pointsPerUnit);
                float marginUnits=marginPoints/pointsPerUnit;
                canvas.translate(marginUnits,marginUnits);
                canvas.scale(contentScale,contentScale);
                drawPdfPage(canvas,render,range[0],range[1],pageIndex==0,pageIndex==pageRanges.size()-1);
                canvas.restore();
                pdf.finishPage(page);
            }

            File d=new File(getCacheDir(),"memos");
            d.mkdirs();
            File f=new File(d,"memo-"+id()+"-"+UUID.randomUUID()+".pdf");
            try(FileOutputStream out=new FileOutputStream(f)){pdf.writeTo(out);}
            return f;
        }finally{
            pdf.close();
        }
    }
    void sharePdf(){
        if(!save()){toast("সেভ হয়নি; PDF তৈরি বন্ধ");return;}
        try{
            File f=makePdf();
            Uri u=Uri.parse("content://com.alimiacashmemo.ap2.png/"+f.getName());
            Intent i=new Intent(Intent.ACTION_SEND);i.setType("application/pdf");
            i.putExtra(Intent.EXTRA_STREAM,u);i.setClipData(ClipData.newRawUri("PDF",u));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i,"PDF শেয়ার"));
        }catch(Exception e){Log.e("CashMemo","PDF export/share failed",e);toast("PDF তৈরি বা শেয়ার করা যায়নি। আবার চেষ্টা করুন।");}
    }
    void sharePngPages(ArrayList<File> files)throws Exception{
        ArrayList<Uri> uris=new ArrayList<>();
        for(File file:files)uris.add(Uri.parse("content://com.alimiacashmemo.ap2.png/"+file.getName()));
        Intent intent;
        if(uris.size()==1){
            intent=new Intent(Intent.ACTION_SEND);
            intent.putExtra(Intent.EXTRA_STREAM,uris.get(0));
            intent.setClipData(ClipData.newRawUri("PNG",uris.get(0)));
        }else{
            intent=new Intent(Intent.ACTION_SEND_MULTIPLE);
            intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM,uris);
            ClipData clip=ClipData.newRawUri("PNG",uris.get(0));
            for(int i=1;i<uris.size();i++)clip.addItem(new ClipData.Item(uris.get(i)));
            intent.setClipData(clip);
        }
        intent.setType("image/png");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(intent,uris.size()==1?"মেমো শেয়ার":"সব HD PNG পেজ শেয়ার"));
    }
    void requestNextPngDocument(){
        if(pendingPngs==null||pendingPngIndex>=pendingPngs.size())return;
        pendingPng=pendingPngs.get(pendingPngIndex);
        Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/png");
        intent.putExtra(Intent.EXTRA_TITLE,"Cash-Memo-"+id().substring(0,8)+"-Page-"+String.format(Locale.US,"%02d",pendingPngIndex+1)+".png");
        startActivityForResult(intent,SAVE_PNG);
    }
    void clearPendingPngDocuments(){pendingPng=null;pendingPngs.clear();pendingPngIndex=0;}
    void export(boolean share){
        if(!save()){toast("সেভ হয়নি; PNG তৈরি বন্ধ");return;}
        try{
            ArrayList<File> files=makePngPages();
            if(share){
                sharePngPages(files);
            }else if(Build.VERSION.SDK_INT>=29){
                for(int i=0;i<files.size();i++)saveGallery(files.get(i),
                    "Cash-Memo-"+id().substring(0,8)+"-Page-"+String.format(Locale.US,"%02d",i+1)+".png",false);
                toast(files.size()+"টি HD PNG গ্যালারিতে সেভ হয়েছে");
            }else{
                pendingPngs=files;pendingPngIndex=0;requestNextPngDocument();
            }
        }catch(Exception e){
            Log.e("CashMemo","Multi-page PNG export/share failed",e);
            toast("HD PNG তৈরি বা শেয়ার করা যায়নি। ফোনের স্টোরেজ পরীক্ষা করে আবার চেষ্টা করুন।");
        }
    }
    @android.annotation.TargetApi(29)
    void saveGallery(File file,String displayName,boolean showToast)throws Exception{
        ContentValues values=new ContentValues();
        values.put(android.provider.MediaStore.Images.Media.DISPLAY_NAME,displayName);
        values.put(android.provider.MediaStore.Images.Media.MIME_TYPE,"image/png");
        values.put(android.provider.MediaStore.Images.Media.RELATIVE_PATH,"Pictures/Ali Mia Cash Memo");
        values.put(android.provider.MediaStore.Images.Media.IS_PENDING,1);
        Uri uri=getContentResolver().insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
        if(uri==null)throw new IOException("Cannot create gallery entry");
        try{
            try(InputStream in=new FileInputStream(file);OutputStream out=getContentResolver().openOutputStream(uri)){
                if(out==null)throw new IOException();
                byte[] buffer=new byte[8192];int count;
                while((count=in.read(buffer))!=-1)out.write(buffer,0,count);
            }
            values.clear();values.put(android.provider.MediaStore.Images.Media.IS_PENDING,0);
            if(getContentResolver().update(uri,values,null,null)==0)throw new IOException("Cannot publish image");
            if(showToast)toast("HD PNG গ্যালারিতে সেভ হয়েছে");
        }catch(Exception e){getContentResolver().delete(uri,null,null);throw e;}
    }
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(req==BACKUP_CREATE||req==BACKUP_OPEN){
            if(result==RESULT_OK&&data!=null&&data.getData()!=null){
                final Uri uri=data.getData();
                if(req==BACKUP_CREATE)performBackup(uri,false);
                else new AlertDialog.Builder(this).setTitle("ব্যাকআপ ফিরিয়ে আনুন")
                    .setMessage("শুধু নতুন মেমো যোগ হবে। একই আইডির বর্তমান মেমো পরিবর্তন হবে না।")
                    .setPositiveButton("ফিরিয়ে আনুন",(d,w)->performBackup(uri,true))
                    .setNegativeButton("বাতিল",null).show();
            }
            return;
        }
        if(req==SAVE_PNG){
            if(result==RESULT_OK&&data!=null&&data.getData()!=null&&pendingPng!=null){
                try(InputStream in=new FileInputStream(pendingPng);
                    OutputStream out=getContentResolver().openOutputStream(data.getData())){
                    if(out==null)throw new IOException("Cannot open selected PNG destination");
                    byte[] buffer=new byte[8192];int count;
                    while((count=in.read(buffer))!=-1)out.write(buffer,0,count);
                }catch(Exception e){
                    Log.e("CashMemo","PNG page save failed",e);
                    clearPendingPngDocuments();
                    toast("PNG পেজ সেভ হয়নি। আবার চেষ্টা করুন।");
                    return;
                }
                pendingPngIndex++;
                if(pendingPngIndex<pendingPngs.size())requestNextPngDocument();
                else{
                    int saved=pendingPngs.size();clearPendingPngDocuments();
                    toast("সব "+saved+"টি HD PNG পেজ সেভ হয়েছে");
                }
            }else{
                int remaining=pendingPngs.size()-pendingPngIndex;
                clearPendingPngDocuments();
                if(remaining>0)toast("PNG সেভ বাতিল হয়েছে। "+remaining+"টি পেজ বাকি রয়েছে।");
            }
        }
    }

}
