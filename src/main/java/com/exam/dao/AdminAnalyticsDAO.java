package com.exam.dao;

import com.exam.model.ExamAttempt;
import com.exam.model.Student;
import com.exam.model.StudentAnswer;
import com.exam.util.DBConnection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Read-only analytics, results, student listing, and CSV export DAO for administrators.
 * Never selects or exposes student password hashes.
 */
public class AdminAnalyticsDAO {

    private static final String SQL_DASHBOARD_STATS =
            "SELECT "
                    + "(SELECT COUNT(*) FROM students) AS total_students, "
                    + "(SELECT COUNT(*) FROM questions WHERE is_active = TRUE) AS active_questions, "
                    + "(SELECT COUNT(*) FROM questions) AS total_questions, "
                    + "(SELECT COUNT(*) FROM exams) AS total_exams, "
                    + "(SELECT COUNT(*) FROM exams WHERE status = 'PUBLISHED') AS published_exams, "
                    + "(SELECT COUNT(*) FROM exams WHERE status = 'DRAFT') AS draft_exams, "
                    + "(SELECT COUNT(*) FROM exams WHERE status = 'CLOSED') AS closed_exams, "
                    + "(SELECT COUNT(*) FROM exam_attempts) AS total_attempts, "
                    + "(SELECT COUNT(*) FROM exam_attempts WHERE status IN ('SUBMITTED', 'AUTO_SUBMITTED')) AS completed_attempts, "
                    + "(SELECT COUNT(*) FROM exam_attempts WHERE status IN ('SUBMITTED', 'AUTO_SUBMITTED') AND evaluation_status <> 'EVALUATED') AS pending_evaluations";

    private static final String BASE_RESULT_SELECT =
            "SELECT ea.id, ea.student_id, ea.exam_id, ea.score, ea.duration_minutes, "
                    + "ea.started_at, ea.expires_at, ea.submitted_at, ea.status, "
                    + "ea.total_questions, ea.correct_count, ea.incorrect_count, ea.unanswered_count, "
                    + "ea.total_possible_marks, ea.percentage, ea.evaluation_status, ea.evaluated_at, "
                    + "e.title AS exam_title, e.category AS exam_category, e.total_marks AS exam_total_marks, "
                    + "s.full_name AS student_full_name, s.username AS student_username, s.email AS student_email "
                    + "FROM exam_attempts ea "
                    + "INNER JOIN exams e ON e.id = ea.exam_id "
                    + "INNER JOIN students s ON s.id = ea.student_id ";

    private static final String SQL_FIND_RESULT_DETAIL =
            BASE_RESULT_SELECT + "WHERE ea.id = ?";

    private static final String SQL_FIND_RESULTS_FOR_EXPORT =
            BASE_RESULT_SELECT
                    + "WHERE ea.exam_id = ? AND ea.status IN ('SUBMITTED', 'AUTO_SUBMITTED') "
                    + "ORDER BY ea.score DESC, s.full_name ASC, ea.id ASC";

    private static final String SQL_EXAM_ANALYTICS =
            "SELECT "
                    + "COUNT(*) AS participants, "
                    + "SUM(CASE WHEN status IN ('SUBMITTED', 'AUTO_SUBMITTED') THEN 1 ELSE 0 END) AS completed_count, "
                    + "AVG(CASE WHEN status IN ('SUBMITTED', 'AUTO_SUBMITTED') AND evaluation_status = 'EVALUATED' THEN score END) AS avg_score, "
                    + "MAX(CASE WHEN status IN ('SUBMITTED', 'AUTO_SUBMITTED') AND evaluation_status = 'EVALUATED' THEN score END) AS max_score, "
                    + "MIN(CASE WHEN status IN ('SUBMITTED', 'AUTO_SUBMITTED') AND evaluation_status = 'EVALUATED' THEN score END) AS min_score, "
                    + "SUM(CASE WHEN status IN ('SUBMITTED', 'AUTO_SUBMITTED') AND evaluation_status = 'EVALUATED' AND percentage >= 40.00 THEN 1 ELSE 0 END) AS pass_count, "
                    + "SUM(CASE WHEN status IN ('SUBMITTED', 'AUTO_SUBMITTED') AND evaluation_status = 'EVALUATED' THEN 1 ELSE 0 END) AS evaluated_count "
                    + "FROM exam_attempts WHERE exam_id = ?";

