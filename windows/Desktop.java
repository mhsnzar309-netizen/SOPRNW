package ice;
import javax.swing.*;
import java.awt.*;
public class Desktop {
    Relay relay;
    Color ice=new Color(0x56dcff),fire=new Color(0xff6278),navy=new Color(0x08162b);
    Color tint=ice;
    class Action extends JButton {
        Action(String text){
            super(text);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setFont(new Font("Segoe UI",Font.BOLD,15));
        }
        protected void paintComponent(Graphics g){
            Graphics2D a=(Graphics2D)g.create();
            a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            boolean on=getText().endsWith("proxy");
            a.setPaint(on?new GradientPaint(0,0,tint,getWidth(),0,tint.brighter()):new Color(0x152941));
            a.fillRoundRect(0,0,getWidth(),getHeight(),32,32);
            a.setColor(getModel().isRollover()?tint: new Color(0x32516b));
            a.drawRoundRect(0,0,getWidth()-1,getHeight()-1,32,32);
            if(on){
                a.translate(38,getHeight()/2);
                a.setColor(navy);
                a.setStroke(new BasicStroke(3,1,1));
                a.drawArc(-11,-10,22,22,130,280);
                a.drawLine(0,-14,0,0);
            }
            a.dispose();
            setForeground(on?navy:Color.WHITE);
            super.paintComponent(g);
        }
    }
    void show(){
        Relay.binary=new java.io.File(System.getProperty("jpackage.app-path","Frostline.exe")).getAbsoluteFile().getParent()+"\\xray.exe";
        Runtime.getRuntime().addShutdownHook(new Thread(()->{if(relay!=null)relay.close();}));
        JFrame frame=new JFrame("VPN SOPR");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel panel=new JPanel(new GridLayout(8,1,0,10)){
            protected void paintComponent(Graphics g){
                Graphics2D a=(Graphics2D)g.create();
                a.setPaint(new GradientPaint(0,0,new Color(tint.getRed()/4,tint.getGreen()/4,tint.getBlue()/4),0,getHeight()/2,navy));
                a.fillRect(0,0,getWidth(),getHeight());
                a.dispose();
            }
        };
        panel.setBorder(BorderFactory.createEmptyBorder(32,44,32,44));
        panel.setBackground(navy);
        ImageIcon logo=new ImageIcon(Desktop.class.getResource("/dragon.png"));
        frame.setIconImage(logo.getImage());
        JLabel title=new JLabel("   VPN SOPR",new ImageIcon(logo.getImage().getScaledInstance(70,70,4)),0);
        title.setForeground(ice);
        title.setFont(new Font("Segoe UI",Font.BOLD,24));
        panel.add(title);
        JLabel state=new JLabel("Offline",0);
        state.setForeground(Color.WHITE);
        panel.add(state);
        JButton power;


        JPanel shell=new JPanel(new BorderLayout());
        shell.setBackground(navy);
        Image art=new ImageIcon(Desktop.class.getResource("/aurora.png")).getImage();
        power=new Action("Start proxy"){
            protected void paintComponent(Graphics g){
                Graphics2D a=(Graphics2D)g.create();
                a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                a.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                int x=getWidth()/2,y=getHeight()/2;
                a.drawImage(art,x-y,0,2*y,2*y,this);
                a.setColor(getText().startsWith("Stop")?tint:navy);
                a.fillOval(x-46,y-46,92,92);
                a.setColor(tint);
                a.setStroke(new BasicStroke(2));
                a.drawOval(x-46,y-46,92,92);
                a.setColor(getText().startsWith("Stop")?navy:tint);
                a.setStroke(new BasicStroke(5,1,1));
                a.drawArc(x-19,y-18,38,38,130,280);
                a.drawLine(x,y-23,x,y);
                a.dispose();
            }
        };
        power.setPreferredSize(new Dimension(300,250));
        shell.add(power,BorderLayout.NORTH);
        shell.add(panel);
        JLabel label=new JLabel("SS • VLESS • Trojan   /   Link or subscription",0);
        label.setForeground(Color.WHITE);
        panel.add(label);
        JPasswordField input=new JPasswordField();
        input.setBackground(new Color(0x101f35));
        input.setForeground(Color.WHITE);
        input.setCaretColor(Color.WHITE);
        input.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0x405e78)),BorderFactory.createEmptyBorder(0,15,0,15)));
        panel.add(input);
        JButton load=new Action("Load subscription");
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
        JButton measure=new Action("TCP latency");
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
        JButton theme=new Action("Ice   /   Ember");
        theme.addActionListener(e->{
            Color accent=title.getForeground().equals(ice)?fire:ice;
            tint=accent; shell.repaint();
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
        frame.setContentPane(shell);
        frame.setSize(475,855);
        frame.setMinimumSize(new Dimension(410,730));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
    public static void main(String[] args){SwingUtilities.invokeLater(()->new Desktop().show());}
}
