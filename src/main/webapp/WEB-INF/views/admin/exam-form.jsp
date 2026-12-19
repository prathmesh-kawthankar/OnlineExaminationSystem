<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.model.Exam" %>
<%@ page import="com.exam.model.Question" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="java.util.HashSet" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Set" %>
<%
    String adminUsername = (String) request.getAttribute("adminUsername");
    String safeAdminUsername = HtmlEscapeUtil.escapeHtml(adminUsername);

    boolean editMode = Boolean.TRUE.equals(request.getAttribute("editMode"));
    String errorMessage = (String) request.getAttribute("errorMessage");

    Exam exam = (Exam) request.getAttribute("exam");
    if (exam == null) {
        exam = new Exam();
    }

    @SuppressWarnings("unchecked")
    List<Question> availableQuestions = (List<Question>) request.getAttribute("availableQuestions");
    if (availableQuestions == null) {
        availableQuestions = List.of();
    }
    @SuppressWarnings("unchecked")
    List<Integer> selectedIdsList = (List<Integer>) request.getAttribute("selectedQuestionIds");
    Set<Integer> selectedIds = selectedIdsList != null ? new HashSet<>(selectedIdsList) : Set.of();

    DateTimeFormatter dtLocalFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    String startVal = exam.getStartTime() != null ? exam.getStartTime().format(dtLocalFmt) : "";
    String endVal = exam.getEndTime() != null ? exam.getEndTime().format(dtLocalFmt) : "";
    String mpqVal = exam.getMarksPerQuestion() != null ? exam.getMarksPerQuestion().toPlainString() : "";
    String negVal = exam.getNegativeMarks() != null ? exam.getNegativeMarks().toPlainString() : "0";

    String actionUrl = editMode
            ? request.getContextPath() + "/admin/exams/edit"
            : request.getContextPath() + "/admin/exams/create";
    String heading = editMode ? "Edit Draft Exam #" + exam.getId() : "Create New Exam";
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= heading %> &mdash; Online Examination System</title>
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
                <div class="d-flex justify-content-between align-items-center mb-4">
                    <div>
                        <h1 class="h3 fw-bold mb-1"><%= heading %></h1>
                        <p class="text-muted small mb-0">
                            Configure schedule, duration, marking rules, and instructions.
                        </p>
                    </div>
                    <a href="${pageContext.request.contextPath}/admin/exams" class="btn btn-outline-secondary">
                        Back to Exams
                    </a>
                </div>

                <% if (errorMessage != null && !errorMessage.isBlank()) { %>
                    <div class="alert alert-danger" role="alert">
                        <%= HtmlEscapeUtil.escapeHtml(errorMessage) %>
                    </div>
                <% } %>

                <div class="card border-0 shadow-sm rounded-4">
                    <div class="card-body p-4">
                        <form method="post" action="<%= actionUrl %>" class="needs-validation" data-prevent-resubmit="true" novalidate>
                            <%= CsrfTokenUtil.hiddenInput(request) %>
                            <% if (editMode) { %>
                                <input type="hidden" name="id" value="<%= exam.getId() %>">
                            <% } %>

                            <div class="row g-3 mb-3">
                                <div class="col-12 col-md-7">
                                    <label for="title" class="form-label fw-semibold">Exam Title</label>
                                    <input type="text" class="form-control" id="title" name="title"
                                           value="<%= HtmlEscapeUtil.escapeHtml(exam.getTitle()) %>"
                                           minlength="3" maxlength="150"
                                           placeholder="e.g., Core Java Mid-Term Assessment" required>
                                    <div class="invalid-feedback">Title must be between 3 and 150 characters.</div>
                                </div>
                                <div class="col-12 col-md-5">
                                    <label for="category" class="form-label fw-semibold">Subject / Category</label>
                                    <input type="text" class="form-control" id="category" name="category"
                                           value="<%= HtmlEscapeUtil.escapeHtml(exam.getCategory()) %>"
                                           minlength="2" maxlength="100" required>
                                    <div class="invalid-feedback">Please enter a subject/category.</div>
                                </div>
                            </div>

                            <div class="mb-3">
                                <label for="description" class="form-label fw-semibold">Description</label>
                                <textarea class="form-control" id="description" name="description" rows="2" maxlength="2000"
                                          placeholder="Brief overview of topics covered..."><%= HtmlEscapeUtil.escapeHtml(exam.getDescription()) %></textarea>
                            </div>

                            <div class="row g-3 mb-3">
                                <div class="col-12 col-md-4">
                                    <label for="durationMinutes" class="form-label fw-semibold">Duration (minutes)</label>
                                    <input type="number" class="form-control" id="durationMinutes" name="durationMinutes"
                                           min="1" max="600" value="<%= exam.getDurationMinutes() %>" required>
                                    <div class="invalid-feedback">Enter a positive duration (1&ndash;600 minutes).</div>
                                </div>
                                <div class="col-12 col-md-4">
                                    <label for="startTime" class="form-label fw-semibold">Start Date &amp; Time</label>
                                    <input type="datetime-local" class="form-control" id="startTime" name="startTime"
                                           value="<%= startVal %>" required>
                                    <div class="invalid-feedback">Start date and time are required.</div>
                                </div>
                                <div class="col-12 col-md-4">
                                    <label for="endTime" class="form-label fw-semibold">End Date &amp; Time</label>
                                    <input type="datetime-local" class="form-control" id="endTime" name="endTime"
                                           value="<%= endVal %>" required>
                                    <div class="invalid-feedback">End date and time must be after start time.</div>
                                </div>
                            </div>

                            <div class="row g-3 mb-3">
                                <div class="col-12 col-md-6">
                                    <label for="marksPerQuestion" class="form-label fw-semibold">
                                        Fixed Marks Per Question <span class="text-muted fw-normal">(optional)</span>
                                    </label>
                                    <input type="number" step="0.25" min="0.25" max="100"
                                           class="form-control" id="marksPerQuestion" name="marksPerQuestion"
                                           value="<%= mpqVal %>"
                                           placeholder="Leave blank to sum each question's own marks">
                                    <div class="form-text">
                                        Leave empty to calculate total marks from individual question marks.
                                    </div>
                                </div>
                                <div class="col-12 col-md-6">
                                    <label for="negativeMarks" class="form-label fw-semibold">
                                        Negative Marks Per Wrong Answer
                                    </label>
                                    <input type="number" step="0.25" min="0" max="50"
                                           class="form-control" id="negativeMarks" name="negativeMarks"
                                           value="<%= negVal %>" required>
                                    <div class="form-text">Set to 0 to disable negative marking.</div>
                                </div>
                            </div>

                            <div class="mb-4">
                                <label for="instructions" class="form-label fw-semibold">
                                    Exam Instructions <span class="text-muted fw-normal">(optional)</span>
                                </label>
                                <textarea class="form-control" id="instructions" name="instructions" rows="3" maxlength="4000"
                                          placeholder="Rules shown to students before starting the exam..."><%= HtmlEscapeUtil.escapeHtml(exam.getInstructions()) %></textarea>
                            </div>

                            <% if (!editMode) { %>
                                <div class="mb-4">
                                    <label class="form-label fw-semibold">
                                        Initial Questions <span class="text-muted fw-normal">(optional &mdash; you can also assign questions on the next screen)</span>
                                    </label>
                                    <% if (availableQuestions.isEmpty()) { %>
                                        <div class="alert alert-light border small mb-0">
                                            No active questions found in the Question Bank yet. You can create the exam as a DRAFT and add questions later.
                                        </div>
                                    <% } else { %>
                                        <div class="border rounded-3 p-3 bg-light" style="max-height: 260px; overflow-y: auto;">
                                            <% for (Question q : availableQuestions) {
                                                boolean checked = selectedIds.contains(q.getId());
                                            %>
                                                <div class="form-check py-1 border-bottom">
                                                    <input class="form-check-input" type="checkbox"
                                                           name="questionIds" value="<%= q.getId() %>"
                                                           id="initQ_<%= q.getId() %>" <%= checked ? "checked" : "" %>>
                                                    <label class="form-check-label small" for="initQ_<%= q.getId() %>">
                                                        <strong>#<%= q.getId() %></strong>
                                                        [<%= HtmlEscapeUtil.escapeHtml(q.getCategory()) %> / <%= HtmlEscapeUtil.escapeHtml(q.getDifficulty()) %> / <%= q.getMarks() %>m]
                                                        &mdash; <%= HtmlEscapeUtil.escapeHtml(q.getQuestionText()) %>
                                                    </label>
                                                </div>
                                            <% } %>
                                        </div>
                                    <% } %>
                                </div>
                            <% } %>

                            <div class="d-flex flex-wrap gap-2">
                                <button type="submit" class="btn btn-primary px-4 fw-semibold" data-loading-text="Saving...">
                                    <%= editMode ? "Save Exam Changes" : "Create Draft Exam" %>
                                </button>
                                <a href="${pageContext.request.contextPath}/admin/exams" class="btn btn-outline-secondary px-4">
                                    Cancel
                                </a>
                            </div>
                        </form>
                    </div>
                </div>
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
