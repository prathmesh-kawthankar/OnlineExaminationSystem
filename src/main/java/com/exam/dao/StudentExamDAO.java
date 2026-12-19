package com.exam.dao;

import com.exam.model.Exam;
import com.exam.model.ExamAttempt;
import com.exam.model.Question;
import com.exam.model.StudentAnswer;
import com.exam.service.EvaluationService;
import com.exam.service.EvaluationService.EvaluationSummary;
import com.exam.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * JDBC Data Access Object for student exam discovery, attempt lifecycle,
 * answer persistence, automatic evaluation, and result history.
 */
public class StudentExamDAO {

    private static final String SQL_FIND_AVAILABLE_EXAMS =
            "SELECT e.id, e.title, e.description, e.category, e.instructions, e.duration_minutes, "
                    + "e.start_time, e.end_time, e.total_marks, e.marks_per_question, e.negative_marks, e.status, "
                    + "(SELECT COUNT(*) FROM exam_questions eq WHERE eq.exam_id = e.id) AS question_count, "
                    + "ea.id AS attempt_id, ea.status AS attempt_status, ea.expires_at AS attempt_expires_at "
                    + "FROM exams e "
                    + "LEFT JOIN exam_attempts ea ON ea.exam_id = e.id AND ea.student_id = ? "
                    + "WHERE e.status = 'PUBLISHED' "
                    + "  AND e.start_time IS NOT NULL AND e.end_time IS NOT NULL "
                    + "  AND e.end_time > ? "
                    + "  AND (SELECT COUNT(*) FROM exam_questions eq WHERE eq.exam_id = e.id) > 0 "
                    + "ORDER BY e.start_time ASC, e.id DESC";

    private static final String SQL_FIND_PUBLISHED_EXAM =
            "SELECT e.id, e.title, e.description, e.category, e.instructions, e.duration_minutes, "
                    + "e.start_time, e.end_time, e.total_marks, e.marks_per_question, e.negative_marks, e.status, "
                    + "(SELECT COUNT(*) FROM exam_questions eq WHERE eq.exam_id = e.id) AS question_count "
                    + "FROM exams e WHERE e.id = ? AND e.status = 'PUBLISHED'";

    private static final String SQL_LOCK_PUBLISHED_EXAM =
            "SELECT e.id, e.duration_minutes, e.start_time, e.end_time, e.status, "
                    + "e.marks_per_question, e.negative_marks, "
                    + "(SELECT COUNT(*) FROM exam_questions eq WHERE eq.exam_id = e.id) AS question_count "
                    + "FROM exams e WHERE e.id = ? FOR UPDATE";

    private static final String SQL_FIND_QUESTIONS_WITHOUT_ANSWERS =
            "SELECT q.id, q.question_text, q.option_a, q.option_b, q.option_c, q.option_d, "
                    + "q.marks, q.category, q.difficulty "
                    + "FROM exam_questions eq "
                    + "INNER JOIN questions q ON q.id = eq.question_id "
                    + "WHERE eq.exam_id = ? "
                    + "ORDER BY eq.question_order ASC, eq.id ASC";

    private static final String SQL_FIND_OFFICIAL_QUESTIONS_FOR_EVAL =
            "SELECT q.id, q.question_text, q.option_a, q.option_b, q.option_c, q.option_d, "
                    + "q.correct_option, q.marks, q.category, q.difficulty "
                    + "FROM exam_questions eq "
                    + "INNER JOIN questions q ON q.id = eq.question_id "
                    + "WHERE eq.exam_id = ? "
                    + "ORDER BY eq.question_order ASC, eq.id ASC";

    private static final String ATTEMPT_WITH_EXAM_SELECT =
            "SELECT ea.id, ea.student_id, ea.exam_id, ea.score, ea.duration_minutes, "
                    + "ea.started_at, ea.expires_at, ea.submitted_at, ea.status, "
                    + "ea.total_questions, ea.correct_count, ea.incorrect_count, ea.unanswered_count, "
                    + "ea.total_possible_marks, ea.percentage, ea.marks_per_question_snapshot, "
                    + "ea.negative_marks_snapshot, ea.evaluation_status, ea.evaluated_at, "
                    + "e.title AS exam_title, e.category AS exam_category, e.total_marks AS exam_total_marks, "
                    + "(SELECT COUNT(*) FROM exam_questions eq WHERE eq.exam_id = ea.exam_id) AS assigned_question_count "
                    + "FROM exam_attempts ea "
                    + "INNER JOIN exams e ON e.id = ea.exam_id ";

    private static final String SQL_FIND_ATTEMPT_BY_ID_FOR_STUDENT =
            ATTEMPT_WITH_EXAM_SELECT + "WHERE ea.id = ? AND ea.student_id = ?";

