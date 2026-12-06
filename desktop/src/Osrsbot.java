import javax.swing.*;
import java.awt.*;
public class Osrsbot {
 public static void main(String[] args) { SwingUtilities.invokeLater(Osrsbot::open); }
 static void open() {
 JFrame f=new JFrame("Osrsbot PC - Offline Simulator");
 f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
 JPanel p=new JPanel(new GridLayout(0,1,8,8));
 p.setBorder(BorderFactory.createEmptyBorder(20,20,20,20));
 JComboBox<String> species=new JComboBox<>(new String[]{"Normal","Oak","Willow","Maple","Yew","Magic"});
 JLabel status=new JLabel("Stopped"), count=new JLabel("Simulated logs: 0 / 28");
 int[] logs={0};
 Timer timer=new Timer(2000,e->{ if(logs[0]<28){logs[0]++;count.setText("Simulated logs: "+logs[0]+" / 28");}else{((Timer)e.getSource()).stop();status.setText("Inventory full");}});
 JButton start=new JButton("Start simulation"), pause=new JButton("Pause"), stop=new JButton("Stop / reset");
 start.addActionListener(e->{if(logs[0]<28){status.setText("Simulating "+species.getSelectedItem()+" woodcutting");timer.start();}});
 pause.addActionListener(e->{timer.stop();status.setText("Paused");});
 stop.addActionListener(e->{timer.stop();logs[0]=0;count.setText("Simulated logs: 0 / 28");status.setText("Stopped");});
 p.add(new JLabel("Local simulation only - no game connection"));p.add(species);p.add(status);p.add(count);p.add(start);p.add(pause);p.add(stop);
 f.setContentPane(p);f.pack();f.setSize(440,360);f.setLocationRelativeTo(null);f.setVisible(true);
 }
}
