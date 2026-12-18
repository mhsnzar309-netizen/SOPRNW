package ice;
import android.app.*;
import android.content.*;
import android.net.VpnService;
import android.os.ParcelFileDescriptor;
import java.util.*;
import java.util.concurrent.*;
import java.io.*;
import java.net.*;
import java.nio.*;

public class Tunnel extends VpnService {
    static volatile Tunnel active;
    static volatile String message="";
    volatile ParcelFileDescriptor tun;
    FileOutputStream output;
    final Map<String,Flow> flows=new ConcurrentHashMap<>();
    final ExecutorService dns=Executors.newFixedThreadPool(4);
    Relay relay;
    public int onStartCommand(Intent i,int flags,int id){
        if(active!=null)return START_NOT_STICKY;
        try{
            NotificationManager manager=getSystemService(NotificationManager.class);
            manager.createNotificationChannel(new NotificationChannel("vpn","VPN",2));
            startForeground(7,new Notification.Builder(this,"vpn")
                .setSmallIcon(android.R.drawable.ic_lock_lock).setContentTitle("Frostline • IPv4 TCP")
                .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Mobile.class),PendingIntent.FLAG_IMMUTABLE))
                .build());
            relay=new Relay(i.getStringExtra("profile"));
            relay.start(true);
            Builder b=new Builder().setSession("Frostline").setBlocking(true).setMtu(1400)
                .addAddress("10.77.0.1",32).addRoute("0.0.0.0",0).addDnsServer("1.1.1.1");
            b.addDisallowedApplication(getPackageName());
            for(String app:i.getStringExtra("skip").split(","))if(!app.trim().isEmpty())b.addDisallowedApplication(app.trim());
            tun=b.establish();
            if(tun==null)throw new IOException();
            output=new FileOutputStream(tun.getFileDescriptor());
            active=this;
            message="";
            new Thread(this::loop).start();
        }catch(Exception e){message="خطا در پروفایل یا فهرست استثناها";stopSelf();}
        return START_NOT_STICKY;
    }
    public void onDestroy(){
        active=null;
        ParcelFileDescriptor fd=tun;
        tun=null;
        try{if(fd!=null)fd.close();}catch(Exception ignored){}
        if(relay!=null)relay.close();
        dns.shutdownNow();
        for(Flow f:flows.values())f.stop();
        super.onDestroy();
    }
    void loop(){
        try(FileInputStream input=new FileInputStream(tun.getFileDescriptor())){
            byte[] data=new byte[65536];
            while(tun!=null){
                int n=input.read(data);
                if(n<0)break;
                if(n<28 || data[0]!=0x45)continue;
                ByteBuffer p=ByteBuffer.wrap(data,0,n);
                if((p.getShort(6)&0x3fff)!=0)continue;
                int ip=p.getInt(16),src=p.getInt(12),port=p.getInt(20);
                if(data[9]==17 && (port&65535)==53 && n>28){
                    byte[] q=Arrays.copyOfRange(data,28,n);
                    if(((ThreadPoolExecutor)dns).getQueue().size()<64)dns.execute(()->query(ip,src,port,q));
                }
                if(data[9]!=6 || n<40)continue;
                int off=20+((data[32]&240)>>2);
                if(off<40 || off>n)continue;
                String key=ip+"/"+port;
                Flow f=flows.get(key);
                if(f==null && (data[33]&2)!=0 && flows.size()<64){
                    f=new Flow(ip,src,port,key,p.getInt(24)+1);
                    flows.put(key,f);
                    new Thread(f).start();
                }else if(f!=null)f.accept(p.getInt(24),p.getInt(28),data[33],Arrays.copyOfRange(data,off,n));
            }
        }catch(Exception ignored){}finally{stopSelf();}
    }
    // DNS travels through the same encrypted TCP transport.
    void query(int ip,int src,int port,byte[] q){
        Socket s=new Socket();
        try{
            Pipe pipe=open(s,ip,53);
            pipe.send(ByteBuffer.allocate(2+q.length).putShort((short)q.length).put(q).array());
            ByteArrayOutputStream buf=new ByteArrayOutputStream();
            int size=65536;
            while(buf.size()<size+2){
                buf.write(pipe.next());
                if(buf.size()>=2)size=ByteBuffer.wrap(buf.toByteArray()).getShort()&65535;
            }
            if(size<=1372)emit(ip,src,port,0,0,0,Arrays.copyOfRange(buf.toByteArray(),2,size+2));
        }catch(Exception ignored){}finally{release(s);}
    }
    void release(Socket s){
        try{s.close();}catch(IOException ignored){}
        synchronized(relay){relay.sockets.remove(s);}
    }
    Pipe open(Socket s,int ip,int port)throws Exception{
        if(!relay.track(s))throw new IOException();
        return new Pipe(relay,s,ByteBuffer.allocate(7).put((byte)1).putInt(ip).putShort((short)port).array());
    }
    class Flow implements Runnable {
        final int ip,src,port;
        final String key;
        int recv,seq=relay.random.nextInt(),expected;
        boolean pending,ready;
        Socket socket=new Socket();
        BlockingQueue<byte[]> queue=new ArrayBlockingQueue<>(64);
        Flow(int i,int s,int p,String k,int r){ip=i;src=s;port=p;key=k;recv=r;}
        void stop(){
            flows.remove(key,this);
            release(socket);
            synchronized(this){notifyAll();}
        }
        synchronized void accept(int sn,int ack,int flags,byte[] data){
            if((flags&4)!=0){stop();return;}
            if(!ready)return;
            if((flags&16)!=0 && pending && ack==expected){
                seq=ack;pending=false;notifyAll();
            }
            if(sn==recv){
                if(data.length>0 && queue.offer(data))recv+=data.length;
                if((flags&1)!=0 && recv==sn+data.length && queue.offer(new byte[0]))recv++;
            }
            if(data.length>0 || (flags&1)!=0)emit(ip,src,port,pending?expected:seq,recv,16,new byte[0]);
        }
        synchronized void push(int flags,byte[] data)throws Exception{
            expected=seq+Math.max(1,data.length);
            pending=true;
            ready=true;
            for(int i=0;i<6 && pending && !socket.isClosed();i++){
                emit(ip,src,port,seq,recv,flags,data);
                wait(500L<<i);
            }
            if(pending)throw new IOException();
        }
        public void run(){
            Thread writer=null;
            try{
                Pipe pipe=open(socket,ip,port&65535);
                push(18,new byte[0]);
                writer=new Thread(()->{
                    try{
                        while(true){
                            byte[] data=queue.take();
                            if(data.length==0){socket.shutdownOutput();return;}
                            pipe.send(data);
                        }
                    }catch(Exception e){stop();}
                });
                writer.start();
                for(;;){
                    byte[] data=pipe.next();
                    for(int j=0;j<data.length;j+=1300)
                        push(24,Arrays.copyOfRange(data,j,Math.min(j+1300,data.length)));
                }
            }catch(EOFException e){
                try{push(17,new byte[0]);}catch(Exception ignored){}
            }catch(Exception e){
                emit(ip,src,port,seq,recv,20,new byte[0]);
            }finally{
                if(writer!=null)writer.interrupt();
                stop();
            }
        }
    }
    static short checksum(ByteBuffer b,int i,int end,int sum){
        for(;i+1<end;i+=2)sum+=b.getShort(i)&65535;
        if(i<end)sum+=(b.get(i)&255)<<8;
        while(sum>65535)sum=(sum&65535)+(sum>>>16);
        return (short)~sum;
    }
    synchronized void emit(int ip,int src,int ports,int seq,int ack,int flags,byte[] data){
        int proto=flags==0?17:6;
        int size=(flags==0?8:20)+data.length;
        ByteBuffer b=ByteBuffer.allocate(size+20);
        b.putShort((short)0x4500).putShort((short)b.capacity()).putInt(0).put((byte)64)
         .put((byte)proto).putShort((short)0).putInt(ip).putInt(src);
        b.putShort(10,checksum(b,0,20,0));
        b.putInt(Integer.rotateLeft(ports,16));
        if(flags==0)b.putShort((short)size).putShort((short)0);
        else b.putInt(seq).putInt(ack).putShort((short)(0x5000|flags)).putShort((short)16384).putInt(0);
        b.put(data);
        short check=checksum(b,12,b.capacity(),proto+size);
        b.putShort(flags==0?26:36,flags==0 && check==0?(short)-1:check);
        try{if(tun!=null)output.write(b.array());}catch(IOException ignored){}
    }
}
