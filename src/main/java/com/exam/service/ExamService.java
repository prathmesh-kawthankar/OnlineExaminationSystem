package com.exam.service;

import com.exam.dao.ExamDAO;
import com.exam.model.Exam;
import com.exam.model.Question;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Business logic layer for Examination configuration, question assignment, and lifecycle transitions.
 */
public class ExamService {

    private static final int MIN_TITLE_LENGTH = 3;
    private static final int MAX_TITLE_LENGTH = 150;
    private static final int MAX_DESCRIPTION_LENGTH = 2000;
    private static final int MIN_CATEGORY_LENGTH = 2;
    private static final int MAX_CATEGORY_LENGTH = 100;
    private static final int MAX_INSTRUCTIONS_LENGTH = 4000;
    private static final int MIN_DURATION_MINUTES = 1;
    private static final int MAX_DURATION_MINUTES = 600;
    private static final BigDecimal MAX_MARKS_PER_QUESTION = new BigDecimal("100.00");
    private static final BigDecimal MAX_NEGATIVE_MARKS = new BigDecimal("50.00");

    private static final Set<String> VALID_STATUSES = Set.of(
            Exam.STATUS_DRAFT, Exam.STATUS_PUBLISHED, Exam.STATUS_CLOSED);
    private static final DateTimeFormatter HTML_DATETIME_LOCAL = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final ExamDAO examDAO;

    public ExamService() {
        this(new ExamDAO());
    }

    public ExamService(ExamDAO examDAO) {
        this.examDAO = Objects.requireNonNull(examDAO, "examDAO must not be null");
    }

    public enum OperationStatus {
        CREATED,
        UPDATED,
        QUESTIONS_UPDATED,
        PUBLISHED,
        UNPUBLISHED,
        CLOSED,
        DELETED,
        VALIDATION_ERROR,
        NOT_FOUND,
        INVALID_STATE,
        DATABASE_ERROR
    }

    public record OperationResult(OperationStatus status, Integer examId, String message) {
        public boolean isSuccess() {
            return status == OperationStatus.CREATED
                    || status == OperationStatus.UPDATED
                    || status == OperationStatus.QUESTIONS_UPDATED
                    || status == OperationStatus.PUBLISHED
                    || status == OperationStatus.UNPUBLISHED
                    || status == OperationStatus.CLOSED
                    || status == OperationStatus.DELETED;
        }
    }

    public List<Exam> listExams(String searchQuery, String statusFilter) throws SQLException {
        String normalizedSearch = searchQuery == null ? "" : searchQuery.trim();
        String normalizedStatus = normalizeStatusFilter(statusFilter);
        return examDAO.findAllWithStats(normalizedSearch, normalizedStatus);
    }

    public Optional<Exam> getExamById(int examId) throws SQLException {
        return examDAO.findById(examId);
    }

    public List<Question> getAssignedQuestions(int examId) throws SQLException {
        return examDAO.findAssignedQuestions(examId);
    }

    public List<Question> getAvailableQuestionsForExam(int examId, String searchQuery, String category)
            throws SQLException {
        return examDAO.findAvailableActiveQuestions(examId, searchQuery, category);
    }

    public OperationResult createExam(String title,
                                      String description,
                                      String category,
                                      String instructions,
                                      String durationRaw,
                                      String startTimeRaw,
                                      String endTimeRaw,
                                      String marksPerQuestionRaw,
                                      String negativeMarksRaw,
                                      List<Integer> initialQuestionIds) {
        ParsedExam parsed = validateAndParse(
                title, description, category, instructions,
                durationRaw, startTimeRaw, endTimeRaw, marksPerQuestionRaw, negativeMarksRaw);
        if (parsed.errorMessage() != null) {
            return new OperationResult(OperationStatus.VALIDATION_ERROR, null, parsed.errorMessage());
        }

        try {
            int createdId = examDAO.createExamWithQuestions(parsed.exam(), initialQuestionIds);
            return new OperationResult(OperationStatus.CREATED, createdId, null);
        } catch (SQLException ex) {
            System.err.println("[ExamService] Database error creating exam: " + ex.getMessage());
            return new OperationResult(
                    OperationStatus.DATABASE_ERROR, null, "Unable to create exam due to a database error.");
        }
    }

