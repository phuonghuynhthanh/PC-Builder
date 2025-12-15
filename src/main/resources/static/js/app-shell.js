document.addEventListener('DOMContentLoaded', () => {
  const currentPath = window.location.pathname.replace(/\/$/, '');
  const links = Array.from(document.querySelectorAll('[data-nav-link]'));

  const candidates = links
    .map((link) => {
      const href = new URL(link.href, window.location.origin).pathname.replace(/\/$/, '');
      return { link, href };
    })
    .filter(({ href }) => href && (currentPath === href || currentPath.startsWith(`${href}/`)))
    .sort((a, b) => b.href.length - a.href.length);

  if (candidates.length > 0) {
    candidates[0].link.classList.add('is-active');
    candidates[0].link.setAttribute('aria-current', 'page');
  }
});
