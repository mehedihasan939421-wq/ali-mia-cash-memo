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
    static final int SIGNATURE_WIDTH=900, SIGNATURE_HEIGHT=260;

    Typeface font, boldFont;
    JSONObject database;
    LinearLayout root, peopleList;
    TextView grandTotalLabel, peopleCountLabel;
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

    String bn(String value) {
        StringBuilder out=new StringBuilder();
        for(char c:value.toCharArray()) out.append(c>='0'&&c<='9'?(char)('০'+c-'0'):c);
        return out.toString();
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

    String money(BigDecimal amount) {
        return "৳ "+bn(amount.stripTrailingZeros().toPlainString());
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

        grandTotalLabel=label("সর্বমোট জমা: "+money(sumPeople(people())),18,GREEN,true);
        grandTotalLabel.setPadding(dp(3),dp(10),dp(3),dp(2));
        controls.addView(grandTotalLabel);
        peopleCountLabel=label("মোট ব্যক্তি: "+bn(""+people().length())+" জন",13,MUTED,false);
        controls.addView(peopleCountLabel);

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
        if(grandTotalLabel!=null)grandTotalLabel.setText("সর্বমোট জমা: "+money(sumPeople(all)));
        if(peopleCountLabel!=null)peopleCountLabel.setText("মোট ব্যক্তি: "+bn(""+all.length())+" জন");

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
            LinearLayout item=vertical();
            item.setPadding(dp(12),dp(10),dp(12),dp(10));
            item.setBackground(rounded(Color.WHITE,12));
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
            params.bottomMargin=dp(9);
            peopleList.addView(item,params);

            LinearLayout titleRow=horizontal();
            TextView name=label(person.optString("name"),19,INK,true);
            titleRow.addView(name,new LinearLayout.LayoutParams(0,-2,1));
            TextView more=label("⋮",24,MUTED,true);
            more.setGravity(Gravity.CENTER);
            more.setContentDescription("এই ব্যক্তির অপশন");
            titleRow.addView(more,new LinearLayout.LayoutParams(dp(40),dp(38)));
            more.setOnClickListener(view->showPersonMenu(more,person));
            item.addView(titleRow);

            item.addView(label("গ্রাম: "+person.optString("village"),14,MUTED,false));
            item.addView(label("মোট জমা: "+money(sumEntries(person.optJSONArray("entries"))),17,GREEN,true));

            Button open=makeButton("হিসাব খুলুন",()->showPerson(person.optString("id")));
            open.setTextSize(16);
            LinearLayout.LayoutParams openParams=new LinearLayout.LayoutParams(-1,dp(48));
            openParams.topMargin=dp(7);
            item.addView(open,openParams);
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
            .setPositiveButton(existing==null?"পরের ধাপ":"সেভ করুন",null).create();
        dialog.setOnShowListener(ignored->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view->{
            String personName=name.getText().toString().trim();
            String personVillage=village.getText().toString().trim();
            if(personName.isEmpty()){name.setError("ব্যক্তির নাম লিখুন");return;}
            if(personVillage.isEmpty()){village.setError("গ্রামের নাম লিখুন");return;}
            String personId;
            if(existing==null) {
                JSONObject person=new JSONObject();
                personId=UUID.randomUUID().toString();
                put(person,"id",personId);
                put(person,"name",personName);
                put(person,"village",personVillage);
                put(person,"created",System.currentTimeMillis());
                put(person,"entries",new JSONArray());
                people().put(person);
            } else {
                personId=existing.optString("id");
                put(existing,"name",personName);
                put(existing,"village",personVillage);
            }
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

        LinearLayout summary=card();
        summary.addView(label(person.optString("name"),21,GREEN,true));
        summary.addView(label("গ্রাম: "+person.optString("village"),15,INK,false));
        summary.addView(label("মোট জমা: "+money(sumEntries(person.optJSONArray("entries"))),20,GREEN,true));

        Button addMoney=makeButton("+ টাকা যোগ করুন",()->showEntryDialog(personId,null));
        addMoney.setTextSize(17);
        LinearLayout.LayoutParams addParams=new LinearLayout.LayoutParams(-1,dp(54));
        addParams.topMargin=dp(9);
        summary.addView(addMoney,addParams);

        LinearLayout heading=card();
        heading.addView(label("টাকা জমার তালিকা",17,INK,true));
        JSONArray entries=person.optJSONArray("entries");
        if(entries==null||entries.length()==0) {
            LinearLayout empty=card();
            empty.addView(label("এখনো টাকা যোগ করা হয়নি।\nপ্রথম টাকা যোগ করতে উপরের সবুজ বাটন চাপুন।",15,MUTED,false));
            return;
        }
        ArrayList<JSONObject> ordered=new ArrayList<>();
        for(int i=0;i<entries.length();i++) {
            JSONObject entry=entries.optJSONObject(i);
            if(entry!=null)ordered.add(entry);
        }
        Collections.sort(ordered,(a,b)->Long.compare(b.optLong("created"),a.optLong("created")));
        for(JSONObject entry:ordered) {
            LinearLayout record=card();
            LinearLayout recordHeader=horizontal();
            TextView date=label("তারিখ: "+bn(entry.optString("date")),14,MUTED,false);
            recordHeader.addView(date,new LinearLayout.LayoutParams(0,-2,1));
            TextView more=label("⋮",23,MUTED,true);
            more.setGravity(Gravity.CENTER);
            more.setContentDescription("টাকার তথ্যের অপশন");
            recordHeader.addView(more,new LinearLayout.LayoutParams(dp(38),dp(34)));
            more.setOnClickListener(view->showEntryMenu(more,personId,entry));
            record.addView(recordHeader);
            record.addView(label(money(parseMoney(entry.optString("amount"))),20,GREEN,true));

            Bitmap signature=decodeSignature(entry.optString("signature"));
            if(signature!=null) {
                ImageView image=new ImageView(this);
                image.setImageBitmap(signature);
                image.setAdjustViewBounds(true);
                image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                image.setBackground(rounded(0xfffafafa,6));
                LinearLayout.LayoutParams imageParams=new LinearLayout.LayoutParams(-1,dp(48));
                imageParams.topMargin=dp(4);
                record.addView(image,imageParams);
            } else {
                record.addView(label("ডিজিটাল স্বাক্ষর নেই",12,0xffb32626,false));
            }
        }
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
        // Replace the temporary button reference below after constructing the date control.
        date.setOnClickListener(view->chooseDate(selectedDate,date));
        date.setTextColor(INK);
        date.setBackground(rounded(0xffe5eef0,8));
        EditText amount=input(existing==null?"":existing.optString("amount"),"টাকার পরিমাণ লিখুন",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL,20);
        SignaturePad signaturePad=new SignaturePad(this);
        TextView instruction=label(existing==null?"৩টি কাজ: তারিখ দেখুন, টাকা লিখুন, নিচে স্বাক্ষর করুন।":"টাকা/তারিখ পরিবর্তন করলে নতুন স্বাক্ষর দিন।",13,MUTED,false);
        panel.addView(label("১. তারিখ (আজকের তারিখ আগে থেকেই দেওয়া আছে)",14,INK,true));
        panel.addView(date,new LinearLayout.LayoutParams(-1,dp(48)));
        panel.addView(label("২. কত টাকা জমা হয়েছে?",14,INK,true));
        panel.addView(amount);
        panel.addView(instruction);
        panel.addView(label("৩. ডিজিটাল স্বাক্ষর",14,INK,true));
        LinearLayout signatureBox=vertical();
        signatureBox.setPadding(dp(4),dp(4),dp(4),dp(4));
        signatureBox.setBackground(rounded(0xfffafafa,8));
        signatureBox.addView(signaturePad,new LinearLayout.LayoutParams(-1,dp(112)));
        panel.addView(signatureBox,new LinearLayout.LayoutParams(-1,dp(120)));
        LinearLayout clearRow=horizontal();
        addButton(clearRow,"স্বাক্ষর মুছুন",signaturePad::clear);
        panel.addView(clearRow);
        AlertDialog dialog=new AlertDialog.Builder(this)
            .setTitle(existing==null?"টাকা যোগ করুন":"টাকার তথ্য সম্পাদনা")
            .setView(panel).setNegativeButton("বাতিল",null)
            .setPositiveButton("সেভ করুন",null).create();
        dialog.setOnShowListener(ignored->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view->{
            String normalized=normalizeDigits(amount.getText().toString()).trim();
            BigDecimal parsed=parseMoney(normalized);
            if(parsed.signum()<=0){amount.setError("সঠিক টাকার পরিমাণ লিখুন");return;}
            if(!signaturePad.hasInk()){toast("আঙুল দিয়ে স্বাক্ষর করুন");return;}
            String signature=signaturePad.signatureBase64();
            if(signature.isEmpty()){toast("স্বাক্ষর সংরক্ষণ করা যায়নি");return;}
            JSONObject target=existing==null?new JSONObject():existing;
            if(existing==null)put(target,"id",UUID.randomUUID().toString());
            put(target,"date",selectedDate[0]);
            put(target,"amount",parsed.stripTrailingZeros().toPlainString());
            put(target,"signature",signature);
            put(target,"updated",System.currentTimeMillis());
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
        int pageNumber=1;
        try {
            if(selected.isEmpty()) {
                PdfDocument.Page page=pdf.startPage(new PdfDocument.PageInfo.Builder(842,595,pageNumber++).create());
                Canvas canvas=page.getCanvas();
                canvas.drawColor(Color.WHITE);
                drawPdfText(canvas,"টালি হিসাব",421,55,28,GREEN,true,true);
                drawPdfText(canvas,"এখনো কোনো নাম যোগ করা হয়নি",421,180,22,INK,false,true);
                pdf.finishPage(page);
            }
            for(JSONObject person:selected) {
                JSONArray entries=person.optJSONArray("entries");
                int count=entries==null?0:entries.length();
                int chunks=Math.max(1,(count+7)/8);
                for(int chunk=0;chunk<chunks;chunk++) {
                    PdfDocument.Page page=pdf.startPage(new PdfDocument.PageInfo.Builder(842,595,pageNumber++).create());
                    Canvas canvas=page.getCanvas();
                    canvas.drawColor(Color.WHITE);
                    drawPdfText(canvas,"টালি হিসাব",421,36,26,GREEN,true,true);
                    drawPdfText(canvas,"নাম: "+person.optString("name")+"     গ্রাম: "+person.optString("village"),32,76,19,INK,true,false);
                    drawPdfText(canvas,"তারিখ: "+new SimpleDateFormat("dd/MM/yyyy",Locale.US).format(new Date()),810,76,13,MUTED,false,true);
                    drawPdfTableHeader(canvas,110);
                    int start=chunk*8;
                    int end=Math.min(count,start+8);
                    int y=142;
                    for(int i=start;i<end;i++) {
                        JSONObject entry=entries.optJSONObject(i);
                        if(entry==null)continue;
                        drawPdfEntry(canvas,i+1,entry,y);
                        y+=48;
                    }
                    if(count==0)drawPdfText(canvas,"এখনো টাকা যোগ করা হয়নি",421,190,17,MUTED,false,true);
                    if(chunk==chunks-1) {
                        drawPdfText(canvas,"এই ব্যক্তির সর্বমোট: "+money(sumEntries(entries)),810,565,20,GREEN,true,true);
                    } else {
                        drawPdfText(canvas,"চলমান…",810,565,13,MUTED,false,true);
                    }
                    drawPdfText(canvas,"পৃষ্ঠা "+pageNumber,32,565,11,MUTED,false,false);
                    pdf.finishPage(page);
                }
            }
            if(onlyPersonId==null) {
                BigDecimal grand=BigDecimal.ZERO;
                for(JSONObject person:selected)grand=grand.add(sumEntries(person.optJSONArray("entries")));
                int row=0;
                do {
                    PdfDocument.Page page=pdf.startPage(new PdfDocument.PageInfo.Builder(842,595,pageNumber++).create());
                    Canvas canvas=page.getCanvas();
                    canvas.drawColor(Color.WHITE);
                    drawPdfText(canvas,"সবার টালি হিসাবের সারসংক্ষেপ",421,45,25,GREEN,true,true);
                    drawPdfText(canvas,"নাম",50,95,16,INK,true,false);
                    drawPdfText(canvas,"গ্রাম",350,95,16,INK,true,false);
                    drawPdfText(canvas,"মোট টাকা",800,95,16,INK,true,true);
                    canvas.drawLine(32,105,810,105,paint(INK,1.2f));
                    int y=145;
                    int limit=Math.min(selected.size(),row+9);
                    for(;row<limit;row++) {
                        JSONObject person=selected.get(row);
                        drawPdfText(canvas,bn(""+(row+1))+". "+person.optString("name"),50,y,15,INK,false,false);
                        drawPdfText(canvas,person.optString("village"),350,y,15,INK,false,false);
                        drawPdfText(canvas,money(sumEntries(person.optJSONArray("entries"))),800,y,15,GREEN,true,true);
                        canvas.drawLine(32,y+10,810,y+10,paint(BORDER,0.8f));
                        y+=45;
                    }
                    if(row>=selected.size())drawPdfText(canvas,"সবার সর্বমোট: "+money(grand),800,555,20,GREEN,true,true);
                    drawPdfText(canvas,"পৃষ্ঠা "+pageNumber,32,565,11,MUTED,false,false);
                    pdf.finishPage(page);
                } while(row<selected.size());
            }
            File output=new File(pdfDirectory(),"memo-tally-"+UUID.randomUUID()+".pdf");
            try(FileOutputStream stream=new FileOutputStream(output)){pdf.writeTo(stream);}
            return output;
        } finally {
            pdf.close();
        }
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
        Paint fill=paint(0xffe5eef0,1f);
        canvas.drawRect(32,y,810,y+32,fill);
        Paint line=paint(BORDER,1f);
        line.setStyle(Paint.Style.STROKE);
        canvas.drawRect(32,y,810,y+32,line);
        drawPdfText(canvas,"ক্রমিক",44,y+22,14,INK,true,false);
        drawPdfText(canvas,"তারিখ",96,y+22,14,INK,true,false);
        drawPdfText(canvas,"টাকার পরিমাণ",290,y+22,14,INK,true,false);
        drawPdfText(canvas,"ডিজিটাল স্বাক্ষর",455,y+22,14,INK,true,false);
    }

    void drawPdfEntry(Canvas canvas,int serial,JSONObject entry,int y) {
        Paint line=paint(BORDER,0.8f);
        line.setStyle(Paint.Style.STROKE);
        canvas.drawRect(32,y,810,y+48,line);
        canvas.drawLine(88,y,88,y+48,line);
        canvas.drawLine(280,y,280,y+48,line);
        canvas.drawLine(440,y,440,y+48,line);
        drawPdfText(canvas,bn(""+serial),44,y+29,14,INK,false,false);
        drawPdfText(canvas,bn(entry.optString("date")),96,y+29,14,INK,false,false);
        drawPdfText(canvas,money(parseMoney(entry.optString("amount"))),290,y+29,15,INK,true,false);
        Bitmap signature=decodeSignature(entry.optString("signature"));
        if(signature!=null) {
            RectF destination=new RectF(450,y+5,795,y+43);
            Paint imagePaint=paint(Color.BLACK,1f);
            imagePaint.setFilterBitmap(true);
            canvas.drawBitmap(signature,null,destination,imagePaint);
            signature.recycle();
        } else {
            drawPdfText(canvas,"স্বাক্ষর নেই",455,y+29,13,0xffb32626,false,false);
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