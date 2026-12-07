// Smooth scrolling is handled by CSS (html { scroll-behavior: smooth; }).

// Media feature cards: click toggles .is-open (title enlarges, gallery expands)
document.querySelectorAll("[data-media-card]").forEach((card) => {
  card.addEventListener("click", () => {
    card.classList.toggle("is-open");
  });
});

// Business Proposal carousel: arrows and dots navigate the slides
(function () {
  const slides = document.getElementById("slides");
  const prevBtn = document.getElementById("prevBtn");
  const nextBtn = document.getElementById("nextBtn");
  const dotsContainer = document.getElementById("carouselDots");
  if (!slides || !prevBtn || !nextBtn || !dotsContainer) return;

  const slideList = Array.from(slides.querySelectorAll(".swiper-slide"));
  let current = 0;

  slideList.forEach((_, i) => {
    const dot = document.createElement("button");
    dot.className = "carousel-dot" + (i === 0 ? " is-active" : "");
    dot.setAttribute("aria-label", "Go to slide " + (i + 1));
    dot.addEventListener("click", () => goTo(i));
    dotsContainer.appendChild(dot);
  });
  const dots = Array.from(dotsContainer.children);

  function goTo(i) {
    current = (i + slideList.length) % slideList.length;
    slides.style.transform = "translateX(-" + current * 100 + "%)";
    dots.forEach((dot, d) => dot.classList.toggle("is-active", d === current));
  }

  prevBtn.addEventListener("click", () => goTo(current - 1));
  nextBtn.addEventListener("click", () => goTo(current + 1));
})();

// Contact form: POSTs to the Spring Boot backend at /api/proposals
(function () {
  const form = document.getElementById("proposalForm");
  if (!form) return;

  const submitBtn = form.querySelector("button[type=submit]");
  const statusMsg = document.createElement("p");
  statusMsg.setAttribute("role", "status");
  statusMsg.style.margin = "0";
  form.appendChild(statusMsg);

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    submitBtn.disabled = true;
    statusMsg.textContent = "";
    statusMsg.style.color = "";

    const data = {
      name: form.elements.name.value.trim(),
      email: form.elements.email.value.trim(),
      category: form.elements.category.value.trim(),
      message: form.elements.message.value.trim(),
    };

    try {
      const response = await fetch("/api/proposals", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(data),
      });
      const result = await response.json();

      if (response.ok) {
        form.reset();
        statusMsg.textContent = "Thank you! Your proposal has been sent.";
        statusMsg.style.color = "#0D5C3A";
      } else if (response.status === 400 && result.errors) {
        statusMsg.textContent = "Please check: " +
          result.errors.map((e) => e.split(":").pop().trim()).join(", ");
        statusMsg.style.color = "#B45309";
      } else {
        statusMsg.textContent = result.error || "Something went wrong. Please try again.";
        statusMsg.style.color = "#B45309";
      }
    } catch {
      statusMsg.textContent = "Network error. Please check your connection and try again.";
      statusMsg.style.color = "#B45309";
    } finally {
      submitBtn.disabled = false;
    }
  });
})();

