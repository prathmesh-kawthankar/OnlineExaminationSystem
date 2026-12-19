package com.exam.service;

import com.exam.dao.QuestionDAO;
import com.exam.model.Question;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Business logic layer for Question Bank CRUD, search, pagination, and historical integrity protection.
 */
public class QuestionService {

    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 50;

    private static final int MIN_QUESTION_TEXT_LENGTH = 5;
    private static final int MAX_QUESTION_TEXT_LENGTH = 2000;
    private static final int MAX_OPTION_LENGTH = 500;
    private static final int MIN_CATEGORY_LENGTH = 2;
    private static final int MAX_CATEGORY_LENGTH = 100;
    private static final int MIN_MARKS = 1;
    private static final int MAX_MARKS = 100;

    private static final Set<String> VALID_OPTIONS = Set.of("A", "B", "C", "D");
    private static final Set<String> VALID_DIFFICULTIES = Set.of("EASY", "MEDIUM", "HARD");

    private final QuestionDAO questionDAO;

    public QuestionService() {
        this(new QuestionDAO());
    }

    public QuestionService(QuestionDAO questionDAO) {
        this.questionDAO = Objects.requireNonNull(questionDAO, "questionDAO must not be null");
    }

    public enum OperationStatus {
        CREATED,
        UPDATED,
        VERSIONED_NEW_QUESTION,
        DELETED,
        ARCHIVED,
        RESTORED,
        VALIDATION_ERROR,
        NOT_FOUND,
        IN_USE,
        DATABASE_ERROR
    }

    public record OperationResult(OperationStatus status, Integer questionId, String message) {
        public boolean isSuccess() {
            return status == OperationStatus.CREATED
                    || status == OperationStatus.UPDATED
                    || status == OperationStatus.VERSIONED_NEW_QUESTION
                    || status == OperationStatus.DELETED
                    || status == OperationStatus.ARCHIVED
                    || status == OperationStatus.RESTORED;
        }
    }

    public record QuestionPage(List<Question> questions,
                               int totalFilteredCount,
                               int totalBankCount,
                               int currentPage,
                               int totalPages,
                               int pageSize,
                               List<String> categories) {
    }

    public QuestionPage getQuestionsPage(String searchQuery,
                                         String category,
                                         String difficulty,
                                         boolean includeArchived,
                                         int requestedPage,
                                         int requestedPageSize) throws SQLException {
        String normalizedSearch = searchQuery == null ? "" : searchQuery.trim();
        String normalizedCategory = category == null ? "" : category.trim();
        String normalizedDifficulty = normalizeFilterDifficulty(difficulty);

        int pageSize = Math.max(1, Math.min(requestedPageSize, MAX_PAGE_SIZE));
        int totalFiltered = questionDAO.countQuestions(
                normalizedSearch, normalizedCategory, normalizedDifficulty, includeArchived);
        int totalBank = questionDAO.countAllQuestions();
        int totalPages = totalFiltered == 0 ? 1 : (int) Math.ceil((double) totalFiltered / pageSize);
        int currentPage = Math.max(1, Math.min(requestedPage, totalPages));
        int offset = (currentPage - 1) * pageSize;

        List<Question> items = questionDAO.findQuestions(
                normalizedSearch, normalizedCategory, normalizedDifficulty, includeArchived, pageSize, offset);
        List<String> categories = questionDAO.findDistinctCategories();

        return new QuestionPage(items, totalFiltered, totalBank, currentPage, totalPages, pageSize, categories);
    }

    public Optional<Question> getQuestionById(int id) throws SQLException {
        return questionDAO.findById(id);
    }

    public boolean isLinkedToAttemptedExam(int questionId) throws SQLException {
        return questionDAO.isReferencedInStudentAnswers(questionId)
                || questionDAO.hasAttemptedExamReference(questionId);
    }

