<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%
    String errorMessage = (String) request.getAttribute("errorMessage");
    String enteredIdentifier = (String) request.getAttribute("enteredIdentifier");
    Boolean registrationSuccess = (Boolean) request.getAttribute("registrationSuccess");
    Boolean logoutSuccess = (Boolean) request.getAttribute("logoutSuccess");
    String alreadySignedInStudent = (String) request.getAttribute("alreadySignedInStudent");

    String safeError = HtmlEscapeUtil.escapeHtml(errorMessage);
    String safeIdentifier = HtmlEscapeUtil.escapeHtml(enteredIdentifier);
    String safeSignedIn = HtmlEscapeUtil.escapeHtml(alreadySignedInStudent);
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Student Login &mdash; Online Examination System</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css"
          rel="stylesheet"
          integrity="sha384-QWTKZyjpPEjISv5WaRU9OFeRpok6YctnYmDr5pNlyT2bRjXh0JMhjY6hW+ALEwIH"
          crossorigin="anonymous">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body class="d-flex flex-column min-vh-100 bg-light">

    <!-- Top Navigation -->
    <nav class="navbar navbar-expand-lg navbar-dark bg-primary shadow-sm">
        <div class="container">
            <a class="navbar-brand fw-bold d-flex align-items-center gap-2" href="${pageContext.request.contextPath}/">
                <span class="brand-badge">OES</span>
                <span>Online Examination System</span>
            </a>
            <div class="ms-auto d-flex gap-2">
                <a class="btn btn-outline-light btn-sm px-3" href="${pageContext.request.contextPath}/student/register">
                    Register
                </a>
                <a class="btn btn-light btn-sm px-3 text-primary fw-semibold" href="${pageContext.request.contextPath}/">
                    Home
                </a>
            </div>
        </div>
    </nav>

    <!-- Login Card -->
    <main class="flex-grow-1 d-flex align-items-center py-5">
        <div class="container">
            <div class="row justify-content-center">
                <div class="col-12 col-sm-10 col-md-7 col-lg-5 col-xl-4">
                    <div class="card border-0 shadow-lg rounded-4 auth-card">
                        <div class="card-body p-4 p-md-5">
                            <div class="text-center mb-4">
                                <span class="badge bg-primary-subtle text-primary rounded-pill px-3 py-2 mb-2 fw-semibold">
                                    Student Portal
                                </span>
                                <h1 class="h3 fw-bold mb-1">Student Sign In</h1>
                                <p class="text-muted small mb-0">
                                    Sign in with your username or email to access your dashboard.
                                </p>
                            </div>

                            <% if (alreadySignedInStudent != null && !alreadySignedInStudent.isBlank()) { %>
                                <div class="alert alert-info py-2 small d-flex justify-content-between align-items-center gap-2" role="alert">
                                    <span>Already signed in as <strong>@<%= safeSignedIn %></strong>. Sign in below to switch accounts.</span>
                                    <a href="${pageContext.request.contextPath}/student/dashboard" class="btn btn-sm btn-outline-primary flex-shrink-0">Dashboard</a>
                                </div>
                            <% } %>

                            <% if (Boolean.TRUE.equals(registrationSuccess)) { %>
                                <div class="alert alert-success alert-dismissible fade show py-2 small" role="alert">
                                    Registration successful! You can now sign in with your credentials.
                                    <button type="button" class="btn-close btn-close-sm" data-bs-dismiss="alert" aria-label="Close"></button>
                                </div>
                            <% } %>

                            <% if (Boolean.TRUE.equals(logoutSuccess)) { %>
                                <div class="alert alert-success alert-dismissible fade show py-2 small" role="alert">
                                    You have been logged out securely.
                                    <button type="button" class="btn-close btn-close-sm" data-bs-dismiss="alert" aria-label="Close"></button>
                                </div>
                            <% } %>

                            <% if (errorMessage != null && !errorMessage.isBlank()) { %>
                                <div class="alert alert-danger py-2 small" role="alert">
                                    <%= safeError %>
                                </div>
                            <% } %>

                            <form method="post"
                                  action="${pageContext.request.contextPath}/student/login"
                                  class="needs-validation"
                                  data-prevent-resubmit="true"
                                  novalidate>
<%= CsrfTokenUtil.hiddenInput(request) %>
                                <div class="mb-3">
                                    <label for="identifier" class="form-label fw-semibold">Username or Email</label>
                                    <input type="text"
                                           class="form-control"
                                           id="identifier"
                                           name="identifier"
                                           value="<%= safeIdentifier %>"
                                           maxlength="150"
                                           autocomplete="username"
                                           placeholder="Enter username or email"
                                           required>
                                    <div class="invalid-feedback">
                                        Please enter your username or email address.
                                    </div>
                                </div>

                                <div class="mb-4">
                                    <label for="password" class="form-label fw-semibold">Password</label>
                                    <div class="input-group has-validation">
                                        <input type="password"
                                               class="form-control"
                                               id="password"
                                               name="password"
                                               maxlength="72"
                                               autocomplete="current-password"
                                               placeholder="Enter your password"
                                               required>
                                        <button class="btn btn-outline-secondary"
                                                type="button"
                                                data-toggle-password="#password"
                                                aria-label="Show password"
                                                aria-pressed="false">
                                            Show
                                        </button>
                                        <div class="invalid-feedback">
                                            Please enter your password.
                                        </div>
                                    </div>
                                </div>

                                <div class="d-grid mb-3">
                                    <button type="submit"
                                            class="btn btn-primary btn-lg fw-semibold"
                                            data-loading-text="Signing in...">
                                        Sign In
                                    </button>
                                </div>

                                <p class="text-center text-muted small mb-0">
                                    New student?
                                    <a href="${pageContext.request.contextPath}/student/register" class="fw-semibold text-decoration-none">
                                        Create an account
                                    </a>
                                </p>
                            </form>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </main>

    <footer class="bg-white border-top py-3 mt-auto">
        <div class="container text-center text-muted small">
            &copy; 2026 OnlineExaminationSystem &mdash; Student Authentication Module
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
