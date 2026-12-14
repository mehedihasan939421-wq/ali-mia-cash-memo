package com.alimiacashmemo.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.AtomicFile;
import android.util.Base64;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class TallyActivity extends Activity {
    static final int GREEN=0xff123d38, TEAL=0xff176a59, INK=0xff192b28;
    static final int PAPER=0xfff1f5f3, MUTED=0xff657873, BORDER=0xffcbd8d3;
    static final int PDF_SAVE=741;
    static final String STORE_FORMAT="electric-hisab-tally";
    static final float TALLY_SERIAL_WEIGHT=0.7f, TALLY_DATE_WEIGHT=1.45f;
    static final float TALLY_AMOUNT_WEIGHT=0.8f, TALLY_SIGNATURE_WEIGHT=1.15f;
    static final float TALLY_TOTAL_WEIGHT=4.1f;
    static final int SIGNATURE_WIDTH=900, SIGNATURE_HEIGHT=260;
    static final int TALLY_PDF_WIDTH=595, TALLY_PDF_HEIGHT=842;
    static final int TALLY_PDF_LEFT=36, TALLY_PDF_COL1=122, TALLY_PDF_COL2=302, TALLY_PDF_COL3=407, TALLY_PDF_RIGHT=559;
    static final int TALLY_PDF_FIRST_NAME_Y=68, TALLY_PDF_CONTENT_BOTTOM=790;
    static final int TALLY_PDF_PERSON_GAP=44, TALLY_PDF_VILLAGE_OFFSET=35;
    static final int TALLY_PDF_TABLE_OFFSET=72, TALLY_PDF_ENTRY_OFFSET=114;
    static final int TALLY_PDF_EMPTY_MESSAGE_OFFSET=162, TALLY_PDF_EMPTY_BOTTOM_OFFSET=172;

    Typeface font, boldFont;
    JSONObject database;
    LinearLayout root, peopleList;
    String searchQuery="";
    String openedPersonId="";
    File pendingPdf;
    boolean storageBlocked=false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            font=Typeface.createFromAsset(getAssets(),"fonts/kalpurush.ttf");
        } catch (RuntimeException e) {
            font=Typeface.DEFAULT;
            Log.e("TallyActivity","Kalpurush font unavailable",e);
        }
        boldFont=Typeface.create(font,Typeface.BOLD);
        loadDatabase();
        showPeople();
    }

    int dp(float value) {
        return (int)(value*getResources().getDisplayMetrics().density+0.5f);
    }

    static String bengaliDigits(String value) {
        StringBuilder out=new StringBuilder();
        if(value==null)return "";
        for(char c:value.toCharArray()) out.append(c>='0'&&c<='9'?(char)('০'+c-'0'):c);
        return out.toString();
    }

    String bn(String value) {
        return bengaliDigits(value);
    }

    static String normalizeDigits(String value) {
        StringBuilder out=new StringBuilder();
        if(value==null)return "";
        for(char c:value.toCharArray()) out.append(c>='০'&&c<='৯'?(char)('0'+c-'০'):c);
        return out.toString();
    }

    static BigDecimal parseMoney(String value) {
        try {
            String normalized=normalizeDigits(value).trim().replace(",","");
            if(!normalized.matches("[0-9]+(\\.[0-9]{1,2})?"))return BigDecimal.ZERO;
            BigDecimal amount=new BigDecimal(normalized);
            return amount.signum()<0?BigDecimal.ZERO:amount;
        } catch(Exception e) {
            return BigDecimal.ZERO;
        }
    }

    static BigDecimal sumEntries(JSONArray entries) {
        BigDecimal total=BigDecimal.ZERO;
        if(entries==null)return total;
        for(int i=0;i<entries.length();i++) {
            JSONObject entry=entries.optJSONObject(i);
            if(entry!=null)total=total.add(parseMoney(entry.optString("amount")));
        }
        return total;
    }

    static BigDecimal sumPeople(JSONArray people) {
        BigDecimal total=BigDecimal.ZERO;
        if(people==null)return total;
        for(int i=0;i<people.length();i++) {
            JSONObject person=people.optJSONObject(i);
            if(person!=null)total=total.add(sumEntries(person.optJSONArray("entries")));
        }
        return total;
    }

    TextView tableCell(String text,float weight,int background,int foreground,int size,boolean bold) {
        TextView cell=label(text,size,foreground,bold);
        cell.setGravity(Gravity.CENTER);
        cell.setPadding(dp(3),dp(5),dp(3),dp(5));
        cell.setMinWidth(0);
        android.graphics.drawable.GradientDrawable border=rounded(background,0);
        border.setStroke(dp(1),BORDER);
        cell.setBackground(border);
        cell.setLayoutParams(new LinearLayout.LayoutParams(0,dp(58),weight));
        return cell;
    }

    TextView dateCell(String text,float weight,int size) {
        TextView cell=tableCell(text,weight,Color.WHITE,Color.BLACK,size,false);
        cell.setSingleLine(true);
        cell.setHorizontallyScrolling(true);
        return cell;
    }

    void alignGrandTotalAmountToFirstCell(LinearLayout table,TextView total,TextView firstAmountCell) {
        total.setGravity(Gravity.START|Gravity.TOP);
        Runnable align=()->{
            float amountStart;
            if(firstAmountCell!=null&&firstAmountCell.getWidth()>0) {
                String firstAmount=firstAmountCell.getText()==null?"":firstAmountCell.getText().toString();
                float amountWidth=firstAmountCell.getPaint().measureText(firstAmount);
                amountStart=firstAmountCell.getLeft()+(firstAmountCell.getWidth()-amountWidth)/2f;
            } else {
                amountStart=table.getWidth()*(TALLY_SERIAL_WEIGHT+TALLY_DATE_WEIGHT+TALLY_AMOUNT_WEIGHT/2f)
                        /(TALLY_SERIAL_WEIGHT+TALLY_DATE_WEIGHT+TALLY_AMOUNT_WEIGHT+TALLY_SIGNATURE_WEIGHT);
            }
            float labelWidth=total.getPaint().measureText("সর্বমোট: ");
            int leftPadding=Math.max(0,Math.round(amountStart-labelWidth));
            total.setPadding(leftPadding,total.getPaddingTop(),total.getPaddingRight(),total.getPaddingBottom());
        };
        table.post(align);
    }

    LinearLayout signatureCell(String encoded,float weight,int height) {
        LinearLayout cell=vertical();
        cell.setGravity(Gravity.CENTER);
        cell.setPadding(dp(2),dp(2),dp(2),dp(2));
        android.graphics.drawable.GradientDrawable border=rounded(Color.WHITE,0);
        border.setStroke(dp(1),BORDER);
        cell.setBackground(border);
        cell.setLayoutParams(new LinearLayout.LayoutParams(0,dp(height),weight));
        Bitmap bitmap=decodeSignature(encoded);
        if(bitmap==null) {
            TextView missing=label("—",14,MUTED,false);
            missing.setGravity(Gravity.CENTER);
            cell.addView(missing,new LinearLayout.LayoutParams(-1,-1));
        } else {
            ImageView image=new ImageView(this);
            image.setImageBitmap(bitmap);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            image.setAdjustViewBounds(true);
            cell.addView(image,new LinearLayout.LayoutParams(-1,dp(height-6)));
        }
        return cell;
    }

    void addSignaturePreview(LinearLayout parent,String encoded,int height) {
        Bitmap bitmap=decodeSignature(encoded);
        if(bitmap==null)return;
        ImageView image=new ImageView(this);
        image.setImageBitmap(bitmap);
        image.setAdjustViewBounds(true);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setBackground(rounded(0xfffafafa,6));
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,dp(height));
        params.topMargin=dp(4);
        parent.addView(image,params);
    }

    String money(BigDecimal amount) {
        return "৳ "+bn(amount.stripTrailingZeros().toPlainString());
    }

    static String formatMoneySuffix(BigDecimal amount) {
        return bengaliDigits(amount.stripTrailingZeros().toPlainString())+"৳";
    }

    static String formatMoneyTaka(BigDecimal amount) {
        return bengaliDigits(amount.stripTrailingZeros().toPlainString())+"টাকা";
    }

    static String formatGrandTotal(BigDecimal amount) {
        return "সর্বমোট: "+formatMoneyTaka(amount);
    }

    String moneySuffix(BigDecimal amount) {
        return formatMoneySuffix(amount);
    }

    String moneyTaka(BigDecimal amount) {
        return formatMoneyTaka(amount);
    }

    void put(JSONObject object,String key,Object value) {
        try { object.put(key,value); }
        catch(Exception e) { throw new IllegalStateException(e); }
    }

    File tallyDirectory() {
        File directory=new File(getFilesDir(),"tally");
        if(!directory.exists()&&!directory.mkdirs())Log.e("TallyActivity","Could not create tally directory");
        return directory;
    }

    File databaseFile() {
        return new File(tallyDirectory(),"tally-records.json");
    }

    boolean loadDatabase() {
        File file=databaseFile();
        try {
            if(file.exists()) {
                database=new JSONObject(new String(new AtomicFile(file).readFully(),java.nio.charset.StandardCharsets.UTF_8));
                if(!STORE_FORMAT.equals(database.optString("format"))||database.optJSONArray("people")==null)
                    throw new IllegalStateException("Unsupported tally data");
            } else {
                database=new JSONObject();
                put(database,"format",STORE_FORMAT);
                put(database,"version",1);
                put(database,"people",new JSONArray());
                if(!saveDatabase())throw new IllegalStateException("Could not create tally data");
            }
            storageBlocked=false;
            return true;
        } catch(Exception e) {
            storageBlocked=true;
            Log.e("TallyActivity","Tally data could not be loaded; original file is preserved",e);
            database=new JSONObject();
            put(database,"format",STORE_FORMAT);
            put(database,"version",1);
            put(database,"people",new JSONArray());
            return false;
        }
    }

    boolean saveDatabase() {
        if(storageBlocked||database==null)return false;
        AtomicFile atomic=new AtomicFile(databaseFile());
        FileOutputStream output=null;
        try {
            put(database,"updated",System.currentTimeMillis());
            output=atomic.startWrite();
            output.write(database.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            atomic.finishWrite(output);
            return true;
        } catch(Exception e) {
            if(output!=null)atomic.failWrite(output);
            Log.e("TallyActivity","Tally data save failed",e);
            return false;
        }
    }

    JSONArray people() {
        JSONArray array=database==null?null:database.optJSONArray("people");
        return array==null?new JSONArray():array;
    }

    JSONObject findPerson(String personId) {
        JSONArray all=people();
        for(int i=0;i<all.length();i++) {
            JSONObject person=all.optJSONObject(i);
            if(person!=null&&personId.equals(person.optString("id")))return person;
        }
        return null;
    }

    JSONObject findEntry(JSONObject person,String entryId) {
        JSONArray entries=person==null?null:person.optJSONArray("entries");
        if(entries==null)return null;
        for(int i=0;i<entries.length();i++) {
            JSONObject entry=entries.optJSONObject(i);
            if(entry!=null&&entryId.equals(entry.optString("id")))return entry;
        }
        return null;
    }

    LinearLayout vertical() {
        LinearLayout layout=new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    LinearLayout tallyTableRow() {
        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setWeightSum(TALLY_TOTAL_WEIGHT);
        row.setBaselineAligned(false);
        return row;
    }

    void addTallyTableRow(LinearLayout table,LinearLayout row) {
        row.setWeightSum(TALLY_TOTAL_WEIGHT);
        table.addView(row,new LinearLayout.LayoutParams(-1,-2));
    }

    LinearLayout horizontal() {
        LinearLayout layout=new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    android.graphics.drawable.GradientDrawable rounded(int color,int radius) {
        android.graphics.drawable.GradientDrawable drawable=new android.graphics.drawable.GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    LinearLayout card() {
        LinearLayout layout=vertical();
        layout.setPadding(dp(12),dp(10),dp(12),dp(10));
        layout.setBackground(rounded(Color.WHITE,12));
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
        params.bottomMargin=dp(10);
        root.addView(layout,params);
        return layout;
    }

    TextView label(String value,int size,int color,boolean bold) {
        TextView view=new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(bold?boldFont:font);
        view.setIncludeFontPadding(true);
        return view;
    }

    Button makeButton(String title,Runnable action) {
        Button button=new Button(this);
        button.setText(title);
        button.setTextSize(13);
        button.setTypeface(boldFont);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setMinWidth(0);
        button.setPadding(dp(4),dp(2),dp(4),dp(2));
        button.setBackground(rounded(TEAL,8));
        button.setOnClickListener(view->action.run());
        return button;
    }

    void addButton(LinearLayout parent,String title,Runnable action) {
        Button button=makeButton(title,action);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,dp(46),1);
        params.setMargins(dp(2),dp(4),dp(2),dp(4));
        parent.addView(button,params);
    }

    EditText input(String value,String hint,int type,int maxLength) {
        EditText edit=new EditText(this);
        edit.setText(value==null?"":value);
        edit.setHint(hint);
        edit.setTextSize(15);
        edit.setTextColor(INK);
        edit.setHintTextColor(MUTED);
        edit.setTypeface(font);
        edit.setSingleLine(true);
        edit.setInputType(type);
        edit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        edit.setPadding(dp(8),dp(7),dp(8),dp(7));
        edit.setBackgroundTintList(android.content.res.ColorStateList.valueOf(BORDER));
        return edit;
    }

    void attachScreen(LinearLayout content) {
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(PAPER);
        scroll.setClipToPadding(false);
        content.setPadding(dp(10),dp(12),dp(10),dp(16));
        scroll.addView(content);
        setContentView(scroll);
        root=content;
    }

    void addHeader(String title,boolean back) {
        LinearLayout header=vertical();
        header.setPadding(dp(10),dp(8),dp(10),dp(8));
        header.setBackground(rounded(GREEN,12));
        LinearLayout row=horizontal();
        if(back) {
            Button backButton=makeButton("‹",this::showPeople);
            backButton.setTextSize(25);
            row.addView(backButton,new LinearLayout.LayoutParams(dp(44),dp(44)));
        }
        TextView heading=label(title,21,Color.WHITE,true);
        heading.setGravity(Gravity.CENTER);
        row.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        TextView menu=label("⋮",27,Color.WHITE,true);
        menu.setGravity(Gravity.CENTER);
        menu.setContentDescription("আরও অপশন");
        row.addView(menu,new LinearLayout.LayoutParams(dp(42),dp(44)));
        menu.setOnClickListener(view->showHeaderMenu(menu));
        header.addView(row);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
        params.bottomMargin=dp(12);
        root.addView(header,params);
    }

    void showHeaderMenu(View anchor) {
        PopupMenu popup=new PopupMenu(this,anchor);
        if(openedPersonId==null||openedPersonId.isEmpty()) {
            popup.getMenu().add("সবার PDF শেয়ার").setOnMenuItemClickListener(item->{sharePdf(null);return true;});
            popup.getMenu().add("সবার PDF ডাউনলোড").setOnMenuItemClickListener(item->{downloadPdf(null);return true;});
        } else {
            String id=openedPersonId;
            JSONObject person=findPerson(id);
            popup.getMenu().add("+ টাকা যোগ করুন").setOnMenuItemClickListener(item->{showEntryDialog(id,null);return true;});
            popup.getMenu().add("এই হিসাবের PDF শেয়ার").setOnMenuItemClickListener(item->{sharePdf(id);return true;});
            popup.getMenu().add("এই হিসাবের PDF ডাউনলোড").setOnMenuItemClickListener(item->{downloadPdf(id);return true;});
            if(person!=null) {
                popup.getMenu().add("নাম ও গ্রাম সম্পাদনা").setOnMenuItemClickListener(item->{showPersonDialog(person);return true;});
                popup.getMenu().add("এই ব্যক্তির হিসাব মুছুন").setOnMenuItemClickListener(item->{confirmDeletePerson(person);return true;});
            }
        }
        popup.show();
    }

    void showPersonMenu(View anchor,JSONObject person) {
        PopupMenu popup=new PopupMenu(this,anchor);
        String id=person.optString("id");
        popup.getMenu().add("হিসাব খুলুন").setOnMenuItemClickListener(item->{showPerson(id);return true;});
        popup.getMenu().add("+ টাকা যোগ করুন").setOnMenuItemClickListener(item->{showEntryDialog(id,null);return true;});
        popup.getMenu().add("এই হিসাবের PDF শেয়ার").setOnMenuItemClickListener(item->{sharePdf(id);return true;});
        popup.getMenu().add("এই হিসাবের PDF ডাউনলোড").setOnMenuItemClickListener(item->{downloadPdf(id);return true;});
        popup.getMenu().add("নাম ও গ্রাম সম্পাদনা").setOnMenuItemClickListener(item->{showPersonDialog(person);return true;});
        popup.getMenu().add("এই ব্যক্তির হিসাব মুছুন").setOnMenuItemClickListener(item->{confirmDeletePerson(person);return true;});
        popup.show();
    }

    void showEntryMenu(View anchor,String personId,JSONObject entry) {
        PopupMenu popup=new PopupMenu(this,anchor);
        popup.getMenu().add("টাকার তথ্য সম্পাদনা").setOnMenuItemClickListener(item->{showEntryDialog(personId,entry);return true;});
        popup.getMenu().add("টাকার তথ্য মুছুন").setOnMenuItemClickListener(item->{confirmDeleteEntry(personId,entry);return true;});
        popup.show();
    }

    void showPeople() {
        openedPersonId="";
        LinearLayout screen=vertical();
        attachScreen(screen);
        addHeader("টালি হিসাব",false);

        LinearLayout controls=card();
        Button addNew=makeButton("+ নতুন হিসাব যোগ করুন",()->showPersonDialog(null));
        addNew.setTextSize(17);
        controls.addView(addNew,new LinearLayout.LayoutParams(-1,dp(54)));

        EditText search=input(searchQuery,"নাম বা গ্রাম লিখে খুঁজুন",InputType.TYPE_CLASS_TEXT,100);
        LinearLayout.LayoutParams searchParams=new LinearLayout.LayoutParams(-1,dp(50));
        searchParams.topMargin=dp(8);
        controls.addView(search,searchParams);


        peopleList=vertical();
        screen.addView(peopleList,new LinearLayout.LayoutParams(-1,-2));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {
                searchQuery=s.toString();
                renderPeople();
            }
            public void afterTextChanged(Editable s) {}
        });
        if(storageBlocked) {
            LinearLayout warning=card();
            warning.addView(label("পুরোনো টালি তথ্য পড়া যায়নি। মূল তথ্য নিরাপদে রাখা হয়েছে; নতুন তথ্য সেভ বন্ধ আছে।",14,0xffb32626,true));
        }
        renderPeople();
    }

    void renderPeople() {
        if(peopleList==null)return;
        peopleList.removeAllViews();
        JSONArray all=people();

        String query=searchQuery.trim().toLowerCase(Locale.ROOT);
        ArrayList<JSONObject> matches=new ArrayList<>();
        for(int i=0;i<all.length();i++) {
            JSONObject person=all.optJSONObject(i);
            if(person==null)continue;
            String name=person.optString("name");
            String village=person.optString("village");
            if(query.isEmpty()||name.toLowerCase(Locale.ROOT).contains(query)||village.toLowerCase(Locale.ROOT).contains(query))
                matches.add(person);
        }
        Collections.sort(matches,(a,b)->a.optString("name").compareToIgnoreCase(b.optString("name")));
        if(matches.isEmpty()) {
            LinearLayout empty=card();
            empty.addView(label(query.isEmpty()?"এখনো কোনো হিসাব নেই। শুরু করতে “নতুন হিসাব যোগ করুন” চাপুন।":"কোনো নাম বা গ্রাম পাওয়া যায়নি।",15,MUTED,false));
            return;
        }

        for(JSONObject person:matches) {
            String personId=person.optString("id");
            LinearLayout item=vertical();
            item.setPadding(dp(12),dp(12),dp(12),dp(12));
            item.setBackground(rounded(Color.WHITE,12));
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
            params.bottomMargin=dp(12);
            peopleList.addView(item,params);

            LinearLayout titleRow=horizontal();
            TextView name=label("নাম: "+person.optString("name"),19,Color.BLACK,true);
            name.setContentDescription("হিসাব খুলুন");
            name.setOnClickListener(view->showPerson(personId));
            titleRow.addView(name,new LinearLayout.LayoutParams(0,-2,1f));
            TextView more=label("⋮",24,MUTED,true);
            more.setGravity(Gravity.CENTER);
            more.setContentDescription("এই ব্যক্তির অপশন");
            titleRow.addView(more,new LinearLayout.LayoutParams(dp(40),dp(38)));
            more.setOnClickListener(view->showPersonMenu(more,person));
            item.addView(titleRow);

            TextView village=label("গ্রাম: "+person.optString("village"),17,Color.BLACK,true);
            LinearLayout.LayoutParams villageParams=new LinearLayout.LayoutParams(-1,-2);
            villageParams.topMargin=dp(3);
            item.addView(village,villageParams);

            LinearLayout table=vertical();
            LinearLayout.LayoutParams tableParams=new LinearLayout.LayoutParams(-1,-2);
            tableParams.topMargin=dp(14);
            item.addView(table,tableParams);
            LinearLayout header=tallyTableRow();
            header.addView(tableCell("নং",TALLY_SERIAL_WEIGHT,Color.WHITE,Color.BLACK,15,true));
            header.addView(tableCell("তারিখ",TALLY_DATE_WEIGHT,Color.WHITE,Color.BLACK,15,true));
            header.addView(tableCell("টাকা",TALLY_AMOUNT_WEIGHT,Color.WHITE,Color.BLACK,15,true));
            header.addView(tableCell("স্বাক্ষর",TALLY_SIGNATURE_WEIGHT,Color.WHITE,Color.BLACK,15,true));
            addTallyTableRow(table,header);

            JSONArray entries=person.optJSONArray("entries");
            ArrayList<JSONObject> ordered=new ArrayList<>();
            if(entries!=null)for(int i=0;i<entries.length();i++) {
                JSONObject entry=entries.optJSONObject(i);
                if(entry!=null)ordered.add(entry);
            }
            Collections.sort(ordered,(a,b)->Long.compare(a.optLong("created"),b.optLong("created")));
            TextView firstAmountCell=null;
            if(ordered.isEmpty()) {
                LinearLayout emptyRow=tallyTableRow();
                emptyRow.addView(tableCell("—",TALLY_SERIAL_WEIGHT,Color.WHITE,Color.BLACK,14,false));
                emptyRow.addView(tableCell("এখনো টাকা যোগ হয়নি",TALLY_DATE_WEIGHT,Color.WHITE,MUTED,13,false));
                TextView amountCell=tableCell("—",TALLY_AMOUNT_WEIGHT,Color.WHITE,Color.BLACK,14,false);
                emptyRow.addView(amountCell);
                firstAmountCell=amountCell;
                emptyRow.addView(signatureCell("",TALLY_SIGNATURE_WEIGHT,58));
                addTallyTableRow(table,emptyRow);
            } else {
                for(int i=0;i<ordered.size();i++) {
                    JSONObject entry=ordered.get(i);
                    LinearLayout row=tallyTableRow();
                    row.addView(tableCell(bn(""+(i+1)),TALLY_SERIAL_WEIGHT,Color.WHITE,Color.BLACK,15,false));
                    row.addView(dateCell(bn(entry.optString("date")),TALLY_DATE_WEIGHT,14));
                    TextView amountCell=tableCell(moneySuffix(parseMoney(entry.optString("amount"))),TALLY_AMOUNT_WEIGHT,Color.WHITE,Color.BLACK,15,true);
                    row.addView(amountCell);
                    if(firstAmountCell==null)firstAmountCell=amountCell;
                    row.addView(signatureCell(entry.optString("signature",""),TALLY_SIGNATURE_WEIGHT,58));
                    row.setOnClickListener(view->showEntryMenu(row,personId,entry));
                    addTallyTableRow(table,row);
                }
            }

            TextView total=label(formatGrandTotal(sumEntries(entries)),14,Color.BLACK,true);
            total.setIncludeFontPadding(false);
            total.setSingleLine(true);
            LinearLayout.LayoutParams footerParams=new LinearLayout.LayoutParams(-1,-2);
            footerParams.topMargin=0;
            item.addView(total,footerParams);
            alignGrandTotalAmountToFirstCell(table,total,firstAmountCell);
        }
    }

    void showPersonDialog(JSONObject existing) {
        if(storageBlocked){toast("টালি তথ্য সেভ করা যাচ্ছে না");return;}
        LinearLayout panel=vertical();
        panel.setPadding(dp(8),dp(4),dp(8),dp(4));
        EditText name=input(existing==null?"":existing.optString("name"),"ব্যক্তির নাম লিখুন",InputType.TYPE_CLASS_TEXT,120);
        EditText village=input(existing==null?"":existing.optString("village"),"গ্রামের নাম লিখুন",InputType.TYPE_CLASS_TEXT,120);
        panel.addView(label("১. ব্যক্তির নাম",14,INK,true));
        panel.addView(name);
        panel.addView(label("২. গ্রামের নাম",14,INK,true));
        panel.addView(village);
        AlertDialog dialog=new AlertDialog.Builder(this)
            .setTitle(existing==null?"নতুন হিসাব যোগ করুন":"নাম ও গ্রাম পরিবর্তন")
            .setView(panel).setNegativeButton("বাতিল",null)
            .setPositiveButton(existing==null?"হিসাব তৈরি করুন":"সেভ করুন",null).create();
        dialog.setOnShowListener(ignored->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view->{
            String personName=name.getText().toString().trim();
            String personVillage=village.getText().toString().trim();
            if(personName.isEmpty()){name.setError("ব্যক্তির নাম লিখুন");return;}
            if(personVillage.isEmpty()){village.setError("গ্রামের নাম লিখুন");return;}
            String personId;
            JSONObject target;
            if(existing==null) {
                target=new JSONObject();
                personId=UUID.randomUUID().toString();
                put(target,"id",personId);
                put(target,"created",System.currentTimeMillis());
                put(target,"entries",new JSONArray());
                people().put(target);
            } else {
                target=existing;
                personId=existing.optString("id");
            }
            put(target,"name",personName);
            put(target,"village",personVillage);
            if(!saveDatabase()){toast("তথ্য সেভ হয়নি");return;}
            dialog.dismiss();
            if(existing==null)showPerson(personId);
            else showPeople();
        }));
        dialog.show();
        dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        applyDialogFont(dialog);
    }

    void confirmDeletePerson(JSONObject person) {
        new AlertDialog.Builder(this).setTitle("নামটি মুছবেন?")
            .setMessage(person.optString("name")+" — "+person.optString("village")+"\nএই ব্যক্তির সব টালি হিসাবও মুছে যাবে।")
            .setNegativeButton("বাতিল",null)
            .setPositiveButton("মুছুন",(dialog,which)->{
                JSONArray old=people();
                JSONArray updated=new JSONArray();
                for(int i=0;i<old.length();i++) {
                    JSONObject item=old.optJSONObject(i);
                    if(item!=null&&!person.optString("id").equals(item.optString("id")))updated.put(item);
                }
                put(database,"people",updated);
                if(!saveDatabase())toast("মোছা সেভ হয়নি");
                showPeople();
            }).show();
    }

    void showPerson(String personId) {
        JSONObject person=findPerson(personId);
        if(person==null){toast("নামটি পাওয়া যায়নি");showPeople();return;}
        openedPersonId=personId;
        LinearLayout screen=vertical();
        attachScreen(screen);
        addHeader("ব্যক্তির হিসাব",true);

        // One clean ledger sheet matching the supplied sample.
        LinearLayout ledger=card();
        ledger.setPadding(dp(16),dp(14),dp(16),dp(14));
        ledger.addView(label("নাম: "+person.optString("name"),20,Color.BLACK,true));
        TextView village=label("গ্রাম: "+person.optString("village"),18,Color.BLACK,true);
        LinearLayout.LayoutParams villageParams=new LinearLayout.LayoutParams(-1,-2);
        villageParams.topMargin=dp(3);
        ledger.addView(village,villageParams);

        LinearLayout table=vertical();
        LinearLayout.LayoutParams tableParams=new LinearLayout.LayoutParams(-1,-2);
        tableParams.topMargin=dp(22);
        ledger.addView(table,tableParams);

        LinearLayout header=tallyTableRow();
        header.addView(tableCell("নং",TALLY_SERIAL_WEIGHT,Color.WHITE,Color.BLACK,16,true));
        header.addView(tableCell("তারিখ",TALLY_DATE_WEIGHT,Color.WHITE,Color.BLACK,16,true));
        header.addView(tableCell("টাকা",TALLY_AMOUNT_WEIGHT,Color.WHITE,Color.BLACK,16,true));
        header.addView(tableCell("স্বাক্ষর",TALLY_SIGNATURE_WEIGHT,Color.WHITE,Color.BLACK,16,true));
        addTallyTableRow(table,header);

        JSONArray entries=person.optJSONArray("entries");
        ArrayList<JSONObject> ordered=new ArrayList<>();
        if(entries!=null)for(int i=0;i<entries.length();i++) {
            JSONObject entry=entries.optJSONObject(i);
            if(entry!=null)ordered.add(entry);
        }
        Collections.sort(ordered,(a,b)->Long.compare(a.optLong("created"),b.optLong("created")));
        TextView firstAmountCell=null;
        if(ordered.isEmpty()) {
            LinearLayout emptyRow=tallyTableRow();
            emptyRow.addView(tableCell("—",TALLY_SERIAL_WEIGHT,Color.WHITE,Color.BLACK,15,false));
            emptyRow.addView(tableCell("এখনো টাকা যোগ হয়নি",TALLY_DATE_WEIGHT,Color.WHITE,MUTED,14,false));
            TextView amountCell=tableCell("—",TALLY_AMOUNT_WEIGHT,Color.WHITE,Color.BLACK,15,false);
            emptyRow.addView(amountCell);
            firstAmountCell=amountCell;
            emptyRow.addView(signatureCell("",TALLY_SIGNATURE_WEIGHT,58));
            addTallyTableRow(table,emptyRow);
        } else {
            for(int i=0;i<ordered.size();i++) {
                JSONObject entry=ordered.get(i);
                LinearLayout row=tallyTableRow();
                row.addView(tableCell(bn(""+(i+1)),TALLY_SERIAL_WEIGHT,Color.WHITE,Color.BLACK,16,false));
                row.addView(dateCell(bn(entry.optString("date")),TALLY_DATE_WEIGHT,14));
                TextView amountCell=tableCell(moneySuffix(parseMoney(entry.optString("amount"))),TALLY_AMOUNT_WEIGHT,Color.WHITE,Color.BLACK,16,true);
                row.addView(amountCell);
                if(firstAmountCell==null)firstAmountCell=amountCell;
                row.addView(signatureCell(entry.optString("signature",""),TALLY_SIGNATURE_WEIGHT,58));
                row.setContentDescription("টাকার তথ্য সম্পাদনা বা মুছতে চাপ দিন");
                row.setOnClickListener(view->showEntryMenu(row,personId,entry));
                addTallyTableRow(table,row);
            }
        }

        TextView total=label(formatGrandTotal(sumEntries(entries)),14,Color.BLACK,true);
        total.setIncludeFontPadding(false);
        total.setSingleLine(true);
        LinearLayout.LayoutParams footerParams=new LinearLayout.LayoutParams(-1,-2);
        footerParams.topMargin=0;
        ledger.addView(total,footerParams);
        alignGrandTotalAmountToFirstCell(table,total,firstAmountCell);
    }

    void confirmDeleteEntry(String personId,JSONObject entry) {
        new AlertDialog.Builder(this).setTitle("এই টাকা জমার তথ্য মুছবেন?")
            .setMessage("তারিখ: "+bn(entry.optString("date"))+"\nপরিমাণ: "+money(parseMoney(entry.optString("amount"))))
            .setNegativeButton("বাতিল",null)
            .setPositiveButton("মুছুন",(dialog,which)->{
                JSONObject person=findPerson(personId);
                if(person==null)return;
                JSONArray old=person.optJSONArray("entries");
                JSONArray updated=new JSONArray();
                if(old!=null)for(int i=0;i<old.length();i++) {
                    JSONObject item=old.optJSONObject(i);
                    if(item!=null&&!entry.optString("id").equals(item.optString("id")))updated.put(item);
                }
                put(person,"entries",updated);
                if(!saveDatabase())toast("তথ্য মোছা সেভ হয়নি");
                showPerson(personId);
            }).show();
    }

    void showEntryDialog(String personId,JSONObject existing) {
        if(storageBlocked){toast("টালি তথ্য সেভ করা যাচ্ছে না");return;}
        JSONObject person=findPerson(personId);
        if(person==null){toast("নামটি পাওয়া যায়নি");return;}
        LinearLayout panel=vertical();
        panel.setPadding(dp(8),dp(4),dp(8),dp(4));
        String initialDate=existing==null?new SimpleDateFormat("dd/MM/yyyy",Locale.US).format(new Date()):existing.optString("date");
        final String[] selectedDate={initialDate};
        Button date=makeButton("📅  "+bn(initialDate)+" — তারিখ নির্বাচন",()->{});
        date.setOnClickListener(view->chooseDate(selectedDate,date));
        date.setTextColor(INK);
        date.setBackground(rounded(0xffe5eef0,8));
        EditText amount=input(existing==null?"":existing.optString("amount"),"টাকার পরিমাণ লিখুন",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL,20);
        panel.addView(label("১. তারিখ",14,INK,true));
        panel.addView(date,new LinearLayout.LayoutParams(-1,dp(48)));
        panel.addView(label("২. কত টাকা জমা হয়েছে?",14,INK,true));
        panel.addView(amount);

        TextView signatureHeading=label("৩. এই টাকার জন্য ডিজিটাল স্বাক্ষর",14,INK,true);
        TextView signatureHint=label(existing==null
            ?"প্রতিটি নতুন টাকার এন্ট্রির জন্য আলাদা স্বাক্ষর দিন।"
            :"টাকার পরিমাণ পরিবর্তন করলে নতুন স্বাক্ষর দিতে হবে।",12,MUTED,false);
        SignaturePad signaturePad=new SignaturePad(this);
        LinearLayout signatureBox=vertical();
        signatureBox.setPadding(dp(4),dp(4),dp(4),dp(4));
        signatureBox.setBackground(rounded(0xfffafafa,8));
        signatureBox.addView(signatureHeading);
        signatureBox.addView(signatureHint);
        signatureBox.addView(signaturePad,new LinearLayout.LayoutParams(-1,dp(100)));
        LinearLayout clearRow=horizontal();
        addButton(clearRow,"স্বাক্ষর মুছুন",signaturePad::clear);
        signatureBox.addView(clearRow);
        LinearLayout.LayoutParams signatureParams=new LinearLayout.LayoutParams(-1,-2);
        signatureParams.topMargin=dp(8);
        panel.addView(signatureBox,signatureParams);
        if(existing!=null)signatureBox.setVisibility(View.GONE);
        amount.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {}
            public void afterTextChanged(Editable value) {
                if(existing==null)return;
                boolean changed=parseMoney(value.toString()).compareTo(parseMoney(existing.optString("amount")))!=0;
                signatureBox.setVisibility(changed?View.VISIBLE:View.GONE);
            }
        });

        AlertDialog dialog=new AlertDialog.Builder(this)
            .setTitle(existing==null?"নতুন টাকা যোগ করুন":"টাকার তথ্য সম্পাদনা")
            .setView(panel).setNegativeButton("বাতিল",null)
            .setPositiveButton("সেভ করুন",null).create();
        dialog.setOnShowListener(ignored->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view->{
            String normalized=normalizeDigits(amount.getText().toString()).trim();
            BigDecimal parsed=parseMoney(normalized);
            if(parsed.signum()<=0){amount.setError("সঠিক টাকার পরিমাণ লিখুন");return;}
            boolean amountChanged=existing==null||parsed.compareTo(parseMoney(existing.optString("amount")))!=0;
            String newSignature=null;
            if(amountChanged) {
                if(!signaturePad.hasInk()){toast("এই টাকার জন্য ডিজিটাল স্বাক্ষর দিন");return;}
                newSignature=signaturePad.signatureBase64();
                if(newSignature.isEmpty()){toast("স্বাক্ষর সংরক্ষণ করা যায়নি");return;}
            }
            JSONObject target=existing==null?new JSONObject():existing;
            if(existing==null)put(target,"id",UUID.randomUUID().toString());
            put(target,"date",selectedDate[0]);
            put(target,"amount",parsed.stripTrailingZeros().toPlainString());
            put(target,"updated",System.currentTimeMillis());
            if(amountChanged)put(target,"signature",newSignature);
            if(existing==null) {
                JSONArray list=person.optJSONArray("entries");
                if(list==null){list=new JSONArray();put(person,"entries",list);}
                list.put(target);
                put(target,"created",System.currentTimeMillis());
            }
            if(!saveDatabase()){toast("টাকার হিসাব সেভ হয়নি");return;}
            dialog.dismiss();
            showPerson(personId);
        }));
        dialog.show();
        applyDialogFont(dialog);
    }

    // Date picker helper is intentionally shared by the entry form only.
    void chooseDate(String[] selectedDate,Button button) {
        Calendar calendar=Calendar.getInstance();
        try {
            SimpleDateFormat parser=new SimpleDateFormat("dd/MM/yyyy",Locale.US);
            parser.setLenient(false);
            String raw=normalizeDigits(selectedDate[0]);
            ParsePosition position=new ParsePosition(0);
            Date parsed=parser.parse(raw,position);
            if(parsed!=null&&position.getIndex()==raw.length())calendar.setTime(parsed);
        } catch(Exception ignored) {}
        DatePickerDialog picker=new DatePickerDialog(this,(view,year,month,day)->{
            selectedDate[0]=String.format(Locale.US,"%02d/%02d/%04d",day,month+1,year);
            button.setText("📅  "+bn(selectedDate[0])+" — তারিখ নির্বাচন");
        },calendar.get(Calendar.YEAR),calendar.get(Calendar.MONTH),calendar.get(Calendar.DAY_OF_MONTH));
        picker.setTitle("তারিখ নির্বাচন করুন");
        picker.show();
        applyDialogFont(picker);
    }

    void applyDialogFont(AlertDialog dialog) {
        if(dialog.getWindow()!=null)applyFont(dialog.getWindow().getDecorView());
    }

    void applyDialogFont(DatePickerDialog dialog) {
        if(dialog.getWindow()!=null)applyFont(dialog.getWindow().getDecorView());
    }

    void applyFont(View view) {
        if(view instanceof TextView)((TextView)view).setTypeface(font);
        if(view instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)applyFont(group.getChildAt(i));
        }
    }

    Bitmap decodeSignature(String encoded) {
        if(encoded==null||encoded.isEmpty())return null;
        try {
            byte[] bytes=Base64.decode(encoded,Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes,0,bytes.length);
        } catch(Exception e) {
            Log.e("TallyActivity","Signature could not be decoded",e);
            return null;
        }
    }

    File pdfDirectory() {
        File directory=new File(getCacheDir(),"memos");
        if(!directory.exists())directory.mkdirs();
        return directory;
    }

    File makePdf(String onlyPersonId) throws Exception {
        JSONArray all=people();
        ArrayList<JSONObject> selected=new ArrayList<>();
        for(int i=0;i<all.length();i++) {
            JSONObject person=all.optJSONObject(i);
            if(person!=null&&(onlyPersonId==null||onlyPersonId.equals(person.optString("id"))))selected.add(person);
        }
        PdfDocument pdf=new PdfDocument();
        int pageNumber=0;
        PdfDocument.Page currentPage=null;
        Canvas canvas=null;
        int currentY=TALLY_PDF_FIRST_NAME_Y;
        boolean pageHasPerson=false;
        try {
            if(selected.isEmpty()) {
                pageNumber++;
                PdfDocument.Page emptyPage=startTallyPdfPage(pdf,pageNumber);
                Canvas emptyCanvas=emptyPage.getCanvas();
                drawPdfCenteredText(emptyCanvas,"টালি হিসাব",TALLY_PDF_WIDTH/2f,70,28,Color.BLACK,true);
                drawPdfCenteredText(emptyCanvas,"এখনো কোনো নাম যোগ করা হয়নি",TALLY_PDF_WIDTH/2f,180,20,Color.BLACK,false);
                finishTallyPdfPage(pdf,emptyPage,pageNumber);
            }

            final int rowsPerPage=pdfPersonRowsPerPage();
            for(JSONObject person:selected) {
                JSONArray entries=person.optJSONArray("entries");
                int count=entries==null?0:entries.length();
                JSONObject firstEntry=count==0?null:entries.optJSONObject(0);
                String firstAmountText=firstEntry==null?"—":moneySuffix(parseMoney(firstEntry.optString("amount")));
                BigDecimal personTotal=sumEntries(entries);

                // A long ledger starts on a fresh page, then repeats the person's name on each continuation page.
                if(count>rowsPerPage&&pageHasPerson) {
                    finishTallyPdfPage(pdf,currentPage,pageNumber);
                    currentPage=null;
                    canvas=null;
                    currentY=TALLY_PDF_FIRST_NAME_Y;
                    pageHasPerson=false;
                }

                if(count<=rowsPerPage) {
                    // Keep the person's name, village and complete table together when the remaining page is too short.
                    if(pageHasPerson&&!pdfPersonBlockFits(currentY,count)) {
                        finishTallyPdfPage(pdf,currentPage,pageNumber);
                        currentPage=null;
                        canvas=null;
                        currentY=TALLY_PDF_FIRST_NAME_Y;
                        pageHasPerson=false;
                    }
                    if(currentPage==null) {
                        pageNumber++;
                        currentPage=startTallyPdfPage(pdf,pageNumber);
                        canvas=currentPage.getCanvas();
                        currentY=TALLY_PDF_FIRST_NAME_Y;
                    }
                    int footerBaseline=pdfPersonFooterBaseline(currentY,count);
                    drawPdfPersonBlock(canvas,person,entries,0,count,currentY,true,personTotal,firstAmountText);
                    currentY=pdfPersonNextTop(footerBaseline);
                    pageHasPerson=true;
                } else {
                    int start=0;
                    while(start<count) {
                        if(currentPage==null) {
                            pageNumber++;
                            currentPage=startTallyPdfPage(pdf,pageNumber);
                            canvas=currentPage.getCanvas();
                            currentY=TALLY_PDF_FIRST_NAME_Y;
                            pageHasPerson=false;
                        }
                        int end=Math.min(count,start+rowsPerPage);
                        int chunkRows=end-start;
                        boolean finalChunk=end==count;
                        int footerBaseline=pdfPersonFooterBaseline(currentY,chunkRows);
                        drawPdfPersonBlock(canvas,person,entries,start,end,currentY,finalChunk,personTotal,firstAmountText);
                        if(finalChunk) {
                            currentY=pdfPersonNextTop(footerBaseline);
                            pageHasPerson=true;
                        } else {
                            finishTallyPdfPage(pdf,currentPage,pageNumber);
                            currentPage=null;
                            canvas=null;
                            currentY=TALLY_PDF_FIRST_NAME_Y;
                            pageHasPerson=false;
                        }
                        start=end;
                    }
                }
            }

            if(currentPage!=null)finishTallyPdfPage(pdf,currentPage,pageNumber);
            File output=new File(pdfDirectory(),"memo-tally-"+UUID.randomUUID()+".pdf");
            try(FileOutputStream stream=new FileOutputStream(output)){pdf.writeTo(stream);}
            return output;
        } finally {
            pdf.close();
        }
    }

    PdfDocument.Page startTallyPdfPage(PdfDocument pdf,int pageNumber) {
        PdfDocument.Page page=pdf.startPage(new PdfDocument.PageInfo.Builder(
                TALLY_PDF_WIDTH,TALLY_PDF_HEIGHT,pageNumber).create());
        page.getCanvas().drawColor(Color.WHITE);
        return page;
    }

    void finishTallyPdfPage(PdfDocument pdf,PdfDocument.Page page,int pageNumber) {
        drawPdfText(page.getCanvas(),"পৃষ্ঠা "+pageNumber,TALLY_PDF_LEFT,827,11,Color.BLACK,false,false);
        pdf.finishPage(page);
    }

    void drawPdfPersonBlock(Canvas canvas,JSONObject person,JSONArray entries,int start,int end,int nameBaseline,
                            boolean finalChunk,BigDecimal personTotal,String firstAmountText) {
        drawPdfText(canvas,"নাম: "+person.optString("name"),TALLY_PDF_LEFT,nameBaseline,21,Color.BLACK,true,false);
        drawPdfText(canvas,"গ্রাম: "+person.optString("village"),TALLY_PDF_LEFT,nameBaseline+TALLY_PDF_VILLAGE_OFFSET,19,Color.BLACK,true,false);
        drawPdfTableHeader(canvas,nameBaseline+TALLY_PDF_TABLE_OFFSET);

        int y=nameBaseline+TALLY_PDF_ENTRY_OFFSET;
        for(int i=start;i<end;i++) {
            JSONObject entry=entries==null?null:entries.optJSONObject(i);
            if(entry!=null)drawPdfEntry(canvas,i+1,entry,y);
            y+=42;
        }
        int tableBottom;
        if(start==end) {
            drawPdfCenteredText(canvas,"এখনো টাকা যোগ করা হয়নি",TALLY_PDF_WIDTH/2f,
                    nameBaseline+TALLY_PDF_EMPTY_MESSAGE_OFFSET,17,Color.BLACK,false);
            tableBottom=nameBaseline+TALLY_PDF_EMPTY_BOTTOM_OFFSET;
        } else {
            tableBottom=y;
        }
        int footerBaseline=pdfFooterBaseline(tableBottom);
        if(finalChunk) {
            drawPdfGrandTotal(canvas,personTotal,footerBaseline,firstAmountText);
        } else {
            drawPdfCenteredText(canvas,"চলমান…",pdfMoneyColumnCenter(),footerBaseline,14,Color.BLACK,false);
        }
    }

    void drawPdfSignature(Canvas canvas,String encoded,float left,float top,float right,float bottom) {
        Bitmap bitmap=decodeSignature(encoded);
        if(bitmap==null)return;
        Paint signaturePaint=paint(Color.BLACK,1f);
        signaturePaint.setFilterBitmap(true);
        float scale=Math.min((right-left)/bitmap.getWidth(),(bottom-top)/bitmap.getHeight());
        float width=bitmap.getWidth()*scale;
        float height=bitmap.getHeight()*scale;
        float drawLeft=left+(right-left-width)/2f;
        float drawTop=top+(bottom-top-height)/2f;
        canvas.drawBitmap(bitmap,null,new RectF(drawLeft,drawTop,drawLeft+width,drawTop+height),signaturePaint);
        bitmap.recycle();
    }

    static int pdfFooterBaseline(int tableBottom) {
        return tableBottom+19;
    }

    static int pdfPersonFooterBaseline(int nameBaseline,int entryCount) {
        int tableBottom=entryCount<=0
                ?nameBaseline+TALLY_PDF_EMPTY_BOTTOM_OFFSET
                :nameBaseline+TALLY_PDF_ENTRY_OFFSET+entryCount*42;
        return pdfFooterBaseline(tableBottom);
    }

    static boolean pdfPersonBlockFits(int nameBaseline,int entryCount) {
        return pdfPersonFooterBaseline(nameBaseline,entryCount)<=TALLY_PDF_CONTENT_BOTTOM;
    }

    static int pdfPersonRowsPerPage() {
        return Math.max(1,(TALLY_PDF_CONTENT_BOTTOM-TALLY_PDF_FIRST_NAME_Y-133)/42);
    }

    static int pdfPersonNextTop(int footerBaseline) {
        return footerBaseline+TALLY_PDF_PERSON_GAP;
    }

    static float pdfMoneyColumnCenter() {
        return (TALLY_PDF_COL2+TALLY_PDF_COL3)/2f;
    }

    static float pdfGrandTotalAmountStart(float firstAmountWidth) {
        return pdfMoneyColumnCenter()-firstAmountWidth/2f;
    }

    void drawPdfGrandTotal(Canvas canvas,BigDecimal amount,float baseline,String firstAmountText) {
        String amountText=formatMoneyTaka(amount);
        String totalText="সর্বমোট: "+amountText;
        Paint firstAmountPaint=paint(Color.BLACK,1f);
        firstAmountPaint.setTextSize(16);
        firstAmountPaint.setTypeface(boldFont);
        float firstAmountWidth=firstAmountPaint.measureText(firstAmountText==null?"—":firstAmountText);
        float amountStart=pdfGrandTotalAmountStart(firstAmountWidth);

        Paint totalPaint=paint(Color.BLACK,1f);
        totalPaint.setTextSize(17);
        totalPaint.setTypeface(boldFont);
        totalPaint.setTextAlign(Paint.Align.LEFT);
        float labelWidth=totalPaint.measureText("সর্বমোট: ");
        canvas.drawText(totalText,amountStart-labelWidth,baseline,totalPaint);
    }

    void drawPdfCenteredText(Canvas canvas,String text,float x,float y,float size,int color,boolean bold) {
        Paint textPaint=paint(color,1f);
        textPaint.setTextSize(size);
        textPaint.setTypeface(bold?boldFont:font);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(text==null?"":text,x,y,textPaint);
    }

    Paint paint(int color,float width) {
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        paint.setStrokeWidth(width);
        return paint;
    }

    void drawPdfText(Canvas canvas,String text,float x,float y,float size,int color,boolean bold,boolean rightAligned) {
        Paint paint=paint(color,1f);
        paint.setTextSize(size);
        paint.setTypeface(bold?boldFont:font);
        paint.setTextAlign(rightAligned?Paint.Align.RIGHT:Paint.Align.LEFT);
        canvas.drawText(text==null?"":text,x,y,paint);
    }

    void drawPdfTableHeader(Canvas canvas,int y) {
        Paint line=paint(BORDER,0.9f);
        line.setStyle(Paint.Style.STROKE);
        canvas.drawRect(TALLY_PDF_LEFT,y,TALLY_PDF_RIGHT,y+40,line);
        canvas.drawLine(TALLY_PDF_COL1,y,TALLY_PDF_COL1,y+40,line);
        canvas.drawLine(TALLY_PDF_COL2,y,TALLY_PDF_COL2,y+40,line);
        canvas.drawLine(TALLY_PDF_COL3,y,TALLY_PDF_COL3,y+40,line);
        drawPdfCenteredText(canvas,"নং",(TALLY_PDF_LEFT+TALLY_PDF_COL1)/2f,y+27,17,Color.BLACK,true);
        drawPdfCenteredText(canvas,"তারিখ",(TALLY_PDF_COL1+TALLY_PDF_COL2)/2f,y+27,17,Color.BLACK,true);
        drawPdfCenteredText(canvas,"টাকা",(TALLY_PDF_COL2+TALLY_PDF_COL3)/2f,y+27,17,Color.BLACK,true);
        drawPdfCenteredText(canvas,"স্বাক্ষর",(TALLY_PDF_COL3+TALLY_PDF_RIGHT)/2f,y+27,17,Color.BLACK,true);
    }

    void drawPdfCenteredTextFit(Canvas canvas,String text,float x,float y,float maxWidth,float size,int color,boolean bold) {
        String value=text==null?"":text;
        Paint textPaint=paint(color,1f);
        textPaint.setTextSize(size);
        textPaint.setTypeface(bold?boldFont:font);
        float measured=textPaint.measureText(value);
        if(measured>maxWidth&&measured>0) {
            textPaint.setTextSize(size*maxWidth/measured);
        }
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(value,x,y,textPaint);
    }

    void drawPdfEntry(Canvas canvas,int serial,JSONObject entry,int y) {
        Paint line=paint(BORDER,0.9f);
        line.setStyle(Paint.Style.STROKE);
        canvas.drawRect(TALLY_PDF_LEFT,y,TALLY_PDF_RIGHT,y+42,line);
        canvas.drawLine(TALLY_PDF_COL1,y,TALLY_PDF_COL1,y+42,line);
        canvas.drawLine(TALLY_PDF_COL2,y,TALLY_PDF_COL2,y+42,line);
        canvas.drawLine(TALLY_PDF_COL3,y,TALLY_PDF_COL3,y+42,line);
        drawPdfCenteredText(canvas,bn(""+serial),(TALLY_PDF_LEFT+TALLY_PDF_COL1)/2f,y+28,16,Color.BLACK,false);
        drawPdfCenteredTextFit(canvas,bn(entry.optString("date")),(TALLY_PDF_COL1+TALLY_PDF_COL2)/2f,y+28,TALLY_PDF_COL2-TALLY_PDF_COL1-12,16,Color.BLACK,false);
        drawPdfCenteredText(canvas,moneySuffix(parseMoney(entry.optString("amount"))),(TALLY_PDF_COL2+TALLY_PDF_COL3)/2f,y+28,16,Color.BLACK,true);
        String signature=entry.optString("signature","");
        if(signature.isEmpty()) {
            drawPdfCenteredText(canvas,"—",(TALLY_PDF_COL3+TALLY_PDF_RIGHT)/2f,y+28,14,MUTED,false);
        } else {
            drawPdfSignature(canvas,signature,TALLY_PDF_COL3+6,y+5,TALLY_PDF_RIGHT-6,y+37);
        }
    }

    void sharePdf(String personId) {
        try {
            File file=makePdf(personId);
            Uri uri=Uri.parse("content://com.alimiacashmemo.ap2.png/"+file.getName());
            Intent intent=new Intent(Intent.ACTION_SEND);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM,uri);
            intent.setClipData(ClipData.newRawUri("টালি হিসাব PDF",uri));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent,"টালি হিসাব PDF শেয়ার"));
        } catch(ActivityNotFoundException e) {
            toast("PDF শেয়ার করার অ্যাপ পাওয়া যায়নি");
        } catch(Exception e) {
            Log.e("TallyActivity","PDF share failed",e);
            toast("PDF তৈরি বা শেয়ার করা যায়নি");
        }
    }

    void downloadPdf(String personId) {
        try {
            pendingPdf=makePdf(personId);
            Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_TITLE,"Tally-Hisab-"+new SimpleDateFormat("yyyyMMdd-HHmmss",Locale.US).format(new Date())+".pdf");
            startActivityForResult(intent,PDF_SAVE);
        } catch(ActivityNotFoundException e) {
            toast("PDF ডাউনলোড করার অ্যাপ পাওয়া যায়নি");
        } catch(Exception e) {
            Log.e("TallyActivity","PDF download preparation failed",e);
            toast("PDF তৈরি করা যায়নি");
        }
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode!=PDF_SAVE)return;
        if(resultCode==RESULT_OK&&data!=null&&data.getData()!=null&&pendingPdf!=null) {
            try(InputStream input=new FileInputStream(pendingPdf);
                OutputStream output=getContentResolver().openOutputStream(data.getData())) {
                if(output==null)throw new IllegalStateException("Cannot open destination");
                byte[] buffer=new byte[8192];
                int length;
                while((length=input.read(buffer))!=-1)output.write(buffer,0,length);
                output.flush();
                toast("টালি হিসাব PDF ডাউনলোড হয়েছে");
            } catch(Exception e) {
                Log.e("TallyActivity","PDF save failed",e);
                toast("PDF ডাউনলোড করা যায়নি");
            }
        }
        pendingPdf=null;
    }

    void toast(String message) {
        Toast.makeText(this,message,Toast.LENGTH_LONG).show();
    }

    static class SignaturePad extends View {
        final Path path=new Path();
        final Paint stroke=new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean hasInk=false;
        final int background=Color.WHITE;

        SignaturePad(Activity activity) {
            super(activity);
            setBackgroundColor(background);
            stroke.setColor(Color.BLACK);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(5f);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            setContentDescription("আঙুল দিয়ে ডিজিটাল স্বাক্ষর করার জায়গা");
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            canvas.drawPath(path,stroke);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            float x=event.getX(),y=event.getY();
            switch(event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    path.moveTo(x,y);
                    hasInk=true;
                    invalidate();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    path.lineTo(x,y);
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                    path.lineTo(x,y);
                    invalidate();
                    performClick();
                    return true;
                default:
                    return true;
            }
        }

        @Override public boolean performClick() {
            super.performClick();
            return true;
        }

        void clear() {
            path.reset();
            hasInk=false;
            invalidate();
        }

        boolean hasInk() {
            return hasInk;
        }

        String signatureBase64() {
            if(!hasInk||getWidth()<=0||getHeight()<=0)return "";
            Bitmap bitmap=Bitmap.createBitmap(SIGNATURE_WIDTH,SIGNATURE_HEIGHT,Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(bitmap);
            canvas.drawColor(Color.WHITE);
            canvas.save();
            canvas.scale(SIGNATURE_WIDTH/(float)getWidth(),SIGNATURE_HEIGHT/(float)getHeight());
            canvas.drawPath(path,stroke);
            canvas.restore();
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            boolean encoded=bitmap.compress(Bitmap.CompressFormat.PNG,100,bytes);
            bitmap.recycle();
            return encoded?Base64.encodeToString(bytes.toByteArray(),Base64.NO_WRAP):"";
        }
    }
}