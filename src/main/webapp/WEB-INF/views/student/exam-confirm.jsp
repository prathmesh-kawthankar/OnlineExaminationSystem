<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.model.ExamAttempt" %>
<%@ page import="com.exam.service.StudentExamService.ExamSessionData" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%
    ExamSessionData data = (ExamSessionData) request.getAttribute("examSession");
    ExamAttempt attempt = data.attempt();
    int totalQuestions = (Integer) request.getAttribute("totalQuestions");
    int answeredCount = (Integer) request.getAttribute("answeredCount");
    int unansweredCount = (Integer) request.getAttribute("unansweredCount");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Confirm Submission &mdash; Online Examination System</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css"
          rel="stylesheet"
          integrity="sha384-QWTKZyjpPEjISv5WaRU9OFeRpok6YctnYmDr5pNlyT2bRjXh0JMhjY6hW+ALEwIH"
          crossorigin="anonymous">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body class="d-flex flex-column min-vh-100 bg-light" data-protected-page="true">

    <nav class="navbar navbar-dark bg-primary shadow-sm">
        <div class="container">
            <span class="navbar-brand fw-bold">
                <%= HtmlEscapeUtil.escapeHtml(attempt.getExamTitle()) %> &mdash; Review &amp; Submit
            </span>
            <div class="badge bg-light text-dark fs-6 px-3 py-2"
                 id="examTimerDisplay"
                 data-remaining-seconds="<%= data.remainingSeconds() %>"
                 data-exam-form-id="confirmSubmitForm">
                --:--
            </div>
        </div>
    </nav>

    <main class="flex-grow-1 d-flex align-items-center py-5">
        <div class="container">
            <div class="row justify-content-center">
                <div class="col-12 col-md-8 col-lg-6">
                    <div class="card border-0 shadow-lg rounded-4">
                        <div class="card-body p-4 p-md-5 text-center">
                            <h1 class="h3 fw-bold mb-2">Confirm Final Submission</h1>
                            <p class="text-muted small mb-4">
                                Once submitted, your answers are locked and cannot be modified.
                            </p>

                            <div class="row g-3 bg-light rounded-3 p-3 mb-4">
                                <div class="col-4">
                                    <div class="text-muted small">Total Questions</div>
                                    <div class="fs-4 fw-bold"><%= totalQuestions %></div>
                                </div>
                                <div class="col-4">
                                    <div class="text-muted small">Answered</div>
                                    <div class="fs-4 fw-bold text-success"><%= answeredCount %></div>
                                </div>
                                <div class="col-4">
                                    <div class="text-muted small">Unanswered</div>
                                    <div class="fs-4 fw-bold text-warning-emphasis"><%= unansweredCount %></div>
                                </div>
                            </div>

                            <% if (unansweredCount > 0) { %>
                                <div class="alert alert-warning small text-start mb-4">
                                    You still have <strong><%= unansweredCount %></strong> unanswered question(s). You can return to the examination to review them before submitting.
                                </div>
                            <% } %>

                            <form method="post"
                                  action="${pageContext.request.contextPath}/student/exam/submit"
                                  id="confirmSubmitForm"
                                  data-prevent-resubmit="true"
                                  class="needs-validation"
                                  novalidate>
<%= CsrfTokenUtil.hiddenInput(request) %>
                                <input type="hidden" name="attemptId" value="<%= attempt.getId() %>">
                                <div class="d-flex flex-wrap justify-content-center gap-3">
                                    <a href="${pageContext.request.contextPath}/student/exam/take?attemptId=<%= attempt.getId() %>&q=1"
                                       class="btn btn-outline-secondary btn-lg px-4">
                                        Return to Exam
                                    </a>
                                    <button type="submit"
                                            class="btn btn-success btn-lg px-4 fw-semibold"
                                            data-loading-text="Submitting...">
                                        Submit Examination
                                    </button>
                                </div>
                            </form>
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
