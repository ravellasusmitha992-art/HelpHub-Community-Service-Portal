import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "taskAssignmentAge",
  title: "Assigned work aging",
  description: "Review outstanding assigned work by assignment age.",
  source: "tasks",
  roles: [
    "VOLUNTEER",
    "NGO",
    "ADMIN",
  ],
  dateField: "assignedAt",
  groupTitle: "Assignment age",
  group: (row, filters) => ageBand(daysBetween(row.assignedAt, filters.asOf)),
  include: isTaskAssigned,
  metrics: [
    count(
      "records",
      "Tasks"
    ),
    count(
      "active",
      "Assigned or in progress",
      isTaskAssigned
    ),
    count(
      "aged",
      "Active assigned 7+ days",
      (row, filters) => isTaskAssigned(row) && daysBetween(row.assignedAt, filters.asOf) >= 7
    ),
    count(
      "linked",
      "Linked to help request",
      row => Boolean(validId(row.helpRequestId))
    ),
  ]
});
