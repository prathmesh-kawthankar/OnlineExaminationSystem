<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Online Examination System</title>
    <!-- Bootstrap 5 CSS -->
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css"
          rel="stylesheet"
          integrity="sha384-QWTKZyjpPEjISv5WaRU9OFeRpok6YctnYmDr5pNlyT2bRjXh0JMhjY6hW+ALEwIH"
          crossorigin="anonymous">
    <!-- Custom Styles -->
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body class="d-flex flex-column min-vh-100 bg-light">

    <!-- Navigation Bar -->
    <nav class="navbar navbar-expand-lg navbar-dark bg-primary shadow-sm sticky-top">
        <div class="container">
            <a class="navbar-brand fw-bold d-flex align-items-center gap-2" href="${pageContext.request.contextPath}/">
                <span class="brand-badge">OES</span>
                <span>Online Examination System</span>
            </a>
            <button class="navbar-toggler" type="button" data-bs-toggle="collapse"
                    data-bs-target="#mainNavbar" aria-controls="mainNavbar"
                    aria-expanded="false" aria-label="Toggle navigation">
                <span class="navbar-toggler-icon"></span>
            </button>
            <div class="collapse navbar-collapse" id="mainNavbar">
                <ul class="navbar-nav ms-auto mb-2 mb-lg-0 align-items-lg-center gap-lg-2">
                    <li class="nav-item">
                        <a class="nav-link active" aria-current="page" href="${pageContext.request.contextPath}/">Home</a>
                    </li>
                    <li class="nav-item">
                        <a class="nav-link" href="${pageContext.request.contextPath}/student/login">Student Login</a>
                    </li>
                    <li class="nav-item">
                        <a class="nav-link" href="${pageContext.request.contextPath}/student/register">Student Registration</a>
                    </li>
                    <li class="nav-item">
                        <a class="btn btn-outline-light btn-sm ms-lg-2 px-3"
                           href="${pageContext.request.contextPath}/admin/login">Admin Login</a>
                    </li>
                </ul>
            </div>
        </div>
    </nav>

    <!-- Main Content -->
    <main class="flex-grow-1">
        <!-- Welcome Hero Section -->
        <section class="hero-section py-5">
            <div class="container py-lg-4">
                <div class="row align-items-center g-4">
                    <div class="col-lg-7">
                        <span class="badge text-bg-light text-primary fw-semibold mb-3 px-3 py-2 rounded-pill">
                            Academic Assessment Platform
                        </span>
                        <h1 class="display-5 fw-bold text-white mb-3">
                            Welcome to the Online Examination System
                        </h1>
                        <p class="lead text-white-50 mb-4">
                            A secure, reliable, and easy-to-use web platform for conducting timed online examinations,
                            managing question banks, and generating instant evaluation results.
                        </p>
                        <div class="d-flex flex-wrap gap-3">
                            <a href="${pageContext.request.contextPath}/student/login"
                               class="btn btn-light btn-lg fw-semibold px-4">
                                Student Login
                            </a>
                            <a href="${pageContext.request.contextPath}/student/register"
                               class="btn btn-outline-light btn-lg px-4">
                                Register as Student
                            </a>
                            <a href="${pageContext.request.contextPath}/admin/login"
                               class="btn btn-warning btn-lg fw-semibold px-4">
                                Admin Login
                            </a>
                        </div>
                    </div>
                    <div class="col-lg-5">
                        <div class="card border-0 shadow-lg rounded-4">
                            <div class="card-body p-4">
                                <h2 class="h5 fw-bold text-primary mb-3">Platform Portals</h2>
                                <div class="list-group list-group-flush">
                                    <a href="${pageContext.request.contextPath}/student/login"
                                       class="list-group-item list-group-item-action py-3 d-flex justify-content-between align-items-center">
                                        <div>
                                            <div class="fw-semibold">Student Login</div>
                                            <small class="text-muted">Access scheduled exams and view results</small>
                                        </div>
                                        <span class="badge bg-primary-subtle text-primary rounded-pill">Portal</span>
                                    </a>
                                    <a href="${pageContext.request.contextPath}/student/register"
                                       class="list-group-item list-group-item-action py-3 d-flex justify-content-between align-items-center">
                                        <div>
                                            <div class="fw-semibold">Student Registration</div>
                                            <small class="text-muted">Create a new student examination account</small>
                                        </div>
                                        <span class="badge bg-success-subtle text-success rounded-pill">Sign Up</span>
                                    </a>
                                    <a href="${pageContext.request.contextPath}/admin/login"
                                       class="list-group-item list-group-item-action py-3 d-flex justify-content-between align-items-center">
                                        <div>
                                            <div class="fw-semibold">Admin Login</div>
                                            <small class="text-muted">Manage exams, questions, and student records</small>
                                        </div>
                                        <span class="badge bg-warning-subtle text-warning-emphasis rounded-pill">Admin</span>
                                    </a>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </section>

        <!-- Planned Capabilities Section -->
        <section class="py-5">
            <div class="container">
                <div class="text-center mb-5">
                    <h2 class="h3 fw-bold">System Overview</h2>
                    <p class="text-muted mb-0">Built on Jakarta Servlets, JSP, JDBC, and MySQL using MVC architecture</p>
                </div>
                <div class="row g-4">
                    <div class="col-md-4">
                        <div class="card h-100 border-0 shadow-sm rounded-4">
                            <div class="card-body p-4">
                                <h3 class="h5 fw-bold text-primary mb-2">Role-Based Access</h3>
                                <p class="text-muted mb-0">
                                    Separate protected views and workflows for administrators and registered students.
                                </p>
                            </div>
                        </div>
                    </div>
                    <div class="col-md-4">
                        <div class="card h-100 border-0 shadow-sm rounded-4">
                            <div class="card-body p-4">
                                <h3 class="h5 fw-bold text-primary mb-2">Timed Examinations</h3>
                                <p class="text-muted mb-0">
                                    Structured question banks, configurable exam durations, and automatic submission support.
                                </p>
                            </div>
                        </div>
                    </div>
                    <div class="col-md-4">
                        <div class="card h-100 border-0 shadow-sm rounded-4">
                            <div class="card-body p-4">
                                <h3 class="h5 fw-bold text-primary mb-2">Automated Evaluation</h3>
                                <p class="text-muted mb-0">
                                    Instant score calculation, result history tracking, and persistent database storage.
                                </p>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </section>
    </main>

    <!-- Footer -->
    <footer class="bg-white border-top py-3 mt-auto">
        <div class="container text-center text-muted small">
            &copy; 2026 OnlineExaminationSystem &mdash; Java MVC Web Application
        </div>
    </footer>

    <!-- Bootstrap 5 JS Bundle -->
    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <!-- Custom JS -->
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=2"></script>
</body>
</html>
