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
    <title>Student Dashboard &mdash; Online Examination System</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css"
          rel="stylesheet"
          integrity="sha384-QWTKZyjpPEjISv5WaRU9OFeRpok6YctnYmDr5pNlyT2bRjXh0JMhjY6hW+ALEwIH"
          crossorigin="anonymous">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body class="d-flex flex-column min-vh-100 bg-light" data-protected-page="true">

    <!-- Top Student Navbar -->
    <nav class="navbar navbar-expand-lg navbar-dark bg-primary shadow-sm sticky-top">
        <div class="container-fluid px-lg-4">
            <a class="navbar-brand fw-bold d-flex align-items-center gap-2"
               href="${pageContext.request.contextPath}/student/dashboard">
                <span class="brand-badge">OES</span>
                <span>Student Portal</span>
            </a>
            <button class="navbar-toggler" type="button" data-bs-toggle="collapse"
                    data-bs-target="#studentTopNav" aria-controls="studentTopNav"
                    aria-expanded="false" aria-label="Toggle navigation">
                <span class="navbar-toggler-icon"></span>
            </button>
            <div class="collapse navbar-collapse" id="studentTopNav">
                <ul class="navbar-nav ms-auto align-items-lg-center gap-2 mt-2 mt-lg-0">
                    <li class="nav-item">
                        <span class="navbar-text text-white-50 small me-lg-2">
                            Signed in as <strong class="text-white"><%= safeFullName %></strong>
                            (@<%= safeUsername %>)
                        </span>
                    </li>
                    <li class="nav-item">
                        <form method="post" action="${pageContext.request.contextPath}/student/logout" class="d-inline">
<%= CsrfTokenUtil.hiddenInput(request) %>
                            <button type="submit" class="btn btn-outline-light btn-sm px-3">
                                Logout
                            </button>
                        </form>
                    </li>
                </ul>
            </div>
        </div>
    </nav>

    <!-- Dashboard Layout -->
    <div class="container-fluid flex-grow-1">
        <div class="row h-100">
            <!-- Sidebar Navigation -->
            <aside class="col-12 col-md-3 col-lg-2 bg-white border-end py-4 px-3 admin-sidebar">
                <div class="small text-uppercase text-muted fw-semibold mb-3 px-2">Student Menu</div>
                <nav class="nav nav-pills flex-column gap-1" aria-label="Student navigation">
                    <a class="nav-link active" href="${pageContext.request.contextPath}/student/dashboard">
                        Dashboard
                    </a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/student/exams">
                        Available Exams
                    </a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/student/results">
                        My Results
                    </a>
                </nav>
            </aside>

            <!-- Main Content -->
            <main class="col-12 col-md-9 col-lg-10 py-4 px-md-4">
                <!-- Welcome Banner -->
                <div class="card border-0 shadow-sm rounded-4 mb-4">
                    <div class="card-body p-4 d-flex flex-column flex-md-row justify-content-between align-items-md-center gap-3">
                        <div>
                            <span class="badge bg-success-subtle text-success rounded-pill px-3 py-1 mb-2">
                                Student Session Active
                            </span>
                            <h1 class="h3 fw-bold mb-1">
                                Welcome, <%= safeFullName %>
                            </h1>
                            <p class="text-muted mb-0">
                                Username: <strong>@<%= safeUsername %></strong> &mdash; Ready for upcoming online assessments.
                            </p>
                        </div>
                        <form method="post" action="${pageContext.request.contextPath}/student/logout">
