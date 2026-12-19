package com.exam.service;

import com.exam.model.Question;
import com.exam.model.StudentAnswer;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Pure server-side evaluation engine calculating scores, negative marks,
 * percentages, and immutable per-question evaluation snapshots.
 */
public final class EvaluationService {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private EvaluationService() {
    }

    public record EvaluationSummary(
            int totalQuestions,
            int correctCount,
            int incorrectCount,
            int unansweredCount,
            BigDecimal totalPossibleMarks,
            BigDecimal score,
            BigDecimal percentage,
            List<StudentAnswer> evaluatedAnswers) {
    }

    /**
     * Evaluates all official exam questions against the student's saved answers.
     *
     * @param officialQuestions        ordered questions assigned to the exam (with {@code correctOption})
     * @param savedAnswers             map of {@code questionId -> selectedOption}
     * @param marksPerQuestionOverride nullable fixed marks per question; if null, uses each question's marks
     * @param negativeMarks            non-negative deduction applied for incorrect answers
     * @return immutable {@link EvaluationSummary} with per-question snapshots
     */
    public static EvaluationSummary evaluateQuestions(List<Question> officialQuestions,
                                                      Map<Integer, String> savedAnswers,
                                                      BigDecimal marksPerQuestionOverride,
                                                      BigDecimal negativeMarks) {
        List<Question> questions = officialQuestions == null ? List.of() : officialQuestions;
        Map<Integer, String> answers = savedAnswers == null ? Map.of() : savedAnswers;
        BigDecimal penalty = negativeMarks == null || negativeMarks.compareTo(BigDecimal.ZERO) < 0
                ? BigDecimal.ZERO
                : negativeMarks;

        int totalQuestions = questions.size();
        int correctCount = 0;
        int incorrectCount = 0;
        int unansweredCount = 0;
        BigDecimal totalPossibleMarks = BigDecimal.ZERO;
        BigDecimal score = BigDecimal.ZERO;
        List<StudentAnswer> evaluatedAnswers = new ArrayList<>(totalQuestions);

        for (Question q : questions) {
            BigDecimal qMarks = marksPerQuestionOverride != null
                    ? marksPerQuestionOverride
                    : BigDecimal.valueOf(Math.max(0, q.getMarks()));
            totalPossibleMarks = totalPossibleMarks.add(qMarks);

            String rawSelected = answers.get(q.getId());
            String selected = StudentExamService.normalizeOption(rawSelected);

            boolean isCorrect = false;
            BigDecimal marksAwarded;
            if (selected == null) {
                unansweredCount++;
                marksAwarded = BigDecimal.ZERO;
            } else if (q.getCorrectOption() != null && selected.equalsIgnoreCase(q.getCorrectOption().trim())) {
                correctCount++;
                isCorrect = true;
                marksAwarded = qMarks;
                score = score.add(qMarks);
            } else {
                incorrectCount++;
                marksAwarded = penalty.negate();
                score = score.subtract(penalty);
            }

            StudentAnswer snapshot = new StudentAnswer();
            snapshot.setQuestionId(q.getId());
            snapshot.setSelectedOption(selected);
            snapshot.setCorrect(isCorrect);
            snapshot.setQuestionTextSnapshot(q.getQuestionText());
            snapshot.setOptionASnapshot(q.getOptionA());
            snapshot.setOptionBSnapshot(q.getOptionB());
            snapshot.setOptionCSnapshot(q.getOptionC());
            snapshot.setOptionDSnapshot(q.getOptionD());
            snapshot.setCorrectOptionSnapshot(q.getCorrectOption());
            snapshot.setMarksSnapshot(qMarks);
            snapshot.setMarksAwarded(marksAwarded);
            evaluatedAnswers.add(snapshot);
        }

        BigDecimal percentage = totalPossibleMarks.compareTo(BigDecimal.ZERO) > 0
                ? score.multiply(ONE_HUNDRED).divide(totalPossibleMarks, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        return new EvaluationSummary(
                totalQuestions,
                correctCount,
                incorrectCount,
                unansweredCount,
                totalPossibleMarks,
                score,
                percentage,
                evaluatedAnswers);
    }
}
