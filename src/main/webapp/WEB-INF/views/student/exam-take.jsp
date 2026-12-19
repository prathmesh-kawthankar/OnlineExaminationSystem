<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ page import="com.exam.util.CsrfTokenUtil" %>
<%@ page import="com.exam.model.ExamAttempt" %>
<%@ page import="com.exam.model.Question" %>
<%@ page import="com.exam.service.StudentExamService.ExamSessionData" %>
<%@ page import="com.exam.util.HtmlEscapeUtil" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Map" %>
<%
    ExamSessionData data = (ExamSessionData) request.getAttribute("examSession");
    ExamAttempt attempt = data.attempt();
    List<Question> questions = data.questions();
    Map<Integer, String> savedAnswers = data.savedAnswers();

    int currentIndex = (Integer) request.getAttribute("currentIndex");
    Question currentQuestion = (Question) request.getAttribute("currentQuestion");
    int totalQuestions = questions.size();
    String selectedOption = savedAnswers.get(currentQuestion.getId());
    int answeredCount = savedAnswers.size();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= HtmlEscapeUtil.escapeHtml(attempt.getExamTitle()) %> &mdash; Question <%= currentIndex %></title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css"
          rel="stylesheet"
          integrity="sha384-QWTKZyjpPEjISv5WaRU9OFeRpok6YctnYmDr5pNlyT2bRjXh0JMhjY6hW+ALEwIH"
          crossorigin="anonymous">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body class="d-flex flex-column min-vh-100 bg-light" data-protected-page="true">

    <!-- Exam Header Bar -->
    <nav class="navbar navbar-dark bg-primary shadow-sm sticky-top">
        <div class="container-fluid px-lg-4">
            <div class="navbar-brand fw-bold mb-0 text-truncate" style="max-width: 55vw;">
                <%= HtmlEscapeUtil.escapeHtml(attempt.getExamTitle()) %>
            </div>
            <div class="d-flex align-items-center gap-3">
                <div class="badge bg-light text-dark fs-6 px-3 py-2 shadow-sm"
                     id="examTimerDisplay"
                     data-remaining-seconds="<%= data.remainingSeconds() %>"
                     data-exam-form-id="examTakeForm">
                    --:--
                </div>
            </div>
        </div>
    </nav>

    <main class="flex-grow-1 py-4">
        <div class="container-fluid px-lg-4">
            <div class="row g-4">
                <!-- Question Area -->
                <div class="col-12 col-lg-8">
                    <form method="post"
                          action="${pageContext.request.contextPath}/student/exam/take"
                          id="examTakeForm"
                          data-autosave-url="${pageContext.request.contextPath}/student/exam/save-answer"
                          data-attempt-id="<%= attempt.getId() %>"
                          data-question-id="<%= currentQuestion.getId() %>">
                        <%= CsrfTokenUtil.hiddenInput(request) %>
                        <input type="hidden" name="attemptId" value="<%= attempt.getId() %>">
                        <input type="hidden" name="questionId" value="<%= currentQuestion.getId() %>">
                        <input type="hidden" name="currentIndex" value="<%= currentIndex %>">
                        <input type="hidden" id="examNavAction" value="save">

                        <div class="card border-0 shadow-sm rounded-4">
                            <div class="card-header bg-white py-3 d-flex justify-content-between align-items-center">
                                <span class="fw-bold text-primary">
                                    Question <%= currentIndex %> of <%= totalQuestions %>
                                </span>
                                <div class="d-flex align-items-center gap-2">
                                    <span class="small text-muted" id="autosaveStatus"></span>
                                    <span class="badge bg-light text-dark border">
                                        <%= currentQuestion.getMarks() %> mark(s)
                                    </span>
                                </div>
                            </div>

                            <div class="card-body p-4">
                                <p class="fs-5 fw-semibold mb-4">
                                    <%= HtmlEscapeUtil.escapeHtml(currentQuestion.getQuestionText()) %>
                                </p>

                                <div class="list-group gap-2 mb-4">
                                    <%
                                        String[][] options = {
                                            {"A", currentQuestion.getOptionA()},
                                            {"B", currentQuestion.getOptionB()},
                                            {"C", currentQuestion.getOptionC()},
                                            {"D", currentQuestion.getOptionD()}
                                        };
                                        for (String[] opt : options) {
                                            String key = opt[0];
                                            String text = opt[1];
                                            boolean isChecked = key.equalsIgnoreCase(selectedOption);
                                    %>
                                        <label class="list-group-item list-group-item-action rounded-3 border p-3 d-flex align-items-start gap-3">
                                            <input class="form-check-input mt-1 flex-shrink-0 exam-option-radio"
                                                   type="radio"
                                                   name="selectedOption"
                                                   value="<%= key %>"
                                                   <%= isChecked ? "checked" : "" %>>
                                            <span>
                                                <strong class="me-1"><%= key %>.</strong>
                                                <%= HtmlEscapeUtil.escapeHtml(text) %>
                                            </span>
                                        </label>
                                    <% } %>
                                </div>

                                <div class="d-flex flex-wrap justify-content-between align-items-center gap-2">
                                    <div class="d-flex gap-2">
                                        <button type="submit"
                                                name="nav"
                                                value="prev"
                                                class="btn btn-outline-secondary px-4"
                                                <%= currentIndex <= 1 ? "disabled" : "" %>>
                                            &larr; Previous
                                        </button>
                                        <button type="submit"
                                                name="nav"
                                                value="next"
                                                class="btn btn-primary px-4"
                                                <%= currentIndex >= totalQuestions ? "disabled" : "" %>>
                                            Next &rarr;
                                        </button>
                                    </div>
                                    <button type="submit"
                                            name="nav"
                                            value="review"
                                            class="btn btn-success fw-semibold px-4">
                                        Review &amp; Submit
                                    </button>
                                </div>
                            </div>
                        </div>
                    </form>
                </div>

                <!-- Question Navigation Palette -->
                <div class="col-12 col-lg-4">
                    <div class="card border-0 shadow-sm rounded-4">
                        <div class="card-header bg-white py-3">
                            <h2 class="h6 fw-bold mb-0">Question Navigation Palette</h2>
                        </div>
                        <div class="card-body p-4">
                            <div class="small text-muted mb-3">
                                Answered: <strong><%= answeredCount %></strong> / <%= totalQuestions %>
                                &middot; Unanswered: <strong><%= totalQuestions - answeredCount %></strong>
                            </div>
                            <div class="d-flex flex-wrap gap-2 mb-4">
                                <% for (int i = 1; i <= totalQuestions; i++) {
                                    Question qItem = questions.get(i - 1);
                                    boolean answered = savedAnswers.containsKey(qItem.getId());
                                    String btnClass;
                                    if (i == currentIndex) {
                                        btnClass = "btn-primary";
                                    } else if (answered) {
                                        btnClass = "btn-success";
                                    } else {
                                        btnClass = "btn-outline-secondary";
                                    }
                                %>
                                    <button type="submit"
                                            form="examTakeForm"
                                            name="nav"
                                            value="jump:<%= i %>"
                                            class="btn <%= btnClass %> btn-sm fw-semibold"
                                            style="min-width: 42px;">
                                        <%= i %>
                                    </button>
                                <% } %>
                            </div>

                            <div class="d-flex flex-wrap gap-3 small text-muted">
                                <span><span class="badge bg-primary">&nbsp;</span> Current</span>
                                <span><span class="badge bg-success">&nbsp;</span> Answered</span>
                                <span><span class="badge border text-dark bg-white">&nbsp;</span> Unanswered</span>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </main>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
            integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz"
            crossorigin="anonymous"></script>
    <script src="${pageContext.request.contextPath}/assets/js/app.js?v=3"></script>
</body>
</html>
