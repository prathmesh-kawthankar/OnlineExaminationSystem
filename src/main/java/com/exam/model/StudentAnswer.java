package com.exam.model;

import java.math.BigDecimal;

/**
 * Domain model representing a student's response and immutable question snapshot in {@code student_answers}.
 */
public class StudentAnswer {

    private int id;
    private int attemptId;
    private int questionId;
    private String selectedOption;
    private boolean correct;
    private String questionTextSnapshot;
    private String optionASnapshot;
    private String optionBSnapshot;
    private String optionCSnapshot;
    private String optionDSnapshot;
    private String correctOptionSnapshot;
    private BigDecimal marksSnapshot;
    private BigDecimal marksAwarded;

    public StudentAnswer() {
        this.marksSnapshot = BigDecimal.ZERO;
        this.marksAwarded = BigDecimal.ZERO;
    }

    public StudentAnswer(int id, int attemptId, int questionId, String selectedOption, boolean correct) {
        this();
        this.id = id;
        this.attemptId = attemptId;
        this.questionId = questionId;
        this.selectedOption = selectedOption;
        this.correct = correct;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getAttemptId() {
        return attemptId;
    }

    public void setAttemptId(int attemptId) {
        this.attemptId = attemptId;
    }

    public int getQuestionId() {
        return questionId;
    }

    public void setQuestionId(int questionId) {
        this.questionId = questionId;
    }

    public String getSelectedOption() {
        return selectedOption;
    }

    public void setSelectedOption(String selectedOption) {
        this.selectedOption = selectedOption;
    }

    public boolean isCorrect() {
        return correct;
    }

    public void setCorrect(boolean correct) {
        this.correct = correct;
    }

    public String getQuestionTextSnapshot() {
        return questionTextSnapshot;
    }

    public void setQuestionTextSnapshot(String questionTextSnapshot) {
        this.questionTextSnapshot = questionTextSnapshot;
    }

    public String getOptionASnapshot() {
        return optionASnapshot;
    }

    public void setOptionASnapshot(String optionASnapshot) {
        this.optionASnapshot = optionASnapshot;
    }

    public String getOptionBSnapshot() {
        return optionBSnapshot;
    }

    public void setOptionBSnapshot(String optionBSnapshot) {
        this.optionBSnapshot = optionBSnapshot;
    }

    public String getOptionCSnapshot() {
        return optionCSnapshot;
    }

    public void setOptionCSnapshot(String optionCSnapshot) {
        this.optionCSnapshot = optionCSnapshot;
    }

    public String getOptionDSnapshot() {
        return optionDSnapshot;
    }

    public void setOptionDSnapshot(String optionDSnapshot) {
        this.optionDSnapshot = optionDSnapshot;
    }

    public String getCorrectOptionSnapshot() {
        return correctOptionSnapshot;
    }

    public void setCorrectOptionSnapshot(String correctOptionSnapshot) {
        this.correctOptionSnapshot = correctOptionSnapshot;
    }

    public BigDecimal getMarksSnapshot() {
        return marksSnapshot;
    }

    public void setMarksSnapshot(BigDecimal marksSnapshot) {
        this.marksSnapshot = marksSnapshot;
    }

    public BigDecimal getMarksAwarded() {
        return marksAwarded;
    }

    public void setMarksAwarded(BigDecimal marksAwarded) {
        this.marksAwarded = marksAwarded;
    }
}
