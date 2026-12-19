document.addEventListener("DOMContentLoaded", function () {
    initCsrfProtection();
    initPasswordToggles();
    initFormValidationAndSubmitGuard();
    initExamTimerAndAutoSave();
});

function getCsrfCookieToken() {
    const cookies = document.cookie ? document.cookie.split(";") : [];
    for (let i = 0; i < cookies.length; i++) {
        const parts = cookies[i].trim().split("=");
        if (parts[0] === "OES-CSRF-TOKEN" && parts.length > 1) {
            return decodeURIComponent(parts.slice(1).join("="));
        }
    }
    return "";
}

function attachCsrfToForm(form) {
    const token = getCsrfCookieToken();
    if (!token) {
        return;
    }
    let input = form.querySelector("input[name='_csrf']");
    if (!input) {
        input = document.createElement("input");
        input.type = "hidden";
        input.name = "_csrf";
        form.appendChild(input);
    }
    input.value = token;
}

function initCsrfProtection() {
    const postForms = document.querySelectorAll("form[method='post'], form[method='POST']");
    postForms.forEach(function (form) {
        attachCsrfToForm(form);
        form.addEventListener("submit", function () {
            attachCsrfToForm(form);
        });
    });
}

function initPasswordToggles() {
    const toggleButtons = document.querySelectorAll("[data-toggle-password]");
    toggleButtons.forEach(function (button) {
        button.addEventListener("click", function () {
            const selector = button.getAttribute("data-toggle-password");
            const input = selector ? document.querySelector(selector) : null;
            if (!input) {
                return;
            }
            const isHidden = input.getAttribute("type") === "password";
            input.setAttribute("type", isHidden ? "text" : "password");
            button.textContent = isHidden ? "Hide" : "Show";
            button.setAttribute("aria-label", isHidden ? "Hide password" : "Show password");
            button.setAttribute("aria-pressed", String(isHidden));
        });
    });
}

function initFormValidationAndSubmitGuard() {
    const forms = document.querySelectorAll("form.needs-validation");
    forms.forEach(function (form) {
        form.addEventListener("submit", function (event) {
            if (!form.checkValidity()) {
                event.preventDefault();
                event.stopPropagation();
                form.classList.add("was-validated");
                return;
            }
            form.classList.add("was-validated");

            if (form.getAttribute("data-prevent-resubmit") === "true") {
                const submitBtn = form.querySelector("button[type='submit']");
                if (submitBtn) {
                    if (submitBtn.disabled) {
                        event.preventDefault();
                        return;
                    }
                    submitBtn.disabled = true;
                    const loadingText = submitBtn.getAttribute("data-loading-text");
                    if (loadingText) {
                        submitBtn.textContent = loadingText;
                    }
                }
            }
        });
    });
}

window.addEventListener("pageshow", function (event) {
    if (event.persisted && document.body && document.body.getAttribute("data-protected-page") === "true") {
        window.location.reload();
    }
});

function initExamTimerAndAutoSave() {
    const timerEl = document.getElementById("examTimerDisplay");
    if (timerEl) {
        let remaining = parseInt(timerEl.getAttribute("data-remaining-seconds") || "0", 10);
        const formId = timerEl.getAttribute("data-exam-form-id");
        const targetForm = formId ? document.getElementById(formId) : null;
        let timeoutTriggered = false;

        function formatRemaining(sec) {
            const safe = Math.max(0, sec);
            const hrs = Math.floor(safe / 3600);
            const mins = Math.floor((safe % 3600) / 60);
            const secs = safe % 60;
            const mm = String(mins).padStart(2, "0");
            const ss = String(secs).padStart(2, "0");
            return hrs > 0 ? String(hrs).padStart(2, "0") + ":" + mm + ":" + ss : mm + ":" + ss;
        }

        function updateDisplay() {
            timerEl.textContent = formatRemaining(remaining);
            if (remaining <= 60) {
                timerEl.classList.remove("bg-light", "text-dark");
                timerEl.classList.add("bg-danger", "text-white");
            }
        }

        updateDisplay();
        const interval = setInterval(function () {
            if (remaining <= 0) {
                clearInterval(interval);
                if (!timeoutTriggered && targetForm) {
                    timeoutTriggered = true;
                    const navInput = document.getElementById("examNavAction");
                    if (navInput) {
                        navInput.name = "nav";
                        navInput.value = "timeout";
                    }
                    attachCsrfToForm(targetForm);
                    targetForm.submit();
                }
                return;
            }
            remaining -= 1;
            updateDisplay();
        }, 1000);
    }

    const examForm = document.getElementById("examTakeForm");
    if (examForm) {
        const autosaveUrl = examForm.getAttribute("data-autosave-url");
        const attemptId = examForm.getAttribute("data-attempt-id");
        const questionId = examForm.getAttribute("data-question-id");
        const statusEl = document.getElementById("autosaveStatus");
        const radios = examForm.querySelectorAll(".exam-option-radio");

        radios.forEach(function (radio) {
            radio.addEventListener("change", function () {
                if (!autosaveUrl || !attemptId || !questionId) {
                    return;
                }
                if (statusEl) {
                    statusEl.textContent = "Saving...";
                }
                const body = new URLSearchParams();
                body.append("attemptId", attemptId);
                body.append("questionId", questionId);
                body.append("selectedOption", radio.value);

                const headers = { "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8" };
                const csrfToken = getCsrfCookieToken();
                if (csrfToken) {
                    headers["X-CSRF-Token"] = csrfToken;
                }

                fetch(autosaveUrl, {
                    method: "POST",
                    headers: headers,
                    body: body.toString()
                }).then(function (resp) {
                    if (resp.status === 409) {
                        window.location.reload();
                        return;
                    }
                    if (statusEl) {
                        statusEl.textContent = resp.ok ? "Saved" : "Save pending";
                    }
                }).catch(function () {
                    if (statusEl) {
                        statusEl.textContent = "Offline - will save on Next";
                    }
                });
            });
        });
    }
}
