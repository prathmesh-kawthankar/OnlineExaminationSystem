<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.model.ExamAttempt" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%
    ExamAttempt attempt = (ExamAttempt) request.getAttribute("attempt");
    int answeredCount = (Integer) request.getAttribute("answeredCount");
    DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    boolean autoSubmitted = ExamAttempt.STATUS_AUTO_SUBMITTED.equals(attempt.getStatus());
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Examination Submitted &mdash; Online Examination System</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css"
          rel="stylesheet"
          integrity="sha384-QWTKZyjpPEjISv5WaRU9OFeRpok6YctnYmDr5pNlyT2bRjXh0JMhjY6hW+ALEwIH"
          crossorigin="anonymous">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body class="d-flex flex-column min-vh-100 bg-light" data-protected-page="true">

    <nav class="navbar navbar-dark bg-primary shadow-sm">
        <div class="container">
            <a class="navbar-brand fw-bold d-flex align-items-center gap-2"
               href="${pageContext.request.contextPath}/student/dashboard">
                <span class="brand-badge">OES</span>
                <span>Student Portal</span>
            </a>
        </div>
    </nav>

    <main class="flex-grow-1 d-flex align-items-center py-5">
        <div class="container">
            <div class="row justify-content-center">
                <div class="col-12 col-md-8 col-lg-6">
                    <div class="card border-0 shadow-lg rounded-4">
                        <div class="card-body p-4 p-md-5 text-center">
                            <span class="badge <%= autoSubmitted ? "bg-warning-subtle text-warning-emphasis" : "bg-success-subtle text-success" %> rounded-pill px-3 py-2 mb-3 fw-semibold">
                                <%= autoSubmitted ? "Time Expired &mdash; Automatically Submitted" : "Submission Recorded" %>
                            </span>
                            <h1 class="h3 fw-bold mb-2">
                                <%= HtmlEscapeUtil.escapeHtml(attempt.getExamTitle()) %>
                            </h1>
                            <p class="text-muted small mb-4">
                                Your examination responses have been locked and saved securely.
                            </p>

                            <dl class="row text-start bg-light rounded-3 p-3 mb-4 small">
                                <dt class="col-5 text-muted">Status</dt>
                                <dd class="col-7 fw-semibold"><%= HtmlEscapeUtil.escapeHtml(attempt.getStatus()) %></dd>
                                <dt class="col-5 text-muted">Questions Answered</dt>
                                <dd class="col-7 fw-semibold"><%= answeredCount %> / <%= attempt.getTotalQuestions() %></dd>
                                <dt class="col-5 text-muted mb-0">Submitted At</dt>
                                <dd class="col-7 fw-semibold mb-0">
                                    <%= attempt.getSubmittedAt() != null ? attempt.getSubmittedAt().format(dtFmt) : "-" %>
                                </dd>
                            </dl>

                            <div class="d-flex flex-wrap justify-content-center gap-3">
                                <% if (attempt.isEvaluated()) { %>
                                    <a href="${pageContext.request.contextPath}/student/results/view?attemptId=<%= attempt.getId() %>"
                                       class="btn btn-success px-4 fw-semibold">
                                        View Result &amp; Answer Review
                                    </a>
                                <% } %>
                                <a href="${pageContext.request.contextPath}/student/exams"
                                   class="btn btn-primary px-4 fw-semibold">
                                    Back to Available Exams
                                </a>
                                <a href="${pageContext.request.contextPath}/student/dashboard"
                                   class="btn btn-outline-secondary px-4">
                                    Student Dashboard
                                </a>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </main>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
