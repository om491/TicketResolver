document.addEventListener("DOMContentLoaded", () => {
  const sidebar = document.querySelector(".sidebar");
  document.querySelectorAll("[data-sidebar-toggle]").forEach(button => {
    button.addEventListener("click", () => sidebar?.classList.toggle("show"));
  });

  const themeButton = document.querySelector("[data-theme-toggle]");
  const savedTheme = localStorage.getItem("erp-theme");
  if (savedTheme === "dark") document.body.classList.add("dark-mode");
  themeButton?.addEventListener("click", () => {
    document.body.classList.toggle("dark-mode");
    localStorage.setItem("erp-theme", document.body.classList.contains("dark-mode") ? "dark" : "light");
  });

  const ticketType = document.querySelector("[name=ticketType]");
  const timelineField = document.querySelector("[data-timeline-field]");
  if (ticketType && timelineField) {
    const toggleTimeline = () => {
      timelineField.style.display = ticketType.value === "SPECIFIC_TIMELINE" ? "block" : "none";
    };
    ticketType.addEventListener("change", toggleTimeline);
    toggleTimeline();
  }
});
