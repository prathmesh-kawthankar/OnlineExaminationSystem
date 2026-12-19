<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.model.ExamAttempt" %>
<%@ page import="com.exam.model.Student" %>
<%@ page import="com.exam.service.AdminAnalyticsService.StudentProfileData" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%@ page import="java.text.SimpleDateFormat" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="java.util.List" %>
<%
    String adminUsername = (String) request.getAttribute("adminUsername");
    String safeAdminUsername = HtmlEscapeUtil.escapeHtml(adminUsername);

    StudentProfileData profile = (StudentProfileData) request.getAttribute("studentProfile");
    Student student = profile.student();
    List<ExamAttempt> history = profile.examHistory();

    SimpleDateFormat tsFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
    DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= HtmlEscapeUtil.escapeHtml(student.getFullName()) %> &mdash; Student History</title>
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
                    <a class="nav-link active" href="${pageContext.request.contextPath}/admin/students">Students</a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/results">Results &amp; Analytics</a>
                </nav>
            </aside>

            <main class="col-12 col-md-9 col-lg-10 py-4 px-md-4">
                <div class="d-flex justify-content-between align-items-center mb-4">
                    <div>
                        <h1 class="h3 fw-bold mb-1"><%= HtmlEscapeUtil.escapeHtml(student.getFullName()) %></h1>
                        <p class="text-muted small mb-0">
                            @<%= HtmlEscapeUtil.escapeHtml(student.getUsername()) %>
                            &middot; <%= HtmlEscapeUtil.escapeHtml(student.getEmail()) %>
                            &middot; Registered: <%= student.getCreatedAt() != null ? tsFmt.format(student.getCreatedAt()) : "-" %>
                        </p>
                    </div>
                    <a href="${pageContext.request.contextPath}/admin/students" class="btn btn-outline-secondary btn-sm px-3">
                        Back to Students
                    </a>
                </div>

                <div class="card border-0 shadow-sm rounded-4 overflow-hidden">
                    <div class="card-header bg-white py-3">
                        <h2 class="h6 fw-bold mb-0">Examination History (<%= history.size() %>)</h2>
                    </div>
                    <% if (history.isEmpty()) { %>
                        <div class="card-body p-4 text-center text-muted small">
                            This student has not attempted any examinations yet.
                        </div>
                    <% } else { %>
                        <div class="table-responsive">
                            <table class="table table-hover align-middle mb-0">
                                <thead class="table-light">
                                    <tr>
                                        <th class="ps-4">Examination</th>
                                        <th>Started At</th>
                                        <th>Submitted At</th>
                                        <th>Score</th>
                                        <th>Percentage</th>
                                        <th>Status</th>
                                        <th class="text-end pe-4">Action</th>
                                    </tr>
                                </thead>
                                <tbody>
                                <% for (ExamAttempt a : history) { %>
                                    <tr>
                                        <td class="ps-4 fw-semibold"><%= HtmlEscapeUtil.escapeHtml(a.getExamTitle()) %></td>
                                        <td class="small"><%= a.getStartedAt() != null ? a.getStartedAt().format(dtFmt) : "-" %></td>
                                        <td class="small"><%= a.getSubmittedAt() != null ? a.getSubmittedAt().format(dtFmt) : "-" %></td>
                                        <td><%= a.getScore() %> / <%= a.getTotalPossibleMarks() %></td>
                                        <td><%= a.getPercentage() %>%</td>
                                        <td><span class="badge bg-light text-dark border"><%= HtmlEscapeUtil.escapeHtml(a.getStatus()) %></span></td>
                                        <td class="text-end pe-4">
                                            <% if (a.isFinalized()) { %>
                                                <a href="${pageContext.request.contextPath}/admin/results/view?attemptId=<%= a.getId() %>"
                                                   class="btn btn-sm btn-outline-primary">View Result</a>
                                            <% } %>
                                        </td>
                                    </tr>
                                <% } %>
                                </tbody>
                            </table>
                        </div>
                    <% } %>
                </div>
            </main>
        </div>
    </div>

    <footer class="bg-white border-top py-3 mt-auto">
        <div class="container-fluid text-center text-muted small">
            &copy; 2026 OnlineExaminationSystem &mdash; Admin Student History
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
