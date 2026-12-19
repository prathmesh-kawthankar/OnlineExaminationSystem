<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.model.ExamAttempt" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="java.util.List" %>
<%
    String studentFullName = (String) request.getAttribute("studentFullName");
    String studentUsername = (String) request.getAttribute("studentUsername");
    String safeFullName = HtmlEscapeUtil.escapeHtml(studentFullName);
    String safeUsername = HtmlEscapeUtil.escapeHtml(studentUsername);
    String errorMessage = (String) request.getAttribute("errorMessage");

    @SuppressWarnings("unchecked")
    List<ExamAttempt> history = (List<ExamAttempt>) request.getAttribute("resultHistory");
    if (history == null) {
        history = List.of();
    }

    DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>My Results &mdash; Online Examination System</title>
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
                <div class="mb-4">
                    <h1 class="h3 fw-bold mb-1">My Examination Results</h1>
                    <p class="text-muted small mb-0">
                        View your completed attempts, scores, percentages, and detailed answer reviews.
                    </p>
                </div>

                <% if (errorMessage != null && !errorMessage.isBlank()) { %>
                    <div class="alert alert-danger alert-dismissible fade show" role="alert">
                        <%= HtmlEscapeUtil.escapeHtml(errorMessage) %>
                        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
                    </div>
                <% } %>

                <% if (history.isEmpty()) { %>
                    <div class="card border-0 shadow-sm rounded-4">
                        <div class="card-body p-5 text-center">
                            <h2 class="h5 fw-bold mb-2">No Submitted Examinations Yet</h2>
                            <p class="text-muted mb-4">
                                Complete an available examination to view your evaluated score and answer breakdown here.
                            </p>
                            <a href="${pageContext.request.contextPath}/student/exams" class="btn btn-primary px-4">
                                Browse Available Exams
                            </a>
                        </div>
                    </div>
                <% } else { %>
                    <div class="card border-0 shadow-sm rounded-4 overflow-hidden">
                        <div class="table-responsive">
                            <table class="table table-hover align-middle mb-0">
                                <thead class="table-light">
                                    <tr>
                                        <th class="ps-4">Examination</th>
                                        <th>Attempt Date</th>
                                        <th>Score</th>
                                        <th>Percentage</th>
                                        <th>Result</th>
                                        <th>Submission</th>
                                        <th class="text-end pe-4">Action</th>
                                    </tr>
                                </thead>
                                <tbody>
                                <% for (ExamAttempt attempt : history) { %>
                                    <tr>
                                        <td class="ps-4">
                                            <div class="fw-bold"><%= HtmlEscapeUtil.escapeHtml(attempt.getExamTitle()) %></div>
                                            <small class="text-muted"><%= HtmlEscapeUtil.escapeHtml(attempt.getExamCategory()) %></small>
                                        </td>
                                        <td class="small text-nowrap">
                                            <%= attempt.getSubmittedAt() != null ? attempt.getSubmittedAt().format(dtFmt) : "-" %>
                                        </td>
                                        <td class="fw-semibold">
                                            <%= attempt.getScore() %> / <%= attempt.getTotalPossibleMarks() %>
                                        </td>
                                        <td><%= attempt.getPercentage() %>%</td>
                                        <td>
                                            <% if (!attempt.isEvaluated()) { %>
                                                <span class="badge bg-warning-subtle text-warning-emphasis rounded-pill">Pending</span>
                                            <% } else if (attempt.isPassed()) { %>
                                                <span class="badge bg-success-subtle text-success rounded-pill">PASS</span>
                                            <% } else { %>
                                                <span class="badge bg-danger-subtle text-danger rounded-pill">FAIL</span>
                                            <% } %>
                                        </td>
                                        <td>
                                            <span class="badge bg-light text-dark border">
                                                <%= HtmlEscapeUtil.escapeHtml(attempt.getStatus()) %>
                                            </span>
                                        </td>
                                        <td class="text-end pe-4">
                                            <a href="${pageContext.request.contextPath}/student/results/view?attemptId=<%= attempt.getId() %>"
                                               class="btn btn-sm btn-outline-primary fw-semibold">
                                                View Result
                                            </a>
                                        </td>
                                    </tr>
                                <% } %>
                                </tbody>
                            </table>
                        </div>
                    </div>
                <% } %>
            </main>
        </div>
    </div>

    <footer class="bg-white border-top py-3 mt-auto">
        <div class="container-fluid text-center text-muted small">
            &copy; 2026 OnlineExaminationSystem &mdash; Student Results
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