<%= CsrfTokenUtil.hiddenInput(request) %>
                            <button type="submit" class="btn btn-outline-danger px-4">
                                Sign Out
                            </button>
                        </form>
                    </div>
                </div>

                <!-- Student Summary & Upcoming Exams Placeholder -->
                <div class="row g-4">
                    <div class="col-12 col-lg-4">
                        <div class="card border-0 shadow-sm rounded-4 h-100">
                            <div class="card-body p-4">
                                <h2 class="h5 fw-bold text-primary mb-3">Student Profile</h2>
                                <dl class="row mb-0 small">
                                    <dt class="col-5 text-muted">Full Name</dt>
                                    <dd class="col-7 fw-semibold"><%= safeFullName %></dd>
                                    <dt class="col-5 text-muted">Username</dt>
                                    <dd class="col-7 fw-semibold">@<%= safeUsername %></dd>
                                    <dt class="col-5 text-muted mb-0">Account Status</dt>
                                    <dd class="col-7 mb-0"><span class="badge bg-success">Active</span></dd>
                                </dl>
                            </div>
                        </div>
                    </div>

                    <div class="col-12 col-lg-8">
                        <div class="card border-0 shadow-sm rounded-4 h-100">
                            <div class="card-body p-4">
                                <div class="d-flex justify-content-between align-items-center mb-3">
                                    <h2 class="h5 fw-bold text-primary mb-0">Published Examinations</h2>
                                    <a href="${pageContext.request.contextPath}/student/exams"
                                       class="btn btn-primary btn-sm px-3 fw-semibold">
                                        Browse All Exams
                                    </a>
                                </div>
                                <% if (availableExams.isEmpty()) { %>
                                    <div class="p-4 rounded-3 bg-light border text-center">
                                        <p class="fw-semibold mb-1">No active or upcoming examinations right now.</p>
                                        <p class="text-muted small mb-0">
                                            When an administrator publishes an examination with questions, it will appear here.
                                        </p>
                                    </div>
                                <% } else { %>
                                    <div class="list-group list-group-flush border rounded-3">
                                        <% int shown = 0;
                                           for (AvailableExamEntry entry : availableExams) {
                                               if (shown >= 5) {
                                                   break;
                                               }
                                               shown++;
                                               Exam ex = entry.exam();
                                               String attemptStatus = entry.attemptStatus();
                                               boolean inProgress = ExamAttempt.STATUS_IN_PROGRESS.equals(attemptStatus);
                                               boolean submitted = ExamAttempt.STATUS_SUBMITTED.equals(attemptStatus)
                                                       || ExamAttempt.STATUS_AUTO_SUBMITTED.equals(attemptStatus);
                                               boolean upcoming = ex.getStartTime() != null && serverNow.isBefore(ex.getStartTime());
                                        %>
                                            <div class="list-group-item d-flex flex-column flex-sm-row justify-content-between align-items-sm-center gap-2 py-3">
                                                <div>
                                                    <div class="fw-semibold"><%= HtmlEscapeUtil.escapeHtml(ex.getTitle()) %></div>
                                                    <div class="text-muted small">
                                                        <%= ex.getQuestionCount() %> questions &middot; <%= ex.getDurationMinutes() %> min
                                                        &middot; <%= ex.getStartTime().format(dtFmt) %> &ndash; <%= ex.getEndTime().format(dtFmt) %>
                                                    </div>
                                                </div>
                                                <div class="d-flex align-items-center gap-2">
                                                    <% if (submitted && entry.attemptId() != null) { %>
                                                        <a href="${pageContext.request.contextPath}/student/results/view?attemptId=<%= entry.attemptId() %>"
                                                           class="btn btn-outline-success btn-sm fw-semibold">View Result</a>
                                                    <% } else if (inProgress && entry.attemptId() != null) { %>
                                                        <a href="${pageContext.request.contextPath}/student/exam/take?attemptId=<%= entry.attemptId() %>&q=1"
                                                           class="btn btn-warning btn-sm fw-semibold">Resume</a>
                                                    <% } else if (upcoming) { %>
                                                        <span class="badge bg-info-subtle text-info-emphasis rounded-pill">Upcoming</span>
                                                        <a href="${pageContext.request.contextPath}/student/exams/instructions?examId=<%= ex.getId() %>"
                                                           class="btn btn-outline-primary btn-sm">Schedule</a>
                                                    <% } else { %>
                                                        <a href="${pageContext.request.contextPath}/student/exams/instructions?examId=<%= ex.getId() %>"
                                                           class="btn btn-primary btn-sm fw-semibold">Start Exam</a>
                                                    <% } %>
                                                </div>
                                            </div>
                                        <% } %>
                                    </div>
                                <% } %>
                            </div>
                        </div>
                    </div>
                </div>
            </main>
        </div>
    </div>

    <footer class="bg-white border-top py-3 mt-auto">
        <div class="container-fluid text-center text-muted small">
            &copy; 2026 OnlineExaminationSystem &mdash; Protected Student Workspace
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
