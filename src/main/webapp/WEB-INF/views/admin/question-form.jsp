<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.model.Question" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%
    String adminUsername = (String) request.getAttribute("adminUsername");
    String safeAdminUsername = HtmlEscapeUtil.escapeHtml(adminUsername);

    boolean editMode = Boolean.TRUE.equals(request.getAttribute("editMode"));
    boolean inUseWarning = Boolean.TRUE.equals(request.getAttribute("inUseWarning"));
    String errorMessage = (String) request.getAttribute("errorMessage");

    Question q = (Question) request.getAttribute("question");
    if (q == null) {
        q = new Question();
    }

    String actionUrl = editMode
            ? request.getContextPath() + "/admin/questions/edit"
            : request.getContextPath() + "/admin/questions/add";
    String pageHeading = editMode ? "Edit Question #" + q.getId() : "Add New Question";
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= pageHeading %> &mdash; Online Examination System</title>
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

            <!-- Form Workspace -->
            <main class="col-12 col-md-9 col-lg-10 py-4 px-md-4">
                <div class="d-flex justify-content-between align-items-center mb-4">
                    <div>
                        <h1 class="h3 fw-bold mb-1"><%= pageHeading %></h1>
                        <p class="text-muted small mb-0">
                            Enter question details, four MCQ options, and the correct answer.
                        </p>
                    </div>
                    <a href="${pageContext.request.contextPath}/admin/questions"
                       class="btn btn-outline-secondary">
                        Back to Question Bank
                    </a>
                </div>

                <% if (inUseWarning) { %>
                    <div class="alert alert-warning" role="alert">
                        <strong>Historical Integrity Notice:</strong> This question is already linked to an exam or historical attempt.
                        Saving changes will archive this original record and create a new updated question so past exam results remain unchanged.
                    </div>
                <% } %>

                <% if (errorMessage != null && !errorMessage.isBlank()) { %>
                    <div class="alert alert-danger" role="alert">
                        <%= HtmlEscapeUtil.escapeHtml(errorMessage) %>
                    </div>
                <% } %>

                <div class="card border-0 shadow-sm rounded-4">
                    <div class="card-body p-4">
                        <form method="post"
                              action="<%= actionUrl %>"
                              class="needs-validation"
                              data-prevent-resubmit="true"
                              novalidate>
                            <%= CsrfTokenUtil.hiddenInput(request) %>
                            <% if (editMode) { %>
                                <input type="hidden" name="id" value="<%= q.getId() %>">
                            <% } %>

                            <div class="mb-3">
                                <label for="questionText" class="form-label fw-semibold">Question Text</label>
                                <textarea class="form-control"
                                          id="questionText"
                                          name="questionText"
                                          rows="3"
                                          minlength="5"
                                          maxlength="2000"
                                          placeholder="Enter the multiple-choice question..."
                                          required><%= HtmlEscapeUtil.escapeHtml(q.getQuestionText()) %></textarea>
                                <div class="invalid-feedback">
                                    Question text must be between 5 and 2000 characters.
                                </div>
                            </div>

                            <div class="row g-3 mb-3">
                                <div class="col-12 col-md-5">
                                    <label for="category" class="form-label fw-semibold">Subject / Category</label>
                                    <input type="text"
                                           class="form-control"
                                           id="category"
                                           name="category"
                                           value="<%= HtmlEscapeUtil.escapeHtml(q.getCategory()) %>"
                                           minlength="2"
                                           maxlength="100"
                                           placeholder="e.g., Java, Databases, Networking"
                                           required>
                                    <div class="invalid-feedback">
                                        Please provide a subject/category (2&ndash;100 characters).
                                    </div>
                                </div>
                                <div class="col-12 col-sm-6 col-md-4">
                                    <label for="difficulty" class="form-label fw-semibold">Difficulty</label>
                                    <select class="form-select" id="difficulty" name="difficulty" required>
                                        <option value="EASY" <%= "EASY".equalsIgnoreCase(q.getDifficulty()) ? "selected" : "" %>>EASY</option>
                                        <option value="MEDIUM" <%= !"EASY".equalsIgnoreCase(q.getDifficulty()) && !"HARD".equalsIgnoreCase(q.getDifficulty()) ? "selected" : "" %>>MEDIUM</option>
                                        <option value="HARD" <%= "HARD".equalsIgnoreCase(q.getDifficulty()) ? "selected" : "" %>>HARD</option>
                                    </select>
                                </div>
                                <div class="col-12 col-sm-6 col-md-3">
                                    <label for="marks" class="form-label fw-semibold">Marks</label>
                                    <input type="number"
                                           class="form-control"
                                           id="marks"
                                           name="marks"
                                           min="1"
                                           max="100"
                                           value="<%= q.getMarks() > 0 ? q.getMarks() : 1 %>"
                                           required>
                                    <div class="invalid-feedback">
                                        Marks must be between 1 and 100.
                                    </div>
                                </div>
                            </div>

                            <div class="row g-3 mb-3">
                                <div class="col-12 col-md-6">
                                    <label for="optionA" class="form-label fw-semibold">Option A</label>
                                    <input type="text"
                                           class="form-control"
                                           id="optionA"
                                           name="optionA"
                                           value="<%= HtmlEscapeUtil.escapeHtml(q.getOptionA()) %>"
                                           maxlength="500"
                                           required>
                                    <div class="invalid-feedback">Option A is required.</div>
                                </div>
                                <div class="col-12 col-md-6">
                                    <label for="optionB" class="form-label fw-semibold">Option B</label>
                                    <input type="text"
                                           class="form-control"
                                           id="optionB"
                                           name="optionB"
                                           value="<%= HtmlEscapeUtil.escapeHtml(q.getOptionB()) %>"
                                           maxlength="500"
                                           required>
                                    <div class="invalid-feedback">Option B is required.</div>
                                </div>
                                <div class="col-12 col-md-6">
                                    <label for="optionC" class="form-label fw-semibold">Option C</label>
                                    <input type="text"
                                           class="form-control"
                                           id="optionC"
                                           name="optionC"
                                           value="<%= HtmlEscapeUtil.escapeHtml(q.getOptionC()) %>"
                                           maxlength="500"
                                           required>
                                    <div class="invalid-feedback">Option C is required.</div>
                                </div>
                                <div class="col-12 col-md-6">
                                    <label for="optionD" class="form-label fw-semibold">Option D</label>
                                    <input type="text"
                                           class="form-control"
                                           id="optionD"
                                           name="optionD"
                                           value="<%= HtmlEscapeUtil.escapeHtml(q.getOptionD()) %>"
                                           maxlength="500"
                                           required>
                                    <div class="invalid-feedback">Option D is required.</div>
                                </div>
                            </div>

                            <div class="mb-4 col-12 col-sm-6 col-md-4">
                                <label for="correctOption" class="form-label fw-semibold">Correct Answer</label>
                                <select class="form-select" id="correctOption" name="correctOption" required>
                                    <option value="">Select correct option...</option>
                                    <option value="A" <%= "A".equalsIgnoreCase(q.getCorrectOption()) ? "selected" : "" %>>Option A</option>
                                    <option value="B" <%= "B".equalsIgnoreCase(q.getCorrectOption()) ? "selected" : "" %>>Option B</option>
                                    <option value="C" <%= "C".equalsIgnoreCase(q.getCorrectOption()) ? "selected" : "" %>>Option C</option>
                                    <option value="D" <%= "D".equalsIgnoreCase(q.getCorrectOption()) ? "selected" : "" %>>Option D</option>
                                </select>
                                <div class="invalid-feedback">Please select the correct option (A, B, C, or D).</div>
                            </div>

                            <div class="d-flex flex-wrap gap-2">
                                <button type="submit"
                                        class="btn btn-primary px-4 fw-semibold"
                                        data-loading-text="Saving...">
                                    <%= editMode ? "Save Changes" : "Save Question" %>
                                </button>
                                <a href="${pageContext.request.contextPath}/admin/questions"
                                   class="btn btn-outline-secondary px-4">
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
            &copy; 2026 OnlineExaminationSystem &mdash; Admin Question Bank
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
