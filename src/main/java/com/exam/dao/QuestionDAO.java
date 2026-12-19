package com.exam.dao;

import com.exam.model.Question;
import com.exam.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * JDBC Data Access Object for {@link Question} bank operations.
 */
public class QuestionDAO {

    private static final String SQL_FIND_BY_ID =
            "SELECT q.id, q.question_text, q.option_a, q.option_b, q.option_c, q.option_d, "
                    + "q.correct_option, q.marks, q.category, q.difficulty, q.is_active, q.created_at, "
                    + "(EXISTS (SELECT 1 FROM exam_questions eq WHERE eq.question_id = q.id) "
                    + " OR EXISTS (SELECT 1 FROM student_answers sa WHERE sa.question_id = q.id)) AS in_use "
                    + "FROM questions q WHERE q.id = ?";

    private static final String SQL_INSERT =
            "INSERT INTO questions (question_text, option_a, option_b, option_c, option_d, "
                    + "correct_option, marks, category, difficulty, is_active) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE)";

    private static final String SQL_UPDATE_IN_PLACE =
            "UPDATE questions SET question_text = ?, option_a = ?, option_b = ?, option_c = ?, option_d = ?, "
                    + "correct_option = ?, marks = ?, category = ?, difficulty = ? WHERE id = ?";

    private static final String SQL_SET_ACTIVE =
            "UPDATE questions SET is_active = ? WHERE id = ?";

    private static final String SQL_DELETE_BY_ID =
            "DELETE FROM questions WHERE id = ?";

    private static final String SQL_DISTINCT_CATEGORIES =
            "SELECT DISTINCT category FROM questions ORDER BY category ASC";

    private static final String SQL_COUNT_ANY =
            "SELECT COUNT(*) FROM questions";

    private static final String SQL_IS_REFERENCED_IN_EXAM_QUESTIONS =
            "SELECT 1 FROM exam_questions WHERE question_id = ? LIMIT 1";

    private static final String SQL_IS_REFERENCED_IN_STUDENT_ANSWERS =
            "SELECT 1 FROM student_answers WHERE question_id = ? LIMIT 1";

    private static final String SQL_HAS_ATTEMPTED_EXAM_REFERENCE =
            "SELECT 1 FROM exam_questions eq "
                    + "INNER JOIN exam_attempts ea ON ea.exam_id = eq.exam_id "
                    + "WHERE eq.question_id = ? LIMIT 1";

    @FunctionalInterface
    public interface ConnectionSupplier {
        Connection getConnection() throws SQLException;
    }

    private final ConnectionSupplier connectionSupplier;

    public QuestionDAO() {
        this(DBConnection::getConnection);
    }

    public QuestionDAO(ConnectionSupplier connectionSupplier) {
        this.connectionSupplier = Objects.requireNonNull(connectionSupplier, "connectionSupplier must not be null");
    }