    public OperationResult updateExam(int examId,
                                      String title,
                                      String description,
                                      String category,
                                      String instructions,
                                      String durationRaw,
                                      String startTimeRaw,
                                      String endTimeRaw,
                                      String marksPerQuestionRaw,
                                      String negativeMarksRaw) {
        if (examId <= 0) {
            return new OperationResult(OperationStatus.NOT_FOUND, null, "Exam not found.");
        }

        ParsedExam parsed = validateAndParse(
                title, description, category, instructions,
                durationRaw, startTimeRaw, endTimeRaw, marksPerQuestionRaw, negativeMarksRaw);
        if (parsed.errorMessage() != null) {
            return new OperationResult(OperationStatus.VALIDATION_ERROR, examId, parsed.errorMessage());
        }

        try {
            Optional<Exam> existingOpt = examDAO.findById(examId);
            if (existingOpt.isEmpty()) {
                return new OperationResult(OperationStatus.NOT_FOUND, null, "Exam not found.");
            }
            Exam existing = existingOpt.get();
            if (existing.getAttemptCount() > 0 || !existing.isDraft()) {
                return new OperationResult(
                        OperationStatus.INVALID_STATE,
                        examId,
                        "Only DRAFT exams with zero student attempts can be edited.");
            }

            Exam updated = parsed.exam();
            updated.setId(examId);
            examDAO.updateExamDetails(updated);
            return new OperationResult(OperationStatus.UPDATED, examId, null);
        } catch (SQLException ex) {
            System.err.println("[ExamService] Database error updating exam: " + ex.getMessage());
            return new OperationResult(
                    OperationStatus.DATABASE_ERROR, examId, "Unable to update exam due to a database error.");
        }
    }

    public OperationResult assignQuestions(int examId, List<Integer> questionIds) {
        if (examId <= 0) {
            return new OperationResult(OperationStatus.NOT_FOUND, null, "Exam not found.");
        }
        if (questionIds == null || questionIds.isEmpty()) {
            return new OperationResult(OperationStatus.VALIDATION_ERROR, examId, "Select at least one question to add.");
        }

        try {
            Optional<Exam> existingOpt = examDAO.findById(examId);
            if (existingOpt.isEmpty()) {
                return new OperationResult(OperationStatus.NOT_FOUND, null, "Exam not found.");
            }
            Exam existing = existingOpt.get();
            if (existing.getAttemptCount() > 0 || !existing.isDraft()) {
                return new OperationResult(
                        OperationStatus.INVALID_STATE,
                        examId,
                        "Questions can only be modified on DRAFT exams with no student attempts.");
            }

            int added = examDAO.assignQuestions(examId, questionIds);
            if (added == 0) {
                return new OperationResult(
                        OperationStatus.VALIDATION_ERROR,
                        examId,
                        "Selected questions are already assigned to this exam or are archived.");
            }
            return new OperationResult(OperationStatus.QUESTIONS_UPDATED, examId, null);
        } catch (SQLException ex) {
            System.err.println("[ExamService] Database error assigning questions: " + ex.getMessage());
            return new OperationResult(
                    OperationStatus.DATABASE_ERROR, examId, "Unable to assign questions due to a database error.");
        }
    }

