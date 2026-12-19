/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.core.ScoreBoard;
import dojo.layout.QuizGenerator;
import dojo.theme.Syntax;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTextPane;

/** Quiz: sizeof / offsetof / "which byte is at this address" questions with a reveal. */
public class LayoutQuizPanel extends JPanel {
    private final ScoreBoard score;
    private final QuizGenerator generator = new QuizGenerator();
    QuizGenerator.Question q;
    private boolean answered;

    private final JTextArea prompt = Theme.message(1);
    private final JTextPane code = Theme.code(15);
    final JTextField answerField = new JTextField(10);
    final JButton checkBtn = new JButton("Check"), nextBtn = new JButton("Next question");
    private final JTextArea feedback = Theme.message(1);
    private final JTextArea explanation = Theme.report();
    private final MemoryMapView map = new MemoryMapView();
    private final JScrollPane mapScroll = new JScrollPane(map), explanationScroll = new JScrollPane(explanation);
    private final JLabel answerLabel = new JLabel();

    public LayoutQuizPanel(ScoreBoard score, Nav nav) {
        this.score = score;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        Theme.zoom(prompt, false, Font.BOLD, 17);

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setBorder(BorderFactory.createEmptyBorder(0, -8, 0, 0));
        row.add(answerLabel);
        row.add(answerField);
        row.add(checkBtn);
        row.add(nextBtn);
        row.add(Nav.lessonButton(nav, "structs"));
        JPanel ask = new JPanel(new BorderLayout(0, 8));
        JScrollPane codeScroll = new JScrollPane(code);
        codeScroll.setBorder(Theme.outline());
        codeScroll.setPreferredSize(new Dimension(400, 170));
        ask.add(codeScroll, BorderLayout.NORTH);
        ask.add(row, BorderLayout.CENTER);
        ask.add(feedback, BorderLayout.SOUTH);

        JPanel answer = new JPanel(new BorderLayout(0, 8));
        mapScroll.setPreferredSize(new Dimension(500, 108));
        answer.add(mapScroll, BorderLayout.NORTH);
        explanationScroll.setBorder(Theme.outline());
        answer.add(explanationScroll, BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.add(ask, BorderLayout.NORTH);
        center.add(answer, BorderLayout.CENTER);
        add(prompt, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);

        Runnable check = new Runnable() {
            @Override public void run() { check(); }
        };
        answerField.addActionListener(Listeners.action(check));
        checkBtn.addActionListener(Listeners.action(check));
        nextBtn.addActionListener(Listeners.action(new Runnable() {
            @Override public void run() { next(); }
        }));
        next();
    }

    private void next() {
        if (q != null && !answered) score.wrong();
        q = generator.next();
        answered = false;
        prompt.setText(q.prompt);
        answerLabel.setText(q.radix == 16 ? "Your answer (hex):" : "Your answer (bytes):");
        Syntax.apply(code, q.code);
        answerField.setText("");
        explanation.setText("");
        mapScroll.setVisible(false);
        explanationScroll.setVisible(false);
        checkBtn.setEnabled(true);
        feedback.setText(" ");
        nextBtn.setText("Skip");
        answerField.requestFocusInWindow();
        revalidate();
        repaint();
    }

    private void check() {
        if (answered) return;
        String s = answerField.getText().trim().toLowerCase();
        long v;
        try {
            // an explicit 0x always means hex, whatever the question asks for
            v = s.startsWith("0x") ? Long.parseLong(s.substring(2), 16) : Long.parseLong(s, q.radix);
        } catch (NumberFormatException e) {
            setFeedback("Enter a " + (q.radix == 16 ? "hex" : "decimal") + " number.", Theme.WARN);
            return;
        }
        answered = true;
        score.progress().count("quiz.asked");
        checkBtn.setEnabled(false);
        nextBtn.setText("Next question");
        map.setStruct(q.layout);
        map.setBytes(q.bytes);
        map.setCaptions(q.captions);
        mapScroll.setVisible(true);
        explanationScroll.setVisible(true);
        explanation.setText(q.explanation);
        explanation.setCaretPosition(0);
        String correctText = q.radix == 16 ? String.format("0x%02X", q.answer) : Long.toString(q.answer);
        if (v == q.answer) {
            score.progress().count("quiz.right");
            int pts = score.correct(q.points);
            setFeedback("Correct! +" + pts + " points.", Theme.GOOD);
        } else {
            score.wrong();
            setFeedback("Not quite - the answer is " + correctText + ". Study the map and notes below.", Theme.BAD);
        }
        revalidate();
        repaint();
    }

    private void setFeedback(String text, Color c) { Theme.say(feedback, text, c); }
}
