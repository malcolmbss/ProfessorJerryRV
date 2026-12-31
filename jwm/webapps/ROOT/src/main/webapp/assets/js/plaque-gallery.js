for (const gallery of document.querySelectorAll('.plaque-gallery')) {
  const slides = gallery.querySelector('.plaque-slides');
  const thumbs = gallery.querySelector('.plaque-thumbs');
  const labels = gallery.dataset.labels.split(',');
  const buttons = Array.from(slides.children, (photo, index) => {
    const button = document.createElement('button');
    button.type = 'button';
    const thumbnail = photo.cloneNode();
    thumbnail.removeAttribute('id');
    thumbnail.alt = '';
    button.append(thumbnail, labels[index]);
    button.addEventListener('click', () => {
      slides.scrollTo({
        left: index * slides.clientWidth,
        behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth'
      });
    });
    thumbs.append(button);
    return button;
  });
  function markCurrent() {
    const current = Math.round(slides.scrollLeft / slides.clientWidth) || 0;
    buttons.forEach((button, i) => button.setAttribute('aria-pressed', String(i === current)));
  }
  slides.addEventListener('scroll', markCurrent);
  markCurrent();
  thumbs.hidden = false;

  const play = gallery.querySelector('.show-assembly');
  if (play) {
    let timer;
    function stop() {
      clearTimeout(timer);
      timer = null;
      play.classList.remove('playing');
      play.textContent = 'Show how they connect';
    }
    play.hidden = false;
    play.addEventListener('click', () => {
      if (timer) return stop();
      slides.scrollLeft = slides.clientWidth;
      play.classList.add('playing');
      play.textContent = 'Push together · Pause';
      timer = setTimeout(() => {
        slides.scrollLeft = 0;
        stop();
        play.textContent = 'Replay assembly';
      }, 2100);
    });
    thumbs.addEventListener('click', stop);
    slides.addEventListener('pointerdown', stop);
    slides.addEventListener('keydown', stop);
    slides.addEventListener('wheel', stop, { passive:true });
    gallery.closest('article').addEventListener('change', stop);
  }
}
