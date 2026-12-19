<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.dao.AdminAnalyticsDAO.ExamAnalytics" %>
<%@ page import="com.exam.dao.AdminAnalyticsDAO.QuestionPerformance" %>
<%@ page import="com.exam.model.Exam" %>
<%@ page import="com.exam.model.ExamAttempt" %>
<%@ page import="com.exam.service.AdminAnalyticsService.ResultsPage" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%@ page import="java.net.URLEncoder" %>
<%@ page import="java.nio.charset.StandardCharsets" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="java.util.List" %>
<%
    String adminUsername = (String) request.getAttribute("adminUsername");
    String safeAdminUsername = HtmlEscapeUtil.escapeHtml(adminUsername);

    Integer selectedExamId = (Integer) request.getAttribute("selectedExamId");
    String searchQuery = (String) request.getAttribute("searchQuery");
    String selectedStatus = (String) request.getAttribute("selectedStatus");
    String selectedSort = (String) request.getAttribute("selectedSort");
    String errorMessage = (String) request.getAttribute("errorMessage");

    @SuppressWarnings("unchecked")
    List<Exam> allExams = (List<Exam>) request.getAttribute("allExams");
    if (allExams == null) allExams = List.of();

    ResultsPage resultsPage = (ResultsPage) request.getAttribute("resultsPage");
    List<ExamAttempt> results = resultsPage != null ? resultsPage.results() : List.of();
    ExamAnalytics analytics = resultsPage != null ? resultsPage.examAnalytics() : null;
    int currentPage = resultsPage != null ? resultsPage.currentPage() : 1;
    int totalPages = resultsPage != null ? resultsPage.totalPages() : 1;
    int totalCount = resultsPage != null ? resultsPage.totalCount() : 0;

    String filterQueryString =
            "examId=" + (selectedExamId != null ? selectedExamId : "")
            + "&q=" + URLEncoder.encode(searchQuery == null ? "" : searchQuery, StandardCharsets.UTF_8)
            + "&status=" + URLEncoder.encode(selectedStatus == null ? "" : selectedStatus, StandardCharsets.UTF_8)
            + "&sort=" + URLEncoder.encode(selectedSort == null ? "submitted_desc" : selectedSort, StandardCharsets.UTF_8);

    DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Results &amp; Analytics &mdash; Online Examination System</title>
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
                <div class="d-flex flex-column flex-sm-row justify-content-between align-items-sm-center gap-3 mb-4">
                    <div>
                        <h1 class="h3 fw-bold mb-1">Results &amp; Exam Analytics</h1>
                        <p class="text-muted small mb-0">
                            Inspect student scores, question-level accuracy, and export results securely as CSV.
                        </p>
                    </div>
                    <% if (selectedExamId != null && selectedExamId > 0) { %>
                        <a href="${pageContext.request.contextPath}/admin/results/export?examId=<%= selectedExamId %>"
                           class="btn btn-success fw-semibold px-4">
                            Export Exam CSV
                        </a>
                    <% } %>
                </div>

                <% if (errorMessage != null && !errorMessage.isBlank()) { %>
                    <div class="alert alert-danger alert-dismissible fade show" role="alert">
                        <%= HtmlEscapeUtil.escapeHtml(errorMessage) %>
                        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
                    </div>
                <% } %>

                <!-- Filter & Search Bar -->
                <div class="card border-0 shadow-sm rounded-4 mb-4">
                    <div class="card-body p-3 p-md-4">
                        <form method="get" action="${pageContext.request.contextPath}/admin/results" class="row g-3 align-items-end">
                            <div class="col-12 col-md-3">
                                <label for="examFilter" class="form-label small fw-semibold mb-1">Examination</label>
                                <select class="form-select" id="examFilter" name="examId">
                                    <option value="">All Examinations</option>
                                    <% for (Exam ex : allExams) {
                                        boolean isSel = selectedExamId != null && selectedExamId == ex.getId();
                                    %>
                                        <option value="<%= ex.getId() %>" <%= isSel ? "selected" : "" %>>
                                            <%= HtmlEscapeUtil.escapeHtml(ex.getTitle()) %> (<%= HtmlEscapeUtil.escapeHtml(ex.getStatus()) %>)
                                        </option>
                                    <% } %>
                                </select>
                            </div>
                            <div class="col-12 col-md-3">
                                <label for="studentSearch" class="form-label small fw-semibold mb-1">Student</label>
                                <input type="text" class="form-control" id="studentSearch" name="q"
                                       value="<%= HtmlEscapeUtil.escapeHtml(searchQuery) %>"
                                       placeholder="Name, username, or email...">
                            </div>
                            <div class="col-6 col-md-2">
                                <label for="statusFilter" class="form-label small fw-semibold mb-1">Result / Status</label>
                                <select class="form-select" id="statusFilter" name="status">
                                    <option value="">All</option>
                                    <option value="PASS" <%= "PASS".equalsIgnoreCase(selectedStatus) ? "selected" : "" %>>PASS</option>
                                    <option value="FAIL" <%= "FAIL".equalsIgnoreCase(selectedStatus) ? "selected" : "" %>>FAIL</option>
                                    <option value="SUBMITTED" <%= "SUBMITTED".equalsIgnoreCase(selectedStatus) ? "selected" : "" %>>SUBMITTED</option>
                                    <option value="AUTO_SUBMITTED" <%= "AUTO_SUBMITTED".equalsIgnoreCase(selectedStatus) ? "selected" : "" %>>AUTO_SUBMITTED</option>
                                </select>
                            </div>
                            <div class="col-6 col-md-2">
                                <label for="sortFilter" class="form-label small fw-semibold mb-1">Sort By</label>
                                <select class="form-select" id="sortFilter" name="sort">
                                    <option value="submitted_desc" <%= "submitted_desc".equals(selectedSort) ? "selected" : "" %>>Newest</option>
                                    <option value="score_desc" <%= "score_desc".equals(selectedSort) ? "selected" : "" %>>Highest Score</option>
                                    <option value="score_asc" <%= "score_asc".equals(selectedSort) ? "selected" : "" %>>Lowest Score</option>
                                    <option value="name_asc" <%= "name_asc".equals(selectedSort) ? "selected" : "" %>>Student Name</option>
                                </select>
                            </div>
                            <div class="col-12 col-md-2 d-flex gap-2">
                                <button type="submit" class="btn btn-primary btn-sm flex-grow-1">Apply</button>
                                <a href="${pageContext.request.contextPath}/admin/results"
                                   class="btn btn-outline-secondary btn-sm">Reset</a>
                            </div>
                        </form>
                    </div>
                </div>

                <% if (analytics != null) { %>
                    <!-- Exam Analytics Summary -->
                    <div class="row g-3 mb-4">
                        <div class="col-6 col-md-4 col-xl-2">
                            <div class="card border-0 shadow-sm rounded-4 h-100">
                                <div class="card-body p-3">
                                    <div class="text-muted small">Participants</div>
                                    <div class="fs-4 fw-bold"><%= analytics.participants() %></div>
                                </div>
                            </div>
                        </div>
                        <div class="col-6 col-md-4 col-xl-2">
                            <div class="card border-0 shadow-sm rounded-4 h-100">
                                <div class="card-body p-3">
                                    <div class="text-muted small">Completion Rate</div>
                                    <div class="fs-4 fw-bold"><%= analytics.completionRate() %>%</div>
                                </div>
                            </div>
                        </div>
                        <div class="col-6 col-md-4 col-xl-2">
                            <div class="card border-0 shadow-sm rounded-4 h-100">
                                <div class="card-body p-3">
                                    <div class="text-muted small">Average Score</div>
                                    <div class="fs-4 fw-bold text-primary"><%= analytics.averageScore() %></div>
                                </div>
                            </div>
                        </div>
                        <div class="col-6 col-md-4 col-xl-2">
                            <div class="card border-0 shadow-sm rounded-4 h-100">
                                <div class="card-body p-3">
                                    <div class="text-muted small">Highest Score</div>
                                    <div class="fs-4 fw-bold text-success"><%= analytics.highestScore() %></div>
                                </div>
                            </div>
                        </div>
                        <div class="col-6 col-md-4 col-xl-2">
                            <div class="card border-0 shadow-sm rounded-4 h-100">
                                <div class="card-body p-3">
                                    <div class="text-muted small">Lowest Score</div>
                                    <div class="fs-4 fw-bold text-danger"><%= analytics.lowestScore() %></div>
                                </div>
                            </div>
                        </div>
                        <div class="col-6 col-md-4 col-xl-2">
                            <div class="card border-0 shadow-sm rounded-4 h-100">
                                <div class="card-body p-3">
                                    <div class="text-muted small">Pass Rate (&ge;40%)</div>
                                    <div class="fs-4 fw-bold"><%= analytics.passPercentage() %>%</div>
                                </div>
                            </div>
                        </div>
                    </div>

                    <% if (!analytics.questionPerformances().isEmpty()) { %>
                        <div class="card border-0 shadow-sm rounded-4 mb-4">
                            <div class="card-header bg-white py-3">
                                <h2 class="h6 fw-bold mb-0">Question-Level Performance</h2>
                            </div>
                            <div class="table-responsive">
                                <table class="table table-sm align-middle mb-0">
                                    <thead class="table-light">
                                        <tr>
                                            <th class="ps-4">Question ID</th>
                                            <th>Question</th>
                                            <th>Responses</th>
                                            <th>Correct</th>
                                            <th class="pe-4">Correct %</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                    <% for (QuestionPerformance qp : analytics.questionPerformances()) { %>
                                        <tr>
                                            <td class="ps-4">#<%= qp.questionId() %></td>
                                            <td class="text-truncate" style="max-width: 420px;">
                                                <%= HtmlEscapeUtil.escapeHtml(qp.questionText()) %>
                                            </td>
                                            <td><%= qp.totalResponses() %></td>
                                            <td><%= qp.correctResponses() %></td>
                                            <td class="pe-4 fw-semibold"><%= qp.correctPercentage() %>%</td>
                                        </tr>
                                    <% } %>
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    <% } %>
                <% } %>

                <div class="mb-2 small text-muted">
                    Showing <strong><%= results.size() %></strong> of <strong><%= totalCount %></strong> submitted attempt(s)
                    (Page <strong><%= currentPage %></strong> of <strong><%= totalPages %></strong>)
                </div>

                <% if (results.isEmpty()) { %>
                    <div class="card border-0 shadow-sm rounded-4">
                        <div class="card-body p-5 text-center text-muted">
                            No completed examination results match your filters.
                        </div>
                    </div>
                <% } else { %>
                    <div class="card border-0 shadow-sm rounded-4 overflow-hidden">
                        <div class="table-responsive">
                            <table class="table table-hover align-middle mb-0">
                                <thead class="table-light">
                                    <tr>
                                        <th class="ps-4">Student</th>
                                        <th>Exam</th>
                                        <th>Score</th>
                                        <th>Percentage</th>
                                        <th>Result</th>
                                        <th>Submission</th>
                                        <th>Submitted At</th>
                                        <th class="text-end pe-4">Action</th>
                                    </tr>
                                </thead>
                                <tbody>
                                <% for (ExamAttempt a : results) { %>
                                    <tr>
                                        <td class="ps-4">
                                            <div class="fw-bold"><%= HtmlEscapeUtil.escapeHtml(a.getStudentFullName()) %></div>
                                            <small class="text-muted">@<%= HtmlEscapeUtil.escapeHtml(a.getStudentUsername()) %></small>
                                        </td>
                                        <td><%= HtmlEscapeUtil.escapeHtml(a.getExamTitle()) %></td>
                                        <td class="fw-semibold"><%= a.getScore() %> / <%= a.getTotalPossibleMarks() %></td>
                                        <td><%= a.getPercentage() %>%</td>
                                        <td>
                                            <% if (!a.isEvaluated()) { %>
                                                <span class="badge bg-warning-subtle text-warning-emphasis rounded-pill">Pending</span>
                                            <% } else if (a.isPassed()) { %>
                                                <span class="badge bg-success-subtle text-success rounded-pill">PASS</span>
                                            <% } else { %>
                                                <span class="badge bg-danger-subtle text-danger rounded-pill">FAIL</span>
                                            <% } %>
                                        </td>
                                        <td><span class="badge bg-light text-dark border"><%= HtmlEscapeUtil.escapeHtml(a.getStatus()) %></span></td>
                                        <td class="small text-nowrap">
                                            <%= a.getSubmittedAt() != null ? a.getSubmittedAt().format(dtFmt) : "-" %>
                                        </td>
                                        <td class="text-end pe-4">
                                            <a href="${pageContext.request.contextPath}/admin/results/view?attemptId=<%= a.getId() %>"
                                               class="btn btn-sm btn-outline-primary">
                                                View Details
                                            </a>
                                        </td>
                                    </tr>
                                <% } %>
                                </tbody>
                            </table>
                        </div>
                    </div>

                    <% if (totalPages > 1) { %>
                        <nav aria-label="Results pagination" class="mt-4">
                            <ul class="pagination justify-content-center">
                                <li class="page-item <%= currentPage <= 1 ? "disabled" : "" %>">
                                    <a class="page-link"
                                       href="${pageContext.request.contextPath}/admin/results?<%= filterQueryString %>&page=<%= Math.max(1, currentPage - 1) %>">
                                        Previous
                                    </a>
                                </li>
                                <% for (int p = 1; p <= totalPages; p++) { %>
                                    <li class="page-item <%= p == currentPage ? "active" : "" %>">
                                        <a class="page-link"
                                           href="${pageContext.request.contextPath}/admin/results?<%= filterQueryString %>&page=<%= p %>">
                                            <%= p %>
                                        </a>
                                    </li>
                                <% } %>
                                <li class="page-item <%= currentPage >= totalPages ? "disabled" : "" %>">
                                    <a class="page-link"
                                       href="${pageContext.request.contextPath}/admin/results?<%= filterQueryString %>&page=<%= Math.min(totalPages, currentPage + 1) %>">
                                        Next
                                    </a>
                                </li>
                            </ul>
                        </nav>
                    <% } %>
                <% } %>
            </main>
        </div>
    </div>

    <footer class="bg-white border-top py-3 mt-auto">
        <div class="container-fluid text-center text-muted small">
            &copy; 2026 OnlineExaminationSystem &mdash; Admin Results &amp; Analytics
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
