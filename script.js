// Smooth scrolling is handled by CSS (html { scroll-behavior: smooth; }).

// Media feature cards: click toggles .is-open (title enlarges, gallery expands)
document.querySelectorAll("[data-media-card]").forEach((card) => {
  card.addEventListener("click", () => {
    card.classList.toggle("is-open");
  });
});
