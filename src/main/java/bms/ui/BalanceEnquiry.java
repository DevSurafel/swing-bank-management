package bms.ui;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

class BalanceEnquiry extends JFrame implements ActionListener {

    JButton b1;
    JLabel l1;
    String cardno;

    BalanceEnquiry(String cardno) {
        this.cardno = cardno;

        JLabel l3 = Ui.atmBackground();
        add(l3);

        l1 = new JLabel();
        l1.setForeground(Color.WHITE);
        l1.setFont(new Font("System", Font.BOLD, 16));

        b1 = new JButton("BACK");

        setLayout(null);

        l1.setBounds(190, 350, 400, 35);
        l3.add(l1);

        b1.setBounds(390, 633, 150, 35);
        l3.add(b1);

        try {
            long balance = Ui.service().balance(cardno);
            l1.setText(String.format("Your Current Account Balance is Rs %,d", balance));
        } catch (Exception e) {
            l1.setText("Balance is unavailable right now");
            Ui.error(this, e);
        }

        b1.addActionListener(this);

        setSize(960, 1080);
        setUndecorated(true);
        setLocationRelativeTo(null);
        setVisible(true);
    }

    public void actionPerformed(ActionEvent ae) {
        setVisible(false);
        new Transactions(cardno).setVisible(true);
    }
}
