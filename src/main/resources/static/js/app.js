(function () {
  'use strict';

  function all(selector, run) {
    document.querySelectorAll(selector).forEach(run);
  }

  function isExcel(file) {
    return /\.xlsx?$/i.test(file.name);
  }

  all('form[data-confirm]', function (form) {
    form.addEventListener('submit', function (event) {
      if (!confirm(form.dataset.confirm)) event.preventDefault();
    });
  });

  all('form[data-busy]', function (form) {
    form.addEventListener('submit', function (event) {
      if (event.defaultPrevented) return;
      const cover = document.createElement('div');
      cover.className = 'busy';
      cover.setAttribute('role', 'status');
      cover.textContent = form.dataset.busy;
      document.body.appendChild(cover);
    });
  });

  all('select[data-submit]', function (select) {
    select.addEventListener('change', function () { select.form.submit(); });
  });

  all('.drop', function (drop) {
    const input = drop.querySelector('input[type=file]');
    const title = drop.querySelector('strong');
    const submit = input.form.querySelector('button[type=submit]');

    function show() {
      const file = input.files[0];
      if (file && !isExcel(file)) {
        input.value = '';
        title.textContent = '엑셀 파일(.xls, .xlsx)만 올릴 수 있습니다';
        submit.disabled = true;
        return;
      }
      title.textContent = file ? file.name : '엑셀 파일을 끌어다 놓거나 눌러서 선택';
      submit.disabled = !file;
    }

    input.addEventListener('change', show);
    ['dragover', 'dragleave', 'drop'].forEach(function (type) {
      drop.addEventListener(type, function (event) {
        event.preventDefault();
        drop.classList.toggle('is-over', type === 'dragover');
        if (type === 'drop' && event.dataTransfer.files.length) {
          input.files = event.dataTransfer.files;
          show();
        }
      });
    });
    show();
  });

  function downloadEach(factories, base) {
    if (factories.length > 1 && !confirm(factories.length + '개 파일을 하나씩 받습니다.\n브라우저가 여러 파일 다운로드를 물으면 허용을 눌러주세요.')) return;
    factories.forEach(function (factory, index) {
      setTimeout(function () {
        const link = document.createElement('a');
        link.href = base + encodeURIComponent(factory);
        link.download = '';
        document.body.appendChild(link);
        link.click();
        link.remove();
      }, index * 600);
    });
  }

  all('[data-download-each]', function (button) {
    button.addEventListener('click', function () {
      const names = Array.from(document.querySelectorAll('[data-factory]')).map(function (link) {
        return link.dataset.factory;
      });
      downloadEach(names, button.dataset.downloadEach);
    });
  });

  const orderDialog = document.getElementById('orderDialog');
  if (orderDialog) {
    const list = orderDialog.querySelector('.factories');
    const note = orderDialog.querySelector('[data-note]');
    const single = '/automessage/order/download/single?factory=';

    const loadOrders = function () {
      return fetch('/automessage/order/factories', { credentials: 'same-origin' }).then(function (response) {
        if (!response.ok) throw new Error(String(response.status));
        return response.json();
      });
    };

    const acceptDate = function (data) {
      return data.isToday || !data.fileDate || confirm(
        '오늘 주문리스트가 아닙니다.\n파일 접수일: ' + data.fileDate + '\n오늘 날짜: ' + data.today + '\n\n그래도 받을까요?');
    };

    const withOrders = function (run) {
      return function () {
        loadOrders().then(function (data) {
          if (acceptDate(data)) run(data.factories || []);
        }).catch(function () {
          alert('주문리스트를 읽지 못했습니다. 새로고침한 뒤 다시 시도해주세요.');
        });
      };
    };

    document.getElementById('orderZip').addEventListener('click', withOrders(function (factories) {
      if (!factories.length) return alert('받을 주문이 없습니다.');
      window.location = '/automessage/order/download';
    }));

    document.getElementById('orderPick').addEventListener('click', withOrders(function (factories) {
      list.replaceChildren();
      note.textContent = factories.length ? '받을 공장을 누르세요.' : '받을 주문이 없습니다.';
      orderDialog.querySelector('[data-each]').disabled = !factories.length;
      factories.forEach(function (factory) {
        const link = document.createElement('a');
        link.className = 'btn';
        link.href = single + encodeURIComponent(factory);
        link.textContent = factory;
        list.appendChild(link);
      });
      orderDialog.querySelector('[data-each]').onclick = function () { downloadEach(factories, single); };
      orderDialog.showModal();
    }));

    orderDialog.querySelector('[data-close]').addEventListener('click', function () { orderDialog.close(); });
    orderDialog.addEventListener('click', function (event) {
      if (event.target === orderDialog) orderDialog.close();
    });
  }

  const sendForm = document.getElementById('send_form');
  if (sendForm) {
    const submit = document.getElementById('send_submit');
    const boxes = Array.from(sendForm.querySelectorAll('.message input[type=checkbox]'));
    const toggle = document.getElementById('toggle_all');

    const count = function () {
      const picked = boxes.filter(function (box) { return box.checked; }).length;
      boxes.forEach(function (box) {
        box.closest('.message').classList.toggle('is-off', !box.checked);
      });
      submit.textContent = picked + '곳에 문자 보내기';
      submit.disabled = picked === 0;
      toggle.textContent = picked === boxes.length ? '모두 해제' : '모두 선택';
      toggle.hidden = boxes.length === 0;
    };

    boxes.forEach(function (box) { box.addEventListener('change', count); });
    toggle.addEventListener('click', function () {
      const next = boxes.some(function (box) { return !box.checked; });
      boxes.forEach(function (box) { box.checked = next; });
      count();
    });

    sendForm.querySelectorAll('[data-edit]').forEach(function (button) {
      const input = document.getElementById(button.dataset.edit);
      button.addEventListener('click', function () {
        if (!input.readOnly && !input.value.trim()) {
          alert('전화번호를 입력해주세요.');
          return input.focus();
        }
        input.readOnly = !input.readOnly;
        button.textContent = input.readOnly ? '번호 수정' : '수정 완료';
        if (!input.readOnly) input.focus();
      });
    });

    sendForm.addEventListener('submit', function () {
      setTimeout(function () { submit.disabled = true; }, 0);
    });

    document.getElementById('add').addEventListener('click', function () {
      sendForm.action = '/automessage/message/content/add';
      sendForm.submit();
    });
    count();
  }

  const tagForm = document.getElementById('tag_form');
  if (tagForm) {
    const boxes = Array.from(tagForm.querySelectorAll('.tag input'));
    const toggle = document.getElementById('tag_toggle');
    const print = document.getElementById('tag_print');
    const excel = document.getElementById('tag_excel');

    const count = function () {
      const picked = boxes.filter(function (box) { return box.checked; }).length;
      print.textContent = picked + '장 인쇄';
      print.disabled = excel.disabled = picked === 0;
      toggle.textContent = picked === boxes.length ? '모두 해제' : '모두 선택';
    };

    const fit = function (tag) {
      const text = tag.querySelector('.tag__text');
      const style = getComputedStyle(tag);
      const room = tag.clientHeight - parseFloat(style.paddingTop) - parseFloat(style.paddingBottom);
      for (let size = 8; size >= 4; size -= 0.25) {
        tag.style.setProperty('--size', size);
        if (text.scrollHeight <= room * 0.97) break;
      }
    };

    boxes.forEach(function (box) { box.addEventListener('change', count); });
    toggle.addEventListener('click', function () {
      const next = boxes.some(function (box) { return !box.checked; });
      boxes.forEach(function (box) { box.checked = next; });
      count();
    });
    print.addEventListener('click', function () { window.print(); });
    document.fonts.ready.then(function () { tagForm.querySelectorAll('.tag').forEach(fit); });
    count();
  }

  const addRow = document.getElementById('addRowButton');
  if (addRow) {
    addRow.addEventListener('click', function () {
      const body = document.querySelector('#storeTable tbody');
      const index = body.rows.length;
      const row = body.insertRow();
      row.insertCell().textContent = index + 1;
      [['name', 'text', '거래처 이름'], ['phone', 'tel', '숫자만 입력']].forEach(function (field) {
        const input = document.createElement('input');
        input.className = 'input';
        input.name = 'stores[' + index + '].' + field[0];
        input.type = field[1];
        input.setAttribute('aria-label', field[2]);
        input.placeholder = field[2];
        row.insertCell().appendChild(input);
      });
      row.querySelector('input').focus();
    });
  }
})();