    private static final String SQL_FIND_ATTEMPT_BY_STUDENT_AND_EXAM =
            ATTEMPT_WITH_EXAM_SELECT + "WHERE ea.student_id = ? AND ea.exam_id = ?";

    private static final String SQL_FIND_STUDENT_RESULT_HISTORY =
            ATTEMPT_WITH_EXAM_SELECT
                    + "WHERE ea.student_id = ? AND ea.status IN ('SUBMITTED', 'AUTO_SUBMITTED') "
                    + "ORDER BY ea.submitted_at DESC, ea.id DESC";

    private static final String SQL_LOCK_ATTEMPT_BY_STUDENT_AND_EXAM =
            "SELECT id, student_id, exam_id, duration_minutes, started_at, expires_at, submitted_at, status, "
                    + "marks_per_question_snapshot, negative_marks_snapshot, evaluation_status "
                    + "FROM exam_attempts WHERE student_id = ? AND exam_id = ? FOR UPDATE";

    private static final String SQL_LOCK_ATTEMPT_BY_ID_FOR_STUDENT =
            "SELECT id, student_id, exam_id, duration_minutes, started_at, expires_at, submitted_at, status, "
                    + "marks_per_question_snapshot, negative_marks_snapshot, evaluation_status "
                    + "FROM exam_attempts WHERE id = ? AND student_id = ? FOR UPDATE";

    private static final String SQL_INSERT_ATTEMPT =
            "INSERT INTO exam_attempts (student_id, exam_id, score, duration_minutes, started_at, expires_at, "
                    + "status, marks_per_question_snapshot, negative_marks_snapshot, evaluation_status) "
                    + "VALUES (?, ?, 0.00, ?, ?, ?, 'IN_PROGRESS', ?, ?, 'PENDING')";

    private static final String SQL_FINALIZE_AND_EVALUATE_ATTEMPT =
            "UPDATE exam_attempts SET status = ?, submitted_at = ?, score = ?, total_questions = ?, "
                    + "correct_count = ?, incorrect_count = ?, unanswered_count = ?, total_possible_marks = ?, "
                    + "percentage = ?, evaluation_status = 'EVALUATED', evaluated_at = ? "
                    + "WHERE id = ? AND status = 'IN_PROGRESS'";

    private static final String SQL_MARK_ATTEMPT_FINALIZED_ONLY =
            "UPDATE exam_attempts SET status = ?, submitted_at = ? WHERE id = ? AND status = 'IN_PROGRESS'";

    private static final String SQL_UPDATE_EVALUATION_ONLY =
            "UPDATE exam_attempts SET score = ?, total_questions = ?, correct_count = ?, incorrect_count = ?, "
                    + "unanswered_count = ?, total_possible_marks = ?, percentage = ?, "
                    + "evaluation_status = 'EVALUATED', evaluated_at = ? WHERE id = ?";

    private static final String SQL_IS_QUESTION_IN_EXAM =
            "SELECT 1 FROM exam_questions WHERE exam_id = ? AND question_id = ? LIMIT 1";

    private static final String SQL_UPSERT_ANSWER =
            "INSERT INTO student_answers (attempt_id, question_id, selected_option, is_correct) "
                    + "VALUES (?, ?, ?, FALSE) "
                    + "ON DUPLICATE KEY UPDATE selected_option = VALUES(selected_option)";

    private static final String SQL_UPSERT_EVALUATED_SNAPSHOT =
            "INSERT INTO student_answers (attempt_id, question_id, selected_option, is_correct, "
                    + "question_text_snapshot, option_a_snapshot, option_b_snapshot, option_c_snapshot, "
                    + "option_d_snapshot, correct_option_snapshot, marks_snapshot, marks_awarded) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE "
                    + "selected_option = VALUES(selected_option), "
                    + "is_correct = VALUES(is_correct), "
                    + "question_text_snapshot = VALUES(question_text_snapshot), "
                    + "option_a_snapshot = VALUES(option_a_snapshot), "
                    + "option_b_snapshot = VALUES(option_b_snapshot), "
                    + "option_c_snapshot = VALUES(option_c_snapshot), "
                    + "option_d_snapshot = VALUES(option_d_snapshot), "
                    + "correct_option_snapshot = VALUES(correct_option_snapshot), "
                    + "marks_snapshot = VALUES(marks_snapshot), "
                    + "marks_awarded = VALUES(marks_awarded)";

    private static final String SQL_FIND_SAVED_ANSWERS =
            "SELECT question_id, selected_option FROM student_answers WHERE attempt_id = ?";

