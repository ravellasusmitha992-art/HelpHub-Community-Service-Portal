import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "taskRequestLink",
  title: "Community request-linked work",
  description: "Compare standalone volunteer tasks with help-request assignments.",
  source: "tasks",
  roles: [
    "VOLUNTEER",
    "NGO",
    "ADMIN",
  ],
  dateField: "assignedAt",
  groupTitle: "Task origin",
  group: row => validId(row.helpRequestId) ? 'Request-linked' : 'Standalone',
  include: null,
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
      "complete",
      "Completed",
      row => status(row.status) === 'COMPLETED'
    ),
    count(
      "linked",
      "Linked to help request",
      row => Boolean(validId(row.helpRequestId))
    ),
    percent(
      "completion",
      "Completion rate (%)",
      row => status(row.status) === 'COMPLETED'
    ),
  ]
});
