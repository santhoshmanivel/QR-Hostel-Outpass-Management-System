<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="New outpass request"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<div class="card mx-auto" style="max-width:720px">
  <div class="card-body p-4">
    <h1 class="h4 mb-3">New outpass request</h1>
    <form method="post" action="${ctx}/student/apply" class="row g-3" data-confirm="Submit this outpass request?">
      <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
      <div class="col-md-6">
        <label class="form-label" for="purpose">Purpose</label>
        <input class="form-control" id="purpose" name="purpose" required minlength="3" maxlength="200" value="<c:out value='${form.purpose}'/>">
      </div>
      <div class="col-md-6">
        <label class="form-label" for="destination">Destination</label>
        <input class="form-control" id="destination" name="destination" required minlength="3" maxlength="150" value="<c:out value='${form.destination}'/>">
      </div>
      <div class="col-md-6">
        <label class="form-label" for="departure">Departure date and time</label>
        <input class="form-control" type="datetime-local" id="departure" name="departure" required min="${minDateTime}" value="<c:out value='${form.departure}'/>">
      </div>
      <div class="col-md-6">
        <label class="form-label" for="expectedReturn">Expected return date and time</label>
        <input class="form-control" type="datetime-local" id="expectedReturn" name="expectedReturn" required min="${minDateTime}" value="<c:out value='${form.expectedReturn}'/>">
        <div class="form-text">Must be later than the departure time.</div>
      </div>
      <div class="col-md-6">
        <label class="form-label" for="parentPhone">Parent / guardian phone number</label>
        <input class="form-control" type="tel" id="parentPhone" name="parentPhone" required inputmode="tel" pattern="\+?[0-9]{10,15}" maxlength="16" autocomplete="off" aria-describedby="parentHelp" value="<c:out value='${form.parentPhone}'/>">
        <div id="parentHelp" class="form-text">Your warden will call this number to confirm before approving. Use a number where a parent can answer.</div>
      </div>
      <div class="col-12">
        <label class="form-label" for="remarks">Additional remarks (optional)</label>
        <textarea class="form-control" id="remarks" name="remarks" rows="3" maxlength="500"><c:out value="${form.remarks}"/></textarea>
      </div>
      <div class="col-12 d-flex gap-2">
        <button class="btn btn-primary" type="submit">Submit request</button>
        <a class="btn btn-outline-secondary" href="${ctx}/student/dashboard">Back</a>
      </div>
    </form>
  </div>
</div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
