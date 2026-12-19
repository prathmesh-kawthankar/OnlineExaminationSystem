package com.exam.service;

import com.exam.dao.StudentExamDAO;
import com.exam.dao.StudentExamDAO.AvailableExamEntry;
import com.exam.dao.StudentExamDAO.FinalizeOutcome;
import com.exam.dao.StudentExamDAO.FinalizeStatus;
import com.exam.dao.StudentExamDAO.SaveAnswerStatus;
import com.exam.dao.StudentExamDAO.StartAttemptOutcome;
import com.exam.dao.StudentExamDAO.StartOutcomeStatus;
import com.exam.model.Exam;
import com.exam.model.ExamAttempt;
import com.exam.model.Question;
import com.exam.model.StudentAnswer;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Business logic for student exam discovery, attempt creation, server-side timing,
 * answer saving, and idempotent submission.
 */
public class StudentExamService {

    private static final Set<String> VALID_OPTIONS = Set.of("A", "B", "C", "D");

    private final StudentExamDAO studentExamDAO;
    private final Clock clock;

    public StudentExamService() {
        this(new StudentExamDAO(), Clock.systemDefaultZone());
    }

    public StudentExamService(StudentExamDAO studentExamDAO) {
        this(studentExamDAO, Clock.systemDefaultZone());
    }

