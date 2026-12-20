/* Donorbase UI behaviour: command palette, confirmations, submit guards, password reveal. */
(function () {
  'use strict';

  /* ---------------------------------------------------------- command palette */

  var palette = document.getElementById('palette');
  var input = document.querySelector('[data-palette-input]');
  var items = palette ? Array.prototype.slice.call(palette.querySelectorAll('[data-palette-item]')) : [];
  var emptyMessage = palette ? palette.querySelector('[data-palette-empty]') : null;
  var activeIndex = -1;

  function visibleItems() {
    return items.filter(function (item) {
      return !item.parentElement.hasAttribute('hidden');
    });
  }

  function setActive(index) {
    var shown = visibleItems();
    shown.forEach(function (item) {
      item.classList.remove('is-active');
    });
    if (shown.length === 0) {
      activeIndex = -1;
      return;
    }
    activeIndex = (index + shown.length) % shown.length;
    shown[activeIndex].classList.add('is-active');
    shown[activeIndex].scrollIntoView({ block: 'nearest' });
  }

  function filterItems() {
    var query = (input.value || '').trim().toLowerCase();
    var matches = 0;
    items.forEach(function (item) {
      var label = (item.getAttribute('data-label') || item.textContent || '').toLowerCase();
      var matchesQuery = query === '' || label.indexOf(query) !== -1;
      item.parentElement.hidden = !matchesQuery;
      if (matchesQuery) {
        matches += 1;
      }
    });
    if (emptyMessage) {
      emptyMessage.hidden = matches !== 0;
    }
    setActive(0);
  }

  function openPalette() {
    if (!palette || typeof palette.showModal !== 'function' || palette.open) {
      return;
    }
    palette.showModal();
    input.value = '';
    filterItems();
    input.focus();
  }

  function closePalette() {
    if (palette && palette.open) {
      palette.close();
    }
  }

  if (palette) {
    Array.prototype.forEach.call(document.querySelectorAll('[data-palette-open]'), function (trigger) {
      trigger.addEventListener('click', openPalette);
    });

    input.addEventListener('input', filterItems);

    input.addEventListener('keydown', function (event) {
      if (event.key === 'ArrowDown') {
        event.preventDefault();
        setActive(activeIndex + 1);
      } else if (event.key === 'ArrowUp') {
        event.preventDefault();
        setActive(activeIndex - 1);
      } else if (event.key === 'Enter') {
        var shown = visibleItems();
        if (shown.length > 0) {
          event.preventDefault();
          (activeIndex >= 0 ? shown[activeIndex] : shown[0]).click();
        }
      }
    });

    palette.addEventListener('click', function (event) {
      if (event.target === palette) {
        closePalette();
      }
    });

    document.addEventListener('keydown', function (event) {
      var isShortcut = (event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k';
      if (isShortcut) {
        event.preventDefault();
        if (palette.open) {
          closePalette();
        } else {
          openPalette();
        }
      }
      if (event.key === 'Escape' && palette.open) {
        closePalette();
      }
    });
  }

  /* ---------------------------------------------------------- form behaviour */

  Array.prototype.forEach.call(document.querySelectorAll('form[data-confirm]'), function (form) {
    form.addEventListener('submit', function (event) {
      var message = form.getAttribute('data-confirm') || 'Are you sure?';
      if (!window.confirm(message)) {
        event.preventDefault();
      }
    });
  });

  /* Disables the submit control once a request is in flight so a double click cannot post twice. */
  Array.prototype.forEach.call(document.querySelectorAll('form'), function (form) {
    form.addEventListener('submit', function (event) {
      if (event.defaultPrevented) {
        return;
      }
      if (form.getAttribute('data-submitting') === 'true') {
        event.preventDefault();
        return;
      }
      form.setAttribute('data-submitting', 'true');

      var submit = form.querySelector('button[type="submit"], input[type="submit"]');
      if (!submit) {
        return;
      }
      var busyLabel = submit.getAttribute('data-busy');
      window.setTimeout(function () {
        submit.disabled = true;
        if (busyLabel) {
          submit.textContent = busyLabel;
        }
      }, 0);
    });
  });

  /* ---------------------------------------------------------- demo account fill */

  Array.prototype.forEach.call(document.querySelectorAll('[data-demo-fill]'), function (button) {
    button.addEventListener('click', function () {
      var email = document.querySelector('input[name="email"]');
      var password = document.querySelector('input[name="password"]');
      if (!email || !password) {
        return;
      }
      email.value = button.getAttribute('data-demo-email') || '';
      password.value = button.getAttribute('data-demo-password') || '';
      var submit = document.querySelector('button[type="submit"]');
      if (submit) {
        submit.focus();
      }
    });
  });

  /* ---------------------------------------------------------- password reveal */

  Array.prototype.forEach.call(document.querySelectorAll('[data-toggle-password]'), function (button) {
    button.addEventListener('click', function () {
      var target = document.getElementById(button.getAttribute('data-toggle-password'));
      if (!target) {
        return;
      }
      var reveal = target.type === 'password';
      target.type = reveal ? 'text' : 'password';
      button.textContent = reveal ? 'Hide' : 'Show';
      button.setAttribute('aria-pressed', reveal ? 'true' : 'false');
    });
  });

  /* ---------------------------------------------------------- print */

  Array.prototype.forEach.call(document.querySelectorAll('[data-print]'), function (button) {
    button.addEventListener('click', function () {
      window.print();
    });
  });
})();
