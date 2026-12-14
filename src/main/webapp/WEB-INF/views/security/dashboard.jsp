<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Gate scanner"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<h1 class="h3 mb-3">Security gate</h1>
<div class="row g-4">
  <div class="col-lg-6">
    <div class="card mb-3">
      <div class="card-header d-flex justify-content-between align-items-center">Scan outpass QR code
        <span id="cameraState" class="small text-secondary" role="status">Camera off</span></div>
      <div class="card-body">
        <div id="reader" aria-label="Camera preview"></div>
        <div id="cameraMsg" class="alert alert-warning mt-3 d-none" role="alert"></div>
        <div class="d-flex flex-wrap gap-2 mt-3">
          <button type="button" id="startBtn" class="btn btn-primary">Start camera</button>
          <button type="button" id="stopBtn" class="btn btn-outline-secondary" disabled>Stop camera</button>
        </div>
        <p class="form-text mt-2 mb-0">Camera access needs <strong>https://</strong> or <strong>http://localhost</strong>. If the camera is unavailable use the options below.</p>
      </div>
    </div>
    <div class="card mb-3">
      <div class="card-header">Manual token entry (fallback / testing)</div>
      <div class="card-body">
        <form id="manualForm" class="d-flex gap-2">
          <label class="visually-hidden" for="manualToken">QR token</label>
          <input class="form-control" id="manualToken" maxlength="64" autocomplete="off" placeholder="Paste the 43-character token" required>
          <button class="btn btn-outline-primary" type="submit">Check</button>
        </form>
        <hr>
        <label class="form-label" for="qrImage">Or upload a photo / screenshot of the QR code</label>
        <input class="form-control" type="file" id="qrImage" accept="image/png,image/jpeg">
      </div>
    </div>
  </div>
  <div class="col-lg-6">
    <div id="idle" class="card"><div class="empty">Scan a QR code to see the student and the result here.</div></div>
    <div id="resultPanel" class="scan-result d-none" aria-live="polite">
      <div class="banner"><span id="resultTitle"></span></div>
      <div class="p-3">
        <p id="resultMessage" class="fw-semibold"></p>
        <div id="details">
          <div class="d-flex gap-3 align-items-center mb-3">
            <img id="photo" class="avatar d-none" alt="Student photo">
            <div id="initials" class="avatar" aria-hidden="true"></div>
            <div><div class="h5 mb-0" id="sName"></div><div class="text-secondary" id="sReg"></div><div class="small" id="sDept"></div></div>
          </div>
          <dl class="kv">
            <dt>Outpass ID</dt><dd id="pCode" class="ticket-code"></dd>
            <dt>Approval status</dt><dd id="pStatus"></dd>
            <dt>Destination</dt><dd id="pDest"></dd>
            <dt>Purpose</dt><dd id="pPurpose"></dd>
            <dt>Permitted window</dt><dd id="pWindow"></dd>
            <dt>Campus status</dt><dd id="campus"></dd>
          </dl>
        </div>
        <div class="d-flex flex-wrap gap-2 mt-3">
          <button type="button" id="recordBtn" class="btn btn-lg btn-success d-none"></button>
          <button type="button" id="nextBtn" class="btn btn-lg btn-outline-secondary">Scan next</button>
        </div>
      </div>
    </div>
    <div class="card mt-3"><div class="card-header">Latest gate records</div>
      <ul class="list-group list-group-flush">
        <c:forEach var="g" items="${recent}"><li class="list-group-item d-flex justify-content-between">
          <span><span class="status ${g.event_type == 'OUT' ? 'status-out' : 'status-in'}"><c:out value="${g.event_type}"/></span> <c:out value="${g.full_name}"/></span>
          <span class="small text-secondary"><t:dt value="${g.event_time}" pattern="dd MMM, hh:mm a"/></span></li></c:forEach>
        <c:if test="${empty recent}"><li class="list-group-item empty">No gate records yet.</li></c:if></ul></div>
    <p class="small text-secondary mt-2">Currently outside campus: <strong><c:out value="${fn:length(outside)}"/></strong> &middot; <a href="${ctx}/security/history">Full history</a></p>
  </div>
</div>
<script src="https://cdn.jsdelivr.net/npm/html5-qrcode@2.3.8/html5-qrcode.min.js"></script>
<script src="${ctx}/assets/js/scanner.js"></script>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
