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
    class Dial extends Button {
        Bitmap art=BitmapFactory.decodeResource(getResources(),com.soprnw.ice.R.drawable.aurora);
        Dial(){super(Mobile.this);setBackground(null);setStateListAnimator(null);}
        protected void onDraw(Canvas c){
            float r=getWidth()/2f;
            c.translate(r,getHeight()/2f);
            c.scale(r/100,r/100);
            Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
            if(accent!=0xff69e2ff)pen.setColorFilter(new ColorMatrixColorFilter(new float[]{
                0,0,1,0,0, 0,.26f,0,0,0, .7f,0,.2f,0,0, 0,0,0,1,0}));
            pen.setFilterBitmap(true);
            c.drawBitmap(art,null,new RectF(-100,-100,100,100),pen);
            pen.setColorFilter(null);
            pen.setShader(new RadialGradient(0,0,100,new int[]{0,0,navy},new float[]{0,.74f,1},Shader.TileMode.CLAMP));
            c.drawRect(-100,-100,100,100,pen);
            c.scale(.44f,.44f);
            pen.setShader(new RadialGradient(0,0,100,new int[]{accent,accent&0x44ffffff,navy},new float[]{0,.65f,1},Shader.TileMode.CLAMP));
            c.drawCircle(0,0,100,pen);
            pen.setShader(null);
            pen.setColor(accent);
            pen.setStrokeWidth(1);
            for(int i=0;i<60;i++){
                pen.setAlpha(i%5==0?220:90);
                c.drawLine(0,-89,0,i%5==0?-81:-85,pen);
                c.rotate(6);
            }
            pen.setColor(accent);
            c.drawCircle(0,0,74,pen);
            pen.setColor(running()||isPressed()?accent:0xff10243d);
            c.drawCircle(0,0,71,pen);
            pen.setStyle(Paint.Style.STROKE);
            pen.setStrokeCap(Paint.Cap.ROUND);
            pen.setStrokeWidth(6);
            pen.setColor(running()||isPressed()?navy:accent);
            c.drawArc(-27,-26,27,28,-52,284,false,pen);
            c.drawLine(0,-33,0,0,pen);
        }
    }
    void paint(){
        int glow=accent==0xff69e2ff?0xff113957:0xff491d36;
        scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{navy,navy,glow}));
        for(int i=0;i<body.getChildCount();i++){
            View v=body.getChildAt(i);
            if(v==power || v==vpn)continue;
            if(v instanceof Button || v instanceof EditText){
                TextView t=(TextView)v;
                boolean main=v instanceof Button && ((Button)v).getText().toString().startsWith("دریافت");
                t.setBackground(tile(main?accent:0xff122841,main?accent:0xff27415e));
                t.setTextColor(main?navy:0xffe6f4ff);
                t.setHintTextColor(0xff9cb4cd);
                t.setTextSize(15);
                t.setPadding(dp(14),dp(12),dp(14),dp(12));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
                lp.topMargin=dp(8);
                t.setLayoutParams(lp);
            }
        }
        theme.setText(accent==0xff69e2ff?"تم قرمز":"تم یخی");
        theme.setBackground(tile(glow,accent));
        theme.setTextColor(accent);
        vpn.setButtonTintList(android.content.res.ColorStateList.valueOf(accent));
        power.invalidate();
        title.setTextColor(accent);
        input.setEnabled(!running());
        vpn.setEnabled(!running());
        skip.setEnabled(!running());
        power.setContentDescription(running()?"قطع":"اتصال");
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
        body.setPadding(dp(28),dp(38),dp(28),dp(48));
        scroll.addView(body);
        setContentView(scroll);
        ImageView logo=new ImageView(this);
        logo.setImageResource(com.soprnw.ice.R.drawable.dragon);
        LinearLayout bar=new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        body.addView(bar,-1,-2);
        bar.addView(logo,dp(46),dp(46));
        title=new TextView(this);
        title.setText("  VPN SOPR");
        title.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD_ITALIC));
        title.setTextSize(18);
        bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        theme=new Button(this);
        bar.addView(theme);
        state=label("خاموش",18);
        power=new Dial();
        int diameter=Math.min(dp(344),getResources().getDisplayMetrics().widthPixels-dp(56));
        body.addView(power,diameter,diameter);
        label("Shadowsocks   ·   VLESS   ·   Trojan",16);
        input=new EditText(this);
        input.setHint("لینک سرور یا اشتراک HTTPS");
        input.setSingleLine();
        input.setInputType(129);
        input.setSaveEnabled(false);
        body.addView(input,-1,-2);
        Button load=new Button(this);
        load.setText("دریافت اشتراک و انتخاب سرور");
        body.addView(load);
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
        Button check=new Button(this);
        check.setText("سنجش تأخیر TCP");
        check.setOnClickListener(v->{
            if(running())return;
            String line=input.getText().toString();
            check.setEnabled(false);
            new Thread(()->{
                String result=Profiles.latency(line);
                runOnUiThread(()->{check.setEnabled(true);if(!running())state.setText(result);});
            }).start();
        });
        body.addView(check);
        vpn=new CheckBox(this);
        vpn.setText("VPN   ·   IPv4 TCP + DNS");
        vpn.setChecked(true);
        body.addView(vpn);
        skip=new EditText(this);
        skip.setHint("استثناها   com.example.one,com.example.two");
        skip.setSingleLine();
        body.addView(skip,-1,-2);
        TextView info=label("",14);
        vpn.setOnCheckedChangeListener((v,on)->{
            skip.setVisibility(on?0:8);
            info.setText(on?"UDP و IPv6 عبور نمی‌کنند":"SOCKS5   ·   127.0.0.1:10808");
        });
        vpn.setChecked(false);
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
