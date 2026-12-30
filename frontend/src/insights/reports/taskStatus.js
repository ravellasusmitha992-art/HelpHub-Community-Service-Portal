import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "taskStatus",
  title: "Volunteer task lifecycle",
  description: "Show available and assigned task states. Date filters apply to assignment dates.",
  source: "tasks",
  roles: [
    "VOLUNTEER",
    "NGO",
    "ADMIN",
  ],
  dateField: "assignedAt",
  groupTitle: "Status",
  group: row => status(row.status),
  include: null,
  metrics: [
    count(
      "records",
      "Tasks"
    ),
    count(
      "available",
      "Available",
      row => status(row.status) === 'AVAILABLE'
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
  ]
});