    public StudentExamService(StudentExamDAO studentExamDAO, Clock clock) {
        this.studentExamDAO = Objects.requireNonNull(studentExamDAO, "studentExamDAO must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public record ExamInstructionsData(Exam exam, ExamAttempt existingAttempt, boolean currentlyOpen) {
    }

    public record ExamSessionData(ExamAttempt attempt,
                                  List<Question> questions,
                                  Map<Integer, String> savedAnswers,
                                  long remainingSeconds) {
    }

    public List<AvailableExamEntry> getAvailableExams(int studentId) throws SQLException {
        return studentExamDAO.findAvailableExamsForStudent(studentId, now());
    }

    public LocalDateTime getServerNow() {
        return now();
    }

    public Optional<ExamInstructionsData> getExamInstructions(int studentId, int examId) throws SQLException {
        Optional<Exam> examOpt = studentExamDAO.findPublishedExamById(examId);
        if (examOpt.isEmpty()) {
            return Optional.empty();
        }
        Exam exam = examOpt.get();
        if (exam.getQuestionCount() <= 0 || exam.getStartTime() == null || exam.getEndTime() == null) {
            return Optional.empty();
        }

        LocalDateTime serverNow = now();
        boolean open = !serverNow.isBefore(exam.getStartTime()) && serverNow.isBefore(exam.getEndTime());
        Optional<ExamAttempt> existingAttempt = studentExamDAO.findAttemptByStudentAndExam(studentId, examId);
        return Optional.of(new ExamInstructionsData(exam, existingAttempt.orElse(null), open));
    }

    public StartAttemptOutcome startOrResumeExam(int studentId, int examId, boolean confirmed) throws SQLException {
        if (!confirmed) {
            return new StartAttemptOutcome(
                    StartOutcomeStatus.NOT_ELIGIBLE,
                    null,
                    "Please confirm that you have read the exam instructions before starting.");
        }
        return studentExamDAO.startOrResumeAttempt(studentId, examId, now());
    }

    /**
     * Loads an active exam session if owned by the student and not expired.
     * Automatically finalizes expired IN_PROGRESS attempts on the server.
     */
    public Optional<ExamSessionData> loadExamSession(int attemptId, int studentId) throws SQLException {
        Optional<ExamAttempt> attemptOpt = studentExamDAO.findAttemptByIdForStudent(attemptId, studentId);
        if (attemptOpt.isEmpty()) {
            return Optional.empty();
        }

        ExamAttempt attempt = attemptOpt.get();
        LocalDateTime serverNow = now();
        if (attempt.isInProgress() && attempt.getExpiresAt() != null && !attempt.getExpiresAt().isAfter(serverNow)) {
            FinalizeOutcome finalized = studentExamDAO.finalizeAttempt(attemptId, studentId, null, null, serverNow);
            if (finalized.attempt() != null) {
                attempt = finalized.attempt();
                attempt.setExamTitle(attemptOpt.get().getExamTitle());
                attempt.setExamCategory(attemptOpt.get().getExamCategory());
                attempt.setExamTotalMarks(attemptOpt.get().getExamTotalMarks());
                attempt.setTotalQuestions(attemptOpt.get().getTotalQuestions());
            }
        }

        if (attempt.isFinalized()) {
            return Optional.of(new ExamSessionData(attempt, List.of(), Map.of(), 0L));
        }

        List<Question> questions = studentExamDAO.findQuestionsForExamWithoutAnswers(attempt.getExamId());
        Map<Integer, String> savedAnswers = studentExamDAO.findSavedAnswersMap(attemptId);
        long remainingSeconds = attempt.getExpiresAt() == null
                ? 0L
                : Math.max(0L, Duration.between(serverNow, attempt.getExpiresAt()).getSeconds());

        return Optional.of(new ExamSessionData(attempt, questions, savedAnswers, remainingSeconds));
    }

    public SaveAnswerStatus saveAnswer(int attemptId, int studentId, int questionId, String rawOption)
            throws SQLException {
        String normalizedOption = normalizeOption(rawOption);
        if (rawOption != null && !rawOption.isBlank() && normalizedOption == null) {
            return SaveAnswerStatus.INVALID_QUESTION;
        }
        return studentExamDAO.saveAnswer(attemptId, studentId, questionId, normalizedOption, now());
    }

    public FinalizeOutcome submitAttempt(int attemptId,
                                       int studentId,
                                       Integer finalQuestionId,
                                       String finalRawOption) throws SQLException {
        String normalized = normalizeOption(finalRawOption);
        return studentExamDAO.finalizeAttempt(attemptId, studentId, finalQuestionId, normalized, now());
    }

    public Optional<ExamAttempt> getAttemptForStudent(int attemptId, int studentId) throws SQLException {
        Optional<ExamAttempt> opt = studentExamDAO.findAttemptByIdForStudent(attemptId, studentId);
        if (opt.isPresent() && opt.get().isInProgress()) {
            LocalDateTime serverNow = now();
            if (opt.get().getExpiresAt() != null && !opt.get().getExpiresAt().isAfter(serverNow)) {
                studentExamDAO.finalizeAttempt(attemptId, studentId, null, null, serverNow);
                return studentExamDAO.findAttemptByIdForStudent(attemptId, studentId);
            }
        }
        return opt;
    }

    public int countAnsweredQuestions(int attemptId) throws SQLException {
        return studentExamDAO.findSavedAnswersMap(attemptId).size();
    }

    public record StudentResultDetail(ExamAttempt attempt, List<StudentAnswer> answers) {
    }

    public List<ExamAttempt> getStudentResultHistory(int studentId) throws SQLException {
        return studentExamDAO.findStudentResultHistory(studentId);
    }

    /**
     * Loads a finalized and evaluated result with answer review for its owning student only.
     * Never reveals answers if the attempt is still IN_PROGRESS.
     */
    public Optional<StudentResultDetail> getStudentResultDetail(int attemptId, int studentId) throws SQLException {
        Optional<ExamAttempt> attemptOpt = getAttemptForStudent(attemptId, studentId);
        if (attemptOpt.isEmpty()) {
            return Optional.empty();
        }
        ExamAttempt attempt = attemptOpt.get();
        if (!attempt.isFinalized()) {
            return Optional.empty();
        }
        if (!attempt.isEvaluated()) {
            boolean evaluated = studentExamDAO.evaluatePendingAttempt(attemptId, studentId, now());
            if (!evaluated) {
                return Optional.empty();
            }
            attempt = studentExamDAO.findAttemptByIdForStudent(attemptId, studentId).orElse(attempt);
        }
        List<StudentAnswer> answers = studentExamDAO.findResultAnswers(attemptId);
        return Optional.of(new StudentResultDetail(attempt, answers));
    }

    public static String normalizeOption(String rawOption) {
        if (rawOption == null || rawOption.isBlank()) {
            return null;
        }
        String upper = rawOption.trim().toUpperCase(Locale.ROOT);
        return VALID_OPTIONS.contains(upper) ? upper : null;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
