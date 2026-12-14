document.addEventListener("DOMContentLoaded", () => {
  const menu = document.getElementById("menu");
  const sidebar = document.getElementById("sidebar");
  const backdrop = document.getElementById("backdrop");
  const themeToggle = document.getElementById("themeToggle");
  const contactButton = document.getElementById("contactBtn");
  const contactPanel = document.getElementById("contactPanel");

  const closeSidebar = () => {
    sidebar?.classList.remove("open");
    backdrop?.classList.remove("show");
    menu?.setAttribute("aria-expanded", "false");
  };

  menu?.addEventListener("click", () => {
    const isOpen = sidebar?.classList.toggle("open") ?? false;
    backdrop?.classList.toggle("show", isOpen);
    menu.setAttribute("aria-expanded", String(isOpen));
  });
  backdrop?.addEventListener("click", closeSidebar);
  window.addEventListener("resize", () => {
    if (window.innerWidth >= 992) closeSidebar();
  });

  document.querySelectorAll(".navigation .nav-link[href^='#']").forEach(link => {
    link.addEventListener("click", () => {
      document.querySelectorAll(".navigation .nav-link").forEach(item => item.classList.remove("active"));
      link.classList.add("active");
      if (window.innerWidth < 992) closeSidebar();
    });
  });

  const updateThemeIcon = () => {
    if (!themeToggle) return;
    const dark = document.body.classList.contains("dark-theme");
    themeToggle.innerHTML = dark ? '<i class="bi bi-sun"></i>' : '<i class="bi bi-moon"></i>';
    themeToggle.setAttribute("aria-label", dark ? "Switch to light theme" : "Switch to dark theme");
  };

  if (localStorage.getItem("cs-sphere-theme") === "dark") {
    document.body.classList.add("dark-theme");
  }
  updateThemeIcon();
  themeToggle?.addEventListener("click", () => {
    document.body.classList.toggle("dark-theme");
    localStorage.setItem("cs-sphere-theme", document.body.classList.contains("dark-theme") ? "dark" : "light");
    updateThemeIcon();
  });

  contactButton?.addEventListener("click", event => {
    event.stopPropagation();
    const isOpen = contactPanel?.classList.toggle("show") ?? false;
    contactButton.setAttribute("aria-expanded", String(isOpen));
  });
  contactPanel?.addEventListener("click", event => event.stopPropagation());
  document.addEventListener("click", () => {
    contactPanel?.classList.remove("show");
    contactButton?.setAttribute("aria-expanded", "false");
  });

  const ticketTypes = document.querySelectorAll("input[name='ticketType']");
  const timelineField = document.querySelector("[data-timeline-field]");
  const timelineInput = document.querySelector("[name='expectedResolutionDate']");
  const updateTimelineField = () => {
    if (!timelineField || !timelineInput) return;
    const specificTimeline = document.querySelector("input[name='ticketType']:checked")?.value === "SPECIFIC_TIMELINE";
    timelineField.hidden = !specificTimeline;
    timelineInput.disabled = !specificTimeline;
    timelineInput.required = specificTimeline;
    const localNow = new Date(Date.now() - new Date().getTimezoneOffset() * 60000).toISOString().slice(0, 16);
    timelineInput.min = localNow;
  };
  ticketTypes.forEach(input => input.addEventListener("change", updateTimelineField));
  updateTimelineField();

  const description = document.getElementById("ticketDescription");
  const descriptionCount = document.querySelector("[data-description-count]");
  const updateDescriptionCount = () => {
    if (description && descriptionCount) descriptionCount.textContent = String(description.value.length);
  };
  description?.addEventListener("input", updateDescriptionCount);
  updateDescriptionCount();

  const ticketForm = document.getElementById("ticketForm");
  const submitButton = ticketForm?.querySelector("[data-submit-button]");
  const submitLabel = ticketForm?.querySelector("[data-submit-label]");
  const submitLoading = ticketForm?.querySelector("[data-submit-loading]");
  const uploadProgress = ticketForm?.querySelector("[data-upload-progress]");
  ticketForm?.addEventListener("submit", event => {
    if (ticketForm.dataset.submitting === "true") {
      event.preventDefault();
      return;
    }
    ticketForm.dataset.submitting = "true";
    ticketForm.setAttribute("aria-busy", "true");
    if (submitButton) submitButton.disabled = true;
    if (submitLabel) submitLabel.hidden = true;
    if (submitLoading) submitLoading.hidden = false;
    if (uploadProgress) uploadProgress.hidden = false;
  });

  const fileInput = document.getElementById("ticketAttachment");
  const dropzone = document.querySelector("[data-dropzone]");
  const attachmentFeedback = document.querySelector("[data-attachment-feedback]");
  const maxAttachmentSize = 10 * 1024 * 1024;
  const allowedExtensions = [".pdf", ".png", ".jpg", ".jpeg", ".docx"];
  const showFileFeedback = () => {
    if (!fileInput || !attachmentFeedback) return;
    const file = fileInput.files?.[0];
    if (!file) {
      attachmentFeedback.textContent = "";
      attachmentFeedback.classList.remove("is-invalid");
      fileInput.setCustomValidity("");
      return;
    }
    const extension = file.name.slice(file.name.lastIndexOf(".")).toLowerCase();
    let error = "";
    if (!allowedExtensions.includes(extension)) error = "Choose a PDF, PNG, JPG or DOCX file.";
    else if (file.size > maxAttachmentSize) error = "The attachment must be 10 MB or smaller.";
    fileInput.setCustomValidity(error);
    attachmentFeedback.classList.toggle("is-invalid", Boolean(error));
    if (error) {
      attachmentFeedback.textContent = error;
      return;
    }
    const size = file.size >= 1024 * 1024
      ? `${(file.size / (1024 * 1024)).toFixed(1)} MB`
      : `${Math.max(1, Math.round(file.size / 1024))} KB`;
    attachmentFeedback.textContent = `Ready to attach: ${file.name} (${size})`;
  };
  fileInput?.addEventListener("change", showFileFeedback);

  if (dropzone && fileInput) {
    dropzone.addEventListener("dragover", event => {
      event.preventDefault();
      dropzone.classList.add("is-dragging");
    });
    dropzone.addEventListener("dragleave", event => {
      if (!dropzone.contains(event.relatedTarget)) dropzone.classList.remove("is-dragging");
    });
    dropzone.addEventListener("drop", event => {
      event.preventDefault();
      dropzone.classList.remove("is-dragging");
      const files = event.dataTransfer?.files;
      if (!files?.length) return;
      const transfer = new DataTransfer();
      Array.from(files).slice(0, 1).forEach(file => transfer.items.add(file));
      fileInput.files = transfer.files;
      fileInput.dispatchEvent(new Event("change", { bubbles: true }));
    });
  }

  document.addEventListener("keydown", event => {
    if (event.key === "Escape") {
      closeSidebar();
      contactPanel?.classList.remove("show");
      contactButton?.setAttribute("aria-expanded", "false");
    }
  });
});
