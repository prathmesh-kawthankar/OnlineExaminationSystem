<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.model.ExamAttempt" %>
<%@ page import="com.exam.model.StudentAnswer" %>
<%@ page import="com.exam.service.AdminAnalyticsService.AdminResultDetail" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="java.util.List" %>
<%
    String adminUsername = (String) request.getAttribute("adminUsername");
    String safeAdminUsername = HtmlEscapeUtil.escapeHtml(adminUsername);

    AdminResultDetail detail = (AdminResultDetail) request.getAttribute("resultDetail");
    ExamAttempt attempt = detail.attempt();
    List<StudentAnswer> answers = detail.answers();
    DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Result Details #<%= attempt.getId() %> &mdash; Online Examination System</title>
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
               href="${pageContext.request.contextPath}/admin/dashboard">
                <span class="brand-badge">OES</span>
                <span>Admin Dashboard</span>
            </a>
            <div class="ms-auto d-flex align-items-center gap-3">
                <span class="navbar-text text-white-50 small d-none d-sm-inline">
                    Signed in as <strong class="text-white"><%= safeAdminUsername %></strong>
                </span>
                <form method="post" action="${pageContext.request.contextPath}/admin/logout" class="d-inline">
<%= CsrfTokenUtil.hiddenInput(request) %>
                    <button type="submit" class="btn btn-outline-light btn-sm px-3">Logout</button>
                </form>
            </div>
        </div>
    </nav>

    <div class="container-fluid flex-grow-1">
        <div class="row h-100">
            <aside class="col-12 col-md-3 col-lg-2 bg-white border-end py-4 px-3 admin-sidebar">
                <div class="small text-uppercase text-muted fw-semibold mb-3 px-2">Navigation</div>
                <nav class="nav nav-pills flex-column gap-1" aria-label="Admin navigation">
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/dashboard">Dashboard Overview</a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/questions">Question Bank</a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/exams">Exams</a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/students">Students</a>
                    <a class="nav-link active" href="${pageContext.request.contextPath}/admin/results">Results &amp; Analytics</a>
                </nav>
            </aside>

            <main class="col-12 col-md-9 col-lg-10 py-4 px-md-4">
                <div class="d-flex justify-content-between align-items-center mb-4">
                    <div>
                        <h1 class="h3 fw-bold mb-1">
                            Attempt #<%= attempt.getId() %> &mdash; <%= HtmlEscapeUtil.escapeHtml(attempt.getExamTitle()) %>
                        </h1>
                        <p class="text-muted small mb-0">
                            Read-only audit view of student evaluation and recorded snapshots.
                        </p>
                    </div>
                    <a href="${pageContext.request.contextPath}/admin/results" class="btn btn-outline-secondary btn-sm px-3">
                        Back to Results
                    </a>
                </div>

                <!-- Student & Attempt Summary -->
                <div class="card border-0 shadow-sm rounded-4 mb-4">
                    <div class="card-body p-4">
                        <div class="row g-3 small">
                            <div class="col-12 col-md-4">
                                <div class="text-muted">Student</div>
                                <div class="fw-bold"><%= HtmlEscapeUtil.escapeHtml(attempt.getStudentFullName()) %></div>
                                <div class="text-muted">
                                    @<%= HtmlEscapeUtil.escapeHtml(attempt.getStudentUsername()) %>
                                    &middot; <%= HtmlEscapeUtil.escapeHtml(attempt.getStudentEmail()) %>
                                </div>
                            </div>
                            <div class="col-12 col-md-4">
                                <div class="text-muted">Timing</div>
                                <div>Started: <%= attempt.getStartedAt() != null ? attempt.getStartedAt().format(dtFmt) : "-" %></div>
                                <div>Submitted: <%= attempt.getSubmittedAt() != null ? attempt.getSubmittedAt().format(dtFmt) : "-" %></div>
                            </div>
                            <div class="col-12 col-md-4">
                                <div class="text-muted">Outcome</div>
                                <div class="fs-5 fw-bold text-primary">
                                    <%= attempt.getScore() %> / <%= attempt.getTotalPossibleMarks() %> (<%= attempt.getPercentage() %>%)
                                </div>
                                <span class="badge bg-light text-dark border"><%= HtmlEscapeUtil.escapeHtml(attempt.getStatus()) %></span>
                                <span class="badge <%= attempt.isPassed() ? "bg-success" : "bg-danger" %> ms-1">
                                    <%= attempt.isEvaluated() ? (attempt.isPassed() ? "PASS" : "FAIL") : attempt.getEvaluationStatus() %>
                                </span>
                            </div>
                        </div>
                        <hr>
                        <div class="d-flex flex-wrap gap-4 small">
                            <span>Correct: <strong class="text-success"><%= attempt.getCorrectCount() %></strong></span>
                            <span>Incorrect: <strong class="text-danger"><%= attempt.getIncorrectCount() %></strong></span>
                            <span>Unanswered: <strong class="text-secondary"><%= attempt.getUnansweredCount() %></strong></span>
                        </div>
                    </div>
                </div>

                <!-- Question Responses -->
                <h2 class="h5 fw-bold mb-3">Recorded Responses</h2>
                <div class="d-flex flex-column gap-3">
                <% int num = 1;
                   for (StudentAnswer ans : answers) {
                       boolean unanswered = ans.getSelectedOption() == null || ans.getSelectedOption().isBlank();
                %>
                    <div class="card border-0 shadow-sm rounded-4">
                        <div class="card-body p-3 p-md-4">
                            <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                                <div class="fw-semibold">
                                    Q<%= num++ %>. <%= HtmlEscapeUtil.escapeHtml(ans.getQuestionTextSnapshot()) %>
                                </div>
                                <span class="badge <%= unanswered ? "bg-secondary-subtle text-secondary" : (ans.isCorrect() ? "bg-success-subtle text-success" : "bg-danger-subtle text-danger") %>">
                                    <%= unanswered ? "Unanswered" : (ans.isCorrect() ? "Correct" : "Incorrect") %>
                                    (<%= ans.getMarksAwarded() %>)
                                </span>
                            </div>
                            <div class="small text-muted">
                                Selected: <strong><%= unanswered ? "None" : HtmlEscapeUtil.escapeHtml(ans.getSelectedOption()) %></strong>
                                &middot; Correct Answer: <strong><%= HtmlEscapeUtil.escapeHtml(ans.getCorrectOptionSnapshot()) %></strong>
                            </div>
                        </div>
                    </div>
                <% } %>
                </div>
            </main>
        </div>
    </div>

    <footer class="bg-white border-top py-3 mt-auto">
        <div class="container-fluid text-center text-muted small">
            &copy; 2026 OnlineExaminationSystem &mdash; Admin Result Audit
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
