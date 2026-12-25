(function () {
  'use strict';

  var SENSITIVE_PARAMS = ['sender', 'message', 'autoparse'];

  function scrubUrl(raw) {
    if (!raw || typeof raw !== 'string') return raw;
    try {
      var u = new URL(raw, window.location.origin);
      // Never leak URL hash fragments (e.g. /tools/parse#sender=...&message=...).
      u.hash = '';
      SENSITIVE_PARAMS.forEach(function (k) {
        u.searchParams.delete(k);
      });
      if (/^https?:\/\//i.test(raw)) {
        return u.toString();
      }
      return u.pathname + u.search;
    } catch (e) {
      return raw.split('#')[0];
    }
  }

  function sanitizeData(obj) {
    if (!obj || typeof obj !== 'object') return obj;
    var clean = {};
    Object.keys(obj).forEach(function (k) {
      var lower = k.toLowerCase();
      if (lower === 'smsbody' || lower === 'rawemail' || lower === 'message' || lower === 'sender') {
        return;
      }
      var v = obj[k];
      if (typeof v === 'string') {
        clean[k] = v.length > 255 ? v.slice(0, 255) : v;
      } else if (typeof v === 'number' || typeof v === 'boolean') {
        clean[k] = v;
      }
    });
    return clean;
  }

  // Global hook referenced by data-before-send="umamiBeforeSend" on the Umami script tag.
  window.umamiBeforeSend = function (type, payload) {
    if (!payload || typeof payload !== 'object') return payload;
    if (typeof payload.url === 'string') {
      payload.url = scrubUrl(payload.url);
    }
    if (typeof payload.referrer === 'string' && payload.referrer.length > 0) {
      payload.referrer = scrubUrl(payload.referrer);
    }
    if (payload.data) {
      payload.data = sanitizeData(payload.data);
    }
    return payload;
  };

  window.umamiConfig = window.umamiConfig || {};
  window.umamiConfig.beforeSend = window.umamiBeforeSend;

  var eventQueue = [];
  var errorQueue = [];
  var flushed = false;

  function flushQueues() {
    if (typeof window.umami === 'undefined') return;
    while (eventQueue.length > 0) {
      var ev = eventQueue.shift();
      try {
        if (ev.data) window.umami.track(ev.name, ev.data);
        else window.umami.track(ev.name);
      } catch (e) {}
    }
    while (errorQueue.length > 0) {
      var er = errorQueue.shift();
      try {
        if (typeof window.umami.captureException === 'function') {
          window.umami.captureException(er.err, er.opts);
        }
      } catch (e) {}
    }
    flushed = true;
  }

  window.autocentTrack = function (name, data) {
    if (!name) return;
    var cleanData = data ? sanitizeData(data) : undefined;
    if (typeof window.umami !== 'undefined' && typeof window.umami.track === 'function') {
      try {
        if (cleanData && Object.keys(cleanData).length > 0) {
          window.umami.track(name, cleanData);
        } else {
          window.umami.track(name);
        }
      } catch (e) {}
    } else if (eventQueue.length < 30) {
      eventQueue.push({ name: name, data: cleanData });
    }
  };

  window.autocentError = function (err, opts) {
    var errorObj = err instanceof Error ? err : new Error(String(err || 'Unknown error'));
    var cleanOpts = opts && typeof opts === 'object' ? opts : undefined;
    if (typeof window.umami !== 'undefined' && typeof window.umami.captureException === 'function') {
      try {
        window.umami.captureException(errorObj, cleanOpts);
      } catch (e) {}
    } else if (errorQueue.length < 20) {
      errorQueue.push({ err: errorObj, opts: cleanOpts });
    }
  };

  // Debounced search tracking helper for /guide hub.
  var searchTimer = null;
  var lastSearchKey = '';
  window.autocentTrackSearch = function (rawQuery, resultCount, immediate) {
    var q = (rawQuery || '').trim().toLowerCase().slice(0, 64);
    if (!q) return;
    var count = typeof resultCount === 'number' ? resultCount : 0;
    var key = q + '|' + count;

    function send() {
      if (key === lastSearchKey && !immediate) return;
      lastSearchKey = key;
      window.autocentTrack('guide_search', {
        query: q,
        result_count: count,
        zero_results: count === 0
      });
    }

    if (searchTimer) {
      clearTimeout(searchTimer);
      searchTimer = null;
    }
    if (immediate) {
      send();
    } else {
      searchTimer = setTimeout(send, 800);
    }
  };

  function sizeBucket(bytes) {
    if (bytes < 10240) return '<10kb';
    if (bytes < 51200) return '10-50kb';
    if (bytes < 204800) return '50-200kb';
    return '>200kb';
  }

  function safeHost(urlStr) {
    try {
      return new URL(urlStr, window.location.origin).host;
    } catch (e) {
      return '';
    }
  }

  function getPagePath() {
    return window.location.pathname || '/';
  }

  document.addEventListener('DOMContentLoaded', function () {
    // Poll briefly until deferred /m.js finishes initializing, then flush queued events.
    var tries = 0;
    var flushInterval = setInterval(function () {
      tries++;
      if (typeof window.umami !== 'undefined' || tries >= 25) {
        flushQueues();
        clearInterval(flushInterval);
      }
    }, 200);

    // 404 tracking (body has data-page-type="not-found").
    if (document.body && document.body.getAttribute('data-page-type') === 'not-found') {
      window.autocentTrack('page_not_found', {
        path: getPagePath(),
        referrer_host: safeHost(document.referrer)
      });
    }

    // In-app ?app=1 marker detection.
    try {
      var sp = new URLSearchParams(window.location.search);
      if (sp.get('app') === '1') {
        window.autocentTrack('in_app_view', {
          path: getPagePath()
        });
      }
    } catch (e) {}

    // Theme toggle tracking.
    var themeBtn = document.getElementById('theme-toggle');
    if (themeBtn) {
      themeBtn.addEventListener('click', function () {
        // Runs after the toggle listener in SharedComponents sets the new data-theme.
        setTimeout(function () {
          var current = document.documentElement.getAttribute('data-theme') === 'light' ? 'light' : 'dark';
          var previous = current === 'light' ? 'dark' : 'light';
          window.autocentTrack('theme_toggle', { from: previous, to: current, path: getPagePath() });
        }, 0);
      });
    }

    // Delegated outbound, UPI tap-to-pay, and parser CTA link tracking.
    // Skips elements that already carry data-umami-event to avoid duplicate events.
    document.addEventListener('click', function (ev) {
      var link = ev.target && ev.target.closest ? ev.target.closest('a[href]') : null;
      if (!link) return;
      if (link.hasAttribute('data-umami-event') || link.closest('[data-umami-event]')) return;

      var href = link.getAttribute('href') || '';
      if (href.indexOf('upi://') === 0) {
        window.autocentTrack('upi_tap_to_pay', { page: getPagePath() });
        return;
      }

      if (!/^https?:\/\//i.test(href)) {
        // Track bank/country -> parser clicks automatically when not explicitly tagged.
        if (href.indexOf('/tools/parse') === 0 && getPagePath().indexOf('/banks') === 0) {
          window.autocentTrack('parser_cta_click', { from_path: getPagePath() });
        }
        return;
      }

      try {
        var targetUrl = new URL(href);
        if (targetUrl.origin === window.location.origin) return;
        var label = (link.textContent || '').trim().replace(/\s+/g, ' ').slice(0, 60);
        window.autocentTrack('outbound_click', {
          host: targetUrl.host,
          path: targetUrl.pathname.slice(0, 120),
          label: label,
          from_path: getPagePath(),
          is_github: targetUrl.host === 'github.com',
          is_download: targetUrl.pathname.indexOf('/releases') >= 0,
          is_upstream: targetUrl.pathname.indexOf('sarim2000/pennywiseai-tracker') >= 0
        });
      } catch (e) {}
    });

    // FAQ & collapsible <details> tracking (toggle event does not bubble, so use capture).
    document.addEventListener('toggle', function (ev) {
      var el = ev.target;
      if (!el || el.tagName !== 'DETAILS' || !el.open) return;
      var summary = el.querySelector('summary');
      var label = summary ? (summary.textContent || '').trim().replace(/\s+/g, ' ').slice(0, 100) : '';
      var isFaq = Boolean(el.closest('.faq'));
      window.autocentTrack(isFaq ? 'faq_expand' : 'details_expand', {
        label: label,
        path: getPagePath()
      });
    }, true);

    // Copy-to-clipboard event (never reads or sends copied text, only length bucket).
    document.addEventListener('copy', function () {
      var len = 0;
      try {
        var sel = window.getSelection();
        len = sel ? sel.toString().length : 0;
      } catch (e) {}
      if (len > 0) {
        window.autocentTrack('text_copy', {
          path: getPagePath(),
          length_bucket: sizeBucket(len)
        });
      }
    });

    // Sponsor QR section visibility.
    var qrSection = document.querySelector('.qr-section');
    if (qrSection && typeof IntersectionObserver !== 'undefined') {
      var qrSeen = false;
      var io = new IntersectionObserver(function (entries) {
        entries.forEach(function (entry) {
          if (entry.isIntersecting && !qrSeen) {
            qrSeen = true;
            window.autocentTrack('qr_section_view', { path: getPagePath() });
            io.disconnect();
          }
        });
      }, { threshold: 0.4 });
      io.observe(qrSection);
    }

    // Scroll depth milestones (25, 50, 75, 100%).
    var scrollThresholds = [25, 50, 75, 100];
    var scrollFired = {};
    var scrollTicking = false;
    function checkScroll() {
      scrollTicking = false;
      var doc = document.documentElement;
      var maxScroll = Math.max(doc.scrollHeight, document.body.scrollHeight) - window.innerHeight;
      if (maxScroll <= 0) return;
      var pct = Math.min(100, Math.round((window.scrollY / maxScroll) * 100));
      scrollThresholds.forEach(function (t) {
        if (pct >= t && !scrollFired[t]) {
          scrollFired[t] = true;
          window.autocentTrack('scroll_depth', { percent: t, path: getPagePath() });
        }
      });
    }
    window.addEventListener('scroll', function () {
      if (!scrollTicking) {
        scrollTicking = true;
        window.requestAnimationFrame(checkScroll);
      }
    }, { passive: true });

    // Engaged read-time milestones (counts only visible tab seconds).
    var timeThresholds = [10, 30, 60, 180];
    var timeFired = {};
    var activeSeconds = 0;
    var timeTimer = setInterval(function () {
      if (document.hidden) return;
      activeSeconds += 2;
      timeThresholds.forEach(function (t) {
        if (activeSeconds >= t && !timeFired[t]) {
          timeFired[t] = true;
          window.autocentTrack('engaged_time', { seconds: t, path: getPagePath() });
        }
      });
      if (activeSeconds >= 180) {
        clearInterval(timeTimer);
      }
    }, 2000);

    // HTMX error capture into Umami v3.5 Error Tracking.
    document.addEventListener('htmx:responseError', function (ev) {
      var detail = ev.detail || {};
      var xhr = detail.xhr || {};
      var reqPath = (detail.pathInfo && detail.pathInfo.requestPath) || '';
      window.autocentError(
        new Error('HTMX response error ' + (xhr.status || 0) + ' on ' + reqPath),
        { source: 'htmx', status: xhr.status || 0, request_path: reqPath, page: getPagePath() }
      );
    });
    document.addEventListener('htmx:sendError', function (ev) {
      var detail = ev.detail || {};
      var reqPath = (detail.pathInfo && detail.pathInfo.requestPath) || '';
      window.autocentError(
        new Error('HTMX network send error on ' + reqPath),
        { source: 'htmx_network', request_path: reqPath, page: getPagePath() }
      );
    });

    // Expose bucket helper for ParseViews .eml upload tracking.
    window.autocentSizeBucket = sizeBucket;

    // Periodic safety flush if /m.js finished loading after initial 5s.
    setTimeout(function () {
      if (!flushed) flushQueues();
    }, 8000);
  });
})();
