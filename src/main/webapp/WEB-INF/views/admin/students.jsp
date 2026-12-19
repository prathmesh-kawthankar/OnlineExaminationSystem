<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.dao.AdminAnalyticsDAO.StudentSummary" %>
<%@ page import="com.exam.model.Student" %>
<%@ page import="com.exam.service.AdminAnalyticsService.StudentsPage" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%@ page import="java.net.URLEncoder" %>
<%@ page import="java.nio.charset.StandardCharsets" %>
<%@ page import="java.text.SimpleDateFormat" %>
<%@ page import="java.util.List" %>
<%
    String adminUsername = (String) request.getAttribute("adminUsername");
    String safeAdminUsername = HtmlEscapeUtil.escapeHtml(adminUsername);
    String searchQuery = (String) request.getAttribute("searchQuery");
    String errorMessage = (String) request.getAttribute("errorMessage");

    StudentsPage sPage = (StudentsPage) request.getAttribute("studentsPage");
    List<StudentSummary> students = sPage != null ? sPage.students() : List.of();
    int totalCount = sPage != null ? sPage.totalCount() : 0;
    int currentPage = sPage != null ? sPage.currentPage() : 1;
    int totalPages = sPage != null ? sPage.totalPages() : 1;

    String encodedSearch = URLEncoder.encode(searchQuery == null ? "" : searchQuery, StandardCharsets.UTF_8);
    SimpleDateFormat tsFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Students &mdash; Online Examination System</title>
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
                <div class="mb-4">
                    <h1 class="h3 fw-bold mb-1">Registered Students</h1>
                    <p class="text-muted small mb-0">
                        Search registered student accounts and inspect examination history without altering historical records.
                    </p>
                </div>

                <% if (errorMessage != null && !errorMessage.isBlank()) { %>
                    <div class="alert alert-danger alert-dismissible fade show" role="alert">
                        <%= HtmlEscapeUtil.escapeHtml(errorMessage) %>
                        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
                    </div>
                <% } %>

                <div class="card border-0 shadow-sm rounded-4 mb-4">
                    <div class="card-body p-3 p-md-4">
                        <form method="get" action="${pageContext.request.contextPath}/admin/students" class="row g-2 align-items-end">
                            <div class="col-12 col-md-8">
                                <label for="qSearch" class="form-label small fw-semibold mb-1">Search Students</label>
                                <input type="text" class="form-control" id="qSearch" name="q"
                                       value="<%= HtmlEscapeUtil.escapeHtml(searchQuery) %>"
                                       placeholder="Search by full name, username, or email...">
                            </div>
                            <div class="col-12 col-md-4 d-flex gap-2">
                                <button type="submit" class="btn btn-primary btn-sm flex-grow-1">Search</button>
                                <a href="${pageContext.request.contextPath}/admin/students"
                                   class="btn btn-outline-secondary btn-sm">Reset</a>
                            </div>
                        </form>
                    </div>
                </div>

                <div class="mb-2 small text-muted">
                    Showing <strong><%= students.size() %></strong> of <strong><%= totalCount %></strong> student(s)
                </div>

                <% if (students.isEmpty()) { %>
                    <div class="card border-0 shadow-sm rounded-4">
                        <div class="card-body p-5 text-center text-muted">
                            No registered students found.
                        </div>
                    </div>
                <% } else { %>
                    <div class="card border-0 shadow-sm rounded-4 overflow-hidden">
                        <div class="table-responsive">
                            <table class="table table-hover align-middle mb-0">
                                <thead class="table-light">
                                    <tr>
                                        <th class="ps-4">ID</th>
                                        <th>Full Name</th>
                                        <th>Username</th>
                                        <th>Email</th>
                                        <th>Attempts</th>
                                        <th>Registered</th>
                                        <th class="text-end pe-4">Action</th>
                                    </tr>
                                </thead>
                                <tbody>
                                <% for (StudentSummary ss : students) {
                                    Student s = ss.student();
                                %>
                                    <tr>
                                        <td class="ps-4 text-muted">#<%= s.getId() %></td>
                                        <td class="fw-semibold"><%= HtmlEscapeUtil.escapeHtml(s.getFullName()) %></td>
                                        <td>@<%= HtmlEscapeUtil.escapeHtml(s.getUsername()) %></td>
                                        <td><%= HtmlEscapeUtil.escapeHtml(s.getEmail()) %></td>
                                        <td><%= ss.completedAttempts() %> / <%= ss.totalAttempts() %></td>
                                        <td class="small text-muted text-nowrap">
                                            <%= s.getCreatedAt() != null ? tsFmt.format(s.getCreatedAt()) : "-" %>
                                        </td>
                                        <td class="text-end pe-4">
                                            <a href="${pageContext.request.contextPath}/admin/students/view?id=<%= s.getId() %>"
                                               class="btn btn-sm btn-outline-primary">
                                                View History
                                            </a>
                                        </td>
                                    </tr>
                                <% } %>
                                </tbody>
                            </table>
                        </div>
                    </div>

                    <% if (totalPages > 1) { %>
                        <nav aria-label="Students pagination" class="mt-4">
                            <ul class="pagination justify-content-center">
                                <li class="page-item <%= currentPage <= 1 ? "disabled" : "" %>">
                                    <a class="page-link"
                                       href="${pageContext.request.contextPath}/admin/students?q=<%= encodedSearch %>&page=<%= Math.max(1, currentPage - 1) %>">
                                        Previous
                                    </a>
                                </li>
                                <% for (int p = 1; p <= totalPages; p++) { %>
                                    <li class="page-item <%= p == currentPage ? "active" : "" %>">
                                        <a class="page-link"
                                           href="${pageContext.request.contextPath}/admin/students?q=<%= encodedSearch %>&page=<%= p %>">
                                            <%= p %>
                                        </a>
                                    </li>
                                <% } %>
                                <li class="page-item <%= currentPage >= totalPages ? "disabled" : "" %>">
                                    <a class="page-link"
                                       href="${pageContext.request.contextPath}/admin/students?q=<%= encodedSearch %>&page=<%= Math.min(totalPages, currentPage + 1) %>">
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
            &copy; 2026 OnlineExaminationSystem &mdash; Admin Student Management
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