    private static final String SQL_FIND_RESULT_ANSWERS =
            "SELECT sa.id, sa.attempt_id, sa.question_id, sa.selected_option, sa.is_correct, "
                    + "COALESCE(sa.question_text_snapshot, q.question_text) AS q_text, "
                    + "COALESCE(sa.option_a_snapshot, q.option_a) AS opt_a, "
                    + "COALESCE(sa.option_b_snapshot, q.option_b) AS opt_b, "
                    + "COALESCE(sa.option_c_snapshot, q.option_c) AS opt_c, "
                    + "COALESCE(sa.option_d_snapshot, q.option_d) AS opt_d, "
                    + "COALESCE(sa.correct_option_snapshot, q.correct_option) AS correct_opt, "
                    + "sa.marks_snapshot, sa.marks_awarded "
                    + "FROM student_answers sa "
                    + "LEFT JOIN questions q ON q.id = sa.question_id "
                    + "LEFT JOIN exam_questions eq ON eq.question_id = sa.question_id AND eq.exam_id = "
                    + "(SELECT ea.exam_id FROM exam_attempts ea WHERE ea.id = sa.attempt_id) "
                    + "WHERE sa.attempt_id = ? "
                    + "ORDER BY COALESCE(eq.question_order, sa.id) ASC, sa.id ASC";

    @FunctionalInterface
    public interface ConnectionSupplier {
        Connection getConnection() throws SQLException;
    }

    public record AvailableExamEntry(Exam exam, Integer attemptId, String attemptStatus, LocalDateTime attemptExpiresAt) {
    }

    public enum StartOutcomeStatus {
        STARTED,
        RESUMED,
        ALREADY_SUBMITTED,
        EXPIRED,
        NOT_ELIGIBLE
    }

    public record StartAttemptOutcome(StartOutcomeStatus status, ExamAttempt attempt, String message) {
    }

    public enum SaveAnswerStatus {
        SAVED,
        NOT_FOUND,
        ALREADY_SUBMITTED,
        EXPIRED,
        INVALID_QUESTION
    }

    public enum FinalizeStatus {
        FINALIZED,
        ALREADY_FINALIZED,
        NOT_FOUND
    }

    public record FinalizeOutcome(FinalizeStatus status, ExamAttempt attempt) {
    }

    private final ConnectionSupplier connectionSupplier;

    public StudentExamDAO() {
        this(DBConnection::getConnection);
    }

    public StudentExamDAO(ConnectionSupplier connectionSupplier) {
        this.connectionSupplier = Objects.requireNonNull(connectionSupplier, "connectionSupplier must not be null");
    }

