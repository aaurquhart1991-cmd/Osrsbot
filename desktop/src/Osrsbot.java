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
 int[] inventory={0},bank={0},total={0},ticks={0},xp={0,0,0};
 JLabel experience=new JLabel();
 JPanel slots=new JPanel(new GridLayout(7,4,3,3));
 JLabel[] cells=new JLabel[28];
 for(int i=0;i<28;i++){cells[i]=new JLabel("Empty",SwingConstants.CENTER);cells[i].setBorder(BorderFactory.createLineBorder(Color.GRAY));slots.add(cells[i]);}
 JTextArea events=new JTextArea(5,30);events.setEditable(false);
 java.util.function.Consumer<String> log=s->{events.append(s+"\n");if(events.getLineCount()>100){try{events.replaceRange("",0,events.getLineEndOffset(0));}catch(javax.swing.text.BadLocationException ignored){}}};
 JCheckBox autoBank=new JCheckBox("Simulate automatic banking");
 Runnable refresh=()->{for(int i=0;i<28;i++)cells[i].setText(i<inventory[0]?"Resource":"Empty");experience.setText("Simulated XP: WC "+xp[0]+" | Fishing "+xp[1]+" | Mining "+xp[2]);stats.setText("Inventory: "+inventory[0]+"/28 | Banked: "+bank[0]+" | Gathered: "+total[0]+" | Active: "+ticks[0]*2+"s");};
 Timer timer=new Timer(2000,e->{
 ticks[0]++;
 if(inventory[0]<28){inventory[0]++;total[0]++;xp[skill.getSelectedIndex()]+=25;log.accept("Gathered "+target.getSelectedItem());}
 if(inventory[0]==28){if(autoBank.isSelected()){bank[0]+=inventory[0];inventory[0]=0;log.accept("Deposited inventory");}else{((Timer)e.getSource()).stop();status.setText("Inventory full");}}
 refresh.run();
 });
 skill.addActionListener(e->{timer.stop();target.setModel(new DefaultComboBoxModel<>(resources[skill.getSelectedIndex()]));status.setText("Task changed - paused");});
 target.addActionListener(e->{timer.stop();status.setText("Target changed - paused");});
 JButton start=new JButton("Start simulation"),pause=new JButton("Pause"),stop=new JButton("Reset session"),deposit=new JButton("Deposit inventory");
 start.addActionListener(e->{if(inventory[0]<28){status.setText("Simulating "+skill.getSelectedItem()+": "+target.getSelectedItem());timer.start();}else status.setText("Deposit inventory first");});
 pause.addActionListener(e->{timer.stop();status.setText("Paused");});
 stop.addActionListener(e->{timer.stop();inventory[0]=bank[0]=total[0]=ticks[0]=0;java.util.Arrays.fill(xp,0);events.setText("");status.setText("Stopped");refresh.run();});
 deposit.addActionListener(e->{bank[0]+=inventory[0];inventory[0]=0;refresh.run();});
 p.add(new JLabel("Local simulation only - no game connection"));p.add(skill);p.add(target);p.add(status);p.add(stats);p.add(experience);p.add(autoBank);p.add(start);p.add(pause);p.add(deposit);p.add(stop);
 refresh.run();JPanel root=new JPanel(new BorderLayout(8,8));root.add(p,BorderLayout.WEST);root.add(slots,BorderLayout.CENTER);root.add(new JScrollPane(events),BorderLayout.SOUTH);f.setContentPane(root);f.pack();f.setSize(900,650);f.setLocationRelativeTo(null);f.setVisible(true);
 }
}