    private static final String SQL_QUESTION_PERFORMANCE =
            "SELECT sa.question_id, "
                    + "COALESCE(MAX(sa.question_text_snapshot), MAX(q.question_text)) AS q_text, "
                    + "COUNT(*) AS total_responses, "
                    + "SUM(CASE WHEN sa.is_correct = TRUE THEN 1 ELSE 0 END) AS correct_responses "
                    + "FROM student_answers sa "
                    + "INNER JOIN exam_attempts ea ON ea.id = sa.attempt_id "
                    + "LEFT JOIN questions q ON q.id = sa.question_id "
                    + "WHERE ea.exam_id = ? AND ea.status IN ('SUBMITTED', 'AUTO_SUBMITTED') AND ea.evaluation_status = 'EVALUATED' "
                    + "GROUP BY sa.question_id "
                    + "ORDER BY sa.question_id ASC";

    private static final String SQL_FIND_STUDENT_BY_ID =
            "SELECT id, full_name, email, username, created_at FROM students WHERE id = ?";

    private static final String SQL_FIND_STUDENT_HISTORY =
            BASE_RESULT_SELECT + "WHERE ea.student_id = ? ORDER BY ea.started_at DESC, ea.id DESC";

    @FunctionalInterface
    public interface ConnectionSupplier {
        Connection getConnection() throws SQLException;
    }

    public record DashboardStats(
            int totalStudents,
            int activeQuestions,
            int totalQuestions,
            int totalExams,
            int publishedExams,
            int draftExams,
            int closedExams,
            int totalAttempts,
            int completedAttempts,
            int pendingEvaluations) {
    }

    public record QuestionPerformance(
            int questionId,
            String questionText,
            int totalResponses,
            int correctResponses,
            BigDecimal correctPercentage) {
    }

    public record ExamAnalytics(
            int participants,
            int completedCount,
            BigDecimal averageScore,
            BigDecimal highestScore,
            BigDecimal lowestScore,
            BigDecimal passPercentage,
            BigDecimal completionRate,
            List<QuestionPerformance> questionPerformances) {
    }

    public record StudentSummary(Student student, int totalAttempts, int completedAttempts) {
    }

    private final ConnectionSupplier connectionSupplier;
    private final StudentExamDAO studentExamDAO;

    public AdminAnalyticsDAO() {
        this(DBConnection::getConnection);
    }

    public AdminAnalyticsDAO(ConnectionSupplier connectionSupplier) {
        this.connectionSupplier = Objects.requireNonNull(connectionSupplier, "connectionSupplier must not be null");
        this.studentExamDAO = new StudentExamDAO(connectionSupplier::getConnection);
    }

