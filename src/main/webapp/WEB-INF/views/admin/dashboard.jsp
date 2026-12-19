<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.dao.AdminAnalyticsDAO.DashboardStats" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%
    String adminUsername = (String) request.getAttribute("adminUsername");
    String safeAdminUsername = HtmlEscapeUtil.escapeHtml(adminUsername);

    DashboardStats stats = (DashboardStats) request.getAttribute("dashboardStats");
    if (stats == null) {
        stats = new DashboardStats(0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }
    boolean statsUnavailable = Boolean.TRUE.equals(request.getAttribute("statsUnavailable"));
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Admin Dashboard &mdash; Online Examination System</title>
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
            <button class="navbar-toggler" type="button" data-bs-toggle="collapse"
                    data-bs-target="#adminTopNav" aria-controls="adminTopNav"
                    aria-expanded="false" aria-label="Toggle navigation">
                <span class="navbar-toggler-icon"></span>
            </button>
            <div class="collapse navbar-collapse" id="adminTopNav">
                <ul class="navbar-nav ms-auto align-items-lg-center gap-2 mt-2 mt-lg-0">
                    <li class="nav-item">
                        <span class="navbar-text text-white-50 small me-lg-2">
                            Signed in as <strong class="text-white"><%= safeAdminUsername %></strong>
                        </span>
                    </li>
                    <li class="nav-item">
                        <form method="post" action="${pageContext.request.contextPath}/admin/logout" class="d-inline">
<%= CsrfTokenUtil.hiddenInput(request) %>
                            <button type="submit" class="btn btn-outline-light btn-sm px-3">Logout</button>
                        </form>
                    </li>
                </ul>
            </div>
        </div>
    </nav>

    <div class="container-fluid flex-grow-1">
        <div class="row h-100">
            <aside class="col-12 col-md-3 col-lg-2 bg-white border-end py-4 px-3 admin-sidebar">
                <div class="small text-uppercase text-muted fw-semibold mb-3 px-2">Navigation</div>
                <nav class="nav nav-pills flex-column gap-1" aria-label="Admin navigation">
                    <a class="nav-link active" href="${pageContext.request.contextPath}/admin/dashboard">Dashboard Overview</a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/questions">Question Bank</a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/exams">Exams</a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/students">Students</a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/results">Results &amp; Analytics</a>
                </nav>
            </aside>

            <main class="col-12 col-md-9 col-lg-10 py-4 px-md-4">
                <div class="card border-0 shadow-sm rounded-4 mb-4">
                    <div class="card-body p-4 d-flex flex-column flex-md-row justify-content-between align-items-md-center gap-3">
                        <div>
                            <span class="badge bg-success-subtle text-success rounded-pill px-3 py-1 mb-2">
                                Authenticated Session Active
                            </span>
                            <h1 class="h3 fw-bold mb-1">Welcome, <%= safeAdminUsername %></h1>
                            <p class="text-muted mb-0">
                                Live overview of registered students, question bank items, examinations, and evaluation results.
                            </p>
                        </div>
                        <div class="d-flex flex-wrap gap-2">
                            <a href="${pageContext.request.contextPath}/admin/questions/add" class="btn btn-outline-primary btn-sm px-3">
                                + Add Question
                            </a>
                            <a href="${pageContext.request.contextPath}/admin/exams/create" class="btn btn-primary btn-sm px-3">
                                + Create Exam
                            </a>
                        </div>
                    </div>
                </div>

                <% if (statsUnavailable) { %>
                    <div class="alert alert-warning mb-4" role="alert">
                        Live database statistics could not be loaded at this moment.
                    </div>
                <% } %>

                <!-- Primary Real Database Statistics -->
                <div class="row g-4 mb-4">
                    <div class="col-12 col-sm-6 col-xl-3">
                        <div class="card border-0 shadow-sm rounded-4 h-100 stat-card">
                            <div class="card-body p-4">
                                <div class="text-muted small fw-semibold text-uppercase mb-2">Registered Students</div>
                                <div class="display-6 fw-bold text-primary mb-1"><%= stats.totalStudents() %></div>
                                <a href="${pageContext.request.contextPath}/admin/students" class="small text-decoration-none">
                                    View students &rarr;
                                </a>
                            </div>
                        </div>
                    </div>
                    <div class="col-12 col-sm-6 col-xl-3">
                        <div class="card border-0 shadow-sm rounded-4 h-100 stat-card">
                            <div class="card-body p-4">
                                <div class="text-muted small fw-semibold text-uppercase mb-2">Questions</div>
                                <div class="display-6 fw-bold text-success mb-1"><%= stats.activeQuestions() %></div>
                                <small class="text-muted">Active (Total: <%= stats.totalQuestions() %>)</small>
                            </div>
                        </div>
                    </div>
                    <div class="col-12 col-sm-6 col-xl-3">
                        <div class="card border-0 shadow-sm rounded-4 h-100 stat-card">
                            <div class="card-body p-4">
                                <div class="text-muted small fw-semibold text-uppercase mb-2">Examinations</div>
                                <div class="display-6 fw-bold text-warning mb-1"><%= stats.totalExams() %></div>
                                <small class="text-muted">
                                    Published: <strong><%= stats.publishedExams() %></strong>
                                    &middot; Draft: <strong><%= stats.draftExams() %></strong>
                                    &middot; Closed: <strong><%= stats.closedExams() %></strong>
                                </small>
                            </div>
                        </div>
                    </div>
                    <div class="col-12 col-sm-6 col-xl-3">
                        <div class="card border-0 shadow-sm rounded-4 h-100 stat-card">
                            <div class="card-body p-4">
                                <div class="text-muted small fw-semibold text-uppercase mb-2">Exam Attempts</div>
                                <div class="display-6 fw-bold text-info mb-1"><%= stats.totalAttempts() %></div>
                                <small class="text-muted">
                                    Completed: <strong><%= stats.completedAttempts() %></strong>
                                    &middot; Pending Eval: <strong><%= stats.pendingEvaluations() %></strong>
                                </small>
                            </div>
                        </div>
                    </div>
                </div>

                <!-- Exam Status & Quick Access -->
                <div class="row g-4">
                    <div class="col-12 col-lg-6">
                        <div class="card border-0 shadow-sm rounded-4 h-100">
                            <div class="card-body p-4">
                                <h2 class="h5 fw-bold mb-3">Examination Status Breakdown</h2>
                                <ul class="list-group list-group-flush small">
                                    <li class="list-group-item d-flex justify-content-between align-items-center px-0">
                                        <span>Published Examinations</span>
                                        <span class="badge bg-success rounded-pill"><%= stats.publishedExams() %></span>
                                    </li>
                                    <li class="list-group-item d-flex justify-content-between align-items-center px-0">
                                        <span>Draft Examinations</span>
                                        <span class="badge bg-warning text-dark rounded-pill"><%= stats.draftExams() %></span>
                                    </li>
                                    <li class="list-group-item d-flex justify-content-between align-items-center px-0">
                                        <span>Closed Examinations</span>
                                        <span class="badge bg-secondary rounded-pill"><%= stats.closedExams() %></span>
                                    </li>
                                </ul>
                            </div>
                        </div>
                    </div>
                    <div class="col-12 col-lg-6">
                        <div class="card border-0 shadow-sm rounded-4 h-100">
                            <div class="card-body p-4">
                                <h2 class="h5 fw-bold mb-3">Quick Administration</h2>
                                <div class="d-grid gap-2">
                                    <a href="${pageContext.request.contextPath}/admin/results"
                                       class="btn btn-outline-primary text-start">
                                        Inspect Results, Analytics &amp; CSV Export &rarr;
                                    </a>
                                    <a href="${pageContext.request.contextPath}/admin/students"
                                       class="btn btn-outline-secondary text-start">
                                        Browse Registered Students &amp; Exam History &rarr;
                                    </a>
                                    <a href="${pageContext.request.contextPath}/admin/exams"
                                       class="btn btn-outline-secondary text-start">
                                        Manage Examinations &amp; Schedules &rarr;
                                    </a>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </main>
        </div>
    </div>

    <footer class="bg-white border-top py-3 mt-auto">
        <div class="container-fluid text-center text-muted small">
            &copy; 2026 OnlineExaminationSystem &mdash; Protected Admin Workspace
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
