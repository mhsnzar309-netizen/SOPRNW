package ice;
import java.io.*;
import java.net.*;
import java.util.*;
import javax.net.ssl.*;
import static java.nio.charset.StandardCharsets.*;

public class Profiles {
    public static List<String> load(String text)throws Exception{
        if(text.startsWith("https://")){
            HttpsURLConnection c=(HttpsURLConnection)new URI(text).toURL().openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(10000);
            c.setReadTimeout(10000);
            try(InputStream in=c.getInputStream()){
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                byte[] b=new byte[8192];
                int n;
                while((n=in.read(b))!=-1){
                    bytes.write(b,0,n);
                    if(bytes.size()>1048576)throw new IOException();
                }
                text=bytes.toString("UTF-8");
            }finally{c.disconnect();}
        }
        if(!text.contains("://"))text=new String(Base64.getMimeDecoder().decode(text),UTF_8);
        List<String> list=new ArrayList<>();
        for(String line:text.split("\\s+")){
            try{new Relay(line).close();list.add(line);}catch(Exception ignored){}
        }
        if(list.isEmpty())throw new IOException();
        return list;
    }
    public static String latency(String line){
        try(Relay r=new Relay(line); Socket s=new Socket()){
            InetSocketAddress endpoint=new InetSocketAddress(r.host,r.port);
            long start=System.nanoTime();
            s.connect(endpoint,5000);
            return "TCP  ·  "+(System.nanoTime()-start)/1000000+" ms";
        }catch(Exception error){return "TCP  ·  Unreachable";}
    }
    public static String name(String line){
        URI u=URI.create(line);
        return u.getScheme()+" · "+u.getHost()+":"+u.getPort();
    }
}
