<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.dao.StudentExamDAO.AvailableExamEntry" %>
<%@ page import="com.exam.model.Exam" %>
<%@ page import="com.exam.model.ExamAttempt" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%@ page import="java.time.LocalDateTime" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="java.util.List" %>
<%
    String studentFullName = (String) request.getAttribute("studentFullName");
    String studentUsername = (String) request.getAttribute("studentUsername");
    String safeFullName = HtmlEscapeUtil.escapeHtml(studentFullName);
    String safeUsername = HtmlEscapeUtil.escapeHtml(studentUsername);
    String errorMessage = (String) request.getAttribute("errorMessage");

    @SuppressWarnings("unchecked")
    List<AvailableExamEntry> availableExams = (List<AvailableExamEntry>) request.getAttribute("availableExams");
    if (availableExams == null) {
        availableExams = List.of();
    }

    LocalDateTime serverNow = (LocalDateTime) request.getAttribute("serverNow");
    if (serverNow == null) {
        serverNow = LocalDateTime.now();
    }

    DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Available Examinations &mdash; Online Examination System</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css"
          rel="stylesheet"
          integrity="sha384-QWTKZyjpPEjISv5WaRU9OFeRpok6YctnYmDr5pNlyT2bRjXh0JMhjY6hW+ALEwIH"
          crossorigin="anonymous">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body class="d-flex flex-column min-vh-100 bg-light" data-protected-page="true">

    <nav class="navbar navbar-expand-lg navbar-dark bg-primary shadow-sm sticky-top">
        <div class="container-fluid px-lg-4">
            <a class="navbar-brand fw-bold d-flex align-items-center gap-2"
               href="${pageContext.request.contextPath}/student/dashboard">
                <span class="brand-badge">OES</span>
                <span>Student Portal</span>
            </a>
            <div class="ms-auto d-flex align-items-center gap-3">
                <span class="navbar-text text-white-50 small d-none d-sm-inline">
                    Signed in as <strong class="text-white"><%= safeFullName %></strong> (@<%= safeUsername %>)
                </span>
                <form method="post" action="${pageContext.request.contextPath}/student/logout" class="d-inline">
