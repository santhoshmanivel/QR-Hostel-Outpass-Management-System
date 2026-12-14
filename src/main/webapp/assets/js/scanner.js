/*
 * Security gate scanner.
 * - Camera scanning uses the html5-qrcode library (loaded from the CDN, see dashboard.jsp).
 * - Every scanned token is sent to the server (/security/validate) and only the server decides
 *   whether it is valid. "Record" calls /security/record, which validates AGAIN inside a transaction.
 * - All student data is written with textContent (never innerHTML) to avoid XSS.
 */
(function () {
  'use strict';
  var base = document.body.getAttribute('data-ctx') || '';
  var csrf = (document.querySelector('meta[name="csrf-token"]') || {}).content || '';
  var $ = function (id) { return document.getElementById(id); };

  var scanner = null, running = false, busy = false, currentToken = null, currentAction = null;

  function post(url, params) {
    return fetch(base + url, {
      method: 'POST',
      credentials: 'same-origin',
      headers: { 'X-CSRF-Token': csrf, 'X-Requested-With': 'XMLHttpRequest',
                 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
      body: new URLSearchParams(params).toString()
    }).then(parse);
  }

  function parse(res) {
    if (res.status === 401 || res.status === 403) {
      throw new Error('Your session has expired. Reload the page and sign in again.');
    }
    return res.json().catch(function () { throw new Error('Unexpected server response (' + res.status + ').'); });
  }

  function setText(id, value) { $(id).textContent = (value === null || value === undefined) ? '' : String(value); }

  function showCameraMessage(msg) {
    var box = $('cameraMsg');
    box.textContent = msg;
    box.classList.remove('d-none');
  }

  function render(r, recordedNow) {
    $('idle').classList.add('d-none');
    var panel = $('resultPanel');
    panel.classList.remove('d-none', 'result-ok', 'result-bad', 'result-warn');
    var title, cls;
    if (recordedNow) {
      title = (r.action === 'OUT' ? 'OUT recorded' : 'IN recorded') + (r.late ? ' (late return)' : '');
      cls = r.late ? 'result-warn' : 'result-ok';
    } else if (r.valid) {
      title = r.action === 'OUT' ? 'VALID: student may leave' : 'VALID: student is returning';
      cls = r.late ? 'result-warn' : 'result-ok';
    } else {
      title = 'INVALID';
      cls = 'result-bad';
    }
    panel.classList.add(cls);
    setText('resultTitle', title);
    setText('resultMessage', r.message || r.error || '');

    var hasInfo = !!r.student;
    $('details').classList.toggle('d-none', !hasInfo);
    if (hasInfo) {
      setText('sName', r.student.name);
      setText('sReg', r.student.registerNo);
      setText('sDept', r.student.department);
      var name = String(r.student.name || '?');
      setText('initials', name.split(/\s+/).map(function (p) { return p.charAt(0); }).slice(0, 2).join('').toUpperCase());
      var photo = $('photo'), url = r.student.photoUrl;
      if (url && (url.indexOf('https://') === 0 || url.indexOf('/assets/') === 0)) {
        photo.src = url; photo.classList.remove('d-none'); $('initials').classList.add('d-none');
      } else {
        photo.removeAttribute('src'); photo.classList.add('d-none'); $('initials').classList.remove('d-none');
      }
      setText('pCode', r.outpass.code);
      setText('pStatus', r.outpass.status);
      setText('pDest', r.outpass.destination);
      setText('pPurpose', r.outpass.purpose);
      setText('pWindow', r.outpass.departure + '  to  ' + r.outpass.expectedReturn);
      setText('campus', r.campusStatus);
    }
    var rec = $('recordBtn');
    if (r.valid && !recordedNow) {
      currentAction = r.action;
      rec.textContent = 'Record ' + r.action + (r.action === 'OUT' ? ' (student leaves)' : ' (student returns)');
      rec.classList.remove('d-none');
      rec.disabled = false;
      rec.className = 'btn btn-lg ' + (r.action === 'OUT' ? 'btn-warning' : 'btn-success');
    } else {
      rec.classList.add('d-none');
    }
    panel.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
  }

  function validate(token) {
    currentToken = token.trim();
    return post('/security/validate', { token: currentToken }).then(function (r) {
      if (r.error) { r = { valid: false, message: r.error }; }
      render(r, false);
    }).catch(function (e) {
      render({ valid: false, message: e.message }, false);
    });
  }

  function record() {
    var btn = $('recordBtn');
    btn.disabled = true; // prevents a double click from sending two requests
    post('/security/record', { token: currentToken, action: currentAction }).then(function (r) {
      if (r.error) { r = { valid: false, message: r.error }; }
      render(r, !!r.recorded);
      if (r.recorded) { currentToken = null; }
    }).catch(function (e) {
      render({ valid: false, message: e.message }, false);
    });
  }

  function resumeScanning() {
    busy = false;
    $('resultPanel').classList.add('d-none');
    $('idle').classList.remove('d-none');
    currentToken = null;
    if (scanner && running) { try { scanner.resume(); } catch (e) { /* ignore */ } }
  }

  function onScan(text) {
    if (busy) { return; }
    busy = true;
    try { scanner.pause(true); } catch (e) { /* ignore */ }
    validate(text);
  }

  function startCamera() {
    $('cameraMsg').classList.add('d-none');
    if (typeof Html5Qrcode === 'undefined') {
      showCameraMessage('The QR scanner library could not be loaded (check the internet connection). Use manual entry or image upload below.');
      return;
    }
    if (!window.isSecureContext) {
      showCameraMessage('Camera access is blocked on plain http. Open this page over https:// (or http://localhost). Manual entry still works.');
      return;
    }
    scanner = new Html5Qrcode('reader');
    scanner.start({ facingMode: 'environment' }, { fps: 10, qrbox: { width: 240, height: 240 } }, onScan, function () { /* no QR in frame */ })
      .then(function () {
        running = true;
        setText('cameraState', 'Camera on - point at the QR code');
        $('startBtn').disabled = true; $('stopBtn').disabled = false;
      })
      .catch(function (err) {
        running = false;
        var msg = String(err && err.message ? err.message : err);
        if (/Permission|NotAllowed|denied/i.test(msg)) {
          showCameraMessage('Camera permission was denied. Allow camera access in the browser settings, or use manual entry / image upload.');
        } else if (/NotFound|no camera|Requested device/i.test(msg)) {
          showCameraMessage('No camera was found on this device. Use manual entry or image upload.');
        } else {
          showCameraMessage('Could not start the camera: ' + msg);
        }
      });
  }

  function stopCamera() {
    if (!scanner) { return; }
    scanner.stop().then(function () { scanner.clear(); }).catch(function () { /* ignore */ }).then(function () {
      running = false; busy = false;
      setText('cameraState', 'Camera off');
      $('startBtn').disabled = false; $('stopBtn').disabled = true;
    });
  }

  $('startBtn').addEventListener('click', startCamera);
  $('stopBtn').addEventListener('click', stopCamera);
  $('recordBtn').addEventListener('click', record);
  $('nextBtn').addEventListener('click', resumeScanning);

  $('manualForm').addEventListener('submit', function (e) {
    e.preventDefault();
    var v = $('manualToken').value.trim();
    if (v) { validate(v); $('manualToken').value = ''; }
  });

  $('qrImage').addEventListener('change', function () {
    var file = this.files && this.files[0];
    if (!file) { return; }
    var fd = new FormData();
    fd.append('image', file);
    fetch(base + '/security/decode', {
      method: 'POST', credentials: 'same-origin',
      headers: { 'X-CSRF-Token': csrf, 'X-Requested-With': 'XMLHttpRequest' }, body: fd
    }).then(parse).then(function (r) {
      if (r.found && r.token) { validate(r.token); }
      else { render({ valid: false, message: r.error || 'No QR code was found in that image.' }, false); }
    }).catch(function (e) { render({ valid: false, message: e.message }, false); });
    this.value = '';
  });
})();
