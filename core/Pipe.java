package ice;
import java.net.*;
import java.io.*;
import java.nio.*;
import java.util.*;
import javax.net.ssl.*;
import java.security.*;
import static java.nio.charset.StandardCharsets.*;

class Pipe {
    Relay relay;
    Relay.Frames tx,rx;
    byte[] salt;
    OutputStream out;
    DataInputStream in;
    boolean header;
    Pipe(Relay r,Socket s,byte[] addr)throws Exception{
        relay=r;
        s.connect(new InetSocketAddress(r.host,r.port),10000);
        s.setSoTimeout(15000);
        if(r.master!=null){
            in=new DataInputStream(s.getInputStream());
            out=s.getOutputStream();
            salt=new byte[r.master.length];
            r.random.nextBytes(salt);
            tx=r.new Frames(salt);
            out.write(salt);
            send(addr);
        }else{
            SSLSocket ssl=(SSLSocket)((SSLSocketFactory)SSLSocketFactory.getDefault()).createSocket(s,r.sni,r.port,true);
            SSLParameters params=ssl.getSSLParameters();
            params.setEndpointIdentificationAlgorithm("HTTPS");
            ssl.setSSLParameters(params);
            ssl.startHandshake();
            in=new DataInputStream(ssl.getInputStream());
            out=ssl.getOutputStream();
            ByteArrayOutputStream first=new ByteArrayOutputStream();
            if(r.uuid!=null){
                first.write(0);
                first.write(ByteBuffer.allocate(16).putLong(r.uuid.getMostSignificantBits()).putLong(r.uuid.getLeastSignificantBits()).array());
                first.write(0);
                first.write(1);
                first.write(addr,addr.length-2,2);
                first.write(addr[0]==1?1:addr[0]==3?2:3);
                first.write(addr,1,addr.length-3);
                header=true;
            }else{
                for(byte b:MessageDigest.getInstance("SHA-224").digest(r.password.getBytes(UTF_8)))
                    first.write(String.format("%02x",b&255).getBytes(US_ASCII));
                first.write(new byte[]{13,10,1});
                first.write(addr);
                first.write(new byte[]{13,10});
            }
            out.write(first.toByteArray());
        }
        s.setSoTimeout(120000);
    }
    void send(byte[] data)throws Exception{
        if(tx!=null)tx.send(out,data);else out.write(data);
    }
    byte[] next()throws Exception{
        byte[] data;
        if(tx!=null){
            if(rx==null){
                byte[] back=Relay.read(in,salt.length);
                if(Arrays.equals(back,salt))throw new IOException();
                rx=relay.new Frames(back);
            }
            data=rx.receive(in);
        }else{
            if(header){
                if(in.readUnsignedByte()!=0)throw new IOException();
                Relay.read(in,in.readUnsignedByte());
                header=false;
            }
            byte[] buf=new byte[16384];
            int n=in.read(buf);
            if(n<0)throw new EOFException();
            data=Arrays.copyOf(buf,n);
        }
        relay.status="Traffic received";
        return data;
    }
}
