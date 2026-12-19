package com.exam.service;

import com.exam.dao.QuestionDAO;
import com.exam.model.Question;
import com.exam.service.QuestionService.OperationResult;
import com.exam.service.QuestionService.OperationStatus;
import com.exam.service.QuestionService.QuestionPage;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class QuestionServiceTest {

    @Test
    void createQuestionValidatesInputsAndRejectsInvalidPayloads() throws SQLException {
        QuestionDAO dao = mock(QuestionDAO.class);
        QuestionService service = new QuestionService(dao);

        assertEquals(OperationStatus.VALIDATION_ERROR,
                service.createQuestion("", "A", "B", "C", "D", "A", "1", "Java", "EASY").status());
        assertEquals(OperationStatus.VALIDATION_ERROR,
                service.createQuestion("Valid question?", "A", "", "C", "D", "A", "1", "Java", "EASY").status());
        assertEquals(OperationStatus.VALIDATION_ERROR,
                service.createQuestion("Valid question?", "A", "B", "C", "D", "E", "1", "Java", "EASY").status());
        assertEquals(OperationStatus.VALIDATION_ERROR,
                service.createQuestion("Valid question?", "A", "B", "C", "D", "A", "0", "Java", "EASY").status());
        assertEquals(OperationStatus.VALIDATION_ERROR,
                service.createQuestion("Valid question?", "A", "B", "C", "D", "A", "1", "Java", "INVALID").status());

        verify(dao, never()).create(any());
    }

    @Test
    void createQuestionSucceedsWithValidInputs() throws SQLException {
        QuestionDAO dao = mock(QuestionDAO.class);
        when(dao.create(any(Question.class))).thenReturn(42);

        QuestionService service = new QuestionService(dao);
        OperationResult result = service.createQuestion(
                "What does JVM stand for?",
                "Java Virtual Machine",
                "Java Visual Model",
                "Joint Vendor Module",
                "Java Variable Memory",
                "a",
                "2",
                "Java",
                "easy");

        assertTrue(result.isSuccess());
        assertEquals(OperationStatus.CREATED, result.status());
        assertEquals(42, result.questionId());
    }

    @Test
    void updateQuestionHandlesNotFoundInPlaceAndHistoricalVersioning() throws SQLException {
        QuestionDAO dao = mock(QuestionDAO.class);
        QuestionService service = new QuestionService(dao);

        when(dao.findById(999)).thenReturn(Optional.empty());
        assertEquals(OperationStatus.NOT_FOUND,
                service.updateQuestion(999, "Valid question?", "A", "B", "C", "D", "A", "1", "Java", "MEDIUM").status());

        Question unused = new Question();
        unused.setId(5);
        when(dao.findById(5)).thenReturn(Optional.of(unused));
        when(dao.isReferencedInStudentAnswers(5)).thenReturn(false);
        when(dao.hasAttemptedExamReference(5)).thenReturn(false);
        when(dao.isReferencedInExamQuestions(5)).thenReturn(false);
        when(dao.updateInPlace(any())).thenReturn(true);

        OperationResult inPlaceResult = service.updateQuestion(
                5, "Updated unused question?", "A", "B", "C", "D", "B", "2", "Java", "HARD");
        assertEquals(OperationStatus.UPDATED, inPlaceResult.status());
        verify(dao).updateInPlace(any());

        Question historical = new Question();
        historical.setId(6);
        when(dao.findById(6)).thenReturn(Optional.of(historical));
        when(dao.isReferencedInStudentAnswers(6)).thenReturn(true);
        when(dao.archiveAndCreateVersion(eq(6), any())).thenReturn(12);

        OperationResult versionedResult = service.updateQuestion(
                6, "Edited historical question?", "A", "B", "C", "D", "C", "2", "Java", "MEDIUM");
        assertEquals(OperationStatus.VERSIONED_NEW_QUESTION, versionedResult.status());
        assertEquals(12, versionedResult.questionId());
        verify(dao, never()).updateInPlace(argThatWithId(6));
    }

    @Test
    void deleteQuestionPreventsUnsafeDeletionWhenInUse() throws SQLException {
        QuestionDAO dao = mock(QuestionDAO.class);
        QuestionService service = new QuestionService(dao);

        Question used = new Question();
        used.setId(7);
        when(dao.findById(7)).thenReturn(Optional.of(used));
        when(dao.isReferencedInExamQuestions(7)).thenReturn(true);

        OperationResult refused = service.deleteQuestion(7);
        assertEquals(OperationStatus.IN_USE, refused.status());
        assertFalse(refused.isSuccess());
        verify(dao, never()).deleteById(7);

        Question unused = new Question();
        unused.setId(8);
        when(dao.findById(8)).thenReturn(Optional.of(unused));
        when(dao.isReferencedInExamQuestions(8)).thenReturn(false);
        when(dao.isReferencedInStudentAnswers(8)).thenReturn(false);
        when(dao.deleteById(8)).thenReturn(true);

        OperationResult deleted = service.deleteQuestion(8);
        assertEquals(OperationStatus.DELETED, deleted.status());
        assertTrue(deleted.isSuccess());
    }

    @Test
    void getQuestionsPageClampsPaginationAndPassesSearchFilters() throws SQLException {
        QuestionDAO dao = mock(QuestionDAO.class);
        when(dao.countQuestions("sql", "Databases", "MEDIUM", false)).thenReturn(25);
        when(dao.countAllQuestions()).thenReturn(30);
        when(dao.findQuestions("sql", "Databases", "MEDIUM", false, 10, 20)).thenReturn(List.of(new Question()));
        when(dao.findDistinctCategories()).thenReturn(List.of("Databases", "Java"));

        QuestionService service = new QuestionService(dao);
        QuestionPage page = service.getQuestionsPage(" sql ", " Databases ", "medium", false, 99, 10);

        assertEquals(3, page.totalPages());
        assertEquals(3, page.currentPage());
        assertEquals(25, page.totalFilteredCount());
        assertEquals(30, page.totalBankCount());
        verify(dao).findQuestions("sql", "Databases", "MEDIUM", false, 10, 20);
    }

    private static Question argThatWithId(int id) {
        return org.mockito.ArgumentMatchers.argThat(q -> q != null && q.getId() == id);
    }
}
