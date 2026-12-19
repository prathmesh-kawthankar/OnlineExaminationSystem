package com.exam.service;

import com.exam.model.Question;
import com.exam.service.EvaluationService.EvaluationSummary;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvaluationServiceTest {

    @Test
    void evaluatesMixedAnswersWithNegativeMarkingAndSnapshots() {
        Question q1 = question(1, "Q1?", "A", 2);
        Question q2 = question(2, "Q2?", "B", 2);
        Question q3 = question(3, "Q3?", "C", 2);
        Question q4 = question(4, "Q4?", "D", 2);

        Map<Integer, String> answers = Map.of(
                1, "A", // correct (+2.00)
                2, "C", // wrong (-0.50)
                3, "c"  // correct (+2.00)
                // 4 unanswered (0.00)
        );

        EvaluationSummary summary = EvaluationService.evaluateQuestions(
                List.of(q1, q2, q3, q4),
                answers,
                new BigDecimal("2.00"),
                new BigDecimal("0.50"));

        assertEquals(4, summary.totalQuestions());
        assertEquals(2, summary.correctCount());
        assertEquals(1, summary.incorrectCount());
        assertEquals(1, summary.unansweredCount());
        assertEquals(new BigDecimal("8.00"), summary.totalPossibleMarks());
        assertEquals(new BigDecimal("3.50"), summary.score());
        assertEquals(new BigDecimal("43.75"), summary.percentage());

        assertTrue(summary.evaluatedAnswers().get(0).isCorrect());
        assertFalse(summary.evaluatedAnswers().get(1).isCorrect());
        assertEquals("Q1?", summary.evaluatedAnswers().get(0).getQuestionTextSnapshot());
        assertEquals("A", summary.evaluatedAnswers().get(0).getCorrectOptionSnapshot());
    }

    @Test
    void handlesNoAnswersAllCorrectAllIncorrectAndZeroQuestions() {
        List<Question> twoQuestions = List.of(question(1, "Q1?", "A", 3), question(2, "Q2?", "B", 2));

        // No answers
        EvaluationSummary none = EvaluationService.evaluateQuestions(twoQuestions, Map.of(), null, BigDecimal.ONE);
        assertEquals(0, none.correctCount());
        assertEquals(0, none.incorrectCount());
        assertEquals(2, none.unansweredCount());
        assertEquals(BigDecimal.ZERO, none.score());
        assertEquals(new BigDecimal("0.00"), none.percentage());

        // All correct
        EvaluationSummary allOk = EvaluationService.evaluateQuestions(
                twoQuestions, Map.of(1, "A", 2, "B"), null, BigDecimal.ONE);
        assertEquals(2, allOk.correctCount());
        assertEquals(new BigDecimal("5"), allOk.score());
        assertEquals(new BigDecimal("100.00"), allOk.percentage());

        // All incorrect with negative marking
        EvaluationSummary allWrong = EvaluationService.evaluateQuestions(
                twoQuestions, Map.of(1, "D", 2, "D"), null, new BigDecimal("1.00"));
        assertEquals(2, allWrong.incorrectCount());
        assertEquals(new BigDecimal("-2.00"), allWrong.score());

        // Zero-question edge case (no divide by zero)
        EvaluationSummary zeroQ = EvaluationService.evaluateQuestions(List.of(), Map.of(), null, BigDecimal.ZERO);
        assertEquals(0, zeroQ.totalQuestions());
        assertEquals(BigDecimal.ZERO, zeroQ.totalPossibleMarks());
        assertEquals(new BigDecimal("0.00"), zeroQ.percentage());
    }

    private static Question question(int id, String text, String correct, int marks) {
        Question q = new Question();
        q.setId(id);
        q.setQuestionText(text);
        q.setOptionA("Opt A");
        q.setOptionB("Opt B");
        q.setOptionC("Opt C");
        q.setOptionD("Opt D");
        q.setCorrectOption(correct);
        q.setMarks(marks);
        return q;
    }
}
