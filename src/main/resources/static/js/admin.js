document.addEventListener("DOMContentLoaded", () => {
  const side = document.getElementById("side");
  const backdrop = document.getElementById("backdrop");
  const menu = document.getElementById("menu");
  const closeMenu = () => {
    side?.classList.remove("open");
    backdrop?.classList.remove("show");
    menu?.setAttribute("aria-expanded", "false");
  };

  menu?.addEventListener("click", () => {
    const open = !side?.classList.contains("open");
    side?.classList.toggle("open", open);
    backdrop?.classList.toggle("show", open);
    menu.setAttribute("aria-expanded", String(open));
  });
  backdrop?.addEventListener("click", closeMenu);

  const ticketToggle = document.getElementById("ticketToggle");
  const subnav = document.getElementById("subnav");
  ticketToggle?.addEventListener("click", () => {
    const expanded = ticketToggle.getAttribute("aria-expanded") !== "true";
    ticketToggle.setAttribute("aria-expanded", String(expanded));
    if (subnav) subnav.hidden = !expanded;
  });
  if (subnav) subnav.hidden = ticketToggle?.getAttribute("aria-expanded") !== "true";

  const theme = document.getElementById("theme");
  if (localStorage.getItem("erp-theme") === "dark") document.body.classList.add("dark-mode");
  theme?.addEventListener("click", () => {
    document.body.classList.toggle("dark-mode");
    localStorage.setItem("erp-theme", document.body.classList.contains("dark-mode") ? "dark" : "light");
  });
});
