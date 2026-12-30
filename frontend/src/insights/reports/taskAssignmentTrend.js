import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "taskAssignmentTrend",
  title: "Task assignment cohorts",
  description: "Track assigned tasks across calendar months. Unassigned tasks have no date.",
  source: "tasks",
  roles: [
    "VOLUNTEER",
    "NGO",
    "ADMIN",
  ],
  dateField: "assignedAt",
  groupTitle: "Assignment month",
  group: row => monthKey(row.assignedAt),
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
      "tracked",
      "Completed with valid timestamps",
      row => taskHours(row) !== null
    ),
    percent(
      "completion",
      "Completion rate (%)",
      row => status(row.status) === 'COMPLETED'
    ),
  ]
});
