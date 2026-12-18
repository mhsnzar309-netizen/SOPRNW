package ice;
import android.app.Activity;
import android.graphics.*;
import android.content.Intent;
import android.net.VpnService;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;

public class Mobile extends Activity {
    Relay relay;
    int accent=0xff69e2ff, navy=0xff08162b;
    LinearLayout body;
    TextView state,title;
    Button power;
    EditText input,skip;
    CheckBox vpn;
    boolean pending;
    boolean running(){return relay!=null || Tunnel.active!=null || pending;}
    protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==10 && result==RESULT_OK)launch();
        else state.setText("مجوز VPN صادر نشد");
    }
    void launch(){
        pending=true;
        Tunnel.message="";
        startForegroundService(new Intent(this,Tunnel.class)
            .putExtra("profile",input.getText().toString()).putExtra("skip",skip.getText().toString()));
        state.setText("در حال راه‌اندازی");
        state.postDelayed(()->{pending=false;paint();},2500);
    }
    int dp(int size){return Math.round(size*getResources().getDisplayMetrics().density);}
    TextView label(String text,int size){
        TextView view=new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setGravity(Gravity.CENTER);
        view.setPadding(0,dp(12),0,dp(12));
        body.addView(view);
        return view;
    }
    Button theme;
    ScrollView scroll;
    GradientDrawable tile(int fill,int edge){
        GradientDrawable g=new GradientDrawable();
        g.setCornerRadius(dp(18));
        g.setColor(fill);
        g.setStroke(dp(1),edge);
        return g;
    }
    LinearLayout glass;
    Button load,check,exclude;
    // The two artwork regions in preview.png share the same 514 x 504 canvas.
    // Keep platform chrome and the sample status and controls outside this crop.
    class Hero extends FrameLayout {
        final Bitmap art=BitmapFactory.decodeResource(getResources(),com.soprnw.ice.R.drawable.aurora);
        final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        Hero(){super(Mobile.this);setWillNotDraw(false);}
        protected void onMeasure(int w,int h){
            int width=MeasureSpec.getSize(w),height=width*504/514;
            super.onMeasure(w,MeasureSpec.makeMeasureSpec(height,MeasureSpec.EXACTLY));
            power.measure(MeasureSpec.makeMeasureSpec(width*45/100,MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(width*45/100,MeasureSpec.EXACTLY));
        }
        protected void onLayout(boolean changed,int l,int t,int r,int b){
            super.onLayout(changed,l,t,r,b);
            int x=getWidth()*243/514,y=getHeight()*322/504,d=power.getMeasuredWidth()/2;
            power.layout(x-d,y-d,x+d,y+d);
        }
        protected void onDraw(Canvas c){
            int left=accent==0xff69e2ff?175:760;
            c.drawBitmap(art,new Rect(left,55,left+514,559),new Rect(0,0,getWidth(),getHeight()),ink);
            if(running() || power.isPressed()){
                ink.setStyle(Paint.Style.STROKE);
                ink.setStrokeWidth(dp(3));
                ink.setColor(pending?Color.WHITE:accent);
                c.drawCircle(getWidth()*243f/514,getHeight()*322f/504,getWidth()*.222f,ink);
                ink.setStyle(Paint.Style.FILL);
            }
        }
    }
    Hero hero;
    void paint(){
        boolean ice=accent==0xff69e2ff;
        int color=ice?0xff26edff:0xffff3658;
        int deep=ice?0xff063145:0xff420e22;
        scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xff030a15,deep,0xff040a12}));
        GradientDrawable panel=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{deep,0xef060f18,0xff08121c});
        panel.setCornerRadius(dp(24));
        panel.setStroke(dp(1),color&0x88ffffff);
        glass.setBackground(panel);
        GradientDrawable primary=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{ice?0xff77ffff:0xffff7886,color,ice?0xff00bcd6:0xffd60036});
        primary.setCornerRadius(dp(14));
        primary.setStroke(dp(1),0x88ffffff);
        load.setBackground(primary);
        load.setTextColor(ice?0xff001624:Color.WHITE);
        load.setTypeface(Typeface.DEFAULT_BOLD);
        load.setTextSize(17);
        state.setTextColor(Color.WHITE);
        state.setShadowLayer(dp(5),0,0,color);
        check.setTextColor(color);
        exclude.setTextColor(Color.WHITE);
        vpn.setButtonTintList(android.content.res.ColorStateList.valueOf(color));
        hero.invalidate();
        power.setContentDescription(running()?"قطع":"اتصال");
        theme.setContentDescription(ice?"تم قرمز":"تم یخی");
        input.setEnabled(!running());
        vpn.setEnabled(!running());
        load.setEnabled(!running());
        exclude.setEnabled(!running() && vpn.isChecked());
        exclude.setAlpha(exclude.isEnabled()?1f:.4f);
    }
    Button action(String name){
        Button b=new Button(this);
        b.setAllCaps(false);
        b.setText(name);
        b.setTextSize(14);
        b.setBackgroundResource(android.R.drawable.list_selector_background);
        b.setMinWidth(0);
        b.setPadding(0,0,0,0);
        return b;
    }
    public void onCreate(Bundle saved){
        super.onCreate(saved);
        Relay.binary=getApplicationInfo().nativeLibraryDir+"/libxray.so";
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        accent=getPreferences(0).getInt("accent",accent);
        scroll=new ScrollView(this);
        scroll.setBackgroundColor(navy);
        body=new LinearLayout(this);
        body.setOrientation(1);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.setFillViewport(true);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());
            return i;
        });
        scroll.addView(body);
        setContentView(scroll);
        hero=new Hero();
        body.addView(hero,-1,-2);
        power=action("");
        power.setBackground(null);
        power.setOnTouchListener((v,e)->{hero.postInvalidateOnAnimation();return false;});
        hero.addView(power);
        theme=action("");
        hero.addView(theme,new FrameLayout.LayoutParams(dp(72),dp(56),Gravity.RIGHT|Gravity.TOP));
        state=label("خاموش",17);
        state.setPadding(dp(6),0,dp(6),dp(12));
        glass=new LinearLayout(this);
        glass.setOrientation(1);
        glass.setPadding(dp(15),dp(14),dp(15),dp(6));
        LinearLayout.LayoutParams card=new LinearLayout.LayoutParams(-1,-2);
        card.setMargins(dp(12),0,dp(12),dp(16));
        body.addView(glass,card);
        input=new EditText(this);
        input.setHint("لینک سرور یا اشتراک HTTPS");
        input.setSingleLine();
        input.setInputType(129);
        input.setSaveEnabled(false);
        LinearLayout field=new LinearLayout(this);
        field.setBackground(tile(0x70030a14,0x557fb5ce));
        input.setBackground(null);
        input.setPadding(dp(12),0,dp(6),0);
        input.setTextSize(15);
        input.setHintTextColor(0xffc1cedc);
        field.addView(input,new LinearLayout.LayoutParams(0,dp(50),1));
        Button paste=action("▣");
        paste.setContentDescription("جای‌گذاری");
        paste.setTextSize(24);
        paste.setOnClickListener(v->{
            android.content.ClipboardManager cb=getSystemService(android.content.ClipboardManager.class);
            android.content.ClipData clip=cb.getPrimaryClip();
            if(!running() && clip!=null && clip.getItemCount()>0)input.setText(clip.getItemAt(0).getText());
        });
        field.addView(paste,dp(50),dp(50));
        glass.addView(field);
        load=action("انتخاب سرور     ‹");
        LinearLayout.LayoutParams btn=new LinearLayout.LayoutParams(-1,dp(52));
        btn.topMargin=dp(12);
        glass.addView(load,btn);
        load.setOnClickListener(v->{
            if(running())return;
            String text=input.getText().toString().trim();
            load.setEnabled(false);
            new Thread(()->{
                try{
                    java.util.List<String> links=Profiles.load(text);
                    String[] items=new String[links.size()];
                    for(int j=0;j<items.length;j++)items[j]=Profiles.name(links.get(j));
                    runOnUiThread(()->{
                        if(isDestroyed() || running())return;
                        new android.app.AlertDialog.Builder(this).setTitle("سرورهای سازگار • "+items.length)
                            .setItems(items,(d,k)->{input.setText(links.get(k));state.setText(items[k]);}).show();
                    });
                }catch(Exception e){runOnUiThread(()->state.setText("دریافت ناموفق یا بدون سرور سازگار"));}
                finally{runOnUiThread(()->load.setEnabled(true));}
            }).start();
        });
        check=action("");
        check.setText("سنجش تأخیر TCP");
        check.setOnClickListener(v->{
            if(running())return;
            String line=input.getText().toString();
            check.setEnabled(false);
            new Thread(()->{
                String result=Profiles.latency(line);
                runOnUiThread(()->{check.setEnabled(true);if(!running())check.setText(result);});
            }).start();
        });
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(check,new LinearLayout.LayoutParams(0,dp(50),1));
        vpn=new CheckBox(this);
        vpn.setText("VPN");
        row.addView(vpn);
        glass.addView(row);
        View divider=new View(this);
        divider.setBackgroundColor(0x447cb8d0);
        glass.addView(divider,-1,dp(1));
        skip=new EditText(this);
        skip.setHint("com.example.one,com.example.two");
        exclude=action("مدیریت استثناهای تونل");
        exclude.setOnClickListener(v->{
            EditText editor=new EditText(this);
            editor.setText(skip.getText());
            editor.setHint(skip.getHint());
            new android.app.AlertDialog.Builder(this).setTitle("نام بسته‌ها را با کاما جدا کنید")
                .setView(editor).setPositiveButton("ذخیره",(d,k)->skip.setText(editor.getText()))
                .setNegativeButton("لغو",null).show();
        });
        glass.addView(exclude,-1,dp(48));
        TextView info=label("",13);
        info.setPadding(0,0,0,dp(14));
        info.setTextColor(0xffb5c5d5);
        vpn.setOnCheckedChangeListener((v,on)->{
            paint();
            info.setText(on?"IPv4   •   TCP + DNS":"SOCKS5   •   127.0.0.1:10808");
        });
        vpn.setChecked(true);
        theme.setOnClickListener(v->{accent=accent==0xff69e2ff?0xffff6179:0xff69e2ff;getPreferences(0).edit().putInt("accent",accent).apply();paint();});
        power.setOnClickListener(v->{
            if(pending)return;
            if(Tunnel.active!=null){
                stopService(new Intent(this,Tunnel.class));
                state.setText("خاموش");
            }else if(relay!=null){
                relay.close();
                relay=null;
                state.setText("خاموش");
            }else try{
                Relay next=new Relay(input.getText().toString());
                if(vpn.isChecked()){
                    Intent ask=VpnService.prepare(this);
                    if(ask!=null)startActivityForResult(ask,10);
                    else launch();
                    return;
                }
                next.start();
                relay=next;
            }catch(Exception e){state.setText("لینک یا پورت ۱۰۸۰۸ را بررسی کنید");}
            paint();
        });
        paint();
        state.post(new Runnable(){
            public void run(){
                if(isDestroyed())return;
                Tunnel t=Tunnel.active;
                if(t!=null)state.setText("VPN • "+t.relay.status);
                else if(relay!=null)state.setText(relay.status+"  ·  :10808");
                else if(!Tunnel.message.isEmpty()){state.setText(Tunnel.message);Tunnel.message="";}
                else if(state.getText().toString().startsWith("VPN •"))state.setText("خاموش");
                if(input.isEnabled()==running())paint();
                state.postDelayed(this,500);
            }
        });
    }
    public void onDestroy(){
        if(relay!=null)relay.close();
        super.onDestroy();
    }
}
