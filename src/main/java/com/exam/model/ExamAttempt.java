package com.exam.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Domain model representing a student's examination attempt and evaluation summary in {@code exam_attempts}.
 */
public class ExamAttempt {

    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_SUBMITTED = "SUBMITTED";
    public static final String STATUS_AUTO_SUBMITTED = "AUTO_SUBMITTED";

    public static final String EVAL_PENDING = "PENDING";
    public static final String EVAL_EVALUATED = "EVALUATED";
    public static final String EVAL_FAILED = "FAILED";

    private int id;
    private int studentId;
    private int examId;
    private BigDecimal score;
    private int durationMinutes;
    private LocalDateTime startedAt;
    private LocalDateTime expiresAt;
    private LocalDateTime submittedAt;
    private String status;

    private int totalQuestions;
    private int correctCount;
    private int incorrectCount;
    private int unansweredCount;
    private BigDecimal totalPossibleMarks;
    private BigDecimal percentage;
    private BigDecimal marksPerQuestionSnapshot;
    private BigDecimal negativeMarksSnapshot;
    private String evaluationStatus;
    private LocalDateTime evaluatedAt;

    // Joined display metadata
    private String examTitle;
    private String examCategory;
    private BigDecimal examTotalMarks;
    private String studentFullName;
    private String studentUsername;
    private String studentEmail;

    public ExamAttempt() {
        this.score = BigDecimal.ZERO;
        this.totalPossibleMarks = BigDecimal.ZERO;
        this.percentage = BigDecimal.ZERO;
        this.negativeMarksSnapshot = BigDecimal.ZERO;
        this.status = STATUS_IN_PROGRESS;
        this.evaluationStatus = EVAL_PENDING;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public int getExamId() {
        return examId;
    }

    public void setExamId(int examId) {
        this.examId = examId;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(int totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public void setCorrectCount(int correctCount) {
        this.correctCount = correctCount;
    }

    public int getIncorrectCount() {
        return incorrectCount;
    }

    public void setIncorrectCount(int incorrectCount) {
        this.incorrectCount = incorrectCount;
    }

    public int getUnansweredCount() {
        return unansweredCount;
    }

    public void setUnansweredCount(int unansweredCount) {
        this.unansweredCount = unansweredCount;
    }

    public BigDecimal getTotalPossibleMarks() {
        return totalPossibleMarks;
    }

    public void setTotalPossibleMarks(BigDecimal totalPossibleMarks) {
        this.totalPossibleMarks = totalPossibleMarks;
    }

    public BigDecimal getPercentage() {
        return percentage;
    }

    public void setPercentage(BigDecimal percentage) {
        this.percentage = percentage;
    }

    public BigDecimal getMarksPerQuestionSnapshot() {
        return marksPerQuestionSnapshot;
    }

    public void setMarksPerQuestionSnapshot(BigDecimal marksPerQuestionSnapshot) {
        this.marksPerQuestionSnapshot = marksPerQuestionSnapshot;
    }

    public BigDecimal getNegativeMarksSnapshot() {
        return negativeMarksSnapshot;
    }

    public void setNegativeMarksSnapshot(BigDecimal negativeMarksSnapshot) {
        this.negativeMarksSnapshot = negativeMarksSnapshot;
    }

    public String getEvaluationStatus() {
        return evaluationStatus;
    }

    public void setEvaluationStatus(String evaluationStatus) {
        this.evaluationStatus = evaluationStatus;
    }

    public LocalDateTime getEvaluatedAt() {
        return evaluatedAt;
    }

    public void setEvaluatedAt(LocalDateTime evaluatedAt) {
        this.evaluatedAt = evaluatedAt;
    }

    public String getExamTitle() {
        return examTitle;
    }

    public void setExamTitle(String examTitle) {
        this.examTitle = examTitle;
    }

    public String getExamCategory() {
        return examCategory;
    }

    public void setExamCategory(String examCategory) {
        this.examCategory = examCategory;
    }

    public BigDecimal getExamTotalMarks() {
        return examTotalMarks;
    }

    public void setExamTotalMarks(BigDecimal examTotalMarks) {
        this.examTotalMarks = examTotalMarks;
    }

    public String getStudentFullName() {
        return studentFullName;
    }

    public void setStudentFullName(String studentFullName) {
        this.studentFullName = studentFullName;
    }

    public String getStudentUsername() {
        return studentUsername;
    }

    public void setStudentUsername(String studentUsername) {
        this.studentUsername = studentUsername;
    }

    public String getStudentEmail() {
        return studentEmail;
    }

    public void setStudentEmail(String studentEmail) {
        this.studentEmail = studentEmail;
    }

    public boolean isInProgress() {
        return STATUS_IN_PROGRESS.equals(status);
    }

    public boolean isFinalized() {
        return STATUS_SUBMITTED.equals(status) || STATUS_AUTO_SUBMITTED.equals(status);
    }

    public boolean isEvaluated() {
        return EVAL_EVALUATED.equals(evaluationStatus);
    }

    public boolean isPassed() {
        return isEvaluated() && percentage != null && percentage.compareTo(new BigDecimal("40.00")) >= 0;
    }
}
