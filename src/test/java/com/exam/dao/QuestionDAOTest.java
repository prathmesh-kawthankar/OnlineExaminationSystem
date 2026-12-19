package com.exam.dao;

import com.exam.model.Question;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class QuestionDAOTest {

    @Test
    void findQuestionsUsesParameterizedSearchFiltersAndPagination() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);

        when(conn.prepareStatement(contains("LIKE ? ESCAPE '!'"))).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(true).thenReturn(false);
        when(rs.getInt("id")).thenReturn(10);
        when(rs.getString("question_text")).thenReturn("What is JDBC?");
        when(rs.getString("option_a")).thenReturn("API");
        when(rs.getString("option_b")).thenReturn("OS");
        when(rs.getString("option_c")).thenReturn("IDE");
        when(rs.getString("option_d")).thenReturn("CSS");
        when(rs.getString("correct_option")).thenReturn("A");
        when(rs.getInt("marks")).thenReturn(2);
        when(rs.getString("category")).thenReturn("Java");
        when(rs.getString("difficulty")).thenReturn("EASY");
        when(rs.getBoolean("is_active")).thenReturn(true);
        when(rs.getTimestamp("created_at")).thenReturn(Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")));
        when(rs.getBoolean("in_use")).thenReturn(false);

        QuestionDAO dao = new QuestionDAO(() -> conn);
        List<Question> results = dao.findQuestions("100%_jdbc", "Java", "easy", false, 10, 20);

        assertEquals(1, results.size());
        assertEquals(10, results.get(0).getId());
        verify(ps).setObject(1, "%100!%!_jdbc%");
        verify(ps).setObject(2, "%100!%!_jdbc%");
        verify(ps).setObject(3, "Java");
        verify(ps).setObject(4, "EASY");
        verify(ps).setInt(5, 10);
        verify(ps).setInt(6, 20);
    }

    @Test
    void archiveAndCreateVersionRunsInTransactionAndReturnsNewId() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement archivePs = mock(PreparedStatement.class);
        PreparedStatement insertPs = mock(PreparedStatement.class);
        ResultSet keys = mock(ResultSet.class);

        when(conn.getAutoCommit()).thenReturn(true);
        when(conn.prepareStatement(eq("UPDATE questions SET is_active = ? WHERE id = ?"))).thenReturn(archivePs);
        when(archivePs.executeUpdate()).thenReturn(1);

        when(conn.prepareStatement(anyString(), eq(Statement.RETURN_GENERATED_KEYS))).thenReturn(insertPs);
        when(insertPs.getGeneratedKeys()).thenReturn(keys);
        when(keys.next()).thenReturn(true);
        when(keys.getInt(1)).thenReturn(99);

        Question updated = new Question(3, "Updated question?", "A1", "B1", "C1", "D1",
                "B", 2, "Java", "MEDIUM", true, null);

        QuestionDAO dao = new QuestionDAO(() -> conn);
        int newId = dao.archiveAndCreateVersion(3, updated);

        assertEquals(99, newId);
        verify(archivePs).setBoolean(1, false);
        verify(archivePs).setInt(2, 3);
        verify(conn).commit();
    }

    @Test
    void findByIdReturnsEmptyForNonPositiveId() throws SQLException {
        Connection conn = mock(Connection.class);
        QuestionDAO dao = new QuestionDAO(() -> conn);
        assertEquals(Optional.empty(), dao.findById(0));
        assertTrue(dao.findById(-5).isEmpty());
    }
}
