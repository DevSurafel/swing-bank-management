package bms.ui;

import bms.core.Validation;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

public class Withdraw extends JFrame implements ActionListener{

    JTextField t1;
    JButton b1,b2;
    JLabel l1,l2;
    String cardno;
    Withdraw(String cardno){
        this.cardno = cardno;
        JLabel l3 = Ui.atmBackground();
        add(l3);

        l1 = new JLabel(String.format("MAXIMUM WITHDRAWAL IS RS. %,d", Validation.MAX_TRANSACTION_AMOUNT));
        l1.setForeground(Color.WHITE);
        l1.setFont(new Font("System", Font.BOLD, 16));

        l2 = new JLabel("PLEASE ENTER YOUR AMOUNT");
        l2.setForeground(Color.WHITE);
        l2.setFont(new Font("System", Font.BOLD, 16));

        t1 = new JTextField();
        t1.setFont(new Font("Raleway", Font.BOLD, 25));

        b1 = new JButton("WITHDRAW");
        b2 = new JButton("BACK");

        setLayout(null);

        l1.setBounds(190,350,400,20);
        l3.add(l1);

        l2.setBounds(190,400,400,20);
        l3.add(l2);

        t1.setBounds(190,450,330,30);
        l3.add(t1);

        b1.setBounds(390,588,150,35);
        l3.add(b1);

        b2.setBounds(390,633,150,35);
        l3.add(b2);

        b1.addActionListener(this);
        b2.addActionListener(this);
        t1.addActionListener(this);

        setSize(960,1080);
        setLocationRelativeTo(null);
        setUndecorated(true);
        setVisible(true);
    }

    public void actionPerformed(ActionEvent ae){
        if(ae.getSource()==b2){
            setVisible(false);
            new Transactions(cardno).setVisible(true);
            return;
        }
        try{
            long amount = Validation.parseAmount(t1.getText());
            Ui.service().withdraw(cardno, amount);
            Ui.info(this, "Rs. "+amount+" Debited Successfully");
            setVisible(false);
            new Transactions(cardno).setVisible(true);
        }catch(Exception e){
            Ui.error(this, e);
        }
    }
}
