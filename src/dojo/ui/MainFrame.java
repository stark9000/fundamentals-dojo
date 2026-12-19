/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.core.AppInfo;
import dojo.core.Progress;
import dojo.core.ScoreBoard;
import dojo.theme.Syntax;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;

/** Main window: score bar plus one tab per lab. */
public class MainFrame extends JFrame implements Nav {
    final JTabbedPane tabs = new JTabbedPane();
    final LearnPanel learn;
    final BitDojoPanel bits;
    final FixedPointPanel fixed;
    final BytesAndStructsPanel bytes;
    final TrapsPanel traps;

    public MainFrame() {
        super(AppInfo.NAME + " - bits, fixed-point, byte layout and C traps");
        setIconImages(AppIcon.all());
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        final Progress progress = new Progress();
        boolean firstRun = progress.isNew();
        final ScoreBoard score = new ScoreBoard(progress);
        final JLabel scoreLabel = new JLabel();
        scoreLabel.setFont(scoreLabel.getFont().deriveFont(Font.BOLD, 13f));
        score.addListener(new ScoreBoard.Listener() {
            @Override public void scoreChanged(ScoreBoard b) { scoreLabel.setText(b.summary()); }
        });

        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(6, 14, 4, 10));
        JLabel title = new JLabel(AppInfo.NAME);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 17f));
        JLabel sponsor = new JLabel(AppInfo.SPONSOR);
        sponsor.setFont(sponsor.getFont().deriveFont(11f));
        sponsor.setForeground(Theme.DIM);
        sponsor.setToolTipText("About " + AppInfo.NAME);
        sponsor.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        sponsor.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { AboutDialog.show(MainFrame.this); }
        });
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        left.add(title);
        left.add(Box.createHorizontalStrut(12));
        left.add(sponsor);
        header.add(left, BorderLayout.WEST);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        right.add(scoreLabel);
        JButton progressBtn = Theme.compact(new JButton("Progress"));
        progressBtn.setFocusable(false);
        progressBtn.addActionListener(e -> ProgressDialog.show(this, score));
        right.add(new JLabel("  "));
        right.add(progressBtn);
        right.add(new JLabel("  Text"));
        right.add(sizeButton("A-", "Smaller text (Ctrl + minus, or Ctrl + mouse wheel)", -1));
        right.add(sizeButton("A+", "Larger text (Ctrl + plus, or Ctrl + mouse wheel)", 1));
        JButton aboutBtn = Theme.compact(new JButton("About"));
        aboutBtn.setFocusable(false);
        aboutBtn.addActionListener(e -> AboutDialog.show(this));
        right.add(new JLabel(" "));
        right.add(aboutBtn);
        header.add(right, BorderLayout.EAST);

        learn = new LearnPanel(this);
        bits = new BitDojoPanel(score, this);
        fixed = new FixedPointPanel(score, this);
        bytes = new BytesAndStructsPanel(score, this);
        traps = new TrapsPanel(score, this);
        tabs.addTab("Learn", learn);
        tabs.addTab("1. Bit Dojo", bits);
        tabs.addTab("2. Fixed-point lab", fixed);
        tabs.addTab("3. Bytes & structs", bytes);
        tabs.addTab("4. C traps", traps);
        tabs.setSelectedIndex(firstRun ? 0 : 1);

        setLayout(new BorderLayout());
        add(header, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);

        key(KeyEvent.VK_PLUS, 1);
        key(KeyEvent.VK_EQUALS, 1);
        key(KeyEvent.VK_ADD, 1);
        key(KeyEvent.VK_MINUS, -1);
        key(KeyEvent.VK_SUBTRACT, -1);
        key(KeyEvent.VK_0, 0);

        setMinimumSize(new Dimension(920, 640));
        setSize(1060, 710);
        setLocationRelativeTo(null);
    }

    @Override public void openLesson(String id) {
        learn.open(id);
        tabs.setSelectedComponent(learn);
    }

    @Override public void openLab(String target) {
        if (target.startsWith("bit:")) {
            bits.openLevel(Integer.parseInt(target.substring(4)) - 1);
            tabs.setSelectedComponent(bits);
            return;
        }
        if (target.equals("traps")) {
            tabs.setSelectedComponent(traps);
            return;
        }
        int f = Arrays.asList("calc", "format", "drift").indexOf(target);
        int b = Arrays.asList("order", "struct", "quiz").indexOf(target);
        if (f >= 0) {
            fixed.open(f);
            tabs.setSelectedComponent(fixed);
        } else if (b >= 0) {
            bytes.open(b);
            tabs.setSelectedComponent(bytes);
        }
    }

    private static JButton sizeButton(String text, String tip, final int dir) {
        JButton b = Theme.compact(new JButton(text));
        b.setToolTipText(tip);
        b.setFocusable(false);
        b.addActionListener(e -> Syntax.changeSize(dir));
        return b;
    }

    private void key(int code, final int dir) {
        KeyStroke k = KeyStroke.getKeyStroke(code, KeyEvent.CTRL_DOWN_MASK);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(k, "text" + dir);
        getRootPane().getActionMap().put("text" + dir, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { Syntax.changeSize(dir); }
        });
    }
}
