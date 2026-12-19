package com.exam.dao;

import com.exam.model.Exam;
import com.exam.model.Question;
import com.exam.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * JDBC Data Access Object for {@link Exam} and {@code exam_questions} persistence.
 */
public class ExamDAO {

    private static final String BASE_EXAM_SELECT =
            "SELECT e.id, e.title, e.description, e.category, e.instructions, "
                    + "e.duration_minutes, e.start_time, e.end_time, e.total_marks, "
                    + "e.marks_per_question, e.negative_marks, e.status, e.created_at, "
                    + "(SELECT COUNT(*) FROM exam_questions eq WHERE eq.exam_id = e.id) AS question_count, "
                    + "(SELECT COUNT(*) FROM exam_attempts ea WHERE ea.exam_id = e.id) AS attempt_count "
                    + "FROM exams e ";

    private static final String SQL_FIND_BY_ID = BASE_EXAM_SELECT + "WHERE e.id = ?";

    private static final String SQL_INSERT_EXAM =
            "INSERT INTO exams (title, description, category, instructions, duration_minutes, "
                    + "start_time, end_time, total_marks, marks_per_question, negative_marks, status) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE_EXAM =
            "UPDATE exams SET title = ?, description = ?, category = ?, instructions = ?, "
                    + "duration_minutes = ?, start_time = ?, end_time = ?, "
                    + "marks_per_question = ?, negative_marks = ? WHERE id = ?";

    private static final String SQL_UPDATE_STATUS =
            "UPDATE exams SET status = ? WHERE id = ?";

    private static final String SQL_DELETE_DRAFT_IF_NO_ATTEMPTS =
            "DELETE FROM exams WHERE id = ? AND status = 'DRAFT' "
                    + "AND NOT EXISTS (SELECT 1 FROM exam_attempts ea WHERE ea.exam_id = exams.id)";

    private static final String SQL_FIND_ASSIGNED_QUESTIONS =
            "SELECT q.id, q.question_text, q.option_a, q.option_b, q.option_c, q.option_d, "
                    + "q.correct_option, q.marks, q.category, q.difficulty, q.is_active, q.created_at "
                    + "FROM exam_questions eq "
                    + "INNER JOIN questions q ON q.id = eq.question_id "
                    + "WHERE eq.exam_id = ? "
                    + "ORDER BY eq.question_order ASC, eq.id ASC";

    private static final String SQL_EXISTING_QUESTION_IDS =
            "SELECT question_id FROM exam_questions WHERE exam_id = ?";

    private static final String SQL_MAX_QUESTION_ORDER =
            "SELECT COALESCE(MAX(question_order), 0) FROM exam_questions WHERE exam_id = ?";

    private static final String SQL_IS_ACTIVE_QUESTION =
            "SELECT 1 FROM questions WHERE id = ? AND is_active = TRUE LIMIT 1";

    private static final String SQL_INSERT_EXAM_QUESTION =
            "INSERT INTO exam_questions (exam_id, question_id, question_order) VALUES (?, ?, ?)";

    private static final String SQL_REMOVE_EXAM_QUESTION =
            "DELETE FROM exam_questions WHERE exam_id = ? AND question_id = ?";

    private static final String SQL_EXAM_MARKING_INFO =
            "SELECT marks_per_question FROM exams WHERE id = ?";

    private static final String SQL_RECALC_FIXED_MARKS =
            "SELECT COUNT(*) AS q_count FROM exam_questions WHERE exam_id = ?";

    private static final String SQL_RECALC_QUESTION_MARKS =
            "SELECT COALESCE(SUM(q.marks), 0) AS sum_marks "
                    + "FROM exam_questions eq INNER JOIN questions q ON q.id = eq.question_id "
                    + "WHERE eq.exam_id = ?";

    private static final String SQL_UPDATE_TOTAL_MARKS =
            "UPDATE exams SET total_marks = ? WHERE id = ?";

    @FunctionalInterface
    public interface ConnectionSupplier {
        Connection getConnection() throws SQLException;
    }

    private final ConnectionSupplier connectionSupplier;

    public ExamDAO() {
        this(DBConnection::getConnection);
    }

    public ExamDAO(ConnectionSupplier connectionSupplier) {
        this.connectionSupplier = Objects.requireNonNull(connectionSupplier, "connectionSupplier must not be null");
    }

