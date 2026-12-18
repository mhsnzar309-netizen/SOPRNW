package ice;
import java.io.*;
import java.net.*;
import java.util.*;
import java.security.SecureRandom;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class Relay implements Closeable {
    public static String binary;
    final String host,out;
    final int port;
    final SecureRandom random=new SecureRandom();
    final Set<Socket> sockets=new HashSet<>();
    final String token=UUID.randomUUID().toString();
    int local;
    Process process;
    volatile String status="Ready";
    static String q(String s)throws IOException{
        if(s==null || s.matches("(?s).*\\p{Cntrl}.*"))throw new IOException();
        return "\""+s.replace("\\","\\\\").replace("\"","\\\"")+"\"";
    }
    public Relay(String line)throws Exception{
        URI u=new URI(line.trim());
        host=u.getHost();
        port=u.getPort();
        String auth=u.getUserInfo(),proto=u.getScheme();
        if(host==null || port<1 || port>65535 || auth==null || auth.isEmpty())throw new IOException();
        Map<String,String> opts=new HashMap<>();
        if(u.getRawQuery()!=null)for(String pair:u.getRawQuery().split("&")){
            String[] kv=pair.split("=",2);
            if(kv.length==2)opts.put(kv[0],URLDecoder.decode(kv[1].replace("+","%2B"),"UTF-8"));
        }
        String endpoint="\"address\":"+q(host)+",\"port\":"+port;
        String settings;
        if("ss".equals(proto)){
            if(opts.containsKey("plugin"))throw new IOException();
            proto="shadowsocks";
            if(!auth.contains(":"))auth=new String(Base64.getUrlDecoder().decode(auth),UTF_8);
            String[] a=auth.split(":",2);
            if(!a[0].matches("aes-(128|256)-gcm|chacha20-ietf-poly1305") || a[1].isEmpty())throw new IOException();
            settings="\"servers\":[{"+endpoint+",\"method\":"+q(a[0])+",\"password\":"+q(a[1])+"}]";
        }else if("vless".equals(proto)){
            settings="\"vnext\":[{"+endpoint+",\"users\":[{\"id\":"+q(UUID.fromString(auth).toString())+",\"encryption\":\"none\",\"flow\":"+q(opts.getOrDefault("flow",""))+"}]}]";
        }else if("trojan".equals(proto)){
            settings="\"servers\":[{"+endpoint+",\"password\":"+q(auth)+"}]";
        }else throw new IOException();
        String net=opts.getOrDefault("type","tcp"),security=opts.getOrDefault("security",proto.equals("trojan")?"tls":"none");
        if(!net.matches("tcp|raw|ws|grpc") || !security.matches("none|tls|reality") ||
            (security.equals("none")&&!proto.equals("shadowsocks")))throw new IOException();
        String stream="\"network\":"+q(net)+",\"security\":"+q(security);
        String identity="\"serverName\":"+q(opts.getOrDefault("sni",host))+",\"fingerprint\":"+q(opts.getOrDefault("fp","chrome"));
        if(security.equals("tls"))stream+=",\"tlsSettings\":{"+identity+"}";
        if(security.equals("reality"))stream+=",\"realitySettings\":{"+identity+",\"publicKey\":"+q(opts.get("pbk"))+",\"shortId\":"+q(opts.getOrDefault("sid",""))+"}";
        if(net.equals("ws"))stream+=",\"wsSettings\":{\"path\":"+q(opts.getOrDefault("path","/"))+",\"headers\":{\"Host\":"+q(opts.getOrDefault("host",host))+"}}";
        if(net.equals("grpc"))stream+=",\"grpcSettings\":{\"serviceName\":"+q(opts.getOrDefault("serviceName",""))+"}";
        out="{\"protocol\":"+q(proto)+",\"settings\":{"+settings+"},\"streamSettings\":{"+stream+"}}";
    }
    synchronized boolean track(Socket s)throws IOException{
        if(process==null || !process.isAlive() || sockets.size()>=96){s.close();return false;}
        return sockets.add(s);
    }
    public synchronized void close(){
        if(process!=null)process.destroy();
        for(Socket s:sockets)try{s.close();}catch(IOException ignored){}
        sockets.clear();
    }
    void start()throws IOException{start(false);}
    void start(boolean vpn)throws IOException{
        local=vpn?20000+random.nextInt(30000):10808;
        String auth=vpn?"\"auth\":\"password\",\"accounts\":[{\"user\":\"ice\",\"pass\":"+q(token)+"}]":"\"auth\":\"noauth\"";
        String config="{\"log\":{\"loglevel\":\"none\"},\"inbounds\":[{\"listen\":\"127.0.0.1\",\"port\":"+local+",\"protocol\":\"socks\",\"settings\":{"+auth+"}}],\"outbounds\":["+out+"]}";
        process=new ProcessBuilder(binary,"run","-c","stdin:").redirectErrorStream(true).start();
        try(OutputStream os=process.getOutputStream()){os.write(config.getBytes(UTF_8));}
        catch(IOException e){close();throw e;}
        status=vpn?"Xray":"SOCKS5 • 127.0.0.1:10808";
        new Thread(()->{
            try{while(process.getInputStream().read()!=-1){} }catch(IOException ignored){}
            status="Xray stopped";
        }).start();
    }
}
