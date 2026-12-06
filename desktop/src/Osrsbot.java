import javax.swing.*;
import java.awt.*;
public class Osrsbot {
 public static void main(String[] args){SwingUtilities.invokeLater(Osrsbot::open);}
 static void open(){
 JFrame f=new JFrame("Osrsbot PC - Offline Simulator");
 f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
 JPanel p=new JPanel(new GridLayout(0,1,8,8));
 p.setBorder(BorderFactory.createEmptyBorder(20,20,20,20));
 String[][] resources={{"Normal","Oak","Willow","Maple","Yew","Magic"},{"Shrimp","Trout","Salmon","Lobster"},{"Copper","Tin","Iron","Coal"}};
 JComboBox<String> skill=new JComboBox<>(new String[]{"Woodcutting","Fishing","Mining"});
 JComboBox<String> target=new JComboBox<>(resources[0]);
 JLabel status=new JLabel("Stopped"),stats=new JLabel();
 int[] inventory={0},bank={0},total={0},ticks={0};
 JCheckBox autoBank=new JCheckBox("Simulate automatic banking");
 Runnable refresh=()->stats.setText("Inventory: "+inventory[0]+"/28 | Banked: "+bank[0]+" | Gathered: "+total[0]+" | Active: "+ticks[0]*2+"s");
 Timer timer=new Timer(2000,e->{
 ticks[0]++;
 if(inventory[0]<28){inventory[0]++;total[0]++;}
 if(inventory[0]==28){if(autoBank.isSelected()){bank[0]+=inventory[0];inventory[0]=0;}else{((Timer)e.getSource()).stop();status.setText("Inventory full");}}
 refresh.run();
 });
 skill.addActionListener(e->{timer.stop();target.setModel(new DefaultComboBoxModel<>(resources[skill.getSelectedIndex()]));status.setText("Task changed - paused");});
 target.addActionListener(e->{timer.stop();status.setText("Target changed - paused");});
 JButton start=new JButton("Start simulation"),pause=new JButton("Pause"),stop=new JButton("Reset session"),deposit=new JButton("Deposit inventory");
 start.addActionListener(e->{if(inventory[0]<28){status.setText("Simulating "+skill.getSelectedItem()+": "+target.getSelectedItem());timer.start();}else status.setText("Deposit inventory first");});
 pause.addActionListener(e->{timer.stop();status.setText("Paused");});
 stop.addActionListener(e->{timer.stop();inventory[0]=bank[0]=total[0]=ticks[0]=0;status.setText("Stopped");refresh.run();});
 deposit.addActionListener(e->{bank[0]+=inventory[0];inventory[0]=0;refresh.run();});
 p.add(new JLabel("Local simulation only - no game connection"));p.add(skill);p.add(target);p.add(status);p.add(stats);p.add(autoBank);p.add(start);p.add(pause);p.add(deposit);p.add(stop);
 refresh.run();f.setContentPane(p);f.pack();f.setSize(560,480);f.setLocationRelativeTo(null);f.setVisible(true);
 }
}