    public List<Question> findQuestions(String searchQuery,
                                        String category,
                                        String difficulty,
                                        boolean includeArchived,
                                        int limit,
                                        int offset) throws SQLException {
        List<Object> params = new ArrayList<>();
        String whereClause = buildWhereClause(searchQuery, category, difficulty, includeArchived, params);

        String sql = "SELECT q.id, q.question_text, q.option_a, q.option_b, q.option_c, q.option_d, "
                + "q.correct_option, q.marks, q.category, q.difficulty, q.is_active, q.created_at, "
                + "(EXISTS (SELECT 1 FROM exam_questions eq WHERE eq.question_id = q.id) "
                + " OR EXISTS (SELECT 1 FROM student_answers sa WHERE sa.question_id = q.id)) AS in_use "
                + "FROM questions q "
                + whereClause
                + " ORDER BY q.id DESC LIMIT ? OFFSET ?";

        List<Question> results = new ArrayList<>();
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = bindParams(ps, params);
            ps.setInt(idx++, limit);
            ps.setInt(idx, offset);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapQuestion(rs));
                }
            }
        }
        return results;
    }

    public int countQuestions(String searchQuery,
                              String category,
                              String difficulty,
                              boolean includeArchived) throws SQLException {
        List<Object> params = new ArrayList<>();
        String whereClause = buildWhereClause(searchQuery, category, difficulty, includeArchived, params);
        String sql = "SELECT COUNT(*) FROM questions q " + whereClause;

        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int countAllQuestions() throws SQLException {
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_COUNT_ANY);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public List<String> findDistinctCategories() throws SQLException {
        List<String> categories = new ArrayList<>();
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_DISTINCT_CATEGORIES);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String cat = rs.getString(1);
                if (cat != null && !cat.isBlank()) {
                    categories.add(cat);
                }
            }
        }
        return categories;
    }

    public Optional<Question> findById(int id) throws SQLException {
        if (id <= 0) {
            return Optional.empty();
        }
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapQuestion(rs)) : Optional.empty();
            }
        }
    }

    public int create(Question question) throws SQLException {
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            bindQuestionWriteParams(ps, question);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("Creating question failed; no generated ID returned.");
            }
        }
    }

    public boolean updateInPlace(Question question) throws SQLException {
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_IN_PLACE)) {
            int idx = bindQuestionWriteParams(ps, question);
            ps.setInt(idx, question.getId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Preserves historical exam integrity by archiving the existing question row
     * and inserting the edited details as a new active question inside one transaction.
     */
    public int archiveAndCreateVersion(int oldQuestionId, Question updatedQuestion) throws SQLException {
        try (Connection conn = connectionSupplier.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement archivePs = conn.prepareStatement(SQL_SET_ACTIVE)) {
                    archivePs.setBoolean(1, false);
                    archivePs.setInt(2, oldQuestionId);
                    if (archivePs.executeUpdate() == 0) {
                        throw new SQLException("Question #" + oldQuestionId + " no longer exists.");
                    }
                }

                int newId;
                try (PreparedStatement insertPs = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
                    bindQuestionWriteParams(insertPs, updatedQuestion);
                    insertPs.executeUpdate();
                    try (ResultSet keys = insertPs.getGeneratedKeys()) {
                        if (keys.next()) {
                            newId = keys.getInt(1);
                        } else {
                            throw new SQLException("Creating versioned question failed; no generated ID returned.");
                        }
                    }
                }

                conn.commit();
                return newId;
            } catch (SQLException | RuntimeException ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(originalAutoCommit);
                } catch (SQLException ignored) {
                    // Preserve primary outcome.
                }
            }
        }
    }

    public boolean isReferencedInExamQuestions(int questionId) throws SQLException {
        return existsById(SQL_IS_REFERENCED_IN_EXAM_QUESTIONS, questionId);
    }

    public boolean isReferencedInStudentAnswers(int questionId) throws SQLException {
        return existsById(SQL_IS_REFERENCED_IN_STUDENT_ANSWERS, questionId);
    }

    public boolean hasAttemptedExamReference(int questionId) throws SQLException {
        return existsById(SQL_HAS_ATTEMPTED_EXAM_REFERENCE, questionId);
    }

    public boolean deleteById(int questionId) throws SQLException {
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_DELETE_BY_ID)) {
            ps.setInt(1, questionId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean setActiveStatus(int questionId, boolean active) throws SQLException {
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_SET_ACTIVE)) {
            ps.setBoolean(1, active);
            ps.setInt(2, questionId);
            return ps.executeUpdate() > 0;
        }
    }

    private boolean existsById(String sql, int id) throws SQLException {
        if (id <= 0) {
            return false;
        }
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static int bindQuestionWriteParams(PreparedStatement ps, Question q) throws SQLException {
        int idx = 1;
        ps.setString(idx++, q.getQuestionText());
        ps.setString(idx++, q.getOptionA());
        ps.setString(idx++, q.getOptionB());
        ps.setString(idx++, q.getOptionC());
        ps.setString(idx++, q.getOptionD());
        ps.setString(idx++, q.getCorrectOption());
        ps.setInt(idx++, q.getMarks());
        ps.setString(idx++, q.getCategory());
        ps.setString(idx++, q.getDifficulty());
        return idx;
    }

    private static String buildWhereClause(String searchQuery,
                                           String category,
                                           String difficulty,
                                           boolean includeArchived,
                                           List<Object> params) {
        List<String> clauses = new ArrayList<>();

        if (!includeArchived) {
            clauses.add("q.is_active = TRUE");
        }
        if (searchQuery != null && !searchQuery.isBlank()) {
            String escaped = escapeLike(searchQuery.trim().toLowerCase(Locale.ROOT));
            clauses.add("(LOWER(q.question_text) LIKE ? ESCAPE '!' OR LOWER(q.category) LIKE ? ESCAPE '!')");
            String pattern = "%" + escaped + "%";
            params.add(pattern);
            params.add(pattern);
        }
        if (category != null && !category.isBlank()) {
            clauses.add("q.category = ?");
            params.add(category.trim());
        }
        if (difficulty != null && !difficulty.isBlank()) {
            clauses.add("q.difficulty = ?");
            params.add(difficulty.trim().toUpperCase(Locale.ROOT));
        }

        if (clauses.isEmpty()) {
            return "";
        }
        return "WHERE " + String.join(" AND ", clauses);
    }

    private static int bindParams(PreparedStatement ps, List<Object> params) throws SQLException {
        int idx = 1;
        for (Object param : params) {
            ps.setObject(idx++, param);
        }
        return idx;
    }

    private static String escapeLike(String value) {
        return value.replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }

    private static Question mapQuestion(ResultSet rs) throws SQLException {
        Question q = new Question(
                rs.getInt("id"),
                rs.getString("question_text"),
                rs.getString("option_a"),
                rs.getString("option_b"),
                rs.getString("option_c"),
                rs.getString("option_d"),
                rs.getString("correct_option"),
                rs.getInt("marks"),
                rs.getString("category"),
                rs.getString("difficulty"),
                rs.getBoolean("is_active"),
                rs.getTimestamp("created_at"));
        q.setReferencedInExamOrAttempt(rs.getBoolean("in_use"));
        return q;
    }
}