    public List<Exam> findAllWithStats(String searchQuery, String statusFilter) throws SQLException {
        List<String> clauses = new ArrayList<>();
        List<Object> params = new ArrayList<>();

        if (searchQuery != null && !searchQuery.isBlank()) {
            String escaped = escapeLike(searchQuery.trim().toLowerCase(Locale.ROOT));
            String pattern = "%" + escaped + "%";
            clauses.add("(LOWER(e.title) LIKE ? ESCAPE '!' OR LOWER(e.category) LIKE ? ESCAPE '!')");
            params.add(pattern);
            params.add(pattern);
        }
        if (statusFilter != null && !statusFilter.isBlank()) {
            clauses.add("e.status = ?");
            params.add(statusFilter.trim().toUpperCase(Locale.ROOT));
        }

        String where = clauses.isEmpty() ? "" : "WHERE " + String.join(" AND ", clauses) + " ";
        String sql = BASE_EXAM_SELECT + where + "ORDER BY e.id DESC";

        List<Exam> exams = new ArrayList<>();
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    exams.add(mapExam(rs));
                }
            }
        }
        return exams;
    }

    public Optional<Exam> findById(int id) throws SQLException {
        if (id <= 0) {
            return Optional.empty();
        }
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapExam(rs)) : Optional.empty();
            }
        }
    }

    public List<Question> findAssignedQuestions(int examId) throws SQLException {
        List<Question> questions = new ArrayList<>();
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_ASSIGNED_QUESTIONS)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    questions.add(mapQuestion(rs));
                }
            }
        }
        return questions;
    }

    public List<Question> findAvailableActiveQuestions(int examId, String searchQuery, String category)
            throws SQLException {
        List<String> clauses = new ArrayList<>();
        List<Object> params = new ArrayList<>();

        clauses.add("q.is_active = TRUE");
        if (examId > 0) {
            clauses.add("NOT EXISTS (SELECT 1 FROM exam_questions eq WHERE eq.exam_id = ? AND eq.question_id = q.id)");
            params.add(examId);
        }
        if (searchQuery != null && !searchQuery.isBlank()) {
            String escaped = escapeLike(searchQuery.trim().toLowerCase(Locale.ROOT));
            String pattern = "%" + escaped + "%";
            clauses.add("(LOWER(q.question_text) LIKE ? ESCAPE '!' OR LOWER(q.category) LIKE ? ESCAPE '!')");
            params.add(pattern);
            params.add(pattern);
        }
        if (category != null && !category.isBlank()) {
            clauses.add("q.category = ?");
            params.add(category.trim());
        }

        String sql = "SELECT q.id, q.question_text, q.option_a, q.option_b, q.option_c, q.option_d, "
                + "q.correct_option, q.marks, q.category, q.difficulty, q.is_active, q.created_at "
                + "FROM questions q WHERE " + String.join(" AND ", clauses) + " ORDER BY q.id DESC";

        List<Question> questions = new ArrayList<>();
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    questions.add(mapQuestion(rs));
                }
            }
        }
        return questions;
    }

    /**
     * Creates a DRAFT exam and assigns initial active questions atomically inside one transaction.
     */
    public int createExamWithQuestions(Exam exam, List<Integer> questionIds) throws SQLException {
        try (Connection conn = connectionSupplier.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int examId;
                try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_EXAM, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, exam.getTitle());
                    ps.setString(2, exam.getDescription());
                    ps.setString(3, exam.getCategory());
                    ps.setString(4, exam.getInstructions());
                    ps.setInt(5, exam.getDurationMinutes());
                    ps.setTimestamp(6, Timestamp.valueOf(exam.getStartTime()));
                    ps.setTimestamp(7, Timestamp.valueOf(exam.getEndTime()));
                    ps.setBigDecimal(8, BigDecimal.ZERO);
                    if (exam.getMarksPerQuestion() != null) {
                        ps.setBigDecimal(9, exam.getMarksPerQuestion());
                    } else {
                        ps.setNull(9, Types.DECIMAL);
                    }
                    ps.setBigDecimal(10, exam.getNegativeMarks());
                    ps.setString(11, Exam.STATUS_DRAFT);
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            examId = keys.getInt(1);
                        } else {
                            throw new SQLException("Creating exam failed; no generated ID returned.");
                        }
                    }
                }

                if (questionIds != null && !questionIds.isEmpty()) {
                    insertQuestionsIntoExam(conn, examId, questionIds);
                }
                recalculateAndUpdateTotalMarks(conn, examId, exam.getMarksPerQuestion());

                conn.commit();
                return examId;
            } catch (SQLException | RuntimeException ex) {
                rollbackSafely(conn, ex);
                throw ex;
            } finally {
                restoreAutoCommit(conn, originalAutoCommit);
            }
        }
    }

    public boolean updateExamDetails(Exam exam) throws SQLException {
        try (Connection conn = connectionSupplier.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                boolean updated;
                try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_EXAM)) {
                    ps.setString(1, exam.getTitle());
                    ps.setString(2, exam.getDescription());
                    ps.setString(3, exam.getCategory());
                    ps.setString(4, exam.getInstructions());
                    ps.setInt(5, exam.getDurationMinutes());
                    ps.setTimestamp(6, Timestamp.valueOf(exam.getStartTime()));
                    ps.setTimestamp(7, Timestamp.valueOf(exam.getEndTime()));
                    if (exam.getMarksPerQuestion() != null) {
                        ps.setBigDecimal(8, exam.getMarksPerQuestion());
                    } else {
                        ps.setNull(8, Types.DECIMAL);
                    }
                    ps.setBigDecimal(9, exam.getNegativeMarks());
                    ps.setInt(10, exam.getId());
                    updated = ps.executeUpdate() > 0;
                }

                if (updated) {
                    recalculateAndUpdateTotalMarks(conn, exam.getId(), exam.getMarksPerQuestion());
                }

                conn.commit();
                return updated;
            } catch (SQLException | RuntimeException ex) {
                rollbackSafely(conn, ex);
                throw ex;
            } finally {
                restoreAutoCommit(conn, originalAutoCommit);
            }
        }
    }

    public int assignQuestions(int examId, List<Integer> questionIds) throws SQLException {
        if (questionIds == null || questionIds.isEmpty()) {
            return 0;
        }
        try (Connection conn = connectionSupplier.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int addedCount = insertQuestionsIntoExam(conn, examId, questionIds);
                BigDecimal marksPerQuestion = fetchMarksPerQuestion(conn, examId);
                recalculateAndUpdateTotalMarks(conn, examId, marksPerQuestion);

                conn.commit();
                return addedCount;
            } catch (SQLException | RuntimeException ex) {
                rollbackSafely(conn, ex);
                throw ex;
            } finally {
                restoreAutoCommit(conn, originalAutoCommit);
            }
        }
    }

    public boolean removeQuestionFromExam(int examId, int questionId) throws SQLException {
        try (Connection conn = connectionSupplier.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                boolean removed;
                try (PreparedStatement ps = conn.prepareStatement(SQL_REMOVE_EXAM_QUESTION)) {
                    ps.setInt(1, examId);
                    ps.setInt(2, questionId);
                    removed = ps.executeUpdate() > 0;
                }
                if (removed) {
                    BigDecimal marksPerQuestion = fetchMarksPerQuestion(conn, examId);
                    recalculateAndUpdateTotalMarks(conn, examId, marksPerQuestion);
                }
                conn.commit();
                return removed;
            } catch (SQLException | RuntimeException ex) {
                rollbackSafely(conn, ex);
                throw ex;
            } finally {
                restoreAutoCommit(conn, originalAutoCommit);
            }
        }
    }

    public boolean updateStatus(int examId, String newStatus) throws SQLException {
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_STATUS)) {
            ps.setString(1, newStatus);
            ps.setInt(2, examId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteDraftExam(int examId) throws SQLException {
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_DELETE_DRAFT_IF_NO_ATTEMPTS)) {
            ps.setInt(1, examId);
            return ps.executeUpdate() > 0;
        }
    }

    private int insertQuestionsIntoExam(Connection conn, int examId, List<Integer> questionIds) throws SQLException {
        Set<Integer> existingIds = new LinkedHashSet<>();
        try (PreparedStatement ps = conn.prepareStatement(SQL_EXISTING_QUESTION_IDS)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    existingIds.add(rs.getInt(1));
                }
            }
        }

        int nextOrder = 1;
        try (PreparedStatement ps = conn.prepareStatement(SQL_MAX_QUESTION_ORDER)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    nextOrder = rs.getInt(1) + 1;
                }
            }
        }

        Set<Integer> uniqueRequested = new LinkedHashSet<>(questionIds);
        int addedCount = 0;
        try (PreparedStatement checkActive = conn.prepareStatement(SQL_IS_ACTIVE_QUESTION);
             PreparedStatement insertPs = conn.prepareStatement(SQL_INSERT_EXAM_QUESTION)) {
            for (Integer qId : uniqueRequested) {
                if (qId == null || qId <= 0 || existingIds.contains(qId)) {
                    continue;
                }
                checkActive.setInt(1, qId);
                try (ResultSet rs = checkActive.executeQuery()) {
                    if (!rs.next()) {
                        continue;
                    }
                }
                insertPs.setInt(1, examId);
                insertPs.setInt(2, qId);
                insertPs.setInt(3, nextOrder++);
                insertPs.executeUpdate();
                existingIds.add(qId);
                addedCount++;
            }
        }
        return addedCount;
    }

    private BigDecimal fetchMarksPerQuestion(Connection conn, int examId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_EXAM_MARKING_INFO)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal("marks_per_question") : null;
            }
        }
    }

    private void recalculateAndUpdateTotalMarks(Connection conn, int examId, BigDecimal marksPerQuestion)
            throws SQLException {
        BigDecimal totalMarks;
        if (marksPerQuestion != null) {
            try (PreparedStatement ps = conn.prepareStatement(SQL_RECALC_FIXED_MARKS)) {
                ps.setInt(1, examId);
                try (ResultSet rs = ps.executeQuery()) {
                    int count = rs.next() ? rs.getInt("q_count") : 0;
                    totalMarks = marksPerQuestion.multiply(BigDecimal.valueOf(count));
                }
            }
        } else {
            try (PreparedStatement ps = conn.prepareStatement(SQL_RECALC_QUESTION_MARKS)) {
                ps.setInt(1, examId);
                try (ResultSet rs = ps.executeQuery()) {
                    totalMarks = rs.next() ? rs.getBigDecimal("sum_marks") : BigDecimal.ZERO;
                    if (totalMarks == null) {
                        totalMarks = BigDecimal.ZERO;
                    }
                }
            }
        }

        try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_TOTAL_MARKS)) {
            ps.setBigDecimal(1, totalMarks);
            ps.setInt(2, examId);
            ps.executeUpdate();
        }
    }

    private static void rollbackSafely(Connection conn, Exception original) {
        try {
            conn.rollback();
        } catch (SQLException rollbackEx) {
            original.addSuppressed(rollbackEx);
        }
    }

    private static void restoreAutoCommit(Connection conn, boolean originalAutoCommit) {
        try {
            conn.setAutoCommit(originalAutoCommit);
        } catch (SQLException ignored) {
            // Preserve primary outcome.
        }
    }

    private static String escapeLike(String value) {
        return value.replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }

    private static Exam mapExam(ResultSet rs) throws SQLException {
        Exam e = new Exam();
        e.setId(rs.getInt("id"));
        e.setTitle(rs.getString("title"));
        e.setDescription(rs.getString("description"));
        e.setCategory(rs.getString("category"));
        e.setInstructions(rs.getString("instructions"));
        e.setDurationMinutes(rs.getInt("duration_minutes"));
        Timestamp startTs = rs.getTimestamp("start_time");
        e.setStartTime(startTs != null ? startTs.toLocalDateTime() : null);
        Timestamp endTs = rs.getTimestamp("end_time");
        e.setEndTime(endTs != null ? endTs.toLocalDateTime() : null);
        e.setTotalMarks(rs.getBigDecimal("total_marks"));
        e.setMarksPerQuestion(rs.getBigDecimal("marks_per_question"));
        e.setNegativeMarks(rs.getBigDecimal("negative_marks"));
        e.setStatus(rs.getString("status"));
        e.setQuestionCount(rs.getInt("question_count"));
        e.setAttemptCount(rs.getInt("attempt_count"));
        e.setCreatedAt(rs.getTimestamp("created_at"));
        return e;
    }

    private static Question mapQuestion(ResultSet rs) throws SQLException {
        return new Question(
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
    }
}
