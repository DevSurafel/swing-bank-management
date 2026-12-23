package bms.ui;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

/** Main ATM menu shown after a successful login. */
public class Transactions extends JFrame implements ActionListener{

    JLabel l1;
    JButton b1,b2,b3,b5,b6,b7;
    String cardno;
    Transactions(String cardno){
        this.cardno = cardno;
        JLabel l2 = Ui.atmBackground();
        add(l2);

        l1 = new JLabel("Please Select Your Transaction");
        l1.setForeground(Color.WHITE);
        l1.setFont(new Font("System", Font.BOLD, 16));

        b1 = new JButton("DEPOSIT");
        b2 = new JButton("CASH WITHDRAWAL");
        b3 = new JButton("MINI STATEMENT");
        b5 = new JButton("PIN CHANGE");
        b6 = new JButton("BALANCE ENQUIRY");
        b7 = new JButton("EXIT");

        setLayout(null);

        l1.setBounds(235,400,700,35);
        l2.add(l1);

        b1.setBounds(170,499,150,35);
        l2.add(b1);

        b2.setBounds(390,499,150,35);
        l2.add(b2);

        b3.setBounds(170,543,150,35);
        l2.add(b3);

        b5.setBounds(170,588,150,35);
        l2.add(b5);

        b6.setBounds(390,588,150,35);
        l2.add(b6);

        b7.setBounds(390,633,150,35);
        l2.add(b7);

        for (JButton b : new JButton[]{b1, b2, b3, b5, b6, b7}) {
            b.addActionListener(this);
        }

        setSize(960,1080);
        setLocationRelativeTo(null);
        setUndecorated(true);
        setVisible(true);
    }

    public void actionPerformed(ActionEvent ae){
        if(ae.getSource()==b7){
            // Log out and return to the login screen instead of killing the app
            dispose();
            new Login().setVisible(true);
            return;
        }
        setVisible(false);
        if(ae.getSource()==b1){
            new Deposit(cardno).setVisible(true);
        }else if(ae.getSource()==b2){
            new Withdraw(cardno).setVisible(true);
        }else if(ae.getSource()==b3){
            new MiniStatement(cardno).setVisible(true);
        }else if(ae.getSource()==b5){
            new Pin(cardno).setVisible(true);
        }else if(ae.getSource()==b6){
            new BalanceEnquiry(cardno).setVisible(true);
        }
    }
}
