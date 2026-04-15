/* ============================
   Client-side table filtering
   ============================ */
(function () {
  'use strict';

  var filterInput = document.getElementById('table-filter');
  var tables = document.querySelectorAll('.table-list-group');

  if (!filterInput || tables.length === 0) return;

  function applyFilter() {
    var text = (filterInput.value || '').toLowerCase();

    tables.forEach(function (table) {
      var rows = table.querySelectorAll('tbody tr');
      var visibleCount = 0;

      rows.forEach(function (row) {
        var match = !text || row.textContent.toLowerCase().indexOf(text) !== -1;
        row.style.display = match ? '' : 'none';
        if (match) visibleCount++;
      });

      var heading = table.previousElementSibling;
      if (heading && heading.tagName === 'H2') {
        heading.style.display = visibleCount === 0 && text ? 'none' : '';
      }
      table.style.display = visibleCount === 0 && text ? 'none' : '';
    });
  }

  filterInput.addEventListener('input', applyFilter);
})();