<%= CsrfTokenUtil.hiddenInput(request) %>
                    <button type="submit" class="btn btn-outline-light btn-sm px-3">Logout</button>
                </form>
            </div>
        </div>
    </nav>

    <div class="container-fluid flex-grow-1">
        <div class="row h-100">
            <aside class="col-12 col-md-3 col-lg-2 bg-white border-end py-4 px-3 admin-sidebar">
                <div class="small text-uppercase text-muted fw-semibold mb-3 px-2">Student Menu</div>
                <nav class="nav nav-pills flex-column gap-1" aria-label="Student navigation">
                    <a class="nav-link" href="${pageContext.request.contextPath}/student/dashboard">Dashboard</a>
                    <a class="nav-link active" href="${pageContext.request.contextPath}/student/exams">Available Exams</a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/student/results">My Results</a>
                </nav>
            </aside>

            <main class="col-12 col-md-9 col-lg-10 py-4 px-md-4">
                <div class="mb-4">
                    <h1 class="h3 fw-bold mb-1">Available Examinations</h1>
                    <p class="text-muted small mb-0">
                        Published examinations currently open or upcoming within their scheduled window.
                    </p>
                </div>

                <% if (errorMessage != null && !errorMessage.isBlank()) { %>
                    <div class="alert alert-danger alert-dismissible fade show" role="alert">
                        <%= HtmlEscapeUtil.escapeHtml(errorMessage) %>
                        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
                    </div>
                <% } %>

                <% if (availableExams.isEmpty()) { %>
                    <div class="card border-0 shadow-sm rounded-4">
                        <div class="card-body p-5 text-center">
                            <h2 class="h5 fw-bold mb-2">No Active Examinations Available</h2>
                            <p class="text-muted mb-0">
                                There are currently no published examinations open for your account. Check back later.
                            </p>
                        </div>
                    </div>
                <% } else { %>
                    <div class="row g-4">
                    <% for (AvailableExamEntry entry : availableExams) {
                        Exam ex = entry.exam();
                        String attemptStatus = entry.attemptStatus();
                        boolean inProgress = ExamAttempt.STATUS_IN_PROGRESS.equals(attemptStatus);
                        boolean submitted = ExamAttempt.STATUS_SUBMITTED.equals(attemptStatus)
                                || ExamAttempt.STATUS_AUTO_SUBMITTED.equals(attemptStatus);
                        boolean upcoming = ex.getStartTime() != null && serverNow.isBefore(ex.getStartTime());
                    %>
                        <div class="col-12 col-lg-6">
                            <div class="card border-0 shadow-sm rounded-4 h-100">
                                <div class="card-body p-4 d-flex flex-column">
                                    <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                                        <div>
                                            <span class="badge bg-light text-dark border mb-2">
                                                <%= HtmlEscapeUtil.escapeHtml(ex.getCategory()) %>
                                            </span>
                                            <h2 class="h5 fw-bold mb-1"><%= HtmlEscapeUtil.escapeHtml(ex.getTitle()) %></h2>
                                        </div>
                                        <% if (submitted) { %>
                                            <span class="badge bg-secondary-subtle text-secondary rounded-pill">Submitted</span>
                                        <% } else if (inProgress) { %>
                                            <span class="badge bg-warning-subtle text-warning-emphasis rounded-pill">In Progress</span>
                                        <% } else if (upcoming) { %>
                                            <span class="badge bg-info-subtle text-info-emphasis rounded-pill">Upcoming</span>
                                        <% } else { %>
                                            <span class="badge bg-success-subtle text-success rounded-pill">Available</span>
                                        <% } %>
                                    </div>

                                    <% if (ex.getDescription() != null && !ex.getDescription().isBlank()) { %>
                                        <p class="text-muted small mb-3"><%= HtmlEscapeUtil.escapeHtml(ex.getDescription()) %></p>
                                    <% } %>

                                    <div class="row g-2 small text-muted mb-4">
                                        <div class="col-6"><strong>Duration:</strong> <%= ex.getDurationMinutes() %> min</div>
                                        <div class="col-6"><strong>Questions:</strong> <%= ex.getQuestionCount() %></div>
                                        <div class="col-6"><strong>Total Marks:</strong> <%= ex.getTotalMarks() %></div>
                                        <div class="col-6"><strong>Negative Marks:</strong> <%= ex.getNegativeMarks() %></div>
                                        <div class="col-12">
                                            <strong>Window:</strong>
                                            <%= ex.getStartTime().format(dtFmt) %> &ndash; <%= ex.getEndTime().format(dtFmt) %>
                                        </div>
                                    </div>

                                    <div class="mt-auto">
                                        <% if (submitted && entry.attemptId() != null) { %>
                                            <a href="${pageContext.request.contextPath}/student/results/view?attemptId=<%= entry.attemptId() %>"
                                               class="btn btn-outline-success fw-semibold w-100">
                                                View Result &amp; Answers
                                            </a>
                                        <% } else if (inProgress && entry.attemptId() != null) { %>
                                            <a href="${pageContext.request.contextPath}/student/exam/take?attemptId=<%= entry.attemptId() %>&q=1"
                                               class="btn btn-warning fw-semibold w-100">
                                                Resume Examination
                                            </a>
                                        <% } else if (upcoming) { %>
                                            <a href="${pageContext.request.contextPath}/student/exams/instructions?examId=<%= ex.getId() %>"
                                               class="btn btn-outline-primary fw-semibold w-100">
                                                View Instructions &mdash; Starts <%= ex.getStartTime().format(dtFmt) %>
                                            </a>
                                        <% } else { %>
                                            <a href="${pageContext.request.contextPath}/student/exams/instructions?examId=<%= ex.getId() %>"
                                               class="btn btn-primary fw-semibold w-100">
                                                View Instructions &amp; Start
                                            </a>
                                        <% } %>
                                    </div>
                                </div>
                            </div>
                        </div>
                    <% } %>
                    </div>
                <% } %>
            </main>
        </div>
    </div>

    <footer class="bg-white border-top py-3 mt-auto">
        <div class="container-fluid text-center text-muted small">
            &copy; 2026 OnlineExaminationSystem &mdash; Student Examination Portal
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
