package ice;
import android.app.Activity;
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
    void paint(){
        GradientDrawable disc=new GradientDrawable();
        disc.setShape(GradientDrawable.OVAL);
        disc.setStroke(dp(6),accent);
        disc.setColor(!running()?0xff142d47:accent);
        power.setBackground(disc);
        power.setTextColor(!running()?accent:navy);
        power.setText(!running()?"⏻":"■");
        title.setTextColor(accent);
        input.setEnabled(!running());
        vpn.setEnabled(!running());
        skip.setEnabled(!running());
        power.setContentDescription(running()?"قطع":"اتصال");
    }
    public void onCreate(Bundle saved){
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(navy);
        body=new LinearLayout(this);
        body.setOrientation(1);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(dp(28),dp(54),dp(28),dp(48));
        scroll.addView(body);
        setContentView(scroll);
        ImageView logo=new ImageView(this);
        logo.setImageResource(com.soprnw.ice.R.drawable.dragon);
        body.addView(logo,dp(88),dp(88));
        title=label("F R O S T L I N E",21);
        state=label("خاموش",16);
        power=new Button(this);
        power.setTextSize(52);
        body.addView(power,dp(154),dp(154));
        label("Shadowsocks   ·   VLESS   ·   Trojan",16);
        input=new EditText(this);
        input.setHint("Link  /  HTTPS subscription");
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
        Button theme=new Button(this);
        theme.setText("آبی یخی   /   قرمز");
        body.addView(theme);
        theme.setOnClickListener(v->{accent=accent==0xff69e2ff?0xffff6179:0xff69e2ff;paint();});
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