    public OperationResult createQuestion(String questionText,
                                          String optionA,
                                          String optionB,
                                          String optionC,
                                          String optionD,
                                          String correctOption,
                                          String marksRaw,
                                          String category,
                                          String difficulty) {
        ParsedQuestion parsed = validateAndParse(
                questionText, optionA, optionB, optionC, optionD, correctOption, marksRaw, category, difficulty);
        if (parsed.errorMessage() != null) {
            return new OperationResult(OperationStatus.VALIDATION_ERROR, null, parsed.errorMessage());
        }

        try {
            int createdId = questionDAO.create(parsed.question());
            return new OperationResult(OperationStatus.CREATED, createdId, null);
        } catch (SQLException ex) {
            System.err.println("[QuestionService] Database error creating question: " + ex.getMessage());
            return new OperationResult(
                    OperationStatus.DATABASE_ERROR,
                    null,
                    "Unable to save the question due to a database error. Please try again.");
        }
    }

    public OperationResult updateQuestion(int id,
                                          String questionText,
                                          String optionA,
                                          String optionB,
                                          String optionC,
                                          String optionD,
                                          String correctOption,
                                          String marksRaw,
                                          String category,
                                          String difficulty) {
        if (id <= 0) {
            return new OperationResult(OperationStatus.NOT_FOUND, null, "Question not found.");
        }

        ParsedQuestion parsed = validateAndParse(
                questionText, optionA, optionB, optionC, optionD, correctOption, marksRaw, category, difficulty);
        if (parsed.errorMessage() != null) {
            return new OperationResult(OperationStatus.VALIDATION_ERROR, id, parsed.errorMessage());
        }

        try {
            Optional<Question> existingOpt = questionDAO.findById(id);
            if (existingOpt.isEmpty()) {
                return new OperationResult(OperationStatus.NOT_FOUND, null, "The selected question no longer exists.");
            }

            Question updated = parsed.question();
            updated.setId(id);

            // Preserve historical exam results if this question has been used in attempts or answers.
            boolean usedInHistory = questionDAO.isReferencedInStudentAnswers(id)
                    || questionDAO.hasAttemptedExamReference(id)
                    || questionDAO.isReferencedInExamQuestions(id);

            if (usedInHistory) {
                int newQuestionId = questionDAO.archiveAndCreateVersion(id, updated);
                return new OperationResult(
                        OperationStatus.VERSIONED_NEW_QUESTION,
                        newQuestionId,
                        "Question #" + id + " is referenced by an exam or attempt. "
                                + "The original record was archived to preserve exam integrity, "
                                + "and your edits were saved as new question #" + newQuestionId + ".");
            }

            questionDAO.updateInPlace(updated);
            return new OperationResult(OperationStatus.UPDATED, id, null);
        } catch (SQLException ex) {
            System.err.println("[QuestionService] Database error updating question: " + ex.getMessage());
            return new OperationResult(
                    OperationStatus.DATABASE_ERROR,
                    id,
                    "Unable to update the question due to a database error. Please try again.");
        }
    }

    public OperationResult deleteQuestion(int id) {
        if (id <= 0) {
            return new OperationResult(OperationStatus.NOT_FOUND, null, "Question not found.");
        }

        try {
            if (questionDAO.findById(id).isEmpty()) {
                return new OperationResult(OperationStatus.NOT_FOUND, null, "The selected question no longer exists.");
            }

            if (questionDAO.isReferencedInExamQuestions(id) || questionDAO.isReferencedInStudentAnswers(id)) {
                return new OperationResult(
                        OperationStatus.IN_USE,
                        id,
                        "Cannot delete question #" + id + " because it is already linked to an exam or historical student answers. Archive it instead to hide it from future exams.");
            }

            boolean deleted = questionDAO.deleteById(id);
            return deleted
                    ? new OperationResult(OperationStatus.DELETED, id, null)
                    : new OperationResult(OperationStatus.NOT_FOUND, null, "The selected question no longer exists.");
        } catch (SQLException ex) {
            System.err.println("[QuestionService] Database error deleting question: " + ex.getMessage());
            return new OperationResult(
                    OperationStatus.DATABASE_ERROR,
                    id,
                    "Unable to delete the question due to a database error. Please try again.");
        }
    }

    public OperationResult archiveQuestion(int id) {
        return setActiveStatus(id, false);
    }

    public OperationResult restoreQuestion(int id) {
        return setActiveStatus(id, true);
    }

