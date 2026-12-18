package ice;
import java.io.*;
import java.net.*;
import java.util.Arrays;

class Pipe {
    final OutputStream out;
    final DataInputStream in;
    final Relay relay;
    Pipe(Relay r,Socket s,byte[] addr)throws Exception{
        relay=r;
        s.connect(new InetSocketAddress("127.0.0.1",r.local),3000);
        s.setSoTimeout(15000);
        in=new DataInputStream(s.getInputStream());
        out=s.getOutputStream();
        out.write(new byte[]{5,1,2});
        if(in.readUnsignedShort()!=0x502)throw new IOException();
        out.write(new byte[]{1,3,'i','c','e',36});
        out.write(r.token.getBytes("UTF-8"));
        if(in.readUnsignedShort()!=256)throw new IOException();
        out.write(new byte[]{5,1,0});
        out.write(addr);
        if(in.readUnsignedShort()!=1280)throw new IOException();
        in.readUnsignedByte();
        int t=in.readUnsignedByte();
        in.readFully(new byte[2+(t==1?4:t==4?16:in.readUnsignedByte())]);
        s.setSoTimeout(120000);
    }
    void send(byte[] b)throws IOException{out.write(b);}
    byte[] next()throws IOException{
        byte[] b=new byte[16384];
        int n=in.read(b);
        if(n<0)throw new EOFException();
        relay.status="Xray • Traffic received";
        return Arrays.copyOf(b,n);
    }
}
