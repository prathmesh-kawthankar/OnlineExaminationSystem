<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%
    String errorMessage = (String) request.getAttribute("errorMessage");
    String enteredFullName = (String) request.getAttribute("enteredFullName");
    String enteredEmail = (String) request.getAttribute("enteredEmail");
    String enteredUsername = (String) request.getAttribute("enteredUsername");
    String alreadySignedInStudent = (String) request.getAttribute("alreadySignedInStudent");

    String safeError = HtmlEscapeUtil.escapeHtml(errorMessage);
    String safeFullName = HtmlEscapeUtil.escapeHtml(enteredFullName);
    String safeEmail = HtmlEscapeUtil.escapeHtml(enteredEmail);
    String safeUsername = HtmlEscapeUtil.escapeHtml(enteredUsername);
    String safeSignedIn = HtmlEscapeUtil.escapeHtml(alreadySignedInStudent);
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Student Registration &mdash; Online Examination System</title>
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
                <a class="btn btn-outline-light btn-sm px-3" href="${pageContext.request.contextPath}/student/login">
                    Student Login
                </a>
                <a class="btn btn-light btn-sm px-3 text-primary fw-semibold" href="${pageContext.request.contextPath}/">
                    Home
                </a>
            </div>
        </div>
    </nav>

    <!-- Registration Card -->
    <main class="flex-grow-1 d-flex align-items-center py-5">
        <div class="container">
            <div class="row justify-content-center">
                <div class="col-12 col-sm-10 col-md-8 col-lg-6 col-xl-5">
                    <div class="card border-0 shadow-lg rounded-4 auth-card">
                        <div class="card-body p-4 p-md-5">
                            <div class="text-center mb-4">
                                <span class="badge bg-success-subtle text-success rounded-pill px-3 py-2 mb-2 fw-semibold">
                                    Student Portal
                                </span>
                                <h1 class="h3 fw-bold mb-1">Create Student Account</h1>
                                <p class="text-muted small mb-0">
                                    Register to access upcoming online examinations and results.
                                </p>
                            </div>

                            <% if (alreadySignedInStudent != null && !alreadySignedInStudent.isBlank()) { %>
                                <div class="alert alert-info py-2 small d-flex justify-content-between align-items-center gap-2" role="alert">
                                    <span>Signed in as <strong>@<%= safeSignedIn %></strong>. Register below to create another student account.</span>
                                    <a href="${pageContext.request.contextPath}/student/dashboard" class="btn btn-sm btn-outline-primary flex-shrink-0">Dashboard</a>
                                </div>
                            <% } %>

                            <% if (errorMessage != null && !errorMessage.isBlank()) { %>
                                <div class="alert alert-danger py-2 small" role="alert">
                                    <%= safeError %>
                                </div>
                            <% } %>

                            <form method="post"
                                  action="${pageContext.request.contextPath}/student/register"
                                  class="needs-validation"
                                  data-prevent-resubmit="true"
                                  novalidate>
<%= CsrfTokenUtil.hiddenInput(request) %>
                                <div class="mb-3">
                                    <label for="fullName" class="form-label fw-semibold">Full Name</label>
                                    <input type="text"
                                           class="form-control"
                                           id="fullName"
                                           name="fullName"
                                           value="<%= safeFullName %>"
                                           minlength="2"
                                           maxlength="100"
                                           autocomplete="name"
                                           placeholder="Enter your full name"
                                           required>
                                    <div class="invalid-feedback">
                                        Please enter your full name (2&ndash;100 characters).
                                    </div>
                                </div>

                                <div class="mb-3">
                                    <label for="email" class="form-label fw-semibold">Email Address</label>
                                    <input type="email"
                                           class="form-control"
                                           id="email"
                                           name="email"
                                           value="<%= safeEmail %>"
                                           maxlength="150"
                                           autocomplete="email"
                                           placeholder="student@example.com"
                                           required>
                                    <div class="invalid-feedback">
                                        Please enter a valid email address.
                                    </div>
                                </div>

                                <div class="mb-3">
                                    <label for="username" class="form-label fw-semibold">Username</label>
                                    <input type="text"
                                           class="form-control"
                                           id="username"
                                           name="username"
                                           value="<%= safeUsername %>"
                                           minlength="3"
                                           maxlength="50"
                                           pattern="[a-zA-Z0-9._-]+"
                                           autocomplete="username"
                                           placeholder="Choose a username (letters, numbers, ., _, -)"
                                           required>
                                    <div class="invalid-feedback">
                                        Username must be 3&ndash;50 characters (letters, numbers, ., _, - only).
                                    </div>
                                </div>

                                <div class="mb-3">
                                    <label for="password" class="form-label fw-semibold">Password</label>
                                    <div class="input-group has-validation">
                                        <input type="password"
                                               class="form-control"
                                               id="password"
                                               name="password"
                                               minlength="8"
                                               maxlength="72"
                                               autocomplete="new-password"
                                               placeholder="Minimum 8 characters"
                                               required>
                                        <button class="btn btn-outline-secondary"
                                                type="button"
                                                data-toggle-password="#password"
                                                aria-label="Show password"
                                                aria-pressed="false">
                                            Show
                                        </button>
                                        <div class="invalid-feedback">
                                            Password must be between 8 and 72 characters.
                                        </div>
                                    </div>
                                </div>

                                <div class="mb-4">
                                    <label for="confirmPassword" class="form-label fw-semibold">Confirm Password</label>
                                    <div class="input-group has-validation">
                                        <input type="password"
                                               class="form-control"
                                               id="confirmPassword"
                                               name="confirmPassword"
                                               minlength="8"
                                               maxlength="72"
                                               autocomplete="new-password"
                                               placeholder="Re-enter your password"
                                               required>
                                        <button class="btn btn-outline-secondary"
                                                type="button"
                                                data-toggle-password="#confirmPassword"
                                                aria-label="Show confirm password"
                                                aria-pressed="false">
                                            Show
                                        </button>
                                        <div class="invalid-feedback">
                                            Please confirm your password.
                                        </div>
                                    </div>
                                </div>

                                <div class="d-grid mb-3">
                                    <button type="submit"
                                            class="btn btn-primary btn-lg fw-semibold"
                                            data-loading-text="Creating account...">
                                        Register
                                    </button>
                                </div>

                                <p class="text-center text-muted small mb-0">
                                    Already have an account?
                                    <a href="${pageContext.request.contextPath}/student/login" class="fw-semibold text-decoration-none">
                                        Sign in here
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
            &copy; 2026 OnlineExaminationSystem &mdash; Student Registration Module
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
