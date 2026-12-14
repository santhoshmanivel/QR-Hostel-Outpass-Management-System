/* Small progressive-enhancement helpers. No inline scripts are used anywhere (CSP). */
(function () {
  'use strict';

  // Confirmation before important actions: <form data-confirm="Are you sure?">
  document.addEventListener('submit', function (e) {
    var msg = e.target.getAttribute && e.target.getAttribute('data-confirm');
    if (msg && !window.confirm(msg)) {
      e.preventDefault();
    }
  });

  // Print button: <button data-print>
  document.addEventListener('click', function (e) {
    var t = e.target.closest ? e.target.closest('[data-print]') : null;
    if (t) { window.print(); }
  });

  // Live table filter: <input data-filter-table="#tableId">
  document.querySelectorAll('[data-filter-table]').forEach(function (input) {
    var table = document.querySelector(input.getAttribute('data-filter-table'));
    if (!table) { return; }
    input.addEventListener('input', function () {
      var q = input.value.toLowerCase();
      table.querySelectorAll('tbody tr').forEach(function (row) {
        row.style.display = row.textContent.toLowerCase().indexOf(q) === -1 ? 'none' : '';
      });
    });
  });

  // Return time must be after departure time (convenience; the server validates again)
  var dep = document.getElementById('departure');
  var ret = document.getElementById('expectedReturn');
  if (dep && ret) {
    var sync = function () { if (dep.value) { ret.min = dep.value; } };
    dep.addEventListener('change', sync);
    sync();
  }

  // Reveal-password toggles: <input type=checkbox data-toggle-password="#pw">
  document.querySelectorAll('[data-toggle-password]').forEach(function (cb) {
    cb.addEventListener('change', function () {
      document.querySelectorAll(cb.getAttribute('data-toggle-password')).forEach(function (f) {
        f.type = cb.checked ? 'text' : 'password';
      });
    });
  });

  // Highlight the current page in the navigation bar
  document.querySelectorAll('.app-nav .nav-link').forEach(function (a) {
    if (a.pathname === window.location.pathname) {
      a.classList.add('active');
      a.setAttribute('aria-current', 'page');
    }
  });
})();
