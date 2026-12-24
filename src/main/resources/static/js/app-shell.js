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

// Ảnh nguồn ngoài đã mất: thay bằng hình linh kiện, riêng ảnh phụ thì bỏ hẳn.
document.addEventListener('error', event => {
    const img = event.target;
    if (img.tagName !== 'IMG' || img.dataset.fallback) return;
    img.dataset.fallback = '1';
    const thumb = img.closest('[data-thumb]');
    if (thumb) thumb.remove();
    else img.src = '/pcbuilder/images/brand/component-placeholder.svg';
}, true);

// Nối nhãn với ô nhập đứng ngay sau nó, để bấm vào nhãn là chọn ô và trình đọc màn hình đọc đúng tên.
let labelledFields = 0;
function connectLabels(root) {
    root.querySelectorAll('label:not([for])').forEach(label => {
        if (label.control) return;
        const field = label.parentElement.querySelector('input:not([type=hidden]), select, textarea');
        if (!field || field.labels?.length) return;
        field.id ||= `field-${++labelledFields}`;
        label.htmlFor = field.id;
    });
}
document.addEventListener('DOMContentLoaded', () => {
    connectLabels(document);
    new MutationObserver(() => connectLabels(document)).observe(document.body, { childList: true, subtree: true });
});
