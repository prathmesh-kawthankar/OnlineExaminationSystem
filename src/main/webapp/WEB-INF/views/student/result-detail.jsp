<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.model.ExamAttempt" %>
<%@ page import="com.exam.model.StudentAnswer" %>
<%@ page import="com.exam.service.StudentExamService.StudentResultDetail" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="java.util.List" %>
<%
    String studentFullName = (String) request.getAttribute("studentFullName");
    String studentUsername = (String) request.getAttribute("studentUsername");
    String safeFullName = HtmlEscapeUtil.escapeHtml(studentFullName);
    String safeUsername = HtmlEscapeUtil.escapeHtml(studentUsername);

    StudentResultDetail detail = (StudentResultDetail) request.getAttribute("resultDetail");
    ExamAttempt attempt = detail.attempt();
    List<StudentAnswer> answers = detail.answers();
    DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= HtmlEscapeUtil.escapeHtml(attempt.getExamTitle()) %> &mdash; Result</title>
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
                    <a class="nav-link" href="${pageContext.request.contextPath}/student/exams">Available Exams</a>
                    <a class="nav-link active" href="${pageContext.request.contextPath}/student/results">My Results</a>
                </nav>
            </aside>

            <main class="col-12 col-md-9 col-lg-10 py-4 px-md-4">
                <div class="d-flex flex-column flex-sm-row justify-content-between align-items-sm-center gap-3 mb-4">
                    <div>
                        <div class="d-flex align-items-center gap-2 mb-1">
                            <h1 class="h3 fw-bold mb-0"><%= HtmlEscapeUtil.escapeHtml(attempt.getExamTitle()) %></h1>
                            <span class="badge <%= attempt.isPassed() ? "bg-success" : "bg-danger" %> rounded-pill px-3">
                                <%= attempt.isPassed() ? "PASS" : "FAIL" %>
                            </span>
                        </div>
                        <p class="text-muted small mb-0">
                            Student: <strong><%= safeFullName %></strong>
                            &middot; Attempted: <%= attempt.getStartedAt() != null ? attempt.getStartedAt().format(dtFmt) : "-" %>
                            &middot; Submitted: <%= attempt.getSubmittedAt() != null ? attempt.getSubmittedAt().format(dtFmt) : "-" %>
                        </p>
                    </div>
                    <a href="${pageContext.request.contextPath}/student/results" class="btn btn-outline-secondary btn-sm px-3">
                        Back to My Results
                    </a>
                </div>

                <!-- Score Summary Cards -->
                <div class="row g-3 mb-4">
                    <div class="col-6 col-md-4 col-xl-2">
                        <div class="card border-0 shadow-sm rounded-4 h-100">
                            <div class="card-body p-3">
                                <div class="text-muted small">Marks Obtained</div>
                                <div class="fs-4 fw-bold text-primary">
                                    <%= attempt.getScore() %> / <%= attempt.getTotalPossibleMarks() %>
                                </div>
                            </div>
                        </div>
                    </div>
                    <div class="col-6 col-md-4 col-xl-2">
                        <div class="card border-0 shadow-sm rounded-4 h-100">
                            <div class="card-body p-3">
                                <div class="text-muted small">Percentage</div>
                                <div class="fs-4 fw-bold"><%= attempt.getPercentage() %>%</div>
                            </div>
                        </div>
                    </div>
                    <div class="col-6 col-md-4 col-xl-2">
                        <div class="card border-0 shadow-sm rounded-4 h-100">
                            <div class="card-body p-3">
                                <div class="text-muted small">Total Questions</div>
                                <div class="fs-4 fw-bold"><%= attempt.getTotalQuestions() %></div>
                            </div>
                        </div>
                    </div>
                    <div class="col-6 col-md-4 col-xl-2">
                        <div class="card border-0 shadow-sm rounded-4 h-100">
                            <div class="card-body p-3">
                                <div class="text-muted small">Correct</div>
                                <div class="fs-4 fw-bold text-success"><%= attempt.getCorrectCount() %></div>
                            </div>
                        </div>
                    </div>
                    <div class="col-6 col-md-4 col-xl-2">
                        <div class="card border-0 shadow-sm rounded-4 h-100">
                            <div class="card-body p-3">
                                <div class="text-muted small">Incorrect</div>
                                <div class="fs-4 fw-bold text-danger"><%= attempt.getIncorrectCount() %></div>
                            </div>
                        </div>
                    </div>
                    <div class="col-6 col-md-4 col-xl-2">
                        <div class="card border-0 shadow-sm rounded-4 h-100">
                            <div class="card-body p-3">
                                <div class="text-muted small">Unanswered</div>
                                <div class="fs-4 fw-bold text-secondary"><%= attempt.getUnansweredCount() %></div>
                            </div>
                        </div>
                    </div>
                </div>

                <!-- Question-by-Question Answer Review -->
                <h2 class="h5 fw-bold mb-3">Answer Review</h2>
                <div class="d-flex flex-column gap-3">
                <% int num = 1;
                   for (StudentAnswer ans : answers) {
                       boolean unanswered = ans.getSelectedOption() == null || ans.getSelectedOption().isBlank();
                       String statusLabel = unanswered ? "Unanswered" : (ans.isCorrect() ? "Correct" : "Incorrect");
                       String statusBadge = unanswered
                               ? "bg-secondary-subtle text-secondary"
                               : (ans.isCorrect() ? "bg-success-subtle text-success" : "bg-danger-subtle text-danger");
                       String[][] opts = {
                           {"A", ans.getOptionASnapshot()},
                           {"B", ans.getOptionBSnapshot()},
                           {"C", ans.getOptionCSnapshot()},
                           {"D", ans.getOptionDSnapshot()}
                       };
                %>
                    <div class="card border-0 shadow-sm rounded-4">
                        <div class="card-body p-4">
                            <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                                <h3 class="h6 fw-bold mb-0">
                                    Q<%= num++ %>. <%= HtmlEscapeUtil.escapeHtml(ans.getQuestionTextSnapshot()) %>
                                </h3>
                                <div class="d-flex align-items-center gap-2 flex-shrink-0">
                                    <span class="badge <%= statusBadge %> rounded-pill"><%= statusLabel %></span>
                                    <span class="badge bg-light text-dark border">
                                        <%= ans.getMarksAwarded() %> / <%= ans.getMarksSnapshot() %>
                                    </span>
                                </div>
                            </div>

                            <div class="row g-2 small mt-2">
                                <% for (String[] opt : opts) {
                                    String key = opt[0];
                                    boolean isCorrectOpt = key.equalsIgnoreCase(ans.getCorrectOptionSnapshot());
                                    boolean isSelectedOpt = key.equalsIgnoreCase(ans.getSelectedOption());
                                    String boxClass = "border bg-white";
                                    if (isCorrectOpt) {
                                        boxClass = "border-success bg-success-subtle";
                                    } else if (isSelectedOpt) {
                                        boxClass = "border-danger bg-danger-subtle";
                                    }
                                %>
                                    <div class="col-12 col-md-6">
                                        <div class="p-2 rounded-3 <%= boxClass %>">
                                            <strong><%= key %>.</strong> <%= HtmlEscapeUtil.escapeHtml(opt[1]) %>
                                            <% if (isCorrectOpt) { %>
                                                <span class="badge bg-success ms-1">Correct</span>
                                            <% } %>
                                            <% if (isSelectedOpt && !isCorrectOpt) { %>
                                                <span class="badge bg-danger ms-1">Your Choice</span>
                                            <% } else if (isSelectedOpt) { %>
                                                <span class="badge bg-primary ms-1">Your Choice</span>
                                            <% } %>
                                        </div>
                                    </div>
                                <% } %>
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
            &copy; 2026 OnlineExaminationSystem &mdash; Student Result Review
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