    public DashboardStats getDashboardStats() throws SQLException {
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_DASHBOARD_STATS);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return new DashboardStats(
                        rs.getInt("total_students"),
                        rs.getInt("active_questions"),
                        rs.getInt("total_questions"),
                        rs.getInt("total_exams"),
                        rs.getInt("published_exams"),
                        rs.getInt("draft_exams"),
                        rs.getInt("closed_exams"),
                        rs.getInt("total_attempts"),
                        rs.getInt("completed_attempts"),
                        rs.getInt("pending_evaluations"));
            }
            return new DashboardStats(0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        }
    }

    public List<ExamAttempt> findResults(Integer examId,
                                         String searchQuery,
                                         String statusFilter,
                                         String sortBy,
                                         int limit,
                                         int offset) throws SQLException {
        List<Object> params = new ArrayList<>();
        String where = buildResultsWhere(examId, searchQuery, statusFilter, params);
        String orderBy = resolveOrderBy(sortBy);

        String sql = BASE_RESULT_SELECT + where + orderBy + " LIMIT ? OFFSET ?";
        List<ExamAttempt> list = new ArrayList<>();
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = bindParams(ps, params);
            ps.setInt(idx++, limit);
            ps.setInt(idx, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAdminAttempt(rs));
                }
            }
        }
        return list;
    }

    public int countResults(Integer examId, String searchQuery, String statusFilter) throws SQLException {
        List<Object> params = new ArrayList<>();
        String where = buildResultsWhere(examId, searchQuery, statusFilter, params);
        String sql = "SELECT COUNT(*) FROM exam_attempts ea "
                + "INNER JOIN exams e ON e.id = ea.exam_id "
                + "INNER JOIN students s ON s.id = ea.student_id "
                + where;
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public Optional<ExamAttempt> findResultDetail(int attemptId) throws SQLException {
        if (attemptId <= 0) {
            return Optional.empty();
        }
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_RESULT_DETAIL)) {
            ps.setInt(1, attemptId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapAdminAttempt(rs)) : Optional.empty();
            }
        }
    }

    public List<StudentAnswer> findAttemptAnswers(int attemptId) throws SQLException {
        return studentExamDAO.findResultAnswers(attemptId);
    }

    public List<ExamAttempt> findResultsForExport(int examId) throws SQLException {
        List<ExamAttempt> list = new ArrayList<>();
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_RESULTS_FOR_EXPORT)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAdminAttempt(rs));
                }
            }
        }
        return list;
    }

    public ExamAnalytics getExamAnalytics(int examId) throws SQLException {
        int participants = 0;
        int completed = 0;
        BigDecimal avgScore = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal maxScore = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal minScore = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal passPct = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal completionRate = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_EXAM_ANALYTICS)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    participants = rs.getInt("participants");
                    completed = rs.getInt("completed_count");
                    int evaluated = rs.getInt("evaluated_count");
                    int passCount = rs.getInt("pass_count");
                    if (evaluated > 0) {
                        BigDecimal rawAvg = rs.getBigDecimal("avg_score");
                        BigDecimal rawMax = rs.getBigDecimal("max_score");
                        BigDecimal rawMin = rs.getBigDecimal("min_score");
                        avgScore = rawAvg != null ? rawAvg.setScale(2, RoundingMode.HALF_UP) : avgScore;
                        maxScore = rawMax != null ? rawMax.setScale(2, RoundingMode.HALF_UP) : maxScore;
                        minScore = rawMin != null ? rawMin.setScale(2, RoundingMode.HALF_UP) : minScore;
                        passPct = BigDecimal.valueOf(passCount)
                                .multiply(new BigDecimal("100"))
                                .divide(BigDecimal.valueOf(evaluated), 2, RoundingMode.HALF_UP);
                    }
                    if (participants > 0) {
                        completionRate = BigDecimal.valueOf(completed)
                                .multiply(new BigDecimal("100"))
                                .divide(BigDecimal.valueOf(participants), 2, RoundingMode.HALF_UP);
                    }
                }
            }
        }

        List<QuestionPerformance> questionPerformances = new ArrayList<>();
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_QUESTION_PERFORMANCE)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int totalResp = rs.getInt("total_responses");
                    int correctResp = rs.getInt("correct_responses");
                    BigDecimal correctPct = totalResp > 0
                            ? BigDecimal.valueOf(correctResp)
                                    .multiply(new BigDecimal("100"))
                                    .divide(BigDecimal.valueOf(totalResp), 2, RoundingMode.HALF_UP)
                            : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                    questionPerformances.add(new QuestionPerformance(
                            rs.getInt("question_id"),
                            rs.getString("q_text"),
                            totalResp,
                            correctResp,
                            correctPct));
                }
            }
        }

        return new ExamAnalytics(
                participants, completed, avgScore, maxScore, minScore, passPct, completionRate, questionPerformances);
    }

    public List<StudentSummary> findStudents(String searchQuery, int limit, int offset) throws SQLException {
        List<Object> params = new ArrayList<>();
        String where = buildStudentsWhere(searchQuery, params);
        String sql = "SELECT s.id, s.full_name, s.email, s.username, s.created_at, "
                + "(SELECT COUNT(*) FROM exam_attempts ea WHERE ea.student_id = s.id) AS total_attempts, "
                + "(SELECT COUNT(*) FROM exam_attempts ea WHERE ea.student_id = s.id AND ea.status IN ('SUBMITTED', 'AUTO_SUBMITTED')) AS completed_attempts "
                + "FROM students s " + where + " ORDER BY s.id DESC LIMIT ? OFFSET ?";

        List<StudentSummary> list = new ArrayList<>();
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = bindParams(ps, params);
            ps.setInt(idx++, limit);
            ps.setInt(idx, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Student s = new Student();
                    s.setId(rs.getInt("id"));
                    s.setFullName(rs.getString("full_name"));
                    s.setEmail(rs.getString("email"));
                    s.setUsername(rs.getString("username"));
                    s.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(new StudentSummary(s, rs.getInt("total_attempts"), rs.getInt("completed_attempts")));
                }
            }
        }
        return list;
    }

    public int countStudents(String searchQuery) throws SQLException {
        List<Object> params = new ArrayList<>();
        String where = buildStudentsWhere(searchQuery, params);
        String sql = "SELECT COUNT(*) FROM students s " + where;
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public Optional<Student> findStudentById(int studentId) throws SQLException {
        if (studentId <= 0) {
            return Optional.empty();
        }
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_STUDENT_BY_ID)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Student s = new Student();
                s.setId(rs.getInt("id"));
                s.setFullName(rs.getString("full_name"));
                s.setEmail(rs.getString("email"));
                s.setUsername(rs.getString("username"));
                s.setCreatedAt(rs.getTimestamp("created_at"));
                return Optional.of(s);
            }
        }
    }

    public List<ExamAttempt> findStudentExamHistory(int studentId) throws SQLException {
        List<ExamAttempt> list = new ArrayList<>();
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_STUDENT_HISTORY)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAdminAttempt(rs));
                }
            }
        }
        return list;
    }

    private static String buildResultsWhere(Integer examId,
                                            String searchQuery,
                                            String statusFilter,
                                            List<Object> params) {
        List<String> clauses = new ArrayList<>();
        clauses.add("ea.status IN ('SUBMITTED', 'AUTO_SUBMITTED')");

        if (examId != null && examId > 0) {
            clauses.add("ea.exam_id = ?");
            params.add(examId);
        }
        if (searchQuery != null && !searchQuery.isBlank()) {
            String escaped = escapeLike(searchQuery.trim().toLowerCase(Locale.ROOT));
            String pattern = "%" + escaped + "%";
            clauses.add("(LOWER(s.full_name) LIKE ? ESCAPE '!' "
                    + "OR LOWER(s.username) LIKE ? ESCAPE '!' "
                    + "OR LOWER(s.email) LIKE ? ESCAPE '!')");
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (statusFilter != null && !statusFilter.isBlank()) {
            String upper = statusFilter.trim().toUpperCase(Locale.ROOT);
            if ("SUBMITTED".equals(upper) || "AUTO_SUBMITTED".equals(upper)) {
                clauses.add("ea.status = ?");
                params.add(upper);
            } else if ("PASS".equals(upper)) {
                clauses.add("ea.evaluation_status = 'EVALUATED' AND ea.percentage >= 40.00");
            } else if ("FAIL".equals(upper)) {
                clauses.add("ea.evaluation_status = 'EVALUATED' AND ea.percentage < 40.00");
            }
        }
        return "WHERE " + String.join(" AND ", clauses) + " ";
    }

    private static String buildStudentsWhere(String searchQuery, List<Object> params) {
        if (searchQuery == null || searchQuery.isBlank()) {
            return "";
        }
        String escaped = escapeLike(searchQuery.trim().toLowerCase(Locale.ROOT));
        String pattern = "%" + escaped + "%";
        params.add(pattern);
        params.add(pattern);
        params.add(pattern);
        return "WHERE (LOWER(s.full_name) LIKE ? ESCAPE '!' "
                + "OR LOWER(s.username) LIKE ? ESCAPE '!' "
                + "OR LOWER(s.email) LIKE ? ESCAPE '!') ";
    }

    private static String resolveOrderBy(String sortBy) {
        if (sortBy == null) {
            return "ORDER BY ea.submitted_at DESC, ea.id DESC";
        }
        return switch (sortBy.trim()) {
            case "score_desc" -> "ORDER BY ea.score DESC, ea.submitted_at DESC";
            case "score_asc" -> "ORDER BY ea.score ASC, ea.submitted_at DESC";
            case "name_asc" -> "ORDER BY s.full_name ASC, ea.submitted_at DESC";
            default -> "ORDER BY ea.submitted_at DESC, ea.id DESC";
        };
    }

    private static int bindParams(PreparedStatement ps, List<Object> params) throws SQLException {
        int idx = 1;
        for (Object p : params) {
            ps.setObject(idx++, p);
        }
        return idx;
    }

    private static String escapeLike(String value) {
        return value.replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }

    private static ExamAttempt mapAdminAttempt(ResultSet rs) throws SQLException {
        ExamAttempt a = new ExamAttempt();
        a.setId(rs.getInt("id"));
        a.setStudentId(rs.getInt("student_id"));
        a.setExamId(rs.getInt("exam_id"));
        BigDecimal score = rs.getBigDecimal("score");
        a.setScore(score != null ? score : BigDecimal.ZERO);
        a.setDurationMinutes(rs.getInt("duration_minutes"));
        Timestamp st = rs.getTimestamp("started_at");
        a.setStartedAt(st != null ? st.toLocalDateTime() : null);
        Timestamp exp = rs.getTimestamp("expires_at");
        a.setExpiresAt(exp != null ? exp.toLocalDateTime() : null);
        Timestamp sub = rs.getTimestamp("submitted_at");
        a.setSubmittedAt(sub != null ? sub.toLocalDateTime() : null);
        a.setStatus(rs.getString("status"));
        a.setTotalQuestions(rs.getInt("total_questions"));
        a.setCorrectCount(rs.getInt("correct_count"));
        a.setIncorrectCount(rs.getInt("incorrect_count"));
        a.setUnansweredCount(rs.getInt("unanswered_count"));
        BigDecimal totalPossible = rs.getBigDecimal("total_possible_marks");
        a.setTotalPossibleMarks(totalPossible != null ? totalPossible : BigDecimal.ZERO);
        BigDecimal pct = rs.getBigDecimal("percentage");
        a.setPercentage(pct != null ? pct : BigDecimal.ZERO);
        a.setEvaluationStatus(rs.getString("evaluation_status"));
        Timestamp evalTs = rs.getTimestamp("evaluated_at");
        a.setEvaluatedAt(evalTs != null ? evalTs.toLocalDateTime() : null);
        a.setExamTitle(rs.getString("exam_title"));
        a.setExamCategory(rs.getString("exam_category"));
        a.setExamTotalMarks(rs.getBigDecimal("exam_total_marks"));
        a.setStudentFullName(rs.getString("student_full_name"));
        a.setStudentUsername(rs.getString("student_username"));
        a.setStudentEmail(rs.getString("student_email"));
        return a;
    }
}
