<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.model.Exam" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%@ page import="java.text.SimpleDateFormat" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="java.util.List" %>
<%
    String adminUsername = (String) request.getAttribute("adminUsername");
    String safeAdminUsername = HtmlEscapeUtil.escapeHtml(adminUsername);

    String searchQuery = (String) request.getAttribute("searchQuery");
    String selectedStatus = (String) request.getAttribute("selectedStatus");
    String safeSearch = HtmlEscapeUtil.escapeHtml(searchQuery);

    String successMessage = (String) request.getAttribute("successMessage");
    String errorMessage = (String) request.getAttribute("errorMessage");

    @SuppressWarnings("unchecked")
    List<Exam> exams = (List<Exam>) request.getAttribute("exams");
    if (exams == null) {
        exams = List.of();
    }

    DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    SimpleDateFormat tsFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Exam Management &mdash; Online Examination System</title>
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
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/dashboard">Dashboard Overview</a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/questions">Question Bank</a>
                    <a class="nav-link active" href="${pageContext.request.contextPath}/admin/exams">Exams</a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/students">Students</a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/results">Results &amp; Analytics</a>
                </nav>
            </aside>

            <main class="col-12 col-md-9 col-lg-10 py-4 px-md-4">
                <div class="d-flex flex-column flex-sm-row justify-content-between align-items-sm-center gap-3 mb-4">
                    <div>
                        <h1 class="h3 fw-bold mb-1">Exam Management</h1>
                        <p class="text-muted small mb-0">
                            Create, configure, assign questions, publish, and close examinations.
                        </p>
                    </div>
                    <a href="${pageContext.request.contextPath}/admin/exams/create"
                       class="btn btn-primary fw-semibold px-4">
                        + Create Exam
                    </a>
                </div>

                <% if (successMessage != null) { %>
                    <div class="alert alert-success alert-dismissible fade show" role="alert">
                        <%= HtmlEscapeUtil.escapeHtml(successMessage) %>
                        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
                    </div>
                <% } %>
                <% if (errorMessage != null) { %>
                    <div class="alert alert-danger alert-dismissible fade show" role="alert">
                        <%= HtmlEscapeUtil.escapeHtml(errorMessage) %>
                        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
                    </div>
                <% } %>

                <!-- Search & Status Filter -->
                <div class="card border-0 shadow-sm rounded-4 mb-4">
                    <div class="card-body p-3 p-md-4">
                        <form method="get" action="${pageContext.request.contextPath}/admin/exams" class="row g-3 align-items-end">
                            <div class="col-12 col-md-5">
                                <label for="examSearch" class="form-label small fw-semibold mb-1">Search Exams</label>
                                <input type="text" class="form-control" id="examSearch" name="q"
                                       value="<%= safeSearch %>" placeholder="Search by exam title or category...">
                            </div>
                            <div class="col-12 col-sm-6 col-md-4">
                                <label for="examStatus" class="form-label small fw-semibold mb-1">Status</label>
                                <select class="form-select" id="examStatus" name="status">
                                    <option value="">All Statuses</option>
                                    <option value="DRAFT" <%= "DRAFT".equalsIgnoreCase(selectedStatus) ? "selected" : "" %>>DRAFT</option>
                                    <option value="PUBLISHED" <%= "PUBLISHED".equalsIgnoreCase(selectedStatus) ? "selected" : "" %>>PUBLISHED</option>
                                    <option value="CLOSED" <%= "CLOSED".equalsIgnoreCase(selectedStatus) ? "selected" : "" %>>CLOSED</option>
                                </select>
                            </div>
                            <div class="col-12 col-sm-6 col-md-3 d-flex gap-2">
                                <button type="submit" class="btn btn-primary btn-sm px-3 flex-grow-1">Apply</button>
                                <a href="${pageContext.request.contextPath}/admin/exams"
                                   class="btn btn-outline-secondary btn-sm px-3">Reset</a>
                            </div>
                        </form>
                    </div>
                </div>

                <% if (exams.isEmpty()) { %>
                    <div class="card border-0 shadow-sm rounded-4">
                        <div class="card-body p-5 text-center">
                            <h2 class="h5 fw-bold mb-2">No Examinations Found</h2>
                            <p class="text-muted mb-4">
                                Create your first examination to assign questions and publish it for students.
                            </p>
                            <a href="${pageContext.request.contextPath}/admin/exams/create" class="btn btn-primary px-4">
                                + Create Exam
                            </a>
                        </div>
                    </div>
                <% } else { %>
                    <div class="card border-0 shadow-sm rounded-4 overflow-hidden">
                        <div class="table-responsive">
                            <table class="table table-hover align-middle mb-0">
                                <thead class="table-light">
                                    <tr>
                                        <th scope="col" class="ps-4">Exam</th>
                                        <th scope="col">Category</th>
                                        <th scope="col">Questions</th>
                                        <th scope="col">Total Marks</th>
                                        <th scope="col">Duration</th>
                                        <th scope="col">Schedule</th>
                                        <th scope="col">Status</th>
                                        <th scope="col" class="text-end pe-4">Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                <% for (Exam ex : exams) {
                                    String badgeClass = "bg-warning-subtle text-warning-emphasis";
                                    if (Exam.STATUS_PUBLISHED.equals(ex.getStatus())) {
                                        badgeClass = "bg-success-subtle text-success";
                                    } else if (Exam.STATUS_CLOSED.equals(ex.getStatus())) {
                                        badgeClass = "bg-secondary-subtle text-secondary";
                                    }
                                    String startStr = ex.getStartTime() != null ? ex.getStartTime().format(dtFmt) : "-";
                                    String endStr = ex.getEndTime() != null ? ex.getEndTime().format(dtFmt) : "-";
                                    String createdStr = ex.getCreatedAt() != null ? tsFmt.format(ex.getCreatedAt()) : "-";
                                %>
                                    <tr>
                                        <td class="ps-4" style="max-width: 280px;">
                                            <div class="fw-bold"><%= HtmlEscapeUtil.escapeHtml(ex.getTitle()) %></div>
                                            <% if (ex.getDescription() != null && !ex.getDescription().isBlank()) { %>
                                                <div class="small text-muted text-truncate"
                                                     title="<%= HtmlEscapeUtil.escapeHtml(ex.getDescription()) %>">
                                                    <%= HtmlEscapeUtil.escapeHtml(ex.getDescription()) %>
                                                </div>
                                            <% } %>
                                            <div class="small text-muted">Created: <%= createdStr %></div>
                                        </td>
                                        <td>
                                            <span class="badge bg-light text-dark border">
                                                <%= HtmlEscapeUtil.escapeHtml(ex.getCategory()) %>
                                            </span>
                                        </td>
                                        <td><%= ex.getQuestionCount() %></td>
                                        <td class="fw-semibold"><%= ex.getTotalMarks() %></td>
                                        <td><%= ex.getDurationMinutes() %> min</td>
                                        <td class="small text-nowrap">
                                            <div>From: <%= startStr %></div>
                                            <div>To: <%= endStr %></div>
                                        </td>
                                        <td>
                                            <span class="badge <%= badgeClass %> rounded-pill">
                                                <%= HtmlEscapeUtil.escapeHtml(ex.getStatus()) %>
                                            </span>
                                        </td>
                                        <td class="text-end pe-4 text-nowrap">
                                            <a href="${pageContext.request.contextPath}/admin/exams/view?id=<%= ex.getId() %>"
                                               class="btn btn-sm btn-outline-primary me-1">View</a>

                                            <% if (ex.isDraft() && ex.getAttemptCount() == 0) { %>
                                                <a href="${pageContext.request.contextPath}/admin/exams/edit?id=<%= ex.getId() %>"
                                                   class="btn btn-sm btn-outline-secondary me-1">Edit</a>
                                                <form method="post" action="${pageContext.request.contextPath}/admin/exams/publish"
                                                      class="d-inline">
<%= CsrfTokenUtil.hiddenInput(request) %>
                                                    <input type="hidden" name="id" value="<%= ex.getId() %>">
                                                    <button type="submit" class="btn btn-sm btn-outline-success me-1">Publish</button>
                                                </form>
                                                <form method="post" action="${pageContext.request.contextPath}/admin/exams/delete"
                                                      class="d-inline"
                                                      onsubmit="return confirm('Delete draft exam \'<%= HtmlEscapeUtil.escapeHtml(ex.getTitle()) %>\'?');">
                                                    <%= CsrfTokenUtil.hiddenInput(request) %>
                                                    <input type="hidden" name="id" value="<%= ex.getId() %>">
                                                    <button type="submit" class="btn btn-sm btn-outline-danger">Delete</button>
                                                </form>
                                            <% } else if (ex.isPublished()) { %>
                                                <% if (ex.getAttemptCount() == 0) { %>
                                                    <form method="post" action="${pageContext.request.contextPath}/admin/exams/unpublish"
                                                          class="d-inline">
<%= CsrfTokenUtil.hiddenInput(request) %>
                                                        <input type="hidden" name="id" value="<%= ex.getId() %>">
                                                        <button type="submit" class="btn btn-sm btn-outline-warning me-1">Unpublish</button>
                                                    </form>
                                                <% } %>
                                                <form method="post" action="${pageContext.request.contextPath}/admin/exams/close"
                                                      class="d-inline"
                                                      onsubmit="return confirm('Close this exam? Students will no longer be able to start it.');">
<%= CsrfTokenUtil.hiddenInput(request) %>
                                                    <input type="hidden" name="id" value="<%= ex.getId() %>">
                                                    <button type="submit" class="btn btn-sm btn-outline-secondary">Close</button>
                                                </form>
                                            <% } %>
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
            &copy; 2026 OnlineExaminationSystem &mdash; Admin Exam Management
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
