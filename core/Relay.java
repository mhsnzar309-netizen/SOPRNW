package ice;
import java.io.*;
import java.net.*;
import java.util.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import static java.nio.charset.StandardCharsets.*;

public final class Relay implements Closeable {
    final String host;
    final int port;
    final byte[] master;
    String sni,password;
    UUID uuid;
    final SecureRandom random = new SecureRandom();
    final Set<Socket> sockets = new HashSet<>();
    volatile ServerSocket server;
    volatile boolean stopped;
    public volatile String status = "Ready";
    public Relay(String link) throws Exception {
        URI uri = new URI(link.trim());
        if (uri.getHost()==null ||
            uri.getPort()<1 || uri.getPort()>65535 || uri.getUserInfo()==null) throw new IOException();
        host=uri.getHost();
        port=uri.getPort();
        String auth=uri.getUserInfo();
        if(auth.isEmpty())throw new IOException();
        if("vless".equals(uri.getScheme()) || "trojan".equals(uri.getScheme())){
            master=null;
            boolean tls="trojan".equals(uri.getScheme());
            sni=host;
            if(uri.getQuery()!=null)for(String pair:uri.getQuery().split("&")){
                if(pair.startsWith("sni="))sni=pair.substring(4);
                else if(pair.equals("security=tls"))tls=true;
                else if(!pair.matches("type=(tcp|raw)|encryption=none|flow=|headerType=none|allowInsecure=0|fp=.*"))
                    throw new IOException();
            }
            if(!tls || sni.isEmpty())throw new IOException();
            if("vless".equals(uri.getScheme()))uuid=UUID.fromString(auth);
            else password=auth;
            return;
        }
        if(!"ss".equals(uri.getScheme()) || uri.getQuery()!=null)throw new IOException();
        if (!auth.contains(":")) auth=new String(Base64.getUrlDecoder().decode(auth),UTF_8);
        String[] fields=auth.split(":",2);
        int size="aes-128-gcm".equals(fields[0])?16:"aes-256-gcm".equals(fields[0])?32:0;
        if(size==0 || fields.length!=2 || fields[1].isEmpty()) throw new IOException();
        master=new byte[size];
        MessageDigest hash=MessageDigest.getInstance("MD5");
        byte[] prev=new byte[0];
        for(int i=0;i<size;i+=16){
            hash.update(prev);
            prev=hash.digest(fields[1].getBytes(UTF_8));
            System.arraycopy(prev,0,master,i,16);
        }
    }
    // SIP004 derives independent keys for each direction.
    final class Frames {
        final SecretKeySpec key;
        final byte[] nonce=new byte[12];
        Frames(byte[] salt) throws Exception {
            Mac mac=Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(salt,"HmacSHA1"));
            mac.init(new SecretKeySpec(mac.doFinal(master),"HmacSHA1"));
            ByteArrayOutputStream output=new ByteArrayOutputStream();
            byte[] block=new byte[0];
            for(int i=1;output.size()<master.length;i++){
                mac.update(block);
                mac.update("ss-subkey".getBytes(US_ASCII));
                block=mac.doFinal(new byte[]{(byte)i});
                output.write(block);
            }
            key=new SecretKeySpec(Arrays.copyOf(output.toByteArray(),master.length),"AES");
        }
        byte[] crypt(int mode,byte[] bytes) throws Exception {
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode,key,new GCMParameterSpec(128,nonce));
            byte[] result=cipher.doFinal(bytes);
            for(int i=0;i<12 && ++nonce[i]==0;i++){}
            return result;
        }
        void send(OutputStream out,byte[] data) throws Exception {
            out.write(crypt(1,new byte[]{(byte)(data.length>>8),(byte)data.length}));
            out.write(crypt(1,data));
        }
        byte[] receive(DataInputStream in) throws Exception {
            byte[] len=crypt(2,read(in,18));
            int n=(len[0]&255)*256+(len[1]&255);
            if(n<1 || n>16383) throw new IOException();
            return crypt(2,read(in,n+16));
        }
    }
    static byte[] read(DataInputStream in,int n)throws IOException{
        byte[] data=new byte[n];
        in.readFully(data);
        return data;
    }
    synchronized boolean track(Socket socket)throws IOException{
        if(stopped || sockets.size()>=96){socket.close();return false;}
        return sockets.add(socket);
    }
    public synchronized void close(){
        stopped=true;
        try{if(server!=null)server.close();}catch(IOException ignored){}
        for(Socket s:sockets)try{s.close();}catch(IOException ignored){}
        sockets.clear();
    }
    public synchronized void start()throws IOException{
        if(stopped)throw new IOException();
        server=new ServerSocket(10808,16,InetAddress.getByName("127.0.0.1"));
        status="SOCKS5  ·  127.0.0.1:10808";
        new Thread(()->{
            try{
                while(!stopped){
                    Socket socket=server.accept();
                    if(track(socket))new Thread(()->serve(socket)).start();
                }
            }catch(IOException e){if(!stopped){status="Listener failed"; close();}}
        }).start();
    }
    void serve(Socket client){
        Socket remote=new Socket();
        try(Socket local=client;Socket upstream=remote){
            if(!track(remote))return;
            local.setSoTimeout(12000);
            DataInputStream in=new DataInputStream(local.getInputStream());
            OutputStream out=local.getOutputStream();
            if(in.readUnsignedByte()!=5)return;
            boolean ok=false;
            for(byte b:read(in,in.readUnsignedByte()))if(b==0)ok=true;
            out.write(new byte[]{5,(byte)(ok?0:255)});
            int request=in.readInt();
            if(!ok || request>>>8!=0x050100)return;
            // destination type is the fourth byte of the request
            int type=request & 255;
            ByteArrayOutputStream target=new ByteArrayOutputStream();
            target.write(type);
            int n=type==1?4:type==4?16:type==3?in.readUnsignedByte():0;
            if(n==0)return;
            if(type==3)target.write(n);
            target.write(read(in,n+2));
            Pipe pipe=new Pipe(this,remote,target.toByteArray());
            local.setSoTimeout(300000);
            out.write(new byte[]{5,0,0,1,0,0,0,0,0,0});
            new Thread(()->{
                try{
                    byte[] buf=new byte[16383];
                    int count;
                    while((count=in.read(buf))!=-1)pipe.send(Arrays.copyOf(buf,count));
                    remote.shutdownOutput();
                }catch(Exception e){try{remote.close();}catch(IOException ignored){}}
            }).start();
            while(true)out.write(pipe.next());
        }catch(EOFException ignored){}catch(Exception e){status="Stream failed  ·  :10808";}
        finally{synchronized(this){sockets.remove(client);sockets.remove(remote);}}
    }
}