    public OperationResult removeQuestion(int examId, int questionId) {
        if (examId <= 0 || questionId <= 0) {
            return new OperationResult(OperationStatus.NOT_FOUND, null, "Exam or question not found.");
        }

        try {
            Optional<Exam> existingOpt = examDAO.findById(examId);
            if (existingOpt.isEmpty()) {
                return new OperationResult(OperationStatus.NOT_FOUND, null, "Exam not found.");
            }
            Exam existing = existingOpt.get();
            if (existing.getAttemptCount() > 0 || !existing.isDraft()) {
                return new OperationResult(
                        OperationStatus.INVALID_STATE,
                        examId,
                        "Questions can only be removed from DRAFT exams with no student attempts.");
            }

            boolean removed = examDAO.removeQuestionFromExam(examId, questionId);
            if (!removed) {
                return new OperationResult(OperationStatus.NOT_FOUND, examId, "Question is not assigned to this exam.");
            }
            return new OperationResult(OperationStatus.QUESTIONS_UPDATED, examId, null);
        } catch (SQLException ex) {
            System.err.println("[ExamService] Database error removing question: " + ex.getMessage());
            return new OperationResult(
                    OperationStatus.DATABASE_ERROR, examId, "Unable to remove question due to a database error.");
        }
    }

    public OperationResult publishExam(int examId) {
        if (examId <= 0) {
            return new OperationResult(OperationStatus.NOT_FOUND, null, "Exam not found.");
        }
        try {
            Optional<Exam> existingOpt = examDAO.findById(examId);
            if (existingOpt.isEmpty()) {
                return new OperationResult(OperationStatus.NOT_FOUND, null, "Exam not found.");
            }
            Exam exam = existingOpt.get();
            if (exam.isPublished()) {
                return new OperationResult(OperationStatus.INVALID_STATE, examId, "Exam is already published.");
            }
            if (exam.getQuestionCount() <= 0) {
                return new OperationResult(
                        OperationStatus.INVALID_STATE,
                        examId,
                        "Exam must contain at least one question before it can be published.");
            }
            if (exam.getTotalMarks() == null || exam.getTotalMarks().compareTo(BigDecimal.ZERO) <= 0) {
                return new OperationResult(
                        OperationStatus.INVALID_STATE,
                        examId,
                        "Exam total marks must be greater than zero before publication.");
            }
            if (exam.getStartTime() == null || exam.getEndTime() == null
                    || !exam.getEndTime().isAfter(exam.getStartTime())) {
                return new OperationResult(
                        OperationStatus.INVALID_STATE,
                        examId,
                        "Exam must have a valid start and end schedule before publication.");
            }

            examDAO.updateStatus(examId, Exam.STATUS_PUBLISHED);
            return new OperationResult(OperationStatus.PUBLISHED, examId, null);
        } catch (SQLException ex) {
            System.err.println("[ExamService] Database error publishing exam: " + ex.getMessage());
            return new OperationResult(
                    OperationStatus.DATABASE_ERROR, examId, "Unable to publish exam due to a database error.");
        }
    }

    public OperationResult unpublishExam(int examId) {
        if (examId <= 0) {
            return new OperationResult(OperationStatus.NOT_FOUND, null, "Exam not found.");
        }
        try {
            Optional<Exam> existingOpt = examDAO.findById(examId);
            if (existingOpt.isEmpty()) {
                return new OperationResult(OperationStatus.NOT_FOUND, null, "Exam not found.");
            }
            Exam exam = existingOpt.get();
            if (!exam.isPublished()) {
                return new OperationResult(
                        OperationStatus.INVALID_STATE, examId, "Only PUBLISHED exams can be reverted to DRAFT.");
            }
            if (exam.getAttemptCount() > 0) {
                return new OperationResult(
                        OperationStatus.INVALID_STATE,
                        examId,
                        "Cannot unpublish an exam that already has student attempts. Close it instead.");
            }

            examDAO.updateStatus(examId, Exam.STATUS_DRAFT);
            return new OperationResult(OperationStatus.UNPUBLISHED, examId, null);
        } catch (SQLException ex) {
            System.err.println("[ExamService] Database error unpublishing exam: " + ex.getMessage());
            return new OperationResult(
                    OperationStatus.DATABASE_ERROR, examId, "Unable to unpublish exam due to a database error.");
        }
    }

