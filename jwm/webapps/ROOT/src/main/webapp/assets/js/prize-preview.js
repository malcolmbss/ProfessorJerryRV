for (const product of ['shelf', 'kitchen', 'hanger', 'bin', 'doorstop']) {
  const picker = document.getElementById(product + '-colors');
  if (!picker) continue;
  const photo = document.getElementById(product + '-photo');
  const filter = document.getElementById(product + '-tint');
  const light = product === 'hanger';
  function preview() {
    const choice = picker.querySelector(':checked');
    picker.querySelector('output').value = choice.title;
    if (!photo) return;
    if (photo.parentElement.classList.contains('plaque-slides')) photo.parentElement.scrollLeft = 0;
    const original = choice.title.toLowerCase() === (light ? 'light blue' : 'black');
    // The original bin and wedge are black, so lift their low midtones for lighter colors.
    ['R', 'G', 'B'].forEach((key, i) => {
      const channel = parseInt(choice.value.slice(1 + 2*i, 3 + 2*i), 16) / 255;
      const levels = light ? [0, .62*channel, channel, .26 + .74*channel]
        : [0, .54*channel, .85*channel, channel, .08+.92*channel, .18+.82*channel, .35+.65*channel, .55+.45*channel, 1];
      filter.querySelector('feFunc' + key).setAttribute('tableValues', levels.join(' '));
    });
    photo.style.filter = original ? 'none' : 'url(#' + filter.id + ')';
  }
  picker.addEventListener('change', preview);
  preview();
}
