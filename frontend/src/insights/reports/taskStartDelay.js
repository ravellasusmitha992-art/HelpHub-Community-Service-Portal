import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "taskStartDelay",
  title: "Assignment to start delay",
  description: "Mean elapsed hours excludes missing or reversed timestamps.",
  source: "tasks",
  roles: [
    "VOLUNTEER",
    "NGO",
    "ADMIN",
  ],
  dateField: "assignedAt",
  groupTitle: "Location",
  group: row => label(row.location),
  include: row => Boolean(row.startedAt),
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
    average(
      "meanStart",
      "Mean assignment-to-start hours",
      row => elapsedHours(row.assignedAt, row.startedAt)
    ),
  ]
});
