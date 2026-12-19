<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.model.Exam" %>
<%@ page import="com.exam.model.ExamAttempt" %>
<%@ page import="com.exam.service.StudentExamService.ExamInstructionsData" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%
    String studentFullName = (String) request.getAttribute("studentFullName");
    String safeFullName = HtmlEscapeUtil.escapeHtml(studentFullName);
    String errorMessage = (String) request.getAttribute("errorMessage");

    ExamInstructionsData data = (ExamInstructionsData) request.getAttribute("instructionsData");
    Exam exam = data.exam();
    ExamAttempt existingAttempt = data.existingAttempt();
    DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= HtmlEscapeUtil.escapeHtml(exam.getTitle()) %> &mdash; Instructions</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css"
          rel="stylesheet"
          integrity="sha384-QWTKZyjpPEjISv5WaRU9OFeRpok6YctnYmDr5pNlyT2bRjXh0JMhjY6hW+ALEwIH"
          crossorigin="anonymous">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body class="d-flex flex-column min-vh-100 bg-light" data-protected-page="true">

    <nav class="navbar navbar-expand-lg navbar-dark bg-primary shadow-sm">
        <div class="container">
            <a class="navbar-brand fw-bold d-flex align-items-center gap-2"
               href="${pageContext.request.contextPath}/student/dashboard">
                <span class="brand-badge">OES</span>
                <span>Student Portal</span>
            </a>
            <div class="ms-auto d-flex align-items-center gap-3">
                <span class="navbar-text text-white-50 small d-none d-sm-inline"><%= safeFullName %></span>
                <a href="${pageContext.request.contextPath}/student/exams" class="btn btn-outline-light btn-sm px-3">
                    Back to Exams
                </a>
            </div>
        </div>
    </nav>

    <main class="flex-grow-1 py-5">
        <div class="container">
            <div class="row justify-content-center">
                <div class="col-12 col-lg-8">
                    <div class="card border-0 shadow-sm rounded-4">
                        <div class="card-body p-4 p-md-5">
                            <span class="badge bg-primary-subtle text-primary rounded-pill px-3 py-2 mb-2 fw-semibold">
                                Examination Instructions
                            </span>
                            <h1 class="h3 fw-bold mb-2"><%= HtmlEscapeUtil.escapeHtml(exam.getTitle()) %></h1>
                            <% if (exam.getDescription() != null && !exam.getDescription().isBlank()) { %>
                                <p class="text-muted mb-4"><%= HtmlEscapeUtil.escapeHtml(exam.getDescription()) %></p>
                            <% } %>

                            <% if (errorMessage != null && !errorMessage.isBlank()) { %>
                                <div class="alert alert-danger" role="alert">
                                    <%= HtmlEscapeUtil.escapeHtml(errorMessage) %>
                                </div>
                            <% } %>

                            <div class="row g-3 bg-light rounded-3 p-3 mb-4 small">
                                <div class="col-6 col-md-3">
                                    <div class="text-muted">Duration</div>
                                    <div class="fw-bold fs-6"><%= exam.getDurationMinutes() %> min</div>
                                </div>
                                <div class="col-6 col-md-3">
                                    <div class="text-muted">Questions</div>
                                    <div class="fw-bold fs-6"><%= exam.getQuestionCount() %></div>
                                </div>
                                <div class="col-6 col-md-3">
                                    <div class="text-muted">Total Marks</div>
                                    <div class="fw-bold fs-6"><%= exam.getTotalMarks() %></div>
                                </div>
                                <div class="col-6 col-md-3">
                                    <div class="text-muted">Negative Marks</div>
                                    <div class="fw-bold fs-6"><%= exam.getNegativeMarks() %></div>
                                </div>
                                <div class="col-12">
                                    <div class="text-muted">Availability Window</div>
                                    <div class="fw-semibold">
                                        <%= exam.getStartTime().format(dtFmt) %> to <%= exam.getEndTime().format(dtFmt) %>
                                    </div>
                                </div>
                            </div>

                            <h2 class="h6 fw-bold mb-2">Rules &amp; Submission Instructions</h2>
                            <ul class="small text-muted mb-4">
                                <li>The countdown timer is controlled by the server and starts immediately once you begin.</li>
                                <li>Refreshing the page or navigating between questions preserves your saved answers without resetting the timer.</li>
                                <li>You can change your selected answers until you submit or until the server deadline expires.</li>
                                <li>When the allowed time expires, the examination is finalized automatically.</li>
                                <li>Only one attempt is permitted per student for this examination.</li>
                            </ul>

                            <% if (exam.getInstructions() != null && !exam.getInstructions().isBlank()) { %>
                                <div class="alert alert-info small mb-4">
                                    <strong>Exam-Specific Instructions:</strong><br>
                                    <%= HtmlEscapeUtil.escapeHtml(exam.getInstructions()) %>
                                </div>
                            <% } %>

                            <% if (existingAttempt != null && existingAttempt.isFinalized()) { %>
                                <div class="alert alert-secondary mb-3">
                                    You have already completed and submitted this examination.
                                </div>
                                <a href="${pageContext.request.contextPath}/student/exam/submitted?attemptId=<%= existingAttempt.getId() %>"
                                   class="btn btn-outline-primary px-4">
                                    View Submission Confirmation
                                </a>
                            <% } else if (!data.currentlyOpen()) { %>
                                <div class="alert alert-warning mb-0">
                                    This examination is outside its active schedule window and cannot be started right now.
                                </div>
                            <% } else { %>
                                <form method="post" action="${pageContext.request.contextPath}/student/exams/start"
                                      class="needs-validation" data-prevent-resubmit="true" novalidate>
<%= CsrfTokenUtil.hiddenInput(request) %>
                                    <input type="hidden" name="examId" value="<%= exam.getId() %>">
                                    <div class="form-check mb-4">
                                        <input class="form-check-input" type="checkbox" id="confirmStart"
                                               name="confirmed" value="1" required>
                                        <label class="form-check-label small fw-semibold" for="confirmStart">
                                            I have read and understood the examination rules and am ready to start.
                                        </label>
                                        <div class="invalid-feedback">
                                            You must confirm before starting the examination.
                                        </div>
                                    </div>
                                    <div class="d-flex flex-wrap gap-2">
                                        <button type="submit" class="btn btn-primary btn-lg px-4 fw-semibold"
                                                data-loading-text="Starting exam...">
                                            <%= existingAttempt != null ? "Resume Examination" : "Start Examination" %>
                                        </button>
                                        <a href="${pageContext.request.contextPath}/student/exams"
                                           class="btn btn-outline-secondary btn-lg px-4">
                                            Cancel
                                        </a>
                                    </div>
                                </form>
                            <% } %>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </main>

    <footer class="bg-white border-top py-3 mt-auto">
        <div class="container text-center text-muted small">
            &copy; 2026 OnlineExaminationSystem &mdash; Student Examination Portal
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
