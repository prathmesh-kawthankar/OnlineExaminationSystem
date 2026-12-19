<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" session="false" %>
<%
    Integer statusCode = (Integer) request.getAttribute("jakarta.servlet.error.status_code");
    int code = statusCode != null ? statusCode : 500;
    String title;
    String detail;
    if (code == 403) {
        title = "Access Denied";
        detail = "Your request could not be verified or you do not have permission to access this resource. Please refresh the page and try again.";
    } else if (code == 404) {
        title = "Page Not Found";
        detail = "The requested page or resource could not be found.";
    } else if (code == 405) {
        title = "Method Not Allowed";
        detail = "This action is not supported using the requested HTTP method.";
    } else {
        title = "Unexpected Application Error";
        detail = "An unexpected error occurred while processing your request. Please try again or return to the home page.";
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= code %> &mdash; <%= title %></title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css"
          rel="stylesheet"
          integrity="sha384-QWTKZyjpPEjISv5WaRU9OFeRpok6YctnYmDr5pNlyT2bRjXh0JMhjY6hW+ALEwIH"
          crossorigin="anonymous">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body class="d-flex flex-column min-vh-100 bg-light">

    <nav class="navbar navbar-dark bg-primary shadow-sm">
        <div class="container">
            <a class="navbar-brand fw-bold d-flex align-items-center gap-2" href="${pageContext.request.contextPath}/">
                <span class="brand-badge">OES</span>
                <span>Online Examination System</span>
            </a>
        </div>
    </nav>

    <main class="flex-grow-1 d-flex align-items-center py-5">
        <div class="container">
            <div class="row justify-content-center">
                <div class="col-12 col-md-8 col-lg-6">
                    <div class="card border-0 shadow-sm rounded-4">
                        <div class="card-body p-4 p-md-5 text-center">
                            <div class="display-4 fw-bold text-primary mb-2"><%= code %></div>
                            <h1 class="h4 fw-bold mb-3"><%= title %></h1>
                            <p class="text-muted mb-4"><%= detail %></p>
                            <a href="${pageContext.request.contextPath}/" class="btn btn-primary px-4 fw-semibold">
                                Return to Home
                            </a>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </main>

    <footer class="bg-white border-top py-3 mt-auto">
        <div class="container text-center text-muted small">
            &copy; 2026 OnlineExaminationSystem
        </div>
    </footer>
</body>
</html>