    private OperationResult setActiveStatus(int id, boolean active) {
        if (id <= 0) {
            return new OperationResult(OperationStatus.NOT_FOUND, null, "Question not found.");
        }
        try {
            boolean updated = questionDAO.setActiveStatus(id, active);
            if (!updated) {
                return new OperationResult(OperationStatus.NOT_FOUND, null, "The selected question no longer exists.");
            }
            return new OperationResult(
                    active ? OperationStatus.RESTORED : OperationStatus.ARCHIVED,
                    id,
                    null);
        } catch (SQLException ex) {
            System.err.println("[QuestionService] Database error updating question status: " + ex.getMessage());
            return new OperationResult(
                    OperationStatus.DATABASE_ERROR,
                    id,
                    "Unable to update question status due to a database error.");
        }
    }

    private static String normalizeFilterDifficulty(String difficulty) {
        if (difficulty == null || difficulty.isBlank()) {
            return "";
        }
        String upper = difficulty.trim().toUpperCase(Locale.ROOT);
        return VALID_DIFFICULTIES.contains(upper) ? upper : "";
    }

    private static ParsedQuestion validateAndParse(String questionText,
                                                   String optionA,
                                                   String optionB,
                                                   String optionC,
                                                   String optionD,
                                                   String correctOption,
                                                   String marksRaw,
                                                   String category,
                                                   String difficulty) {
        String text = trimToEmpty(questionText);
        String a = trimToEmpty(optionA);
        String b = trimToEmpty(optionB);
        String c = trimToEmpty(optionC);
        String d = trimToEmpty(optionD);
        String correct = trimToEmpty(correctOption).toUpperCase(Locale.ROOT);
        String cat = trimToEmpty(category);
        String diff = trimToEmpty(difficulty).toUpperCase(Locale.ROOT);

        if (text.length() < MIN_QUESTION_TEXT_LENGTH || text.length() > MAX_QUESTION_TEXT_LENGTH) {
            return new ParsedQuestion(null, "Question text must be between "
                    + MIN_QUESTION_TEXT_LENGTH + " and " + MAX_QUESTION_TEXT_LENGTH + " characters.");
        }
        if (a.isEmpty() || b.isEmpty() || c.isEmpty() || d.isEmpty()) {
            return new ParsedQuestion(null, "All four options (A, B, C, and D) are required.");
        }
        if (a.length() > MAX_OPTION_LENGTH || b.length() > MAX_OPTION_LENGTH
                || c.length() > MAX_OPTION_LENGTH || d.length() > MAX_OPTION_LENGTH) {
            return new ParsedQuestion(null, "Each option must not exceed " + MAX_OPTION_LENGTH + " characters.");
        }
        if (!VALID_OPTIONS.contains(correct)) {
            return new ParsedQuestion(null, "Correct answer must be one of A, B, C, or D.");
        }
        if (cat.isEmpty()) {
            cat = "General";
        } else if (cat.length() < MIN_CATEGORY_LENGTH || cat.length() > MAX_CATEGORY_LENGTH) {
            return new ParsedQuestion(null, "Subject/category must be between "
                    + MIN_CATEGORY_LENGTH + " and " + MAX_CATEGORY_LENGTH + " characters.");
        }
        if (diff.isEmpty()) {
            diff = "MEDIUM";
        } else if (!VALID_DIFFICULTIES.contains(diff)) {
            return new ParsedQuestion(null, "Difficulty must be EASY, MEDIUM, or HARD.");
        }

        int marks;
        if (marksRaw == null || marksRaw.isBlank()) {
            marks = 1;
        } else {
            try {
                marks = Integer.parseInt(marksRaw.trim());
            } catch (NumberFormatException ex) {
                return new ParsedQuestion(null, "Marks must be a whole number between " + MIN_MARKS + " and " + MAX_MARKS + ".");
            }
            if (marks < MIN_MARKS || marks > MAX_MARKS) {
                return new ParsedQuestion(null, "Marks must be between " + MIN_MARKS + " and " + MAX_MARKS + ".");
            }
        }

        Question q = new Question();
        q.setQuestionText(text);
        q.setOptionA(a);
        q.setOptionB(b);
        q.setOptionC(c);
        q.setOptionD(d);
        q.setCorrectOption(correct);
        q.setMarks(marks);
        q.setCategory(cat);
        q.setDifficulty(diff);
        q.setActive(true);
        return new ParsedQuestion(q, null);
    }

    private static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private record ParsedQuestion(Question question, String errorMessage) {
    }
}