    public List<AvailableExamEntry> findAvailableExamsForStudent(int studentId, LocalDateTime serverNow)
            throws SQLException {
        List<AvailableExamEntry> list = new ArrayList<>();
        Timestamp nowTs = Timestamp.valueOf(serverNow);

        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_AVAILABLE_EXAMS)) {
            ps.setInt(1, studentId);
            ps.setTimestamp(2, nowTs);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Exam e = new Exam();
                    e.setId(rs.getInt("id"));
                    e.setTitle(rs.getString("title"));
                    e.setDescription(rs.getString("description"));
                    e.setCategory(rs.getString("category"));
                    e.setInstructions(rs.getString("instructions"));
                    e.setDurationMinutes(rs.getInt("duration_minutes"));
                    Timestamp st = rs.getTimestamp("start_time");
                    e.setStartTime(st != null ? st.toLocalDateTime() : null);
                    Timestamp et = rs.getTimestamp("end_time");
                    e.setEndTime(et != null ? et.toLocalDateTime() : null);
                    e.setTotalMarks(rs.getBigDecimal("total_marks"));
                    e.setMarksPerQuestion(rs.getBigDecimal("marks_per_question"));
                    e.setNegativeMarks(rs.getBigDecimal("negative_marks"));
                    e.setStatus(rs.getString("status"));
                    e.setQuestionCount(rs.getInt("question_count"));

                    int rawAttemptId = rs.getInt("attempt_id");
                    Integer attemptId = rs.wasNull() ? null : rawAttemptId;
                    String attemptStatus = rs.getString("attempt_status");
                    Timestamp expTs = rs.getTimestamp("attempt_expires_at");
                    LocalDateTime attemptExpiresAt = expTs != null ? expTs.toLocalDateTime() : null;

                    list.add(new AvailableExamEntry(e, attemptId, attemptStatus, attemptExpiresAt));
                }
            }
        }
        return list;
    }

    public Optional<Exam> findPublishedExamById(int examId) throws SQLException {
        if (examId <= 0) {
            return Optional.empty();
        }
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_PUBLISHED_EXAM)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Exam e = new Exam();
                e.setId(rs.getInt("id"));
                e.setTitle(rs.getString("title"));
                e.setDescription(rs.getString("description"));
                e.setCategory(rs.getString("category"));
                e.setInstructions(rs.getString("instructions"));
                e.setDurationMinutes(rs.getInt("duration_minutes"));
                Timestamp st = rs.getTimestamp("start_time");
                e.setStartTime(st != null ? st.toLocalDateTime() : null);
                Timestamp et = rs.getTimestamp("end_time");
                e.setEndTime(et != null ? et.toLocalDateTime() : null);
                e.setTotalMarks(rs.getBigDecimal("total_marks"));
                e.setMarksPerQuestion(rs.getBigDecimal("marks_per_question"));
                e.setNegativeMarks(rs.getBigDecimal("negative_marks"));
                e.setStatus(rs.getString("status"));
                e.setQuestionCount(rs.getInt("question_count"));
                return Optional.of(e);
            }
        }
    }

    /**
     * Loads exam questions in configured order WITHOUT selecting {@code correct_option}.
     */
    public List<Question> findQuestionsForExamWithoutAnswers(int examId) throws SQLException {
        List<Question> questions = new ArrayList<>();
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_QUESTIONS_WITHOUT_ANSWERS)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Question q = new Question();
                    q.setId(rs.getInt("id"));
                    q.setQuestionText(rs.getString("question_text"));
                    q.setOptionA(rs.getString("option_a"));
                    q.setOptionB(rs.getString("option_b"));
                    q.setOptionC(rs.getString("option_c"));
                    q.setOptionD(rs.getString("option_d"));
                    q.setCorrectOption(null);
                    q.setMarks(rs.getInt("marks"));
                    q.setCategory(rs.getString("category"));
                    q.setDifficulty(rs.getString("difficulty"));
                    questions.add(q);
                }
            }
        }
        return questions;
    }

    public Optional<ExamAttempt> findAttemptByStudentAndExam(int studentId, int examId) throws SQLException {
        if (studentId <= 0 || examId <= 0) {
            return Optional.empty();
        }
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_ATTEMPT_BY_STUDENT_AND_EXAM)) {
            ps.setInt(1, studentId);
            ps.setInt(2, examId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapAttemptWithExam(rs)) : Optional.empty();
            }
        }
    }

    public Optional<ExamAttempt> findAttemptByIdForStudent(int attemptId, int studentId) throws SQLException {
        if (attemptId <= 0 || studentId <= 0) {
            return Optional.empty();
        }
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_ATTEMPT_BY_ID_FOR_STUDENT)) {
            ps.setInt(1, attemptId);
            ps.setInt(2, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapAttemptWithExam(rs)) : Optional.empty();
            }
        }
    }

    public List<ExamAttempt> findStudentResultHistory(int studentId) throws SQLException {
        List<ExamAttempt> history = new ArrayList<>();
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_STUDENT_RESULT_HISTORY)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    history.add(mapAttemptWithExam(rs));
                }
            }
        }
        return history;
    }

    public List<StudentAnswer> findResultAnswers(int attemptId) throws SQLException {
        List<StudentAnswer> answers = new ArrayList<>();
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_RESULT_ANSWERS)) {
            ps.setInt(1, attemptId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    StudentAnswer sa = new StudentAnswer();
                    sa.setId(rs.getInt("id"));
                    sa.setAttemptId(rs.getInt("attempt_id"));
                    sa.setQuestionId(rs.getInt("question_id"));
                    sa.setSelectedOption(rs.getString("selected_option"));
                    sa.setCorrect(rs.getBoolean("is_correct"));
                    sa.setQuestionTextSnapshot(rs.getString("q_text"));
                    sa.setOptionASnapshot(rs.getString("opt_a"));
                    sa.setOptionBSnapshot(rs.getString("opt_b"));
                    sa.setOptionCSnapshot(rs.getString("opt_c"));
                    sa.setOptionDSnapshot(rs.getString("opt_d"));
                    sa.setCorrectOptionSnapshot(rs.getString("correct_opt"));
                    sa.setMarksSnapshot(rs.getBigDecimal("marks_snapshot"));
                    sa.setMarksAwarded(rs.getBigDecimal("marks_awarded"));
                    answers.add(sa);
                }
            }
        }
        return answers;
    }

    public Map<Integer, String> findSavedAnswersMap(int attemptId) throws SQLException {
        Map<Integer, String> answers = new LinkedHashMap<>();
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_SAVED_ANSWERS)) {
            ps.setInt(1, attemptId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String opt = rs.getString("selected_option");
                    if (opt != null && !opt.isBlank()) {
                        answers.put(rs.getInt("question_id"), opt);
                    }
                }
            }
        }
        return answers;
    }

    /**
     * Atomically starts a new attempt or resumes an active attempt for {@code (studentId, examId)}.
     */
    public StartAttemptOutcome startOrResumeAttempt(int studentId, int examId, LocalDateTime serverNow)
            throws SQLException {
        try (Connection conn = connectionSupplier.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int durationMinutes;
                LocalDateTime examEnd;
                BigDecimal marksPerQuestion;
                BigDecimal negativeMarks;
                try (PreparedStatement ps = conn.prepareStatement(SQL_LOCK_PUBLISHED_EXAM)) {
                    ps.setInt(1, examId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return new StartAttemptOutcome(StartOutcomeStatus.NOT_ELIGIBLE, null,
                                    "Examination not found.");
                        }
                        String status = rs.getString("status");
                        int qCount = rs.getInt("question_count");
                        Timestamp startTs = rs.getTimestamp("start_time");
                        Timestamp endTs = rs.getTimestamp("end_time");
                        durationMinutes = rs.getInt("duration_minutes");
                        marksPerQuestion = rs.getBigDecimal("marks_per_question");
                        BigDecimal rawNeg = rs.getBigDecimal("negative_marks");
                        negativeMarks = rawNeg != null ? rawNeg : BigDecimal.ZERO;

                        if (!Exam.STATUS_PUBLISHED.equals(status) || qCount <= 0 || startTs == null || endTs == null) {
                            conn.rollback();
                            return new StartAttemptOutcome(StartOutcomeStatus.NOT_ELIGIBLE, null,
                                    "This examination is not currently available.");
                        }
                        LocalDateTime examStart = startTs.toLocalDateTime();
                        examEnd = endTs.toLocalDateTime();
                        if (serverNow.isBefore(examStart) || !serverNow.isBefore(examEnd)) {
                            conn.rollback();
                            return new StartAttemptOutcome(StartOutcomeStatus.NOT_ELIGIBLE, null,
                                    "This examination is outside its scheduled availability window.");
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(SQL_LOCK_ATTEMPT_BY_STUDENT_AND_EXAM)) {
                    ps.setInt(1, studentId);
                    ps.setInt(2, examId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            ExamAttempt existing = mapLockedAttempt(rs);
                            if (existing.isFinalized()) {
                                conn.rollback();
                                return new StartAttemptOutcome(StartOutcomeStatus.ALREADY_SUBMITTED, existing,
                                        "You have already submitted this examination.");
                            }
                            if (existing.getExpiresAt() != null && !existing.getExpiresAt().isAfter(serverNow)) {
                                finalizeAndEvaluateLockedAttempt(
                                        conn, existing, ExamAttempt.STATUS_AUTO_SUBMITTED, existing.getExpiresAt(), serverNow);
                                conn.commit();
                                return new StartAttemptOutcome(StartOutcomeStatus.EXPIRED, existing,
                                        "Your examination time expired and the attempt was automatically submitted.");
                            }
                            conn.commit();
                            return new StartAttemptOutcome(StartOutcomeStatus.RESUMED, existing, null);
                        }
                    }
                }

                LocalDateTime candidateExpiry = serverNow.plusMinutes(durationMinutes);
                LocalDateTime expiresAt = candidateExpiry.isBefore(examEnd) ? candidateExpiry : examEnd;

                int attemptId;
                try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_ATTEMPT, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, studentId);
                    ps.setInt(2, examId);
                    ps.setInt(3, durationMinutes);
                    ps.setTimestamp(4, Timestamp.valueOf(serverNow));
                    ps.setTimestamp(5, Timestamp.valueOf(expiresAt));
                    if (marksPerQuestion != null) {
                        ps.setBigDecimal(6, marksPerQuestion);
                    } else {
                        ps.setNull(6, Types.DECIMAL);
                    }
                    ps.setBigDecimal(7, negativeMarks);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Creating exam attempt failed; no ID returned.");
                        }
                        attemptId = keys.getInt(1);
                    }
                }

                ExamAttempt created = new ExamAttempt();
                created.setId(attemptId);
                created.setStudentId(studentId);
                created.setExamId(examId);
                created.setDurationMinutes(durationMinutes);
                created.setStartedAt(serverNow);
                created.setExpiresAt(expiresAt);
                created.setStatus(ExamAttempt.STATUS_IN_PROGRESS);
                created.setMarksPerQuestionSnapshot(marksPerQuestion);
                created.setNegativeMarksSnapshot(negativeMarks);

                conn.commit();
                return new StartAttemptOutcome(StartOutcomeStatus.STARTED, created, null);
            } catch (SQLIntegrityConstraintViolationException dupEx) {
                rollbackQuietly(conn);
                Optional<ExamAttempt> raced = findAttemptByStudentAndExam(studentId, examId);
                if (raced.isPresent()) {
                    ExamAttempt existing = raced.get();
                    StartOutcomeStatus st = existing.isFinalized()
                            ? StartOutcomeStatus.ALREADY_SUBMITTED
                            : StartOutcomeStatus.RESUMED;
                    return new StartAttemptOutcome(st, existing, null);
                }
                throw dupEx;
            } catch (SQLException | RuntimeException ex) {
                rollbackSafely(conn, ex);
                throw ex;
            } finally {
                restoreAutoCommit(conn, originalAutoCommit);
            }
        }
    }

    /**
     * Validates attempt ownership, active status, server-side expiry, and exam question membership
     * before upserting a student's selected option.
     */
    public SaveAnswerStatus saveAnswer(int attemptId,
                                       int studentId,
                                       int questionId,
                                       String selectedOption,
                                       LocalDateTime serverNow) throws SQLException {
        try (Connection conn = connectionSupplier.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                ExamAttempt attempt;
                try (PreparedStatement ps = conn.prepareStatement(SQL_LOCK_ATTEMPT_BY_ID_FOR_STUDENT)) {
                    ps.setInt(1, attemptId);
                    ps.setInt(2, studentId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return SaveAnswerStatus.NOT_FOUND;
                        }
                        attempt = mapLockedAttempt(rs);
                    }
                }

                if (attempt.isFinalized()) {
                    conn.rollback();
                    return SaveAnswerStatus.ALREADY_SUBMITTED;
                }

                if (attempt.getExpiresAt() != null && !attempt.getExpiresAt().isAfter(serverNow)) {
                    finalizeAndEvaluateLockedAttempt(
                            conn, attempt, ExamAttempt.STATUS_AUTO_SUBMITTED, attempt.getExpiresAt(), serverNow);
                    conn.commit();
                    return SaveAnswerStatus.EXPIRED;
                }

                if (!isQuestionInExam(conn, attempt.getExamId(), questionId)) {
                    conn.rollback();
                    return SaveAnswerStatus.INVALID_QUESTION;
                }

                upsertAnswer(conn, attemptId, questionId, selectedOption);
                conn.commit();
                return SaveAnswerStatus.SAVED;
            } catch (SQLException | RuntimeException ex) {
                rollbackSafely(conn, ex);
                throw ex;
            } finally {
                restoreAutoCommit(conn, originalAutoCommit);
            }
        }
    }

    /**
     * Finalizes and automatically evaluates an attempt inside one atomic transaction.
     */
    public FinalizeOutcome finalizeAttempt(int attemptId,
                                           int studentId,
                                           Integer finalQuestionId,
                                           String finalSelectedOption,
                                           LocalDateTime serverNow) throws SQLException {
        try (Connection conn = connectionSupplier.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                ExamAttempt attempt;
                try (PreparedStatement ps = conn.prepareStatement(SQL_LOCK_ATTEMPT_BY_ID_FOR_STUDENT)) {
                    ps.setInt(1, attemptId);
                    ps.setInt(2, studentId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return new FinalizeOutcome(FinalizeStatus.NOT_FOUND, null);
                        }
                        attempt = mapLockedAttempt(rs);
                    }
                }

                if (attempt.isFinalized()) {
                    conn.rollback();
                    return new FinalizeOutcome(FinalizeStatus.ALREADY_FINALIZED, attempt);
                }

                boolean expired = attempt.getExpiresAt() != null && !attempt.getExpiresAt().isAfter(serverNow);
                if (!expired && finalQuestionId != null && finalQuestionId > 0
                        && isQuestionInExam(conn, attempt.getExamId(), finalQuestionId)) {
                    upsertAnswer(conn, attemptId, finalQuestionId, finalSelectedOption);
                }

                String finalStatus = expired ? ExamAttempt.STATUS_AUTO_SUBMITTED : ExamAttempt.STATUS_SUBMITTED;
                LocalDateTime submittedAt = expired ? attempt.getExpiresAt() : serverNow;

                finalizeAndEvaluateLockedAttempt(conn, attempt, finalStatus, submittedAt, serverNow);

                conn.commit();
                return new FinalizeOutcome(FinalizeStatus.FINALIZED, attempt);
            } catch (SQLException | RuntimeException ex) {
                rollbackSafely(conn, ex);
                throw ex;
            } finally {
                restoreAutoCommit(conn, originalAutoCommit);
            }
        }
    }

    /**
     * Evaluates an already finalized attempt whose evaluation_status is still PENDING or FAILED.
     */
    public boolean evaluatePendingAttempt(int attemptId, int studentId, LocalDateTime serverNow) throws SQLException {
        try (Connection conn = connectionSupplier.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                ExamAttempt attempt;
                try (PreparedStatement ps = conn.prepareStatement(SQL_LOCK_ATTEMPT_BY_ID_FOR_STUDENT)) {
                    ps.setInt(1, attemptId);
                    ps.setInt(2, studentId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return false;
                        }
                        attempt = mapLockedAttempt(rs);
                    }
                }

                if (!attempt.isFinalized() || attempt.isEvaluated()) {
                    conn.rollback();
                    return attempt.isEvaluated();
                }

                EvaluationSummary summary = runEvaluationInsideTransaction(conn, attempt);
                try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_EVALUATION_ONLY)) {
                    ps.setBigDecimal(1, summary.score());
                    ps.setInt(2, summary.totalQuestions());
                    ps.setInt(3, summary.correctCount());
                    ps.setInt(4, summary.incorrectCount());
                    ps.setInt(5, summary.unansweredCount());
                    ps.setBigDecimal(6, summary.totalPossibleMarks());
                    ps.setBigDecimal(7, summary.percentage());
                    ps.setTimestamp(8, Timestamp.valueOf(serverNow));
                    ps.setInt(9, attempt.getId());
                    ps.executeUpdate();
                }

                conn.commit();
                return true;
            } catch (SQLException | RuntimeException ex) {
                rollbackSafely(conn, ex);
                throw ex;
            } finally {
                restoreAutoCommit(conn, originalAutoCommit);
            }
        }
    }

    private static void finalizeAndEvaluateLockedAttempt(Connection conn,
                                                         ExamAttempt attempt,
                                                         String finalStatus,
                                                         LocalDateTime submittedAt,
                                                         LocalDateTime serverNow) throws SQLException {
        List<Question> officialQuestions = loadOfficialQuestions(conn, attempt.getExamId());
        if (officialQuestions.isEmpty()) {
            try (PreparedStatement ps = conn.prepareStatement(SQL_MARK_ATTEMPT_FINALIZED_ONLY)) {
                ps.setString(1, finalStatus);
                ps.setTimestamp(2, Timestamp.valueOf(submittedAt));
                ps.setInt(3, attempt.getId());
                ps.executeUpdate();
            }
            attempt.setStatus(finalStatus);
            attempt.setSubmittedAt(submittedAt);
            return;
        }

        EvaluationSummary summary = runEvaluationInsideTransaction(conn, attempt, officialQuestions);
        try (PreparedStatement ps = conn.prepareStatement(SQL_FINALIZE_AND_EVALUATE_ATTEMPT)) {
            ps.setString(1, finalStatus);
            ps.setTimestamp(2, Timestamp.valueOf(submittedAt));
            ps.setBigDecimal(3, summary.score());
            ps.setInt(4, summary.totalQuestions());
            ps.setInt(5, summary.correctCount());
            ps.setInt(6, summary.incorrectCount());
            ps.setInt(7, summary.unansweredCount());
            ps.setBigDecimal(8, summary.totalPossibleMarks());
            ps.setBigDecimal(9, summary.percentage());
            ps.setTimestamp(10, Timestamp.valueOf(serverNow));
            ps.setInt(11, attempt.getId());
            ps.executeUpdate();
        }

        attempt.setStatus(finalStatus);
        attempt.setSubmittedAt(submittedAt);
        attempt.setScore(summary.score());
        attempt.setTotalQuestions(summary.totalQuestions());
        attempt.setCorrectCount(summary.correctCount());
        attempt.setIncorrectCount(summary.incorrectCount());
        attempt.setUnansweredCount(summary.unansweredCount());
        attempt.setTotalPossibleMarks(summary.totalPossibleMarks());
        attempt.setPercentage(summary.percentage());
        attempt.setEvaluationStatus(ExamAttempt.EVAL_EVALUATED);
        attempt.setEvaluatedAt(serverNow);
    }

    private static EvaluationSummary runEvaluationInsideTransaction(Connection conn, ExamAttempt attempt)
            throws SQLException {
        List<Question> officialQuestions = loadOfficialQuestions(conn, attempt.getExamId());
        return runEvaluationInsideTransaction(conn, attempt, officialQuestions);
    }

    private static EvaluationSummary runEvaluationInsideTransaction(Connection conn,
                                                                    ExamAttempt attempt,
                                                                    List<Question> officialQuestions)
            throws SQLException {
        Map<Integer, String> savedAnswers = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(SQL_FIND_SAVED_ANSWERS)) {
            ps.setInt(1, attempt.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String opt = rs.getString("selected_option");
                    if (opt != null && !opt.isBlank()) {
                        savedAnswers.put(rs.getInt("question_id"), opt);
                    }
                }
            }
        }

        EvaluationSummary summary = EvaluationService.evaluateQuestions(
                officialQuestions,
                savedAnswers,
                attempt.getMarksPerQuestionSnapshot(),
                attempt.getNegativeMarksSnapshot());

        try (PreparedStatement upsertPs = conn.prepareStatement(SQL_UPSERT_EVALUATED_SNAPSHOT)) {
            for (StudentAnswer ans : summary.evaluatedAnswers()) {
                upsertPs.setInt(1, attempt.getId());
                upsertPs.setInt(2, ans.getQuestionId());
                if (ans.getSelectedOption() == null) {
                    upsertPs.setNull(3, Types.CHAR);
                } else {
                    upsertPs.setString(3, ans.getSelectedOption());
                }
                upsertPs.setBoolean(4, ans.isCorrect());
                upsertPs.setString(5, ans.getQuestionTextSnapshot());
                upsertPs.setString(6, ans.getOptionASnapshot());
                upsertPs.setString(7, ans.getOptionBSnapshot());
                upsertPs.setString(8, ans.getOptionCSnapshot());
                upsertPs.setString(9, ans.getOptionDSnapshot());
                upsertPs.setString(10, ans.getCorrectOptionSnapshot());
                upsertPs.setBigDecimal(11, ans.getMarksSnapshot());
                upsertPs.setBigDecimal(12, ans.getMarksAwarded());
                upsertPs.addBatch();
            }
            upsertPs.executeBatch();
        }
        return summary;
    }

    private static List<Question> loadOfficialQuestions(Connection conn, int examId) throws SQLException {
        List<Question> questions = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(SQL_FIND_OFFICIAL_QUESTIONS_FOR_EVAL)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Question q = new Question();
                    q.setId(rs.getInt("id"));
                    q.setQuestionText(rs.getString("question_text"));
                    q.setOptionA(rs.getString("option_a"));
                    q.setOptionB(rs.getString("option_b"));
                    q.setOptionC(rs.getString("option_c"));
                    q.setOptionD(rs.getString("option_d"));
                    q.setCorrectOption(rs.getString("correct_option"));
                    q.setMarks(rs.getInt("marks"));
                    q.setCategory(rs.getString("category"));
                    q.setDifficulty(rs.getString("difficulty"));
                    questions.add(q);
                }
            }
        }
        return questions;
    }

    private static boolean isQuestionInExam(Connection conn, int examId, int questionId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_IS_QUESTION_IN_EXAM)) {
            ps.setInt(1, examId);
            ps.setInt(2, questionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static void upsertAnswer(Connection conn, int attemptId, int questionId, String selectedOption)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_UPSERT_ANSWER)) {
            ps.setInt(1, attemptId);
            ps.setInt(2, questionId);
            if (selectedOption == null || selectedOption.isBlank()) {
                ps.setNull(3, Types.CHAR);
            } else {
                ps.setString(3, selectedOption);
            }
            ps.executeUpdate();
        }
    }

    private static ExamAttempt mapLockedAttempt(ResultSet rs) throws SQLException {
        ExamAttempt attempt = new ExamAttempt();
        attempt.setId(rs.getInt("id"));
        attempt.setStudentId(rs.getInt("student_id"));
        attempt.setExamId(rs.getInt("exam_id"));
        attempt.setDurationMinutes(rs.getInt("duration_minutes"));
        Timestamp st = rs.getTimestamp("started_at");
        attempt.setStartedAt(st != null ? st.toLocalDateTime() : null);
        Timestamp exp = rs.getTimestamp("expires_at");
        attempt.setExpiresAt(exp != null ? exp.toLocalDateTime() : null);
        Timestamp sub = rs.getTimestamp("submitted_at");
        attempt.setSubmittedAt(sub != null ? sub.toLocalDateTime() : null);
        attempt.setStatus(rs.getString("status"));
        attempt.setMarksPerQuestionSnapshot(rs.getBigDecimal("marks_per_question_snapshot"));
        BigDecimal neg = rs.getBigDecimal("negative_marks_snapshot");
        attempt.setNegativeMarksSnapshot(neg != null ? neg : BigDecimal.ZERO);
        String evalStatus = rs.getString("evaluation_status");
        attempt.setEvaluationStatus(evalStatus != null ? evalStatus : ExamAttempt.EVAL_PENDING);
        return attempt;
    }

    private static ExamAttempt mapAttemptWithExam(ResultSet rs) throws SQLException {
        ExamAttempt attempt = mapLockedAttempt(rs);
        BigDecimal score = rs.getBigDecimal("score");
        attempt.setScore(score != null ? score : BigDecimal.ZERO);
        int evalQCount = rs.getInt("total_questions");
        int assignedCount = rs.getInt("assigned_question_count");
        attempt.setTotalQuestions(evalQCount > 0 ? evalQCount : assignedCount);
        attempt.setCorrectCount(rs.getInt("correct_count"));
        attempt.setIncorrectCount(rs.getInt("incorrect_count"));
        attempt.setUnansweredCount(rs.getInt("unanswered_count"));
        BigDecimal totalPossible = rs.getBigDecimal("total_possible_marks");
        attempt.setTotalPossibleMarks(totalPossible != null ? totalPossible : BigDecimal.ZERO);
        BigDecimal pct = rs.getBigDecimal("percentage");
        attempt.setPercentage(pct != null ? pct : BigDecimal.ZERO);
        Timestamp evalTs = rs.getTimestamp("evaluated_at");
        attempt.setEvaluatedAt(evalTs != null ? evalTs.toLocalDateTime() : null);
        attempt.setExamTitle(rs.getString("exam_title"));
        attempt.setExamCategory(rs.getString("exam_category"));
        attempt.setExamTotalMarks(rs.getBigDecimal("exam_total_marks"));
        return attempt;
    }

    private static void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignored) {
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
        }
    }
}
