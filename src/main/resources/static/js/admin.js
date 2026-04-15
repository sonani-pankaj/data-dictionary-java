/* ============================
   Admin — Inline editing & PCI/PII toggle
   ============================ */
(function () {
  'use strict';

  /* ---------- Inline editing ---------- */
  document.addEventListener('click', function (e) {
    var el = e.target.closest('.editable');
    if (!el || el.classList.contains('editing')) return;

    el.classList.add('editing');
    var original = el.textContent.trim();
    var input = document.createElement('input');
    input.type = 'text';
    input.value = original === 'Click to add description...' ? '' : original;
    input.style.cssText = 'width:100%;padding:2px 4px;font-size:inherit;border:1px solid #2563eb;border-radius:3px;';
    el.textContent = '';
    el.appendChild(input);
    input.focus();

    function save() {
      var val = input.value.trim();
      el.classList.remove('editing');
      el.textContent = val || original;

      if (val !== original && !(original === 'Click to add description...' && val === '')) {
        var entity = el.dataset.entity;
        var id = el.dataset.id;
        var url = entity === 'table'
          ? '/admin/api/table/' + id + '/description'
          : '/admin/api/column/' + id + '/description';

        fetch(url, {
          method: 'PUT',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ description: val }),
        }).then(function (r) {
          if (!r.ok) {
            el.textContent = original;
            alert('Save failed. Are you logged in as admin?');
          }
        }).catch(function () {
          el.textContent = original;
        });
      }
    }

    input.addEventListener('blur', save);
    input.addEventListener('keydown', function (ev) {
      if (ev.key === 'Enter') { ev.preventDefault(); input.blur(); }
      if (ev.key === 'Escape') { el.classList.remove('editing'); el.textContent = original; }
    });
  });

  /* ---------- PCI/PII toggle ---------- */
  document.addEventListener('click', function (e) {
    var btn = e.target.closest('.pci-toggle');
    if (!btn) return;

    var colId = btn.dataset.colId;
    var current = btn.dataset.current;

    var overlay = document.createElement('div');
    overlay.className = 'pci-modal-overlay';
    var modal = document.createElement('div');
    modal.className = 'pci-modal';
    modal.innerHTML =
      '<h3>Set PCI/PII Classification</h3>' +
      '<select id="pci-select">' +
      '<option value="">None</option>' +
      '<option value="PCI">PCI</option>' +
      '<option value="PII">PII</option>' +
      '<option value="PCI+PII">PCI + PII</option>' +
      '</select>' +
      '<div class="actions">' +
      '<button class="btn-sm" id="pci-cancel">Cancel</button>' +
      '<button class="btn" id="pci-save">Save</button>' +
      '</div>';

    overlay.appendChild(modal);
    document.body.appendChild(overlay);

    var sel = document.getElementById('pci-select');
    sel.value = current || '';

    document.getElementById('pci-cancel').addEventListener('click', function () {
      overlay.remove();
    });

    overlay.addEventListener('click', function (ev) {
      if (ev.target === overlay) overlay.remove();
    });

    document.getElementById('pci-save').addEventListener('click', function () {
      var val = sel.value;
      fetch('/admin/api/column/' + colId + '/pci-pii', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ value: val }),
      }).then(function (r) {
        if (r.ok) {
          location.reload();
        } else {
          alert('Save failed.');
        }
      });
      overlay.remove();
    });
  });
})();
