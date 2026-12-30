import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "taskOpenLocations",
  title: "Open task distribution",
  description: "Show tasks not yet completed.",
  source: "tasks",
  roles: [
    "VOLUNTEER",
    "NGO",
    "ADMIN",
  ],
  dateField: "assignedAt",
  groupTitle: "Location",
  group: row => label(row.location),
  include: isTaskOpen,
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
      "linked",
      "Linked to help request",
      row => Boolean(validId(row.helpRequestId))
    ),
    count(
      "aged",
      "Active assigned 7+ days",
      (row, filters) => isTaskAssigned(row) && daysBetween(row.assignedAt, filters.asOf) >= 7
    ),
  ]
});
