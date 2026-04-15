/* ============================
   Mermaid ER Diagram renderer
   ============================ */
(function () {
  'use strict';

  var scriptTag = document.querySelector('script[data-db-id]');
  if (!scriptTag) return;
  var dbId = scriptTag.dataset.dbId;

  mermaid.initialize({ startOnLoad: false, theme: 'default', securityLevel: 'loose' });

  var container = document.getElementById('diagram-container');
  var schemaSelect = document.getElementById('schema-select');
  var renderBtn = document.getElementById('render-btn');

  renderBtn.addEventListener('click', function () {
    var schema = schemaSelect.value;
    var url = '/api/diagram/' + dbId + (schema ? '?schema=' + encodeURIComponent(schema) : '');

    container.innerHTML = '<p>Loading diagram...</p>';

    fetch(url)
      .then(function (r) { return r.json(); })
      .then(function (data) {
        if (!data.tables || data.tables.length === 0) {
          container.innerHTML = '<p class="empty">No tables found.</p>';
          return;
        }

        var mmd = buildMermaid(data.tables, data.fks);
        var pre = document.createElement('pre');
        pre.className = 'mermaid';
        pre.textContent = mmd;
        container.innerHTML = '';
        container.appendChild(pre);
        mermaid.run({ nodes: [pre] });
      })
      .catch(function (err) {
        console.error('Diagram error:', err);
        container.innerHTML = '<p class="empty">Failed to load diagram data.</p>';
      });
  });

  function buildMermaid(tables, fks) {
    var lines = ['erDiagram'];

    tables.forEach(function (t) {
      var label = t.schema + '_' + t.name;
      lines.push('  ' + label + ' {');
      (t.columns || []).forEach(function (c) {
        var type = (c.data_type || 'unknown').replace(/[^a-zA-Z0-9_]/g, '_');
        var pk = c.is_primary_key ? 'PK' : '';
        lines.push('    ' + type + ' ' + c.name + (pk ? ' ' + pk : ''));
      });
      lines.push('  }');
    });

    fks.forEach(function (fk) {
      var src = fk.src_schema + '_' + fk.src_table;
      var ref = fk.ref_schema + '_' + fk.ref_table;
      lines.push('  ' + src + ' ||--o{ ' + ref + ' : "' + fk.constraint_name + '"');
    });

    return lines.join('\n');
  }
})();
