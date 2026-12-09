package com.alimiacashmemo.app;
import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;

import android.net.Uri;
import android.text.*;
import android.util.AtomicFile;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    static final String SHOP="আলী মিয়া ইলেকট্রিক প্লাম্বার";
    static final int GREEN=0xff123d38, TEAL=0xff176a59, INK=0xff192b28, GOLD=0xffe7c88b, PAPER=0xfff1f5f3;
    static final int SAVE_PNG=41;
    JSONObject memo; LinearLayout root, rows; TextView total, due, status;
    File pendingPng; boolean loading=false, storageBlocked=false;
    String num(BigDecimal x){ return x.stripTrailingZeros().toPlainString(); }
    String bn(String s){ StringBuilder b=new StringBuilder(); for(char c:s.toCharArray()) b.append(c>='0'&&c<='9'?(char)('০'+c-'0'):c); return b.toString(); }
    BigDecimal amount(String s){try { StringBuilder b=new StringBuilder(); for(char c:s.trim().toCharArray()) b.append(c>='০'&&c<='৯'?(char)('0'+c-'০'):c); String v=b.toString(); if(!v.matches("[0-9]*(\\.[0-9]{0,2})?"))return BigDecimal.ZERO; BigDecimal n=new BigDecimal(v);return n.signum()<0?BigDecimal.ZERO:n;} catch(Exception e){return BigDecimal.ZERO;} }
    boolean validMoney(String s){StringBuilder b=new StringBuilder();for(char c:s.trim().toCharArray())b.append(c>='০'&&c<='৯'?(char)('0'+c-'০'):c);return b.toString().matches("[0-9]*(\\.[0-9]{0,2})?")&&!b.toString().equals(".");}
    int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    void put(JSONObject o,String k,Object v){try{o.put(k,v);}catch(JSONException e){throw new IllegalStateException(e);}}
    JSONArray items(){return memo.optJSONArray("items");}
    JSONObject item(){JSONObject o=new JSONObject();put(o,"description","");put(o,"quantity","");put(o,"amount","");return o;}
    File dir(){File d=new File(getFilesDir(),"memos");d.mkdirs();return d;}
    File memoFile(String id){return new File(dir(),id+".json");}
    JSONObject read(File f)throws Exception {return new JSONObject(new String(new AtomicFile(f).readFully(),java.nio.charset.StandardCharsets.UTF_8));}
    String id(){return memo.optString("id");}
    JSONObject fresh(){JSONObject m=new JSONObject();put(m,"id",UUID.randomUUID().toString());put(m,"date",new SimpleDateFormat("dd/MM/yyyy",Locale.US).format(new Date()));put(m,"customer","");put(m,"phone","");put(m,"paid","");put(m,"address",memo==null?"":memo.optString("address"));put(m,"shopPhone",memo==null?"":memo.optString("shopPhone"));JSONArray a=new JSONArray();a.put(item());a.put(item());put(m,"items",a);return m;}
    boolean save(){if(storageBlocked||memo==null)return false;AtomicFile file=new AtomicFile(memoFile(id()));FileOutputStream out=null;try{put(memo,"updated",System.currentTimeMillis());out=file.startWrite();out.write(memo.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));file.finishWrite(out);getPreferences(MODE_PRIVATE).edit().putString("active",id()).commit();if(status!=null)status.setText("✓ তথ্য সংরক্ষিত");return true;}catch(Exception e){if(out!=null)file.failWrite(out);if(status!=null)status.setText("সেভ হয়নি — আবার চেষ্টা করুন");return false;}}
    @Override public void onCreate(Bundle state){super.onCreate(state);String active=getPreferences(MODE_PRIVATE).getString("active","");if(active.matches("[a-f0-9-]{36}")){try{memo=read(memoFile(active));if(items()==null)throw new IOException("Missing rows");}catch(Exception e){storageBlocked=true;new AlertDialog.Builder(this).setTitle("মেমো পড়া যায়নি").setMessage("পুরোনো তথ্য সুরক্ষিত রাখতে নতুন করে লেখা বন্ধ রাখা হয়েছে। অ্যাপের ডেটা মুছবেন না।").setPositiveButton("বন্ধ করুন",(d,w)->finish()).setCancelable(false).show();return;}}else memo=fresh();if(state!=null){String pending=state.getString("pendingPng");if(pending!=null)pendingPng=new File(pending);}show();save();}
    @Override protected void onPause(){super.onPause();if(!loading&&memo!=null&&!storageBlocked)save();}
    @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);if(pendingPng!=null)state.putString("pendingPng",pendingPng.getAbsolutePath());}
    TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    TextView bold(String s,int size,int color){TextView t=label(s,size,color);t.setTypeface(null,Typeface.BOLD);return t;}
    LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    android.graphics.drawable.GradientDrawable bg(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    LinearLayout section(){LinearLayout l=vertical();l.setPadding(dp(12),dp(12),dp(12),dp(12));l.setBackground(bg(Color.WHITE,12));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);root.addView(l,p);return l;}
    void button(LinearLayout parent,String title,Runnable action){Button b=new Button(this);b.setText(title);b.setTextSize(13);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setBackground(bg(TEAL,8));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(48),1);p.setMargins(dp(3),dp(4),dp(3),dp(4));parent.addView(b,p);b.setOnClickListener(v->action.run());}
    interface Change{void apply(String s);}
    EditText edit(String value,String hint,int type,int max,Change change){EditText e=new EditText(this);e.setTextSize(14);e.setTextColor(INK);e.setHintTextColor(0xff667873);e.setHint(hint);e.setInputType(type);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});e.setText(value);e.setPadding(dp(6),dp(8),dp(6),dp(8));e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xffc6d8d0));e.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int c){if(!loading){change.apply(s.toString());if(type==decimal)e.setError(validMoney(s.toString())?null:"সঠিক টাকার পরিমাণ লিখুন");refreshTotals();save();}}public void afterTextChanged(Editable s){}});return e;}
    void field(LinearLayout l,String title,String key,int type,int max){l.addView(label(title,13,INK));l.addView(edit(memo.optString(key),title,type,max,s->put(memo,key,s)),new LinearLayout.LayoutParams(-1,-2));}
    int textType=InputType.TYPE_CLASS_TEXT, decimal=InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
    void show(){loading=true;status=null;total=null;due=null;ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(PAPER);root=vertical();root.setPadding(dp(10),dp(12),dp(10),dp(16));root.setFocusableInTouchMode(true);scroll.addView(root);setContentView(scroll);
        LinearLayout top=section();top.setBackground(bg(GREEN,12));TextView title=bold(SHOP,22,Color.WHITE);title.setGravity(Gravity.CENTER);top.addView(title);TextView sub=label("ক্যাশ মেমো",18,GOLD);sub.setGravity(Gravity.CENTER);top.addView(sub);LinearLayout nav=horizontal();root.addView(nav);button(nav,"নতুন মেমো",()->{if(save()){memo=fresh();show();save();}else toast("আগের মেমো সেভ হয়নি");});button(nav,"পুরোনো মেমো",this::history);LinearLayout designs=horizontal();root.addView(designs);button(designs,"মেমোর ডিজাইন নির্বাচন",this::pickDesign);
        LinearLayout shop=section();field(shop,"দোকানের ঠিকানা","address",textType,180);field(shop,"দোকানের মোবাইল নং","shopPhone",InputType.TYPE_CLASS_PHONE,30);
        LinearLayout customer=section();field(customer,"ক্রেতার নাম","customer",textType,120);field(customer,"মোবাইল নং","phone",InputType.TYPE_CLASS_PHONE,30);field(customer,"তারিখ","date",textType,30);
        LinearLayout products=section();products.addView(bold("পণ্যের বিবরণ",17,GREEN));rows=vertical();products.addView(rows);renderRows();LinearLayout add=horizontal();products.addView(add);button(add,"+ পণ্য যুক্ত করুন",()->{items().put(item());renderRows();refreshTotals();save();});
        LinearLayout sums=section();total=bold("",17,INK);sums.addView(total);field(sums,"জমা টাকা","paid",decimal,18);due=bold("",20,TEAL);sums.addView(due);status=label("",12,TEAL);sums.addView(status);LinearLayout actions=horizontal();root.addView(actions);button(actions,"সেভ করুন",()->toast(save()?"মেমো সেভ হয়েছে":"সেভ হয়নি"));button(actions,"PNG সেভ",()->export(false));button(actions,"PNG শেয়ার",()->export(true));loading=false;refreshTotals();root.requestFocus();}
    void cell(LinearLayout l,View v,float w){l.addView(v,new LinearLayout.LayoutParams(0,-2,w));}
    void renderRows(){rows.removeAllViews();LinearLayout h=horizontal();cell(h,bold("নং",12,GREEN),0.65f);cell(h,bold("পণ্যের বিবরণ",12,GREEN),2.4f);cell(h,bold("পরিমাণ",12,GREEN),1.05f);cell(h,bold("টাকা",12,GREEN),1.1f);cell(h,label("",12,INK),0.5f);rows.addView(h);
        for(int i=0;i<items().length();i++){final int index=i;JSONObject o=items().optJSONObject(i);LinearLayout r=horizontal();cell(r,label(bn(String.valueOf(i+1)),13,INK),0.65f);cell(r,edit(o.optString("description"),"পণ্য",textType|InputType.TYPE_TEXT_FLAG_MULTI_LINE,240,s->put(o,"description",s)),2.4f);cell(r,edit(o.optString("quantity"),"০",textType,24,s->put(o,"quantity",s)),1.05f);cell(r,edit(o.optString("amount"),"০",decimal,18,s->put(o,"amount",s)),1.1f);TextView remove=bold("×",22,0xffa13030);remove.setGravity(Gravity.CENTER);remove.setContentDescription("পণ্য সরান");cell(r,remove,0.5f);remove.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("এই পণ্যের সারি মুছবেন?").setNegativeButton("না",null).setPositiveButton("হ্যাঁ",(d,w)->{items().remove(index);if(items().length()==0)items().put(item());renderRows();refreshTotals();save();}).show());rows.addView(r);}}
    BigDecimal sum(){BigDecimal s=BigDecimal.ZERO;for(int i=0;i<items().length();i++)s=s.add(amount(items().optJSONObject(i).optString("amount")));return s;}
    BigDecimal paid(){return amount(memo.optString("paid"));}
    String balance(){BigDecimal d=sum().subtract(paid());return d.signum()<0?"ফেরত টাকা: ৳ "+bn(num(d.abs())):"মোট বাকি টাকা: ৳ "+bn(num(d));}
    boolean validTotals(){if(!validMoney(memo.optString("paid")))return false;for(int i=0;i<items().length();i++)if(!validMoney(items().optJSONObject(i).optString("amount")))return false;return true;}
    void refreshTotals(){if(total!=null)total.setText(validTotals()?"টাকার পরিমাণ: ৳ "+bn(num(sum())):"টাকার পরিমাণ সংশোধন করুন");if(due!=null)due.setText(validTotals()?balance():"হিসাব অসম্পূর্ণ");}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    void history(){if(!save()){toast("আগের মেমো সেভ হয়নি");return;}File[] fs=dir().listFiles((d,n)->n.matches("[a-f0-9-]{36}\\.json"));if(fs==null)return;ArrayList<JSONObject> list=new ArrayList<>();for(File f:fs)try{JSONObject m=read(f);if(m.optJSONArray("items")!=null)list.add(m);}catch(Exception e){toast("একটি মেমো পড়া যায়নি; ফাইল রাখা হয়েছে");}Collections.sort(list,(a,b)->Long.compare(b.optLong("updated"),a.optLong("updated")));if(list.isEmpty()){toast("কোনো মেমো নেই");return;}String[] names=new String[list.size()];for(int i=0;i<names.length;i++){JSONObject m=list.get(i);names[i]=m.optString("date")+" • "+(m.optString("customer").isEmpty()?"নাম নেই":m.optString("customer"));}new AlertDialog.Builder(this).setTitle("সংরক্ষিত মেমো").setItems(names,(d,w)->{memo=list.get(w);show();save();}).setNegativeButton("বন্ধ",null).show();}
    StaticLayout layout(String s,float size,int color,int width,boolean bold){TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG);p.setTextSize(size);p.setColor(color);p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));return StaticLayout.Builder.obtain(s,0,s.length(),p,width).setIncludePad(true).build();}
    void draw(Canvas c,StaticLayout l,float x,float y){c.save();c.translate(x,y);l.draw(c);c.restore();}
    int line(Canvas c,String s,float size,int color,int x,int y,int w,boolean bold){StaticLayout l=layout(s,size,color,w,bold);draw(c,l,x,y);return y+l.getHeight()+5;}
    StaticLayout aligned(String value,float size,int width,Layout.Alignment align){
        TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG);p.setTextSize(size);p.setColor(0xff252525);
        p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));
        return StaticLayout.Builder.obtain(value,0,value.length(),p,width).setAlignment(align).setIncludePad(true).build();
    }
    String dotted(String label,String value){return label+(value.trim().isEmpty()?"...............":": "+value);}
    static final int PICK_DESIGN=72;
    File designFile(){return new File(getFilesDir(),"memo-design.png");}
    void pickDesign(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("image/*");
        try{startActivityForResult(i,PICK_DESIGN);}catch(Exception e){toast("ছবি নির্বাচনের অ্যাপ পাওয়া যায়নি");}
    }
    void importDesign(Uri uri)throws Exception{
        BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;
        try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opt);}
        if(opt.outWidth<=0||opt.outHeight<=0||Math.abs(opt.outWidth/(double)opt.outHeight-0.75)>0.035)throw new IOException("Use the supplied 3:4 reference");
        opt.inJustDecodeBounds=false;opt.inSampleSize=1;
        while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>3000)opt.inSampleSize*=2;
        Bitmap image;
        try(InputStream in=getContentResolver().openInputStream(uri)){image=BitmapFactory.decodeStream(in,null,opt);}
        if(image==null)throw new IOException("Image decode failed");
        AtomicFile target=new AtomicFile(designFile());FileOutputStream out=null;
        try{out=target.startWrite();if(!image.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("PNG encode failed");target.finishWrite(out);out=null;}catch(Exception e){if(out!=null)target.failWrite(out);throw e;}finally{image.recycle();}
        toast("মেমোর ডিজাইন সংরক্ষিত হয়েছে");
    }
    void rect(Canvas c,float x,float y,float w,float h,int color){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);c.drawRect(x,y,x+w,y+h,p);}
    void round(Canvas c,float x,float y,float w,float h,float r,int color){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);c.drawRoundRect(x,y,x+w,y+h,r,r,p);}
    void border(Canvas c,float x,float y,float w,float h,float radius,int color){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.4f);c.drawRoundRect(x,y,x+w,y+h,radius,radius,p);}
    void gradient(Canvas c,float x,float y,float w,float h,int a,int b){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setShader(new LinearGradient(x,y,x+w,y+h,a,b,Shader.TileMode.CLAMP));c.drawRect(x,y,x+w,y+h,p);}
    void crop(Canvas c,Bitmap b,int x1,int y1,int x2,int y2,float dx,float dy,float dw,float dh){
        Rect src=new Rect(Math.round(x1*b.getWidth()/1056f),Math.round(y1*b.getHeight()/1408f),Math.round(x2*b.getWidth()/1056f),Math.round(y2*b.getHeight()/1408f));
        c.drawBitmap(b,src,new RectF(dx,dy,dx+dw,dy+dh),new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG));
    }
    StaticLayout colored(String str,float size,int color,int width,boolean bold,Layout.Alignment align){
        TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG);p.setTextSize(size);p.setColor(color);p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        return StaticLayout.Builder.obtain(str,0,str.length(),p,Math.max(1,width)).setAlignment(align).setIncludePad(true).build();
    }
    void fit(Canvas c,String str,float size,int color,int x,int y,int w,int h,boolean bold,Layout.Alignment align){
        StaticLayout l=colored(str,size,color,w,bold,align);
        while(l.getHeight()>h&&size>13){size-=1;l=colored(str,size,color,w,bold,align);}
        c.save();c.clipRect(x,y,x+w,y+h);draw(c,l,x,y+Math.max(0,(h-l.getHeight())/2f));c.restore();
    }
    File makePng()throws Exception{
        Bitmap reference=BitmapFactory.decodeFile(designFile().getAbsolutePath());if(reference==null)throw new IOException("Select reference image");
        final int W=1056, navy=0xff062866, blue=0xff0b4b9d, gold=0xffffd221, black=0xff101820, white=Color.WHITE;
        final int[] xs={21,118,568,690,1036};
        final int count=Math.max(10,items().length());if(count>500){reference.recycle();throw new IOException("Too many rows");}
        StaticLayout[][] cells=new StaticLayout[count][4];int[] rh=new int[count];int tableY=587,headH=66,tableBottom=tableY+headH;
        for(int i=0;i<count;i++){
            JSONObject o=items().optJSONObject(i);String desc=o==null?"":o.optString("description"),qty=o==null?"":o.optString("quantity"),raw=o==null?"":o.optString("amount");
            String[] v={bn(String.valueOf(i+1)),desc,qty,raw.trim().isEmpty()?"":bn(num(amount(raw)))};
            rh[i]=32;for(int j=0;j<4;j++){cells[i][j]=colored(v[j],23,black,xs[j+1]-xs[j]-14,false,j==1?Layout.Alignment.ALIGN_NORMAL:Layout.Alignment.ALIGN_CENTER);rh[i]=Math.max(rh[i],cells[i][j].getHeight()+5);}
            tableBottom+=rh[i];
        }
        final int footer=tableBottom+12, height=footer+435;
        if(height>24000){reference.recycle();throw new IOException("Image too long");}
        float scale=Math.min(1f,Math.min(12000f/height,(float)Math.sqrt(12000000d/(W*(double)height))));
        Bitmap bmp=Bitmap.createBitmap(Math.round(W*scale),Math.round(height*scale),Bitmap.Config.ARGB_8888);
        try{
            Canvas c=new Canvas(bmp);c.drawColor(0xfff8fcff);c.scale(scale,scale);
            // Preserve the reference's actual decorative header and product imagery.
            crop(c,reference,0,0,1056,350,0,0,W,350);
            // Cover only the original shop copy, then render this app's fields.
            gradient(c,186,90,687,83,navy,blue);
            gradient(c,249,174,558,55,navy,blue);
            gradient(c,203,230,645,39,navy,blue);
            round(c,202,271,359,51,25,gold);round(c,569,271,285,51,25,gold);
            fit(c,SHOP,51,white,190,90,680,82,true,Layout.Alignment.ALIGN_CENTER);
            fit(c,"ইলেকট্রিক ও প্লাম্বিং সামগ্রী",31,white,251,175,554,51,false,Layout.Alignment.ALIGN_CENTER);
            fit(c,"ঠিকানা: "+memo.optString("address"),23,black,212,273,340,47,true,Layout.Alignment.ALIGN_CENTER);
            fit(c,"মোবাইল: "+memo.optString("shopPhone"),23,black,577,273,268,47,true,Layout.Alignment.ALIGN_CENTER);
            crop(c,reference,0,350,1056,425,0,350,W,75);
            round(c,355,350,345,65,12,navy);
            fit(c,"ক্যাশ মেমো",52,white,357,350,342,65,true,Layout.Alignment.ALIGN_CENTER);
            round(c,30,425,280,47,14,navy);round(c,700,425,329,47,14,navy);
            round(c,177,428,129,41,9,white);round(c,846,428,178,41,9,white);
            fit(c,"মেমো নং :",26,white,38,425,134,47,true,Layout.Alignment.ALIGN_CENTER);
            fit(c,id().substring(0,8).toUpperCase(Locale.US),18,navy,182,429,119,38,true,Layout.Alignment.ALIGN_CENTER);
            fit(c,"তারিখ :",26,white,707,425,132,47,true,Layout.Alignment.ALIGN_CENTER);
            fit(c,memo.optString("date"),23,black,849,429,171,38,false,Layout.Alignment.ALIGN_CENTER);
            round(c,24,483,1008,90,13,white);border(c,24,483,1008,90,13,0xffa8bacb);
            fit(c,"ক্রেতার নাম : "+memo.optString("customer"),28,black,42,487,973,41,true,Layout.Alignment.ALIGN_NORMAL);
            fit(c,"মোবাইল নং : "+memo.optString("phone"),28,black,42,529,973,40,false,Layout.Alignment.ALIGN_NORMAL);
            round(c,21,tableY,1015,tableBottom-tableY,18,white);
            c.save();Path clip=new Path();clip.addRoundRect(new RectF(21,tableY,1036,tableBottom),18,18,Path.Direction.CW);c.clipPath(clip);
            gradient(c,21,tableY,1015,headH,blue,navy);
            String[] heads={"ক্রমিক\nনং","পণ্যের নাম ও বিবরণ","পরিমাণ","টাকা"};
            for(int j=0;j<4;j++)fit(c,heads[j],27,white,xs[j]+5,tableY+3,xs[j+1]-xs[j]-10,headH-6,true,Layout.Alignment.ALIGN_CENTER);
            int y=tableY+headH;for(int i=0;i<count;i++){
                rect(c,21,y,1015,rh[i],i%2==0?0xfff4faff:0xffa5d3f7);
                for(int j=0;j<4;j++)draw(c,cells[i][j],xs[j]+7,y+(rh[i]-cells[i][j].getHeight())/2f);
                y+=rh[i];
            }
            for(int j=1;j<4;j++)rect(c,xs[j]-1,tableY,2.3f,tableBottom-tableY,navy);
            c.restore();border(c,21,tableY,1015,tableBottom-tableY,18,navy);
            // Reference product artwork and medal shape, excluding its original wording.
            crop(c,reference,0,978,585,1248,0,footer,585,270);
            Paint medal=new Paint(Paint.ANTI_ALIAS_FLAG);medal.setColor(navy);c.drawCircle(499,footer+103,59,medal);
            fit(c,"⚡",51,gold,450,footer+55,98,96,true,Layout.Alignment.ALIGN_CENTER);
            BigDecimal rest=sum().subtract(paid());
            String[] names={"টাকার পরিমাণ","জমা টাকা",rest.signum()<0?"মোট টাকা (ফেরত)":"মোট টাকা"};
            String[] values={bn(num(sum())),bn(num(paid())),bn(num(rest.abs()))};
            int[] fills={navy,0xffd9f2b7,0xffffeda3};
            int sy=footer+8;
            round(c,591,sy,445,198,17,white);
            for(int i=0;i<3;i++){
                rect(c,593,sy+i*66,244,66,fills[i]);
                fit(c,names[i]+" =",28,i==0?white:black,599,sy+i*66,232,66,true,Layout.Alignment.ALIGN_CENTER);
                fit(c,values[i],29,black,842,sy+i*66,187,66,true,Layout.Alignment.ALIGN_CENTER);
                if(i>0)rect(c,593,sy+i*66,441,2,navy);
            }
            rect(c,837,sy,2,198,navy);border(c,591,sy,445,198,17,navy);
            fit(c,"................................",27,black,70,footer+274,300,33,false,Layout.Alignment.ALIGN_CENTER);
            fit(c,"ক্রেতার স্বাক্ষর",27,black,70,footer+307,300,43,true,Layout.Alignment.ALIGN_CENTER);
            fit(c,"................................",27,black,687,footer+274,300,33,false,Layout.Alignment.ALIGN_CENTER);
            fit(c,"বিক্রেতার স্বাক্ষর",27,black,687,footer+307,300,43,true,Layout.Alignment.ALIGN_CENTER);
            crop(c,reference,0,1320,1056,1408,0,footer+347,W,88);
            File d=new File(getCacheDir(),"memos");d.mkdirs();File f=new File(d,"memo-"+id()+"-"+UUID.randomUUID()+".png");
            try(FileOutputStream out=new FileOutputStream(f)){if(!bmp.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("PNG encoding failed");}return f;
        }finally{bmp.recycle();reference.recycle();}
    }
    void export(boolean share){if(!designFile().exists()){new AlertDialog.Builder(this).setTitle("মেমোর ডিজাইন নির্বাচন").setMessage("আপনার দেওয়া নীল-সোনালি মেমোর ছবিটি একবার গ্যালারি থেকে নির্বাচন করুন। এরপর সেটিই ব্যবহার হবে।").setPositiveButton("ছবি নির্বাচন",(d,w)->pickDesign()).setNegativeButton("বন্ধ",null).show();return;}if(!validTotals()){toast("টাকার ঘরগুলো সংশোধন করুন");return;}if(!save()){toast("সেভ হয়নি; PNG তৈরি বন্ধ");return;}try{File f=makePng();if(share){Uri u=Uri.parse("content://com.alimiacashmemo.app.png/"+f.getName());Intent i=new Intent(Intent.ACTION_SEND);i.setType("image/png");i.putExtra(Intent.EXTRA_STREAM,u);i.setClipData(ClipData.newRawUri("PNG",u));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"মেমো শেয়ার"));}else{if(Build.VERSION.SDK_INT>=29){saveGallery(f);return;}pendingPng=f;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("image/png");i.putExtra(Intent.EXTRA_TITLE,"Cash-Memo-"+id().substring(0,8)+".png");startActivityForResult(i,SAVE_PNG);}}catch(Exception e){toast("PNG তৈরি করা যায়নি। মেমোর দৈর্ঘ্য বা ফোনের স্টোরেজ পরীক্ষা করুন।");}}
    @android.annotation.TargetApi(29)
    void saveGallery(File f)throws Exception{
        ContentValues values=new ContentValues();values.put(android.provider.MediaStore.Images.Media.DISPLAY_NAME,"Cash-Memo-"+id().substring(0,8)+"-"+System.currentTimeMillis()+".png");values.put(android.provider.MediaStore.Images.Media.MIME_TYPE,"image/png");values.put(android.provider.MediaStore.Images.Media.RELATIVE_PATH,"Pictures/Ali Mia Cash Memo");values.put(android.provider.MediaStore.Images.Media.IS_PENDING,1);
        Uri u=getContentResolver().insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
        if(u==null)throw new IOException("Cannot create gallery entry");
        try{try(InputStream in=new FileInputStream(f);OutputStream out=getContentResolver().openOutputStream(u)){if(out==null)throw new IOException();byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}
        values.clear();values.put(android.provider.MediaStore.Images.Media.IS_PENDING,0);if(getContentResolver().update(u,values,null,null)==0)throw new IOException("Cannot publish image");toast("PNG গ্যালারিতে সেভ হয়েছে");
        }catch(Exception e){getContentResolver().delete(u,null,null);throw e;}
    }
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req==PICK_DESIGN){if(result==RESULT_OK&&data!=null&&data.getData()!=null)try{importDesign(data.getData());}catch(Exception e){toast("নমুনার ৩:৪ অনুপাতের ছবিটি নির্বাচন করুন");}return;}if(req==SAVE_PNG&&result==RESULT_OK&&data!=null&&pendingPng!=null){try(InputStream in=new FileInputStream(pendingPng);OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new IOException();byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);toast("PNG সেভ হয়েছে");}catch(Exception e){toast("PNG সেভ হয়নি");}}if(req==SAVE_PNG)pendingPng=null;}
}
