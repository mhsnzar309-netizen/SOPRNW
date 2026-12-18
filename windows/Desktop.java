package ice;
import javax.swing.*;
import java.awt.*;
public class Desktop {
    Relay relay;
    Color ice=new Color(0x56dcff),fire=new Color(0xff6278),navy=new Color(0x08162b);
    void show(){
        JFrame frame=new JFrame("Frostline");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel panel=new JPanel(new GridLayout(7,1,0,12));
        panel.setBorder(BorderFactory.createEmptyBorder(32,44,32,44));
        panel.setBackground(navy);
        ImageIcon logo=new ImageIcon(Desktop.class.getResource("/dragon.png"));
        frame.setIconImage(logo.getImage());
        JLabel title=new JLabel("   FROSTLINE",new ImageIcon(logo.getImage().getScaledInstance(70,70,4)),0);
        title.setForeground(ice);
        title.setFont(new Font("Segoe UI",Font.BOLD,24));
        panel.add(title);
        JLabel state=new JLabel("Offline",0);
        state.setForeground(Color.WHITE);
        panel.add(state);
        JButton power=new JButton("Start proxy");
        power.setBackground(ice);
        power.setForeground(navy);
        panel.add(power);
        JLabel label=new JLabel("Shadowsocks   /   Paste ss:// link",0);
        label.setForeground(Color.WHITE);
        panel.add(label);
        JPasswordField input=new JPasswordField();
        panel.add(input);
        JLabel hint=new JLabel("Apps using SOCKS5  127.0.0.1:10808 only",0);
        hint.setForeground(ice);
        panel.add(hint);
        JButton theme=new JButton("Ice   /   Ember");
        theme.addActionListener(e->{
            Color accent=title.getForeground().equals(ice)?fire:ice;
            power.setBackground(accent);
            title.setForeground(accent);
            hint.setForeground(accent);
        });
        panel.add(theme);
        power.addActionListener(e->{
            if(relay!=null){
                relay.close();
                relay=null;
                state.setText("Offline");
            }else try{
                Relay next=new Relay(new String(input.getPassword()));
                next.start();
                relay=next;
            }catch(Exception ex){state.setText("Check ss:// link or port 10808");}
            power.setText(relay==null?"Start proxy":"Stop proxy");
            input.setEnabled(relay==null);
        });
        new Timer(500,e->{if(relay!=null)state.setText(relay.status);}).start();
        frame.setContentPane(panel);
        frame.setSize(475,690);
        frame.setMinimumSize(new Dimension(410,510));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
    public static void main(String[] args){SwingUtilities.invokeLater(()->new Desktop().show());}
}
