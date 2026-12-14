document.addEventListener("DOMContentLoaded", function () {
    const placeholderLinks = document.querySelectorAll(".placeholder-action");
    const modalElement = document.getElementById("placeholderModal");

    if (!modalElement || typeof bootstrap === "undefined") {
        return;
    }

    const modal = new bootstrap.Modal(modalElement);
    const modalTitle = document.getElementById("placeholderModalLabel");
    const modalMessage = document.getElementById("placeholderModalMessage");

    placeholderLinks.forEach(function (link) {
        link.addEventListener("click", function (event) {
            event.preventDefault();
            const featureName = link.getAttribute("data-feature") || "This feature";
            modalTitle.textContent = featureName + " (Placeholder)";
            modalMessage.textContent =
                featureName + " is not yet active. Authentication and portal workflows will be implemented in the upcoming milestones.";
            modal.show();
        });
    });
});
