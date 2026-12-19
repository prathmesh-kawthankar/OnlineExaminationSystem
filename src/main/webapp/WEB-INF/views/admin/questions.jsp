<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.model.Question" %>
<%@ page import="com.exam.service.QuestionService.QuestionPage" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%@ page import="java.net.URLEncoder" %>
<%@ page import="java.nio.charset.StandardCharsets" %>
<%@ page import="java.text.SimpleDateFormat" %>
<%@ page import="java.util.List" %>
<%
    String adminUsername = (String) request.getAttribute("adminUsername");
    String safeAdminUsername = HtmlEscapeUtil.escapeHtml(adminUsername);

    String searchQuery = (String) request.getAttribute("searchQuery");
    String selectedCategory = (String) request.getAttribute("selectedCategory");
    String selectedDifficulty = (String) request.getAttribute("selectedDifficulty");
    Boolean includeArchivedObj = (Boolean) request.getAttribute("includeArchived");
    boolean includeArchived = Boolean.TRUE.equals(includeArchivedObj);

    String safeSearchQuery = HtmlEscapeUtil.escapeHtml(searchQuery);
    String safeSelectedCategory = HtmlEscapeUtil.escapeHtml(selectedCategory);
    String safeSelectedDifficulty = HtmlEscapeUtil.escapeHtml(selectedDifficulty);

    String successMessage = (String) request.getAttribute("successMessage");
    String warningMessage = (String) request.getAttribute("warningMessage");
    String errorMessage = (String) request.getAttribute("errorMessage");

    QuestionPage qPage = (QuestionPage) request.getAttribute("questionPage");
    List<Question> questions = qPage != null ? qPage.questions() : List.of();
    List<String> categories = qPage != null ? qPage.categories() : List.of();
    int totalFiltered = qPage != null ? qPage.totalFilteredCount() : 0;
    int totalBank = qPage != null ? qPage.totalBankCount() : 0;
    int currentPage = qPage != null ? qPage.currentPage() : 1;
    int totalPages = qPage != null ? qPage.totalPages() : 1;

    String filterQueryString =
            "q=" + URLEncoder.encode(searchQuery == null ? "" : searchQuery, StandardCharsets.UTF_8)
            + "&category=" + URLEncoder.encode(selectedCategory == null ? "" : selectedCategory, StandardCharsets.UTF_8)
            + "&difficulty=" + URLEncoder.encode(selectedDifficulty == null ? "" : selectedDifficulty, StandardCharsets.UTF_8)
            + "&archived=" + (includeArchived ? "1" : "0");

    SimpleDateFormat dateFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Question Bank &mdash; Online Examination System</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css"
          rel="stylesheet"
          integrity="sha384-QWTKZyjpPEjISv5WaRU9OFeRpok6YctnYmDr5pNlyT2bRjXh0JMhjY6hW+ALEwIH"
          crossorigin="anonymous">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body class="d-flex flex-column min-vh-100 bg-light" data-protected-page="true">

    <!-- Top Admin Navbar -->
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
                            <button type="submit" class="btn btn-outline-light btn-sm px-3">
                                Logout
                            </button>
                        </form>
                    </li>
                </ul>
            </div>
        </div>
    </nav>

    <div class="container-fluid flex-grow-1">
        <div class="row h-100">
            <!-- Sidebar -->
            <aside class="col-12 col-md-3 col-lg-2 bg-white border-end py-4 px-3 admin-sidebar">
                <div class="small text-uppercase text-muted fw-semibold mb-3 px-2">Navigation</div>
                <nav class="nav nav-pills flex-column gap-1" aria-label="Admin navigation">
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/dashboard">
                        Dashboard Overview
                    </a>
                    <a class="nav-link active" href="${pageContext.request.contextPath}/admin/questions">
                        Question Bank
                    </a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/exams">
                        Exams
                    </a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/students">Students</a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/results">Results &amp; Analytics</a>
                </nav>
            </aside>

            <!-- Main Workspace -->
            <main class="col-12 col-md-9 col-lg-10 py-4 px-md-4">
                <div class="d-flex flex-column flex-sm-row justify-content-between align-items-sm-center gap-3 mb-4">
                    <div>
                        <h1 class="h3 fw-bold mb-1">Question Bank Management</h1>
                        <p class="text-muted small mb-0">
                            Create, search, filter, edit, archive, and safely manage MCQ questions.
                        </p>
                    </div>
                    <a href="${pageContext.request.contextPath}/admin/questions/add"
                       class="btn btn-primary fw-semibold px-4">
                        + Add Question
                    </a>
                </div>

                <% if (successMessage != null) { %>
                    <div class="alert alert-success alert-dismissible fade show" role="alert">
                        <%= HtmlEscapeUtil.escapeHtml(successMessage) %>
                        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
                    </div>
                <% } %>
                <% if (warningMessage != null) { %>
                    <div class="alert alert-warning alert-dismissible fade show" role="alert">
                        <%= HtmlEscapeUtil.escapeHtml(warningMessage) %>
                        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
                    </div>
                <% } %>
                <% if (errorMessage != null) { %>
                    <div class="alert alert-danger alert-dismissible fade show" role="alert">
                        <%= HtmlEscapeUtil.escapeHtml(errorMessage) %>
                        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
                    </div>
                <% } %>

                <!-- Search & Filter Bar -->
                <div class="card border-0 shadow-sm rounded-4 mb-4">
                    <div class="card-body p-3 p-md-4">
                        <form method="get" action="${pageContext.request.contextPath}/admin/questions" class="row g-3 align-items-end">
                            <div class="col-12 col-md-4">
                                <label for="searchQuery" class="form-label small fw-semibold mb-1">Search</label>
                                <input type="text"
                                       class="form-control"
                                       id="searchQuery"
                                       name="q"
                                       value="<%= safeSearchQuery %>"
                                       placeholder="Search question text or subject...">
                            </div>
                            <div class="col-12 col-sm-6 col-md-3">
                                <label for="categoryFilter" class="form-label small fw-semibold mb-1">Subject / Category</label>
                                <select class="form-select" id="categoryFilter" name="category">
                                    <option value="">All Categories</option>
                                    <% for (String cat : categories) {
                                        String safeCat = HtmlEscapeUtil.escapeHtml(cat);
                                        boolean isSelected = cat.equals(selectedCategory);
                                    %>
                                        <option value="<%= safeCat %>" <%= isSelected ? "selected" : "" %>>
                                            <%= safeCat %>
                                        </option>
                                    <% } %>
                                </select>
                            </div>
                            <div class="col-12 col-sm-6 col-md-2">
                                <label for="difficultyFilter" class="form-label small fw-semibold mb-1">Difficulty</label>
                                <select class="form-select" id="difficultyFilter" name="difficulty">
                                    <option value="">All Levels</option>
                                    <option value="EASY" <%= "EASY".equalsIgnoreCase(selectedDifficulty) ? "selected" : "" %>>EASY</option>
                                    <option value="MEDIUM" <%= "MEDIUM".equalsIgnoreCase(selectedDifficulty) ? "selected" : "" %>>MEDIUM</option>
                                    <option value="HARD" <%= "HARD".equalsIgnoreCase(selectedDifficulty) ? "selected" : "" %>>HARD</option>
                                </select>
                            </div>
                            <div class="col-12 col-md-3 d-flex flex-column gap-2">
                                <div class="form-check">
                                    <input class="form-check-input" type="checkbox" id="includeArchived" name="archived" value="1"
                                           <%= includeArchived ? "checked" : "" %>>
                                    <label class="form-check-label small" for="includeArchived">
                                        Include archived questions
                                    </label>
                                </div>
                                <div class="d-flex gap-2">
                                    <button type="submit" class="btn btn-primary btn-sm px-3 flex-grow-1">Apply</button>
                                    <a href="${pageContext.request.contextPath}/admin/questions"
                                       class="btn btn-outline-secondary btn-sm px-3">Reset</a>
                                </div>
                            </div>
                        </form>
                    </div>
                </div>

                <!-- Results Summary -->
                <div class="d-flex justify-content-between align-items-center mb-3">
                    <span class="text-muted small">
                        Showing <strong><%= questions.size() %></strong> of <strong><%= totalFiltered %></strong> matching question(s)
                        (Page <strong><%= currentPage %></strong> of <strong><%= totalPages %></strong>)
                    </span>
                </div>

                <% if (totalBank == 0) { %>
                    <div class="card border-0 shadow-sm rounded-4">
                        <div class="card-body p-5 text-center">
                            <h2 class="h5 fw-bold mb-2">Your Question Bank is Empty</h2>
                            <p class="text-muted mb-4">
                                Start building your assessment bank by adding your first multiple-choice question.
                            </p>
                            <a href="${pageContext.request.contextPath}/admin/questions/add" class="btn btn-primary px-4">
                                + Add First Question
                            </a>
                        </div>
                    </div>
                <% } else if (questions.isEmpty()) { %>
                    <div class="card border-0 shadow-sm rounded-4">
                        <div class="card-body p-5 text-center">
                            <h2 class="h5 fw-bold mb-2">No Matching Questions Found</h2>
                            <p class="text-muted mb-4">
                                Try adjusting your search query, category filter, difficulty level, or archived filter.
                            </p>
                            <a href="${pageContext.request.contextPath}/admin/questions" class="btn btn-outline-secondary px-4">
                                Clear Filters
                            </a>
                        </div>
                    </div>
                <% } else { %>
                    <div class="card border-0 shadow-sm rounded-4 overflow-hidden">
                        <div class="table-responsive">
                            <table class="table table-hover align-middle mb-0">
                                <thead class="table-light">
                                    <tr>
                                        <th scope="col" class="ps-4">ID</th>
                                        <th scope="col">Question</th>
                                        <th scope="col">Category</th>
                                        <th scope="col">Difficulty</th>
                                        <th scope="col">Answer</th>
                                        <th scope="col">Marks</th>
                                        <th scope="col">Created</th>
                                        <th scope="col">Status</th>
                                        <th scope="col" class="text-end pe-4">Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                <% for (Question q : questions) {
                                    String diffBadgeClass = "bg-warning-subtle text-warning-emphasis";
                                    if ("EASY".equals(q.getDifficulty())) {
                                        diffBadgeClass = "bg-success-subtle text-success";
                                    } else if ("HARD".equals(q.getDifficulty())) {
                                        diffBadgeClass = "bg-danger-subtle text-danger";
                                    }
                                    String createdStr = q.getCreatedAt() != null ? dateFmt.format(q.getCreatedAt()) : "-";
                                %>
                                    <tr class="<%= q.isActive() ? "" : "table-secondary" %>">
                                        <td class="ps-4 fw-semibold text-muted">#<%= q.getId() %></td>
                                        <td style="max-width: 360px;">
                                            <div class="fw-semibold text-truncate" title="<%= HtmlEscapeUtil.escapeHtml(q.getQuestionText()) %>">
                                                <%= HtmlEscapeUtil.escapeHtml(q.getQuestionText()) %>
                                            </div>
                                        </td>
                                        <td>
                                            <span class="badge bg-light text-dark border">
                                                <%= HtmlEscapeUtil.escapeHtml(q.getCategory()) %>
                                            </span>
                                        </td>
                                        <td>
                                            <span class="badge <%= diffBadgeClass %> rounded-pill">
                                                <%= HtmlEscapeUtil.escapeHtml(q.getDifficulty()) %>
                                            </span>
                                        </td>
                                        <td>
                                            <span class="badge bg-primary-subtle text-primary fw-bold">
                                                <%= HtmlEscapeUtil.escapeHtml(q.getCorrectOption()) %>
                                            </span>
                                        </td>
                                        <td><%= q.getMarks() %></td>
                                        <td class="small text-muted text-nowrap"><%= createdStr %></td>
                                        <td>
                                            <% if (q.isActive()) { %>
                                                <span class="badge bg-success-subtle text-success">Active</span>
                                            <% } else { %>
                                                <span class="badge bg-secondary-subtle text-secondary">Archived</span>
                                            <% } %>
                                            <% if (q.isReferencedInExamOrAttempt()) { %>
                                                <span class="badge bg-info-subtle text-info-emphasis ms-1"
                                                      title="Linked to an exam or historical student answers">
                                                    In Use
                                                </span>
                                            <% } %>
                                        </td>
                                        <td class="text-end pe-4 text-nowrap">
                                            <a href="${pageContext.request.contextPath}/admin/questions/edit?id=<%= q.getId() %>"
                                               class="btn btn-sm btn-outline-primary me-1">
                                                Edit
                                            </a>
                                            <% if (q.isActive()) { %>
                                                <form method="post"
                                                      action="${pageContext.request.contextPath}/admin/questions/archive"
                                                      class="d-inline"
                                                      onsubmit="return confirm('Archive question #<%= q.getId() %>? Archived questions are hidden from new exams while preserving history.');">
                                                    <%= CsrfTokenUtil.hiddenInput(request) %>
                                                    <input type="hidden" name="id" value="<%= q.getId() %>">
                                                    <button type="submit" class="btn btn-sm btn-outline-secondary me-1">
                                                        Archive
                                                    </button>
                                                </form>
                                            <% } else { %>
                                                <form method="post"
                                                      action="${pageContext.request.contextPath}/admin/questions/restore"
                                                      class="d-inline">
<%= CsrfTokenUtil.hiddenInput(request) %>
                                                    <input type="hidden" name="id" value="<%= q.getId() %>">
                                                    <button type="submit" class="btn btn-sm btn-outline-success me-1">
                                                        Restore
                                                    </button>
                                                </form>
                                            <% } %>

                                            <% if (!q.isReferencedInExamOrAttempt()) { %>
                                                <form method="post"
                                                      action="${pageContext.request.contextPath}/admin/questions/delete"
                                                      class="d-inline"
                                                      onsubmit="return confirm('Permanently delete question #<%= q.getId() %>? This cannot be undone.');">
                                                    <%= CsrfTokenUtil.hiddenInput(request) %>
                                                    <input type="hidden" name="id" value="<%= q.getId() %>">
                                                    <button type="submit" class="btn btn-sm btn-outline-danger">
                                                        Delete
                                                    </button>
                                                </form>
                                            <% } else { %>
                                                <button type="button"
                                                        class="btn btn-sm btn-outline-danger"
                                                        disabled
                                                        title="Cannot delete a question linked to exams or student answers; archive it instead.">
                                                    Delete
                                                </button>
                                            <% } %>
                                        </td>
                                    </tr>
                                <% } %>
                                </tbody>
                            </table>
                        </div>
                    </div>

                    <% if (totalPages > 1) { %>
                        <nav aria-label="Question bank pagination" class="mt-4">
                            <ul class="pagination justify-content-center">
                                <li class="page-item <%= currentPage <= 1 ? "disabled" : "" %>">
                                    <a class="page-link"
                                       href="${pageContext.request.contextPath}/admin/questions?<%= filterQueryString %>&page=<%= Math.max(1, currentPage - 1) %>">
                                        Previous
                                    </a>
                                </li>
                                <% for (int p = 1; p <= totalPages; p++) { %>
                                    <li class="page-item <%= p == currentPage ? "active" : "" %>">
                                        <a class="page-link"
                                           href="${pageContext.request.contextPath}/admin/questions?<%= filterQueryString %>&page=<%= p %>">
                                            <%= p %>
                                        </a>
                                    </li>
                                <% } %>
                                <li class="page-item <%= currentPage >= totalPages ? "disabled" : "" %>">
                                    <a class="page-link"
                                       href="${pageContext.request.contextPath}/admin/questions?<%= filterQueryString %>&page=<%= Math.min(totalPages, currentPage + 1) %>">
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
            &copy; 2026 OnlineExaminationSystem &mdash; Admin Question Bank
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