    public OperationResult closeExam(int examId) {
        if (examId <= 0) {
            return new OperationResult(OperationStatus.NOT_FOUND, null, "Exam not found.");
        }
        try {
            Optional<Exam> existingOpt = examDAO.findById(examId);
            if (existingOpt.isEmpty()) {
                return new OperationResult(OperationStatus.NOT_FOUND, null, "Exam not found.");
            }
            Exam exam = existingOpt.get();
            if (exam.isClosed()) {
                return new OperationResult(OperationStatus.INVALID_STATE, examId, "Exam is already closed.");
            }

            examDAO.updateStatus(examId, Exam.STATUS_CLOSED);
            return new OperationResult(OperationStatus.CLOSED, examId, null);
        } catch (SQLException ex) {
            System.err.println("[ExamService] Database error closing exam: " + ex.getMessage());
            return new OperationResult(
                    OperationStatus.DATABASE_ERROR, examId, "Unable to close exam due to a database error.");
        }
    }

    public OperationResult deleteDraftExam(int examId) {
        if (examId <= 0) {
            return new OperationResult(OperationStatus.NOT_FOUND, null, "Exam not found.");
        }
        try {
            Optional<Exam> existingOpt = examDAO.findById(examId);
            if (existingOpt.isEmpty()) {
                return new OperationResult(OperationStatus.NOT_FOUND, null, "Exam not found.");
            }
            Exam exam = existingOpt.get();
            if (exam.getAttemptCount() > 0 || !exam.isDraft()) {
                return new OperationResult(
                        OperationStatus.INVALID_STATE,
                        examId,
                        "Only DRAFT exams with zero student attempts can be deleted. Close the exam instead to preserve records.");
            }

            boolean deleted = examDAO.deleteDraftExam(examId);
            return deleted
                    ? new OperationResult(OperationStatus.DELETED, examId, null)
                    : new OperationResult(OperationStatus.INVALID_STATE, examId, "Exam could not be deleted.");
        } catch (SQLException ex) {
            System.err.println("[ExamService] Database error deleting exam: " + ex.getMessage());
            return new OperationResult(
                    OperationStatus.DATABASE_ERROR, examId, "Unable to delete exam due to a database error.");
        }
    }

