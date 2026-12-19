package com.exam.model;

import java.sql.Timestamp;

/**
 * Domain model representing a multiple-choice question in the {@code questions} table.
 */
public class Question {

    private int id;
    private String questionText;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private String correctOption;
    private int marks;
    private String category;
    private String difficulty;
    private boolean active;
    private boolean referencedInExamOrAttempt;
    private Timestamp createdAt;

    public Question() {
        this.marks = 1;
        this.category = "General";
        this.difficulty = "MEDIUM";
        this.active = true;
    }

    public Question(int id,
                    String questionText,
                    String optionA,
                    String optionB,
                    String optionC,
                    String optionD,
                    String correctOption,
                    int marks,
                    String category,
                    String difficulty,
                    boolean active,
                    Timestamp createdAt) {
        this.id = id;
        this.questionText = questionText;
        this.optionA = optionA;
        this.optionB = optionB;
        this.optionC = optionC;
        this.optionD = optionD;
        this.correctOption = correctOption;
        this.marks = marks;
        this.category = category;
        this.difficulty = difficulty;
        this.active = active;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    public String getOptionA() {
        return optionA;
    }

    public void setOptionA(String optionA) {
        this.optionA = optionA;
    }

    public String getOptionB() {
        return optionB;
    }

    public void setOptionB(String optionB) {
        this.optionB = optionB;
    }

    public String getOptionC() {
        return optionC;
    }

    public void setOptionC(String optionC) {
        this.optionC = optionC;
    }

    public String getOptionD() {
        return optionD;
    }

    public void setOptionD(String optionD) {
        this.optionD = optionD;
    }

    public String getCorrectOption() {
        return correctOption;
    }

    public void setCorrectOption(String correctOption) {
        this.correctOption = correctOption;
    }

    public int getMarks() {
        return marks;
    }

    public void setMarks(int marks) {
        this.marks = marks;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isReferencedInExamOrAttempt() {
        return referencedInExamOrAttempt;
    }

    public void setReferencedInExamOrAttempt(boolean referencedInExamOrAttempt) {
        this.referencedInExamOrAttempt = referencedInExamOrAttempt;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
