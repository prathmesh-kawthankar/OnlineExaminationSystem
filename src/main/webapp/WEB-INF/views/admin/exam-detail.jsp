<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.model.Exam" %>
<%@ page import="com.exam.model.Question" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="java.util.List" %>
<%
    String adminUsername = (String) request.getAttribute("adminUsername");
    String safeAdminUsername = HtmlEscapeUtil.escapeHtml(adminUsername);

    Exam exam = (Exam) request.getAttribute("exam");
    @SuppressWarnings("unchecked")
    List<Question> assignedQuestions = (List<Question>) request.getAttribute("assignedQuestions");
    @SuppressWarnings("unchecked")
    List<Question> availableQuestions = (List<Question>) request.getAttribute("availableQuestions");
    @SuppressWarnings("unchecked")
    List<String> categories = (List<String>) request.getAttribute("categories");
    if (assignedQuestions == null) assignedQuestions = List.of();
    if (availableQuestions == null) availableQuestions = List.of();
    if (categories == null) categories = List.of();

    String questionSearch = (String) request.getAttribute("questionSearch");
    String selectedCategory = (String) request.getAttribute("selectedCategory");
    String successMessage = (String) request.getAttribute("successMessage");
    String errorMessage = (String) request.getAttribute("errorMessage");

    DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    boolean canModifyDraft = exam.isDraft() && exam.getAttemptCount() == 0;
    String statusBadge = "bg-warning-subtle text-warning-emphasis";
    if (Exam.STATUS_PUBLISHED.equals(exam.getStatus())) {
        statusBadge = "bg-success-subtle text-success";
    } else if (Exam.STATUS_CLOSED.equals(exam.getStatus())) {
        statusBadge = "bg-secondary-subtle text-secondary";
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= HtmlEscapeUtil.escapeHtml(exam.getTitle()) %> &mdash; Exam Details</title>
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
                    <a class="nav-link active" href="${pageContext.request.contextPath}/admin/exams">Exams</a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/students">Students</a>
                    <a class="nav-link" href="${pageContext.request.contextPath}/admin/results">Results &amp; Analytics</a>
                </nav>
            </aside>

            <main class="col-12 col-md-9 col-lg-10 py-4 px-md-4">
                <div class="d-flex flex-column flex-md-row justify-content-between align-items-md-center gap-3 mb-4">
                    <div>
                        <div class="d-flex align-items-center gap-2 mb-1">
                            <h1 class="h3 fw-bold mb-0"><%= HtmlEscapeUtil.escapeHtml(exam.getTitle()) %></h1>
                            <span class="badge <%= statusBadge %> rounded-pill"><%= HtmlEscapeUtil.escapeHtml(exam.getStatus()) %></span>
                        </div>
                        <p class="text-muted small mb-0">
                            Category: <strong><%= HtmlEscapeUtil.escapeHtml(exam.getCategory()) %></strong>
                            &middot; Questions: <strong><%= exam.getQuestionCount() %></strong>
                            &middot; Total Marks: <strong><%= exam.getTotalMarks() %></strong>
                            &middot; Attempts: <strong><%= exam.getAttemptCount() %></strong>
                        </p>
                    </div>
                    <div class="d-flex flex-wrap gap-2">
                        <a href="${pageContext.request.contextPath}/admin/exams" class="btn btn-outline-secondary btn-sm">
                            Back to Exams
                        </a>
                        <% if (canModifyDraft) { %>
                            <a href="${pageContext.request.contextPath}/admin/exams/edit?id=<%= exam.getId() %>"
                               class="btn btn-outline-primary btn-sm">Edit Details</a>
                            <form method="post" action="${pageContext.request.contextPath}/admin/exams/publish" class="d-inline">
<%= CsrfTokenUtil.hiddenInput(request) %>
                                <input type="hidden" name="id" value="<%= exam.getId() %>">
                                <input type="hidden" name="from" value="detail">
                                <button type="submit" class="btn btn-success btn-sm fw-semibold">Publish Exam</button>
                            </form>
                        <% } else if (exam.isPublished()) { %>
                            <% if (exam.getAttemptCount() == 0) { %>
                                <form method="post" action="${pageContext.request.contextPath}/admin/exams/unpublish" class="d-inline">
<%= CsrfTokenUtil.hiddenInput(request) %>
                                    <input type="hidden" name="id" value="<%= exam.getId() %>">
                                    <input type="hidden" name="from" value="detail">
                                    <button type="submit" class="btn btn-warning btn-sm fw-semibold">Revert to Draft</button>
                                </form>
                            <% } %>
                            <form method="post" action="${pageContext.request.contextPath}/admin/exams/close" class="d-inline"
                                  onsubmit="return confirm('Close this exam? Students will no longer be able to start it.');">
<%= CsrfTokenUtil.hiddenInput(request) %>
                                <input type="hidden" name="id" value="<%= exam.getId() %>">
                                <input type="hidden" name="from" value="detail">
                                <button type="submit" class="btn btn-secondary btn-sm fw-semibold">Close Exam</button>
                            </form>
                        <% } %>
                    </div>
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

                <!-- Exam Overview Card -->
                <div class="card border-0 shadow-sm rounded-4 mb-4">
                    <div class="card-body p-4">
                        <div class="row g-3 small">
                            <div class="col-12 col-md-4">
                                <div class="text-muted">Duration</div>
                                <div class="fw-semibold fs-6"><%= exam.getDurationMinutes() %> minutes</div>
                            </div>
                            <div class="col-12 col-md-4">
                                <div class="text-muted">Schedule Window</div>
                                <div class="fw-semibold">
                                    <%= exam.getStartTime() != null ? exam.getStartTime().format(dtFmt) : "-" %>
                                    &rarr;
                                    <%= exam.getEndTime() != null ? exam.getEndTime().format(dtFmt) : "-" %>
                                </div>
                            </div>
                            <div class="col-12 col-md-4">
                                <div class="text-muted">Marking Rules</div>
                                <div class="fw-semibold">
                                    <%= exam.getMarksPerQuestion() != null
                                            ? exam.getMarksPerQuestion() + " marks / question"
                                            : "Per-question marks sum" %>
                                    &middot; Negative: <%= exam.getNegativeMarks() %>
                                </div>
                            </div>
                            <% if (exam.getDescription() != null && !exam.getDescription().isBlank()) { %>
                                <div class="col-12">
                                    <div class="text-muted">Description</div>
                                    <div><%= HtmlEscapeUtil.escapeHtml(exam.getDescription()) %></div>
                                </div>
                            <% } %>
                            <% if (exam.getInstructions() != null && !exam.getInstructions().isBlank()) { %>
                                <div class="col-12">
                                    <div class="text-muted">Instructions</div>
                                    <div><%= HtmlEscapeUtil.escapeHtml(exam.getInstructions()) %></div>
                                </div>
                            <% } %>
                        </div>
                    </div>
                </div>

                <!-- Assigned Questions -->
                <div class="card border-0 shadow-sm rounded-4 mb-4">
                    <div class="card-header bg-white py-3 d-flex justify-content-between align-items-center">
                        <h2 class="h5 fw-bold mb-0">
                            Assigned Questions (<%= assignedQuestions.size() %>) &mdash; Total Marks: <%= exam.getTotalMarks() %>
                        </h2>
                    </div>
                    <div class="card-body p-0">
                        <% if (assignedQuestions.isEmpty()) { %>
                            <div class="p-4 text-center text-muted small">
                                No questions assigned yet. Select questions below to add them to this exam.
                            </div>
                        <% } else { %>
                            <div class="table-responsive">
                                <table class="table table-hover align-middle mb-0">
                                    <thead class="table-light">
                                        <tr>
                                            <th class="ps-4">#</th>
                                            <th>Question</th>
                                            <th>Category</th>
                                            <th>Difficulty</th>
                                            <th>Marks</th>
                                            <% if (canModifyDraft) { %>
                                                <th class="text-end pe-4">Action</th>
                                            <% } %>
                                        </tr>
                                    </thead>
                                    <tbody>
                                    <% int seq = 1;
                                       for (Question q : assignedQuestions) { %>
                                        <tr>
                                            <td class="ps-4 text-muted fw-semibold"><%= seq++ %></td>
                                            <td>
                                                <span class="badge bg-light text-dark border me-1">#<%= q.getId() %></span>
                                                <%= HtmlEscapeUtil.escapeHtml(q.getQuestionText()) %>
                                            </td>
                                            <td><%= HtmlEscapeUtil.escapeHtml(q.getCategory()) %></td>
                                            <td><%= HtmlEscapeUtil.escapeHtml(q.getDifficulty()) %></td>
                                            <td>
                                                <%= exam.getMarksPerQuestion() != null
                                                        ? exam.getMarksPerQuestion()
                                                        : q.getMarks() %>
                                            </td>
                                            <% if (canModifyDraft) { %>
                                                <td class="text-end pe-4">
                                                    <form method="post"
                                                          action="${pageContext.request.contextPath}/admin/exams/questions/remove"
                                                          class="d-inline">
<%= CsrfTokenUtil.hiddenInput(request) %>
                                                        <input type="hidden" name="examId" value="<%= exam.getId() %>">
                                                        <input type="hidden" name="questionId" value="<%= q.getId() %>">
                                                        <button type="submit" class="btn btn-sm btn-outline-danger">Remove</button>
                                                    </form>
                                                </td>
                                            <% } %>
                                        </tr>
                                    <% } %>
                                    </tbody>
                                </table>
                            </div>
                        <% } %>
                    </div>
                </div>

                <!-- Assign Questions (Available only for DRAFT with 0 attempts) -->
                <% if (canModifyDraft) { %>
                    <div class="card border-0 shadow-sm rounded-4">
                        <div class="card-header bg-white py-3">
                            <h2 class="h5 fw-bold mb-0">Assign Questions from Question Bank</h2>
                        </div>
                        <div class="card-body p-4">
                            <form method="get" action="${pageContext.request.contextPath}/admin/exams/view" class="row g-2 mb-3">
                                <input type="hidden" name="id" value="<%= exam.getId() %>">
                                <div class="col-12 col-md-5">
                                    <input type="text" class="form-control form-control-sm" name="q"
                                           value="<%= HtmlEscapeUtil.escapeHtml(questionSearch) %>"
                                           placeholder="Search available questions...">
                                </div>
                                <div class="col-12 col-md-4">
                                    <select class="form-select form-select-sm" name="category">
                                        <option value="">All Categories</option>
                                        <% for (String cat : categories) { %>
                                            <option value="<%= HtmlEscapeUtil.escapeHtml(cat) %>"
                                                    <%= cat.equals(selectedCategory) ? "selected" : "" %>>
                                                <%= HtmlEscapeUtil.escapeHtml(cat) %>
                                            </option>
                                        <% } %>
                                    </select>
                                </div>
                                <div class="col-12 col-md-3 d-flex gap-2">
                                    <button type="submit" class="btn btn-outline-primary btn-sm flex-grow-1">Search</button>
                                    <a href="${pageContext.request.contextPath}/admin/exams/view?id=<%= exam.getId() %>"
                                       class="btn btn-outline-secondary btn-sm">Reset</a>
                                </div>
                            </form>

                            <% if (availableQuestions.isEmpty()) { %>
                                <div class="alert alert-light border small mb-0">
                                    No additional active questions available to assign (all matching active questions are already assigned or the Question Bank is empty).
                                </div>
                            <% } else { %>
                                <form method="post" action="${pageContext.request.contextPath}/admin/exams/questions/add">
<%= CsrfTokenUtil.hiddenInput(request) %>
                                    <input type="hidden" name="examId" value="<%= exam.getId() %>">
                                    <div class="table-responsive border rounded-3 mb-3" style="max-height: 320px; overflow-y: auto;">
                                        <table class="table table-sm table-hover align-middle mb-0">
                                            <thead class="table-light sticky-top">
                                                <tr>
                                                    <th class="ps-3">Select</th>
                                                    <th>ID</th>
                                                    <th>Question</th>
                                                    <th>Category</th>
                                                    <th>Difficulty</th>
                                                    <th>Marks</th>
                                                </tr>
                                            </thead>
                                            <tbody>
                                            <% for (Question aq : availableQuestions) { %>
                                                <tr>
                                                    <td class="ps-3">
                                                        <input class="form-check-input" type="checkbox"
                                                               name="questionIds" value="<%= aq.getId() %>"
                                                               id="availQ_<%= aq.getId() %>">
                                                    </td>
                                                    <td>#<%= aq.getId() %></td>
                                                    <td>
                                                        <label class="form-check-label" for="availQ_<%= aq.getId() %>">
                                                            <%= HtmlEscapeUtil.escapeHtml(aq.getQuestionText()) %>
                                                        </label>
                                                    </td>
                                                    <td><%= HtmlEscapeUtil.escapeHtml(aq.getCategory()) %></td>
                                                    <td><%= HtmlEscapeUtil.escapeHtml(aq.getDifficulty()) %></td>
                                                    <td><%= aq.getMarks() %></td>
                                                </tr>
                                            <% } %>
                                            </tbody>
                                        </table>
                                    </div>
                                    <button type="submit" class="btn btn-primary fw-semibold px-4">
                                        Add Selected Questions
                                    </button>
                                </form>
                            <% } %>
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