    /**
     * Computes total marks for display or verification based on assigned questions and marking config.
     */
    public static BigDecimal calculateTotalMarks(List<Question> assignedQuestions, BigDecimal marksPerQuestion) {
        if (assignedQuestions == null || assignedQuestions.isEmpty()) {
            return BigDecimal.ZERO;
        }
        if (marksPerQuestion != null) {
            return marksPerQuestion.multiply(BigDecimal.valueOf(assignedQuestions.size()));
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (Question q : assignedQuestions) {
            sum = sum.add(BigDecimal.valueOf(Math.max(0, q.getMarks())));
        }
        return sum;
    }

    private static String normalizeStatusFilter(String status) {
        if (status == null || status.isBlank()) {
            return "";
        }
        String upper = status.trim().toUpperCase(Locale.ROOT);
        return VALID_STATUSES.contains(upper) ? upper : "";
    }

    private static ParsedExam validateAndParse(String title,
                                               String description,
                                               String category,
                                               String instructions,
                                               String durationRaw,
                                               String startTimeRaw,
                                               String endTimeRaw,
                                               String marksPerQuestionRaw,
                                               String negativeMarksRaw) {
        String cleanTitle = trimToEmpty(title);
        String cleanDesc = trimToEmpty(description);
        String cleanCat = trimToEmpty(category);
        String cleanInst = trimToEmpty(instructions);

        if (cleanTitle.length() < MIN_TITLE_LENGTH || cleanTitle.length() > MAX_TITLE_LENGTH) {
            return new ParsedExam(null, "Exam title must be between "
                    + MIN_TITLE_LENGTH + " and " + MAX_TITLE_LENGTH + " characters.");
        }
        if (cleanDesc.length() > MAX_DESCRIPTION_LENGTH) {
            return new ParsedExam(null, "Description must not exceed " + MAX_DESCRIPTION_LENGTH + " characters.");
        }
        if (cleanCat.isEmpty()) {
            cleanCat = "General";
        } else if (cleanCat.length() < MIN_CATEGORY_LENGTH || cleanCat.length() > MAX_CATEGORY_LENGTH) {
            return new ParsedExam(null, "Subject/category must be between "
                    + MIN_CATEGORY_LENGTH + " and " + MAX_CATEGORY_LENGTH + " characters.");
        }
        if (cleanInst.length() > MAX_INSTRUCTIONS_LENGTH) {
            return new ParsedExam(null, "Instructions must not exceed " + MAX_INSTRUCTIONS_LENGTH + " characters.");
        }

        int durationMinutes;
        try {
            durationMinutes = Integer.parseInt(trimToEmpty(durationRaw));
        } catch (NumberFormatException ex) {
            return new ParsedExam(null, "Duration must be a whole number of minutes.");
        }
        if (durationMinutes < MIN_DURATION_MINUTES || durationMinutes > MAX_DURATION_MINUTES) {
            return new ParsedExam(null, "Duration must be between "
                    + MIN_DURATION_MINUTES + " and " + MAX_DURATION_MINUTES + " minutes.");
        }

        LocalDateTime startTime;
        LocalDateTime endTime;
        try {
            startTime = parseDateTime(startTimeRaw);
            endTime = parseDateTime(endTimeRaw);
        } catch (DateTimeParseException ex) {
            return new ParsedExam(null, "Please provide valid start and end date/times.");
        }
        if (startTime == null || endTime == null) {
            return new ParsedExam(null, "Both start date/time and end date/time are required.");
        }
        if (!endTime.isAfter(startTime)) {
            return new ParsedExam(null, "End date/time must be strictly after start date/time.");
        }

        BigDecimal marksPerQuestion = null;
        String mpqTrimmed = trimToEmpty(marksPerQuestionRaw);
        if (!mpqTrimmed.isEmpty()) {
            try {
                marksPerQuestion = new BigDecimal(mpqTrimmed);
            } catch (NumberFormatException ex) {
                return new ParsedExam(null, "Marks per question must be a valid positive number.");
            }
            if (marksPerQuestion.compareTo(BigDecimal.ZERO) <= 0
                    || marksPerQuestion.compareTo(MAX_MARKS_PER_QUESTION) > 0) {
                return new ParsedExam(null, "Marks per question must be greater than 0 and at most 100.");
            }
        }

        BigDecimal negativeMarks = BigDecimal.ZERO;
        String negTrimmed = trimToEmpty(negativeMarksRaw);
        if (!negTrimmed.isEmpty()) {
            try {
                negativeMarks = new BigDecimal(negTrimmed);
            } catch (NumberFormatException ex) {
                return new ParsedExam(null, "Negative marks must be a valid non-negative number.");
            }
            if (negativeMarks.compareTo(BigDecimal.ZERO) < 0
                    || negativeMarks.compareTo(MAX_NEGATIVE_MARKS) > 0) {
                return new ParsedExam(null, "Negative marks must be between 0 and 50.");
            }
        }

        if (marksPerQuestion != null && negativeMarks.compareTo(marksPerQuestion) > 0) {
            return new ParsedExam(null, "Negative marks cannot exceed marks per question.");
        }

        Exam exam = new Exam();
        exam.setTitle(cleanTitle);
        exam.setDescription(cleanDesc.isEmpty() ? null : cleanDesc);
        exam.setCategory(cleanCat);
        exam.setInstructions(cleanInst.isEmpty() ? null : cleanInst);
        exam.setDurationMinutes(durationMinutes);
        exam.setStartTime(startTime);
        exam.setEndTime(endTime);
        exam.setMarksPerQuestion(marksPerQuestion);
        exam.setNegativeMarks(negativeMarks);
        exam.setTotalMarks(BigDecimal.ZERO);
        exam.setStatus(Exam.STATUS_DRAFT);
        return new ParsedExam(exam, null);
    }

    private static LocalDateTime parseDateTime(String raw) {
        String trimmed = trimToEmpty(raw);
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(trimmed, HTML_DATETIME_LOCAL);
        } catch (DateTimeParseException ex) {
            return LocalDateTime.parse(trimmed);
        }
    }

    private static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private record ParsedExam(Exam exam, String errorMessage) {
    }
}
