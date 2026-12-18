package ice;
import javax.swing.*;
import java.awt.*;
public class Desktop {
    Relay relay;
    Color ice=new Color(0x56dcff),fire=new Color(0xff6278),navy=new Color(0x08162b);
    void show(){
        JFrame frame=new JFrame("Frostline");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel panel=new JPanel(new GridLayout(9,1,0,12));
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
        JLabel label=new JLabel("SS • VLESS • Trojan   /   Link or subscription",0);
        label.setForeground(Color.WHITE);
        panel.add(label);
        JPasswordField input=new JPasswordField();
        panel.add(input);
        JButton load=new JButton("Load subscription");
        panel.add(load);
        load.addActionListener(event->{
            String source=new String(input.getPassword()).trim();
            load.setEnabled(false);
            new SwingWorker<java.util.List<String>,Void>(){
                protected java.util.List<String> doInBackground()throws Exception{return Profiles.load(source);}
                protected void done(){
                    load.setEnabled(true);
                    if(relay!=null)return;
                    try{
                        java.util.List<String> profiles=get();
                        JComboBox<String> box=new JComboBox<>();
                        for(String line:profiles)box.addItem(Profiles.name(line));
                        if(JOptionPane.showConfirmDialog(frame,box,profiles.size()+" supported servers",JOptionPane.OK_CANCEL_OPTION)==0){
                            input.setText(profiles.get(box.getSelectedIndex()));
                            state.setText((String)box.getSelectedItem());
                        }
                    }catch(Exception ex){state.setText("Cannot load supported profiles");}
                }
            }.execute();
        });
        JButton measure=new JButton("TCP latency");
        panel.add(measure);
        measure.addActionListener(e->{
            if(relay!=null)return;
            String link=new String(input.getPassword());
            measure.setEnabled(false);
            new Thread(()->{
                String result=Profiles.latency(link);
                SwingUtilities.invokeLater(()->{
                    measure.setEnabled(true);
                    if(relay==null)state.setText(result);
                });
            }).start();
        });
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
